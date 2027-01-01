#!/usr/bin/env python3
"""Writes the release body: the CHANGELOG bullets that are new since the previous release.

A bullet is new when its exact text is missing from the changelog at the previous release, so released bullets are never
repeated. Highlights keep their own heading, and everything else goes under Other changes.
"""
import argparse
import sys
from pathlib import Path

HIGHLIGHTS_HEADING = "### Highlights"
OTHER_CHANGES_HEADING = "### Other changes"
NO_CHANGES_MESSAGE = "No player-facing changes."


def read_text_or_empty(file_path):
    """Returns a file's text, or an empty string when the file is missing.

    @param file_path the file to read; the previous changelog may not exist for the first release
    @return the file text, or an empty string when the file does not exist
    """
    if not file_path.is_file():
        return ""
    return file_path.read_text(encoding="utf-8")


def read_bullets(changelog_text):
    """Returns every bullet of a changelog in file order, tagged with whether it is a highlight.

    Bullets under a date without a heading count as other changes. Only lines starting with a dash are bullets; the
    headings and dates around them are skipped.

    @param changelog_text the CHANGELOG.md text
    @return a list of (is_highlight, bullet_line) pairs
    """
    bullets = []
    in_highlights = False
    for raw_line in changelog_text.splitlines():
        line = raw_line.rstrip()
        if line.startswith("## "):
            in_highlights = False
        elif line == HIGHLIGHTS_HEADING:
            in_highlights = True
        elif line == OTHER_CHANGES_HEADING:
            in_highlights = False
        elif line.startswith("- "):
            bullets.append((in_highlights, line))
    return bullets


def build_release_notes(changelog_text, previous_text, build):
    """Builds the release body from the bullets that the previous release did not have.

    @param changelog_text the current CHANGELOG.md text
    @param previous_text the CHANGELOG.md text at the previous release, or an empty string for the first release
    @param build the short commit SHA that names the release
    @return the release body in markdown
    """
    previous_bullets = {line for _, line in read_bullets(previous_text)}
    new_bullets = [(is_highlight, line) for is_highlight, line in read_bullets(changelog_text)
                   if line not in previous_bullets]

    title = f"## Alumite build-{build}"
    if not new_bullets:
        return f"{title}\n\n{NO_CHANGES_MESSAGE}\n"

    highlights = [line for is_highlight, line in new_bullets if is_highlight]
    other_changes = [line for is_highlight, line in new_bullets if not is_highlight]

    lines = [title, ""]
    if highlights:
        lines += [HIGHLIGHTS_HEADING, *highlights, ""]
        if other_changes:
            lines += [OTHER_CHANGES_HEADING]
    lines += other_changes
    return "\n".join(lines) + "\n"


def main(arguments):
    """Reads the changelogs, writes the release body and returns the process exit code.

    @param arguments the command line arguments without the program name
    @return 0 on success
    """
    parser = argparse.ArgumentParser(description="Write the release notes from CHANGELOG.md.")
    parser.add_argument("--changelog", type=Path, required=True, help="path to the current CHANGELOG.md")
    parser.add_argument("--previous", type=Path, required=True,
                        help="path to CHANGELOG.md at the previous release; missing or empty means none")
    parser.add_argument("--build", required=True, help="short commit SHA used in the release title")
    parser.add_argument("--output", type=Path, required=True, help="file to write the release body to")
    parsed = parser.parse_args(arguments)

    if not parsed.changelog.is_file():
        print(f"changelog not found: {parsed.changelog}", file=sys.stderr)
        return 1

    changelog_text = parsed.changelog.read_text(encoding="utf-8")
    previous_text = read_text_or_empty(parsed.previous)
    release_notes = build_release_notes(changelog_text, previous_text, parsed.build)

    parsed.output.parent.mkdir(parents=True, exist_ok=True)
    parsed.output.write_text(release_notes, encoding="utf-8")
    print(f"wrote release notes to {parsed.output}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
