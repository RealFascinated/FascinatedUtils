package cc.fascinated.fascinatedutils.systems.chat.translate;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Optional;

/**
 * Pins how a detected language code is named in the language the user translates into.
 */
class TranslationLanguageTest {
	@Test
	void namesDetectedLanguageInTheTargetLanguage() {
		Assertions.assertEquals(Optional.of("French"), TranslationLanguage.ENGLISH.nameOf("fr"));
		Assertions.assertEquals(Optional.of("Spanish"), TranslationLanguage.ENGLISH.nameOf("es"));
		Assertions.assertEquals(Optional.of("français"), TranslationLanguage.FRENCH.nameOf("fr"));
	}

	@Test
	void unknownCodesHaveNoName() {
		Assertions.assertEquals(Optional.empty(), TranslationLanguage.ENGLISH.nameOf(null));
		Assertions.assertEquals(Optional.empty(), TranslationLanguage.ENGLISH.nameOf(""));
	}
}
