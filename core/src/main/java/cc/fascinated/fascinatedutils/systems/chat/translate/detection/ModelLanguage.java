package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationLanguage;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

/**
 * The languages that have a word list. Those that cannot be translation targets are only there so that text in them is not
 * mistaken for a target language.
 */
@Getter
@RequiredArgsConstructor
enum ModelLanguage {
	ENGLISH("en", Character.UnicodeScript.LATIN, TranslationLanguage.ENGLISH),
	SPANISH("es", Character.UnicodeScript.LATIN, TranslationLanguage.SPANISH),
	FRENCH("fr", Character.UnicodeScript.LATIN, TranslationLanguage.FRENCH),
	GERMAN("de", Character.UnicodeScript.LATIN, TranslationLanguage.GERMAN),
	PORTUGUESE("pt", Character.UnicodeScript.LATIN, TranslationLanguage.PORTUGUESE),
	ITALIAN("it", Character.UnicodeScript.LATIN, TranslationLanguage.ITALIAN),
	DUTCH("nl", Character.UnicodeScript.LATIN, TranslationLanguage.DUTCH),
	POLISH("pl", Character.UnicodeScript.LATIN, TranslationLanguage.POLISH),
	TURKISH("tr", Character.UnicodeScript.LATIN, TranslationLanguage.TURKISH),
	RUSSIAN("ru", Character.UnicodeScript.CYRILLIC, TranslationLanguage.RUSSIAN),
	UKRAINIAN("uk", Character.UnicodeScript.CYRILLIC, TranslationLanguage.UKRAINIAN),
	SWEDISH("sv", Character.UnicodeScript.LATIN, null),
	DANISH("da", Character.UnicodeScript.LATIN, null),
	NORWEGIAN("no", Character.UnicodeScript.LATIN, null),
	ROMANIAN("ro", Character.UnicodeScript.LATIN, null),
	INDONESIAN("id", Character.UnicodeScript.LATIN, null),
	FINNISH("fi", Character.UnicodeScript.LATIN, null),
	HUNGARIAN("hu", Character.UnicodeScript.LATIN, null),
	CZECH("cs", Character.UnicodeScript.LATIN, null),
	VIETNAMESE("vi", Character.UnicodeScript.LATIN, null);

	private final String code;
	private final Character.UnicodeScript script;
	private final TranslationLanguage translationLanguage;

	/**
	 * Finds the word list language of a translation target.
	 *
	 * @param target the translation target
	 * @return the matching language, or empty for targets recognised by their script alone
	 */
	static Optional<ModelLanguage> of(TranslationLanguage target) {
		for (ModelLanguage language : values()) {
			if (language.translationLanguage == target) {
				return Optional.of(language);
			}
		}
		return Optional.empty();
	}
}
