package cc.fascinated.fascinatedutils.systems.chat.translate;

import cc.fascinated.fascinatedutils.Constants;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.BiConsumer;

/**
 * Translates chat messages through the Alumite translation server. Messages are sent to {@code translate.fascinated.cc}, so
 * this must only run while the user has opted in to chat translation. Messages that are already in the target language are
 * detected locally and never sent, results are cached so a repeated message is not sent again, and messages that arrive close
 * together are sent to the server as one batched request.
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
    private final TranslationBatcher<BatchKey, PendingTranslation> batcher;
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
        this.batcher = new TranslationBatcher<>(TranslationRequestQueue::scheduleAfter, this::sendBatch);
    }

    /**
     * Creates a translator that posts its requests through the given poster, so tests can replace the network.
     *
     * @param serverPoster the poster that sends a JSON request body to the translation server
     */
    public ChatTranslator(ServerPoster serverPoster) {
        this(serverPoster, new TranslationRequestQueue(System::nanoTime, TranslationRequestQueue::scheduleAfter), TranslationRequestQueue::scheduleAfter);
    }

    /**
     * Creates a translator with the given poster, request queue and batch scheduler, so tests can control the clock and the
     * scheduled sends.
     *
     * @param serverPoster   the poster that sends a JSON request body to the translation server
     * @param requestQueue   the queue that paces the batched requests sent through the poster
     * @param batchScheduler runs a task after a delay, used to send a batch once its window is over
     */
    ChatTranslator(ServerPoster serverPoster, TranslationRequestQueue requestQueue, BiConsumer<Duration, Runnable> batchScheduler) {
        this.serverPoster = serverPoster;
        this.requestQueue = requestQueue;
        this.batcher = new TranslationBatcher<>(batchScheduler, this::sendBatch);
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
     * Answers a message from the cache, from a request already in flight for the same message and target, or by adding it to a
     * batch that is sent to the translation server. Only messages that are not already in the target language reach this method.
     * A joined caller shares the in-flight request's result and is counted as a cached hit, so only the HTTP requests count as sent.
     *
     * @param format   the markup the runs are sent in
     * @param runs     the runs of text of the message
     * @param target   the language to translate into
     * @param priority the queue the batch waits in when the request limit is reached
     * @return a future completing with the outcome
     */
    private CompletableFuture<TranslationResult> requestTranslation(TranslationFormat format, List<String> runs, TranslationLanguage target, TranslationPriority priority) {
        String plainText = String.join("", runs);
        String sentText = format == TranslationFormat.HTML ? htmlRuns.build(runs) : plainText;
        Optional<Optional<TranslationResult.Translated>> cachedTranslation = translationCache.find(target, format, sentText);
        if (cachedTranslation.isPresent()) {
            statistics.recordCachedHit();
            return CompletableFuture.completedFuture(resultOf(cachedTranslation.get()));
        }

        PendingKey pendingKey = new PendingKey(target, format, sentText);
        CompletableFuture<TranslationResult> ownFuture = new CompletableFuture<>();
        // Registered before the message joins a batch, so a reply that arrives immediately still finds and removes this entry.
        CompletableFuture<TranslationResult> inFlightFuture = pendingRequests.putIfAbsent(pendingKey, ownFuture);
        if (inFlightFuture != null) {
            statistics.recordCachedHit();
            return inFlightFuture;
        }

        batcher.add(new BatchKey(target, format, priority), sentText.length(), new PendingTranslation(pendingKey, ownFuture, plainText, runs.size()));
        return ownFuture;
    }

    /**
     * Sends a batch of messages to the translation server as one request, paced by the request queue. Each message is answered on
     * its own when the reply arrives, and a request that fails fails every message in the batch.
     *
     * @param key                 the target, format and priority the messages share
     * @param pendingTranslations the messages in the batch, in the order they were added
     */
    private void sendBatch(BatchKey key, List<PendingTranslation> pendingTranslations) {
        JsonArray sentTexts = new JsonArray();
        pendingTranslations.forEach((pendingTranslation) -> sentTexts.add(pendingTranslation.pendingKey().text()));
        JsonObject requestBody = new JsonObject();
        requestBody.add("q", sentTexts);
        requestBody.addProperty("source", "auto");
        requestBody.addProperty("target", key.target().getCode());
        requestBody.addProperty("format", key.format().getCode());
        String requestJson = Constants.GSON.toJson(requestBody);

        requestQueue.submit(key.priority(), () -> {
                    statistics.recordSent();
                    // thenCompose turns a post that throws synchronously into a failed future instead of an escaping exception.
                    return CompletableFuture.completedFuture(requestJson).thenCompose(serverPoster::post);
                })
                .thenApply((reply) -> interpretBatchReply(key, pendingTranslations, reply))
                .exceptionally((throwable) -> {
                    log.warn("Chat translation failed: {}", throwable.toString());
                    return failedOutcomes(pendingTranslations.size());
                })
                .whenComplete((outcomes, throwable) -> {
                    for (int index = 0; index < pendingTranslations.size(); index++) {
                        PendingTranslation pendingTranslation = pendingTranslations.get(index);
                        // The cache is already stored above, so removing the entry first leaves no gap for a duplicate request.
                        pendingRequests.remove(pendingTranslation.pendingKey(), pendingTranslation.ownFuture());
                        pendingTranslation.ownFuture().complete(outcomes.get(index));
                    }
                });
    }

    /**
     * Reads a batch's translation server reply into one outcome per message. A reply that is not a success, or that does not
     * answer every message, fails the whole batch; otherwise each message is read on its own.
     *
     * @param key                 the target, format and priority the messages share
     * @param pendingTranslations the messages in the batch, in the order they were sent
     * @param reply               the server's reply
     * @return the outcome of each message, in the order they were sent
     */
    private List<TranslationResult> interpretBatchReply(BatchKey key, List<PendingTranslation> pendingTranslations, ServerReply reply) {
        if (reply.statusCode() != 200) {
            log.warn("Chat translation server responded with status {}", reply.statusCode());
            return failedOutcomes(pendingTranslations.size());
        }
        Optional<List<DetectedTranslation>> detectedTranslations = parseResponse(reply.body(), pendingTranslations.size());
        if (detectedTranslations.isEmpty()) {
            return failedOutcomes(pendingTranslations.size());
        }
        List<TranslationResult> outcomes = new ArrayList<>(pendingTranslations.size());
        for (int index = 0; index < pendingTranslations.size(); index++) {
            outcomes.add(interpretTranslation(key, pendingTranslations.get(index), detectedTranslations.get().get(index)));
        }
        return outcomes;
    }

    /**
     * Reads the translation of one message from a batch, and caches it when it is an answer rather than a failure.
     *
     * @param key                 the target, format and priority the message shares with its batch
     * @param pendingTranslation  the message whose reply is read
     * @param detectedTranslation the language and translation the server answered the message with
     * @return the outcome of the message
     */
    private TranslationResult interpretTranslation(BatchKey key, PendingTranslation pendingTranslation, DetectedTranslation detectedTranslation) {
        // A reply that lost a run's span cannot be rebuilt run by run, so it is a failure and is not cached.
        Optional<String> translatedPlainText = plainTextOf(key.format(), detectedTranslation.translatedText(), pendingTranslation.runCount());
        if (translatedPlainText.isEmpty()) {
            log.warn("Chat translation reply had malformed run spans");
            statistics.recordFailed();
            return new TranslationResult.Failed();
        }
        Optional<TranslationResult.Translated> translation = translationFor(detectedTranslation, translatedPlainText.get(), key.target(), pendingTranslation.plainText());
        translationCache.store(key.target(), key.format(), pendingTranslation.pendingKey().text(), translation);
        return resultOf(translation);
    }

    /**
     * Builds the failed outcome for every message of a batch that could not be answered.
     *
     * @param count the number of messages in the batch
     * @return one failed outcome per message, in the order they were sent
     */
    private List<TranslationResult> failedOutcomes(int count) {
        List<TranslationResult> outcomes = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            statistics.recordFailed();
            outcomes.add(new TranslationResult.Failed());
        }
        return outcomes;
    }

    /**
     * Turns a translation that was found or decided on into an outcome.
     *
     * @param translation the translation with its detected language, or empty when the message should be shown as it was sent
     * @return the translated outcome, or the untranslated outcome when there is no text
     */
    private static TranslationResult resultOf(Optional<TranslationResult.Translated> translation) {
        return translation.<TranslationResult>map((translated) -> translated).orElseGet(TranslationResult.Untranslated::new);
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
     * Reads the fields of a batched translation server response. The server answers with one detected language and one
     * translation per message that was sent, in the same order.
     *
     * @param body      the raw JSON response body
     * @param itemCount the number of messages the request was sent with
     * @return the detected language and translation of each message, or empty when the body is malformed
     */
    Optional<List<DetectedTranslation>> parseResponse(String body, int itemCount) {
        JsonObject root;
        try {
            root = Constants.GSON.fromJson(body, JsonObject.class);
        } catch (JsonParseException exception) {
            log.warn("Chat translation response was not valid JSON: {}", exception.toString());
            return Optional.empty();
        }
        if (root == null || !root.has("detectedLanguage") || !root.has("translatedText")
                || !root.get("detectedLanguage").isJsonArray() || !root.get("translatedText").isJsonArray()) {
            log.warn("Chat translation response was missing fields");
            return Optional.empty();
        }
        JsonArray detectedLanguages = root.getAsJsonArray("detectedLanguage");
        JsonArray translatedTexts = root.getAsJsonArray("translatedText");
        if (detectedLanguages.size() != itemCount || translatedTexts.size() != itemCount) {
            log.warn("Chat translation response did not answer every message in the batch");
            return Optional.empty();
        }
        List<DetectedTranslation> detectedTranslations = new ArrayList<>(itemCount);
        for (int index = 0; index < itemCount; index++) {
            JsonElement detectedElement = detectedLanguages.get(index);
            JsonElement translatedElement = translatedTexts.get(index);
            if (!detectedElement.isJsonObject() || !translatedElement.isJsonPrimitive()) {
                log.warn("Chat translation response had a malformed entry");
                return Optional.empty();
            }
            JsonObject detectedLanguage = detectedElement.getAsJsonObject();
            if (!detectedLanguage.has("language") || !detectedLanguage.has("confidence")) {
                log.warn("Chat translation response had a detection missing fields");
                return Optional.empty();
            }
            detectedTranslations.add(new DetectedTranslation(
                    detectedLanguage.get("language").getAsString(),
                    detectedLanguage.get("confidence").getAsDouble(),
                    translatedElement.getAsString()
            ));
        }
        return Optional.of(detectedTranslations);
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
     * @param originalPlainText   the plain text of the message that was sent, used to skip translations that only differ in case, spacing or punctuation
     * @return the translation as the server sent it with its detected language, or empty when the translation should be hidden
     */
    Optional<TranslationResult.Translated> translationFor(DetectedTranslation detectedTranslation, String translatedPlainText, TranslationLanguage target, String originalPlainText) {
        if (detectedTranslation.detectedCode().equalsIgnoreCase(target.getCode())) {
            return Optional.empty();
        }
        if (detectedTranslation.confidence() < MINIMUM_CONFIDENCE) {
            return Optional.empty();
        }
        if (hasSameWords(translatedPlainText, originalPlainText)) {
            return Optional.empty();
        }
        return Optional.of(new TranslationResult.Translated(detectedTranslation.translatedText(), detectedTranslation.detectedCode()));
    }

    /**
     * Checks whether two texts hold the same words, so a reply that only re-cases, re-spaces or re-punctuates a message is not
     * a translation. Only letters and digits are compared, so a changed number is still a change.
     *
     * @param first  the text to compare
     * @param second the text to compare against the first
     * @return true when both texts hold the same letters and digits in the same order, ignoring case
     */
    public static boolean hasSameWords(String first, String second) {
        return lettersAndDigits(first).equals(lettersAndDigits(second));
    }

    /**
     * Keeps only the letters and digits of a text, lowercased, so the text can be compared without its spacing, case and
     * punctuation.
     *
     * @param text the text to reduce
     * @return the letters and digits of the text in order
     */
    private static String lettersAndDigits(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        text.toLowerCase(Locale.ROOT).codePoints().filter(Character::isLetterOrDigit).forEach(kept::appendCodePoint);
        return kept.toString();
    }

    /**
     * The number of messages waiting in open batches, which tests use to wait until their messages have joined a batch.
     *
     * @return the number of messages waiting to be sent
     */
    int openBatchItemCount() {
        return batcher.openItemCount();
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

    /**
     * Identifies the batch a message is sent in. Only messages with the same target, format and priority share a request.
     *
     * @param target   the language the messages are translated into
     * @param format   the markup the messages are sent in
     * @param priority the queue the batch waits in when the request limit is reached
     */
    private record BatchKey(TranslationLanguage target, TranslationFormat format, TranslationPriority priority) {
    }

    /**
     * A message waiting in a batch for the server's reply.
     *
     * @param pendingKey     the key the message is in flight under, whose text is the message as it is sent
     * @param ownFuture      completed with the message's outcome
     * @param plainText      the message's text without its markup, used to skip translations that only differ in case, spacing or punctuation
     * @param runCount       the number of runs the message was sent with
     */
    private record PendingTranslation(PendingKey pendingKey, CompletableFuture<TranslationResult> ownFuture, String plainText, int runCount) {
    }
}
