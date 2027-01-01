package cc.fascinated.fascinatedutils.debug.integration;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class IntegrationOut {
    public static final IntegrationOut INSTANCE = new IntegrationOut();

    public static final String PREFIX = "ALUMITE_INTEGRATION ";
    public static final String DONE_MARKER = "ALUMITE_INTEGRATION_DONE";

    /**
     * Prints one line to stdout only.
     *
     * @param line the line, without the prefix
     */
    public void print(String line) {
        System.out.println(PREFIX + line);
    }

    /**
     * Prints one line to stdout and mirrors it to the client log.
     *
     * @param line the line, without the prefix
     */
    public void printAndLog(String line) {
        print(line);
        log.info("[integration] {}", line);
    }

    /**
     * Prints the end-of-run marker that the scripts wait for.
     */
    public void done() {
        System.out.println(DONE_MARKER);
    }
}
