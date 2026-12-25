#!/usr/bin/env python3
"""Generate the art of the territory update: the Guard's body, the Sector Standard and the War Table.

One cube list below drives three things that must agree: ``GuardModel.createBodyLayer()`` (written between the
``gen:begin`` / ``gen:end`` markers), the packed 128x128 UV layout, and one painted sheet per faction. The two blocks'
models, blockstates, textures and loot tables come from here too. Edit this file, never the generated output.

Usage (from anywhere, needs Pillow):
    python tools/gen_territory.py           # write everything
    python tools/gen_territory.py --check   # exit 1 if a file is missing or stale (writes nothing)
"""

import argparse
import io
import json
import sys
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from gen_textures import FACTION_MARKS, motif  # noqa: E402

REPO = Path(__file__).resolve().parent.parent
MAIN = REPO / "common" / "src" / "main"
ASSETS = MAIN / "resources" / "assets" / "nerofactions"
MODEL_JAVA = MAIN / "java/za/co/neroland/nerofactions/client/GuardModel.java"
SHEET = 128
FACTIONS = ["none", *FACTION_MARKS]
NEUTRAL = "#9aa4ae"
AMBER = (255, 186, 62)

# faction: (suit, plate, visor glow); the accent is the faction's own colour.
UNIFORMS = {
    "none": ("#3a3f46", "#7b838c", "#ffb46a"),
    "free_colonists": ("#4b4633", "#8b7a55", "#ffd98a"),
    "miner_union": ("#38332d", "#b18335", "#fff0a0"),
    "nero_corporation": ("#1d2430", "#c9d3de", "#6fd0ff"),
    "salvagers": ("#40332b", "#925c3b", "#a7ff8a"),
    "space_guild": ("#22384d", "#dbe6eb", "#7ff0ff"),
    "terraforming_authority": ("#2b4136", "#9dba9f", "#c4ffb0"),
    "void_cult": ("#231a32", "#503a70", "#e691ff"),
}


class Cube:
    def __init__(self, paint, x, y, z, w, h, d):
        self.paint, self.origin, self.size, self.uv = paint, (x, y, z), (w, h, d), None

    def sheet_size(self):
        w, h, d = self.size
        return 2 * (w + d), d + h


# part: (parent, pivot, rotation or None, cubes). Units are pixels, y down, the face looks toward -z.
PARTS = {
    "head": ("root", (0, 0, 0), None, [
        Cube("helmet", -4, -8, -4, 8, 8, 8),
        Cube("visor", -4, -6, -5, 8, 3, 1),
        Cube("jaw", -3, -2, -5, 6, 2, 1),
        Cube("plate", -5, -6, -2, 1, 4, 4),
        Cube("plate", 4, -6, -2, 1, 4, 4),
    ]),
    "crest_none": ("head", (0, 0, 0), None, [Cube("accent", -1, -9, -3, 2, 1, 6)]),
    "crest_free_colonists": ("head", (0, 0, 0), None, [
        Cube("brim", -7, -8, -7, 14, 1, 14), Cube("crown", -4, -11, -4, 8, 3, 8)]),
    "crest_miner_union": ("head", (0, 0, 0), None, [
        Cube("plate", -1, -10, -5, 2, 2, 10), Cube("lamp", -2, -11, -7, 4, 3, 2),
        Cube("plate", -5, -8, -5, 10, 1, 10)]),
    "crest_nero_corporation": ("head", (0, 0, 0), None, [
        Cube("fin", -6, -12, -1, 1, 8, 5), Cube("fin", 5, -12, -1, 1, 8, 5)]),
    "crest_salvagers": ("head", (0, 0, 0), None, [
        Cube("plate", 4, -14, 1, 1, 9, 1), Cube("dish", 2, -15, 0, 5, 4, 1),
        Cube("lamp", -4, -9, -6, 3, 3, 2)]),
    "crest_space_guild": ("head", (0, 0, 0), None, [
        Cube("fin", -1, -12, -3, 2, 4, 9), Cube("lamp", -1, -10, -5, 2, 2, 2)]),
    "crest_terraforming_authority": ("head", (0, 0, 0), None, [
        Cube("filter", -5, -3, -7, 3, 3, 3), Cube("filter", 2, -3, -7, 3, 3, 3),
        Cube("stem", -1, -11, -1, 1, 3, 1), Cube("leaf", -4, -12, -2, 4, 1, 3), Cube("leaf", 0, -13, -1, 3, 1, 3)]),
    "crest_void_cult": ("head", (0, 0, 0), None, [
        Cube("horn", -6, -13, -1, 2, 7, 2), Cube("horn", 4, -13, -1, 2, 7, 2),
        Cube("halo", -6, -13, 4, 12, 12, 1)]),
    "body": ("root", (0, 0, 0), None, [
        Cube("suit", -4, 0, -2, 8, 12, 4),
        Cube("chest", -4, 1, -3, 8, 5, 1),
        Cube("belt", -5, 9, -3, 10, 2, 6),
        Cube("pack", -3, 1, 2, 6, 8, 3),
    ]),
    "tabard": ("body", (0, 6, -3), None, [Cube("tabard", -4, 0, -1, 9, 10, 1)]),
    "right_arm": ("root", (-6, 2, 0), None, [
        Cube("sleeve", -2, -2, -2, 4, 12, 4), Cube("pauldron", -4, -4, -3, 6, 4, 6), Cube("cuff", -3, 5, -3, 5, 3, 6)]),
    "left_arm": ("root", (6, 2, 0), None, [
        Cube("sleeve", -2, -2, -2, 4, 12, 4), Cube("pauldron", -2, -4, -3, 6, 4, 6), Cube("cuff", -2, 5, -3, 5, 3, 6)]),
    "rifle": ("right_arm", (0, 9, 0), None, [
        Cube("gun", -1, -7, -4, 2, 14, 3), Cube("barrel", 0, 7, -4, 1, 6, 1), Cube("cell", -2, -2, -3, 4, 4, 2)]),
    "maul": ("right_arm", (0, 9, 0), None, [
        Cube("barrel", -1, -1, -14, 1, 1, 18), Cube("hammer", -3, -4, -18, 5, 7, 4)]),
    "right_leg": ("root", (-2, 12, 0), None, [
        Cube("trouser", -2, 0, -2, 4, 12, 4), Cube("plate", -2, 3, -3, 4, 3, 1), Cube("boot", -2, 9, -3, 4, 3, 1)]),
    "left_leg": ("root", (2, 12, 0), None, [
        Cube("trouser", -2, 0, -2, 4, 12, 4), Cube("plate", -2, 3, -3, 4, 3, 1), Cube("boot", -2, 9, -3, 4, 3, 1)]),
}


def pack():
    """Shelf-packs every cube's unfolded net; identical nets with the same paint share one place."""
    nets = {}
    for _, _, _, cubes in PARTS.values():
        for cube in cubes:
            nets.setdefault((cube.paint, cube.size), []).append(cube)
    x = y = shelf = 0
    for (_, _), cubes in sorted(nets.items(), key=lambda e: (-e[1][0].sheet_size()[1], -e[1][0].sheet_size()[0], e[0])):
        w, h = cubes[0].sheet_size()
        if x + w > SHEET:
            x, y, shelf = 0, y + shelf, 0
        if y + h > SHEET:
            raise SystemExit("the Guard sheet is full")
        for cube in cubes:
            cube.uv = (x, y)
        x, shelf = x + w, max(shelf, h)
    return [cubes[0] for cubes in nets.values()]


def rgb(colour):
    return ImageColor.getrgb(colour) if isinstance(colour, str) else colour


def mix(one, other, amount):
    one, other = rgb(one), rgb(other)
    return tuple(round(a + (b - a) * amount) for a, b in zip(one, other))


def lit(colour, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in rgb(colour))


def grain(x, y, salt=0):
    """A fixed, cheap speckle in 0..1."""
    value = (x * 374761393 + y * 668265263 + salt * 1274126177) & 0xFFFFFFFF
    value = ((value ^ (value >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((value ^ (value >> 16)) & 255) / 255


def panel(w, h, colour, light=1.0, salt=0, worn=0.10, bevel=True):
    face = Image.new("RGBA", (max(1, w), max(1, h)))
    for y in range(h):
        for x in range(w):
            shade = light * (1 - worn / 2 + worn * grain(x, y, salt)) * (1.05 - 0.14 * y / max(1, h))
            if bevel and w > 2 and h > 2:
                if y == 0 or x == 0:
                    shade *= 1.16
                elif y == h - 1 or x == w - 1:
                    shade *= 0.74
            face.putpixel((x, y), (*lit(colour, shade), 255))
    return face


FACE_LIGHT = {"top": 1.12, "bottom": 0.6, "right": 0.9, "front": 1.0, "left": 0.9, "back": 0.86}


def faces(cube):
    w, h, d = cube.size
    u, v = cube.uv
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def glow(w, h, colour):
    face = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            edge = min(x, w - 1 - x, y, h - 1 - y)
            face.putpixel((x, y), (*(mix(colour, "#ffffff", 0.45) if edge > 0 or min(w, h) < 3
                                     else lit(colour, 0.72)), 255))
    return face


def paint_face(cube, side, w, h, look):
    """One face of one cube: its material, then the details that make it read."""
    suit, plate, visor, accent, rows = look
    light, paint = FACE_LIGHT[side], cube.paint
    draw = None
    if paint in ("suit", "sleeve", "trouser"):
        face = panel(w, h, suit, light, salt=len(side), worn=0.22, bevel=False)
        draw = ImageDraw.Draw(face)
        if side in ("right", "left") and paint == "trouser":
            draw.line((w // 2, 0, w // 2, h - 1), fill=lit(accent, 0.72 * light))
        if side in ("front", "back") and h > 8:
            for y in (4, 8):
                draw.line((0, y, w - 1, y), fill=lit(suit, 0.7 * light))
        if paint == "sleeve" and side == "bottom":
            face = panel(w, h, lit(suit, 0.6), 1, bevel=False)
        if paint == "sleeve" and h == 12:
            ImageDraw.Draw(face).rectangle((0, 10, w - 1, 11), fill=lit(suit, 0.55 * light))
        if paint == "trouser" and h == 12:
            ImageDraw.Draw(face).rectangle((0, 9, w - 1, 11), fill=lit("#26282c", light * 1.2))
        return face
    if paint == "helmet":
        face = panel(w, h, plate, light, salt=3)
        draw = ImageDraw.Draw(face)
        if side == "front":
            draw.rectangle((1, 2, 6, 5), fill=lit(suit, 0.55))
            draw.rectangle((1, 6, 6, 7), fill=lit(suit, 0.85))
        elif side in ("right", "left", "back"):
            draw.line((0, 6, w - 1, 6), fill=lit(accent, light))
            draw.line((0, 7, w - 1, 7), fill=lit(suit, 0.9 * light))
        elif side == "top":
            draw.rectangle((3, 0, 4, 7), fill=lit(accent, 1.05))
        return face
    if paint == "visor":
        return glow(w, h, visor) if side == "front" else panel(w, h, suit, light, bevel=False)
    if paint == "lamp":
        return glow(w, h, visor) if side == "front" else panel(w, h, lit(plate, 0.6), light)
    if paint in ("jaw", "filter"):
        face = panel(w, h, lit(suit, 1.45), light)
        if side == "front":
            draw = ImageDraw.Draw(face)
            for x in range(1, w - 1, 2):
                draw.line((x, 0, x, h - 1), fill=lit(suit, 0.45))
            if paint == "filter":
                draw.point((1, 1), fill=rgb(visor))
        return face
    if paint in ("accent", "fin"):
        face = panel(w, h, accent, light, salt=5)
        if paint == "fin" and side in ("right", "left"):
            ImageDraw.Draw(face).line((0, h - 2, w - 1, h - 2), fill=lit(plate, light))
        return face
    if paint == "brim":
        face = panel(w, h, "#7a5f38", light, salt=9, worn=0.24)
        if side == "top":
            ImageDraw.Draw(face).rectangle((2, 2, w - 3, h - 3), outline=lit("#7a5f38", 0.8))
        return face
    if paint == "crown":
        face = panel(w, h, "#876a40", light, salt=9, worn=0.24)
        if side not in ("top", "bottom"):
            ImageDraw.Draw(face).line((0, h - 1, w - 1, h - 1), fill=lit(accent, light))
        return face
    if paint == "dish":
        face = panel(w, h, "#5d6467", light)
        if side == "front":
            ImageDraw.Draw(face).rectangle((1, 1, w - 2, h - 2), fill=lit(visor, 0.55), outline=lit("#a8b2b4", 1))
            face.putpixel((w // 2, h // 2), (*rgb(visor), 255))
        return face
    if paint == "stem":
        return panel(w, h, "#5d8b45", light, bevel=False)
    if paint == "leaf":
        return panel(w, h, "#79c05a", light, salt=2, worn=0.3)
    if paint == "horn":
        face = panel(w, h, "#19131f", light, bevel=False)
        if side not in ("top", "bottom"):
            ImageDraw.Draw(face).rectangle((0, 0, w - 1, 1), fill=lit(visor, 0.95))
        return face
    if paint == "halo":
        face = Image.new("RGBA", (w, h))
        if side in ("front", "back"):
            draw = ImageDraw.Draw(face)
            draw.ellipse((0, 0, w - 1, h - 1), outline=rgb(visor))
            draw.ellipse((1, 1, w - 2, h - 2), outline=lit(accent, 0.75))
        return face
    if paint == "chest":
        face = panel(w, h, plate, light, salt=4)
        if side == "front":
            draw = ImageDraw.Draw(face)
            draw.line((w // 2, 1, w // 2, h - 2), fill=lit(plate, 0.62))
            draw.rectangle((1, 1, 2, 1), fill=rgb(visor))
            draw.rectangle((w - 3, 3, w - 2, 3), fill=rgb(accent))
        return face
    if paint == "belt":
        face = panel(w, h, "#2c2620", light, bevel=False)
        if side == "front":
            draw = ImageDraw.Draw(face)
            draw.rectangle((4, 0, 5, 1), fill=lit(accent, 1.15))
            draw.point((1, 1), fill=lit(plate, 1))
            draw.point((w - 2, 1), fill=lit(plate, 1))
        return face
    if paint == "pack":
        face = panel(w, h, lit(plate, 0.72), light, salt=6)
        if side == "back":
            draw = ImageDraw.Draw(face)
            draw.rectangle((1, 1, w - 2, 3), fill=lit(suit, 0.7))
            draw.line((1, 2, w - 2, 2), fill=rgb(visor))
            draw.rectangle((2, 5, w - 3, 6), fill=rgb(accent))
        return face
    if paint == "tabard":
        face = panel(w, h, lit(accent, 0.62), light, salt=7, worn=0.16, bevel=False)
        if side in ("front", "back"):
            draw = ImageDraw.Draw(face)
            draw.rectangle((0, 0, w - 1, h - 1), outline=lit(accent, 0.95 * light))
            if side == "front" and rows:
                mark = motif(rows, (*mix(accent, "#ffffff", 0.62), 255))
                face.alpha_composite(mark, (0, 0))
        return face
    if paint == "pauldron":
        face = panel(w, h, plate, light, salt=8)
        if side in ("right", "left", "front", "back"):
            ImageDraw.Draw(face).line((0, h - 1, w - 1, h - 1), fill=lit(accent, light))
        elif side == "top":
            ImageDraw.Draw(face).rectangle((2, 2, w - 3, h - 3), fill=lit(accent, 0.9))
        return face
    if paint in ("gun", "hammer"):
        face = panel(w, h, "#3b4148", light, salt=10)
        draw = ImageDraw.Draw(face)
        if paint == "gun" and side in ("right", "left"):
            draw.line((1, 2, 1, h - 3), fill=lit(accent, 0.95))
        if paint == "hammer":
            if side in ("front", "back"):
                draw.rectangle((1, 1, w - 2, h - 2), fill=lit(plate, light))
            else:
                draw.line((0, h // 2, w - 1, h // 2), fill=rgb(visor))
        return face
    if paint == "barrel":
        return panel(w, h, "#565f68", light, salt=11, bevel=False)
    if paint == "cell":
        return glow(w, h, visor) if side in ("right", "left") else panel(w, h, "#2a2f35", light)
    if paint == "cuff":
        face = panel(w, h, lit(plate, 0.85), light, salt=12)
        return face
    return panel(w, h, plate if paint == "plate" else lit("#33363b", 1.2), light, salt=1)


def guard_sheet(faction, nets):
    suit, plate, visor = UNIFORMS[faction]
    accent, rows = FACTION_MARKS.get(faction, (NEUTRAL, None))
    sheet = Image.new("RGBA", (SHEET, SHEET))
    for cube in nets:
        for side, (x, y, w, h) in faces(cube).items():
            if w and h:
                sheet.paste(paint_face(cube, side, w, h, (suit, plate, visor, accent, rows)), (x, y))
    return sheet


def java_layer():
    names = {"root": "root"}
    lines = ["    static LayerDefinition createBodyLayer() {", "        MeshDefinition mesh = new MeshDefinition();",
             "        PartDefinition root = mesh.getRoot();"]
    parents = {parent for parent, *_ in PARTS.values()}
    for name, (parent, pivot, _, cubes) in PARTS.items():
        var = "".join(p.capitalize() if i else p for i, p in enumerate(name.split("_")))
        names[name] = var
        prefix = f"PartDefinition {var} = " if name in parents else ""
        lines.append(f'        {prefix}{names[parent]}.addOrReplaceChild("{name}", CubeListBuilder.create()')
        for cube in cubes:
            box = ", ".join(f"{n}F" for n in (*cube.origin, *cube.size))
            lines.append(f"                .texOffs({cube.uv[0]}, {cube.uv[1]}).addBox({box})")
        lines[-1] += ","
        lines.append("                PartPose.offset(" + ", ".join(f"{n}F" for n in pivot) + "));")
    lines += [f"        return LayerDefinition.create(mesh, {SHEET}, {SHEET});", "    }"]
    return "\n".join(lines) + "\n"


# --- Blocks -------------------------------------------------------------------------------------

def accent_of(faction):
    return rgb(FACTION_MARKS.get(faction, (NEUTRAL,))[0])


def banner(faction, contested):
    """Cloth for the 11x16 face of the standard: columns 0..10."""
    accent = accent_of(faction)
    cloth = panel(16, 16, lit(accent, 0.6), 1, salt=21, worn=0.14, bevel=False)
    draw = ImageDraw.Draw(cloth)
    draw.rectangle((0, 0, 10, 15), outline=lit(accent, 1.0))
    draw.rectangle((1, 0, 9, 1), fill=lit(accent, 0.8))
    if faction != "none":
        cloth.alpha_composite(motif(FACTION_MARKS[faction][1], (*mix(accent, "#ffffff", 0.66), 255)), (1, 3))
    else:
        draw.line((3, 7, 7, 7), fill=lit(accent, 1.2))
    if contested:
        for x in range(0, 11):
            for y in range(13, 16):
                cloth.putpixel((x, y), (*(AMBER if (x + y) % 4 < 2 else (38, 32, 26)), 255))
    # The hem is cut into two tails.
    for x, y in ((5, 15), (4, 15), (6, 15), (5, 14)):
        cloth.putpixel((x, y), (0, 0, 0, 0))
    return cloth


def lamp(colour):
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x % 4, 3 - x % 4, y % 4, 3 - y % 4)
            image.putpixel((x, y), (*(mix(colour, "#ffffff", 0.6) if edge else mix(colour, "#ffffff", 0.12)), 255))
    return image


def lamp_flash(colour):
    image = Image.new("RGBA", (16, 32))
    image.paste(lamp(colour), (0, 0))
    image.paste(lamp(AMBER), (0, 16))
    return image


def metal(base="#4a535c", bands=False):
    image = panel(16, 16, base, 1, salt=31, worn=0.12)
    if bands:
        draw = ImageDraw.Draw(image)
        for y in (3, 11):
            draw.line((0, y, 15, y), fill=lit(base, 1.45))
            draw.line((0, y + 1, 15, y + 1), fill=lit(base, 0.6))
    return image


def table_top():
    image = panel(16, 16, "#2c353e", 1, salt=41)
    draw = ImageDraw.Draw(image)
    draw.rectangle((1, 1, 14, 14), fill="#0d1c26", outline="#5d7481")
    for i in range(3, 14, 3):
        draw.line((2, i, 13, i), fill="#1f5667")
        draw.line((i, 2, i, 13), fill="#1f5667")
    draw.rectangle((7, 7, 8, 8), fill="#8ff2ff")
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        draw.point((x, y), fill="#52d9f2")
    return image


def table_side():
    image = panel(16, 16, "#39444e", 1, salt=42)
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 4, 15, 6), fill="#26303a")
    draw.line((0, 4, 15, 4), fill="#6f8492")
    draw.line((2, 5, 13, 5), fill="#52d9f2")
    draw.line((0, 6, 15, 6), fill="#161d24")
    for x in (3, 12):
        draw.point((x, 5), fill="#ffba3e")
    draw.rectangle((4, 9, 11, 13), fill="#2a333c", outline="#52606c")
    draw.line((6, 11, 9, 11), fill="#8ff2ff")
    return image


def textures():
    nets = pack()
    for faction in FACTIONS:
        yield f"entity/outpost/{faction}_guard", guard_sheet(faction, nets)
        yield f"block/sector_standard/{faction}", banner(faction, False)
        yield f"block/sector_standard/{faction}_contested", banner(faction, True)
        yield f"block/sector_standard/{faction}_lamp", lamp(accent_of(faction))
        yield f"block/sector_standard/{faction}_lamp_contested", lamp_flash(accent_of(faction))
    yield "block/sector_standard/pole", metal("#5a646e", bands=True)
    yield "block/sector_standard/base", metal("#39424b")
    yield "block/war_table_top", table_top()
    yield "block/war_table_side", table_side()
    yield "block/war_table_base", metal("#2c353e")


def box(lo, hi, texture, uv=None, only=None, **extra):
    sides = {}
    for side in only or ("north", "south", "east", "west", "up", "down"):
        face = {"texture": texture if isinstance(texture, str) else texture.get(side, texture["side"])}
        if uv:
            face["uv"] = uv
        sides[side] = face
    return {"from": lo, "to": hi, **extra, "faces": sides}


def standard_model():
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {"particle": "#base", "pole": "nerofactions:block/sector_standard/pole",
                     "base": "nerofactions:block/sector_standard/base"},
        "elements": [
            box([3, 0, 3], [13, 2, 13], "#base", [3, 3, 13, 13]),
            box([5, 2, 5], [11, 4, 11], "#base", [5, 5, 11, 11]),
            box([7, 4, 7], [9, 28, 9], "#pole", [0, 0, 2, 16]),
            box([1, 26, 7], [15, 27.5, 9], "#pole", [0, 2, 14, 4]),
            box([6, 28, 6], [10, 31, 10], "#lamp", [0, 0, 4, 4], light_emission=15),
            box([5.5, 31, 5.5], [10.5, 32, 10.5], "#base", [5, 5, 10, 10]),
            {"from": [2.5, 10, 6.5], "to": [13.5, 26, 6.7], "faces": {
                "north": {"uv": [0, 0, 11, 16], "texture": "#cloth"},
                "south": {"uv": [11, 0, 0, 16], "texture": "#cloth"}}},
        ],
        "display": {
            "gui": {"rotation": [30, 45, 0], "translation": [0, -4, 0], "scale": [0.44, 0.44, 0.44]},
            "ground": {"translation": [0, 1, 0], "scale": [0.25, 0.25, 0.25]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, -4, 0], "scale": [0.45, 0.45, 0.45]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -2, 0], "scale": [0.3, 0.3, 0.3]},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, -2, 0], "scale": [0.3, 0.3, 0.3]},
        },
    }


def table_model():
    base, side = "#base", "#side"
    return {
        "parent": "minecraft:block/block",
        "textures": {"particle": "#side", "top": "nerofactions:block/war_table_top",
                     "side": "nerofactions:block/war_table_side", "base": "nerofactions:block/war_table_base"},
        "elements": [
            box([2, 0, 2], [14, 2, 14], base, [2, 2, 14, 14]),
            box([4, 2, 4], [12, 9, 12], side, [4, 8, 12, 15], only=("north", "south", "east", "west")),
            box([0, 9, 0], [16, 12, 16], {"side": side, "up": "#top", "down": base}),
            *(box([x, 12, z], [x + 2, 13, z + 2], base, [6, 6, 8, 8]) for x in (0, 14) for z in (0, 14)),
        ],
    }


def table_faces(model):
    """The slab's sides show the lit band of the side texture."""
    for side in ("north", "south", "east", "west"):
        model["elements"][2]["faces"][side]["uv"] = [0, 4, 16, 7]
    return model


def loot(block, modern):
    entry = {"type": "minecraft:item", "name": f"nerofactions:{block}"}
    if modern:
        pool = {"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}
        return {"type": "minecraft:block", "pools": [pool], "random_sequence": f"nerofactions:blocks/{block}"}
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry],
                                                 "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


def jsons():
    yield ASSETS / "models/block/sector_standard.json", standard_model()
    variants = {}
    for faction in FACTIONS:
        for contested in (False, True):
            name = faction + ("_contested" if contested else "")
            where = "nerofactions:block/sector_standard/"
            yield ASSETS / f"models/block/sector_standard/{name}.json", {
                "parent": "nerofactions:block/sector_standard",
                "textures": {"cloth": where + name,
                             "lamp": where + faction + ("_lamp_contested" if contested else "_lamp")}}
            for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                variant = {"model": where + name}
                if turn:
                    variant["y"] = turn
                variants[f"contested={str(contested).lower()},facing={facing},holder={faction}"] = variant
        yield (ASSETS / f"textures/block/sector_standard/{faction}_lamp_contested.png.mcmeta",
               {"animation": {"frametime": 10}})
    yield ASSETS / "blockstates/sector_standard.json", {"variants": variants}
    yield ASSETS / "models/item/sector_standard.json", {"parent": "nerofactions:block/sector_standard/space_guild"}
    yield ASSETS / "models/block/war_table.json", table_faces(table_model())
    yield ASSETS / "blockstates/war_table.json", {"variants": {"": {"model": "nerofactions:block/war_table"}}}
    yield ASSETS / "models/item/war_table.json", {"parent": "nerofactions:block/war_table"}
    for block in ("sector_standard", "war_table"):
        yield ASSETS / f"items/{block}.json", {"model": {"type": "minecraft:model",
                                                         "model": f"nerofactions:item/{block}"}}
        yield MAIN / f"resources/data/nerofactions/loot_table/blocks/{block}.json", loot(block, False)
        yield MAIN / f"resources-26.3/data/nerofactions/loot_table/blocks/{block}.json", loot(block, True)


def same_image(path, image):
    if not path.is_file():
        return False
    with Image.open(path) as old:
        return old.size == image.size and old.convert("RGBA").tobytes() == image.convert("RGBA").tobytes()


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true")
    check = parser.parse_args().check
    stale = []

    def put(path, data, same):
        if same:
            return
        stale.append(path)
        if not check:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)

    for name, image in textures():
        path = ASSETS / f"textures/{name}.png"
        out = io.BytesIO()
        image.save(out, "PNG")
        put(path, out.getvalue(), same_image(path, image))
    for path, value in jsons():
        data = (json.dumps(value, indent=2) + "\n").encode()
        put(path, data, path.is_file() and path.read_bytes().replace(b"\r\n", b"\n") == data)
    source = MODEL_JAVA.read_text(encoding="utf-8").replace("\r\n", "\n")
    head, rest = source.split("    // gen:begin", 1)
    marker, rest = rest.split("\n", 1)
    _, tail = rest.split("    // gen:end", 1)
    updated = f"{head}    // gen:begin{marker}\n{java_layer()}    // gen:end{tail}"
    put(MODEL_JAVA, updated.encode(), updated == source)

    for path in stale:
        print(("stale: " if check else "wrote ") + str(path.relative_to(REPO)))
    if check and stale:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
