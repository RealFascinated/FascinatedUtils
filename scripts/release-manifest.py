#!/usr/bin/env python3
"""Builds the release asset folder (jars, manifest.json, SHA256SUMS) from the per-target build outputs.

Every target must produce a jar, or nothing is written: the caller then publishes no release (D18). With
--allow-partial the missing or invalid targets are listed in the manifest's `failed` array instead.
"""
import argparse
import hashlib
import json
import re
import shutil
import sys
import zipfile
from pathlib import Path

MANIFEST_SCHEMA = 1
MANIFEST_NAME = "manifest.json"
SUMS_NAME = "SHA256SUMS"
HASH_CHUNK_BYTES = 1 << 20
FULL_COMMIT = re.compile(r"[0-9a-f]{40}")
SHORT_BUILD = re.compile(r"[0-9a-f]{7,40}")


def read_targets(targets_path):
    """Returns the version targets from versions/targets.json, in file order.

    @param targets_path the targets file
    @return the target entries, each with project, minecraft and java
    """
    targets = json.loads(targets_path.read_text(encoding="utf-8"))
    for target in targets:
        if not isinstance(target.get("project"), str) or not isinstance(target.get("minecraft"), list) \
                or not isinstance(target.get("java"), int):
            raise ValueError(f"targets.json entry needs project, minecraft and java: {target}")
    return targets


def sha256_of(file_path):
    """Returns the lowercase hex SHA-256 of a file, read in chunks.

    @param file_path the file to hash
    @return the hex digest
    """
    digest = hashlib.sha256()
    with file_path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(HASH_CHUNK_BYTES), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_mod_version(jar_path):
    """Returns the `version` field of the jar's fabric.mod.json.

    @param jar_path the shipped jar
    @return the mod version, or None when the jar has no readable fabric.mod.json
    """
    try:
        with zipfile.ZipFile(jar_path) as jar:
            return json.loads(jar.read("fabric.mod.json").decode("utf-8")).get("version")
    except (KeyError, zipfile.BadZipFile, json.JSONDecodeError, UnicodeDecodeError):
        return None


def collect_artifact(target, artifacts_dir, build):
    """Checks one target's build output and describes its jar for the manifest.

    The build job uploads `alumite-<project>/` holding the jar and `<jar>.sha256`. A target is valid only when the
    jar exists, its checksum file matches, and its fabric.mod.json version is `<project>-<build>`.

    @param target the targets.json entry
    @param artifacts_dir the directory holding one folder per downloaded build artifact
    @param build the short commit SHA
    @return (artifact entry, None) when valid, otherwise (None, reason)
    """
    project = target["project"]
    version = f"{project}-{build}"
    jar_name = f"alumite-{version}.jar"
    target_dir = artifacts_dir / f"alumite-{project}"
    jar_path = target_dir / jar_name
    if not jar_path.is_file():
        return None, f"no {jar_name} in its build artifact"

    checksum_path = target_dir / f"{jar_name}.sha256"
    if not checksum_path.is_file():
        return None, f"no {jar_name}.sha256 in its build artifact"
    recorded_sha256 = checksum_path.read_text(encoding="utf-8").split()[0]
    actual_sha256 = sha256_of(jar_path)
    if recorded_sha256 != actual_sha256:
        return None, f"{jar_name} does not match its recorded SHA-256"

    mod_version = read_mod_version(jar_path)
    if mod_version != version:
        return None, f"fabric.mod.json version is {mod_version!r}, expected {version!r}"

    return {
        "target": project,
        "minecraft": target["minecraft"],
        "java": target["java"],
        "version": version,
        "file": jar_name,
        "size": jar_path.stat().st_size,
        "sha256": actual_sha256,
    }, None


def write_release(artifacts_dir, output_dir, artifacts, failed, commit, build):
    """Copies the jars, then writes manifest.json and SHA256SUMS into the output directory.

    @param artifacts_dir the directory holding one folder per downloaded build artifact
    @param output_dir the directory to fill; created when missing
    @param artifacts the valid artifact entries, in targets order
    @param failed the project names that produced no valid jar
    @param commit the full commit SHA
    @param build the short commit SHA
    """
    output_dir.mkdir(parents=True, exist_ok=True)
    for artifact in artifacts:
        shutil.copy2(artifacts_source_path(artifact, artifacts_dir), output_dir / artifact["file"])

    manifest = {
        "schema": MANIFEST_SCHEMA,
        "commit": commit,
        "build": build,
        "artifacts": artifacts,
        "failed": failed,
    }
    manifest_path = output_dir / MANIFEST_NAME
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")

    sums_lines = [f"{artifact['sha256']}  {artifact['file']}" for artifact in artifacts]
    sums_lines.append(f"{sha256_of(manifest_path)}  {MANIFEST_NAME}")
    (output_dir / SUMS_NAME).write_text("\n".join(sums_lines) + "\n", encoding="utf-8")


def artifacts_source_path(artifact, artifacts_dir):
    """Returns where a collected jar lives inside the downloaded build artifacts.

    @param artifact the manifest entry of a valid target
    @param artifacts_dir the directory holding one folder per downloaded build artifact
    @return the path of the jar
    """
    return artifacts_dir / f"alumite-{artifact['target']}" / artifact["file"]


def parse_arguments(argument_list):
    """Parses the command line.

    @param argument_list the arguments without the program name
    @return the parsed namespace
    """
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--targets", type=Path, required=True, help="path to versions/targets.json")
    parser.add_argument("--artifacts-dir", type=Path, required=True, help="directory of downloaded build artifacts")
    parser.add_argument("--output-dir", type=Path, required=True, help="empty directory to fill with release assets")
    parser.add_argument("--commit", required=True, help="full commit SHA")
    parser.add_argument("--build", required=True, help="short commit SHA used in every version")
    parser.add_argument("--allow-partial", action="store_true",
                        help="publish the valid targets and list the others in failed")
    return parser.parse_args(argument_list)


def main(argument_list):
    """Runs the release assembly and returns the process exit code.

    @param argument_list the command line arguments without the program name
    @return 0 when the assets were written, 1 when the release must not be published
    """
    arguments = parse_arguments(argument_list)
    if not FULL_COMMIT.fullmatch(arguments.commit):
        print(f"--commit must be a full lowercase SHA, got {arguments.commit!r}", file=sys.stderr)
        return 1
    if not SHORT_BUILD.fullmatch(arguments.build):
        print(f"--build must be a short lowercase SHA, got {arguments.build!r}", file=sys.stderr)
        return 1

    artifacts = []
    failed = []
    for target in read_targets(arguments.targets):
        artifact, problem = collect_artifact(target, arguments.artifacts_dir, arguments.build)
        if artifact is None:
            failed.append(target["project"])
            print(f"{target['project']}: {problem}", file=sys.stderr)
        else:
            artifacts.append(artifact)

    if not artifacts:
        print("no target produced a valid jar; nothing to publish", file=sys.stderr)
        return 1
    if failed and not arguments.allow_partial:
        print(f"refusing to publish: failed targets {', '.join(failed)} (rerun with allow_partial to publish the rest)",
              file=sys.stderr)
        return 1

    write_release(arguments.artifacts_dir, arguments.output_dir, artifacts, failed, arguments.commit, arguments.build)
    print(f"wrote {len(artifacts)} artifact(s) to {arguments.output_dir}; failed: {failed or 'none'}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
