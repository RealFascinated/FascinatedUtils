package cc.fascinated.fascinatedutils.debug.perf.tests.text;

import cc.fascinated.fascinatedutils.debug.perf.core.registry.PerfTest;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;

import java.util.List;
import java.util.Locale;

/**
 * TextService.miniMessage on text it has not seen, cycling through more distinct strings than its cache holds,
 * so every call pays the real MiniMessage parse and Adventure to native conversion (the path every HUD label and the
 * tab ping label take on a cache miss).
 */
public class MiniMessageParsePerfTest extends PerfTest {
    private static final int DISTINCT_STRINGS = 4096;

    private final String[] inputs = new String[DISTINCT_STRINGS];
    private MinecraftTextService textService;
    private int nextInput;
    private TextLine lastResult;

    public MiniMessageParsePerfTest() {
        super("renderer.minimessage_parse", "TextService.miniMessage on uncached gradient/colour text", 50, 2_000);
    }

    @Override
    public void setup() {
        for (int index = 0; index < DISTINCT_STRINGS; index++) {
            inputs[index] = String.format(Locale.ROOT, "<gradient:#ff5555:#55ffff>Row %d</gradient> <gray>(<white>%d</white> ms)</gray>", index, index % 300);
        }
        textService = new MinecraftTextService();
    }

    @Override
    public void runOnce() {
        lastResult = textService.miniMessage(inputs[nextInput]);
        nextInput = (nextInput + 1) % DISTINCT_STRINGS;
    }

    @Override
    public List<String> covers() {
        return List.of(PerfCoverage.renderer("text"), PerfCoverage.common("collection"));
    }
}
