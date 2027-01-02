package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationLanguage;

import java.util.List;
import java.util.Optional;

/**
 * Tells apart languages that share a script, using word lists, spelling models and a trained classifier.
 */
public class WordModelMatcher {
	private final FeatureExtractor featureExtractor;
	private final SkipClassifier classifier = new SkipClassifier();

	/**
	 * Loads the models.
	 *
	 * @param tokenizer the tokenizer that produces the words to be matched
	 */
	public WordModelMatcher(MessageTokenizer tokenizer) {
		this.featureExtractor = new FeatureExtractor(tokenizer);
	}

	/**
	 * Checks whether words are in the target language.
	 *
	 * @param words  the content words of a message, not empty
	 * @param target a language that has a word list
	 * @return {@code true} when the words are confidently in the target language
	 */
	public boolean matches(List<String> words, TranslationLanguage target) {
		Optional<ModelLanguage> modelLanguage = ModelLanguage.of(target);
		if (modelLanguage.isEmpty()) {
			return false;
		}
		float[] features = featureExtractor.features(words, modelLanguage.get());
		// A single inflected or misspelled word can still have distinctive spelling. With several
		// unrelated unknown words the spelling model alone is unreliable.
		return (words.size() == 1 || features[FeatureExtractor.TARGET_LISTED_SHARE_INDEX] > 0)
				&& classifier.accepts(features, modelLanguage.get());
	}
}
