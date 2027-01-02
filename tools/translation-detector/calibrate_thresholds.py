"""Sets the per-language decision thresholds in classifier.txt from scored calibration sets.

For each target language, the threshold is the lowest score that keeps the share of wrongly skipped
foreign messages within --budget percent in every calibration set, so one set cannot hide a regression
in another. Messages the word rules already force are counted against the budget first. Rewrites the
third line of classifier.txt in place. Inputs are the scores written by Study (one .scores file per set)
and the matching set .tsv files. Run with `python3 -I`.
"""

import argparse
from pathlib import Path

import numpy as np

TARGET_LANGUAGE_CODES = ["en", "es", "fr", "de", "pt", "it", "nl", "pl", "tr", "ru", "uk"]
CALIBRATION_SET_NAMES = ["rawdev", "rawtest", "fresh", "cdev", "ctest", "one", "extra"]
# A set must have this many foreign rows for a language before it constrains that language's threshold.
MINIMUM_FOREIGN_ROWS = 100
# Lowest threshold the calibration may produce; the classifier output can be negative.
THRESHOLD_FLOOR = -5.0
# Small margin above the last accepted score so the boundary message is not skipped by rounding.
THRESHOLD_MARGIN = 0.002
THRESHOLD_TIE_OFFSET = 1e-3
THRESHOLD_LINE_INDEX = 2
FOREIGN_TARGET_FEATURE_INDEX = 3
CLEAN_LABEL = "n"
CONFLICT_LABEL = "any"
# Score rows are: index, language, source, target, then numbers: skipped, score, word count, features..., forced, script ok.
FIELDS_BEFORE_NUMBERS = 4
# Within the numbers, the fourth feature (index 3 of FeatureExtractor) decides which messages may be calibrated.
FOURTH_FEATURE_COLUMN = 6


def read_lines(path):
    """Returns the lines of a text file without their line endings, split the way Python's line iteration splits them."""
    with path.open(encoding="utf-8") as text_file:
        return [line.rstrip("\n") for line in text_file]


def read_scored_set(scores_path, set_path):
    """Returns the columns of one scored set, with conflicting or empty-text labels cleaned the same way as the evaluator."""
    rows = [line.split() for line in read_lines(scores_path)]
    set_lines = read_lines(set_path)
    set_labels = [line.split("\t")[0] for line in set_lines]
    set_texts = [line.split("\t")[-1].strip().lower() for line in set_lines]
    labels_by_text = {}
    for text, label in zip(set_texts, set_labels):
        labels_by_text.setdefault(text, set()).add(label)

    row_texts = [set_texts[int(row[0])] for row in rows]
    language = np.array([row[1] for row in rows])
    target = np.array([row[3] for row in rows])
    numbers = np.array([row[FIELDS_BEFORE_NUMBERS:] for row in rows], np.float32)
    conflict = np.array([len(labels_by_text[text] - {CLEAN_LABEL}) > 1 for text in row_texts], dtype=bool)
    empty = numbers[:, 2] == 0
    language = np.where(conflict, CONFLICT_LABEL, np.where(empty & (language != CONFLICT_LABEL), CLEAN_LABEL, language))
    return {
        "target": target,
        "foreign": (language != target) & (language != CONFLICT_LABEL) & (language != CLEAN_LABEL),
        "score": numbers[:, 1],
        "words": numbers[:, 2],
        "forced": numbers[:, -2] > 0,
        "script_ok": numbers[:, -1] > 0,
        "fourth_feature": numbers[:, FOURTH_FEATURE_COLUMN],
    }


def calibrate(scored_sets, budget_percent):
    """Returns one threshold per target language in TARGET_LANGUAGE_CODES order."""
    thresholds = []
    for code in TARGET_LANGUAGE_CODES:
        threshold = THRESHOLD_FLOOR
        for scored_set in scored_sets.values():
            foreign_rows = scored_set["foreign"] & (scored_set["target"] == code)
            if foreign_rows.sum() < MINIMUM_FOREIGN_ROWS:
                continue
            allowed = int(foreign_rows.sum() * budget_percent / 100)
            forced_count = (foreign_rows & scored_set["forced"]).sum()
            eligible = (scored_set["words"] == 1) | (scored_set["fourth_feature"] > 0)
            candidates = np.sort(scored_set["score"][foreign_rows & ~scored_set["forced"] & scored_set["script_ok"] & eligible])[::-1]
            remaining = allowed - forced_count
            if remaining < 0:
                remaining = 0
            if remaining < len(candidates):
                threshold = max(threshold, float(candidates[remaining]) + THRESHOLD_TIE_OFFSET)
        thresholds.append(round(threshold + THRESHOLD_MARGIN, 3))
    return thresholds


def main():
    """Calibrates the thresholds and writes them into the third line of classifier.txt."""
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--scores", required=True, type=Path, help="Directory holding <set>.scores files written by Study.")
    parser.add_argument("--sets", required=True, type=Path, help="Directory holding the matching <set>.tsv files.")
    parser.add_argument("--classifier", required=True, type=Path, help="classifier.txt whose threshold line is rewritten.")
    parser.add_argument("--budget", required=True, type=float, help="Allowed wrongly skipped foreign share, in percent.")
    parser.add_argument("--sets-names", default=",".join(CALIBRATION_SET_NAMES), help="Comma-separated calibration set names.")
    arguments = parser.parse_args()

    scored_sets = {
        name: read_scored_set(arguments.scores / f"{name}.scores", arguments.sets / f"{name}.tsv")
        for name in arguments.sets_names.split(",")
    }
    thresholds = calibrate(scored_sets, arguments.budget)

    lines = read_lines(arguments.classifier)
    lines[THRESHOLD_LINE_INDEX] = " ".join("%.5g" % threshold for threshold in thresholds)
    arguments.classifier.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("thresholds", " ".join("%.5g" % threshold for threshold in thresholds))


if __name__ == "__main__":
    main()
