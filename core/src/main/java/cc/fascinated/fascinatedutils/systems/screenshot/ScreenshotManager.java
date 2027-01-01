package cc.fascinated.fascinatedutils.systems.screenshot;

import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
public class ScreenshotManager {
    /**
     * Kept sorted newest first on insert, so readers never need to sort.
     */
    private static final List<Screenshot> SCREENSHOTS = new CopyOnWriteArrayList<>();
    private static final List<Screenshot> SCREENSHOTS_VIEW = Collections.unmodifiableList(SCREENSHOTS);

    /**
     * Loads the screenshots already saved in the game's screenshots folder. Reads every file's attributes, so call it off
     * the render thread.
     *
     * @param screenshotPath the screenshots folder
     * @param textureManager the texture manager that loads the thumbnails of the screenshots
     */
    public static void init(Path screenshotPath, TextureManager textureManager) {
        File[] screenshotFiles = screenshotPath.toFile().listFiles();
        if (screenshotFiles == null) {
            return;
        }

        List<Screenshot> loaded = new ArrayList<>(screenshotFiles.length);
        for (File file : screenshotFiles) {
            String lowerName = file.getName().toLowerCase(Locale.ROOT);
            if (!lowerName.endsWith(".png") && !lowerName.endsWith(".jpg") && !lowerName.endsWith(".jpeg")) {
                continue;
            }
            Path filePath = file.toPath();
            try {
                // The constructor reads the file attributes once, and fails for anything that is not a readable file.
                loaded.add(new Screenshot(filePath, textureManager));
            } catch (Exception exception) {
                log.warn("Failed to load screenshot {}: {}", filePath, exception.toString());
            }
        }
        publish(loaded);
    }

    /**
     * Adds the scanned screenshots in one step, skipping any taken and added while the scan ran.
     */
    private static synchronized void publish(List<Screenshot> loaded) {
        Set<Path> added = new HashSet<>();
        SCREENSHOTS.forEach(screenshot -> added.add(screenshot.getPath()));
        loaded.removeIf(screenshot -> added.contains(screenshot.getPath()));
        SCREENSHOTS.addAll(loaded);
        SCREENSHOTS.sort(Comparator.comparing(Screenshot::getCreatedAt).reversed());
    }

    /**
     * Adds a screenshot, keeping the list ordered newest first.
     *
     * @param screenshot the screenshot to add
     */
    public static synchronized void addScreenshot(Screenshot screenshot) {
        // The startup scan may already have listed this file.
        SCREENSHOTS.removeIf(existing -> existing.getPath().equals(screenshot.getPath()));
        int low = 0;
        int high = SCREENSHOTS.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (SCREENSHOTS.get(middle).getCreatedAt().isBefore(screenshot.getCreatedAt())) {
                high = middle;
            }
            else {
                low = middle + 1;
            }
        }
        SCREENSHOTS.add(low, screenshot);
    }

    /**
     * Deletes the screenshot file, drops it from the list and frees its cached texture.
     *
     * @param screenshot the screenshot to delete
     */
    public static synchronized void delete(Screenshot screenshot) {
        try {
            Files.deleteIfExists(screenshot.getPath());
        } catch (IOException exception) {
            log.warn("Failed to delete screenshot {}: {}", screenshot.getPath(), exception.toString());
            return;
        }
        SCREENSHOTS.remove(screenshot);
        screenshot.releaseTexture();
    }

    /**
     * Lists the screenshots newest first.
     *
     * @return a live, unmodifiable view; no copy or sort happens per call
     */
    public static List<Screenshot> getScreenshots() {
        return SCREENSHOTS_VIEW;
    }
}
