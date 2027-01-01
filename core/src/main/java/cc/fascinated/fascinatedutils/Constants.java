package cc.fascinated.fascinatedutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class Constants {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * Shared worker pool for background I/O such as texture decoding, screenshot clipboard copies and auth requests.
     */
    public static final ExecutorService EXECUTORS = Executors.newFixedThreadPool(4, Thread.ofPlatform().name("Alumite-worker-", 1).daemon(true).factory());

    /**
     * Shared scheduler for delayed and periodic tasks such as token refresh and the McUtils timers.
     */
    public static final ScheduledExecutorService SCHEDULED_POOL = Executors.newScheduledThreadPool(4, Thread.ofPlatform().name("Alumite-scheduler-", 1).daemon(true).factory());
}
