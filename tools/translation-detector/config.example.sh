# Copy outside the repo, fill in the paths, and pass the copy to run_pipeline.sh.
# Nothing under these paths is committed; chat-derived inputs stay on the machine that builds them.
TATOEBA_DOWNLOADS=/path/to/tatoeba/downloads
EXCLUDED_CORPUS=/path/to/labelled/corpus.tsv
CHAT_BOOST=/path/to/chat/stats.pkl
REAL_SET=/path/to/real.tsv
CORPUS_SET=/path/to/corpus.tsv
SYNTH_SET=/path/to/synth.tsv
CURATED_DIR=/path/to/core/src/main/resources/cc/fascinated/fascinatedutils/systems/chat/translate/detection
JAVA_SOURCE=/path/to/core/src/main/java
LOMBOK_JAR=/path/to/lombok.jar
FOREIGN_WEIGHT=2
FOREIGN_BUDGET=0.5
CALIBRATION_SETS=/path/to/calibration/sets
CALIBRATION_NAMES=rawdev,rawtest,fresh,cdev,ctest,one,extra
