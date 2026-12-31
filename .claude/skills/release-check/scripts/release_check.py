#!/usr/bin/env python3
"""Check whether a Project-Explore build is ready to give to players.
  release_check.py source [--ref REF] [--friends]     files, licence, credits, known bugs
  release_check.py play [--ref REF] [--types 0,2] [--runs 10]   automatic crash test in the real game
  release_check.py package FILE.zip [--ref REF] [--start COMMAND]   the zip that players will download
REF is the branch, tag or commit being released, such as origin/main. It defaults to HEAD, the committed
version of the branch you're on. --friends relaxes the credits check for a private test.
Each line is PASS, FAIL, WARN, INFO or PERSON (only a person can answer). Exit code 1 if anything FAILs."""
import argparse, io, json, os, re, shutil, stat, subprocess, sys, tempfile, time, zipfile
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__)); REPO = os.path.normpath(os.path.join(HERE, *[".."] * 4))
GAME = os.path.join(HERE, "..", "..", "run-game", "scripts", "game.sh"); fails = 0
RUN_ENDING = {1: "winning a boss fight crashes", 2: "meeting Glibber crashes", 3: "landing on Terran or Ringed crashes", 4: "empty boss rooms",
              5: "game speed depends on the screen", 7: "oxygen never drains", 8: "death can damage the save", 13: "objects reused twice",
              22: "doors can't be opened", 23: "can't be built from a fresh download", 24: "impossible climbs", 25: "defeated bosses return"}

def say(level, msg):
    global fails; fails += level == "FAIL"; print(f"{level:6} {msg}", flush=True)
def git(*a, raw=False):
    r = subprocess.run(["git", "-C", REPO, *a], capture_output=True); return r.stdout if raw else r.stdout.decode(errors="replace").strip()
def game(*a, timeout=75):
    try: r = subprocess.run([GAME, *a], capture_output=True, text=True, timeout=timeout); return r.returncode, r.stdout + r.stderr
    except subprocess.TimeoutExpired: return 1, "TIMED OUT"

def branch_of(ref):
    """Which line of work this commit belongs to, so bugs on other branches don't count against it."""
    for b in ("waveFunction", "refactor"):
        if git("rev-parse", "-q", "--verify", f"origin/{b}") and subprocess.run(["git", "-C", REPO, "merge-base", "--is-ancestor", f"origin/{b}", ref], capture_output=True).returncode == 0: return b
    return "main"

def source(ref, friends):
    files = set(git("ls-tree", "-r", "--name-only", ref).split("\n")); show = lambda p: git("show", f"{ref}:{p}") if p in files else ""
    print(f"Checking {ref} ({git('rev-parse', '--short', ref)})")
    dirty = [l for l in git("status", "--porcelain").split("\n") if l]
    if git("rev-parse", ref) == git("rev-parse", "HEAD"): say("WARN" if dirty else "PASS", f"{len(dirty)} file(s) changed but not committed, so players won't get them" if dirty else "everything is committed")
    here = git("tag", "--points-at", ref); say("PASS" if here else "WARN", f"tagged {here}" if here else "no version tag on this commit; add one when you release, so a bug report can be matched to a build")

    blocked = [] if "gradle/wrapper/gradle-wrapper.jar" in files else ["gradle-wrapper.jar is missing"]
    if re.search(r"^org\.gradle\.java\.home", show("gradle.properties"), re.M): blocked.append("gradle.properties points to a folder on one person's computer")
    if re.search(r"^include\b.*android", show("settings.gradle"), re.M): blocked.append("the desktop build stops if the Android tools aren't installed")
    say("FAIL" if blocked else "PASS", "a fresh copy can't be built, so there's no game to send (#23): " + "; ".join(blocked) if blocked else "no known obstacle to building a fresh copy; still build one to be sure")
    secret = [f for f in files if re.search(r"\.(jks|keystore|p12|pem)$|(^|/)\.env$|google-services\.json$", f)]
    say("FAIL" if secret else "PASS", "private-looking files are in the repo: " + ", ".join(secret) if secret else "no signing keys or password files in the repo")
    say("PASS" if "LICENSE" in files else "FAIL", "LICENSE is present" if "LICENSE" in files else "no LICENSE file")
    if "PolyForm Noncommercial" in show("LICENSE"): say("PERSON", "the licence is PolyForm Noncommercial: people may change and share the code and rooms, but not sell them, and the art and sound are reserved. Has everyone else whose work is in it agreed that you may sell it?")
    credits = next((f for f in files if re.search(r"(^|/)CREDITS(\.md|\.txt)?$", f, re.I)), None)
    art = sorted(f for f in files if f.startswith("android/assets/") and not re.search(r"/map/|\.(atlas|json|p|pal)$", f))
    if not credits: say("PERSON" if friends else "FAIL", f"no CREDITS file, so nobody can tell whether the {len(art)} pictures, sounds and fonts may be shared")
    else:
        text = show(credits); lost = [f for f in art if os.path.basename(f) not in text]
        say("FAIL" if lost else "PASS", f"{credits} doesn't mention {len(lost)} of {len(art)} files: {', '.join(os.path.basename(f) for f in lost[:8])}{'...' if len(lost) > 8 else ''}" if lost else f"{credits} names all {len(art)} pictures, sounds and fonts")
        unsure = [l.strip() for l in text.split("\n") if re.search(r"unknown|unsure|todo|\?\?", l, re.I)]
        if unsure: say("FAIL", f"{credits} has {len(unsure)} unconfirmed source(s): {unsure[0][:100]}")
        say("PERSON", "are the sources in the credits file true, and does each licence allow sharing?")

    url = git("remote", "get-url", "origin"); m = re.search(r"([\w.-]+/[\w.-]+?)(\.git)?$", url)
    r = subprocess.run(["gh", "api", f"repos/{m[1]}/issues?state=open&per_page=100"], capture_output=True, text=True) if m and shutil.which("gh") else None
    if r is None or r.returncode: say("WARN", "couldn't read GitHub issues, so check for open bugs by hand")
    else:
        issues = [i for i in json.loads(r.stdout) if "pull_request" not in i]; bad = [i for i in issues if i["number"] in RUN_ENDING]
        for i in bad:
            where = re.search(r"\*\*Branches:\*\*\s*([^\n(]+)", i["body"] or "")
            label = where[1].replace("`", "").strip() if where else "branch not stated"; here = not where or "not checked" in label or branch_of(ref) in label
            if i["number"] == 23 and blocked: continue
            say("FAIL" if here else "INFO", f"issue #{i['number']} is open: {RUN_ENDING[i['number']]} [{label}]" + ("" if here else f", so not counted for {branch_of(ref)}"))
        if not bad: say("PASS", "none of the known run-ending bugs are open")
        new = [f"#{i['number']} {i['title']}" for i in issues if i["number"] > 25]
        if new: say("PERSON", "newer issues this script doesn't know. Can any end a run or damage a save? " + "; ".join(new[:10]))

def one_run(name, seed, kind):
    code, out = game("start", "--name", name, "--seed", str(seed))
    if code: return "did not start", out
    try:
        for step in ([f"land 0 {kind}", "wait 60", "state"], ["auto Left 420", "auto Right 420", "state"], ["goto boss", "wait 90", "god", "state"], ["kill-boss", "wait 240", "state"]):
            code, out = game("send", "--name", name, "--timeout", "45", *step)
            bad = re.search(r"^(ERROR.*|Exception in.*|TIMED OUT.*|GAME CRASHED.*)", out, re.M)
            if code or bad or "screen=GameScreen" not in out: return f"{' + '.join(step[:1])}: {bad[1] if bad else 'left the game screen'}", out
        return None, ""
    finally: game("stop", "--name", name)

def play(ref, types, runs):
    names = [f"release-{os.getpid()}-{i}" for i in range(2)]; began = time.time()
    print(f"Checking {ref} ({git('rev-parse', '--short', ref)}): {runs} short runs on planet types {', '.join(map(str, types))}")
    for n in names:
        code, out = game("build", "--name", n, "--ref", ref, timeout=180)
        if code: say("FAIL", "the game doesn't build:\n" + out[-800:]); return
    def lane(i):
        done = []
        for s in range(i, runs, 2):
            kind = types[s % len(types)]; done.append((s, kind, *one_run(names[i], s + 1, kind)))
            print(f"  run {s + 1} of {runs}, planet type {kind}: {'stopped' if done[-1][2] else 'finished'}", flush=True)
        return done
    with ThreadPoolExecutor(2) as pool: results = sorted(sum(pool.map(lane, (0, 1)), []))
    good = sum(p is None for _, _, p, _ in results)
    groups = {}
    for s, kind, problem, out in results:
        if problem:
            frames = re.findall(r"at (com\.shdwfghtr[\w.$]*\.(\w+)[\w$]*\.[\w<>$]+\([\w.:]+\))", out)
            cause = next((f for f, c in frames if c not in ("Asset", "Entity")), frames[0][0] if frames else "")
            groups.setdefault((kind, problem[:160], cause), []).append(s + 1)
    for (kind, problem, cause), seeds in groups.items():
        say("FAIL", f"planet type {kind}, {len(seeds)} run(s), seeds {seeds}: {problem}" + (f"\n       first place in the game's own code: {cause}" if cause else ""))
    say("PASS" if good == runs else "FAIL", f"{good} of {runs} automatic runs finished: land, explore, meet the boss, win ({time.time() - began:.0f}s)")
    say("PERSON", "these runs skip most of the game and use cheats. A person still needs to finish ten full playthroughs in a row without a crash")

def package(path, start, ref):
    if not zipfile.is_zipfile(path): say("FAIL", f"{path} is not a zip file"); return
    z = zipfile.ZipFile(path); names = z.namelist(); low = [n.lower() for n in names]
    print(f"Checking {os.path.basename(path)}: {len(names)} files, {sum(i.file_size for i in z.infolist()) / 1e6:.0f} MB unpacked")
    if any(os.path.isabs(n) or ".." in n.split("/") for n in names): say("FAIL", "the zip has unsafe file paths"); return
    def need(pattern, good, bad, level="FAIL"): ok = any(re.search(pattern, n) for n in low); say("PASS" if ok else level, good if ok else bad); return ok
    need(r"(^|/)licen[cs]e(\.\w+)?$", "includes the licence", "no LICENSE inside; every download needs a copy")
    need(r"(^|/)credits(\.\w+)?$", "includes the credits", "no CREDITS inside")
    need(r"(^|/)(libjvm\.(so|dylib)|jvm\.dll)$", "includes its own Java, so players needn't install it", "no Java inside; most players won't have it, so the game won't open")
    junk = [n for n in names if re.search(r"(^|/)(\.git|\.idea|\.gradle|\.claude|\.DS_Store|local\.properties|GameDriver|Soak)|\.(jks|keystore|log|java)$", n)]
    say("FAIL" if junk else "PASS", f"contains {len(junk)} file(s) players shouldn't get: {', '.join(junk[:5])}" if junk else "no developer files or keys")
    jars, seen = [n for n in names if n.endswith(".jar")], set(names)
    for j in jars:
        try: seen |= set(zipfile.ZipFile(io.BytesIO(z.read(j))).namelist())
        except zipfile.BadZipFile: say("FAIL", f"{j} is damaged")
    want = {os.path.basename(f) for f in git("ls-tree", "-r", "--name-only", ref, "android/assets").split("\n")}
    lost = sorted(want - {os.path.basename(n) for n in seen}); say("FAIL" if lost else "PASS", f"{len(lost)} game files are missing: {', '.join(lost[:6])}" if lost else "all game art, sound and room files are inside")
    if start and sys.platform.startswith("linux") and shutil.which("xvfb-run"): launch(z, start)
    elif start: say("WARN", "starting the package automatically needs Linux with xvfb-run, so open it by hand")
    say("PERSON", "download it on a different computer that has never had Java, then play for ten minutes with sound on")

def launch(z, start):
    """Starts the unpacked game with an empty home and no system Java to lean on."""
    with tempfile.TemporaryDirectory() as d:
        for i in z.infolist():
            p = z.extract(i, d)
            if os.path.isfile(p) and (i.external_attr >> 16) & 0o111: os.chmod(p, os.stat(p).st_mode | stat.S_IXUSR)
        exe = os.path.join(d, start); home = os.path.join(d, "clean-home"); tools = os.path.join(d, "clean-path"); os.mkdir(home); os.mkdir(tools)
        if not os.path.isfile(exe): say("FAIL", f"no {start} inside the zip"); return
        if not os.access(exe, os.X_OK): say("FAIL", f"{start} isn't marked as runnable, so players get 'permission denied'"); os.chmod(exe, 0o755)
        for t in ("sh", "bash", "dirname", "basename", "readlink", "uname", "env", "cat", "sed", "ls"):
            if shutil.which(t): os.symlink(shutil.which(t), os.path.join(tools, t))
        script = 'exec timeout 15 env -i DISPLAY="$DISPLAY" XAUTHORITY="$XAUTHORITY" HOME="$1" PATH="$2" LIBGL_ALWAYS_SOFTWARE=1 "$3"'
        r = subprocess.run(["xvfb-run", "-a", "-s", "-screen 0 1280x720x24 +extension GLX", "sh", "-c", script, "sh", home, tools, exe],
                           cwd=os.path.dirname(exe), capture_output=True, text=True)
        out = r.stdout + r.stderr; crash = re.search(r"Exception in thread.*|.*not found.*java.*|java: .*not found", out)
        if r.returncode == 124 and not crash: say("PASS", "starts and keeps running for 15 seconds without any Java on the computer")
        else: say("FAIL", f"stopped or crashed after starting (code {r.returncode}): {(crash[0] if crash else out.strip()[-300:])}")

ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter); sub = ap.add_subparsers(dest="what", required=True)
p = sub.add_parser("source"); p.add_argument("--ref", default="HEAD"); p.add_argument("--friends", action="store_true")
p = sub.add_parser("play"); p.add_argument("--ref", default="HEAD"); p.add_argument("--types", default="0,2"); p.add_argument("--runs", type=int, default=10)
p = sub.add_parser("package"); p.add_argument("file"); p.add_argument("--ref", default="HEAD"); p.add_argument("--start")
a = ap.parse_args()
if not git("rev-parse", "--verify", "-q", a.ref + "^{commit}"): sys.exit(f"no such branch, tag or commit: {a.ref}")
if a.what == "source": source(a.ref, a.friends)
elif a.what == "play": play(a.ref, [int(t) for t in a.types.split(",")], a.runs)
else: package(a.file, a.start, a.ref)
print(f"\n{'NOT READY: ' + str(fails) + ' failure(s)' if fails else 'No failures. The PERSON lines still need answers.'}"); sys.exit(1 if fails else 0)
