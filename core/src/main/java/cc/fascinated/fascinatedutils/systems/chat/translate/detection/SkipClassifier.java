package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import java.util.List;

/**
 * A small neural network, trained offline, that weighs the features of a message into the decision to translate it or not.
 * The threshold is set high enough that a foreign message is rarely mistaken for the target language.
 */
class SkipClassifier {
	private final float[] means;
	private final float[] scales;
	/**
	 * One row for each hidden unit: a weight for each feature, then the bias.
	 */
	private final float[][] hiddenWeights;
	/**
	 * A weight for each hidden unit, then the bias.
	 */
	private final float[] outputWeights;
	/**
	 * One threshold for each language, in {@link ModelLanguage} order.
	 */
	private final float[] thresholds;

	/**
	 * Loads the trained weights bundled with the detector.
	 */
	SkipClassifier() {
		this(new WordLists().load("classifier.txt"));
	}

	/**
	 * Loads the trained weights from the lines of a {@code classifier.txt} file, so calibration can score with weights
	 * other than the bundled ones.
	 *
	 * @param lines the non-empty rows of the file: means, scales, thresholds, output weights, then one row per hidden unit
	 */
	SkipClassifier(List<String> lines) {
		List<float[]> rows = lines.stream().map(String::trim).filter((line) -> !line.isEmpty()).map(SkipClassifier::parseRow).toList();
		this.means = rows.get(0);
		this.scales = rows.get(1);
		this.thresholds = rows.get(2);
		this.outputWeights = rows.get(3);
		this.hiddenWeights = rows.subList(4, rows.size()).toArray(float[][]::new);
	}

	/**
	 * Decides whether the features are those of a message in the target language.
	 *
	 * @param features the values from {@link FeatureExtractor#features}
	 * @param target   the language the features were measured against
	 * @return {@code true} when the message does not need translating
	 */
	boolean accepts(float[] features, ModelLanguage target) {
		return score(features) >= thresholds[target.ordinal()];
	}

	/**
	 * Runs the network over the features. The thresholds are not applied, so calibration can compare raw scores.
	 *
	 * @param features the values from {@link FeatureExtractor#features}
	 * @return the network output
	 */
	double score(float[] features) {
		double output = outputWeights[hiddenWeights.length];
		for (int unit = 0; unit < hiddenWeights.length; unit++) {
			float[] weights = hiddenWeights[unit];
			double sum = weights[features.length];
			for (int index = 0; index < features.length; index++) {
				sum += weights[index] * (features[index] - means[index]) / scales[index];
			}
			output += outputWeights[unit] * Math.tanh(sum);
		}
		return output;
	}

	/**
	 * Parses one whitespace separated row of numbers.
	 *
	 * @param line the row text
	 * @return the values in order
	 */
	private static float[] parseRow(String line) {
		String[] values = line.split("\\s+");
		float[] row = new float[values.length];
		for (int i = 0; i < values.length; i++) {
			row[i] = Float.parseFloat(values[i]);
		}
		return row;
	}
}
