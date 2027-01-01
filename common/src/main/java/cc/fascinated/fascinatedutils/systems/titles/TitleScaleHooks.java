package cc.fascinated.fascinatedutils.systems.titles;

import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.titles.TitlesModule;
import org.joml.Matrix3x2fStack;

import java.util.Optional;

/**
 * Scales the title and subtitle by the titles module setting. The per-version title element wrapper asks this class for
 * the factor and applies it around the screen centre, which is the pivot vanilla draws the title from, so the scaling is
 * written once for every game version.
 */
public class TitleScaleHooks {
    private static final PerfProbe.Section TITLE = PerfProbe.INSTANCE.section("title.render");

    /**
     * Returns the factor the title and subtitle are scaled by. It is 1 when the titles module is disabled or the setting is
     * at its default.
     *
     * @return the uniform scale factor applied to the title and subtitle
     */
    public float titleScale() {
        long start = TITLE.begin();
        try {
            Optional<TitlesModule> titlesOptional = ModuleRegistry.INSTANCE.getModule(TitlesModule.class);
            if (titlesOptional.isEmpty() || !titlesOptional.get().isEnabled()) {
                return 1.0F;
            }
            SliderSetting scaleTitleAndSubtitle = titlesOptional.get().getScaleTitleAndSubtitle();
            return scaleTitleAndSubtitle.isDefault() ? 1.0F : scaleTitleAndSubtitle.getValue().floatValue();
        } finally {
            TITLE.end(start);
        }
    }

    /**
     * Scales the pose about the screen centre by the titles module factor, so the title is drawn with the same pivot vanilla uses.
     * The pose is pushed by the caller, which must pop it after drawing.
     *
     * @param pose        the pose the title is drawn with
     * @param guiWidth    the scaled GUI width of the screen
     * @param guiHeight   the scaled GUI height of the screen
     */
    public void scaleAroundCentre(Matrix3x2fStack pose, int guiWidth, int guiHeight) {
        float scale = titleScale();
        float centreX = guiWidth / 2;
        float centreY = guiHeight / 2;
        pose.translate(centreX, centreY);
        pose.scale(scale, scale);
        pose.translate(-centreX, -centreY);
    }
}
