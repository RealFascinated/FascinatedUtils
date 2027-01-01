package cc.fascinated.fascinatedutils.systems.hud.anchor;

public enum HUDWidgetAnchor {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, TOP, BOTTOM, LEFT, RIGHT, CENTER;

    /**
     * Reference X in screen space used to pick the nearest anchor from a widget center (pixels).
     *
     * @param canvasWidth logical canvas width
     * @return reference X
     */
    public float referenceX(float canvasWidth) {
        return switch (this) {
            case TOP_LEFT, BOTTOM_LEFT, LEFT -> 0f;
            case TOP_RIGHT, BOTTOM_RIGHT, RIGHT -> canvasWidth;
            case TOP, BOTTOM, CENTER -> canvasWidth * 0.5f;
        };
    }

    /**
     * Reference Y in screen space used to pick the nearest anchor from a widget center (pixels).
     *
     * @param canvasHeight logical canvas height
     * @return reference Y
     */
    public float referenceY(float canvasHeight) {
        return switch (this) {
            case TOP_LEFT, TOP_RIGHT, TOP -> 0f;
            case BOTTOM_LEFT, BOTTOM_RIGHT, BOTTOM -> canvasHeight;
            case LEFT, RIGHT, CENTER -> canvasHeight * 0.5f;
        };
    }

    /**
     * Horizontal alignment for panel content: left-edge widgets grow toward +X, right-edge toward -X, and the center
     * column uses centered text blocks.
     *
     * @return the content alignment
     */
    public HudHorizontalAlignment horizontalAlignment() {
        return switch (this) {
            case TOP_LEFT, BOTTOM_LEFT, LEFT -> HudHorizontalAlignment.LEFT;
            case TOP_RIGHT, BOTTOM_RIGHT, RIGHT -> HudHorizontalAlignment.RIGHT;
            case TOP, BOTTOM, CENTER -> HudHorizontalAlignment.CENTER;
        };
    }

    /**
     * Whether the editor's scale handle sits on the right edge of a widget with this anchor.
     *
     * @return false for right anchors, so the handle faces away from the anchored edge
     */
    public boolean scaleHandleOnRight() {
        return switch (this) {
            case TOP_RIGHT, BOTTOM_RIGHT, RIGHT -> false;
            case TOP_LEFT, BOTTOM_LEFT, TOP, BOTTOM, LEFT, CENTER -> true;
        };
    }

    /**
     * Whether the editor's scale handle sits on the bottom edge of a widget with this anchor.
     *
     * @return false for bottom anchors, so the handle faces away from the anchored edge
     */
    public boolean scaleHandleOnBottom() {
        return switch (this) {
            case BOTTOM_LEFT, BOTTOM_RIGHT, BOTTOM -> false;
            case TOP_LEFT, TOP_RIGHT, TOP, LEFT, RIGHT, CENTER -> true;
        };
    }
}
