package cc.fascinated.fascinatedutils.systems.hud.layout;

import cc.fascinated.fascinatedutils.gui.render.RectCornerRoundMask;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.HudPanelTestFixture;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins which corners of touching HUD panels are squared when seamless panels are on. Each panel is 50x20.
 */
class HudPanelMergerTest {

    @Test
    void panelsTouchingHorizontallySquareTheFacingCornersOfTheLeftPanel() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel left = HudPanelTestFixture.createPanel(host, "left", 0f, 0f, 50f, 20f);
        HudPanel right = HudPanelTestFixture.createPanel(host, "right", 50f, 0f, 50f, 20f);
        HudPanelMerger merger = new HudPanelMerger(HudPanelTestFixture.createSettings());

        merger.update(List.of(left, right), true);

        assertEquals(RectCornerRoundMask.TOP_RIGHT | RectCornerRoundMask.BOTTOM_RIGHT, left.getHudState().getSquaredCornerMask());
        assertEquals(RectCornerRoundMask.TOP_LEFT | RectCornerRoundMask.BOTTOM_LEFT, right.getHudState().getSquaredCornerMask());
    }

    @Test
    void panelsTouchingVerticallySquareTheFacingCornersOfBothPanels() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel upper = HudPanelTestFixture.createPanel(host, "upper", 0f, 0f, 50f, 20f);
        HudPanel lower = HudPanelTestFixture.createPanel(host, "lower", 0f, 20f, 50f, 20f);
        HudPanelMerger merger = new HudPanelMerger(HudPanelTestFixture.createSettings());

        merger.update(List.of(upper, lower), true);

        assertEquals(RectCornerRoundMask.BOTTOM_LEFT | RectCornerRoundMask.BOTTOM_RIGHT, upper.getHudState().getSquaredCornerMask());
        assertEquals(RectCornerRoundMask.TOP_LEFT | RectCornerRoundMask.TOP_RIGHT, lower.getHudState().getSquaredCornerMask());
    }

    @Test
    void differentScalesDoNotMerge() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel left = HudPanelTestFixture.createPanel(host, "left", 0f, 0f, 50f, 20f);
        HudPanel right = HudPanelTestFixture.createPanel(host, "right", 50f, 0f, 50f, 20f);
        right.getHudState().setScale(1.5f);
        HudPanelMerger merger = new HudPanelMerger(HudPanelTestFixture.createSettings());

        merger.update(List.of(left, right), true);

        assertEquals(RectCornerRoundMask.NONE, left.getHudState().getSquaredCornerMask());
        assertEquals(RectCornerRoundMask.NONE, right.getHudState().getSquaredCornerMask());
    }

    @Test
    void disabledMergingClearsPreviouslySquaredCorners() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel left = HudPanelTestFixture.createPanel(host, "left", 0f, 0f, 50f, 20f);
        HudPanel right = HudPanelTestFixture.createPanel(host, "right", 50f, 0f, 50f, 20f);
        HudPanelMerger merger = new HudPanelMerger(HudPanelTestFixture.createSettings());
        merger.update(List.of(left, right), true);

        merger.update(List.of(left, right), false);

        assertEquals(RectCornerRoundMask.NONE, left.getHudState().getSquaredCornerMask());
    }

    @Test
    void seamlessPanelsSettingOffClearsCornersEvenWhenEnabled() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel left = HudPanelTestFixture.createPanel(host, "left", 0f, 0f, 50f, 20f);
        HudPanel right = HudPanelTestFixture.createPanel(host, "right", 50f, 0f, 50f, 20f);
        Settings settings = HudPanelTestFixture.createSettings();
        settings.getSeamlessPanels().setValue(false);
        HudPanelMerger merger = new HudPanelMerger(settings);

        merger.update(List.of(left, right), true);

        assertEquals(RectCornerRoundMask.NONE, left.getHudState().getSquaredCornerMask());
    }

    @Test
    void unchangedLayoutSkipsTheSearchUntilSomethingMoves() {
        HudHostModule host = HudPanelTestFixture.createHost();
        HudPanel left = HudPanelTestFixture.createPanel(host, "left", 0f, 0f, 50f, 20f);
        HudPanel right = HudPanelTestFixture.createPanel(host, "right", 50f, 0f, 50f, 20f);
        HudPanelMerger merger = new HudPanelMerger(HudPanelTestFixture.createSettings());
        merger.update(List.of(left, right), true);
        left.getHudState().setSquaredCornerMask(RectCornerRoundMask.NONE);

        merger.update(List.of(left, right), true);

        assertEquals(RectCornerRoundMask.NONE, left.getHudState().getSquaredCornerMask());
    }
}
