package cc.fascinated.fascinatedutils.updater.verify;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

class StagedJarVerifierTest {
    private static final String VERSION = "26.3-abc123";
    private static final String MINECRAFT = "26.3";
    private static final String JAVA = "25";
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String VALID_METADATA = """
            {"schemaVersion":1,"id":"alumite","version":"26.3-abc123","depends":{"minecraft":"26.3","java":">=25"}}""";

    @TempDir
    Path temporaryDirectory;

    @Test
    void acceptsJarWhoseMetadataMatches() throws IOException {
        Path jar = writeJar("valid.jar", BYTE_ORDER_MARK + VALID_METADATA);

        Assertions.assertEquals(Optional.empty(), verifierFor(jar, VERSION).findProblem(jar));
    }

    @Test
    void rejectsWrongHash() throws IOException {
        Path jar = writeJar("hash.jar", VALID_METADATA);
        StagedJarVerifier verifier = new StagedJarVerifier(VERSION, "0".repeat(64), Files.size(jar), MINECRAFT, JAVA);

        assertRejected(verifier.findProblem(jar));
    }

    @Test
    void rejectsTruncatedJar() throws IOException {
        Path jar = writeJar("full.jar", VALID_METADATA);
        StagedJarVerifier verifier = verifierFor(jar, VERSION);
        Path truncated = temporaryDirectory.resolve("truncated.jar");
        byte[] bytes = Files.readAllBytes(jar);
        Files.write(truncated, Arrays.copyOf(bytes, bytes.length / 2));

        assertRejected(verifier.findProblem(truncated));
    }

    @Test
    void rejectsWrongModId() throws IOException {
        Path jar = writeJar("id.jar", VALID_METADATA.replace("\"alumite\"", "\"other\""));

        assertRejected(verifierFor(jar, VERSION).findProblem(jar));
    }

    @Test
    void rejectsWrongVersion() throws IOException {
        Path jar = writeJar("version.jar", VALID_METADATA);

        assertRejected(verifierFor(jar, "26.2-abc123").findProblem(jar));
    }

    @Test
    void rejectsWrongMinecraftRange() throws IOException {
        Path jar = writeJar("minecraft.jar", VALID_METADATA.replace("\"26.3\"", "\"26.2\""));

        assertRejected(verifierFor(jar, VERSION).findProblem(jar));
    }

    @Test
    void rejectsWrongJavaRange() throws IOException {
        Path jar = writeJar("java.jar", VALID_METADATA.replace(">=25", ">=26"));

        assertRejected(verifierFor(jar, VERSION).findProblem(jar));
    }

    @Test
    void versionRangeMatchesFabricStyleRequirements() {
        Assertions.assertTrue(new VersionRange("26.3").matches("26.3.0"));
        Assertions.assertFalse(new VersionRange("26.3").matches("26.2"));
        Assertions.assertTrue(new VersionRange(">=25").matches("26"));
        Assertions.assertFalse(new VersionRange(">=25").matches("24"));
        Assertions.assertTrue(new VersionRange(">=26.1 <=26.3").matches("26.2"));
        Assertions.assertFalse(new VersionRange(">=26.1 <=26.3").matches("26.4"));
        Assertions.assertTrue(new VersionRange("*").matches("anything"));
        Assertions.assertFalse(new VersionRange("").matches("25"));
        Assertions.assertFalse(new VersionRange("~26.3").matches("26.3"));
    }

    private void assertRejected(Optional<String> problem) {
        Assertions.assertTrue(problem.isPresent(), "expected the jar to be rejected");
    }

    private StagedJarVerifier verifierFor(Path jar, String expectedVersion) throws IOException {
        return new StagedJarVerifier(expectedVersion, sha256Hex(jar), Files.size(jar), MINECRAFT, JAVA);
    }

    private Path writeJar(String fileName, String metadataText) throws IOException {
        Path jar = temporaryDirectory.resolve(fileName);
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("fabric.mod.json"));
            zip.write(metadataText.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return jar;
    }

    private static String sha256Hex(Path jar) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
