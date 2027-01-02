"""Trains the skip classifier's network and writes the weight rows of classifier.txt.

Inputs are the feature files written by FeatureDump for the real, corpus and
synthetic sets. Real chat gets the most weight, English targets are tripled,
and foreign mistakes cost more than missed foreign sentences. The thresholds
line is written as zeros here because calibrate_thresholds.py owns it.
"""

import argparse

import numpy as np

HIDDEN_UNITS = 16
EPOCHS = 28
BATCH_SIZE = 512
TARGET_LANGUAGE_COUNT = 11
THRESHOLD_PLACEHOLDER = 0.0
ENGLISH_TARGET_MULTIPLIER = 3.0
GROUP_BASE_WEIGHTS = (("real", 5.0), ("corpus", 2.0), ("synth", 0.5))
WEIGHT_DECAY = 3e-4
INITIAL_LEARNING_RATE = 0.01
LEARNING_RATE_DECAY = 0.93
RANDOM_SEED = 3

def load_feature_rows(feature_paths):
	"""Reads the feature rows of every group into arrays.

	@param feature_paths map of group name to its FeatureDump output file
	@return a tuple of (features, labels, weights, group names, target codes)
	"""
	features = []
	labels = []
	weights = []
	groups = []
	targets = []
	for group_name, base_weight in GROUP_BASE_WEIGHTS:
		with open(feature_paths[group_name]) as feature_file:
			for line in feature_file:
				parts = line.split()
				language, target = parts[1], parts[2]
				features.append(parts[3:])
				labels.append(1.0 if language == target or language == "n" else 0.0)
				weights.append(base_weight * (ENGLISH_TARGET_MULTIPLIER if target == "en" else 1.0))
				groups.append(group_name)
				targets.append(target)
	return (np.array(features, np.float32), np.array(labels, np.float32), np.array(weights, np.float32),
			np.array(groups), np.array(targets))

def balance_weights(weights, labels, targets, foreign_weight):
	"""Balances positive and negative examples inside each target and penalises foreign mistakes.

	@param weights the base example weights, modified in place
	@param labels 1 for sentences in the target language, 0 for foreign ones
	@param targets the target language code of each example
	@param foreign_weight the multiplier applied to negative examples
	@return the normalised weights with mean 1
	"""
	for target in set(targets):
		positive = (targets == target) & (labels == 1)
		negative = (targets == target) & (labels == 0)
		total = weights[positive].sum() + weights[negative].sum()
		weights[positive] *= total / 2 / weights[positive].sum()
		weights[negative] *= foreign_weight * total / 2 / weights[negative].sum()
	return weights / weights.mean()

def train_network(features, labels, weights):
	"""Trains the one-hidden-layer network with Adam and returns its parameters.

	@param features the raw feature matrix
	@param labels the 0/1 label of each row
	@param weights the normalised example weights
	@return a tuple of (hidden weights, hidden bias, output weights, output bias, feature mean, feature scale)
	"""
	mean = features.mean(0)
	scale = features.std(0) + 1e-6
	normalised = (features - mean) / scale
	random_generator = np.random.default_rng(RANDOM_SEED)
	params = [
		random_generator.normal(0, 0.3, (normalised.shape[1], HIDDEN_UNITS)).astype(np.float32),
		np.zeros(HIDDEN_UNITS, np.float32),
		random_generator.normal(0, 0.3, HIDDEN_UNITS).astype(np.float32),
		np.zeros((), np.float32),
	]
	first_moments = [np.zeros_like(param) for param in params]
	second_moments = [np.zeros_like(param) for param in params]
	step = 0
	for epoch in range(EPOCHS):
		order = random_generator.permutation(len(labels))
		learning_rate = INITIAL_LEARNING_RATE * (LEARNING_RATE_DECAY ** epoch)
		for start in range(0, len(labels), BATCH_SIZE):
			batch = order[start:start + BATCH_SIZE]
			hidden_weights, hidden_bias, output_weights, output_bias = params
			hidden = np.tanh(normalised[batch] @ hidden_weights + hidden_bias)
			output = hidden @ output_weights + output_bias
			probability = 1 / (1 + np.exp(-output))
			gradient = weights[batch] * (probability - labels[batch]) / len(batch)
			hidden_gradient = np.outer(gradient, output_weights) * (1 - hidden * hidden)
			gradients = [
				normalised[batch].T @ hidden_gradient + WEIGHT_DECAY * hidden_weights,
				hidden_gradient.sum(0),
				hidden.T @ gradient + WEIGHT_DECAY * output_weights,
				gradient.sum(),
			]
			step += 1
			for index in range(4):
				first_moments[index] = 0.9 * first_moments[index] + 0.1 * gradients[index]
				second_moments[index] = 0.999 * second_moments[index] + 0.001 * gradients[index] ** 2
				corrected_first = first_moments[index] / (1 - 0.9 ** step)
				corrected_second = second_moments[index] / (1 - 0.999 ** step)
				params[index] = params[index] - learning_rate * corrected_first / (np.sqrt(corrected_second) + 1e-8)
	hidden_weights, hidden_bias, output_weights, output_bias = params
	return hidden_weights, hidden_bias, output_weights, output_bias, mean, scale

def format_row(values):
	"""Formats one row of classifier.txt.

	@param values the numbers of the row
	@return the row as space separated %.5g values
	"""
	return " ".join("%.5g" % value for value in np.atleast_1d(values))

def write_classifier(output_path, network):
	"""Writes the weight rows of classifier.txt in the order the Java loader reads them.

	@param output_path the file to write
	@param network the trained parameters from train_network
	"""
	hidden_weights, hidden_bias, output_weights, output_bias, mean, scale = network
	lines = [
		format_row(mean),
		format_row(scale),
		format_row(np.full(TARGET_LANGUAGE_COUNT, THRESHOLD_PLACEHOLDER)),
		format_row(np.append(output_weights, output_bias)),
	]
	lines += [format_row(np.append(hidden_weights[:, unit], hidden_bias[unit])) for unit in range(HIDDEN_UNITS)]
	with open(output_path, "w") as classifier_file:
		classifier_file.write("\n".join(lines) + "\n")

def main():
	"""Parses arguments, trains the network and writes the classifier file."""
	parser = argparse.ArgumentParser(description=__doc__)
	parser.add_argument("--real", required=True, help="FeatureDump output for the real chat set")
	parser.add_argument("--corpus", required=True, help="FeatureDump output for the corpus set")
	parser.add_argument("--synth", required=True, help="FeatureDump output for the synthetic set")
	parser.add_argument("--foreign-weight", type=float, required=True, help="penalty multiplier for foreign mistakes")
	parser.add_argument("--out", required=True, help="classifier file to write")
	arguments = parser.parse_args()
	feature_paths = {"real": arguments.real, "corpus": arguments.corpus, "synth": arguments.synth}
	features, labels, weights, _, targets = load_feature_rows(feature_paths)
	weights = balance_weights(weights, labels, targets, arguments.foreign_weight)
	network = train_network(features, labels, weights)
	write_classifier(arguments.out, network)

if __name__ == "__main__":
	main()
