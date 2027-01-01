package cc.fascinated.fascinatedutils.systems.modules.impl.speed;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.speed.hud.SpeedHudPanel;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

@Getter
public class SpeedWidget extends HudHostModule {

    private static final int BUFFER_SIZE = 20;
    private static final double MAX_TICK_DISTANCE = 16.0;
    private final ClientView clientView;
    private final PlayerView playerView;

    private final BooleanSetting includeVertical = BooleanSetting.builder().id("include_vertical").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting showPeak = BooleanSetting.builder().id("show_peak").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting showAverage = BooleanSetting.builder().id("show_average").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();

    private final float[] speedBuffer = new float[BUFFER_SIZE];
    private int bufferHead = 0;
    private int bufferCount = 0;
    private boolean hasLastPosition = false;
    private double lastX;
    private double lastY;
    private double lastZ;
    private int lastPlayerGeneration;
    private float currentSpeed = Float.NaN;


    public SpeedWidget(Translator translator, ClientView clientView, PlayerView playerView, TextService textService) {
        super(translator, textService, ModuleId.SPEED_WIDGET, ModUiTextures.BOLT, HudDefaults.builder().build());
        this.clientView = clientView;
        this.playerView = playerView;
        addAppearanceSettings(true);
        addSetting(includeVertical);
        addSetting(showPeak);
        addSetting(showAverage);
        registerHudPanel(new SpeedHudPanel(this, textService));
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        if (!clientView.inWorld() || !playerView.present()) {
            reset();
            return;
        }
        double playerX = playerView.x();
        double playerY = playerView.y();
        double playerZ = playerView.z();
        int playerGeneration = playerView.generation();
        if (!hasLastPosition || playerGeneration != lastPlayerGeneration) {
            // New player instance (respawn) or level (dimension change): the position delta is not movement.
            lastPlayerGeneration = playerGeneration;
            hasLastPosition = true;
            lastX = playerX;
            lastY = playerY;
            lastZ = playerZ;
            return;
        }
        double dx = playerX - lastX;
        double dy = includeVertical.isEnabled() ? (playerY - lastY) : 0.0;
        double dz = playerZ - lastZ;
        double fullDeltaSquared = dx * dx + (playerY - lastY) * (playerY - lastY) + dz * dz;
        lastX = playerX;
        lastY = playerY;
        lastZ = playerZ;
        if (fullDeltaSquared > MAX_TICK_DISTANCE * MAX_TICK_DISTANCE) {
            // Teleport: ignore this sample.
            return;
        }
        float speed = (float) (Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0);
        currentSpeed = speed;
        speedBuffer[bufferHead] = speed;
        bufferHead = (bufferHead + 1) % BUFFER_SIZE;
        if (bufferCount < BUFFER_SIZE) {
            bufferCount++;
        }
    }

    private void reset() {
        hasLastPosition = false;
        currentSpeed = Float.NaN;
        bufferCount = 0;
        bufferHead = 0;
    }

    public float sampledPeakSpeed() {
        float peak = 0f;
        int start = (bufferHead - bufferCount + BUFFER_SIZE) % BUFFER_SIZE;
        for (int index = 0; index < bufferCount; index++) {
            float value = speedBuffer[(start + index) % BUFFER_SIZE];
            if (value > peak) {
                peak = value;
            }
        }
        return peak;
    }

    public float sampledAverageSpeed() {
        float sum = 0f;
        int start = (bufferHead - bufferCount + BUFFER_SIZE) % BUFFER_SIZE;
        for (int index = 0; index < bufferCount; index++) {
            sum += speedBuffer[(start + index) % BUFFER_SIZE];
        }
        return sum / bufferCount;
    }
}
