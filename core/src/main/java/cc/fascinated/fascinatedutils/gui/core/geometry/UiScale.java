package cc.fascinated.fascinatedutils.gui.core.geometry;

import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.platform.gui.screen.WindowMetrics;
import lombok.Getter;

import java.util.function.DoubleSupplier;

/**
 * Converts window and pointer coordinates into the screen and HUD canvases, which differ by their scale rules.
 * Built once by the client entrypoint and passed to every class that draws or measures a canvas.
 */
public class UiScale {
    public static final float BASE_SCALE = 2f;
    /**
     * Height of a vanilla button in GUI-scaled pixels.
     */
    private static final float VANILLA_BUTTON_HEIGHT = 20f;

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
     * Pixels per UI pixel for mod screens, toasts and the HUD editor controls. Follows Minecraft's GUI scale so that a
     * control of {@link UiMetrics#CONTROL_HEIGHT} is exactly as tall as a vanilla button at every setting. The HUD canvas
     * does not use this; it uses {@link #hudScale()}.
     *
     * @return framebuffer pixels per screen UI pixel
     */
    public float screenScale() {
        return window.guiScale() * VANILLA_BUTTON_HEIGHT / UiMetrics.CONTROL_HEIGHT;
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
