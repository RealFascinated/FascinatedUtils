package cc.fascinated.fascinatedutils.systems.modules.impl.translation.line;

import cc.fascinated.fascinatedutils.systems.chat.translate.ChatTranslator;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationLanguage;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.PendingLineReplacements;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins that a text line with several coloured runs keeps every run's colour when it is translated, and that a reply that
 * loses a run leaves the line as the game drew it.
 */
class LineTranslatorTest {
    /**
     * The French header line from the server, with gray labels and green values.
     */
    private static final Component FRENCH_HEADER = Component.text("Ping: ", NamedTextColor.GRAY)
            .append(Component.text("15ms", NamedTextColor.GREEN))
            .append(Component.text(" - ", NamedTextColor.GRAY))
            .append(Component.text("En ligne: ", NamedTextColor.GRAY))
            .append(Component.text("12/100", NamedTextColor.GREEN))
            .append(Component.text(" - ", NamedTextColor.GRAY))
            .append(Component.text("TPS: ", NamedTextColor.GRAY))
            .append(Component.text("20.0", NamedTextColor.GREEN));

    @Test
    void translatedLineKeepsTheColourOfEveryRun() {
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        LineTranslator translator = new LineTranslator(new ChatTranslator(LineTranslatorTest::echoingFrenchServer), pendingReplacements);
        Component shown = translateUntilChanged(translator, pendingReplacements, FRENCH_HEADER);

        List<Component> runs = shown.children();
        Assertions.assertEquals(6, runs.size());
        assertRun(runs.get(0), "Ping: ", NamedTextColor.GRAY);
        assertRun(runs.get(1), "15ms", NamedTextColor.GREEN);
        assertRun(runs.get(2), " - Online: ", NamedTextColor.GRAY);
        assertRun(runs.get(3), "12/100", NamedTextColor.GREEN);
        assertRun(runs.get(4), " - TPS: ", NamedTextColor.GRAY);
        assertRun(runs.get(5), "20.0", NamedTextColor.GREEN);
    }

    @Test
    void replyThatLosesARunKeepsTheOriginalLine() {
        AtomicInteger requestCount = new AtomicInteger();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> {
            requestCount.incrementAndGet();
            return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply("<span id=\"0\">Ping: Online</span>")));
        });
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        LineTranslator translator = new LineTranslator(chatTranslator, pendingReplacements);
        Assertions.assertSame(FRENCH_HEADER, translator.translate(FRENCH_HEADER, TranslationLanguage.ENGLISH));
        awaitCondition(() -> {
            pendingReplacements.drain();
            return chatTranslator.getStatistics().getFailedCount() == 1;
        });
        // The failure is counted before its in-flight key is cleared, which runs on the tick after the reply is queued, so the
        // next call is repeated until that clear has happened. A malformed reply is not remembered, so it asks the server again.
        awaitCondition(() -> {
            pendingReplacements.drain();
            Assertions.assertSame(FRENCH_HEADER, translator.translate(FRENCH_HEADER, TranslationLanguage.ENGLISH));
            return requestCount.get() == 2;
        });
    }

    /**
     * Pins that the spaces around a translated run stay where the game drew them, so a centred or multi-coloured line keeps its gaps.
     */
    @Test
    void spacesAroundARunSurviveTranslation() {
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply("The server is restarting!"))));
        LineTranslator translator = new LineTranslator(chatTranslator, pendingReplacements);
        Component centredReason = Component.text("   Le serveur redémarre !   ", NamedTextColor.RED);
        Component shown = translateUntilChanged(translator, pendingReplacements, centredReason);
        assertRun(shown.children().get(0), "   The server is restarting!   ", NamedTextColor.RED);
    }

    /**
     * Pins that a single red reason line, such as the server's restart notice on the disconnect screen, keeps its red colour
     * once its translation arrives.
     */
    @Test
    void singleStyledReasonLineKeepsItsColourWhenTranslated() {
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply("The server is restarting!"))));
        LineTranslator translator = new LineTranslator(chatTranslator, pendingReplacements);
        Component reason = Component.text("Le serveur redémarre !", NamedTextColor.RED);
        Component shown = translateUntilChanged(translator, pendingReplacements, reason);
        Assertions.assertEquals(1, shown.children().size());
        assertRun(shown.children().get(0), "The server is restarting!", NamedTextColor.RED);
    }

    /**
     * Pins that a reason the game localises itself, such as a translatable timeout message, is returned as it is without a request.
     */
    @Test
    void gameLocalisedReasonIsLeftAsItIs() {
        AtomicInteger requestCount = new AtomicInteger();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> {
            requestCount.incrementAndGet();
            return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply("Timed out")));
        });
        LineTranslator translator = new LineTranslator(chatTranslator, new PendingLineReplacements());
        Component reason = Component.translatable("disconnect.timeout");
        Assertions.assertSame(reason, translator.translate(reason, TranslationLanguage.ENGLISH));
        Assertions.assertEquals(0, requestCount.get());
    }

    /**
     * Fakes the translation server for the French header: it keeps the spans and translates the label "En ligne" to "Online".
     *
     * @param requestBody the JSON request body the translator sent
     * @return a future completing with the server's reply
     */
    private static CompletableFuture<ChatTranslator.ServerReply> echoingFrenchServer(String requestBody) {
        List<String> translatedTexts = new ArrayList<>();
        JsonParser.parseString(requestBody).getAsJsonObject().getAsJsonArray("q")
                .forEach((sentMarkup) -> translatedTexts.add(sentMarkup.getAsString().replace("En ligne", "Online")));
        return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply(translatedTexts.toArray(String[]::new))));
    }

    /**
     * Builds a successful reply in which the server detected French with high confidence for every message in the request.
     *
     * @param translatedTexts the translated text of each message, in the order the messages were sent
     * @return the response body
     */
    private static String reply(String... translatedTexts) {
        JsonArray detectedLanguages = new JsonArray();
        JsonArray texts = new JsonArray();
        for (String translatedText : translatedTexts) {
            JsonObject detectedLanguage = new JsonObject();
            detectedLanguage.addProperty("confidence", 95.0);
            detectedLanguage.addProperty("language", "fr");
            detectedLanguages.add(detectedLanguage);
            texts.add(translatedText);
        }
        JsonObject response = new JsonObject();
        response.add("detectedLanguage", detectedLanguages);
        response.add("translatedText", texts);
        return response.toString();
    }

    /**
     * Translates a header, waiting for the reply and applying it on the client tick until the translated header is shown.
     *
     * @param translator           the translator under test
     * @param pendingReplacements  the queue the translator applies replies from, drained on each tick
     * @param original             the header as the game sent it
     * @return the translated header
     */
    private static Component translateUntilChanged(LineTranslator translator, PendingLineReplacements pendingReplacements, Component original) {
        Component[] shown = {original};
        awaitCondition(() -> {
            translator.translate(original, TranslationLanguage.ENGLISH);
            pendingReplacements.drain();
            shown[0] = translator.translate(original, TranslationLanguage.ENGLISH);
            return shown[0] != original;
        });
        return shown[0];
    }

    /**
     * Checks that one run has the expected text and colour.
     *
     * @param run      the run to check
     * @param text     the text the run should show
     * @param expected the colour the run should have
     */
    private static void assertRun(Component run, String text, NamedTextColor expected) {
        Assertions.assertEquals(text, ((TextComponent) run).content());
        Assertions.assertEquals(expected, run.color());
    }

    /**
     * Waits until a condition holds, failing after a timeout.
     *
     * @param condition the state to wait for, checked repeatedly
     */
    private static void awaitCondition(BooleanSupplier condition) {
        long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadlineNanos) {
                throw new AssertionError("Condition was not reached within 10 seconds");
            }
            Thread.onSpinWait();
        }
    }
}
