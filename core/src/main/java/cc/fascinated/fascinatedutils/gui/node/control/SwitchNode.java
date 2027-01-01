package cc.fascinated.fascinatedutils.gui.node.control;

import cc.fascinated.fascinatedutils.common.math.Argb;
import cc.fascinated.fascinatedutils.gui.node.base.ToggleNode;

import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

/**
 * An on/off switch for settings that take effect immediately. The default track is 34 by 19; {@link #setCompact()} shrinks it for rows.
 */
public class SwitchNode extends ToggleNode<SwitchNode> {

    /**
     * Width of the default track.
     */
    public static final int TRACK_WIDTH = 34;
    /**
     * Height of the default track.
     */
    public static final int TRACK_HEIGHT = 19;
    /**
     * Width of the compact track used in list rows.
     */
    public static final int COMPACT_TRACK_WIDTH = 29;
    private static final int COMPACT_TRACK_HEIGHT = 17;
    private static final int KNOB_INSET = 2;
    private static final float SLIDE_SPEED = 14f;
    private static final float KNOB_STRETCH = 5f;

    private int trackWidth = TRACK_WIDTH;
    private int trackHeight = TRACK_HEIGHT;

    /**
     * Shrinks the track to the compact size used inside module rows.
     *
     * @return this switch
     */
    public SwitchNode setCompact() {
        trackWidth = COMPACT_TRACK_WIDTH;
        trackHeight = COMPACT_TRACK_HEIGHT;
        return this;
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return trackWidth;
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return trackHeight;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        UiTheme theme = renderFrame.theme();
        boolean disabled = isDisabled();
        float hover = tickHover(deltaSeconds);
        float knobProgress = tickChecked(deltaSeconds, SLIDE_SPEED);
        float travelStretch = 1f - Math.abs(2f * knobProgress - 1f);
        int trackX = bounds().positionX() + (bounds().width() - trackWidth) / 2;
        int trackY = bounds().positionY() + (bounds().height() - trackHeight) / 2;
        int radius = trackHeight / 2;
        boolean held = !disabled && isPressed() && isHovered();
        int offTrack = held ? theme.switchOffTrackPressed() : Argb.srgbLerp(hover, theme.switchOffTrack(), theme.switchOffTrackHover());
        int onTrack = disabled ? theme.textDisabled() : held ? theme.accentPressed() : Argb.srgbLerp(hover, theme.accent(), theme.accentHover());
        renderFrame.drawRoundedRect(trackX, trackY, trackWidth, trackHeight, radius, Argb.srgbLerp(knobProgress, offTrack, onTrack));
        int knobSize = trackHeight - KNOB_INSET * 2;
        float knobWidth = knobSize + KNOB_STRETCH * travelStretch;
        float knobTravel = trackWidth - KNOB_INSET * 2 - knobSize;
        float knobX = trackX + KNOB_INSET + (knobTravel - (knobWidth - knobSize)) * knobProgress;
        float knobY = trackY + (trackHeight - knobSize) / 2f;
        renderFrame.drawRoundedRect(knobX, knobY, knobWidth, knobSize, knobSize / 2f, Argb.srgbLerp(knobProgress, disabled ? theme.textDisabled() : theme.accent(), theme.onAccent()));
        drawFocusRing(renderFrame, trackX, trackY, trackWidth, trackHeight, radius);
    }
}
