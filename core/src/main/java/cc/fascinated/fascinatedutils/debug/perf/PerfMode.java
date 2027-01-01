package cc.fascinated.fascinatedutils.debug.perf;

/**
 * Reads the JVM properties that put the client into a scripted perf run. The release jar keeps this class so the config
 * can skip its writes during a run; the rest of the harness lives in the devtools source set.
 */
public class PerfMode {
    /**
     * The system property that selects the in-world perf scenario.
     */
    public static final String WORLD_PROPERTY = "alumite.perf.world";

    /**
     * The system property that selects the perf scenario.
     */
    public static final String SCENARIO_PROPERTY = "alumite.perf.scenario";

    /**
     * Reports whether the in-world scenario was requested. While it runs the mod does not write its config on exit, so
     * the scenario cannot overwrite the developer's real profile.
     *
     * @return true when {@code alumite.perf.world} or {@code alumite.perf.scenario} is set
     */
    public static boolean isWorldScenario() {
        return System.getProperty(WORLD_PROPERTY) != null || System.getProperty(SCENARIO_PROPERTY) != null;
    }
}
