package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins how runs of text are wrapped for the translation server and how strictly its reply is read back.
 */
class HtmlRunsTest {
	private final HtmlRuns htmlRuns = new HtmlRuns();

	@Test
	void buildWrapsEachRunInItsOwnNumberedSpanAndEscapesMarkup() {
		Assertions.assertEquals("<span id=\"0\">a&lt;b</span><span id=\"1\">c&amp;d&gt;</span>", htmlRuns.build(List.of("a<b", "c&d>")));
	}

	@Test
	void parseReadsEveryRunInIdOrderAndUnescapesIt() {
		Assertions.assertEquals(List.of("a<b&c", "y"), htmlRuns.parse("<span id=\"1\">y</span><span id=\"0\">a&lt;b&amp;c</span>", 2).orElseThrow());
	}

	@Test
	void parseRoundTripsBuiltMarkup() {
		List<String> runs = List.of("Ping: ", "15ms", " & <more>");
		Assertions.assertEquals(runs, htmlRuns.parse(htmlRuns.build(runs), runs.size()).orElseThrow());
	}

	@Test
	void parseDecodesNumericCharacterReferencesButNotAnEscapedAmpersand() {
		Assertions.assertEquals(List.of("it's &#x27; \u00e9"), htmlRuns.parse("<span id=\"0\">it&#39;s &amp;#x27; &#xE9;</span>", 1).orElseThrow());
	}

	@Test
	void parseRejectsAMissingSpan() {
		Assertions.assertTrue(htmlRuns.parse("<span id=\"0\">a</span>", 2).isEmpty());
	}

	@Test
	void parseRejectsADuplicatedSpan() {
		Assertions.assertTrue(htmlRuns.parse("<span id=\"0\">a</span><span id=\"0\">b</span>", 2).isEmpty());
	}

	@Test
	void parseRejectsASpanNumberOutsideTheRuns() {
		Assertions.assertTrue(htmlRuns.parse("<span id=\"0\">a</span><span id=\"2\">b</span>", 2).isEmpty());
	}

	@Test
	void parseRejectsTextOutsideTheSpans() {
		Assertions.assertTrue(htmlRuns.parse("x<span id=\"0\">a</span>", 1).isEmpty());
	}

	@Test
	void parseRejectsNestedMarkupInsideASpan() {
		Assertions.assertTrue(htmlRuns.parse("<span id=\"0\">a<b>c</b></span>", 1).isEmpty());
	}
}
