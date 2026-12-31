package cc.fascinated.fascinatedutils.systems.hud.anchor;

import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.HudPanelTestFixture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins how a HUD panel resolves its anchor and offset into a position, and how a dragged position is captured back
 * into an anchor. Canvas is 200x100 and the panel is 50x20 throughout.
 */
class HudPanelAnchorTest {
    private static final float CANVAS_WIDTH = 200f;
    private static final float CANVAS_HEIGHT = 100f;

    @Test
    void topLeftUsesOffsetAsPosition() {
        HudHostModule host = HudPanelTestFixture.createHost();
        var panel = HudPanelTestFixture.createPanel(host, "anchor", 0f, 0f, 50f, 20f);
        panel.getHudState().setHudAnchor(HUDWidgetAnchor.TOP_LEFT);
        panel.getHudState().setAnchorOffsetX(7f);
        panel.getHudState().setAnchorOffsetY(3f);

        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);

        assertEquals(7f, panel.getHudState().getPositionX());
        assertEquals(3f, panel.getHudState().getPositionY());
    }

    @Test
    void rightAndBottomAnchorsMeasureOffsetFromTheFarEdge() {
        HudHostModule host = HudPanelTestFixture.createHost();
        var panel = HudPanelTestFixture.createPanel(host, "anchor", 0f, 0f, 50f, 20f);
        panel.getHudState().setAnchorOffsetX(7f);
        panel.getHudState().setAnchorOffsetY(3f);

        panel.getHudState().setHudAnchor(HUDWidgetAnchor.TOP_RIGHT);
        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);
        assertEquals(143f, panel.getHudState().getPositionX());
        assertEquals(3f, panel.getHudState().getPositionY());

        panel.getHudState().setHudAnchor(HUDWidgetAnchor.BOTTOM_LEFT);
        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);
        assertEquals(7f, panel.getHudState().getPositionX());
        assertEquals(77f, panel.getHudState().getPositionY());

        panel.getHudState().setHudAnchor(HUDWidgetAnchor.BOTTOM_RIGHT);
        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);
        assertEquals(143f, panel.getHudState().getPositionX());
        assertEquals(77f, panel.getHudState().getPositionY());
    }

    @Test
    void centerAnchorCentresThePanelPlusOffset() {
        HudHostModule host = HudPanelTestFixture.createHost();
        var panel = HudPanelTestFixture.createPanel(host, "anchor", 0f, 0f, 50f, 20f);
        panel.getHudState().setHudAnchor(HUDWidgetAnchor.CENTER);
        panel.getHudState().setAnchorOffsetX(4f);
        panel.getHudState().setAnchorOffsetY(-2f);

        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);

        assertEquals(79f, panel.getHudState().getPositionX());
        assertEquals(38f, panel.getHudState().getPositionY());
    }

    @Test
    void bottomAnchorWithoutRightAlignmentIsLeftAlignedFromTheCentre() {
        HudHostModule host = HudPanelTestFixture.createHost();
        var panel = HudPanelTestFixture.createPanel(host, "anchor", 0f, 0f, 50f, 20f);
        panel.getHudState().setHudAnchor(HUDWidgetAnchor.BOTTOM);
        panel.getHudState().setBottomAnchorRightAligned(false);
        panel.getHudState().setAnchorOffsetX(10f);
        panel.getHudState().setAnchorOffsetY(3f);

        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);

        assertEquals(110f, panel.getHudState().getPositionX());
        assertEquals(77f, panel.getHudState().getPositionY());
    }

    @Test
    void resolvedPositionIsClampedToTheCanvas() {
        HudHostModule host = HudPanelTestFixture.createHost();
        var panel = HudPanelTestFixture.createPanel(host, "anchor", 0f, 0f, 50f, 20f);
        panel.getHudState().setHudAnchor(HUDWidgetAnchor.TOP_LEFT);
        panel.getHudState().setAnchorOffsetX(500f);
        panel.getHudState().setAnchorOffsetY(-5f);

        panel.applyHudAnchorToPosition(CANVAS_WIDTH, CANVAS_HEIGHT);

        assertEquals(150f, panel.getHudState().getPositionX());
        assertEquals(0f, panel.getHudState().getPositionY());
    }

    @Test
    void capturingANearbyPositionPicksTheClosestAnchorAndRecomputesOffsets() {
        HudHostModule host = HudPanelTestFixture.createHost();
        var panel = HudPanelTestFixture.createPanel(host, "anchor", 150f, 80f, 50f, 20f);

        panel.captureNearestHudAnchorFromPosition(CANVAS_WIDTH, CANVAS_HEIGHT);

        assertEquals(HUDWidgetAnchor.BOTTOM_RIGHT, panel.getHudState().getHudAnchor());
        assertEquals(0f, panel.getHudState().getAnchorOffsetX());
        assertEquals(0f, panel.getHudState().getAnchorOffsetY());
    }
}
