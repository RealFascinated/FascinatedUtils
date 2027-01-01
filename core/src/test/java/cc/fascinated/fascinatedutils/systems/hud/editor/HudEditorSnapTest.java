package cc.fascinated.fascinatedutils.systems.hud.editor;

import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.HudPanelTestFixture;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the HUD editor's snapping of a dragged 40x20 panel on a 200x100 canvas.
 */
class HudEditorSnapTest {
    private static final float CANVAS_WIDTH = 200f;
    private static final float CANVAS_HEIGHT = 100f;
    private static final float WIDGET_WIDTH = 40f;
    private static final float WIDGET_HEIGHT = 20f;

    @Test
    void dragNearTheScreenEdgeSnapsToTheInsetLine() {
        HudEditorSnap.SnapResult result = HudEditorSnap.snapTopLeft(3f, 2f, WIDGET_WIDTH, WIDGET_HEIGHT,
                CANVAS_WIDTH, CANVAS_HEIGHT, List.of(), null);

        assertEquals(5f, result.snappedLeft());
        assertEquals(0f, result.snappedTop());
        assertTrue(result.hasVerticalGuide());
    }

    @Test
    void dragNearAnotherPanelSnapsItsEdgeAgainstThatPanel() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel other = HudPanelTestFixture.createPanel(host, "other", 100f, 0f, 50f, 20f);

        HudEditorSnap.SnapResult result = HudEditorSnap.snapTopLeft(57f, 0f, WIDGET_WIDTH, WIDGET_HEIGHT,
                CANVAS_WIDTH, CANVAS_HEIGHT, List.of(other), null);

        assertEquals(60f, result.snappedLeft());
        assertEquals(100f, result.verticalGuideX());
        assertFalse(result.verticalGuideIsCenter());
    }

    @Test
    void excludedPanelIsNotASnapTarget() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel other = HudPanelTestFixture.createPanel(host, "other", 100f, 0f, 50f, 20f);

        HudEditorSnap.SnapResult result = HudEditorSnap.snapTopLeft(57f, 0f, WIDGET_WIDTH, WIDGET_HEIGHT,
                CANVAS_WIDTH, CANVAS_HEIGHT, List.of(other), other);

        assertEquals(57f, result.snappedLeft());
        assertFalse(result.hasVerticalGuide());
    }

    @Test
    void dragOutsideTheSnapRadiusKeepsItsRawPositionClampedToTheCanvas() {
        HudEditorSnap.SnapResult result = HudEditorSnap.snapTopLeft(300f, 50f, WIDGET_WIDTH, WIDGET_HEIGHT,
                CANVAS_WIDTH, CANVAS_HEIGHT, List.of(), null);

        assertEquals(160f, result.snappedLeft());
        assertEquals(50f, result.snappedTop());
    }
}
