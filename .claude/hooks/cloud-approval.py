#!/usr/bin/env python3
"""PreToolUse hook: ask the user before a Google Cloud or Firebase action that is not clearly read-only.

Unknown commands ask. This guards against mistakes, not against a determined bypass: the real limit is
the roles of the service account (docs/google_cloud_access.md).
"""
import json
import os
import re
import shlex
import sys

READ_VERBS = {
    "list", "describe", "read", "ls", "du", "cat", "stat", "info", "version", "help", "search", "show",
    "get", "get-iam-policy", "get-value", "get-ancestors-iam-policy", "list-grantable-roles", "search-all-resources",
    "search-all-iam-policies",
}
WRITE_WORD = re.compile(
    r"^(create|delete|destroy|update|patch|set|unset|add|remove|enable|disable|deploy|undeploy|replace|import|export|"
    r"execute|run-now|start|stop|suspend|resume|reset|restart|ssh|scp|submit|call|invoke|publish|move|undelete|restore|"
    r"resize|cancel|approve|reject|promote|rollback|attach|detach|migrate|apply|sign|encrypt|decrypt|activate|login|"
    r"revoke|grant|access|print|configure|init|install|cp|mv|rm|rsync|push|pull|ack|seek|purge|failover|clone|link|"
    r"unlink|lock|unlock|abandon|recreate|rotate|simulate|write|insert|query|load|mk|copy)(-.*)?$"
)
FIREBASE_READS = re.compile(r"^(projects:list|apps:list|apps:sdkconfig|apps:android:sha:list|login:list|help|use)$")
CLIS = {"gcloud", "bq", "gsutil", "firebase", "firebase-tools"}
CLI_TEXT = re.compile(r"(?<![\w.-])(gcloud|bq|gsutil|firebase|firebase-tools)(?![\w.-])")
GOOGLE_API = re.compile(r"(?<!fonts\.)\bgoogleapis\.com")
READERS = {"echo", "printf", "grep", "rg", "cat", "head", "tail", "sed", "awk", "ls", "which", "type", "man", "git",
           "find", "wc", "jq", "test", "[", "file", "cd", "export"}
SHELLS = {"sh", "bash", "zsh", "dash", "eval", "source", ".", "xargs", "parallel"}
INTERPRETERS = SHELLS | {"python", "python3", "node", "perl", "ruby", "php"}
CURL_WRITE = re.compile(
    r"^(--(data\S*|json|form\S*|upload-file|config|request-target)(=.*)?|-[a-zA-Z]*[dFTK].*|--(post|body|method)\S*)$"
)
READ_TOOL = re.compile(r"__(firebase_(get|list|read)_\w+|firebase_deploy_status|developerknowledge_\w+)$")


def segments(command):
    lexer = shlex.shlex(command.replace("\\\n", " "), posix=True, punctuation_chars="();<>|&\n")
    lexer.whitespace = " \t\r"
    lexer.whitespace_split = True
    lexer.commenters = ""
    current = []
    for token in lexer:
        if token and set(token) <= set("();|&\n"):
            if current:
                yield current
            current = []
        else:
            current.append(token)
    if current:
        yield current


def head_of(tokens):
    for token in tokens:
        if not re.match(r"^\w+=", token) and token not in {"{", "!", "if", "then", "else", "do", "while", "until"}:
            return os.path.basename(token)
    return ""


def cli_name(token):
    name = os.path.basename(token).split("@")[0]
    return name if name in CLIS else None


def is_read_only(cli, args):
    if any(a.startswith(("--impersonate-service-account", "--flags-file", "--access-token-file")) for a in args):
        return False
    if any("$(" in a or "`" in a for a in args):
        return False
    words = [a for a in args if not a.startswith("-")]
    if not words or "--help" in args:
        return all(a in {"--version", "--help", "-h", "-v", "version"} for a in args) or "--help" in args
    if cli.startswith("firebase"):
        return bool(FIREBASE_READS.match(words[0])) and (words[0] != "use" or len(words) == 1)
    if cli == "bq":
        return words[0] in {"ls", "show", "head", "version", "help"}
    if cli == "gsutil":
        return words[0] in {"ls", "du", "cat", "stat", "version", "help"}
    if any(WRITE_WORD.match(w) for w in words):
        return False
    return any(w in READ_VERBS for w in words)


def curl_writes(tokens):
    for i, token in enumerate(tokens):
        method = None
        if token in {"-X", "--request"} or re.match(r"^-[a-zA-Z]*X$", token):
            method = tokens[i + 1] if i + 1 < len(tokens) else "?"
        elif re.match(r"^(--request=|-[a-zA-Z]*X)", token):
            method = re.sub(r"^(--request=|-[a-zA-Z]*X)", "", token)
        if method is not None and method.upper() not in {"GET", "HEAD"}:
            return True
        if method is None and CURL_WRITE.match(token):
            return True
    return False


def bash_reason(command):
    has_cli, has_api = CLI_TEXT.search(command), GOOGLE_API.search(command)
    if not has_cli and not has_api:
        return None
    try:
        parts = list(segments(command))
    except ValueError:
        return "it could not be read safely"
    heredoc = "<<" in command
    for tokens in parts:
        head, text = head_of(tokens), " ".join(tokens)
        if head in SHELLS or (head in INTERPRETERS and (heredoc or CLI_TEXT.search(text) or GOOGLE_API.search(text))):
            return "it runs Google Cloud commands through another program"
        if head in {"curl", "wget"} and has_api and curl_writes(tokens):
            return "it sends a change to a Google API"
        if head in READERS:
            if re.search(r"\$\(|`|<\(", text) and (CLI_TEXT.search(text) or GOOGLE_API.search(text)):
                return "it runs a Google Cloud command inside another command"
            continue
        for i, token in enumerate(tokens):
            cli = cli_name(token)
            if cli and (i == 0 or cli in {"gcloud", "bq", "gsutil", "firebase-tools"} or head in {"npx", "firebase"}):
                if not is_read_only(cli, tokens[i + 1:]):
                    return "it is not a known read-only command"
                break
    return None


def reason_for(tool, tool_input):
    if tool == "Bash":
        return bash_reason(tool_input.get("command", ""))
    if tool.startswith("mcp__") and "firebase" in tool.lower() and not READ_TOOL.search(tool):
        return "it can change a Firebase project or sign in to one"
    return None


def main():
    try:
        event = json.load(sys.stdin)
        reason = reason_for(event.get("tool_name", ""), event.get("tool_input") or {})
    except Exception:
        reason = "the approval check failed"
    if reason:
        print(json.dumps({"hookSpecificOutput": {
            "hookEventName": "PreToolUse",
            "permissionDecision": "ask",
            "permissionDecisionReason": f"Google Cloud / Firebase: your approval is needed because {reason}.",
        }}))


if __name__ == "__main__":
    main()
