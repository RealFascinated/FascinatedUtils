package cc.fascinated.fascinatedutils.platform.gui.texture;

/**
 * An already decoded image owned by the caller until it is handed to the texture sink or closed.
 */
public interface DecodedImage {
    /**
     * Reads the width.
     *
     * @return the width in pixels
     */
    int width();

    /**
     * Reads the height.
     *
     * @return the height in pixels
     */
    int height();

    /**
     * Reads the size of the uncompressed pixel data.
     *
     * @return the number of bytes the pixels occupy in memory
     */
    long byteSize();

    /**
     * Frees the pixels of an image that is discarded without being uploaded. Do not call it after an upload.
     */
    void close();
}
