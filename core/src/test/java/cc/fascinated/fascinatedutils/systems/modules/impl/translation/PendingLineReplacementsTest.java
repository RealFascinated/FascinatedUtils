package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins that a translation which is already known does not swap its chat line until the next tick drains the queue.
 */
class PendingLineReplacementsTest {
    @Test
    void alreadyCompletedTranslationIsAppliedOnlyOnDrain() {
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        AtomicReference<String> appliedText = new AtomicReference<>();

        pendingReplacements.schedule(CompletableFuture.completedFuture(Optional.of("hello")), (translation) -> translation.ifPresent(appliedText::set));
        Assertions.assertNull(appliedText.get(), "the swap must wait for the chat call to store the line");

        pendingReplacements.drain();
        Assertions.assertEquals("hello", appliedText.get());
    }

    @Test
    void laterCompletionIsAppliedOnNextDrain() {
        PendingLineReplacements pendingReplacements = new PendingLineReplacements();
        AtomicReference<String> appliedText = new AtomicReference<>();
        CompletableFuture<Optional<String>> translation = new CompletableFuture<>();

        pendingReplacements.schedule(translation, (result) -> result.ifPresent(appliedText::set));
        pendingReplacements.drain();
        Assertions.assertNull(appliedText.get());

        translation.complete(Optional.of("bonjour"));
        pendingReplacements.drain();
        Assertions.assertEquals("bonjour", appliedText.get());
    }
}
