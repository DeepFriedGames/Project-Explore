#!/usr/bin/env python3
"""Check every boss in Project-Explore for mistakes that have already bitten this game.
  check_boss.py [BossName] [--root REPO]     exit code 1 if any ERROR is found
Name a boss to check only that one and the shared Boss.java. --art lists the pictures you could use.
Reads files only; it does not run the game. Blank-art checks need Pillow (pip install pillow)."""
import argparse, os, re, sys

def text(p): return open(p, encoding="utf-8", errors="replace").read() if os.path.exists(p) else ""
def code_only(s): return re.sub(r"//[^\n]*", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))

ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
ap.add_argument("--root", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), *[".."] * 4)); ap.add_argument("boss", nargs="?"); ap.add_argument("--art", action="store_true"); args = ap.parse_args(); root = os.path.normpath(args.root)
A = os.path.join(root, "android", "assets"); J = os.path.join(root, "core", "src", "com", "shdwfghtr")
errors = 0
def report(level, who, msg):
    global errors; errors += level == "ERROR"; print(f"{level} {who}: {msg}")

# art: every picture in the atlas, with its position
art, lines = {}, text(os.path.join(A, "atlas", "Entity.atlas")).split("\n")
for i, l in enumerate(lines):
    if l and l[0] not in " \t" and i + 1 < len(lines) and lines[i + 1].startswith("  "):
        near = "\n".join(lines[i:i + 8]); xy, size = (re.search(k + r": (\d+), (\d+)", near) for k in ("xy", "size"))
        if xy and size: art.setdefault(l.strip(), []).append(tuple(map(int, xy.groups() + size.groups())))
try:
    from PIL import Image
    sheet = Image.open(os.path.join(A, "atlas", "Entity.png")).convert("RGBA")
except ImportError:
    sheet = None; print("NOTE Pillow is not installed, so blank pictures are not checked")

if args.art:
    for n in sorted(art):
        if n.startswith(("enemy_", "boss_")):
            shown = sum(sheet is None or sheet.crop((x, y, x + w, y + h)).getchannel("A").getbbox() is not None for x, y, w, h in art[n])
            print(f"{n}: {len(art[n])} picture(s), {art[n][0][2]}x{art[n][0][3]}" + ("" if shown == len(art[n]) else f", {len(art[n]) - shown} blank"))
    print("Unused and not in Entity.atlas yet: atlas/Charger-Sheet.png, a four-picture walking creature"); sys.exit()

def check_art(who, name):
    if name not in art: return report("ERROR", who, f'no picture called "{name}" in Entity.atlas (crashes when created)')
    if sheet is None: return
    blank = [n for n, (x, y, w, h) in enumerate(art[name], 1) if sheet.crop((x, y, x + w, y + h)).getchannel("A").getbbox() is None]
    if len(blank) == len(art[name]): report("ERROR", who, f'"{name}" is completely blank, so it is invisible in play')
    elif blank: report("WARN", who, f'"{name}" has {len(blank)} blank picture(s) of {len(art[name])}, so it flickers out')

spawns = "".join(code_only(text(os.path.join(J, "explore", f))) for f in ("World.java", "WorldLoader.java"))
loads = "".join(code_only(text(os.path.join(d, f))) for d, _, fs in os.walk(J) for f in fs if f.startswith("Asset"))
types = {}
for m in re.finditer(r"index == (\d)[^\n]*\n?[^\n]*new (\w+)\(", spawns): types[m[2]] = int(m[1])

E = os.path.join(J, "entity"); bosses = [f[:-5] for f in sorted(os.listdir(E)) if re.search(r"class \w+ extends Boss\b", text(os.path.join(E, f)))]
if args.boss:
    if args.boss not in bosses: sys.exit(f"no class {args.boss} that extends Boss")
    bosses = [args.boss]
base = code_only(text(os.path.join(E, "Boss.java")))
for n in set(re.findall(r'new Entity\("(\w+)"', base)): check_art("Boss.java", n)
for n in set(re.findall(r'new Item\("(\w+)"', base)):
    if n not in art: report("ERROR", "Boss.java", f'drops "{n}", which has no picture; item names start with item_ (crashes every boss defeat, #1)')
if re.search(r"new PooledItem\(Item\.", base): report("ERROR", "Boss.java", 'drops small items without the "item_" in front of the name (#1)')
if re.search(r'new Item\("\w+", getRight\(\), ', base): report("ERROR", "Boss.java", "puts a reward at the boss's right edge, which can be inside a wall where nobody can reach it")
if re.search(r"fadeIn\([^;]*;\s*[\w.()]*setMusic\(", base): report("ERROR", "Boss.java", "starts the fade-in before setMusic, which cancels it, so the planet's music stays silent after a win")

for b in bosses:
    s = code_only(text(os.path.join(E, b + ".java")))
    if re.search(r"\bDoor door\b", s): report("ERROR", b, "declares its own door, hiding the one in Boss, so defeating it crashes (#1)")
    for n in sorted(set(re.findall(r'"(boss_\w+|enemy_\w+)"', s))):
        if n == "boss_damage" or re.search(r'obtain\("' + n, s): continue
        check_art(b, n)
    for n in sorted(set(re.findall(r'obtain\("(\w+)"', s))):
        if not os.path.exists(os.path.join(A, "particle", n + ".p")): report("ERROR", b, f'no particle file particle/{n}.p (crashes when used, #2)')
    for n in sorted(set(re.findall(r'"(audio/[\w./]+)"', s))):
        if not os.path.exists(os.path.join(A, n)): report("ERROR", b, f"no file {n}")
        elif n not in loads and "getManager()" in s: report("ERROR", b, f"{n} is never loaded in Asset.java, so asking for it crashes")
    if b not in types: report("ERROR", b, "never spawned: add it at '$' in createEntities"); continue
    if not os.path.exists(os.path.join(A, "map", f"boss{types[b]}.txt")): report("ERROR", b, f"no room: map/boss{types[b]}.txt is missing")
    if "fighting" not in s: report("WARN", b, "may leave its door locked for good if the player quits mid-fight")
    if "efeated" not in s: report("WARN", b, "does not save its defeat, so it comes back every visit (#25)")
    print(f"INFO {b}: planet type {types[b]}")
missing = [t for t in range(7) if t not in types.values()]
if missing and not args.boss: print("INFO planet types with no boss:", *missing)
print(f"{len(bosses)} boss(es) checked, {errors} error(s)"); sys.exit(1 if errors else 0)
