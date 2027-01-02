"""Builds the per-language skip word lists shipped as words/<code>.txt.

Each list ranks words by their share of Tatoeba sentences. English words seen
in chat logs are boosted from a chat statistics pickle, hand-picked chat slang
is lifted to the rank of the 300th word, and the main languages keep 20000
entries while the background languages keep 4000. Hand-written gaming
vocabulary is then inserted at rank 1200 so that the ranks of the existing
words are preserved.
"""

import argparse
import collections
import os
import pickle
import re

from vocabulary import CHAT_VOCABULARY, CHAT_EXTRA_VOCABULARY, GAMING_VOCABULARY

MAIN_LIST_SIZE = 20000
BACKGROUND_LIST_SIZE = 4000
CHAT_REFERENCE_RANK = 300
GAMING_INSERT_POSITION = 1200
CYRILLIC_CODES = ("ru", "uk")
LANGUAGE_CODES = ("en", "es", "fr", "de", "pt", "it", "nl", "pl", "tr", "ru", "uk", "sv", "da", "no", "ro", "id", "fi", "hu", "cs", "vi")

def words(text):
	"""Splits text into lowercase letter-only words.

	@param text the text to split
	@return the words in order of appearance
	"""
	return re.findall(r"[^\W\d_]+", text.replace("İ", "i").lower())

def is_allowed_word(word, code):
	"""Checks that a word uses the script of its language and is a sensible length.

	@param word the candidate word
	@param code the language code whose script is expected
	@return true when the word may appear in the list
	"""
	if len(word) > 20:
		return False
	if code in CYRILLIC_CODES:
		return all("\u0400" <= character <= "\u04ff" for character in word)
	return all(character < "\u0250" or "\u1e00" <= character <= "\u1eff" for character in word)

def build_base_list(code, counts_directory, chat_boost, list_size):
	"""Ranks one language's words by corpus share before the gaming vocabulary is inserted.

	@param code the language code
	@param counts_directory the folder of per-language Tatoeba counts
	@param chat_boost map of English word to chat share, boosting words from chat logs
	@param list_size the maximum number of words to keep
	@return the ranked words
	"""
	with open(os.path.join(counts_directory, code), "rb") as counts_file:
		counts = pickle.load(counts_file)
	total = sum(counts.values())
	shares = collections.Counter()
	for word, count in counts.items():
		if count >= 2:
			shares[word] = count / total
	if code == "en":
		for word, share in chat_boost.items():
			shares[word] = max(shares[word], share)
	if code in CHAT_VOCABULARY:
		reference_share = shares.most_common(CHAT_REFERENCE_RANK + 1)[-1][1]
		for word in (CHAT_VOCABULARY[code] + " " + CHAT_EXTRA_VOCABULARY.get(code, "")).split():
			if word.isalpha():
				shares[word] = max(shares[word], reference_share)
	return [word for word, _ in shares.most_common() if is_allowed_word(word, code)][:list_size]

def insert_gaming_vocabulary(base_lists):
	"""Inserts the hand-written gaming words at rank 1200 of each list that has them.

	English additions are also dropped when another language's list already contains the word.

	@param base_lists map of language code to its ranked words before insertion
	@return map of language code to the final ranked words
	"""
	final_lists = dict(base_lists)
	other_language_words = {}
	for code, base_list in base_lists.items():
		other_language_words[code] = set(base_list)
	for code, additional_text in GAMING_VOCABULARY.items():
		old_list = base_lists[code]
		old_words = set(old_list)
		extra = [word for word in additional_text.split() if word not in old_words]
		if code == "en":
			others = set().union(*(other_language_words[other] for other in base_lists if other != "en"))
			extra = [word for word in extra if word not in others]
		merged = old_list[:GAMING_INSERT_POSITION] + extra + old_list[GAMING_INSERT_POSITION:]
		final_lists[code] = list(dict.fromkeys(merged))
	return final_lists

def main():
	"""Parses arguments, builds every language list and writes words/<code>.txt files."""
	parser = argparse.ArgumentParser(description=__doc__)
	parser.add_argument("--counts", required=True, help="folder of per-language counts from tatoeba_counts.py")
	parser.add_argument("--chat-boost", required=True, help="chat statistics pickle (stats.pkl) of English word shares")
	parser.add_argument("--out", required=True, help="folder to write words/<code>.txt into")
	arguments = parser.parse_args()
	with open(arguments.chat_boost, "rb") as chat_boost_file:
		chat_boost = pickle.load(chat_boost_file)
	base_lists = {}
	for code in LANGUAGE_CODES:
		list_size = MAIN_LIST_SIZE if code in CHAT_VOCABULARY else BACKGROUND_LIST_SIZE
		base_lists[code] = build_base_list(code, arguments.counts, chat_boost, list_size)
	final_lists = insert_gaming_vocabulary(base_lists)
	os.makedirs(arguments.out, exist_ok=True)
	for code in LANGUAGE_CODES:
		with open(os.path.join(arguments.out, f"{code}.txt"), "w", encoding="utf-8") as list_file:
			list_file.write("\n".join(final_lists[code]) + "\n")

if __name__ == "__main__":
	main()
