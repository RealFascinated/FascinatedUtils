package cc.fascinated.fascinatedutils.systems.chat.translate;

import cc.fascinated.fascinatedutils.Constants;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Translates chat messages through the Alumite translation server. Messages are sent to {@code translate.fascinated.cc}, so
 * this must only run while the user has opted in to chat translation. Messages that are already in the target language are
 * detected locally and never sent, and results are cached so a repeated message is not sent again.
 */
@Slf4j
public class ChatTranslator {
    /**
     * The endpoint that detects the source language and translates a message.
     */
    private static final URI TRANSLATE_URI = URI.create("https://translate.fascinated.cc/translate");
    /**
     * Messages longer than this are not sent, which keeps requests small and stops long pastes from being translated.
     */
    private static final int MAXIMUM_TEXT_LENGTH = 5000;
    /**
     * Detections below this confidence percentage are treated as unreliable and left untranslated.
     */
    private static final double MINIMUM_CONFIDENCE = 50.0;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    private final LocalLanguageDetector languageDetector = new LocalLanguageDetector();
    private final HtmlRuns htmlRuns = new HtmlRuns();
    @Getter
    private final TranslationCache translationCache = new TranslationCache();
    @Getter
    private final TranslationStatistics statistics = new TranslationStatistics();
    private final TranslationRequestQueue requestQueue;
    private final ServerPoster serverPoster;
    /**
     * Requests that are in flight, keyed by what they translate, so identical messages share one request.
     */
    private final ConcurrentMap<PendingKey, CompletableFuture<TranslationResult>> pendingRequests = new ConcurrentHashMap<>();

    /**
     * Creates a translator that sends its requests to the translation server over HTTP.
     */
    public ChatTranslator() {
        this.serverPoster = this::postOverHttp;
        this.requestQueue = new TranslationRequestQueue(System::nanoTime, TranslationRequestQueue::scheduleAfter);
    }

    /**
     * Creates a translator that posts its requests through the given poster, so tests can replace the network.
     *
     * @param serverPoster the poster that sends a JSON request body to the translation server
     */
    public ChatTranslator(ServerPoster serverPoster) {
        this(serverPoster, new TranslationRequestQueue(System::nanoTime, TranslationRequestQueue::scheduleAfter));
    }

    /**
     * Creates a translator with the given poster and request queue, so tests can control the clock and the scheduled sends.
     *
     * @param serverPoster the poster that sends a JSON request body to the translation server
     * @param requestQueue the queue that paces the requests sent through the poster
     */
    ChatTranslator(ServerPoster serverPoster, TranslationRequestQueue requestQueue) {
        this.serverPoster = serverPoster;
        this.requestQueue = requestQueue;
    }

    /**
     * Translates a plain message into the target language without blocking the calling thread. Messages already in the target
     * language and messages with a cached result are answered without a request.
     *
     * @param text     the message to translate
     * @param target   the language to translate into
     * @param priority the queue the request waits in when the request limit is reached
     * @return a future completing with the outcome, which is never a failure exception
     */
    public CompletableFuture<TranslationResult> translate(String text, TranslationLanguage target, TranslationPriority priority) {
        return translate(TranslationFormat.TEXT, List.of(text), target, priority);
    }

    /**
     * Translates a message made of runs of text, where each run keeps its own style. The runs are sent as HTML, one span per run,
     * so the server keeps them apart. The local language check and the cache see the runs joined as plain text.
     *
     * @param runs     the runs of text in the order they appear in the message, each run without its style
     * @param target   the language to translate into
     * @param priority the queue the request waits in when the request limit is reached
     * @return a future completing with the outcome, where the translated HTML has one span per run numbered as they were sent
     */
    public CompletableFuture<TranslationResult> translateHtmlRuns(List<String> runs, TranslationLanguage target, TranslationPriority priority) {
        return translate(TranslationFormat.HTML, runs, target, priority);
    }

    /**
     * Runs the local language check on a message and requests its translation when it is not already in the target language.
     * Any failure along the way completes the future with {@link TranslationResult.Failed} instead of an exception.
     *
     * @param format   the markup the runs are sent in
     * @param runs     the runs of text of the message
     * @param target   the language to translate into
     * @param priority the queue the request waits in when the request limit is reached
     * @return a future completing with the outcome
     */
    private CompletableFuture<TranslationResult> translate(TranslationFormat format, List<String> runs, TranslationLanguage target, TranslationPriority priority) {
        String plainText = String.join("", runs);
        if (plainText.isBlank() || plainText.length() > MAXIMUM_TEXT_LENGTH) {
            statistics.recordSkipped();
            return CompletableFuture.completedFuture(new TranslationResult.Untranslated());
        }

        // Starting from a completed future turns a language check that throws synchronously into a failed result.
        return CompletableFuture.completedFuture(plainText)
                .thenCompose((text) -> languageDetector.isAlreadyInAsync(text, target))
                .thenCompose((alreadyIn) -> {
                    if (alreadyIn) {
                        statistics.recordSkipped();
                        return CompletableFuture.<TranslationResult>completedFuture(new TranslationResult.Untranslated());
                    }
                    return requestTranslation(format, runs, target, priority);
                })
                .exceptionally((throwable) -> {
                    log.warn("Chat translation failed: {}", throwable.toString());
                    statistics.recordFailed();
                    return new TranslationResult.Failed();
                });
    }

    /**
     * Answers a message from the cache, from a request already in flight for the same message and target, or by asking the
     * translation server. Only messages that are not already in the target language reach this method. A joined caller shares
     * the in-flight request's result and is counted as a cached hit, so only the real request counts as sent.
     *
     * @param format   the markup the runs are sent in
     * @param runs     the runs of text of the message
     * @param target   the language to translate into
     * @param priority the queue the request waits in when the request limit is reached
     * @return a future completing with the outcome
     */
    private CompletableFuture<TranslationResult> requestTranslation(TranslationFormat format, List<String> runs, TranslationLanguage target, TranslationPriority priority) {
        String sentText = format == TranslationFormat.HTML ? htmlRuns.build(runs) : String.join("", runs);
        Optional<Optional<String>> cachedTranslation = translationCache.find(target, format, sentText);
        if (cachedTranslation.isPresent()) {
            statistics.recordCachedHit();
            return CompletableFuture.completedFuture(resultOf(cachedTranslation.get()));
        }

        PendingKey pendingKey = new PendingKey(target, format, sentText);
        CompletableFuture<TranslationResult> ownFuture = new CompletableFuture<>();
        // Registered before the post starts, so a reply that arrives immediately still finds and removes this entry.
        CompletableFuture<TranslationResult> inFlightFuture = pendingRequests.putIfAbsent(pendingKey, ownFuture);
        if (inFlightFuture != null) {
            statistics.recordCachedHit();
            return inFlightFuture;
        }

        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("q", sentText);
        requestBody.addProperty("source", "auto");
        requestBody.addProperty("target", target.getCode());
        requestBody.addProperty("format", format.getCode());
        String requestJson = Constants.GSON.toJson(requestBody);

        requestQueue.submit(priority, () -> {
            statistics.recordSent();
            // thenCompose turns a post that throws synchronously into a failed future instead of an escaping exception.
            return CompletableFuture.completedFuture(requestJson).thenCompose(serverPoster::post);
        })
                .thenApply((reply) -> interpretReply(format, runs, target, sentText, reply))
                .exceptionally((throwable) -> {
                    log.warn("Chat translation failed: {}", throwable.toString());
                    statistics.recordFailed();
                    return new TranslationResult.Failed();
                })
                .whenComplete((result, throwable) -> {
                    // The cache is already stored above, so removing the entry first leaves no gap for a duplicate request.
                    pendingRequests.remove(pendingKey, ownFuture);
                    ownFuture.complete(result);
                });
        return ownFuture;
    }

    /**
     * Reads a translation server reply into an outcome, and caches the outcome when it is an answer rather than a failure.
     *
     * @param format   the markup the runs were sent in
     * @param runs     the runs of text of the message
     * @param target   the language the message was translated into
     * @param sentText the message as it was sent, which keys the cache
     * @param reply    the server's reply
     * @return the outcome of the request
     */
    private TranslationResult interpretReply(TranslationFormat format, List<String> runs, TranslationLanguage target, String sentText, ServerReply reply) {
        if (reply.statusCode() != 200) {
            log.warn("Chat translation server responded with status {}", reply.statusCode());
            statistics.recordFailed();
            return new TranslationResult.Failed();
        }
        Optional<DetectedTranslation> detectedTranslation = parseResponse(reply.body());
        if (detectedTranslation.isEmpty()) {
            statistics.recordFailed();
            return new TranslationResult.Failed();
        }
        // A reply that lost a run's span cannot be rebuilt run by run, so it is a failure and is not cached.
        Optional<String> translatedPlainText = plainTextOf(format, detectedTranslation.get().translatedText(), runs.size());
        if (translatedPlainText.isEmpty()) {
            log.warn("Chat translation reply had malformed run spans");
            statistics.recordFailed();
            return new TranslationResult.Failed();
        }
        Optional<String> translation = translationFor(detectedTranslation.get(), translatedPlainText.get(), target, String.join("", runs));
        translationCache.store(target, format, sentText, translation);
        return resultOf(translation);
    }

    /**
     * Turns a translation that was found or decided on into an outcome.
     *
     * @param translation the translated text, or empty when the message should be shown as it was sent
     * @return the translated outcome, or the untranslated outcome when there is no text
     */
    private static TranslationResult resultOf(Optional<String> translation) {
        return translation.<TranslationResult>map(TranslationResult.Translated::new).orElseGet(TranslationResult.Untranslated::new);
    }

    /**
     * Sends a JSON request body to the translation server over HTTP.
     *
     * @param requestBody the JSON request body
     * @return a future completing with the server's status code and body
     */
    private CompletableFuture<ServerReply> postOverHttp(String requestBody) {
        HttpRequest request = HttpRequest.newBuilder(TRANSLATE_URI)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply((response) -> new ServerReply(response.statusCode(), response.body()));
    }

    /**
     * Reads the fields of a translation server response.
     *
     * @param body the raw JSON response body
     * @return the detected language and translation, or empty when the body is malformed
     */
    Optional<DetectedTranslation> parseResponse(String body) {
        JsonObject root;
        try {
            root = Constants.GSON.fromJson(body, JsonObject.class);
        } catch (JsonParseException exception) {
            log.warn("Chat translation response was not valid JSON: {}", exception.toString());
            return Optional.empty();
        }
        JsonObject detectedLanguage = root == null ? null : root.getAsJsonObject("detectedLanguage");
        if (detectedLanguage == null || !root.has("translatedText") || !detectedLanguage.has("language") || !detectedLanguage.has("confidence")) {
            log.warn("Chat translation response was missing fields");
            return Optional.empty();
        }
        return Optional.of(new DetectedTranslation(
                detectedLanguage.get("language").getAsString(),
                detectedLanguage.get("confidence").getAsDouble(),
                root.get("translatedText").getAsString()
        ));
    }

    /**
     * Reads the plain text of a translation reply. A plain reply is its own text, while an HTML reply is the text of its spans.
     *
     * @param format     the markup the reply was requested in
     * @param translated the translated text from the reply
     * @param runCount   the number of runs the request was sent with
     * @return the plain text of the reply, or empty when an HTML reply does not hold exactly one span per run
     */
    private Optional<String> plainTextOf(TranslationFormat format, String translated, int runCount) {
        if (format == TranslationFormat.TEXT) {
            return Optional.of(translated);
        }
        return htmlRuns.parse(translated, runCount).map((runs) -> String.join("", runs));
    }

    /**
     * Decides whether a translation server response is worth showing.
     *
     * @param detectedTranslation the fields read from the server response
     * @param translatedPlainText the plain text of the translation, with any span markup removed
     * @param target              the language the message was translated into
     * @param originalPlainText   the plain text of the message that was sent, used to skip translations that only differ in case or spacing
     * @return the translated text as the server sent it, or empty when the translation should be hidden
     */
    Optional<String> translationFor(DetectedTranslation detectedTranslation, String translatedPlainText, TranslationLanguage target, String originalPlainText) {
        if (detectedTranslation.detectedCode().equalsIgnoreCase(target.getCode())) {
            return Optional.empty();
        }
        if (detectedTranslation.confidence() < MINIMUM_CONFIDENCE) {
            return Optional.empty();
        }
        if (ignoringCaseAndSpacing(translatedPlainText).equals(ignoringCaseAndSpacing(originalPlainText))) {
            return Optional.empty();
        }
        return Optional.of(detectedTranslation.translatedText());
    }

    /**
     * Reduces text to lowercase letters and symbols with all whitespace removed, so two texts compare equal when they differ
     * only in case or spacing.
     *
     * @param text the text to normalise
     * @return the normalised text
     */
    private static String ignoringCaseAndSpacing(String text) {
        return text.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    /**
     * Posts a JSON request body to the translation server and returns the server's reply.
     */
    @FunctionalInterface
    public interface ServerPoster {
        /**
         * Posts a request body.
         *
         * @param requestBody the JSON request body
         * @return a future completing with the server's reply, or failing when no reply arrives
         */
        CompletableFuture<ServerReply> post(String requestBody);
    }

    /**
     * The status code and raw body of a translation server reply.
     *
     * @param statusCode the HTTP status code of the reply
     * @param body       the raw response body
     */
    public record ServerReply(int statusCode, String body) {
    }

    /**
     * The fields of a successful translation response that decide whether the translation is shown.
     *
     * @param detectedCode   the ISO code of the language the server detected in the message
     * @param confidence     the server's confidence in the detection, as a percentage
     * @param translatedText the translated message
     */
    record DetectedTranslation(String detectedCode, double confidence, String translatedText) {
    }

    /**
     * Identifies an in-flight request, so only a request for the same message, format and target is shared.
     *
     * @param target the language the message is translated into
     * @param format the markup the message is sent in
     * @param text   the message as it is sent, with its markup
     */
    private record PendingKey(TranslationLanguage target, TranslationFormat format, String text) {
    }
}
