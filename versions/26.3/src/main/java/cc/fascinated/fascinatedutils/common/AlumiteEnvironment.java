package cc.fascinated.fascinatedutils.common;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;

public class AlumiteEnvironment {

    public static final String API_BASE_URL = System.getenv().getOrDefault("ALUMITE_API_URL", "https://alumite-api.fascinated.cc");
    public static String userAgent(BuildInfo buildInfo) {
        return "FascinatedUtils/" + buildInfo.modVersion();
    }
}
