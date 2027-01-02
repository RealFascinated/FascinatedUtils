# Translation detector build tools

These scripts rebuild the data the "already in target language" skip check ships
with: `words/<code>.txt` and `classifier.txt` under
`core/src/main/resources/cc/fascinated/fascinatedutils/systems/chat/translate/detection/`.
No chat text, player names or labelled corpora are stored here. Every chat-derived
input is a path passed on the command line or in the config file.

## Files

| File | Role |
| --- | --- |
| `tatoeba_counts.py` | Counts words per language from Tatoeba dumps, skipping the evaluation corpus and a hash holdout. |
| `word_lists.py` | Ranks words into `words/<code>.txt`, adds chat slang and inserts the hand-written gaming vocabulary at rank 1200. |
| `vocabulary.py` | The hand-written chat and gaming word tables. |
| `FeatureDump.java` | Writes the feature rows that training reads, using the detector's own classes. |
| `train_classifier.py` | Trains the small network and writes the weight rows of `classifier.txt`. |
| `Study.java` | Scores calibration sets with the network in `classifier.txt` through the detector's `SkipClassifier.score`, for threshold calibration. |
| `calibrate_thresholds.py` | Picks the per-language thresholds (line 3 of `classifier.txt`) from the scores. |
| `run_pipeline.sh` | Runs the steps in order. `config.example.sh` lists its settings. |

## Inputs

| Setting | Source | Notes |
| --- | --- | --- |
| `TATOEBA_DOWNLOADS` | [Tatoeba downloads](https://tatoeba.org/en/downloads) | `<tag>/<tag>_sentences.tsv` or `<tag>.bz2` per language. CC BY 2.0 FR. |
| `EXCLUDED_CORPUS` | Labelled evaluation corpus | Its sentences are not counted. Contains chat lines, so keep it local. |
| `CHAT_BOOST` | Chat-log aggregate (`stats.pkl`) | Words used by at least 25 senders in game chat. Produced outside this repo, never committed. |
| `REAL_SET`, `CORPUS_SET`, `SYNTH_SET` | Labelled rows, `language<TAB>message` | Training data. Real chat is private. |
| `CURATED_DIR` | `interjections.txt`, `neutral.txt`, `loans.txt` | Hand-curated word sets already shipped with the detector. |
| `CALIBRATION_SETS` | Labelled calibration sets | Private, path only. |

## Steps

1. `tatoeba_counts.py` writes one counts pickle per language.
2. `word_lists.py` builds the ranked lists, boosts English chat words from `CHAT_BOOST`, and inserts the gaming vocabulary.
3. The detector Java is compiled from `JAVA_SOURCE` with `FeatureDump`, and features are written for the real, corpus and synthetic sets.
4. `train_classifier.py` trains the weights. Real chat is weighted 5, corpus 2, synthetic 0.5, English targets are tripled, and foreign mistakes are multiplied by `FOREIGN_WEIGHT`.
5. `Study` scores the calibration sets with the trained classifier, and `calibrate_thresholds.py` writes the thresholds into line 3.

Run it with:

```sh
cp tools/translation-detector/config.example.sh /path/outside/repo/config.sh  # then edit
sh tools/translation-detector/run_pipeline.sh /path/to/work /path/to/out /path/outside/repo/config.sh
```

`<out>` receives `words/` and `classifier.txt`. Copy them into the resource folder
after checking the diff.

## Verification status

- `words/*.txt`: all 20 lists rebuilt from the inputs above are byte-identical to the shipped lists.
- Weights: `train_classifier.py` reproduces every shipped weight row exactly when given the saved `detect/feat_*.txt` files. Retraining with the current lists gives slightly different weights, because the gaming words were added to the lists after the classifier was trained.
- Scoring: `Study.java` reproduces the d3 reference scores exactly (max difference 0.0 on `rawdev` and `cdev`, using the shipped weights).
- Thresholds: the pipeline runs end to end. With regenerated weights, the default budget (`FOREIGN_BUDGET=0.5`) and the seven default sets, thresholds are `1.092 1.808 1.26 1.307 1.598 1.079 2.193 0.699 1.639 -2.95 -1.354` (en es fr de pt it nl pl tr ru uk), against shipped `1.35 1.895 1.712 1.084 1.362 0.438 1.715 1.456 1.437 -4.09 -2.231`. Calibrating the d3 reference scores at budget 0.75 with `conda_valid` added matches the shipped values for es, fr, pt, it, ru and uk, and is within 0.05 for de, nl, pl and tr. English (0.515 against 1.35) does not match, so the shipped budget and set list are not fully known yet.
