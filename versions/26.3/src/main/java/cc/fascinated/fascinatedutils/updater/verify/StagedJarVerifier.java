package cc.fascinated.fascinatedutils.updater.verify;

import cc.fascinated.fascinatedutils.Constants;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Decides whether a downloaded update jar may be staged or applied. The file's size and SHA-256 must match what the
 * update API promised, and the mod metadata it declares must match this release and this running game.
 */
public class StagedJarVerifier {
    private static final String MOD_ID = "alumite";
    private static final String METADATA_ENTRY = "fabric.mod.json";
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final int DIGEST_BUFFER_BYTES = 64 * 1024;

    private final String expectedVersion;
    private final String expectedSha256;
    private final long expectedSize;
    private final String minecraftVersion;
    private final String javaVersion;

    /**
     * Creates a verifier for one expected update and the game it must run on.
     *
     * @param expectedVersion the version the jar must declare, as the update API reported it
     * @param expectedSha256  the hex SHA-256 the file must have
     * @param expectedSize    the exact byte length the file must have
     * @param minecraftVersion the running Minecraft version the jar's {@code depends.minecraft} must accept
     * @param javaVersion     the running Java feature version the jar's {@code depends.java} must accept
     */
    public StagedJarVerifier(String expectedVersion, String expectedSha256, long expectedSize, String minecraftVersion, String javaVersion) {
        this.expectedVersion = expectedVersion;
        this.expectedSha256 = expectedSha256;
        this.expectedSize = expectedSize;
        this.minecraftVersion = minecraftVersion;
        this.javaVersion = javaVersion;
    }

    /**
     * Checks the file against every expectation, stopping at the first mismatch.
     *
     * @param jar the downloaded or staged jar
     * @return the reason the jar is unacceptable, or empty when every check passes
     * @throws IOException if the file cannot be read or is not a valid zip archive
     */
    public Optional<String> findProblem(Path jar) throws IOException {
        long actualSize = Files.size(jar);
        if (actualSize != expectedSize) {
            return Optional.of("size " + actualSize + " does not match " + expectedSize);
        }
        String actualSha256 = sha256Hex(jar);
        if (!actualSha256.equalsIgnoreCase(expectedSha256)) {
            return Optional.of("sha256 " + actualSha256 + " does not match " + expectedSha256);
        }
        JsonObject metadata = readMetadata(jar);
        if (metadata == null) {
            return Optional.of("no readable " + METADATA_ENTRY);
        }
        String modId = stringField(metadata, "id");
        if (!MOD_ID.equals(modId)) {
            return Optional.of("mod id " + modId + " is not " + MOD_ID);
        }
        String version = stringField(metadata, "version");
        if (!expectedVersion.equals(version)) {
            return Optional.of("version " + version + " is not " + expectedVersion);
        }
        JsonObject depends = metadata.has("depends") && metadata.get("depends").isJsonObject() ? metadata.getAsJsonObject("depends") : null;
        if (depends == null) {
            return Optional.of("no depends block");
        }
        String minecraftRange = stringField(depends, "minecraft");
        if (minecraftRange == null || !new VersionRange(minecraftRange).matches(minecraftVersion)) {
            return Optional.of("depends.minecraft " + minecraftRange + " does not accept " + minecraftVersion);
        }
        String javaRange = stringField(depends, "java");
        if (javaRange == null || !new VersionRange(javaRange).matches(javaVersion)) {
            return Optional.of("depends.java " + javaRange + " does not accept Java " + javaVersion);
        }
        return Optional.empty();
    }

    /**
     * Computes the lowercase hex SHA-256 of a file.
     *
     * @param jar the file to hash
     * @return the hex digest
     * @throws IOException if the file cannot be read
     */
    private static String sha256Hex(Path jar) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Every Java runtime provides SHA-256", exception);
        }
        try (InputStream inputStream = Files.newInputStream(jar);
             DigestInputStream digestStream = new DigestInputStream(inputStream, digest)) {
            byte[] buffer = new byte[DIGEST_BUFFER_BYTES];
            while (digestStream.read(buffer) != -1) {
                // The digest updates as the stream is read.
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Reads {@code fabric.mod.json} from the jar.
     *
     * @param jar the jar to read
     * @return the parsed metadata, or null if the entry is missing or is not a JSON object
     * @throws IOException if the archive cannot be read
     */
    private static JsonObject readMetadata(Path jar) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(METADATA_ENTRY);
            if (entry == null) {
                return null;
            }
            String text;
            try (InputStream entryStream = zip.getInputStream(entry)) {
                text = new String(entryStream.readAllBytes(), StandardCharsets.UTF_8);
            }
            // The source file is saved with a byte order mark, which the JSON parser rejects.
            text = text.replace(BYTE_ORDER_MARK, "");
            JsonElement parsed = Constants.GSON.fromJson(text, JsonElement.class);
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
        }
    }

    /**
     * Reads a string member of a JSON object.
     *
     * @param object the object to read
     * @param name   the member name
     * @return the string value, or null if the member is missing or not a string
     */
    private static String stringField(JsonObject object, String name) {
        JsonElement element = object.get(name);
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString() ? element.getAsString() : null;
    }
}
