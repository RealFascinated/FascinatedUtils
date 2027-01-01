package cc.fascinated.fascinatedutils.gui.node.control;

import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.node.base.InteractiveNode;

import cc.fascinated.fascinatedutils.gui.anim.AnimHandle;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

public class SliderNode extends InteractiveNode<SliderNode> {

    private static final int TRACK_HEIGHT = 4;
    private static final int THUMB_SIZE = 10;
    // Pixels the thumb grows by when hovered (3) and pressed (1).
    private static final int MAX_THUMB_GROWTH = 4;
    // The thumb's travel is inset by half the largest growth on each side, so a fully grown thumb stays inside bounds.
    private static final int THUMB_TRAVEL_INSET = MAX_THUMB_GROWTH / 2;
    private static final int DEFAULT_STEP_COUNT = 100;
    private static final double SHIFT_STEP_MULTIPLIER = 10.0;

    private final double min;
    private final double max;
    private final DoubleSupplier valueSupplier;
    private final DoubleConsumer onChange;
    private Runnable onCommit = () -> {};
    private final AnimHandle activeAnim = new AnimHandle(0f);
    private double step;

    /**
     * Creates a horizontal slider.
     *
     * @param min           lowest selectable value
     * @param max           highest selectable value
     * @param valueSupplier supplies the current value each frame
     * @param onChange      receives the value, snapped to the step, whenever the user changes it
     */
    public SliderNode(double min, double max, DoubleSupplier valueSupplier, DoubleConsumer onChange) {
        this.min = min;
        this.max = max;
        this.valueSupplier = valueSupplier;
        this.onChange = onChange;
        this.step = (max - min) / DEFAULT_STEP_COUNT;
    }

    /**
     * Sets the granularity values snap to and the amount a single arrow key press changes the value by.
     *
     * @param step the step, ignored when not positive
     * @return this slider
     */
    public SliderNode setStep(double step) {
        if (step > 0.0) {
            this.step = step;
        }
        return this;
    }

    public SliderNode setOnCommit(Runnable onCommit) {
        this.onCommit = onCommit == null ? () -> {} : onCommit;
        return this;
    }

    @Override
    protected void inheritAnimationState(UiNode previous) {
        activeAnim.snap(((SliderNode) previous).activeAnim.value());
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return THUMB_SIZE + MAX_THUMB_GROWTH + 2 * FOCUS_RING_OFFSET;
    }

    @Override
    public boolean onKeyPress(UiEvent.KeyPress event) {
        if (isDisabled()) {
            return false;
        }
        double multiplier = (event.modifiers() & Modifiers.SHIFT) != 0 ? SHIFT_STEP_MULTIPLIER : 1.0;
        double nextValue;
        switch (event.key()) {
            case LEFT, DOWN -> nextValue = valueSupplier.getAsDouble() - step * multiplier;
            case RIGHT, UP -> nextValue = valueSupplier.getAsDouble() + step * multiplier;
            case HOME -> nextValue = min;
            case END -> nextValue = max;
            default -> {
                return false;
            }
        }
        onChange.accept(snap(nextValue));
        onCommit.run();
        return true;
    }

    @Override
    public boolean onPointerPress(UiEvent.PointerPress event) {
        if (event.button() != PointerButton.LEFT || isDisabled()) {
            return false;
        }
        applyPointer(event.pointerX());
        return true;
    }

    @Override
    public boolean onPointerMove(float pointerX, float pointerY) {
        if (!isPressed()) {
            return false;
        }
        applyPointer(pointerX);
        return true;
    }

    @Override
    public boolean onPointerRelease(float pointerX, float pointerY, PointerButton button) {
        if (button == PointerButton.LEFT && isPressed()) {
            onCommit.run();
        }
        return false;
    }

    private void applyPointer(float pointerX) {
        float usableWidth = thumbTravel(bounds().width());
        float fraction = Math.clamp((pointerX - bounds().positionX() - THUMB_TRAVEL_INSET - THUMB_SIZE / 2f) / usableWidth, 0f, 1f);
        onChange.accept(snap(min + fraction * (max - min)));
    }

    /**
     * Returns how far the thumb's base box can travel across a slider of the given width.
     *
     * @param width the slider width in pixels
     * @return the travel distance in pixels, at least one
     */
    private static int thumbTravel(int width) {
        return Math.max(1, width - THUMB_SIZE - MAX_THUMB_GROWTH);
    }

    /**
     * Rounds a value to the nearest step counted from the minimum and clamps it to the range, so repeated key steps
     * never accumulate floating point error.
     */
    private double snap(double rawValue) {
        double steps = Math.round((limitSliderValue(rawValue) - min) / step);
        return limitSliderValue(min + steps * step);
    }

    private double limitSliderValue(double value) {
        if (Double.isNaN(max) || Double.compare(min, max) > 0) {
            return value < min ? min : Math.min(value, max);
        }
        return Math.clamp(value, min, max);
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        int positionX = bounds().positionX();
        int positionY = bounds().positionY();
        int width = bounds().width();
        int height = bounds().height();
        boolean disabled = isDisabled();

        double range = max - min;
        float fraction = range <= 0.0 ? 0f : Math.clamp((float) ((valueSupplier.getAsDouble() - min) / range), 0f, 1f);
        int usableWidth = thumbTravel(width);
        int thumbX = positionX + THUMB_TRAVEL_INSET + Math.round(fraction * usableWidth);
        int trackY = positionY + (height - TRACK_HEIGHT) / 2;
        int thumbY = positionY + (height - THUMB_SIZE) / 2;
        int accent = disabled ? renderFrame.theme().textDisabled() : renderFrame.theme().accent();

        renderFrame.drawRoundedRect(positionX, trackY, width, TRACK_HEIGHT, TRACK_HEIGHT / 2f, renderFrame.theme().surfaceActive());
        renderFrame.drawRoundedRect(positionX, trackY, thumbX - positionX + THUMB_SIZE / 2f, TRACK_HEIGHT, TRACK_HEIGHT / 2f, accent);
        activeAnim.target((isPressed() || isHovered()) && !disabled ? 1f : 0f);
        activeAnim.tick(deltaSeconds);
        float active = activeAnim.value();
        int thumbColor = disabled ? renderFrame.theme().textDisabled() : renderFrame.theme().textPrimary();
        float thumbSize = THUMB_SIZE + 3f * active + (isPressed() ? 1f : 0f);
        float thumbOffset = (THUMB_SIZE - thumbSize) / 2f;
        drawFocusRing(renderFrame, positionX, positionY, width, height, height / 2f);
        renderFrame.drawRoundedRect(thumbX + thumbOffset, thumbY + thumbOffset, thumbSize, thumbSize, thumbSize / 2f, thumbColor);
    }
}
