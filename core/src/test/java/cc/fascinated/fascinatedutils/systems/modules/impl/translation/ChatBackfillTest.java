package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationResult;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the backfill's in-flight limit, its newest-first order, that a failed line is sent again, and that a line is never
 * translated twice or applied after a stop.
 */
class ChatBackfillTest {
	@Test
	void keepsAtMostMaximumInFlightAndStartsANewRequestWhenOneFinishes() {
		Fixture fixture = new Fixture();
		fixture.backfill.start(fixture.lines("one", "two", "three", "four", "five", "six"), fixture.translator, fixture.applier);

		fixture.backfill.pump();
		fixture.backfill.pump();
		Assertions.assertEquals(List.of("one", "two", "three", "four"), fixture.sentBodies(), "no more than four requests are outstanding");

		fixture.futures.getFirst().complete(new TranslationResult.Translated("uno", "es"));
		fixture.backfill.pump();
		Assertions.assertEquals(5, fixture.sentBodies().size(), "a finished request frees a slot for the next line");
	}

	@Test
	void translatesNewestFirstAndAppliesEachReply() {
		Fixture fixture = new Fixture();
		fixture.backfill.start(fixture.lines("newest", "middle", "oldest"), fixture.translator, fixture.applier);

		fixture.backfill.pump();
		Assertions.assertEquals(List.of("newest", "middle", "oldest"), fixture.sentBodies());

		for (CompletableFuture<TranslationResult> future : fixture.futures) {
			future.complete(new TranslationResult.Translated("translated", "es"));
		}
		fixture.pendingReplacements.drain();
		Assertions.assertEquals(List.of("newest", "middle", "oldest"), fixture.appliedBodies());
	}

	@Test
	void skipsLinesAlreadyClaimedByTheLiveTranslation() {
		Fixture fixture = new Fixture();
		List<RecentChatLine> lines = fixture.lines("live", "backfill");
		lines.getFirst().claimTranslation();

		fixture.backfill.start(lines, fixture.translator, fixture.applier);
		fixture.backfill.pump();

		Assertions.assertEquals(List.of("backfill"), fixture.sentBodies(), "a line already sent live must not be sent again");
	}

	@Test
	void restartNeverSendsAClaimedLineAgain() {
		Fixture fixture = new Fixture();
		List<RecentChatLine> lines = fixture.lines("first", "second");
		fixture.backfill.start(lines, fixture.translator, fixture.applier);
		fixture.backfill.pump();
		fixture.backfill.stop();

		fixture.backfill.start(lines, fixture.translator, fixture.applier);
		fixture.backfill.pump();

		Assertions.assertEquals(List.of("first", "second"), fixture.sentBodies(), "each line is sent exactly once across restarts");
	}

	@Test
	void stopSendsNothingMoreAndDropsRepliesOfTheStoppedRun() {
		Fixture fixture = new Fixture();
		fixture.backfill.start(fixture.lines("one", "two"), fixture.translator, fixture.applier);
		fixture.backfill.pump();

		fixture.backfill.stop();
		fixture.backfill.pump();
		Assertions.assertEquals(List.of("one", "two"), fixture.sentBodies(), "stopped lines are not sent");

		fixture.futures.getFirst().complete(new TranslationResult.Translated("uno", "es"));
		fixture.pendingReplacements.drain();
		Assertions.assertEquals(List.of(), fixture.appliedBodies(), "a reply to a stopped run must not be applied");
	}

	@Test
	void failedLineIsSentAgainAndAppliedWhenItSucceeds() {
		Fixture fixture = new Fixture();
		fixture.backfill.start(fixture.lines("only"), fixture.translator, fixture.applier);
		fixture.backfill.pump();

		fixture.futures.getFirst().complete(new TranslationResult.Failed());
		fixture.pendingReplacements.drain();
		fixture.backfill.pump();
		Assertions.assertEquals(List.of("only", "only"), fixture.sentBodies(), "a failed line is sent again");

		fixture.futures.getLast().complete(new TranslationResult.Translated("seul", "fr"));
		fixture.pendingReplacements.drain();
		Assertions.assertEquals(List.of("only"), fixture.appliedBodies());
	}

	@Test
	void sendsEveryRunOfAMultiStyleLineSoEachRunKeepsItsStyle() {
		Fixture fixture = new Fixture();
		fixture.backfill.start(List.of(RecentChatLine.of(new FakeLine("<Ann> hola amigo"), new FakeLine("shown"), ChatModule.Decoration.NONE, 6, List.of("hola ", "amigo"))), fixture.translator, fixture.applier);
		fixture.backfill.pump();

		Assertions.assertEquals(List.of(List.of("hola ", "amigo")), fixture.sentRuns, "a multi-style body is sent with its runs, not joined");
	}

	/**
	 * Holds the fake translator and the recorded requests and replies for one test.
	 */
	private static final class Fixture {
		private final PendingLineReplacements pendingReplacements = new PendingLineReplacements();
		private final ChatBackfill backfill = new ChatBackfill(pendingReplacements);
		private final List<String> bodies = new ArrayList<>();
		private final List<List<String>> sentRuns = new ArrayList<>();
		private final List<CompletableFuture<TranslationResult>> futures = new ArrayList<>();
		private final List<String> applied = new ArrayList<>();
		private final Function<List<String>, CompletableFuture<TranslationResult>> translator = (bodyRuns) -> {
			bodies.add(String.join("", bodyRuns));
			sentRuns.add(bodyRuns);
			CompletableFuture<TranslationResult> future = new CompletableFuture<>();
			futures.add(future);
			return future;
		};
		private final BiConsumer<RecentChatLine, TranslationResult.Translated> applier = (line, translated) -> applied.add(String.join("", line.getBodyRuns()));

		/**
		 * Builds recorded lines in the given order, which is newest first.
		 *
		 * @param bodies the message bodies, newest first
		 * @return the recorded lines
		 */
		List<RecentChatLine> lines(String... bodies) {
			List<RecentChatLine> lines = new ArrayList<>();
			for (String body : bodies) {
				lines.add(RecentChatLine.of(new FakeLine("<Ann> " + body), new FakeLine("shown"), ChatModule.Decoration.NONE, "<Ann> ".length(), List.of(body)));
			}
			return lines;
		}

		List<String> sentBodies() {
			return List.copyOf(bodies);
		}

		List<String> appliedBodies() {
			return List.copyOf(applied);
		}
	}

	/**
	 * A line of text with no layout, used where only the plain text matters.
	 *
	 * @param plain the text without styling
	 */
	private record FakeLine(String plain) implements TextLine {
		@Override
		public int width() {
			return 0;
		}

		@Override
		public @Nullable InkBounds inkBounds() {
			return null;
		}
	}
}
