package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins how a translated chat body is read back into its runs, so a reply that lost a run leaves the line as it was.
 */
class RecentChatLineTest {
	@Test
	void readsEveryRunOfAMultiRunReply() {
		RecentChatLine line = lineWithRuns(List.of("hola ", "amigo"));

		Assertions.assertEquals(
				List.of("hello ", "friend"),
				line.translatedRuns("<span id=\"0\">hello </span><span id=\"1\">friend</span>").orElseThrow()
		);
	}

	@Test
	void keepsASpaceOnlyRunBetweenTranslatedRunsAsDrawn() {
		RecentChatLine line = lineWithRuns(List.of("hola", " ", "amigo"));

		Assertions.assertEquals(
				List.of("hello", " ", "friend"),
				line.translatedRuns("<span id=\"0\">hello </span><span id=\"1\">friend</span>").orElseThrow()
		);
		Assertions.assertEquals(
				List.of("hello", " ", "friend"),
				line.translatedRuns("<span id=\"0\">hello</span><span id=\"1\">friend</span>").orElseThrow()
		);
	}

	@Test
	void rejectsAMultiRunReplyThatLostARun() {
		RecentChatLine line = lineWithRuns(List.of("hola ", "amigo"));

		Assertions.assertTrue(line.translatedRuns("<span id=\"0\">hello </span>").isEmpty(), "a dropped run keeps the original line");
	}

	@Test
	void takesASingleRunReplyAsItIs() {
		RecentChatLine line = lineWithRuns(List.of("hola amigo"));

		Assertions.assertEquals(List.of("hello friend"), line.translatedRuns("hello friend").orElseThrow());
	}

	@Test
	void ignoresAReplyThatRepeatsTheBodyText() {
		RecentChatLine line = lineWithRuns(List.of("hello friend"));

		Assertions.assertTrue(line.translatedRuns("hello friend").isEmpty(), "a reply with the same text is not a translation");
	}

	@Test
	void rejectsABodyWithNoRuns() {
		RecentChatLine line = lineWithRuns(List.of());

		Assertions.assertTrue(line.translatedRuns("anything").isEmpty());
	}

	/**
	 * Builds a shown line whose sender prefix is "&lt;Ann&gt; " and whose body has the given runs.
	 *
	 * @param bodyRuns the body's runs of one style each
	 * @return the recorded line
	 */
	private static RecentChatLine lineWithRuns(List<String> bodyRuns) {
		return RecentChatLine.of(new FakeLine("<Ann> " + String.join("", bodyRuns)), new FakeLine("shown"), ChatModule.Decoration.NONE, "<Ann> ".length(), bodyRuns);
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
