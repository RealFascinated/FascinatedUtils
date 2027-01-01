package cc.fascinated.fascinatedutils.systems.modules.impl.memory.hud;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.timing.BackgroundSampler;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.common.color.Colors;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.memory.MemoryWidget;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.time.Duration;
import java.util.List;

public class MemoryHudPanel extends MiniMessageHudPanel {

    // Reading heap usage can stall for milliseconds, so it never runs on the render thread.
    private final BackgroundSampler<MemoryUsage> heapSampler = new BackgroundSampler<>(
            () -> ManagementFactory.getMemoryMXBean().getHeapMemoryUsage(), Constants.EXECUTORS, Duration.ofMillis(100));

    public MemoryHudPanel(MemoryWidget memoryWidget, TextService textService) {
        super(memoryWidget, textService, "process_memory", HudHostModule.UTILITY_WIDGET_MIN_WIDTH);
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        MemoryUsage heapUsage = heapSampler.latest();
        if (heapUsage == null) {
            return List.of();
        }
        long usedBytes = heapUsage.getUsed();
        long maxBytes = heapUsage.getMax();
        if (maxBytes <= 0L) {
            maxBytes = Runtime.getRuntime().maxMemory();
        }

        long percent = (usedBytes * 100L) / maxBytes;
        String hexColor = Colors.rgbHex(Colors.getGoodBadColor((float) percent / 100, true));
        MemoryWidget.Format fmt = ((MemoryWidget) hudHostModule()).getMemoryFormat().getValue();
        return switch (fmt) {
            case FULL -> {
                ByteUtils.ScaledByteComparison heap = ByteUtils.scaledByteComparison(2, usedBytes, maxBytes);
                List<String> amounts = heap.amounts();
                yield List.of("<%s>%s <grey>/ <white>%s <white>%s".formatted(hexColor, amounts.get(0), amounts.get(1), heap.unit()));
            }
            case PERCENT -> List.of("%s <%s>%s%%".formatted(hudText("memory"), hexColor, percent));
        };
    }
}
