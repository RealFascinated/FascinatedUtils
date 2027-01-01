package cc.fascinated.fascinatedutils.systems.modules.impl.systemcpu;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.timing.BackgroundSampler;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.systemcpu.hud.SystemCpuUsageHudPanel;
import com.sun.management.OperatingSystemMXBean;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.lang.management.ManagementFactory;
import java.time.Duration;

@Getter
public class SystemCpuUsageWidget extends HudHostModule {
    private final BooleanSetting useCpuColor = BooleanSetting.builder().id("use_cpu_color").defaultValue(true).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();
    private final OperatingSystemMXBean operatingSystemBean;
    // Reading the CPU load can take tens of milliseconds, so it never runs on the render thread.
    @Getter(AccessLevel.NONE)
    private final BackgroundSampler<Float> cpuSampler = new BackgroundSampler<>(this::sampleSystemCpuPercent, Constants.EXECUTORS, Duration.ofSeconds(1));

    public SystemCpuUsageWidget(Translator translator, TextService textService) {
        super(translator, textService, ModuleId.SYSTEM_CPU_USAGE_WIDGET, ModUiTextures.CPU, HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(useCpuColor);
        this.operatingSystemBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        registerHudPanel(new SystemCpuUsageHudPanel(this, textService));
    }

    /**
     * The latest CPU reading, taken off the calling thread about once a second.
     *
     * @return the system CPU usage in percent, {@code NaN} when unavailable, or {@code null} before the first reading
     */
    public @Nullable Float latestSystemCpuPercent() {
        return cpuSampler.latest();
    }

    private float sampleSystemCpuPercent() {
        double cpuLoad = operatingSystemBean.getCpuLoad();
        if (Double.isFinite(cpuLoad) && cpuLoad >= 0d) {
            return (float) (cpuLoad * 100d);
        }
        double loadAverage = operatingSystemBean.getSystemLoadAverage();
        if (loadAverage >= 0d && Double.isFinite(loadAverage)) {
            int processorCount = Math.max(1, operatingSystemBean.getAvailableProcessors());
            return (float) ((loadAverage * 100d) / processorCount);
        }
        return Float.NaN;
    }
}
