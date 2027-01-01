#!/usr/bin/env python3
"""Generate NeroFactions' colony building for NeroColonies: the Embassy (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``. NeroFactions ships one
chain there, levels I to III, with a duty file (NeroColonies 1.15.0 and later: an Envoy takes goods from colony storage to
the faction the owner chose, and the owner gains standing with it). The list of what each faction takes is ``DELIVERIES``.
All of it is data: NeroFactions never depends on NeroColonies.

- Level I: 11 x 9, a columned house with a hipped roof, a Faction Registry, a Contract Board and a Trade Terminal.
- Level II: 17 x 13, a wide hall under a green dome, with a War Table and the banners of five factions.
- Level III: 23 x 19, a grand hall with a double portico, a great dome and the banners of all seven factions.

The Sector Standards fly the banner they are built with: only one a player places looks up who holds the sector. Never
placed: a faction's signature machine, which belongs to that faction's members.

The rules checked (``check``): only ``nerofactions:`` blocks from the safe list, Neroland Core's plain cubes, NeroColonies'
planning table and air; every property and value one the block has; NeroColonies' size limits; a full floor; a south
entrance; every floor cell reachable on foot; block light of at least 1 on every roofed standing cell; no floating block;
upgrades never shrink, keep every fitting in its place and have a rising bill; and display names in ``en_us``.

Coordinates are plot cells: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands centred on X
and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")

OWN = "nerofactions"
MOD = "NeroFactions"
BUILDING = "embassy"
DATA = os.path.join(RES, "data", OWN, "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
LANG = os.path.join(RES, "assets", OWN, "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", OWN, "blockstates")
ITEMS = os.path.join(RES, "assets", OWN, "items")

AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
MAX_MORALE_BONUS = 10          # NeroColonies' MoraleBonusRules.MAX_BONUS


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def colony(s):
    return "nerocolonies:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


def bid_of(level):
    return "%s_%d" % (BUILDING, level)


SIDES = ("north", "east", "south", "west")
# Neroland Core's plain full cubes: no block entity, nothing that moves, spreads or ticks.
ALLOY = core("nero_alloy_block")
STARSTEEL = core("starsteel_block")
FERRO = core("ferronickel_block")
IRIDIUM = core("iridium_block")
GLASS = core("plasma_glass_block")      # a steady block light of 4
CRYSTAL = core("void_crystal_block")    # a steady block light of 6
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block", "ferronickel_block",
               "iridium_block"}

# --------------------------------------------------------------------------- blocks

REGISTRY = ns("faction_registry")
BOARD = ns("contract_board")
TERMINAL = ns("trade_terminal")
STANDARD = ns("sector_standard")
WAR_TABLE = ns("war_table")
TABLE = colony("planning_table")
FIXTURES = {REGISTRY, BOARD, TERMINAL, WAR_TABLE, TABLE}

FACTIONS = ("free_colonists", "miner_union", "nero_corporation", "salvagers", "space_guild", "terraforming_authority",
            "void_cult")

LIGHTS = {CRYSTAL: 6, GLASS: 4, STANDARD: 9, WAR_TABLE: 7}
# Floors a light may be set into, and the light itself.
FLOORS = (STARSTEEL, IRIDIUM, FERRO)
FLOOR_LIGHT = GLASS

# Every NeroFactions or NeroColonies block the building may place, with the properties it may set and their values. A
# standard always flies a banner here, and is never contested.
SAFE = {
    REGISTRY: {}, BOARD: {}, TERMINAL: {}, WAR_TABLE: {}, TABLE: {},
    STANDARD: {"facing": SIDES, "holder": FACTIONS, "contested": ("false",)},
}

# --------------------------------------------------------------------------- the chain

CX = 11                        # the middle column: the door, the terminal and the War Table
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge.
FOOTPRINTS = {1: (6, 10, 16, 18), 2: (3, 6, 19, 18), 3: (0, 0, 22, 18)}
HEIGHT = {1: 9, 2: 16, 3: 21}

NAMES = {1: "Embassy I", 2: "Embassy II", 3: "Embassy III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
CATEGORY = "civic"
PRIORITY = 76
ROLES = ()
CAPACITY = {"housing": 0, "storage": 0, "jobs": 0}
MORALE_BONUS = {}

# What each faction takes: (item, how many in one delivery, how many always stay in storage, standing for the owner).
# One delivery is worth far less than a contract of the same size, because the colony does the work.
DELIVERIES = {
    "free_colonists": (("minecraft:oak_log", 32, 64, 4), ("minecraft:bread", 24, 64, 5),
                       ("minecraft:cobblestone", 64, 128, 3), ("minecraft:torch", 48, 64, 3)),
    "miner_union": (("minecraft:coal", 32, 64, 4), ("minecraft:raw_iron", 24, 32, 5),
                    ("minecraft:raw_copper", 32, 32, 4), ("minecraft:iron_ingot", 16, 64, 6)),
    "nero_corporation": (("minecraft:paper", 32, 32, 4), ("minecraft:copper_ingot", 32, 64, 5),
                         ("minecraft:gold_ingot", 12, 32, 7), ("minecraft:emerald", 4, 16, 6)),
    "salvagers": (("minecraft:iron_nugget", 64, 64, 3), ("minecraft:rotten_flesh", 32, 0, 3),
                  ("minecraft:string", 24, 32, 4), ("minecraft:iron_ingot", 16, 64, 6)),
    "space_guild": (("minecraft:redstone", 32, 64, 4), ("minecraft:glass", 32, 64, 4),
                    ("minecraft:paper", 32, 32, 4), ("minecraft:gold_ingot", 12, 32, 7)),
    "terraforming_authority": (("minecraft:wheat_seeds", 64, 64, 3), ("minecraft:bone_meal", 32, 32, 4),
                               ("minecraft:oak_sapling", 16, 16, 4), ("minecraft:dirt", 64, 64, 3)),
    "void_cult": (("minecraft:bone", 24, 32, 4), ("minecraft:spider_eye", 16, 0, 4),
                  ("minecraft:amethyst_shard", 16, 32, 6), ("minecraft:candle", 12, 16, 5)),
}
DUTY = {"kind": "deliveries", "deliveries": [
    {"faction": ns(faction), "item": item, "count": count, "keep": keep, "reputation": standing}
    for faction in FACTIONS for item, count, keep, standing in DELIVERIES[faction]]}
EXTRA_FILES = {}


class B:
    """A voxel grid of one level, set in plot coordinates. Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.w = self.x1 - self.x0 + 1
        self.d = self.z1 - self.z0 + 1
        self.h = HEIGHT[level]
        self.c = {}

    def set(self, px, y, pz, s):
        x, z = px - self.x0, pz - self.z0
        if not (0 <= x < self.w and 0 <= z < self.d and 0 <= y < self.h):
            raise SystemExit("%s: plot cell (%d,%d,%d) outside %dx%dx%d"
                             % (bid_of(self.level), px, y, pz, self.w, self.h, self.d))
        self.c[(x, y, z)] = s

    def get(self, px, y, pz):
        return self.c.get((px - self.x0, y, pz - self.z0), AIR)

    def box(self, x0, x1, y0, y1, z0, z1, s):
        """Fills a box; ``s`` is a state, or a function of (x, y, z) that may answer None to leave the cell."""
        for x in rng(x0, x1):
            for y in rng(y0, y1):
                for z in rng(z0, z1):
                    v = s(x, y, z) if callable(s) else s
                    if v is not None:
                        self.set(x, y, z, v)

    def walls(self, x0, x1, y0, y1, z0, z1, s):
        """The four walls of a room, in the same terms as :meth:`box`."""
        def edge(x, y, z):
            if x in (x0, x1) or z in (z0, z1):
                return s(x, y, z) if callable(s) else s
            return None
        self.box(x0, x1, y0, y1, z0, z1, edge)


def banner(faction, side="south"):
    return "%s[contested=false,facing=%s,holder=%s]" % (STANDARD, side, FACTIONS[faction])


def hall(b, x0, x1, z0, z1, h, steps):
    """A hall of pale stone with bright pilasters and tall windows, and a green hipped roof of ``steps`` rings that runs out
    into a flat top."""
    def wall(x, y, z):
        along = x - CX if z in (z0, z1) else z - z1
        if along % 2 == 0 or (x in (x0, x1) and z in (z0, z1)):
            return IRIDIUM
        return GLASS if 2 <= y < h else FERRO
    b.walls(x0, x1, 1, h, z0, z1, wall)
    for i in range(steps):
        out = 1 - i
        b.walls(x0 - out, x1 + out, h + 1 + i, h + 1 + i, z0 - out, z1 + out, ALLOY)
    top = steps - 1
    b.box(x0 + top, x1 - top, h + steps, h + steps, z0 + top, z1 - top,
          lambda x, y, z: ALLOY if b.get(x, y, z) == AIR else None)


def portico(b, half, h, z0=16, z1=17):
    """The porch: a row of columns, a beam and a stepped gable with a crystal in its middle."""
    for x in rng(CX - half, CX + half):
        if x % 2 == (CX - half) % 2 and abs(x - CX) > 1:
            b.box(x, x, 1, h, z1, z1, lambda x, y, z: STARSTEEL if y in (1, h) else IRIDIUM)
    b.box(CX - half, CX + half, h + 1, h + 1, z0, z1, FERRO)
    up = 2
    for r in rng(half, 0)[::-1] if half else ():
        if (half - r) % 2 == 1:
            b.box(CX - r, CX + r, h + up, h + up, z0 - 1, z1, lambda x, y, z: IRIDIUM if abs(x - CX) == r else FERRO)
            up += 1
    b.set(CX, h + 2, z1, CRYSTAL)


def dome(b, cz, r, y):
    """A dome on a ring of windows, open to the hall below."""
    for x in rng(CX - r, CX + r):
        for z in rng(cz - r, cz + r):
            far = math.hypot(x - CX, z - cz)
            if far > r + 0.4:
                continue
            rib = x == CX or z == cz or abs(x - CX) == abs(z - cz)
            rim = far > r - 0.6
            if not rim:
                b.set(x, y, z, AIR)                        # the hall looks up into the dome
            else:
                for up in (0, 1):
                    b.set(x, y + up, z, IRIDIUM if rib or up == 0 else GLASS)
            top = int(round(math.sqrt(max(0.0, (r + 0.4) ** 2 - far * far))))
            low = int(round(math.sqrt(max(0.0, (r + 0.4) ** 2 - min(r + 0.4, far + 1.0) ** 2))))
            for up in rng(min(low + 1, top), top):
                b.set(x, y + 2 + up, z, STARSTEEL if x == CX or z == cz else ALLOY)
    b.set(CX, y + 2 + r, cz, GLASS)
    b.set(CX, y + 3 + r, cz, STARSTEEL)
    b.set(CX, y + 4 + r, cz, CRYSTAL)


def flag(b, x, z, faction, high, side="south"):
    """A banner on a plinth."""
    b.box(x, x, 1, high, z, z, lambda x, y, z: STARSTEEL if y == high else FERRO)
    b.set(x, high + 1, z, banner(faction, side))


def fittings_in(b, level):
    """The fittings, which keep their place in every level."""
    b.set(8, 1, 12, REGISTRY)
    b.set(14, 1, 12, BOARD)
    b.set(CX, 1, 12, TERMINAL)
    b.set(8, 1, 14, TABLE)
    if level > 1:
        b.set(CX, 1, 9, WAR_TABLE)


def design(level):
    """One level of the embassy, in plot coordinates."""
    b = B(level)
    x0, z0, x1, z1 = FOOTPRINTS[level]
    room = {1: (7, 15, 11, 15), 2: (4, 18, 7, 15), 3: (2, 20, 3, 15)}[level]
    for x in rng(x0, x1):
        for z in rng(z0, z1):
            inside = room[0] <= x <= room[1] and room[2] <= z <= room[3]
            carpet = abs(x - CX) <= 1 and z >= 13
            b.set(x, 0, z, ALLOY if carpet else (STARSTEEL if (x + z) % 2 else IRIDIUM) if inside else
                  STARSTEEL if z >= 16 and abs(x - CX) <= 7 else FERRO)
    h = {1: 4, 2: 5, 3: 6}[level]
    hall(b, *room, h, {1: 3, 2: 2, 3: 3}[level])
    if level == 2:
        dome(b, 11, 3, h + 2)
    if level == 3:
        dome(b, 9, 5, h + 3)
    portico(b, {1: 4, 2: 4, 3: 6}[level], h)
    b.box(CX, CX, 1, 2, 15, 15, AIR)
    b.set(CX, 3, 15, CRYSTAL)
    fittings_in(b, level)
    if level == 1:
        flag(b, 9, 14, 0, 1)
        flag(b, 13, 14, 1, 1)
    elif level == 2:
        for x, f in ((5, 0), (17, 1), (7, 2), (15, 3)):
            flag(b, x, 8, f, 2)
        for x, f in ((4, 4), (18, 5)):
            flag(b, x, 17, f, 3)
    else:
        for i, x in enumerate((5, 7, 9, 11, 13, 15, 17)):  # all seven, in a row along the back wall
            flag(b, x, 4, i, 2)
        for x in (5, 17):                                  # the columns that carry the dome
            for z in (7, 11):
                b.box(x, x, 1, h, z, z, lambda x, y, z: STARSTEEL if y in (1, h) else IRIDIUM)
                b.box(x, x, h + 1, h + 2, z, z, IRIDIUM)
        for x, f in ((1, 0), (3, 1), (19, 4), (21, 6)):
            flag(b, x, 17, f, 4)
        for x in (4, 18):                                  # benches
            b.box(x, x, 1, 1, 12, 13, ALLOY)
    return b


def check_data():
    """Every faction this mod ships takes something, and nothing else does."""
    folder = os.path.join(RES, "data", OWN, "nerofactions", "factions")
    shipped = tuple(sorted(f[:-5] for f in os.listdir(folder) if f.endswith(".json")))
    return [] if shipped == tuple(sorted(DELIVERIES)) == FACTIONS else ["deliveries: the factions are %r" % (shipped,)]


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one item each. Lights and glass one for
    one; bulk building blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    def tally(cells):
        out = {}
        for s in cells:
            bid = block_id(s)
            if bid == AIR:
                continue
            out[bid] = out.get(bid, 0) + 1
        return out
    counts = tally(states)
    before = tally(lower_states)
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in LIGHTS:
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(b.h):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.%s.%s" % (OWN, bid_of(level)), "category": CATEGORY, "stage": STAGE[level],
           "priority": PRIORITY + level, "max": 1, "level": level}
    if level < 3:
        doc["upgrade_to"] = "%s:%s" % (OWN, bid_of(level + 1))
    doc["unlocks"] = []
    doc["roles"] = list(ROLES)
    doc["capacity"] = dict(CAPACITY)
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def listed(key, rows):
    """A list with one short line for each entry."""
    lines = ['  %s: [' % json.dumps(key)]
    for i, row in enumerate(rows):
        lines.append("    %s%s" % (json.dumps(row), "," if i < len(rows) - 1 else ""))
    lines.append("  ]")
    return "\n".join(lines)


def duty_text():
    """The job the building gives (NeroColonies 1.15.0 and later)."""
    parts = [listed("buildings", ["%s:%s" % (OWN, bid_of(level)) for level in LEVELS]),
             '  "kind": %s' % json.dumps(DUTY["kind"])]
    for key, value in DUTY.items():
        if key == "kind":
            continue
        parts.append(listed(key, value) if isinstance(value, list) else "  %s: %s" % (json.dumps(key), json.dumps(value)))
    return "{\n" + ",\n".join(parts) + "\n}\n"


def morale_text():
    rows = [{"building": "%s:%s" % (OWN, bid_of(level)), "bonus": MORALE_BONUS[level]} for level in LEVELS]
    return "{\n" + listed("buildings", rows) + "\n}\n"


def data_files():
    """Every data file beside the blueprints: path under the mod's NeroColonies folder, then its text."""
    out = {os.path.join(DATA, "duties", BUILDING + ".json"): duty_text()}
    if MORALE_BONUS:
        out[os.path.join(DATA, "morale", BUILDING + ".json")] = morale_text()
    out.update(EXTRA_FILES)
    return out


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")
STEP = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every block is in the way."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; walls
    are thin)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.c.get((fx, 1, fz), AIR) == AIR and b.c.get((fx, 0, fz)) in FLOORS]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.c[(fx, 0, fz)] = FLOOR_LIGHT
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS or nsp == "nerocolonies" and item in SAFE


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != list(ROLES):
        problems.append("roles %r, not %r" % (doc.get("roles"), ROLES))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown %s block or block without an item: %s" % (MOD, b))
            elif b not in SAFE:
                problems.append("%s block %s is not safe for a colony to place" % (MOD, b))
            else:
                for p, v in props_of(s).items():
                    if p not in SAFE[b]:
                        problems.append("%s has no property %s" % (b, p))
                    elif v not in SAFE[b][p]:
                        problems.append("%s: %s=%s is not a value" % (b, p, v))
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies" and b not in SAFE:
            problems.append("unchecked NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no %s material on the bill" % MOD)
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d floor cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fittings(doc):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in FIXTURES)


def fitting_cells(level, doc):
    """Every fitting of a level, in plot cells."""
    x0, z0 = FOOTPRINTS[level][:2]
    return {(x + x0, y, z + z0): s for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def check_chain(docs):
    """The top level fills the plot; each level keeps every fitting of the one below in its place (an upgrade never
    replaces a block entity) and has a higher bill."""
    problems = []
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        here = fitting_cells(level, doc)
        for cell, state in fitting_cells(level - 1, below).items():
            if here.get(cell) != state:
                problems.append("%s: %s at plot cell %r moved or changed" % (bid_of(level), block_id(state), cell))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
        a, b = FOOTPRINTS[level - 1], FOOTPRINTS[level]
        if a[3] != b[3] or a[0] + a[2] != b[0] + b[2]:
            problems.append("%s: not centred on the level below and flush with its south edge" % bid_of(level))
    return problems


def check_morale():
    if not MORALE_BONUS:
        return []
    bonuses = [MORALE_BONUS[level] for level in LEVELS]
    if any(not 1 <= v <= MAX_MORALE_BONUS for v in bonuses) or any(b <= a for a, b in zip(bonuses, bonuses[1:])):
        return ["morale: bonuses %r must rise per level, 1 to %d" % (bonuses, MAX_MORALE_BONUS)]
    return []


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-20s %-8s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-20s %-8s %-9s %-8s %5d %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            fittings(d)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, design(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    extra = data_files()
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + list(extra.items())):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for path in extra:
            os.makedirs(os.path.dirname(path), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + list(extra.items()):
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and %d data files" % (len(docs), len(extra)))
    for path in list(texts) + list(extra):
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.%s.%s" % (OWN, bid_of(level)): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s"
                  % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale() + check_data():
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
