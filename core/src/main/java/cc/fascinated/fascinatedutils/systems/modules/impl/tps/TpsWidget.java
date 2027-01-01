package cc.fascinated.fascinatedutils.systems.modules.impl.tps;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.tps.hud.TpsHudPanel;
import lombok.Getter;

@Getter
public class TpsWidget extends HudHostModule {

    public static final float MAX_TPS = 20f;
    public static final float MIN_WIDTH_WITH_MSPT = 110f;
    private static final int RING_CAPACITY = 60;
    private final BooleanSetting showMspt = BooleanSetting.builder().id("show_mspt").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting useTpsColor = BooleanSetting.builder().id("use_tps_color").defaultValue(true).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();
    private final long[] ringWorldTimes = new long[RING_CAPACITY];
    private final long[] ringNanoTimes = new long[RING_CAPACITY];
    private int ringHead = 0;
    private int ringCount = 0;
    private float lastKnownTps = Float.NaN;
    private float lastKnownMspt = Float.NaN;
    private boolean lastSampleIntegratedServer;


    public TpsWidget(Translator translator, TextService textService) {
        super(translator, textService, ModuleId.TPS_WIDGET, ModUiTextures.ACTIVITY, HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(showMspt);
        addSetting(useTpsColor);
        registerHudPanel(new TpsHudPanel(this, textService));
    }

    private void resetSamples() {
        ringHead = 0;
        ringCount = 0;
        lastKnownTps = Float.NaN;
        lastKnownMspt = Float.NaN;
        lastSampleIntegratedServer = false;
    }

    /**
     * Records one tick's sample from the game state, which the platform tick listener reads each client tick.
     *
     * @param inWorld whether a world is loaded; when false the samples are cleared
     * @param integratedServerMspt the integrated server's average milliseconds per tick, or 0 when there is none
     * @param worldGameTime the loaded world's game time in ticks
     */
    public void updateSamples(boolean inWorld, float integratedServerMspt, long worldGameTime) {
        if (!inWorld) {
            resetSamples();
            return;
        }
        if (integratedServerMspt > 0f) {
            lastKnownMspt = integratedServerMspt;
            lastKnownTps = Math.min(MAX_TPS, 1000f / integratedServerMspt);
            lastSampleIntegratedServer = true;
            return;
        }
        lastSampleIntegratedServer = false;
        long nowNanos = System.nanoTime();

        long prevWorldTime = ringCount > 0 ? ringWorldTimes[(ringHead - 1 + RING_CAPACITY) % RING_CAPACITY] : Long.MIN_VALUE;

        if (worldGameTime < prevWorldTime) {
            resetSamples();
            return;
        }

        if (worldGameTime == prevWorldTime) {
            return;
        }

        ringWorldTimes[ringHead] = worldGameTime;
        ringNanoTimes[ringHead] = nowNanos;
        ringHead = (ringHead + 1) % RING_CAPACITY;
        if (ringCount < RING_CAPACITY) {
            ringCount++;
        }

        if (ringCount < 2) {
            return;
        }

        int oldestIdx = (ringHead - ringCount + RING_CAPACITY) % RING_CAPACITY;
        int newestIdx = (ringHead - 1 + RING_CAPACITY) % RING_CAPACITY;
        long worldTimeDelta = ringWorldTimes[newestIdx] - ringWorldTimes[oldestIdx];
        long nanosDelta = ringNanoTimes[newestIdx] - ringNanoTimes[oldestIdx];

        if (worldTimeDelta <= 0L || nanosDelta <= 0L) {
            return;
        }

        float measuredMspt = (float) (nanosDelta / 1_000_000.0 / worldTimeDelta);
        if (!Float.isFinite(measuredMspt) || measuredMspt <= 0f) {
            return;
        }
        lastKnownMspt = measuredMspt;
        lastKnownTps = Math.min(MAX_TPS, 1000f / measuredMspt);
    }
}
