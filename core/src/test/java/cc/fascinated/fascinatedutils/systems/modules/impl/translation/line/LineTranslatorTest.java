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
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
     * Pins that a multi-coloured line is sent with the spaces of each run, so the language check and the translator see the words apart.
     */
    @Test
    void sentLineKeepsTheSpacesAroundEachRun() {
        AtomicReference<String> sentRequest = new AtomicReference<>();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> {
            sentRequest.compareAndSet(null, requestBody);
            return echoingFrenchServer(requestBody);
        });
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        translateUntilChanged(new LineTranslator(chatTranslator, pendingReplacements), pendingReplacements, FRENCH_HEADER);
        Assertions.assertTrue(sentRequest.get().contains("Ping: "), sentRequest.get());
        Assertions.assertTrue(sentRequest.get().contains(" - En ligne: "), sentRequest.get());
        Assertions.assertTrue(sentRequest.get().contains(" - TPS: "), sentRequest.get());
    }

    /**
     * Pins that a run of only spaces between two differently coloured words is sent with the word before it, so the words stay
     * apart, and is put back as the game drew it, whether or not the translator's reply keeps the spaces of the first word.
     *
     * @param translatedHtml the translator's reply for the two words, with or without the trailing space of the first word
     */
    @ParameterizedTest
    @ValueSource(strings = {"<span id=\"0\">Hello </span><span id=\"1\">World</span>", "<span id=\"0\">Hello</span><span id=\"1\">World</span>"})
    void spaceOnlyRunBetweenColouredWordsIsSentWithItsWordAndKeptAsDrawn(String translatedHtml) {
        AtomicReference<String> sentMarkup = new AtomicReference<>();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> {
            sentMarkup.compareAndSet(null, JsonParser.parseString(requestBody).getAsJsonObject().getAsJsonArray("q").get(0).getAsString());
            return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply(translatedHtml)));
        });
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        Component line = Component.text("Bonjour", NamedTextColor.RED)
                .append(Component.text(" ", NamedTextColor.WHITE))
                .append(Component.text("Monde", NamedTextColor.BLUE));
        Component shown = translateUntilChanged(new LineTranslator(chatTranslator, pendingReplacements), pendingReplacements, line);

        Assertions.assertEquals("<span id=\"0\">Bonjour </span><span id=\"1\">Monde</span>", sentMarkup.get());
        List<Component> runs = shown.children();
        Assertions.assertEquals(3, runs.size());
        assertRun(runs.get(0), "Hello", NamedTextColor.RED);
        assertRun(runs.get(1), " ", NamedTextColor.WHITE);
        assertRun(runs.get(2), "World", NamedTextColor.BLUE);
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
     * Pins that a line the translator leaves unchanged is answered with the instance the caller passed, not one cached from an
     * earlier call. The game rebuilds the line on every frame, so returning an older instance would make the caller think the
     * line was translated and draw the translated marker beside a line that reads the same.
     */
    @Test
    void unchangedLineIsAnsweredWithTheCallersInstanceEvenWhenAnEqualLineWasRemembered() throws InterruptedException {
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        AtomicInteger requestCount = new AtomicInteger();
        ChatTranslator chatTranslator = new ChatTranslator((requestBody) -> {
            requestCount.incrementAndGet();
            return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, reply("Le serveur redémarre !")));
        });
        LineTranslator translator = new LineTranslator(chatTranslator, pendingReplacements);
        Component firstFrame = Component.text("Le serveur redémarre !", NamedTextColor.LIGHT_PURPLE);
        awaitCondition(() -> {
            pendingReplacements.drain();
            translator.translate(firstFrame, TranslationLanguage.ENGLISH);
            return requestCount.get() == 1;
        });
        // The reply arrives on a later tick and is remembered as unchanged once it is applied.
        for (int tick = 0; tick < 50; tick++) {
            Thread.sleep(10);
            pendingReplacements.drain();
            translator.translate(firstFrame, TranslationLanguage.ENGLISH);
        }
        Component nextFrame = Component.text("Le serveur redémarre !", NamedTextColor.LIGHT_PURPLE);
        Assertions.assertSame(nextFrame, translator.translate(nextFrame, TranslationLanguage.ENGLISH));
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
