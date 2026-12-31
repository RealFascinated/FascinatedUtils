package cc.fascinated.fascinatedutils.updater;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.ModInstall;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

class UpdaterStagingTest {

    @TempDir
    Path gameDirectory;

    @Test
    void startupDeletesStagedFilesFromEarlierSessions() throws IOException {
        Path modsDirectory = Files.createDirectories(gameDirectory.resolve("mods"));
        Path staleStaged = Files.writeString(modsDirectory.resolve("FascinatedUtils-update-1.21.11-abc.staged"), "stale");
        Path legacyJar = Files.writeString(modsDirectory.resolve("FascinatedUtils-update-26.2-def.jar"), "legacy");
        Path partialDownload = Files.writeString(modsDirectory.resolve("FascinatedUtils-download-123.part"), "partial");
        Path otherMod = Files.writeString(modsDirectory.resolve("sodium.jar"), "other");

        createUpdater().cleanLeftoverFiles();

        Assertions.assertFalse(Files.exists(staleStaged));
        Assertions.assertFalse(Files.exists(legacyJar));
        Assertions.assertFalse(Files.exists(partialDownload));
        Assertions.assertTrue(Files.exists(otherMod));
    }

    @Test
    void refusesUntrustedHostsAndRedirects() {
        Updater updater = createUpdater();

        Assertions.assertTrue(updater.isTrustedDownloadUrl("https://github.com/owner/repo/releases/download/a.jar"));
        Assertions.assertTrue(updater.isTrustedDownloadUrl("https://release-assets.githubusercontent.com/a.jar"));
        Assertions.assertFalse(updater.isTrustedDownloadUrl("http://github.com/owner/repo/releases/download/a.jar"));
        Assertions.assertFalse(updater.isTrustedDownloadUrl("https://github.com.evil.example/a.jar"));
        Assertions.assertFalse(updater.isTrustedDownloadUrl("https://evil.example/a.jar"));
        String redirect = URI.create("https://github.com/owner/repo/releases/download/a.jar").resolve("//evil.example/a.jar").toString();
        Assertions.assertFalse(updater.isTrustedDownloadUrl(redirect));
    }

    @Test
    void rejectsBodyOverFiftyMebibytes() throws IOException {
        Updater updater = createUpdater();
        Path target = gameDirectory.resolve("body.part");
        InputStream endless = new InputStream() {
            @Override
            public int read() {
                return 0;
            }

            @Override
            public int read(byte[] buffer, int offset, int length) {
                Arrays.fill(buffer, offset, offset + length, (byte) 0);
                return length;
            }
        };

        Assertions.assertThrows(IOException.class, () -> updater.copyBounded(endless, target, System.nanoTime() + Duration.ofMinutes(1).toNanos()));
    }

    @Test
    void windowsUpdaterScriptSwitchesToUtf8BeforeReadingPaths() {
        String script = createUpdater().buildWindowsUpdaterScript("C:\\Games\\Mods\\Ülker\\staged.jar", "C:\\Games\\Mods\\Ülker\\FascinatedUtils.jar");

        Assertions.assertTrue(script.startsWith("@echo off\r\nchcp 65001 >nul\r\n"));
    }

    private Updater createUpdater() {
        BuildInfo buildInfo = new BuildInfo("1.0.0", "26.3", false);
        return new Updater(buildInfo, new ModInstall(gameDirectory, gameDirectory, Optional.empty()), true);
    }
}
