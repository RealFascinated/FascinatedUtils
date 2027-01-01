---
name: release
description: Release a new Alumite build. Collects the changes since the last release, writes them to CHANGELOG.md, pushes, and starts the Create Release workflow.
disable-model-invocation: true
---

# Release

Releases only happen through this skill: `.github/workflows/create-release.yml` has no push trigger. Running the skill is the user's go-ahead to commit the changelog, push `main` and start the workflow.

## 1. Check the checkout

```sh
git branch --show-current
git status --short
git fetch --tags origin
git log --oneline HEAD..origin/main
```

- The branch must be `main` and not behind `origin/main`. Otherwise stop and tell the user.
- The release is built from what is pushed. Tell the user about uncommitted changes, which will not be in it, and never commit them as part of the release.

## 2. Find the changes since the last release

```sh
PREVIOUS_TAG="$(git describe --tags --match 'build-*' --abbrev=0)"
git log --no-merges --reverse --date=short --format='%h %ad %s' "$PREVIOUS_TAG"..HEAD
```

Skip changes that `CHANGELOG.md` already describes. Group the rest by commit date (`%ad`); each date gets its own section.

## 3. Decide which commits count

Include a commit when a player or server owner would notice it: a `feat`, a `fix` or `perf` that changes behaviour, a new or removed setting, a visible text change, a new Minecraft version.

Leave out refactors, tests, CI and build changes, docs, dependency bumps, dev-only tooling (perf harness, debug pipelines, instrumentation), and internal chores. Check the diff when the subject is unclear.

Skip a fix for a bug that was introduced and fixed within the same unreleased work. If the bug only exists in commits that are not in any release yet, the fix needs no entry.

## 4. Work out the versions

Read each commit's changed files (`git show --name-only <hash>`) and the current location of that code:

- A file under `versions/<mc>/` applies to that version only.
- A file under `common/` or `core/` applies to every target in `versions/targets.json`, unless the code itself gates on a version.
- When the subject names a version (for example "on 26.2"), the entry is for that version, provided the code change is version specific.
- When a commit touched a file that has since moved, `git grep` for the changed line in the current tree to see which targets carry it.

Version order is the order of the `minecraft` values in `versions/targets.json`: `1.21.11`, `26.1.2`, `26.2`, `26.3`, `26.4.1`.

## 5. Format

```markdown
## 2027-01-01

### Highlights
- **Account:** a failed token refresh no longer logs you out

### Other changes
- **Screenshots:** arrow keys are ignored while the delete popup is open `1.21.11/26.3`
```

Rules:

- Newest date first, one `## <date>` section per date.
- Every bullet is `- **Area:** plain player-facing wording` with no versions after it when the change affects every target in `versions/targets.json`. Otherwise it is followed by the affected versions in backticks.
- Versions: `a-b` for an unbroken run in version order (`26.2-26.4.1`), `a/b` for separate ones, mixable (`1.21.11/26.2-26.4.1`), a single version alone (`26.3`).
- No emojis anywhere.
- Highlights are the few major changes. Do not repeat a highlight under Other changes.
- Omit the `### Highlights` heading when a date has none. Then the bullets sit directly under the date with no `### Other changes` heading.
- Wording is for players: say what they see, not what the code does. Keep it short and lowercase after the area.

## 6. Write the changelog

Add the new dated sections at the top of `CHANGELOG.md`, below the `# Changelog` title. If a section for that date already exists, add the bullets to it.

The workflow publishes the bullets that are not in the changelog of the previous release, matched by exact text. Never edit a released bullet, or it is published again. To correct one, add a new bullet.

If there is nothing player-facing to release, ask the user whether to release anyway before going on.

Preview the release notes and show them to the user in full:

```sh
git show "$PREVIOUS_TAG:CHANGELOG.md" > "$TMPDIR/previous-changelog.md" 2>/dev/null || : > "$TMPDIR/previous-changelog.md"
python3 -I scripts/release-notes.py --changelog CHANGELOG.md --previous "$TMPDIR/previous-changelog.md" --build preview --output "$TMPDIR/release-notes.md"
```

## 7. Commit and push

Commit only `CHANGELOG.md`, then push:

```sh
git commit -m "docs(alumite): update the changelog" -- CHANGELOG.md
git push origin main
```

Skip the commit when the changelog did not change.

## 8. Start the release

```sh
gh workflow run create-release.yml --ref main
gh run list --workflow=create-release.yml --commit "$(git rev-parse HEAD)" --limit 1 --json databaseId,status,url
```

The run can take a few seconds to appear. Give the user its URL, then follow it in the background with `gh run watch <id> --exit-status`.

- On success, report the release URL from `gh release view "build-$(git rev-parse --short HEAD)" --json url`.
- On failure, report the failing job from `gh run view <id> --log-failed`. Do not rerun with `allow_partial` unless the user asks, and never when a persisted schema version changed.
