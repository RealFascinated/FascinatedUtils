package cc.fascinated.fascinatedutils.gui.core.geometry;

import cc.fascinated.fascinatedutils.platform.gui.screen.WindowMetrics;
import lombok.Getter;

import java.util.function.DoubleSupplier;

/**
 * Converts window and pointer coordinates into the screen and HUD canvases, which differ by their scale rules.
 * Built once by the client entrypoint and passed to every class that draws or measures a canvas.
 */
public class UiScale {
    public static final float BASE_SCALE = 2f;
    private static final int MIN_ROOMY_HEIGHT = 480;
    private static final float HEIGHT_PER_SCALE_STEP = 540f;
    private static final float GUI_SCALE_FRACTION = 0.5f;
    /**
     * Shrinks every component of the mod screens below their whole-number step, which alone draws them too big.
     */
    private static final float SCREEN_DENSITY = 0.875f;

    private int cachedWindowWidth = -1;
    private int cachedWindowHeight = -1;
    private int cachedGuiScale = -1;
    private float cachedScreenScale = 1f;

    @Getter
    private final WindowMetrics window;
    private final DoubleSupplier hudScaleSetting;

    /**
     * Creates the scale over the window metrics and the HUD scale setting.
     *
     * @param window          the window metrics the canvases are derived from
     * @param hudScaleSetting the HUD scale setting, read on every HUD canvas query
     */
    public UiScale(WindowMetrics window, DoubleSupplier hudScaleSetting) {
        this.window = window;
        this.hudScaleSetting = hudScaleSetting;
    }

    /**
     * Pixels per UI pixel for mod screens, toasts and the HUD editor controls. Follows Minecraft's GUI scale setting (half of it, rounded to a whole number, then
     * shrunk by {@link #SCREEN_DENSITY}; 1080p GUI scale 4 gives 1.75x) but never drops below a legibility floor that grows
     * with the window height. The HUD canvas does not use this; it uses {@link #hudScale()}. The value is cached until the
     * window size or GUI scale changes.
     *
     * @return framebuffer pixels per screen UI pixel
     */
    public float screenScale() {
        int windowWidth = window.framebufferWidth();
        int windowHeight = window.framebufferHeight();
        int guiScale = window.guiScale();
        if (windowWidth != cachedWindowWidth || windowHeight != cachedWindowHeight || guiScale != cachedGuiScale) {
            cachedScreenScale = computeScreenScale(windowHeight, guiScale);
            cachedWindowWidth = windowWidth;
            cachedWindowHeight = windowHeight;
            cachedGuiScale = guiScale;
        }
        return cachedScreenScale;
    }

    private static float computeScreenScale(int windowHeight, int guiScale) {
        // Legibility floor: a small GUI scale on a tall window would otherwise draw 8 px text. Height / 540 scales
        // up on 1440p and 4K. Steps are whole numbers so the UI does not change size while a window is resized a
        // little. Windows at least MIN_ROOMY_HEIGHT tall prefer at least step 2 (about 25 px text).
        float legibleMinimum = windowHeight / HEIGHT_PER_SCALE_STEP;
        int snapped = Math.round(Math.max(legibleMinimum, guiScale * GUI_SCALE_FRACTION));
        snapped = Math.max(windowHeight >= MIN_ROOMY_HEIGHT ? 2 : 1, snapped);
        // Never draw bigger than vanilla text: one vanilla font pixel is guiScale framebuffer pixels. This cap wins over the floor.
        return Math.min(snapped, guiScale) * SCREEN_DENSITY;
    }

    /**
     * Screen canvas width in screen UI pixels.
     *
     * @return canvas width in UI pixels
     */
    public float screenWidth() {
        return Math.max(1f, window.framebufferWidth() / screenScale());
    }

    /**
     * Screen canvas height in screen UI pixels.
     *
     * @return canvas height in UI pixels
     */
    public float screenHeight() {
        return Math.max(1f, window.framebufferHeight() / screenScale());
    }

    /**
     * Pointer X in screen UI pixels.
     *
     * @return pointer X in UI pixels
     */
    public float screenPointerX() {
        return (float) (window.pointerX() / screenScale());
    }

    /**
     * Pointer Y in screen UI pixels.
     *
     * @return pointer Y in UI pixels
     */
    public float screenPointerY() {
        return (float) (window.pointerY() / screenScale());
    }

    /**
     * Framebuffer pixels per HUD canvas pixel: the base scale of 2 multiplied by the global HUD scale setting.
     *
     * @return framebuffer pixels per HUD UI pixel
     */
    public float hudScale() {
        return BASE_SCALE * (float) hudScaleSetting.getAsDouble();
    }

    /**
     * HUD canvas width: framebuffer width divided by {@link #hudScale()}.
     *
     * @return canvas width in UI pixels
     */
    public float uiWidth() {
        return Math.max(1f, window.framebufferWidth() / hudScale());
    }

    /**
     * HUD canvas height: framebuffer height divided by {@link #hudScale()}.
     *
     * @return canvas height in UI pixels
     */
    public float uiHeight() {
        return Math.max(1f, window.framebufferHeight() / hudScale());
    }

    /**
     * Pointer X in HUD canvas space.
     *
     * @return pointer X in UI pixels
     */
    public float uiPointerX() {
        return (float) (window.pointerX() / hudScale());
    }

    /**
     * Pointer Y in HUD canvas space.
     *
     * @return pointer Y in UI pixels
     */
    public float uiPointerY() {
        return (float) (window.pointerY() / hudScale());
    }

}
