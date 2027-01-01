#!/usr/bin/env python3
"""Check Project-Explore room files. No installs needed.
  check_rooms.py                    check every room in android/assets/map
  check_rooms.py acid-crumble hall3 check only these (still read against all door pieces)
  check_rooms.py --show acid-crumble also draw each room with its problem doors in place
  check_rooms.py --dir DIR ...      use another folder of rooms
  check_rooms.py --plain OUT        write every room as plain text to OUT, for paths.sh, and check nothing
  check_rooms.py --solid            print the solid symbols, for paths.sh
Exit code 1 if any ERROR is found. WARN is worth a look but may be fine."""
import argparse, collections, itertools, os, re, sys

try: import tomllib
except ImportError: sys.exit("This needs Python 3.11 or later, to read TOML. You have " + sys.version.split()[0])

W, H = 17, 14
MAP = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "android", "assets", "map"))
with open(os.path.join(MAP, "_legend.toml"), "rb") as f: SHARED = tomllib.load(f)
LEGEND, TILES = SHARED["legend"], SHARED.get("tiles", {})  # by symbol, and the tiles without one by name
TILES = {**{e["tile"]: {**e, "symbol": s} for s, e in LEGEND.items() if "tile" in e}, **TILES}
THINGS = {e["thing"]: s for s, e in LEGEND.items() if "thing" in e}
SOLID = {s for s, e in LEGEND.items() if e.get("solid")}
OPENABLE = {s for s, e in LEGEND.items() if e.get("breaks")}  # by shooting, or by landing on it
MIRROR = {s: e["mirror"] for s, e in LEGEND.items() if "mirror" in e}
# How the name of each kind starts, except for a hall or shaft, which can have any other name. RoomFile.java has the same rules
STARTS = {"item": "item[A-Z]", "door": "door[LRUD]", "wall": "dead[RD]", "boss": "boss[0-6]$", "start": "start", "dead": "dead(?![RD])"}
RESERVED = ("hall", "shaft", "item", "boss", "start", "door", "dead")
DOORS = {"L": (0, 8), "R": (W - 1, 8), "U": (7, 0), "D": (7, H - 1)}  # where each kind has its D: column and row
LAYERS = ("tiles", "foreground", "background")
WORLDS = ["terran", "rocky", "ringed", "gaseous", "living", "station", "aquatic"]  # in the order of World.getType
SIDES = {"left": "L", "right": "R", "up": "U", "down": "D"}
KEYS = {"kind", "worlds", "weight", "doors", "idea", "legend", *LAYERS}

def group_of(name, kind):
    """What the game picks this room for, such as "hall" or "itemA", and what's wrong with its name."""
    if kind in ("hall", "shaft"):
        other = next((r for r in RESERVED if r != kind and name.startswith(r)), None)
        return kind, f"the name of a {kind} can't start with {other}" if other else None if re.fullmatch("[a-z0-9-]+", name) else "use only small letters, numbers and - in the name"
    if kind not in STARTS: return None, "needs a kind: hall, shaft, " + ", ".join(STARTS)
    m = re.match(STARTS[kind], name)
    if not m: return None, f"the name of this kind has to start like {STARTS[kind].split('(')[0].rstrip('$')}"
    return m[0], None if re.fullmatch("[a-z0-9-]*", name[m.end():]) else "use only small letters, numbers and - in the rest of the name"

def stand_in(tile):
    """The symbol of a tile. One without a symbol counts as the usual one that does the same."""
    e = TILES[tile]
    return e.get("symbol") or ({"shot": "#", "step": "?"}.get(e.get("breaks"), "1") if e.get("solid") else " ")

class Room:
    """A room as the game sees it (RoomFile.java), in the symbols of _legend.toml. Mistakes are kept, not raised."""
    def __init__(self, path):
        self.errors = []; self.file = {}; self.group = None; self.doors = "LRUD"; self.rows = [" " * W] * H; err = self.errors.append
        try:
            with open(path, "rb") as f: self.file = tomllib.load(f)
        except (tomllib.TOMLDecodeError, UnicodeDecodeError) as e: err(f"isn't valid TOML: {e}"); return
        self.group, wrong = group_of(os.path.basename(path)[:-5], self.file.get("kind"))
        if wrong: err(wrong)
        for k in sorted(set(self.file) - KEYS): err(f"nothing uses '{k}'")
        if self.file.keys() & {"worlds", "weight"} and self.file.get("kind") not in ("hall", "shaft", "item", "start"):
            err("only a hall, shaft, item or start room can have worlds or a weight")
        for w in self.file.get("worlds", []):
            if w not in WORLDS: err(f"no world is called '{w}'")
        if type(self.file.get("weight", 1)) not in (int, float) or not 0.01 <= self.file.get("weight", 1) <= 1000: err("the weight has to be a number from 0.01 to 1000")
        if "doors" in self.file:
            if self.file.get("kind") not in ("hall", "shaft"): err("only a hall or shaft can say where its doors go")
            for d in self.file["doors"]:
                if d not in SIDES: err(f"no side is called '{d}': use left, right, up and down")
            self.doors = "".join(c for d, c in SIDES.items() if d in self.file["doors"])
        own = self.file.get("legend", {}); layers = {}
        if "tiles" not in self.file: err("has no tiles")
        for layer in LAYERS:
            lines = self.file.get(layer, "").split("\n")
            if lines[-1] == "": lines.pop()
            if len(lines) != H and (lines or layer == "tiles"): err(f"{layer} has {len(lines)} rows, needs {H}")
            for i, l in enumerate(lines, 1):
                if len(l) > W: err(f"{layer}: row {i} is {len(l)} wide, needs {W}")
                if "\t" in l: err(f"{layer}: row {i} contains a tab")
            layers[layer] = [(l + " " * W)[:W] for l in (lines + [""] * H)[:H]]
        for s, e in own.items():
            if not isinstance(e, dict): err(f"'{s}' in the legend needs {{ }}"); continue
            if not s.isascii(): err(f"'{s}' can't be a symbol: use one that's on every keyboard")
            if len(s) != 1: err(f"a symbol is one character, unlike '{s}'")
            for k in sorted(set(e) - {"tile", "thing", "chance"}): err(f"nothing uses '{k}' for '{s}'")
            if e.get("tile", "rock1") not in TILES: err(f"no tile is called '{e['tile']}'")
            if e.get("thing", "door") not in THINGS: err(f"no thing is called '{e['thing']}'")
            if type(e.get("chance", 1)) not in (int, float) or not 0 <= e.get("chance", 1) <= 1: err(f"the chance of '{s}' has to be from 0 to 1")
            if not any(s in l for l in sum(layers.values(), [])): err(f"the room's legend has '{s}', but no picture uses it")
        if self.errors: self.rows = layers["tiles"]; return
        worlds = self.file.get("worlds", WORLDS); name = os.path.basename(path)[:-5]
        if self.file.get("kind") == "boss": worlds = [w for i, w in enumerate(WORLDS) if name == f"boss{i}"]  # one planet type each
        for s in sorted(set("".join(sum(layers.values(), [])))):
            tile = own.get(s, {}).get("tile") or LEGEND.get(s, {}).get("tile")
            missing = set(worlds) - set(TILES[tile].get("worlds", WORLDS)) if tile else ()
            if missing: err(f"{', '.join(sorted(missing))}: no {tile} there, so the room can't be there")
        for layer in LAYERS[1:]:
            for s in sorted(set("".join(layers[layer])) - {" "}):
                if "tile" not in {**LEGEND.get(s, {}), **own.get(s, {})}: err(f"{layer}: '{s}' isn't the symbol of a tile")
        means = {" ": " "}
        for s in sorted(set("".join(layers["tiles"])) - {" "}):
            shared = LEGEND.get(s); mine = own.get(s); means[s] = s
            if mine is None:
                if shared is None: err(f"unknown symbol '{s}'")
                continue
            thing = mine.get("thing", (shared or {}).get("thing"))
            if thing is None:
                if "tile" not in mine or "chance" in mine: err(f"say which thing '{s}' is")
                else: means[s] = stand_in(mine["tile"])
                continue
            means[s] = THINGS[thing]; solid = means[s] in SOLID
            if "tile" in mine and bool(TILES[mine["tile"]].get("solid")) != solid:
                err(f"'{s}': a {thing} " + ("needs a solid tile" if solid else "can't be in a solid tile"))
            if "tile" in mine and solid and LEGEND[means[s]].get("breaks"): err(f"'{s}': {thing} has to look like {thing}")
            if "chance" in mine and "chance" not in LEGEND[THINGS[thing]]: err(f"'{s}': a {thing} is always there")
        grid = [[means.get(c, c) for c in l] for l in layers["tiles"]]
        self.join_patches(grid); self.rows = ["".join(r) for r in grid]

    def join_patches(self, g):
        """Something big is drawn at its real size, and becomes one symbol, as in RoomFile.joinPatches."""
        seen = set()
        for y in range(H):
            for x in range(W):
                c = g[y][x]
                if (x, y) in seen or not LEGEND.get(c, {}).get("patch"): continue
                r, b = x, y
                while r + 1 < W and g[y][r + 1] == c: r += 1
                while b + 1 < H and g[b + 1][x] == c: b += 1
                cells = [(a, d) for d in range(y, b + 1) for a in range(x, r + 1)]
                if any(g[d][a] != c for a, d in cells): self.errors.append(f"a patch of '{c}' has to be a full rectangle"); return
                if (r - x) % 2: self.errors.append(f"a patch of '{c}' needs an odd width, to have a middle")
                for a, d in cells: g[d][a] = " "
                m = (x + r) // 2; at = y if y and g[y - 1][m] in SOLID else b
                g[at][m] = c; seen |= set(cells)

def read_all(folder):
    return {f[:-5]: Room(os.path.join(folder, f)) for f in sorted(os.listdir(folder)) if f.endswith(".toml") and not f.startswith("_")}

def place(grid, lines, flip_x=False, flip_y=False):
    """Same rules as Sector.addTiles: a space keeps what is there, anything else replaces it."""
    for row in range(H):
        line = lines[row] if row < len(lines) else ""
        for col in range(W):
            c = line[col] if col < len(line) else " "
            x, y = (W - 1 - col if flip_x else col), (H - 1 - row if flip_y else row)
            if c == " " and grid[y][x] is not None: continue
            grid[y][x] = MIRROR.get(c, c) if flip_x else c
    return grid

def build(room, flip, sides, pieces):
    g = place([[None] * W for _ in range(H)], pieces[room], flip_x=flip)
    order = ["right", "left", "top", "bottom"]  # the order WorldLoader.generateSectors uses; later pieces win
    for side, piece in sorted(sides, key=lambda s: order.index(s[0])):
        wall = piece and piece.startswith("dead")  # one file for both sides, unlike doors
        if piece: place(g, pieces[piece], flip_x=wall and side == "left", flip_y=wall and side == "top")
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

def of_group(rooms, group): return [n for n, r in rooms.items() if r.group == group]

def blocked_ways(name, pieces, rooms):
    """Every way the generator may dress this room with doors on these sides, looking for two entrances with no path between them."""
    hall = rooms[name].group == "hall"; doors = rooms[name].doors; L, R, U, D, dR, dD = (of_group(rooms, k) for k in ("doorL", "doorR", "doorU", "doorD", "deadR", "deadD"))
    choices = {"left": [("open", None)] + [("door", p) for p in L] + [("dead", p) for p in dR],
               "right": [("open", None)] + [("door", p) for p in R] + [("dead", p) for p in dR],
               "top": [("none", None)] + [("door", p) for p in U], "bottom": [("none", None)] + [("door", p) for p in D]} if hall else \
              {"top": [("open", None)] + [("door", p) for p in U] + [("dead", p) for p in dD],
               "bottom": [("open", None)] + [("door", p) for p in D] + [("dead", p) for p in dD],
               "left": [("none", None)] + [("door", p) for p in L], "right": [("none", None)] + [("door", p) for p in R]}
    total, bad, why, example = 0, 0, collections.Counter(), {}
    for flip in (False, True):
        may = {"left": doors.count("R" if flip else "L"), "right": doors.count("L" if flip else "R"), "top": doors.count("U"), "bottom": doors.count("D")}
        for combo in itertools.product(*choices.values()):
            sides = list(zip(choices, combo)); ways = [s for s, (k, _) in sides if k in ("open", "door")]
            if len(ways) < 2 or any(k == "door" and not may[s] for s, (k, _) in sides): continue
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

def looks(group, lines):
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
    if group in ("hall", "shaft"):
        if len(gold) > 2: yield f"{len(gold)} blocks of midasium; hand-made halls and shafts have 2 at most"
        inside = [c for y in range(1, H - 1) for c in g[y][1:W - 1] if c in SOLID and c not in "@+"]
        kinds = collections.Counter(inside)
        if inside and "*" not in kinds and (len(kinds) < 3 or kinds.most_common(1)[0][1] > 0.75 * len(inside)):
            yield f"little variety: {kinds.most_common(1)[0][1]} of {len(inside)} blocks inside are '{kinds.most_common(1)[0][0]}', and there are {len(kinds)} kind(s)"

def check(name, pieces, rooms):
    out = []; err = lambda m: out.append(("ERROR", m)); warn = lambda m: out.append(("WARN", m))
    kind = rooms[name].group or ""; lines = pieces[name]; text = "".join(lines)
    for e in rooms[name].errors: err(e)
    if not kind: return out, None
    for c in sorted(set(text)):
        if "later" in LEGEND.get(c, {}): warn(f"'{c}' {LEGEND[c]['later']}")
    for m in looks(kind, lines): warn(m)
    if kind == "start" and text.count("S") != 1: err("a start room needs exactly one S")
    if kind != "start" and "S" in text: err("S belongs only in a start room")
    if kind.startswith("boss") and text.count("$") != 1: err("a boss room needs exactly one $")
    if not kind.startswith("boss") and "$" in text: err("$ belongs only in a boss room")
    if kind.startswith("item") and not any(c.isupper() and c not in "SDI" for c in text) and kind[4] not in "I": err("no reward in this item room")
    if kind.startswith("door"):
        x, y = DOORS[kind[4]]
        if [(c, r) for r in range(H) for c in range(W) if lines[r][c] == "D"] != [(x, y)]: err(f"needs one D, at row {y}, column {x}, to line up with the next room")
        gap = [(x, r) for r in (6, 7, 8)] if kind[4] in "LR" else [(c, y) for c in (7, 8, 9)]
        if any(lines[r][c] not in "D!" for c, r in gap): err("the doorway has to be clear: " + ("rows 6-8 of" if kind[4] in "LR" else "columns 7-9 of") + " its side need ! beside the D")
    result = None
    if kind in ("hall", "shaft"):
        result = blocked_ways(name, pieces, rooms); total, bad, why, _ = result
        if bad:
            worst = ", ".join(f"{k}" for k, _ in why.most_common(3))
            err(f"can trap the player: {bad} of {total} door layouts ({100 * bad / total:.0f}%) have no way through. Mostly: {worst}. If one side is to blame, leave it out of the room's doors")
    return out, result

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("rooms", nargs="*"); ap.add_argument("--show", action="store_true")
    ap.add_argument("--dir", default=MAP); ap.add_argument("--plain"); ap.add_argument("--solid", action="store_true")
    a = ap.parse_args()
    if a.solid: print("".join(sorted(SOLID))); return
    rooms = read_all(a.dir); pieces = {n: r.rows for n, r in rooms.items()}
    if a.plain:
        bad = [f"ERROR {n}: {e}" for n, r in rooms.items() for e in r.errors]
        if bad: sys.exit("\n".join(bad))
        os.makedirs(a.plain, exist_ok=True)
        for n, rows in pieces.items():
            with open(os.path.join(a.plain, n + ".toml"), "w", newline="\n") as f: f.write("\n".join(rows) + "\n" + rooms[n].doors + "\n" + rooms[n].group + "\n")  # the last lines are the sides where doors may go, and what it's picked for
        return
    names = [os.path.basename(r).replace(".toml", "") for r in a.rooms] or sorted(pieces, key=lambda n: (re.sub(r"\d+$", "", n), len(n), n))
    errors = 0
    for side in DOORS:  # else the rooms would only be tried without them
        if a.dir == MAP and not of_group(rooms, "door" + side): print(f"ERROR door{side} is missing: every side needs its own door"); errors += 1
    for n in names:
        if n not in pieces: print(f"ERROR {n}: no such file in {os.path.normpath(a.dir)}"); errors += 1; continue
        found, result = check(n, pieces, rooms)
        for level, msg in found: print(f"{level} {n}: {msg}"); errors += level == "ERROR"
        if a.rooms and not found: print(f"OK {n}")
        if a.show and result:
            for key, (g, used) in list(result[3].items())[:2]:
                print(f"\n{n} with no way through ({key}). Any of these may be the cause: {used}"); print("\n".join("  " + "".join(" " if c in "!:" else c for c in r) for r in g)); print()
    print(f"{len(names)} room(s) checked, {errors} error(s)"); sys.exit(1 if errors else 0)

if __name__ == "__main__": main()
