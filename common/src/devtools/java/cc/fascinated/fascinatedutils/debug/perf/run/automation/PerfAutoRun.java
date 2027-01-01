package cc.fascinated.fascinatedutils.debug.perf.run.automation;

import cc.fascinated.fascinatedutils.debug.perf.run.world.PerfWorldScenario;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfRecorder;
import cc.fascinated.fascinatedutils.debug.perf.PerfMode;
import cc.fascinated.fascinatedutils.debug.perf.PerfOut;
import cc.fascinated.fascinatedutils.debug.perf.PerfProperties;
import cc.fascinated.fascinatedutils.debug.perf.PerfSuite;
import cc.fascinated.fascinatedutils.debug.perf.core.snapshot.PerfGcSnapshot;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.debug.perf.manifest.PerfManifest;
import cc.fascinated.fascinatedutils.debug.perf.report.PerfComparison;
import cc.fascinated.fascinatedutils.debug.perf.report.PerfReport;
import cc.fascinated.fascinatedutils.debug.perf.report.PerfResult;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.MixinEnvironment;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Runs the suite headlessly for scripts and agents, driven by JVM system properties.
 *
 * <p>Micro-benchmarks, run on the title screen once loading has finished:
 * <ul>
 *   <li>{@code alumite.perf.run=<label>} runs the micro-benchmarks and saves the report as {@code <label>}</li>
 *   <li>{@code alumite.perf.filter=<text>} (optional) only runs tests whose id contains the text</li>
 * </ul>
 *
 * <p>Headless checks, also run on the title screen:
 * <ul>
 *   <li>{@code alumite.perf.coverage=true} prints the coverage inventory, what covers each entry, the exclusions and
 *       the uncovered list</li>
 *   <li>{@code alumite.perf.compareReports=<before>,<after>} only compares two saved reports (used by
 *       {@code scripts/perf-compare.sh})</li>
 *   <li>{@code alumite.perf.manifest=<file>} writes the runtime manifest as sorted JSON and then closes the game; see
 *       {@link PerfManifest} and {@code scripts/manifest.sh}</li>
 * </ul>
 *
 * <p>Shared by both modes:
 * <ul>
 *   <li>{@code alumite.perf.compare=<baselineLabel>} (optional) also prints a comparison against that saved report</li>
 *   <li>{@code alumite.perf.exit=true} (optional) closes the game when finished</li>
 *   <li>{@code alumite.perf.reportDir=<path>} (optional) reads and writes reports there instead of the config folder</li>
 * </ul>
 *
 * The in-world runs ({@code alumite.perf.scenario=<name>} or {@code alumite.perf.world=<label>}) are described on
 * {@link PerfWorldScenario}; when one is requested the title-screen modes above are skipped. Output is
 * printed to stdout as lines prefixed {@code ALUMITE_PERF}, ending with {@code ALUMITE_PERF_DONE}.
 */
@Slf4j
public class PerfAutoRun {
    public static final PerfAutoRun INSTANCE = new PerfAutoRun();

    private static final int READY_SETTLE_TICKS = 100;

    private int readyTicks;
    private boolean finished;

    /**
     * Subscribes the requested automatic runs.
     */
    public void register() {
        PerfRecorder.INSTANCE.register();
        boolean titleScreenMode = System.getProperty(PerfProperties.RUN) != null || Boolean.getBoolean(PerfProperties.COVERAGE) || System.getProperty(PerfProperties.COMPARE_REPORTS) != null || System.getProperty(PerfProperties.MANIFEST) != null;
        if (titleScreenMode && !PerfMode.isWorldScenario()) {
            FascinatedEventBus.INSTANCE.subscribe(this);
        }
        PerfWorldScenario.INSTANCE.register();
        if (Boolean.getBoolean(PerfProperties.MIXIN_AUDIT)) {
            auditMixins();
        }
    }

    /**
     * Runs Mixin's audit, which force-loads every mixin target that has not loaded yet so Mixin applies its mixins now. A
     * {@code FAILED} line is printed when the audit throws, for example when a target was already loaded without its mixins.
     * Mixin only logs a target it cannot force-load, so the smoke gate also checks the log for Mixin's apply errors.
     */
    private void auditMixins() {
        try {
            MixinEnvironment.getCurrentEnvironment().audit();
            PerfOut.INSTANCE.printAndLog("mixin audit passed");
        } catch (Throwable throwable) {
            PerfOut.INSTANCE.printAndLog("FAILED mixin audit: " + throwable);
        }
    }

    /**
     * Prints a comparison against {@code alumite.perf.compare} when that property is set.
     *
     * @param label the report that was just produced
     */
    public void printComparisonIfRequested(String label) {
        String baseline = System.getProperty(PerfProperties.COMPARE);
        if (baseline != null) {
            printComparison(baseline, label);
        }
    }

    /**
     * Prints the {@code gc.<id>.count} and {@code gc.<id>.timeMs} meta of a report as {@code gc <id> ...} lines.
     *
     * @param report the report whose GC meta to print
     */
    public void printGcLines(PerfReport report) {
        report.meta().forEach((key, value) -> {
            if (PerfGcSnapshot.isCountKey(key)) {
                String resultId = PerfGcSnapshot.resultIdOfCountKey(key);
                PerfOut.INSTANCE.printAndLog("gc " + resultId + " count=" + value + " timeMs=" + report.meta().getOrDefault(PerfGcSnapshot.timeKey(resultId), "?"));
            }
        });
    }

    private void printComparison(String baseline, String label) {
        PerfSuite.INSTANCE.compare(baseline, label).ifPresentOrElse(result -> printResult(baseline, label, result), () -> PerfOut.INSTANCE.printAndLog("compare failed: missing report " + baseline + " or " + label));
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        if (finished) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean ready = !ClientAccess.hasOverlay() && GuiScreens.currentScreen() instanceof TitleScreen;
        readyTicks = ready ? readyTicks + 1 : 0;
        if (readyTicks < READY_SETTLE_TICKS) {
            return;
        }
        finished = true;
        if (Boolean.getBoolean(PerfProperties.COVERAGE)) {
            PerfCoverage.INSTANCE.printToStdout(PerfCoverage.INSTANCE.check());
        }
        String compareReports = System.getProperty(PerfProperties.COMPARE_REPORTS);
        if (compareReports != null) {
            String[] labels = compareReports.split(",");
            if (labels.length == 2) {
                printComparison(labels[0].trim(), labels[1].trim());
            } else {
                PerfOut.INSTANCE.printAndLog("FAILED " + PerfProperties.COMPARE_REPORTS + " must be <before>,<after>, got " + compareReports);
            }
        }
        String manifestPath = System.getProperty(PerfProperties.MANIFEST);
        try {
            if (System.getProperty(PerfProperties.RUN) != null) {
                runMicroBenchmarks();
            }
            if (manifestPath != null) {
                writeManifest(manifestPath);
            }
        } catch (Throwable throwable) {
            log.error("[perf] micro-benchmark run failed", throwable);
            PerfOut.INSTANCE.printAndLog("FAILED run: " + throwable);
        } finally {
            PerfOut.INSTANCE.done();
            if (Boolean.getBoolean(PerfProperties.EXIT) || manifestPath != null) {
                minecraft.execute(minecraft::stop);
            }
        }
    }

    private void writeManifest(String manifestPath) {
        try {
            PerfManifest.INSTANCE.write(Path.of(manifestPath));
            PerfOut.INSTANCE.printAndLog("manifest " + manifestPath);
        } catch (IOException | RuntimeException exception) {
            log.error("[perf] manifest write failed", exception);
            PerfOut.INSTANCE.printAndLog("FAILED manifest: " + exception);
        }
    }

    private void runMicroBenchmarks() {
        String label = System.getProperty(PerfProperties.RUN);
        PerfSuite.RunOutcome outcome = PerfSuite.INSTANCE.run(label, System.getProperty(PerfProperties.FILTER), true);
        for (PerfResult result : outcome.report().results()) {
            PerfOut.INSTANCE.printResult(result);
        }
        printGcLines(outcome.report());
        for (String failure : outcome.failures()) {
            PerfOut.INSTANCE.printAndLog("FAILED " + failure);
        }
        if (outcome.file() != null) {
            PerfOut.INSTANCE.printAndLog("report " + outcome.file());
        }
        printComparisonIfRequested(label);
    }

    private void printResult(String baseline, String label, PerfComparison.Result result) {
        result.warnings().forEach(warning -> PerfOut.INSTANCE.printAndLog("compare warning " + warning));
        for (PerfComparison.Row row : result.rows()) {
            PerfOut.INSTANCE.printAndLog(String.format(Locale.ROOT, "compare %s->%s %s beforeMedianMs=%.6f afterMedianMs=%.6f deltaPercent=%+.1f noisePercent=%.1f pValue=%.4f significant=%b", baseline, label, row.id(), row.beforeMedianMs(), row.afterMedianMs(), row.deltaPercent(), row.noisePercent(), row.pValue(), row.significant()));
        }
        result.onlyInBefore().forEach(id -> PerfOut.INSTANCE.printAndLog("compare only-in-before " + id));
        result.onlyInAfter().forEach(id -> PerfOut.INSTANCE.printAndLog("compare only-in-after " + id));
    }
}
