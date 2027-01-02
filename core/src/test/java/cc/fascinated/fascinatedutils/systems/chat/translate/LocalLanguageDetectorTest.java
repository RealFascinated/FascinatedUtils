package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pins which chat messages are recognised as already being in the target language and so are never sent for translation.
 */
class LocalLanguageDetectorTest {
	private final LocalLanguageDetector detector = new LocalLanguageDetector();

	@ParameterizedTest
	@ValueSource(strings = {"hello everyone how are you", "anyone wanna trade?", "selling diamonds 5 each", "tp to me pls", "gg wp"})
	void skipsEnglishChatLines(String text) {
		Assertions.assertTrue(detector.isAlreadyIn(text, TranslationLanguage.ENGLISH));
	}

	@ParameterizedTest
	@ValueSource(strings = {"hola, como estas", "bonjour tout le monde", "привет всем"})
	void sendsForeignLinesToEnglish(String text) {
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.ENGLISH));
	}

	/**
	 * Pins that the French status line is not skipped as English, whether its runs are sent with their spaces or glued together.
	 *
	 * @param text the status line, spaced or glued
	 */
	@ParameterizedTest
	@ValueSource(strings = {"Ping: 17ms - En ligne: 11/100 - TPS: 20.0", "Ping:17ms- En ligne:11/100- TPS:20.0"})
	void sendsFrenchStatusLineInSpacedAndGluedForm(String text) {
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.ENGLISH));
	}

	@ParameterizedTest
	@MethodSource("oneSentencePerLatinLanguage")
	void skipsSentenceInItsLatinLanguage(TranslationLanguage language, String text) {
		Assertions.assertTrue(detector.isAlreadyIn(text, language));
	}

	@ParameterizedTest
	@MethodSource("latinSentencesForOtherLatinTargets")
	void sendsLatinSentenceForADifferentLatinTarget(TranslationLanguage target, String text) {
		Assertions.assertFalse(detector.isAlreadyIn(text, target));
	}

	@ParameterizedTest
	@ValueSource(strings = {"xyzzy plugh", "hello everyone how are you"})
	void sendsEnglishTextForNonLatinTarget(String text) {
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.RUSSIAN));
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.JAPANESE));
	}

	@Test
	void skipsRussianForRussianTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("привет всем", TranslationLanguage.RUSSIAN));
	}

	@Test
	void sendsRussianForUkrainianTarget() {
		Assertions.assertFalse(detector.isAlreadyIn("привет всем", TranslationLanguage.UKRAINIAN));
	}

	@Test
	void skipsUkrainianForUkrainianTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("дякую всім, привіт", TranslationLanguage.UKRAINIAN));
	}

	@Test
	void sendsUkrainianForRussianTarget() {
		Assertions.assertFalse(detector.isAlreadyIn("дякую всім, привіт", TranslationLanguage.RUSSIAN));
	}

	@Test
	void skipsJapaneseForJapaneseTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("こんにちは みんな", TranslationLanguage.JAPANESE));
	}

	@Test
	void sendsKanaForChineseTarget() {
		Assertions.assertFalse(detector.isAlreadyIn("こんにちは みんな", TranslationLanguage.CHINESE));
	}

	@Test
	void skipsHanForChineseTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("你好大家", TranslationLanguage.CHINESE));
	}

	@Test
	void sendsHanForJapaneseTarget() {
		Assertions.assertFalse(detector.isAlreadyIn("你好大家", TranslationLanguage.JAPANESE));
	}

	@Test
	void skipsKoreanForKoreanTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("안녕하세요 여러분", TranslationLanguage.KOREAN));
	}

	@Test
	void skipsArabicForArabicTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("مرحبا بالجميع", TranslationLanguage.ARABIC));
	}

	@ParameterizedTest
	@ValueSource(strings = {":)", ":D 123", "<3", ":p"})
	void skipsMessagesWithoutWords(String text) {
		Assertions.assertTrue(detector.isAlreadyIn(text, TranslationLanguage.SPANISH));
	}

	@Test
	void skipsSlangForAnyTarget() {
		Assertions.assertTrue(detector.isAlreadyIn("gg wp", TranslationLanguage.RUSSIAN));
	}

	@ParameterizedTest
	@ValueSource(strings = {"heyyy!", "oh yeah", "yo bro"})
	void skipsInterjectionsOnlyForEnglishTarget(String text) {
		Assertions.assertTrue(detector.isAlreadyIn(text, TranslationLanguage.ENGLISH));
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.RUSSIAN));
	}

	@Test
	void sendsShortChineseWrittenNextToDigits() {
		Assertions.assertFalse(detector.isAlreadyIn("5分钟到", TranslationLanguage.ENGLISH));
	}

	@ParameterizedTest
	@ValueSource(strings = {"heyyyyy pleeeease help me", "tyyyyy sooooo much", "we're gonna build another farm"})
	void recognisesInformalEnglish(String text) {
		Assertions.assertTrue(detector.isAlreadyIn(text, TranslationLanguage.ENGLISH));
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.DUTCH));
	}

	@ParameterizedTest
	@MethodSource("messagesWithGameTerms")
	void usesTheLanguageAroundGameTerms(TranslationLanguage language, String text) {
		Assertions.assertTrue(detector.isAlreadyIn(text, language));
		Assertions.assertFalse(detector.isAlreadyIn(text, TranslationLanguage.ENGLISH));
	}

	@Test
	void keepsScriptEvidenceInLongUnbrokenSentences() {
		String sentence = "その場所に行くには川沿いの小さな道をまっすぐ歩いてください";
		Assertions.assertFalse(detector.isAlreadyInAsync(sentence, TranslationLanguage.ENGLISH).join());
		Assertions.assertTrue(detector.isAlreadyIn(sentence, TranslationLanguage.JAPANESE));
	}

	private static Stream<Arguments> messagesWithGameTerms() {
		return Stream.of(
				Arguments.of(TranslationLanguage.JAPANESE, "ここで4tick待ってね"),
				Arguments.of(TranslationLanguage.CHINESE, "用discord联系我吧"),
				Arguments.of(TranslationLanguage.ARABIC, "هنا عندي shulker"),
				Arguments.of(TranslationLanguage.RUSSIAN, "сейчас иду на спавн"),
				Arguments.of(TranslationLanguage.PORTUGUESE, "por favor me ajude no spawn"),
				Arguments.of(TranslationLanguage.FRENCH, "salut venez sur mon serveur play.example.org")
		);
	}

	private static Stream<Arguments> oneSentencePerLatinLanguage() {
		return Stream.of(
				Arguments.of(TranslationLanguage.ENGLISH, "hello everyone how are you"),
				Arguments.of(TranslationLanguage.SPANISH, "hola, como estas"),
				Arguments.of(TranslationLanguage.FRENCH, "bonjour tout le monde"),
				Arguments.of(TranslationLanguage.GERMAN, "guten Morgen, wie geht es dir"),
				Arguments.of(TranslationLanguage.PORTUGUESE, "bom dia a todos, tudo bem?"),
				Arguments.of(TranslationLanguage.ITALIAN, "ciao a tutti, come va?"),
				Arguments.of(TranslationLanguage.DUTCH, "hallo iedereen, hoe gaat het?"),
				Arguments.of(TranslationLanguage.POLISH, "cześć wszystkim, jak się masz"),
				Arguments.of(TranslationLanguage.TURKISH, "merhaba herkese nasılsın")
		);
	}

	private static Stream<Arguments> latinSentencesForOtherLatinTargets() {
		return Stream.of(
				Arguments.of(TranslationLanguage.SPANISH, "bonjour tout le monde"),
				Arguments.of(TranslationLanguage.FRENCH, "hola, como estas"),
				Arguments.of(TranslationLanguage.GERMAN, "bonjour tout le monde"),
				Arguments.of(TranslationLanguage.ENGLISH, "hola, como estas"),
				Arguments.of(TranslationLanguage.PORTUGUESE, "ciao a tutti, come va?"),
				Arguments.of(TranslationLanguage.DUTCH, "merhaba herkese nasılsın"),
				Arguments.of(TranslationLanguage.TURKISH, "hallo iedereen, hoe gaat het?")
		);
	}
}
