package cc.fascinated.fascinatedutils.systems.screenshot;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.gui.toast.Toast;
import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import cc.fascinated.fascinatedutils.Constants;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;

import javax.imageio.ImageIO;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;

@Getter
@Slf4j
public class Screenshot {
    private final String name;
    private final Path path;
    private final Instant createdAt;
    private final long size;
    @Getter(AccessLevel.NONE)
    private final TextureManager textureManager;

    /**
     * Reads the file's attributes and keeps the texture manager that loads its thumbnail.
     *
     * @param path           the screenshot file
     * @param textureManager the texture manager that loads and releases the thumbnail
     */
    @SneakyThrows
    public Screenshot(Path path, TextureManager textureManager) {
        this.name = path.getFileName().toString();
        this.path = path;
        this.textureManager = textureManager;

        BasicFileAttributes attributes = Files.readAttributes(this.path, BasicFileAttributes.class);
        if (!attributes.isRegularFile()) {
            throw new IOException(path + " is not a regular file");
        }
        this.createdAt = attributes.creationTime().toInstant();
        this.size = attributes.size();
    }

    /**
     * Gets the texture for this screenshot.
     *
     * @return the loaded texture, or {@code null} while it is still loading
     */
    public TextureManager.LoadedTexture getTexture(int maxHeight) {
        return textureManager.getLocal(path, maxHeight);
    }

    /**
     * Frees every thumbnail cached for this screenshot file, for example after the file is deleted.
     */
    public void releaseTexture() {
        textureManager.invalidateLocal(path);
    }

    /**
     * Copies this screenshot image to the system clipboard.
     */
    public void copyToClipboard(Translator translator, ToastManager toastManager) {
        Constants.EXECUTORS.execute(() -> {
            try {
                BufferedImage img = ImageIO.read(path.toFile());
                if (img == null) {
                    log.warn("Failed to decode screenshot {} for clipboard copy", path);
                    return;
                }
                Transferable transferable = new Transferable() {
                    @Override
                    public DataFlavor[] getTransferDataFlavors() {
                        return new DataFlavor[]{DataFlavor.imageFlavor};
                    }

                    @Override
                    public boolean isDataFlavorSupported(DataFlavor flavor) {
                        return DataFlavor.imageFlavor.equals(flavor);
                    }

                    @Override
                    public @NonNull Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
                        if (!isDataFlavorSupported(flavor)) throw new UnsupportedFlavorException(flavor);
                        return img;
                    }
                };
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(transferable, null);
                Toast.show(toastManager).icon(ModUiTextures.COPY.texture()).message(translator.translate("alumite.screenshot.copied")).send();
            } catch (Exception exception) {
                log.warn("Failed to copy screenshot {} to clipboard", path, exception);
            }
        });
    }
}
