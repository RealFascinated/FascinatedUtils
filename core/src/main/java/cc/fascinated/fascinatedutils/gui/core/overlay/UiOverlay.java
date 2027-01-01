package cc.fascinated.fascinatedutils.gui.core.overlay;

import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;


import cc.fascinated.fascinatedutils.gui.core.compose.UiHost;

import cc.fascinated.fascinatedutils.gui.core.compose.UiComposer;

import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import lombok.Setter;
import lombok.experimental.Accessors;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiCanvas;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.gui.screen.WindowMetrics;

import java.util.HashSet;
import java.util.Set;

/**
 * Hosts a node tree that is drawn outside any screen, on top of the game or of an open screen. The overlay owns a
 * {@link UiHost} and one reusable renderer. The owner calls {@link #render} every frame the overlay should be
 * visible; an overlay that was not rendered last frame neither draws nor receives input. Register it with
 * {@link UiOverlays} to let it receive mouse buttons that would otherwise reach the game or a screen.
 *
 * <p>The composed content is placed inside a full-canvas root, so content positions itself with absolute constraints
 * such as {@code pos} or {@code leftRel}. The root itself is transparent to the pointer.
 */
@Accessors(fluent = true, chain = true)
public class UiOverlay {
    private static final long NEVER_RENDERED = Long.MIN_VALUE / 2;
    private static final float OFFSCREEN_POINTER = -1_000_000f;

    private final UiHost host = new UiHost();
    private final UiOverlays overlays;
    private final TextService textService;
    private final WindowMetrics windowMetrics;
    private final Set<InputBinding> capturedButtons = new HashSet<>();
    private PositionedNode<?> contentRoot;
    private UiNode composedContent;
    private AlumiteGuiRenderer renderer;
    private float canvasWidth = 1f;
    private float canvasHeight = 1f;
    private long lastRenderedFrame = NEVER_RENDERED;
    /**
     * Whether literal text uses the mod's GUI font.
     */
    @Setter
    private boolean guiFont;
    /**
     * Whether the overlay consumes mouse buttons that land on its nodes.
     */
    @Setter
    private boolean acceptsInput;

    /**
     * Creates an overlay for a composer. The content it returns is recomposed when its state changes and at least once
     * a second; use {@link #recomposeEveryFrame(boolean)} for content that changes every frame.
     *
     * @param overlays the registry that owns the text service, the UI scale and the frame counter
     * @param composer builds the overlay's content; the returned node is placed inside a full-canvas root
     */
    public UiOverlay(UiOverlays overlays, UiComposer composer) {
        this.overlays = overlays;
        this.textService = overlays.getTextService();
        this.windowMetrics = overlays.getUiScale().getWindow();
        host.setComposer(stateStore -> {
            UiNode content = composer.compose(stateStore);
            // The same content node means nothing changed, so the same root keeps the host from composing again.
            if (content != null && content == composedContent) {
                return contentRoot;
            }
            composedContent = content;
            contentRoot = new PositionedNode<>().full();
            contentRoot.addChild(content);
            return contentRoot;
        });
    }

    /**
     * Makes the overlay call its composer on every frame, for content that may change every frame. A composer that
     * returns the same node it returned last time marks the content unchanged and costs no recomposition.
     *
     * @param recomposeEveryFrame true to call the composer each frame
     * @return this overlay
     */
    public UiOverlay recomposeEveryFrame(boolean recomposeEveryFrame) {
        host.setRecomposeEveryFrame(recomposeEveryFrame);
        return this;
    }

    /**
     * Composes, lays out and draws the overlay on a canvas, and updates hover from the pointer.
     *
     * @param canvas        the bound drawing target
     * @param canvasWidth   canvas width in UI pixels
     * @param canvasHeight  canvas height in UI pixels
     * @param pointerX      pointer X in canvas UI pixels
     * @param pointerY      pointer Y in canvas UI pixels
     * @param deltaSeconds  seconds since the previous frame
     */
    public void render(GuiCanvas canvas, float canvasWidth, float canvasHeight, float pointerX, float pointerY, float deltaSeconds) {
        if (renderer == null) {
            renderer = new AlumiteGuiRenderer(canvas, guiFont, textService);
        }
        else {
            renderer.rebind(canvas, guiFont);
        }
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;
        lastRenderedFrame = overlays.frame();
        boolean pointerAvailable = !windowMetrics.pointerGrabbed();
        float hoverX = pointerAvailable ? pointerX : OFFSCREEN_POINTER;
        float hoverY = pointerAvailable ? pointerY : OFFSCREEN_POINTER;

        renderer.beginFrame(canvasWidth, canvasHeight, windowMetrics.guiScaledWidth(), windowMetrics.guiScaledHeight());
        host.layout(0, 0, Math.round(canvasWidth), Math.round(canvasHeight), renderer);
        if (acceptsInput) {
            host.dispatch(new UiEvent.PointerMove(hoverX, hoverY));
        }
        host.render(renderer, deltaSeconds);
        renderer.endFrame();
    }

    /**
     * Whether this overlay was rendered during the previous or current frame and so has laid-out nodes to hit.
     *
     * @return true when the overlay is live
     */
    boolean isLive() {
        return overlays.frame() - lastRenderedFrame <= 1;
    }

    /**
     * Offers a mouse button press or release to the overlay. A press landing on any of its pointer targets is consumed,
     * and so is the matching release.
     *
     * @param button  the pointer button category
     * @param binding the stable identity of the pointer button
     * @param pressed true for a press, false for a release
     * @return true when the overlay consumed the event and it must not reach the game or a screen
     */
    boolean handleMouseButton(PointerButton button, InputBinding binding, boolean pressed) {
        if (!acceptsInput || !isLive()) {
            return false;
        }
        float pointerX = canvasPointerX();
        float pointerY = canvasPointerY();
        if (pressed) {
            if (windowMetrics.pointerGrabbed()) {
                return false;
            }
            boolean routed = host.dispatch(new UiEvent.PointerPress(pointerX, pointerY, button, binding));
            boolean consumed = routed || host.isOverHitTarget(pointerX, pointerY);
            if (consumed) {
                capturedButtons.add(binding);
            }
            return consumed;
        }
        boolean routed = host.dispatch(new UiEvent.PointerRelease(pointerX, pointerY, button, binding));
        boolean captured = capturedButtons.remove(binding);
        return routed || captured;
    }

    /**
     * Offers a scroll to the overlay.
     *
     * @param delta the vertical scroll amount
     * @return true when a node consumed the scroll
     */
    boolean handleScroll(float delta) {
        if (!acceptsInput || !isLive() || windowMetrics.pointerGrabbed()) {
            return false;
        }
        return host.dispatch(new UiEvent.PointerScroll(canvasPointerX(), canvasPointerY(), delta));
    }

    /**
     * Releases the overlay's nodes and state.
     */
    public void dispose() {
        host.dispose();
    }

    private float canvasPointerX() {
        return (float) windowMetrics.pointerX() * canvasWidth / Math.max(1, windowMetrics.framebufferWidth());
    }

    private float canvasPointerY() {
        return (float) windowMetrics.pointerY() * canvasHeight / Math.max(1, windowMetrics.framebufferHeight());
    }
}
