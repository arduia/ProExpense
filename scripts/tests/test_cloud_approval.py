"""The Google Cloud approval hook asks for everything that is not clearly read-only."""
import importlib.util
import json
import pathlib
import subprocess
import sys
import unittest

HOOK = pathlib.Path(__file__).resolve().parents[2] / ".claude/hooks/cloud-approval.py"
spec = importlib.util.spec_from_file_location("cloud_approval", HOOK)
hook = importlib.util.module_from_spec(spec)
spec.loader.exec_module(hook)

SILENT = [
    "gcloud projects list",
    "gcloud projects describe my-dev --format=json | python3 -c 'import json,sys; print(json.load(sys.stdin))'",
    "timeout 40 gcloud services list --enabled",
    "gcloud logging read 'severity>=ERROR' --limit 5",
    "gcloud storage ls gs://bucket",
    "gcloud --version && bq ls",
    "gsutil ls gs://b",
    "npx -y firebase-tools@latest projects:list",
    "curl -s https://firebase.googleapis.com/v1beta1/projects/x/androidApps",
    "curl -s -X GET https://firebase.googleapis.com/v1beta1/projects",
    "grep -rn gcloud docs",
    "git commit -m 'Explain gcloud projects delete'",
    "./gradlew :app:assembleDevDebug",
    "./gradlew test --tests firebase",
    "curl -d x=1 https://example.com",
    "curl -s 'https://fonts.googleapis.com/css2?family=Figtree'",
]
ASKS = [
    "gcloud projects delete my-dev",
    "gcloud projects delete list",
    "gcloud services enable drive.googleapis.com",
    "gcloud projects add-iam-policy-binding p --member=x --role=y",
    "gcloud iam service-accounts keys create k.json --iam-account=a",
    "gcloud secrets versions access latest --secret=s",
    "gcloud auth print-access-token",
    "gcloud config set project other",
    "gcloud run deploy app",
    "gcloud something unknown",
    "gcloud projects list --impersonate-service-account=a@b",
    "echo hi\ngcloud projects delete p",
    "cd /tmp && FOO=1 /usr/local/bin/gcloud projects delete p",
    "sudo gcloud projects delete p",
    "gcloud projects list && gcloud projects delete p",
    "bash -c 'gcloud projects delete p'",
    "echo 'gcloud projects delete p' | sh",
    'echo "$(gcloud projects delete p)"',
    "gcloud projects list --format='value(projectId)' | xargs gcloud projects delete",
    "python3 - <<'X'\nimport subprocess\nsubprocess.run(['gcloud','projects','delete','p'])\nX",
    "for p in a b; do gcloud projects delete $p; done",
    "bq query 'delete from t'",
    "gsutil rm gs://b/o",
    "firebase deploy",
    "firebase use prod",
    "npx -y firebase-tools@latest apps:android:sha:create id sha",
    "curl -X POST https://firebase.googleapis.com/v1beta1/projects/x/androidApps",
    "curl -sXDELETE https://firebase.googleapis.com/v1/x",
    "U=https://firebase.googleapis.com/v1/x; curl --json '{}' $U",
    "python3 -c 'import requests; requests.post(\"https://firebase.googleapis.com/x\")'",
    "gcloud projects delete 'unclosed",
]


class CloudApprovalTest(unittest.TestCase):
    def test_reads_pass(self):
        for command in SILENT:
            with self.subTest(command):
                self.assertIsNone(hook.bash_reason(command))

    def test_everything_else_asks(self):
        for command in ASKS:
            with self.subTest(command):
                self.assertIsNotNone(hook.bash_reason(command))

    def test_firebase_tools(self):
        prefix = "mcp__plugin_firebase_firebase__"
        for name in ("firebase_get_project", "firebase_list_apps", "firebase_deploy_status"):
            self.assertIsNone(hook.reason_for(prefix + name, {}))
        for name in ("firebase_create_android_sha", "firebase_deploy", "firebase_login", "firebase_update_environment"):
            self.assertIsNotNone(hook.reason_for(prefix + name, {}))
        self.assertIsNotNone(hook.reason_for("mcp__firebase__firebase_create_app", {}))

    def run_hook(self, text):
        return subprocess.run([sys.executable, HOOK], input=text, capture_output=True, text=True, check=True).stdout

    def test_output_asks_the_user(self):
        event = {"tool_name": "Bash", "tool_input": {"command": "gcloud projects delete p"}}
        out = json.loads(self.run_hook(json.dumps(event)))["hookSpecificOutput"]
        self.assertEqual("ask", out["permissionDecision"])
        event["tool_input"]["command"] = "ls"
        self.assertEqual("", self.run_hook(json.dumps(event)))

    def test_a_broken_event_asks(self):
        self.assertIn('"ask"', self.run_hook("not json"))


if __name__ == "__main__":
    unittest.main()
