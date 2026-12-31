package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.client.thread.MainThread;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.texture.DecodedImage;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureSink;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.gui.core.geometry.PixelSize;

import lombok.extern.slf4j.Slf4j;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.RemovalCause;
import com.google.common.hash.Hashing;

@Slf4j
public class TextureManager {

    // Decoded images take width * height * 4 bytes of native memory plus VRAM; 64M pixels is about 256 MB.
    private static final long MAX_IMAGE_PIXELS = 64L * 1024 * 1024;
    private static final long FAILURE_RETRY_MILLIS = TimeUnit.MINUTES.toMillis(1);

    private final TextureSink textureSink;
    private final GuiAssets guiAssets;
    private final MainThread mainThread;

    // Resolved once per (path, height) so the per-frame lookup does not rebuild the cache id string.
    private final Map<LocalRequest, LocalKey> localKeys = new ConcurrentHashMap<>();
    private final Set<String> inFlight = ConcurrentHashMap.newKeySet();
    // Failed id -> time of failure; a failed texture is retried after FAILURE_RETRY_MILLIS.
    private final Map<String, Long> failedAtMillis = new ConcurrentHashMap<>();

    private final Cache<String, RegisteredTexture> textures;

    /**
     * Creates a texture manager that hands decoded images to the given sink.
     *
     * @param textureSink decodes images and registers and releases the textures on the client thread
     * @param guiAssets   hands out the texture handles that the loaded textures expose
     * @param mainThread  runs the registration of decoded images on the client thread
     */
    public TextureManager(TextureSink textureSink, GuiAssets guiAssets, MainThread mainThread) {
        this.textureSink = textureSink;
        this.guiAssets = guiAssets;
        this.mainThread = mainThread;
        this.textures = CacheBuilder.newBuilder()
                .expireAfterAccess(30, TimeUnit.MINUTES)
                .maximumWeight(512 * 1024 * 1024L) // 512 MB cap
                .weigher((String textureKey, RegisteredTexture texture) -> (int) Math.min(texture.loaded().size(), Integer.MAX_VALUE))
                .removalListener(notification -> {
                    // Skip release for REPLACED: the new texture's registerTexture() already called
                    // mc.getTextureManager().register(), which closes the old DynamicTexture. Calling
                    // release() here would destroy the newly registered texture, permanently breaking it.
                    if (notification.getValue() != null && notification.getCause() != RemovalCause.REPLACED) {
                        textureSink.release(notification.getValue().assetId());
                        inFlight.remove(notification.getKey());
                        failedAtMillis.remove(notification.getKey());
                    }
                })
                .build();
    }

    /**
     * Returns the loaded texture for the given local file path, or {@code null} if not yet loaded.
     *
     * <p>Uses the absolute path string as the cache key. Kicks off a background read on first call; the texture
     * becomes available once it is registered on the Minecraft main thread.</p>
     *
     * @param path      local file to load
     * @param maxHeight maximum pixel height to downscale to while preserving aspect ratio; {@code 0} disables
     * @return the cached texture, or {@code null} while still loading
     */
    public LoadedTexture getLocal(Path path, int maxHeight) {
        LocalKey key = localKeys.computeIfAbsent(new LocalRequest(path, Math.max(0, maxHeight)), LocalKey::create);
        return getOrSchedule(key.cacheId(), () -> loadLocalFile(key, path, maxHeight));
    }

    /**
     * Frees every cached texture (at any downscale height) loaded from the given file, for example after the file is deleted.
     *
     * @param path local file whose textures should be released
     */
    public void invalidateLocal(Path path) {
        for (Map.Entry<LocalRequest, LocalKey> entry : localKeys.entrySet()) {
            if (entry.getKey().path().equals(path)) {
                localKeys.remove(entry.getKey());
                textures.invalidate(entry.getValue().cacheId());
            }
        }
    }

    private LoadedTexture getOrSchedule(String id, Runnable task) {
        RegisteredTexture cached = textures.getIfPresent(id);
        if (cached != null) {
            return cached.loaded();
        }
        Long failedAt = failedAtMillis.get(id);
        if (failedAt != null) {
            if (System.currentTimeMillis() - failedAt < FAILURE_RETRY_MILLIS) {
                return null;
            }
            failedAtMillis.remove(id);
        }
        if (inFlight.add(id)) {
            Constants.EXECUTORS.execute(task);
        }
        return null;
    }

    private void markFailed(String id) {
        failedAtMillis.put(id, System.currentTimeMillis());
    }

    /**
     * Rejects an image whose decoded size would exceed {@link #MAX_IMAGE_PIXELS}, reading only its header so a
     * small file that expands to a huge bitmap is never decoded.
     *
     * @param bytes encoded image data
     * @throws IOException if the format is unsupported or the image is too large
     */
    private void requireWithinPixelBudget(byte[] bytes) throws IOException {
        try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = stream == null ? Collections.emptyIterator() : ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IOException("Unsupported or unreadable image format");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > MAX_IMAGE_PIXELS) {
                    throw new IOException("Image is too large (" + reader.getWidth(0) + "x" + reader.getHeight(0) + ")");
                }
            } finally {
                reader.dispose();
            }
        }
    }

    public long loadedTextures() {
        return textures.size();
    }

    public long loadedTextureTotalSize() {
        return textures.asMap().values().stream()
                .mapToLong(texture -> texture.loaded().size())
                .sum();
    }

    /**
     * Hands a decoded image to the texture sink on the main thread and records the texture as loaded. The sink owns
     * the image from the upload on, even when the upload fails, so the caller must not close it afterwards.
     *
     * <p>Must be called on the main thread.</p>
     *
     * @param id    the cache id the texture is stored under
     * @param asset the texture asset name the sink registers the image under
     * @param image the decoded image to upload
     */
    private void registerTexture(String id, AssetId asset, DecodedImage image) {
        // Read before the upload: the sink closes the image once it has uploaded it.
        long byteSize = image.byteSize();
        PixelSize pixelSize = new PixelSize(image.width(), image.height());
        textureSink.upload(asset, image);
        textures.put(id, new RegisteredTexture(asset, new LoadedTexture(guiAssets.texture(asset), byteSize, pixelSize)));
    }

    private void loadLocalFile(LocalKey key, Path path, int maxHeight) {
        String id = key.cacheId();
        DecodedImage image = null;
        try {
            byte[] bytes = Files.readAllBytes(path);
            requireWithinPixelBudget(bytes);
            image = textureSink.decode(bytes, maxHeight);
            DecodedImage finalImage = image;
            AssetId asset = new AssetId(BuildInfo.MOD_ID, key.texturePath());
            mainThread.execute(() -> {
                try {
                    registerTexture(id, asset, finalImage);
                } catch (RuntimeException exception) {
                    markFailed(id);
                    log.error("Failed to register local attachment {}", path, exception);
                } finally {
                    inFlight.remove(id);
                }
            });
            image = null;
        } catch (IOException | RuntimeException exception) {
            markFailed(id);
            log.error("Failed to load local attachment {}", path, exception);
        } finally {
            cleanupBackgroundTask(id, image);
        }
    }

    private void cleanupBackgroundTask(String id, DecodedImage image) {
        if (image != null) {
            image.close();
        }
        if (failedAtMillis.containsKey(id)) {
            inFlight.remove(id);
        }
    }

    private record LocalRequest(Path path, int maxHeight) {}

    /**
     * Cache id and texture path for a local file request. The texture path is a SHA-256 of the id, so distinct
     * files and heights never share a registered texture.
     */
    private record LocalKey(String cacheId, String texturePath) {
        private static LocalKey create(LocalRequest request) {
            String cacheId = "local:" + request.path().toAbsolutePath() + (request.maxHeight() > 0 ? "@" + request.maxHeight() : "");
            return new LocalKey(cacheId, "local-attachment/" + Hashing.sha256().hashString(cacheId, StandardCharsets.UTF_8));
        }
    }

    private record RegisteredTexture(AssetId assetId, LoadedTexture loaded) {}

    public record LoadedTexture(TextureRef id, long size, PixelSize pixelSize) {}
}
