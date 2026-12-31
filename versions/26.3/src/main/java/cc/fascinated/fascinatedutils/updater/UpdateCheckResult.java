package cc.fascinated.fascinatedutils.updater;

import lombok.Getter;

import java.util.List;

@Getter
public class UpdateCheckResult {
    private String latestVersion;
    private boolean upToDate;
    private String downloadUrl;
    /**
     * Lowercase or uppercase hex SHA-256 of the jar the download URL serves.
     */
    private String sha256;
    /**
     * Exact byte length of the jar the download URL serves.
     */
    private long size;
    /**
     * Minecraft versions the jar targets; the client only installs a jar listing its own version.
     */
    private List<String> minecraft;
}
