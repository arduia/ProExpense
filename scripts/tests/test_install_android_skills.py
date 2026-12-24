"""Tests for scripts/install-android-skills.sh, run against a throwaway project and a fake upstream."""

import os
import re
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "scripts" / "install-android-skills.sh"
SKILLS = re.search(r"SKILLS=\(\n(.*?)\n\)", SCRIPT.read_text(), re.S)[1].split()


class InstallAndroidSkillsTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.upstream = Path(tmp.name) / "upstream"
        self.project = Path(tmp.name) / "project"
        (self.project / "scripts").mkdir(parents=True)
        shutil.copy(SCRIPT, self.project / "scripts")
        for skill in SKILLS:
            self.write(self.upstream / "group" / skill / "SKILL.md", "new")
        self.git("init", "-q")
        self.commit()

    def write(self, path, text):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)

    def git(self, *args):
        identity = ["-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false"]
        subprocess.run(["git", *identity, *args], cwd=self.upstream, check=True, capture_output=True)

    def commit(self):
        self.git("add", "-A")
        self.git("commit", "-qm", "skills")

    def run_script(self, *args):
        env = {**os.environ, "ANDROID_SKILLS_REPO": f"file://{self.upstream}"}
        script = self.project / "scripts" / SCRIPT.name
        return subprocess.run(["bash", script, *args], env=env, capture_output=True, text=True)

    def installed(self, skill):
        return self.project / ".agents" / "skills" / skill

    def test_installs_and_links_every_skill_and_keeps_project_skills(self):
        self.write(self.installed("own-skill") / "SKILL.md", "own")
        self.write(self.installed(SKILLS[0]) / "stale.md", "old")
        self.assertEqual(1, self.run_script("--check").returncode)

        self.assertEqual(0, self.run_script().returncode)

        self.assertEqual(0, self.run_script("--check").returncode)
        self.assertFalse((self.installed(SKILLS[0]) / "stale.md").exists())
        self.assertEqual("own", (self.installed("own-skill") / "SKILL.md").read_text())

    def test_check_fails_when_only_the_claude_link_is_missing(self):
        self.run_script()
        (self.project / ".claude" / "skills" / SKILLS[-1]).unlink()

        result = self.run_script("--check")

        self.assertEqual(1, result.returncode)
        self.assertEqual(f"missing: .claude/skills/{SKILLS[-1]}", result.stderr.strip())

    def test_a_skill_gone_upstream_leaves_the_installed_set_untouched(self):
        self.write(self.installed(SKILLS[0]) / "SKILL.md", "old")
        self.git("rm", "-rq", f"group/{SKILLS[-1]}")
        self.commit()

        result = self.run_script()

        self.assertEqual(1, result.returncode)
        self.assertIn(SKILLS[-1], result.stderr)
        self.assertEqual("old", (self.installed(SKILLS[0]) / "SKILL.md").read_text())

    def test_repository_has_every_listed_skill_and_every_link_resolves(self):
        result = subprocess.run(["bash", SCRIPT, "--check"], capture_output=True, text=True)
        self.assertEqual("", result.stderr)
        self.assertEqual([], [p.name for p in (ROOT / ".claude" / "skills").iterdir() if not p.exists()])


if __name__ == "__main__":
    unittest.main()
