package cc.fascinated.fascinatedutils.systems.modules.impl.speed;

import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftPlayerView;
import cc.fascinated.fascinatedutils.platform.client.PlayerView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.systems.hud.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.speed.hud.SpeedHudPanel;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

@Getter
public class SpeedWidget extends HudHostModule {

    private static final int BUFFER_SIZE = 20;
    private static final double MAX_TICK_DISTANCE = 16.0;
    private static final ClientView CLIENT_VIEW = new MinecraftClientView();
    private static final PlayerView PLAYER_VIEW = new MinecraftPlayerView();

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


    public SpeedWidget(Translator translator) {
        super(translator, ModuleId.SPEED_WIDGET, "speed", "Speed", HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(includeVertical);
        addSetting(showPeak);
        addSetting(showAverage);
        registerHudPanel(new SpeedHudPanel(this));
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        if (!CLIENT_VIEW.inWorld() || !PLAYER_VIEW.present()) {
            reset();
            return;
        }
        double playerX = PLAYER_VIEW.x();
        double playerY = PLAYER_VIEW.y();
        double playerZ = PLAYER_VIEW.z();
        int playerGeneration = PLAYER_VIEW.generation();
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
