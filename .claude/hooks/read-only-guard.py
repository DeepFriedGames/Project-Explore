#!/usr/bin/env python3
"""Stops the reviewer agent from changing anything. Used by .claude/agents/reviewer.md before each Bash command.
It catches ordinary mistakes; it isn't a security wall. Exit code 2 blocks the command and tells the agent why."""
import json, os, re, shlex, sys

SCRATCH = tuple(p.rstrip("/") + "/" for p in ("/tmp", "/var/tmp", "/private/tmp", os.environ.get("TMPDIR") or "/tmp", os.environ.get("PLAY_ROOT") or "/tmp"))
GIT_READS = {"status", "diff", "log", "show", "blame", "grep", "ls-files", "ls-tree", "ls-remote", "rev-parse", "rev-list", "merge-base", "cat-file", "describe",
             "shortlog", "fetch", "archive", "name-rev", "for-each-ref", "check-ignore", "count-objects", "--version", "help"}
GH_WRITES = {"create", "edit", "close", "reopen", "comment", "merge", "review", "delete", "lock", "unlock", "upload", "transfer", "develop", "ready", "run", "rerun", "cancel", "set"}

PROJECT = os.path.normpath(os.environ.get("CLAUDE_PROJECT_DIR") or os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")) + "/"

def block(why):
    print(f"Blocked: {why}. You are read-only: report the problem and leave the change to the builder. Scratch files are fine if you write out the full /tmp/... path.", file=sys.stderr); sys.exit(2)

def scratch(path):
    if path in ("/dev/null", "/dev/stdout", "/dev/stderr") or re.fullmatch(r"&?\d|&?-", path): return True
    path = re.sub(r"^\$\{?(TMPDIR|PLAY_ROOT)\}?", "/tmp", path)
    full = os.path.normpath(path) + "/"
    return "$" not in path and os.path.isabs(path) and full.startswith(SCRATCH) and not full.startswith(PROJECT)

def words(line):
    lex = shlex.shlex(line, posix=True, punctuation_chars=";&|<>()"); lex.whitespace_split = True; lex.commenters = ""
    return list(lex)

def check(cmd):
    while cmd and (re.match(r"\w+=", cmd[0]) or cmd[0] in ("sudo", "env", "time", "nohup", "command", "exec", "then", "do", "else", "if", "while", "!", "{", "xargs")): cmd = cmd[1:]
    if cmd and cmd[0] == "timeout": return check(cmd[2:])
    if not cmd: return
    name, args = os.path.basename(cmd[0]), cmd[1:]; plain = [a for a in args if not a.startswith("-")]
    if name in ("bash", "sh") and "-c" in args[:-1]: return scan(args[args.index("-c") + 1])
    if name == "git":
        rest = list(args); inside = None
        while rest and rest[0].startswith("-") and rest[0] != "--version":
            if rest[0] in ("-C", "-c"):
                inside = rest[1] if rest[0] == "-C" and len(rest) > 1 else inside; rest = rest[2:]
            else: rest = rest[1:]
        sub = rest[0] if rest else "help"
        listing = {"branch": all(a.startswith("-") and a not in ("-d", "-D", "-m", "-M", "-f", "--delete", "--move", "--force") for a in rest[1:]) or "--contains" in rest,
                   "tag": len(rest) == 1 or rest[1] in ("-l", "--list", "--points-at", "--contains"), "stash": rest[1:2] in (["list"], ["show"]), "worktree": rest[1:2] == ["list"],
                   "remote": len(rest) == 1 or rest[1] in ("-v", "show", "get-url"), "config": any(a in ("--get", "--list", "-l") for a in rest)}
        if sub == "clone" and plain and scratch(plain[-1]): return
        if sub not in GIT_READS and not listing.get(sub) and not (inside and scratch(inside)): block(f"'git {sub}' changes the repository")
    elif name == "gh":
        if plain[:1] == ["api"]:
            text = " ".join(args); method = re.search(r"(?:-X|--method)[ =]?(\w+)", text)
            if (method and method[1].upper() != "GET") or (not method and re.search(r"(^| )(-f|-F|--field|--raw-field|--input)", text)): block("this would change something on GitHub")
        elif len(plain) > 1 and plain[1] in GH_WRITES: block(f"'gh {plain[0]} {plain[1]}' changes something on GitHub")
    elif name in ("sed", "perl") and any(re.match(r"-\w*i", a) or a.startswith("--in-place") for a in args):
        if not all(scratch(p) for p in plain[1:] or ["."]): block(f"'{name} -i' edits files")
    elif name in ("rm", "rmdir", "touch", "mkdir", "truncate", "tee", "unlink", "shred", "chmod", "chown", "patch", "mv"):
        targets = plain[1:] if name in ("chmod", "chown") else plain
        if name == "patch" and "--dry-run" in args: return
        for p in targets or ["."]:
            if not scratch(p): block(f"'{name} {p}' changes files outside /tmp")
    elif name in ("cp", "ln", "install", "rsync") and plain and not scratch(plain[-1]): block(f"'{name}' would write to {plain[-1]}")

def scan(text):
    text = re.sub(r"<<-?\s*(['\"]?)(\w+)\1([^\n]*)\n.*?\n\s*\2(?=\n|$)", r"\3", text, flags=re.S).replace("\\\n", " ")
    for line in text.split("\n"):
        try: parts = words(line)
        except ValueError: parts = line.split()
        cmd, i = [], 0
        while i < len(parts):
            w = parts[i]
            if re.fullmatch(r"[<>&]*>[>&|]*", w):
                target = parts[i + 1] if i + 1 < len(parts) else ""
                if not scratch(target): block(f"writing to '{target}' is outside /tmp")
                if cmd and cmd[-1].isdigit(): cmd.pop()
                i += 2; continue
            if re.fullmatch(r"[;&|()]+", w): check(cmd); cmd = []
            else: cmd.append(w)
            i += 1
        check(cmd)

if __name__ == "__main__":
    try: command = json.load(sys.stdin).get("tool_input", {}).get("command", "")
    except ValueError: block("the command could not be read")
    scan(command); sys.exit(0)
