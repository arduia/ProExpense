import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "check-private-files.sh"
REAL_ID = "BRN-" + "ZZZ-9"


class CheckPrivateFilesTest(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.root)
        self.git("init", "-q", "-b", "main")
        self.add("README.md", "Pro Expense")
        self.commit("start")

    def git(self, *args):
        subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@example.com",
                        "-c", "commit.gpgsign=false", *args], cwd=self.root, check=True, capture_output=True)

    def add(self, path, text):
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text)
        self.git("add", "-f", path)

    def commit(self, message):
        self.git("commit", "-q", "-m", message)

    def check(self, *args, **env):
        clean = {k: v for k, v in os.environ.items() if k not in ("PR_TITLE", "PR_BODY")}
        return subprocess.run(["bash", str(SCRIPT), *args], cwd=self.root, capture_output=True,
                              text=True, env={**clean, **env})

    def test_clean_repository_passes(self):
        self.add("app/src/main/java/UserAgent.kt", "class UserAgent // BRN-LOG-1")
        self.add("docs/agents-of-change.md", "text")
        result = self.check("HEAD")
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_agent_files_fail_wherever_they_are(self):
        for path in ("AGENTS.md", "app/claude.md", "CLAUDE.local.md", ".claude/settings.json", "app/.cursor/rules/a.mdc",
                     ".agents/skills/x/SKILL.md", ".agent-kit/kit.py", ".cursorrules", ".mcp.json",
                     ".github/copilot-instructions.md", "docs/work/a--b/status.md", "docs/pr-reviews/x.json"):
            with self.subTest(path=path):
                self.add(path, "x")
                result = self.check()
                self.assertEqual(result.returncode, 1)
                self.assertIn(path, result.stderr)
                self.git("rm", "-q", "--cached", path)

    def test_staged_stage_document_fails(self):
        self.add("docs/work/x/brainstorm-stage-1.md", "An idea")
        result = self.check()
        self.assertEqual(result.returncode, 1)
        self.assertIn("brainstorm-stage-1.md", result.stderr)

    def test_staged_file_naming_a_brainstorm_fails(self):
        self.add("docs/x.json", f"BRN-LOG-1 and {REAL_ID} finished")
        self.assertEqual(self.check().returncode, 1)

    def test_commit_message_naming_a_brainstorm_fails(self):
        self.add("a.txt", "a")
        self.commit(f"Build {REAL_ID}")
        self.assertEqual(self.check().returncode, 0)
        self.assertEqual(self.check("HEAD~1").returncode, 1)

    def test_pr_text_naming_a_brainstorm_fails(self):
        self.assertEqual(self.check(PR_TITLE="Workflow", PR_BODY="Three stages").returncode, 0)
        self.assertEqual(self.check(PR_BODY=f"From {REAL_ID}").returncode, 1)


if __name__ == "__main__":
    unittest.main()
