"""Makes the copycat door models from Create's own door models. Run from the
project root.

Create's train door (sliding) and andesite door (folding) models are taken as
they are, with every texture swapped for create:block/copycat_base, so the
copycat retexturing paints the copied block over them. Their windows are part
of the face texture, so the two big faces are cut along the window edges:
the window pieces keep Create's door texture, with the same UVs, and the
rest is copycat. The sliding door's top and bottom faces show chosen rows of
the copied block's top and bottom textures, and its sides chosen columns of
its front, see FACE_PIECES. Nothing else about the models changes.

Create's models are read from its jar in the Gradle cache, for the
create_version in gradle.properties.
"""
import glob
import json
import os
import re
import zipfile

OUT = "src/main/resources/assets/create_train_parts/models/block"
COPYCAT = "create:block/copycat_base"

# Which Create door each copycat door copies, and its models.
DOORS = {
    "copycat_door": ("train_door", ["block_bottom", "block_top"]),
    "copycat_folding_door": ("andesite_door", ["block_bottom", "block_top", "fold_left", "fold_right"]),
}

# The windows in Create's door textures, glass and rim, as [u1, v1, u2, v2]
# in pixels with u2 and v2 one past the last pixel.
WINDOWS = {
    "create:block/train_door_top": [[6, 6, 10, 7], [5, 7, 11, 16]],
    "create:block/train_door_bottom": [[5, 0, 11, 2], [6, 2, 10, 3]],
    "create:block/andesite_door_top": [[2, 2, 7, 15], [9, 2, 14, 15]],
    "create:block/andesite_door_bottom": [],
}

# Faces of the door models that show chosen pixels of the copied block, by
# their own UVs. Per Create model and face: which of the copied block's
# textures, and the face's pieces as (x from, x to, uv, rotation). All of
# these faces run across the door's thickness, x 0 to 3; the front is the
# east face, x 3.
#
# Top and bottom: Create maps these as a 16 by 3 strip turned a quarter, its
# first row at x 3. Rows 0 and 1 show the copied top (or bottom) rows 0 and 1,
# row 2 its row 15.
#
# Left and right sides, as seen from the front: the north face (left) and the
# south face (right), their columns counted left to right as seen from
# outside. They show the copied front, row for row. Left: column 0 shows its
# column 0, columns 1 and 2 its columns 14 and 15. Right: columns 0 and 1
# show its columns 0 and 1, column 2 its column 15.
#
# The folding door's leaves are each half the door, modelled at z 0 to 8:
# their ends show their half of those columns, the left leaf the half at
# z 0 to 8 of the closed door, and their sides, inner edges too, the same as
# the closed door's.
SIDES = {
    "north": ("front", [(2, 3, [0, 0, 1, 16], 0), (0, 2, [14, 0, 16, 16], 0)]),
    "south": ("front", [(0, 2, [0, 0, 2, 16], 0), (2, 3, [15, 0, 16, 16], 0)]),
}


# Columns of the big faces, between the windows, that show another column of
# the copied block's front (east face) or back (west face), as Create's door
# texture numbers them, left to right seen from outside.
FACE_COLUMNS = {
    "andesite_door": {7: 14, 8: 1},
}


def ends(side, u1, u2, z1=0, z2=16, columns=None):
    """
    A top or bottom face over columns u1 to u2, lying at z1 to z2: rows 0 and
    1 at x 1 to 3, row 2 at x 0 to 1. Columns in `columns` show another column.
    Turned a quarter, the top's columns run along z, the bottom's against it.
    """
    columns = columns or {}
    cuts = sorted({u1, u2} | {c for col in columns for c in (col, col + 1) if u1 < c < u2})
    pieces = []
    for a, b in zip(cuts, cuts[1:]):
        za = z1 + (a - u1) * (z2 - z1) / (u2 - u1)
        zb = z1 + (b - u1) * (z2 - z1) / (u2 - u1)
        if side == "down":
            za, zb = z1 + z2 - zb, z1 + z2 - za
        ca, cb = (columns[a], columns[a] + 1) if a in columns else (a, b)
        pieces += [(1, 3, [ca, 0, cb, 2], 90, (za, zb)), (0, 1, [ca, 15, cb, 16], 90, (za, zb))]
    return {side: (side, pieces)}


DOOR = {**ends("up", 0, 16), **ends("down", 0, 16), **SIDES}
FOLDING = DOOR
FACE_PIECES = {
    ("train_door", "block_top"): DOOR,
    ("train_door", "block_bottom"): DOOR,
    ("andesite_door", "block_top"): FOLDING,
    ("andesite_door", "block_bottom"): FOLDING,
    # each leaf takes the closed door's columns where it lies when closed
    ("andesite_door", "fold_left"): {**ends("up", 0, 8, 0, 8), **ends("down", 8, 16, 0, 8), **SIDES},
    ("andesite_door", "fold_right"): {**ends("up", 8, 16, 0, 8), **ends("down", 0, 8, 0, 8), **SIDES},
}

# Copycat textures that make the retexturing take the copied block's top or
# bottom texture, by the quad's own UVs, see CopycatTextures.
EDGE_TEXTURES = {
    "up": "create_train_parts:block/copycat_base_up",
    "down": "create_train_parts:block/copycat_base_down",
    "front": "create_train_parts:block/copycat_base_front",
    "back": "create_train_parts:block/copycat_base_back",
}


def inside(a, b, c, d, rect):
    u1, v1, u2, v2 = rect
    return u1 <= a and b <= u2 and v1 <= c and d <= v2


def create_jar():
    version = re.search(r"^create_version\s*=\s*(\S+)", open("gradle.properties").read(), re.M).group(1)
    pattern = os.path.expanduser(
        f"~/.gradle/caches/modules-2/files-2.1/com.simibubi.create/create-1.21.1/{version}/*/create-1.21.1-{version}-slim.jar")
    jars = glob.glob(pattern)
    if not jars:
        raise SystemExit("Create jar not found, run a Gradle build first: " + pattern)
    return zipfile.ZipFile(jars[0])


def split_face(element, side, face, windows, columns):
    """
    One of the big faces cut into pieces along the window edges, each a flat
    element on that face with the part of Create's UVs it covers.
    """
    if face.get("rotation", 0) != 0:
        raise SystemExit("rotated door face, not handled")
    (x1, y1, z1), (x2, y2, z2) = element["from"], element["to"]
    u1, v1, u2, v2 = face["uv"]
    x = x2 if side == "east" else x1

    def to_z(u):
        s = (u - u1) / (u2 - u1)
        return z2 - s * (z2 - z1) if side == "east" else z1 + s * (z2 - z1)

    def to_y(v):
        return y2 - (v - v1) / (v2 - v1) * (y2 - y1)

    lo_u, hi_u, lo_v, hi_v = min(u1, u2), max(u1, u2), min(v1, v2), max(v1, v2)
    us, vs = {lo_u, hi_u}, {lo_v, hi_v}
    for wu1, wv1, wu2, wv2 in windows:
        us.update(u for u in (wu1, wu2) if lo_u < u < hi_u)
        vs.update(v for v in (wv1, wv2) if lo_v < v < hi_v)
    us.update(u for col in columns for u in (col, col + 1) if lo_u < u < hi_u)
    us, vs = sorted(us), sorted(vs)

    pieces = []
    for a, b in zip(us, us[1:]):
        for c, d in zip(vs, vs[1:]):
            window = any(inside(a, b, c, d, w) for w in windows)
            # keep the direction Create's UVs run in
            uv = [a if u1 <= u2 else b, c if v1 <= v2 else d, b if u1 <= u2 else a, d if v1 <= v2 else c]
            za, zb = sorted((to_z(a), to_z(b)))
            ya, yb = sorted((to_y(c), to_y(d)))
            texture = face["texture"] + "_window" if window else face["texture"]
            if not window and b - a == 1 and a in columns:
                # the column runs the same way as Create's UVs
                u = columns[a]
                uv = [u, uv[1], u + 1, uv[3]] if u1 <= u2 else [u + 1, uv[1], u, uv[3]]
                texture = "#edge_" + ("front" if side == "east" else "back")
            piece_face = dict(face, uv=uv, texture=texture)
            pieces.append({"from": [x, ya, za], "to": [x, yb, zb], "faces": {side: piece_face}})
    return pieces


def face_pieces(element, side, which, pieces):
    """One face of an element as flat pieces across its thickness, taking a chosen texture of the copied block."""
    (x1, y1, z1), (x2, y2, z2) = element["from"], element["to"]
    result = []
    for xa, xb, uv, rotation, *span in pieces:
        start, end = [xa, y1, z1], [xb, y2, z2]
        if span:
            start[2], end[2] = span[0]
        if side in ("up", "down"):
            start[1] = end[1] = y2 if side == "up" else y1
        else:
            start[2] = end[2] = z2 if side == "south" else z1
        result.append({"from": start, "to": end, "faces": {side: {
            "uv": uv, "rotation": rotation, "texture": "#edge_" + which}}})
    return result


def convert(model, replaced=None, columns=None):
    replaced = replaced or {}
    columns = columns or {}
    textures = model["textures"]
    elements = []
    for element in model["elements"]:
        faces = element["faces"]
        kept = {k: v for k, v in faces.items() if k not in ("east", "west")}
        for side, (which, pieces) in replaced.items():
            if side in kept:
                elements += face_pieces(element, side, which, pieces)
                del kept[side]
        if kept:
            elements.append(dict(element, faces=kept))
        for side in ("east", "west"):
            if side in faces:
                texture = textures[faces[side]["texture"].lstrip("#")]
                elements += split_face(element, side, faces[side], WINDOWS[texture], columns)

    new_textures = {key: COPYCAT for key in textures}
    for key, texture in textures.items():
        if WINDOWS.get(texture):
            new_textures[key + "_window"] = texture

    for which, _ in replaced.values():
        new_textures["edge_" + which] = EDGE_TEXTURES[which]
    if columns:
        for which in ("front", "back"):
            new_textures["edge_" + which] = EDGE_TEXTURES[which]
    result = dict(model, textures=new_textures, elements=elements)
    result.pop("credit", None)
    result["render_type"] = "minecraft:cutout_mipped"
    return result


jar = create_jar()
for name, (source, models) in DOORS.items():
    folder = os.path.join(OUT, name)
    os.makedirs(folder, exist_ok=True)
    for old in glob.glob(os.path.join(folder, "*.json")):
        os.remove(old)
    for model_name in models:
        model = json.loads(jar.read(f"assets/create/models/block/{source}/{model_name}.json"))
        outputs = {model_name: model}
        if model_name.startswith("fold_"):
            outputs = {}
            # A leaf spans both halves of the door. Its top and bottom are
            # drawn apart as well, so a copied door gives each the matching half.
            for half, top in (("top", True), ("bottom", False)):
                outputs[f"{model_name}_{half}"] = dict(model, elements=[
                    e for e in model["elements"] if (e["from"][1] >= 16) == top])
        for output_name, output in outputs.items():
            with open(os.path.join(folder, output_name + ".json"), "w", newline="\n") as f:
                json.dump(convert(output, FACE_PIECES.get((source, model_name)), FACE_COLUMNS.get(source)), f, indent=2)
                f.write("\n")
    print(name, "from", source, models)
