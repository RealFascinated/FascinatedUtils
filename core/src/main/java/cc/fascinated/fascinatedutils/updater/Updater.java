package cc.fascinated.fascinatedutils.updater;

import cc.fascinated.fascinatedutils.platform.environment.ModInstall;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.AlumiteEnvironment;
import cc.fascinated.fascinatedutils.updater.verify.StagedJarVerifier;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Slf4j
public class Updater {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofMinutes(2);
    private static final int WINDOWS_MOVE_ATTEMPTS = 600;
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    private static final int MAX_REDIRECTS = 5;
    private static final long MAX_DOWNLOAD_BYTES = 50L * 1024 * 1024;
    private static final Set<Integer> REDIRECT_STATUSES = Set.of(301, 302, 303, 307, 308);
    private static final String STAGED_PREFIX = "FascinatedUtils-update-";
    private static final String STAGED_SUFFIX = ".staged";
    private static final String DOWNLOAD_PREFIX = "FascinatedUtils-download-";
    private static final String DOWNLOAD_SUFFIX = ".part";
    private static final Set<String> TRUSTED_DOWNLOAD_HOSTS = Set.of("github.com", "release-assets.githubusercontent.com");
    private static final Pattern SHA256_PATTERN = Pattern.compile("[0-9a-fA-F]{64}");

    @Getter private volatile boolean hasUpdate = false;
    /**
     * The one update this session has verified and staged. Shutdown applies only this file, never a newer-looking one.
     */
    private volatile StagedUpdate stagedUpdate;
    private final HttpClient client;

    private final BuildInfo buildInfo;
    private final ModInstall install;
    private final boolean modContainerPresent;
    private final String userAgent;

    public Updater(BuildInfo buildInfo, ModInstall install, boolean modContainerPresent) {
        this.buildInfo = buildInfo;
        this.install = install;
        this.modContainerPresent = modContainerPresent;
        this.userAgent = AlumiteEnvironment.userAgent(buildInfo);
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public void start() {
        if (buildInfo.development()) {
            return;
        }
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "FascinatedUtils-Updater");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.execute(this::cleanLeftoverFiles);
        scheduler.scheduleAtFixedRate(this::check, 0, 30, TimeUnit.MINUTES);

        Runtime.getRuntime().addShutdownHook(new Thread(this::applyStaged, "FascinatedUtils-Update-Apply"));
    }

    private Path modsDirectory() {
        return install.gameDirectory().resolve("mods");
    }

    /**
     * Deletes partial downloads and every staged update left by an earlier session. Nothing staged before this session
     * was verified by this session, so none of it may be applied.
     */
    void cleanLeftoverFiles() {
        Path modsDir = modsDirectory();
        if (!Files.isDirectory(modsDir)) {
            return;
        }
        deleteModsFiles(modsDir, name -> name.startsWith(DOWNLOAD_PREFIX) || name.startsWith(STAGED_PREFIX), "leftover update");
    }

    /**
     * Deletes the files in the mods directory whose names match, logging each failure.
     *
     * @param modsDir     the mods directory to list
     * @param nameFilter  decides which file names are deleted
     * @param description what the deleted files are, used in the log
     */
    private void deleteModsFiles(Path modsDir, Predicate<String> nameFilter, String description) {
        try (Stream<Path> stream = Files.list(modsDir)) {
            stream.filter(path -> nameFilter.test(path.getFileName().toString())).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception exception) {
                    log.warn("Could not delete {} file {}", description, path, exception);
                }
            });
        } catch (IOException exception) {
            log.info("Could not clean {} files", description, exception);
        }
    }

    /**
     * Checks whether a download URL may be fetched: HTTPS to the API host or to a GitHub release host.
     *
     * @param downloadUrl the URL to check, from the update API or a redirect
     * @return true if the URL may be fetched
     */
    boolean isTrustedDownloadUrl(String downloadUrl) {
        try {
            URI downloadUri = URI.create(downloadUrl);
            URI apiUri = URI.create(AlumiteEnvironment.API_BASE_URL);
            String host = downloadUri.getHost();
            if (!"https".equalsIgnoreCase(downloadUri.getScheme()) || host == null) {
                return false;
            }
            return host.equalsIgnoreCase(apiUri.getHost()) || TRUSTED_DOWNLOAD_HOSTS.contains(host.toLowerCase());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private Path stagedPathFor(Path modsDir, String version) {
        String safeVersion = version.replaceAll("[^A-Za-z0-9._-]", "_");
        return modsDir.resolve(STAGED_PREFIX + safeVersion + STAGED_SUFFIX);
    }

    private void check() {
        try {
            String url = AlumiteEnvironment.API_BASE_URL + "/updater/check"
                    + (modContainerPresent ? "?version=" + URLEncoder.encode(buildInfo.modVersion(), StandardCharsets.UTF_8) : "");

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", userAgent)
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();

            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                log.info("Updater API returned non-OK status: {}", res.statusCode());
                return;
            }

            UpdateCheckResult result = Constants.GSON.fromJson(res.body(), UpdateCheckResult.class);
            if (result == null || result.isUpToDate()) {
                log.info("Already on latest version");
                hasUpdate = false;
                return;
            }

            String downloadUrl = result.getDownloadUrl();
            if (downloadUrl == null || downloadUrl.isBlank()) {
                log.info("No download URL provided in update check result");
                return;
            }

            String latestVersion = result.getLatestVersion();
            if (latestVersion == null || latestVersion.isBlank()) {
                log.info("No latest version provided in update check result");
                return;
            }

            Optional<String> responseProblem = findResponseProblem(result);
            if (responseProblem.isPresent()) {
                log.warn("Refusing update {}: {}", latestVersion, responseProblem.get());
                return;
            }

            if (!isTrustedDownloadUrl(downloadUrl)) {
                log.warn("Refusing to download update from untrusted URL: {}", downloadUrl);
                return;
            }

            StagedUpdate current = stagedUpdate;
            if (current != null && current.version().equals(latestVersion) && Files.exists(current.jar())) {
                log.info("Update {} is already staged", latestVersion);
                hasUpdate = true;
                return;
            }
            if (downloadToStaged(result)) {
                hasUpdate = true;
            }
        } catch (Throwable throwable) {
            log.warn("Update check failed", throwable);
        }
    }

    /**
     * Checks that an update response carries what is needed to verify the download for the running game. A response
     * without a checksum, a size, or this Minecraft version is refused before anything is downloaded.
     *
     * @param result the parsed update API response
     * @return why the response cannot be used, or empty when it can
     */
    private Optional<String> findResponseProblem(UpdateCheckResult result) {
        String sha256 = result.getSha256();
        if (sha256 == null || !SHA256_PATTERN.matcher(sha256).matches()) {
            return Optional.of("missing or malformed sha256");
        }
        if (result.getSize() <= 0 || result.getSize() > MAX_DOWNLOAD_BYTES) {
            return Optional.of("size " + result.getSize() + " is outside the allowed range");
        }
        List<String> minecraftVersions = result.getMinecraft();
        if (minecraftVersions == null || !minecraftVersions.contains(buildInfo.minecraftVersion())) {
            return Optional.of("does not list Minecraft " + buildInfo.minecraftVersion());
        }
        return Optional.empty();
    }

    /**
     * Downloads the update, verifies it, and only then moves it to the staged file. Redirects are followed manually so
     * every hop is checked against the host allowlist, and the download is capped in size and total time. A download
     * whose size, SHA-256 or mod metadata does not match is deleted and never staged.
     *
     * @param result the verified update API response, with a trusted download URL
     * @return true if the update was staged
     * @throws Exception if the download or staging failed
     */
    private boolean downloadToStaged(UpdateCheckResult result) throws Exception {
        String tagName = result.getLatestVersion();
        Path modsDir = modsDirectory();
        Files.createDirectories(modsDir);

        Path temp = Files.createTempFile(modsDir, DOWNLOAD_PREFIX, DOWNLOAD_SUFFIX);
        try {
            long deadlineNanos = System.nanoTime() + DOWNLOAD_TIMEOUT.toNanos();
            String currentUrl = result.getDownloadUrl();
            HttpResponse<InputStream> res = null;
            for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                if (!isTrustedDownloadUrl(currentUrl)) {
                    log.warn("Refusing to follow update download to untrusted URL: {}", currentUrl);
                    Files.deleteIfExists(temp);
                    return false;
                }
                Duration remaining = Duration.ofNanos(deadlineNanos - System.nanoTime());
                if (remaining.isNegative() || remaining.isZero()) {
                    throw new IOException("Update download timed out");
                }
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(currentUrl))
                        .header("User-Agent", userAgent)
                        .timeout(remaining)
                        .GET()
                        .build();
                res = client.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (!REDIRECT_STATUSES.contains(res.statusCode())) {
                    break;
                }
                String location = res.headers().firstValue("Location").orElse(null);
                res.body().close();
                if (location == null || hop == MAX_REDIRECTS) {
                    log.warn("Update download redirect missing or exceeded {} hops", MAX_REDIRECTS);
                    Files.deleteIfExists(temp);
                    return false;
                }
                currentUrl = URI.create(currentUrl).resolve(location).toString();
                res = null;
            }

            try (InputStream inputStream = res.body()) {
                if (res.statusCode() != 200) {
                    log.warn("Failed to download release asset: HTTP {}", res.statusCode());
                    Files.deleteIfExists(temp);
                    return false;
                }
                long declaredLength = res.headers().firstValueAsLong("Content-Length").orElse(-1L);
                if (declaredLength > MAX_DOWNLOAD_BYTES) {
                    log.warn("Update download is too large: {} bytes", declaredLength);
                    Files.deleteIfExists(temp);
                    return false;
                }
                copyBounded(inputStream, temp, deadlineNanos);
            }

            StagedJarVerifier verifier = new StagedJarVerifier(
                    tagName,
                    result.getSha256(),
                    result.getSize(),
                    buildInfo.minecraftVersion(),
                    String.valueOf(Runtime.version().feature())
            );
            Optional<String> downloadProblem = verifier.findProblem(temp);
            if (downloadProblem.isPresent()) {
                log.warn("Refusing to stage update {}: {}", tagName, downloadProblem.get());
                Files.deleteIfExists(temp);
                return false;
            }

            deleteModsFiles(modsDir, name -> name.startsWith(STAGED_PREFIX), "old staged update");

            Path staged = stagedPathFor(modsDir, tagName);
            Files.move(temp, staged, StandardCopyOption.REPLACE_EXISTING);
            stagedUpdate = new StagedUpdate(tagName, staged, verifier);
            log.info("Staged update {} -> {}", tagName, staged);
            return true;
        } catch (Exception exception) {
            try {
                Files.deleteIfExists(temp);
            } catch (Exception cleanupException) {
                log.warn("Could not delete partial download {}", temp, cleanupException);
            }
            throw exception;
        }
    }

    /**
     * Copies a response body to a file, failing as soon as it exceeds the size cap or the deadline passes.
     *
     * @param inputStream  the response body
     * @param target       the file to write, which the caller deletes on failure
     * @param deadlineNanos the {@link System#nanoTime()} after which the copy fails
     * @throws IOException if the body is too large, too slow, or cannot be written
     */
    void copyBounded(InputStream inputStream, Path target, long deadlineNanos) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        try (OutputStream outputStream = Files.newOutputStream(target)) {
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                total += read;
                if (total > MAX_DOWNLOAD_BYTES) {
                    throw new IOException("Update download exceeded " + MAX_DOWNLOAD_BYTES + " bytes");
                }
                if (System.nanoTime() > deadlineNanos) {
                    throw new IOException("Update download timed out");
                }
                outputStream.write(buffer, 0, read);
            }
        }
    }

    /**
     * Applies the update verified this session, after checking its contents again. A file that no longer matches is
     * deleted instead of applied.
     */
    private void applyStaged() {
        StagedUpdate staged = stagedUpdate;
        if (staged == null) {
            return;
        }
        try {
            Optional<String> problem = staged.verifier().findProblem(staged.jar());
            if (problem.isPresent()) {
                log.warn("Discarding staged update {}: {}", staged.version(), problem.get());
                Files.deleteIfExists(staged.jar());
                return;
            }
            applyStagedJar(staged.jar());
        } catch (Throwable throwable) {
            log.warn("Unexpected error applying staged update", throwable);
        }
    }

    /**
     * An update jar that passed verification this session.
     *
     * @param version  the staged version
     * @param jar      the staged file in the mods directory
     * @param verifier re-checks the file just before it is applied
     */
    private record StagedUpdate(String version, Path jar, StagedJarVerifier verifier) {
    }

    private void applyStagedJar(Path staged) {
        if (!Files.exists(staged)) {
            log.warn("Staged file does not exist: {}", staged);
            return;
        }

        if (!modContainerPresent) {
            log.warn("Mod container not found; cannot apply staged update");
            return;
        }

        Path current = install.jarPath().orElse(null);
        if (current == null) {
            log.warn("Current mod path unknown; cannot apply staged update");
            return;
        }

        if (WINDOWS) {
            runWindowsUpdater(staged, current);
            return;
        }

        Path backup = null;
        if (Files.isRegularFile(current)) {
            Path backupCandidate = current.resolveSibling(current.getFileName() + ".old");
            try {
                Files.move(current, backupCandidate, StandardCopyOption.REPLACE_EXISTING);
                backup = backupCandidate;
                log.info("Backed up current mod to {}", backup);
            } catch (Exception exception) {
                log.warn("Failed to back up current mod: {}", current, exception);
            }
        }

        try {
            Files.move(staged, current, StandardCopyOption.REPLACE_EXISTING);
            log.info("Applied staged update: {} -> {}", staged, current);
        } catch (Exception exception) {
            log.error("Failed to apply staged update", exception);
            if (backup != null) {
                try {
                    Files.move(backup, current, StandardCopyOption.REPLACE_EXISTING);
                    log.info("Restored previous mod from {}", backup);
                } catch (Exception restoreException) {
                    log.error("Failed to restore previous mod from {}", backup, restoreException);
                }
            }
        }
    }

    private String escapeBatchPath(String path) {
        return path.replace("%", "%%");
    }

    private void runWindowsUpdater(Path staged, Path current) {
        String stagedText = staged.toString();
        String currentText = current.toString();
        if (stagedText.indexOf('"') >= 0 || currentText.indexOf('"') >= 0) {
            log.error("Refusing to run Windows update helper for path containing a quote");
            return;
        }
        String script = buildWindowsUpdaterScript(stagedText, currentText);
        try {
            Path batchFile = Files.createTempFile("FascinatedUtils-update-", ".bat");
            Files.writeString(batchFile, script, StandardCharsets.UTF_8);
            new ProcessBuilder("cmd", "/c", "start", "", "/min", batchFile.toString()).start();
            log.info("Spawned detached update helper: {} -> {}", staged, current);
        } catch (Exception exception) {
            log.error("Failed to spawn Windows update helper", exception);
        }
    }

    /**
     * Builds the cmd.exe script that moves the staged jar over the installed one, retrying while the old jar is locked.
     * The script is written as UTF-8, so it switches cmd.exe to code page 65001 before it reads any path; otherwise
     * non-ASCII paths are read in the OEM code page and the move fails.
     *
     * @param stagedText the path of the staged jar
     * @param currentText the path of the installed jar to replace
     * @return the batch script text
     */
    String buildWindowsUpdaterScript(String stagedText, String currentText) {
        return "@echo off\r\n"
                + "chcp 65001 >nul\r\n"
                + "set /a attempts=0\r\n"
                + ":retry\r\n"
                + "move /Y \"" + escapeBatchPath(stagedText) + "\" \"" + escapeBatchPath(currentText) + "\" >nul 2>&1 && goto done\r\n"
                + "set /a attempts+=1\r\n"
                + "if %attempts% geq " + WINDOWS_MOVE_ATTEMPTS + " goto done\r\n"
                + "timeout /t 2 /nobreak >nul\r\n"
                + "goto retry\r\n"
                + ":done\r\n"
                + "(goto) 2>nul & del \"%~f0\"\r\n";
    }
}
