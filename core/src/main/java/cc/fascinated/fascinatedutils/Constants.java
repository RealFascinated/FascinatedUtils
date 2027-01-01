package cc.fascinated.fascinatedutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class Constants {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * Shared worker pool for background I/O such as texture decoding, screenshot clipboard copies and auth requests.
     */
    public static final ExecutorService EXECUTORS = Executors.newFixedThreadPool(4, daemonThreadFactory("Alumite-worker-"));

    /**
     * Shared scheduler for delayed and periodic tasks such as token refresh and the McUtils timers.
     */
    public static final ScheduledExecutorService SCHEDULED_POOL = Executors.newScheduledThreadPool(4, daemonThreadFactory("Alumite-scheduler-"));

    /**
     * Creates a thread factory for the shared pools. Threads are daemons so an unfinished task never keeps the JVM alive on quit.
     *
     * @param namePrefix the prefix for thread names, followed by a running number
     * @return a factory producing named daemon threads
     */
    private static ThreadFactory daemonThreadFactory(String namePrefix) {
        AtomicInteger threadCount = new AtomicInteger();
        return (runnable) -> {
            Thread thread = new Thread(runnable, namePrefix + threadCount.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
