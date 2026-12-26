# Google Cloud and Firebase access for agents

Every Claude Code cloud session can use `gcloud` on the **development** project. The key never enters the repository, the chat or the session's machine, and every change needs the user's approval.

## How it works

| Part | Where it lives |
|------|----------------|
| Service account key | Cloud environment settings, as a network secret. It is added to requests after they leave the session |
| What the key can do | The service account's roles in Google Cloud. **This is the real limit** |
| Approval before a change | `.claude/hooks/cloud-approval.py` and the `ask` rules in `.claude/settings.json` |

## Setup, once

1. Use the development project only. Never give this account access to production.
2. Google Cloud Console → IAM & Admin → Service Accounts: create one, for example `claude-dev`, with the role **Viewer**.
3. Enable the APIs it reads through: Cloud Resource Manager, Service Usage and Firebase Management.
4. Create a JSON key for the account. Some organizations block this; ask the administrator.
5. In Claude, open the environment's settings (cloud environment menu, then Edit) → **Network secrets** → add one:
   - Secret type: **GCP access token (with Service Account Key)**
   - Key: the content of the JSON file
   - Allowed websites: `*.googleapis.com`
6. Delete the downloaded JSON file.
7. Optional: add the environment variable `CLOUDSDK_CORE_PROJECT` with the project ID. It is not a secret.
8. Check in a session: `gcloud projects describe <project ID>`.

Never put the key in an environment variable, in `local.properties`, in the chat or in a commit.

## What needs approval

- **No question:** commands known to only read, such as `gcloud ... list`, `describe` and `logging read`, `bq ls`, `gsutil ls`, plain GET requests, and the Firebase tools that get or list.
- **Always asks:** everything else, including create, update, delete, enable, deploy, IAM changes, reading secrets, printing tokens, signing in, and any command the check does not know. This holds in auto mode too.

The agent also says in the chat what will change, in which project and how to undo it, before the question appears. Answering that question is the approval; an earlier "approved" for other work is not.

## Limits

- The check prevents mistakes; a script that hides a command can get past it. Keep the account on **Viewer**, add a role only for the task that needs it, and remove it afterwards.
- The hook and rules are read from the branch a session starts on, and only in a session with this one repository.
- Agents without Claude Code hooks (Cursor) follow the rule in `AGENTS.md`.

## If the key leaks

Service Accounts → the account → Keys → delete the key, create a new one and replace the network secret.
