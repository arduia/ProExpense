"""Tests for scripts/work-tracker.sh: session folders stay local (AGENTS.md, Session work tracker)."""

import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]


def run(cmd, cwd, check=True):
    env = dict(os.environ, GIT_AUTHOR_NAME="t", GIT_AUTHOR_EMAIL="t@example.com",
               GIT_COMMITTER_NAME="t", GIT_COMMITTER_EMAIL="t@example.com")
    return subprocess.run(cmd, cwd=cwd, env=env, capture_output=True, text=True, check=check)


class SessionFolderCase(unittest.TestCase):
    """Creates a throwaway repository with one new session folder; holds no tests itself."""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp())
        (self.root / "scripts").mkdir()
        shutil.copy(REPO / "scripts" / "work-tracker.sh", self.root / "scripts")
        shutil.copytree(REPO / "docs" / "work" / "_templates", self.root / "docs" / "work" / "_templates")
        shutil.copy(REPO / ".gitignore", self.root / ".gitignore")
        run(["git", "init", "-q", "-b", "feature/x"], self.root)
        run(["git", "add", "-A"], self.root)
        run(["git", "commit", "-q", "-m", "init"], self.root)
        run(["bash", "scripts/work-tracker.sh", "new", "--session", "TEST1234"], self.root)
        self.folder = "docs/work/feature-x--TEST1234"

    def tearDown(self):
        shutil.rmtree(self.root)

    def check(self):
        return run(["bash", "scripts/work-tracker.sh", "check", self.folder], self.root, check=False)


class LocalSessionFolderTest(SessionFolderCase):
    def test_newSessionFolder_isIgnoredByGit(self):
        status = run(["git", "status", "--porcelain"], self.root).stdout

        self.assertNotIn("docs/work/", status)

    def test_check_passesTheTrackedGuard_forALocalFolder(self):
        self.assertNotIn("committed to git", self.check().stdout)

    def test_check_fails_whenTheSessionFolderIsCommitted(self):
        run(["git", "add", "-f", self.folder], self.root)
        run(["git", "commit", "-q", "-m", "oops"], self.root)

        result = self.check()

        self.assertNotEqual(0, result.returncode)
        self.assertIn("committed to git", result.stdout)


class StateVerificationGateTest(SessionFolderCase):
    """Gate 6.1 (AGENTS.md Step 6 item 7): every new tracker carries the state-verification row."""

    def status(self):
        return self.root / self.folder / "status.md"

    def drop_gate_row(self, created):
        text = self.status().read_text()
        lines = [line for line in text.splitlines() if not line.startswith("| 6.1 |")]
        text = "\n".join(lines) + "\n"
        text = "\n".join(
            f"created: {created}" if line.startswith("created:") else line for line in text.splitlines()
        ) + "\n"
        self.status().write_text(text)

    def test_newStatus_hasTheStateVerificationRow(self):
        self.assertRegex(self.status().read_text(), r"(?m)^\| 6\.1 \|")

    def test_check_fails_whenANewFolderLacksTheStateVerificationRow(self):
        self.drop_gate_row("2026-12-07T10:00Z")

        self.assertIn("gate row 6.1 missing", self.check().stdout)

    def test_check_allowsTheMissingRow_inAFolderCreatedBeforeTheGateExisted(self):
        self.drop_gate_row("2026-12-06T10:00Z")

        self.assertNotIn("gate row 6.1 missing", self.check().stdout)


if __name__ == "__main__":
    unittest.main()
