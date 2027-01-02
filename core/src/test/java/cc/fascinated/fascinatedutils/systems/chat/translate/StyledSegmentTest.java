package cc.fascinated.fascinatedutils.systems.chat.translate;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Pins how styled segments are merged into runs, cut after a prefix, and given translated text.
 */
class StyledSegmentTest {
	@Test
	void mergesAdjacentSegmentsWithTheSameStyleOnly() {
		List<StyledSegment<String>> segments = List.of(
				new StyledSegment<>("red", "Hel"),
				new StyledSegment<>("red", "lo "),
				new StyledSegment<>("blue", "world"),
				new StyledSegment<>("red", "!")
		);

		Assertions.assertEquals(List.of(
				new StyledSegment<>("red", "Hello "),
				new StyledSegment<>("blue", "world"),
				new StyledSegment<>("red", "!")
		), StyledSegment.mergeRuns(segments));
	}

	@Test
	void afterPrefixDropsWholePrefixSegmentsAndKeepsTheRestOfACrossingSegment() {
		List<StyledSegment<String>> segments = List.of(
				new StyledSegment<>("gray", "<Ann> "),
				new StyledSegment<>("red", "hola"),
				new StyledSegment<>("blue", " amigo")
		);

		Assertions.assertEquals(List.of(
				new StyledSegment<>("red", "hola"),
				new StyledSegment<>("blue", " amigo")
		), StyledSegment.afterPrefix(segments, "<Ann> ".length()));
	}

	@Test
	void afterPrefixKeepsTheTailOfASegmentThatCrossesTheBoundary() {
		List<StyledSegment<String>> segments = List.of(
				new StyledSegment<>("gray", "<Ann"),
				new StyledSegment<>("red", "> hola")
		);

		Assertions.assertEquals(List.of(new StyledSegment<>("red", "hola")), StyledSegment.afterPrefix(segments, "<Ann> ".length()));
	}

	@Test
	void afterPrefixIsEmptyWhenThePrefixCoversTheWholeMessage() {
		List<StyledSegment<String>> segments = List.of(new StyledSegment<>("gray", "<Ann>"));

		Assertions.assertEquals(List.of(), StyledSegment.afterPrefix(segments, 20));
	}

	@Test
	void withTextsKeepsEachRunsStyleAndTakesItsTranslation() {
		List<StyledSegment<String>> runs = List.of(new StyledSegment<>("red", "hola "), new StyledSegment<>("blue", "amigo"));

		Assertions.assertEquals(List.of(
				new StyledSegment<>("red", "hello "),
				new StyledSegment<>("blue", "friend")
		), StyledSegment.withTexts(runs, List.of("hello ", "friend")));
	}
}
