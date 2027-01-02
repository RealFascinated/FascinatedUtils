#!/bin/sh
# Rebuilds the language detector's word lists and classifier.txt from the source data.
#
# usage: run_pipeline.sh <work-dir> <out-dir> <config-file>
#
# Word lists and weights are written to <out-dir> before the threshold step runs,
# so a failure in the threshold step leaves the first two outputs in place.
# The config file sets these variables (see README.md for where each input comes from):
#   TATOEBA_DOWNLOADS   Tatoeba dumps, <tag>/<tag>_sentences.tsv or <tag>.bz2
#   EXCLUDED_CORPUS     labelled evaluation corpus whose sentences are not counted
#   CHAT_BOOST          chat statistics pickle (stats.pkl) of English word shares
#   REAL_SET            labelled real chat rows, "language<TAB>message"
#   CORPUS_SET          labelled corpus rows, same format
#   SYNTH_SET           synthetic rows, same format
#   CURATED_DIR         hand-curated interjections.txt, neutral.txt and loans.txt
#   JAVA_SOURCE         core/src/main/java of the project
#   LOMBOK_JAR          lombok jar used by javac
#   FOREIGN_WEIGHT      cost multiplier for foreign mistakes when training
#   FOREIGN_BUDGET      allowed wrongly skipped foreign share, in percent
#   CALIBRATION_SETS    directory of calibration sets (<name>.tsv)
#   CALIBRATION_NAMES   comma-separated calibration set names
set -eu

if [ "$#" -ne 3 ]; then
	echo "usage: $0 <work-dir> <out-dir> <config-file>" >&2
	exit 2
fi
WORK=$1
OUT=$2
. "$3"

TOOLS=$(cd "$(dirname "$0")" && pwd)
RESOURCE_PATH=cc/fascinated/fascinatedutils/systems/chat/translate/detection
TRANSLATE_SOURCE="$JAVA_SOURCE/cc/fascinated/fascinatedutils/systems/chat/translate"
STAGING="$WORK/staging"
CLASSES="$WORK/classes"
COUNTS="$WORK/counts"
FEATURES="$WORK/features"
SCORES="$WORK/scores"

rm -rf "$STAGING" "$CLASSES" "$COUNTS" "$FEATURES" "$SCORES"
mkdir -p "$WORK" "$OUT" "$STAGING/$RESOURCE_PATH" "$CLASSES" "$FEATURES" "$SCORES"

echo "== word counts"
python3 -I "$TOOLS/tatoeba_counts.py" --downloads "$TATOEBA_DOWNLOADS" --excluded-corpus "$EXCLUDED_CORPUS" --out "$COUNTS"

echo "== word lists"
# Not run with -I: it imports vocabulary.py from this folder, and reads only the pipeline's own pickles.
python3 "$TOOLS/word_lists.py" --counts "$COUNTS" --chat-boost "$CHAT_BOOST" --out "$STAGING/$RESOURCE_PATH/words"
cp "$CURATED_DIR/interjections.txt" "$CURATED_DIR/neutral.txt" "$CURATED_DIR/loans.txt" "$STAGING/$RESOURCE_PATH/"

echo "== compile detector and feature harness"
javac -nowarn -d "$CLASSES" -cp "$LOMBOK_JAR" -processorpath "$LOMBOK_JAR" -sourcepath "$JAVA_SOURCE" \
	"$JAVA_SOURCE/cc/fascinated/fascinatedutils/systems/chat/translate/detection/"*.java \
	"$TRANSLATE_SOURCE/TranslationLanguage.java" "$TOOLS/FeatureDump.java" "$TOOLS/Study.java"

echo "== features"
for name in real corpus synth; do
	case "$name" in
		real) set_path=$REAL_SET ;;
		corpus) set_path=$CORPUS_SET ;;
		synth) set_path=$SYNTH_SET ;;
	esac
	java -cp "$CLASSES:$STAGING" cc.fascinated.fascinatedutils.systems.chat.translate.detection.FeatureDump \
		"$set_path" "$FEATURES/feat_$name.txt"
done

echo "== train classifier weights"
python3 -I "$TOOLS/train_classifier.py" --real "$FEATURES/feat_real.txt" --corpus "$FEATURES/feat_corpus.txt" \
	--synth "$FEATURES/feat_synth.txt" --foreign-weight "$FOREIGN_WEIGHT" --out "$WORK/classifier.txt"

echo "== write word lists and weights"
rm -rf "$OUT/words"
cp -r "$STAGING/$RESOURCE_PATH/words" "$OUT/words"
cp "$WORK/classifier.txt" "$OUT/classifier.txt"

echo "== score calibration sets"
javac -nowarn -d "$CLASSES" -cp "$CLASSES:$LOMBOK_JAR" -sourcepath "$JAVA_SOURCE" "$TOOLS/Study.java"
SET_PATHS=""
for name in $(echo "$CALIBRATION_NAMES" | tr ',' ' '); do
	SET_PATHS="$SET_PATHS $CALIBRATION_SETS/$name"
done
java -Xmx1g -Dout="$SCORES" -Dclassifier="$WORK/classifier.txt" -cp "$CLASSES:$STAGING" \
	cc.fascinated.fascinatedutils.systems.chat.translate.detection.Study $SET_PATHS

echo "== thresholds"
python3 -I "$TOOLS/calibrate_thresholds.py" --scores "$SCORES" --sets "$CALIBRATION_SETS" \
	--classifier "$WORK/classifier.txt" --budget "$FOREIGN_BUDGET" --sets-names "$CALIBRATION_NAMES"
cp "$WORK/classifier.txt" "$OUT/classifier.txt"
echo "done: $OUT"
