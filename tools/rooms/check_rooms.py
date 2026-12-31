#!/usr/bin/env python3
"""Check Project-Explore room files. No installs needed.
  check_rooms.py                    check every room in android/assets/map
  check_rooms.py hall39 shaft3      check only these (still read against all door pieces)
  check_rooms.py --show hall39      also draw each room with its problem doors in place
  check_rooms.py --dir DIR ...      use another folder of rooms
Exit code 1 if any ERROR is found. WARN is worth a look but may be fine."""
import argparse, collections, itertools, os, re, sys

W, H = 17, 14
SOLID = set("0123456789\\/|-=+#@I?")
OPENABLE = set("#@I?")  # by shooting, or for ? by landing on it
KNOWN = set(" !0123456789\\/|-+=#@I?^%$DScdghstwABCGHJMOPW")
DEAD_SYMBOLS = {"T": "creates nothing (#11)", ">": "does nothing yet (#10)", "*": "does nothing",
                "A": "gives mach boots, which do not work yet (#10)"}
KINDS = r"(hall|shaft|start|boss|item[A-Z]|doorR|doorD|deadR|deadD|dead)(\d+)$"

def read(path):
    lines = open(path, encoding="utf-8").read().replace("\r", "").split("\n")
    while lines and lines[-1] == "": lines.pop()
    return lines

def place(grid, lines, flip_x=False, flip_y=False):
    """Same rules as Sector.addTiles: a space keeps what is there, anything else replaces it."""
    for row in range(H):
        line = lines[row] if row < len(lines) else ""
        for col in range(W):
            c = line[col] if col < len(line) else " "
            x, y = (W - 1 - col if flip_x else col), (H - 1 - row if flip_y else row)
            if c == " " and grid[y][x] is not None: continue
            grid[y][x] = {"/": "\\", "\\": "/"}.get(c, c) if flip_x else c
    return grid

def build(room, flip, sides, pieces):
    g = place([[None] * W for _ in range(H)], pieces[room], flip_x=flip)
    order = ["right", "left", "top", "bottom"]  # the order WorldLoader.generateSectors uses; later pieces win
    for side, piece in sorted(sides, key=lambda s: order.index(s[0])):
        if piece: place(g, pieces[piece], flip_x=side == "left", flip_y=side == "top")
    return g

EDGE = {"left": [(0, y) for y in range(H)], "right": [(W - 1, y) for y in range(H)],
        "top": [(x, 0) for x in range(W)], "bottom": [(x, H - 1) for x in range(W)]}

def passable(c): return c not in SOLID or c in OPENABLE

def stands(g, x, y):
    """The player is two tiles tall: feet at (x, y), head just above. Outside the room counts as open."""
    return passable(g[y][x]) and (y == 0 or passable(g[y - 1][x]))

def reach(g, start):
    seen, todo = set(start), list(start)
    while todo:
        x, y = todo.pop()
        for a, b in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= a < W and 0 <= b < H and (a, b) not in seen and stands(g, a, b): seen.add((a, b)); todo.append((a, b))
    return seen

def doorway(g, side):
    """Where you come in on this side: the open tiles of that edge."""
    return [(x, y) for x, y in EDGE[side] if stands(g, x, y)]

def count(pieces, kind): return [kind + str(i) for i in itertools.takewhile(lambda i: kind + str(i) in pieces, itertools.count())]

def blocked_ways(name, pieces):
    """Every way the generator may dress this room, looking for two entrances with no path between them."""
    hall = name.startswith("hall"); R, D, dR, dD = (count(pieces, k) for k in ("doorR", "doorD", "deadR", "deadD"))
    choices = {"left": [("open", None)] + [("door", p) for p in R] + [("dead", p) for p in dR],
               "right": [("open", None)] + [("door", p) for p in R] + [("dead", p) for p in dR],
               "top": [("none", None)] + [("door", p) for p in D], "bottom": [("none", None)] + [("door", p) for p in D]} if hall else \
              {"top": [("open", None)] + [("door", p) for p in D] + [("dead", p) for p in dD],
               "bottom": [("open", None)] + [("door", p) for p in D] + [("dead", p) for p in dD],
               "left": [("none", None)] + [("door", p) for p in R], "right": [("none", None)] + [("door", p) for p in R]}
    total, bad, why, example = 0, 0, collections.Counter(), {}
    for flip in (False, True):
        for combo in itertools.product(*choices.values()):
            sides = list(zip(choices, combo)); ways = [s for s, (k, _) in sides if k in ("open", "door")]
            if len(ways) < 2: continue
            total += 1; g = build(name, flip, [(s, p) for s, (_, p) in sides], pieces)
            seen = None; cut = None
            for s in ways:
                d = doorway(g, s)
                if not d: cut = s; break
                if seen is None: seen = reach(g, d)
                elif not any(t in seen for t in d): cut = s; break
            if cut:
                bad += 1; kind, piece = dict(sides)[cut]
                key = f"{cut} {piece or 'opening'}" + (" (room mirrored)" if flip else "")
                why[key] += 1; example.setdefault(key, (g, ", ".join(f"{s} {p or 'opening'}" for s, (k, p) in sides if k != "none")))
    return total, bad, why, example

def looks(name, lines):
    """What the owner asked for (#206): midasium set in rock, 1 or 2 at a time, and more than one kind of block."""
    g = [(l + " " * W)[:W] for l in (lines + [""] * H)[:H]]; gold = {(x, y) for y in range(H) for x in range(W) if g[y][x] == "@"}
    sides = lambda x, y: [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
    for x, y in sorted(gold):
        if sum(not (0 <= a < W and 0 <= b < H) or g[b][a] in SOLID for a, b in sides(x, y)) < 3:
            yield f"midasium at row {y}, column {x} isn't set in rock: only one side should be open"
    left = set(gold)
    while left:
        todo = [left.pop()]; size = 0
        while todo:
            at = todo.pop(); size += 1
            for n in sides(*at):
                if n in left: left.remove(n); todo.append(n)
        if size > 2: yield f"{size} blocks of midasium touch; 1 or 2 at a time is usual"
    if re.match("hall|shaft", name):
        if len(gold) > 2: yield f"{len(gold)} blocks of midasium; hand-made halls and shafts have 2 at most"
        inside = [c for y in range(1, H - 1) for c in g[y][1:W - 1] if c in SOLID and c not in "@+"]
        kinds = collections.Counter(inside)
        if inside and (len(kinds) < 3 or kinds.most_common(1)[0][1] > 0.75 * len(inside)):
            yield f"little variety: {kinds.most_common(1)[0][1]} of {len(inside)} blocks inside are '{kinds.most_common(1)[0][0]}', and there are {len(kinds)} kind(s)"

def check(name, pieces):
    out = []; err = lambda m: out.append(("ERROR", m)); warn = lambda m: out.append(("WARN", m))
    m = re.match(KINDS, name)
    if not m: return [("ERROR", "file name must be a room kind and a number, like hall39 or itemB2")], None
    kind, num = m[1], int(m[2]); lines = pieces[name]; text = "".join(lines)
    if len(lines) != H: err(f"has {len(lines)} rows, needs {H} (extra rows are ignored, missing rows become empty space)")
    for i, l in enumerate(lines, 1):
        if len(l) > W: err(f"row {i} is {len(l)} wide; anything past {W} is ignored")
        if "\t" in l: err(f"row {i} contains a tab")
    if kind == "boss":
        if num > 6: err("boss files are numbered by planet type, 0 to 6")
    elif num and kind + str(num - 1) not in pieces: err(f"{kind}{num - 1} is missing, so the game never finds this file: numbers must have no gaps")
    for c in sorted(set(text)):
        if c in DEAD_SYMBOLS: warn(f"'{c}' {DEAD_SYMBOLS[c]}")
        elif c not in KNOWN: err(f"unknown symbol '{c}'")
    for m in looks(name, lines): warn(m)
    if kind == "start" and text.count("S") != 1: err("a start room needs exactly one S")
    if kind != "start" and "S" in text: err("S belongs only in a start room")
    if kind == "boss" and text.count("$") != 1: err("a boss room needs exactly one $")
    if kind != "boss" and "$" in text: err("$ belongs only in a boss room")
    if kind.startswith("item") and not any(c.isupper() and c not in "SDI" for c in text) and kind[4] not in "I": err("no reward in this item room")
    result = None
    if kind in ("hall", "shaft"):
        result = blocked_ways(name, pieces); total, bad, why, _ = result
        if bad:
            worst = ", ".join(f"{k}" for k, _ in why.most_common(3))
            err(f"can trap the player: {bad} of {total} door layouts ({100 * bad / total:.0f}%) have no way through. Mostly: {worst}")
    return out, result

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("rooms", nargs="*"); ap.add_argument("--show", action="store_true")
    ap.add_argument("--dir", default=os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "android", "assets", "map")))
    a = ap.parse_args(); pieces = {f[:-4]: read(os.path.join(a.dir, f)) for f in os.listdir(a.dir) if f.endswith(".txt")}
    names = [os.path.basename(r).replace(".txt", "") for r in a.rooms] or sorted(pieces, key=lambda n: (re.sub(r"\d", "", n), int(re.sub(r"\D", "", n) or 0)))
    errors = 0
    for n in names:
        if n not in pieces: print(f"ERROR {n}: no such file in {os.path.normpath(a.dir)}"); errors += 1; continue
        found, result = check(n, pieces)
        for level, msg in found: print(f"{level} {n}: {msg}"); errors += level == "ERROR"
        if a.rooms and not found: print(f"OK {n}")
        if a.show and result:
            for key, (g, used) in list(result[3].items())[:2]:
                print(f"\n{n} with no way through ({key}). Any of these may be the cause: {used}"); print("\n".join("  " + "".join(" " if c == "!" else c for c in r) for r in g)); print()
    print(f"{len(names)} room(s) checked, {errors} error(s)"); sys.exit(1 if errors else 0)

if __name__ == "__main__": main()
