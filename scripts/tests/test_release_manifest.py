#!/usr/bin/env python3
"""Runs scripts/release-manifest.py against fake jars for two targets, including forced failures.

Run with: python3 -I scripts/tests/test_release_manifest.py
"""
import hashlib
import json
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent.parent / "release-manifest.py"
FULL_COMMIT = "0123456789abcdef0123456789abcdef01234567"
BUILD = "0123456"
TARGETS = [
    {"project": "26.3", "minecraft": ["26.3"], "java": 25},
    {"project": "26.4.1", "minecraft": ["26.4.1"], "java": 25},
]


def write_fake_jar(artifacts_dir, project, mod_version, content):
    """Writes one target's build artifact: the jar and its `.sha256` file, as the build job uploads them.

    @param artifacts_dir the directory holding the downloaded artifacts
    @param project the target project name
    @param mod_version the `version` written into fabric.mod.json
    @param content bytes that make the jar unique
    """
    target_dir = artifacts_dir / f"alumite-{project}"
    target_dir.mkdir(parents=True)
    jar_name = f"alumite-{project}-{BUILD}.jar"
    jar_path = target_dir / jar_name
    with zipfile.ZipFile(jar_path, "w") as jar:
        jar.writestr("fabric.mod.json", json.dumps({"id": "alumite", "version": mod_version}))
        jar.writestr("payload.bin", content)
    digest = hashlib.sha256(jar_path.read_bytes()).hexdigest()
    (target_dir / f"{jar_name}.sha256").write_text(f"{digest}  {jar_name}\n", encoding="utf-8")


def run_script(temp_dir, output_dir, allow_partial):
    """Runs the release script on the fixture targets.

    @param temp_dir the fixture root holding targets.json and artifacts/
    @param output_dir the output directory passed to the script
    @param allow_partial whether to pass --allow-partial
    @return the completed process
    """
    command = [
        sys.executable, "-I", str(SCRIPT),
        "--targets", str(temp_dir / "targets.json"),
        "--artifacts-dir", str(temp_dir / "artifacts"),
        "--output-dir", str(output_dir),
        "--commit", FULL_COMMIT,
        "--build", BUILD,
    ]
    if allow_partial:
        command.append("--allow-partial")
    return subprocess.run(command, capture_output=True, text=True)


class ReleaseManifestTest(unittest.TestCase):
    """Checks manifest contents, checksums and the all-or-nothing rule."""

    def setUp(self):
        """Creates a fixture with a targets file and one fake jar per target."""
        self.temp_directory = tempfile.TemporaryDirectory()
        self.temp_dir = Path(self.temp_directory.name)
        self.output_dir = self.temp_dir / "release"
        (self.temp_dir / "targets.json").write_text(json.dumps(TARGETS), encoding="utf-8")
        self.artifacts_dir = self.temp_dir / "artifacts"

    def tearDown(self):
        """Removes the fixture directory."""
        self.temp_directory.cleanup()

    def write_both_targets(self):
        """Writes valid build artifacts for both fixture targets."""
        write_fake_jar(self.artifacts_dir, "26.3", f"26.3-{BUILD}", b"one")
        write_fake_jar(self.artifacts_dir, "26.4.1", f"26.4.1-{BUILD}", b"two")

    def test_two_targets_publish_manifest_and_checksums(self):
        """Two valid targets produce two jars, a manifest with both, and matching SHA256SUMS."""
        self.write_both_targets()
        result = run_script(self.temp_dir, self.output_dir, allow_partial=False)
        self.assertEqual(result.returncode, 0, result.stderr)

        manifest = json.loads((self.output_dir / "manifest.json").read_text(encoding="utf-8"))
        self.assertEqual(manifest["schema"], 1)
        self.assertEqual(manifest["commit"], FULL_COMMIT)
        self.assertEqual(manifest["build"], BUILD)
        self.assertEqual(manifest["failed"], [])
        self.assertEqual([artifact["target"] for artifact in manifest["artifacts"]], ["26.3", "26.4.1"])
        for artifact in manifest["artifacts"]:
            jar_path = self.output_dir / artifact["file"]
            self.assertEqual(artifact["file"], f"alumite-{artifact['version']}.jar")
            self.assertEqual(artifact["version"], f"{artifact['target']}-{BUILD}")
            self.assertEqual(artifact["size"], jar_path.stat().st_size)
            self.assertEqual(artifact["sha256"], hashlib.sha256(jar_path.read_bytes()).hexdigest())
            self.assertEqual(set(artifact), {"target", "minecraft", "java", "version", "file", "size", "sha256"})

        sums = (self.output_dir / "SHA256SUMS").read_text(encoding="utf-8").splitlines()
        self.assertEqual(len(sums), 3)
        for line in sums:
            digest, name = line.split("  ", 1)
            self.assertEqual(digest, hashlib.sha256((self.output_dir / name).read_bytes()).hexdigest())
        self.assertEqual(sorted(path.name for path in self.output_dir.iterdir()),
                         ["SHA256SUMS", "alumite-26.3-0123456.jar", "alumite-26.4.1-0123456.jar", "manifest.json"])

    def test_missing_target_publishes_nothing_without_allow_partial(self):
        """A missing target fails the run, names it, and leaves the output directory empty."""
        write_fake_jar(self.artifacts_dir, "26.3", f"26.3-{BUILD}", b"one")
        result = run_script(self.temp_dir, self.output_dir, allow_partial=False)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("26.4.1", result.stderr)
        self.assertFalse(self.output_dir.exists())

    def test_allow_partial_publishes_valid_targets_and_lists_failed(self):
        """With allow_partial the valid target is published and the missing one is listed in failed."""
        write_fake_jar(self.artifacts_dir, "26.3", f"26.3-{BUILD}", b"one")
        result = run_script(self.temp_dir, self.output_dir, allow_partial=True)
        self.assertEqual(result.returncode, 0, result.stderr)

        manifest = json.loads((self.output_dir / "manifest.json").read_text(encoding="utf-8"))
        self.assertEqual([artifact["target"] for artifact in manifest["artifacts"]], ["26.3"])
        self.assertEqual(manifest["failed"], ["26.4.1"])
        self.assertFalse((self.output_dir / "alumite-26.4.1-0123456.jar").exists())

    def test_wrong_mod_version_counts_as_failed(self):
        """A jar whose fabric.mod.json version is not `<target>-<build>` is treated as a failed target."""
        write_fake_jar(self.artifacts_dir, "26.3", f"26.3-{BUILD}", b"one")
        write_fake_jar(self.artifacts_dir, "26.4.1", "dev", b"two")
        result = run_script(self.temp_dir, self.output_dir, allow_partial=False)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("26.4.1", result.stderr)
        self.assertFalse(self.output_dir.exists())


if __name__ == "__main__":
    unittest.main()
