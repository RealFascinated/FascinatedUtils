"""Counts word frequencies per language from Tatoeba sentence dumps.

Sentences that appear in the labelled evaluation corpus are skipped so the
word lists never see the evaluation text, and roughly 10% of sentences are
held out by hash so the same split is reproduced on every run.
"""

import argparse
import bz2
import collections
import hashlib
import multiprocessing
import os
import pickle
import re

TATOEBA_TAG_BY_CODE = {
	"en": "eng", "es": "spa", "fr": "fra", "de": "deu", "pt": "por", "it": "ita", "nl": "nld",
	"pl": "pol", "tr": "tur", "ru": "rus", "uk": "ukr", "sv": "swe", "da": "dan", "no": "nob",
	"ro": "ron", "id": "ind", "fi": "fin", "hu": "hun", "cs": "ces", "vi": "vie",
}

HOLDOUT_FIRST_BYTE_LIMIT = 26

def words(text):
	"""Splits text into lowercase letter-only words, the tokenisation the word lists are built from.

	@param text the sentence to split
	@return the words in order of appearance
	"""
	return re.findall(r"[^\W\d_]+", text.replace("İ", "i").lower())

def open_sentences(downloads_directory, tag):
	"""Opens the Tatoeba sentence dump for one language, either extracted or as a .bz2 archive.

	@param downloads_directory the folder holding the Tatoeba dumps
	@param tag the three letter Tatoeba language tag
	@return an open text handle over the tab separated sentence file
	"""
	extracted = os.path.join(downloads_directory, tag, f"{tag}_sentences.tsv")
	if os.path.isfile(extracted):
		return open(extracted, encoding="utf-8")
	return bz2.open(os.path.join(downloads_directory, f"{tag}.bz2"), "rt", encoding="utf-8")

def load_excluded_sentences(excluded_corpus_path):
	"""Reads the sentences of the labelled evaluation corpus that must not be counted.

	@param excluded_corpus_path a tab separated file whose last column is the sentence text
	@return the set of excluded sentences
	"""
	with open(excluded_corpus_path, encoding="utf-8") as corpus_file:
		return {line.strip().split("\t")[-1] for line in corpus_file}

def count_language(job):
	"""Counts words for one language and pickles the counter into the output folder.

	@param job a tuple of (code, downloads directory, excluded sentences, output directory)
	"""
	code, downloads_directory, excluded_sentences, output_directory = job
	counter = collections.Counter()
	with open_sentences(downloads_directory, TATOEBA_TAG_BY_CODE[code]) as sentence_file:
		for line in sentence_file:
			sentence = line.rstrip("\n").split("\t")[2]
			if sentence in excluded_sentences or hashlib.sha1(sentence.encode()).digest()[0] < HOLDOUT_FIRST_BYTE_LIMIT:
				continue
			counter.update(words(sentence))
	with open(os.path.join(output_directory, code), "wb") as counts_file:
		pickle.dump(counter, counts_file)

def main():
	"""Parses arguments and counts every configured language in parallel."""
	parser = argparse.ArgumentParser(description=__doc__)
	parser.add_argument("--downloads", required=True, help="folder with the Tatoeba sentence dumps")
	parser.add_argument("--excluded-corpus", required=True, help="labelled corpus whose sentences are skipped")
	parser.add_argument("--out", required=True, help="folder to write one counts pickle per language into")
	arguments = parser.parse_args()
	os.makedirs(arguments.out, exist_ok=True)
	excluded_sentences = load_excluded_sentences(arguments.excluded_corpus)
	jobs = [(code, arguments.downloads, excluded_sentences, arguments.out) for code in TATOEBA_TAG_BY_CODE]
	with multiprocessing.Pool(8) as pool:
		pool.map(count_language, jobs)

if __name__ == "__main__":
	main()
