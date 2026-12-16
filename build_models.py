"""
Generates the train step / train slide block models.

Sources, per folder (step_models, step_models_train, slide_models, slide_models_train):
  - the static models (north/east/south/west/steps/slide), used by blockstates and items as they are
  - parts/<part>.json: one Blockbench model per animated part, facing north and connected on neither side
  - variants.json: per part, the faces to keep lined up with the world as the part turns ("uvlock"),
    "overrides": faces of particular variants that are drawn differently from what the rules give,
    and "copycat_sides": faces that, on a copycat, take the copied block's texture from another side
    than the one they point to, as {"<element index>": {"<face>": "<side>"}}, modelled facing north

Every part has a variant per facing (north/east/south/west) and connected state (none/left/right/both),
made from its base model by these rules:
  - connected on the left, elements ending at x = 15 reach to 16, and the side wall at x = 15..16 goes;
    on the right the same at x = 0..1. UVs stretch with the element, so the texture stays in place.
  - turned to a facing, the "uvlock" faces take the texture from where they end up in the world.
  - then the overrides apply. Keys are "<facing>_<state>", with "*" for any facing or any state
    ("east_right", "*_left", "south_*"); the most specific one wins. Each maps element indices (in the
    base model) to faces, which replace the generated face whole. A texture is "#key" of the base
    model's textures, or a texture path.

Per block this writes:
  - the static models, retextured for the material
  - one merged model per animated part in `partial/<part>.json`

Each merged model contains every facing/connected-state/CT-face variant of that part.
Every face carries a `tintindex` encoding which variant it belongs to:

    tintindex = FACING * 100 + CONNECTED_STATE * 10 + CT_FACE

FACING and CT_FACE use Direction.get3DDataValue(), CONNECTED_STATE the ConnectedState ordinal.
CTPartialModels (Java) splits the baked quads back up by this code at runtime.
"""
import copy
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "src" / "main" / "resources" / "assets" / "create_train_parts" / "models" / "block"
OUTPUT = ROOT / "src" / "generated" / "resources" / "assets" / "create_train_parts" / "models" / "block"

BASE_TEXTURE = "create:block/andesite_casing"

MATERIALS = {
    "andesite": "create:block/andesite_casing",
    "brass": "create:block/brass_casing",
    "copper": "create:block/copper_casing",
    "train": "create:block/railway_casing",
    # Copycat parts draw the copycat base, and CopycatTextures swaps in the copied block
    "copycat": "create:block/copycat_base",
}

# Must match Direction.get3DDataValue()
DIRECTIONS = {"down": 0, "up": 1, "north": 2, "south": 3, "west": 4, "east": 5}
# Must match TrainStepBlock/TrainSlideBlock.ConnectedState ordinals
CONNECTED_STATES = {"none": 0, "right": 1, "left": 2, "both": 3}
FACINGS = ["north", "east", "south", "west"]
STATES = ["none", "left", "right", "both"]
# Quarter turns clockwise, seen from above, from north
TURNS = {"north": 0, "east": 1, "south": 2, "west": 3}


# Must match CTPartialModels.COPIED_SIDE_STEP
COPIED_SIDE_STEP = 1000


def variant_code(facing, state, ct_face):
    return DIRECTIONS[facing] * 100 + CONNECTED_STATES[state] * 10 + DIRECTIONS[ct_face]


# ---- making the variants


def face_rect(face, start, end):
    """The face's rectangle in its own (s, t) coordinates, as vanilla lays out default UVs."""
    x0, y0, z0 = start
    x1, y1, z1 = end
    return {
        "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
        "south": (x0, 16 - y1, x1, 16 - y0),
        "west": (z0, 16 - y1, z1, 16 - y0),
        "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0),
        "up": (x0, z0, x1, z1),
        "down": (x0, 16 - z1, x1, 16 - z0),
    }[face]


def uv_corners(uv):
    u0, v0, u1, v1 = uv
    return [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]


def uv_at(face, a, b):
    """The texture point drawn at (a, b) across the face, 0..1 each way, with the face's rotation."""
    turns = face.get("rotation", 0) // 90
    corners = uv_corners(face["uv"])
    c0, c1, c3 = corners[turns % 4], corners[(turns + 1) % 4], corners[(turns + 3) % 4]
    return (c0[0] + a * (c3[0] - c0[0]) + b * (c1[0] - c0[0]),
            c0[1] + a * (c3[1] - c0[1]) + b * (c1[1] - c0[1]))


def stretch_uv(face, old, new):
    """The face's UV once its rectangle goes from `old` to `new`, keeping the texture where it was."""
    s0, t0, s1, t1 = old
    n0, m0, n1, m1 = new
    if s1 == s0 or t1 == t0:
        return face
    first = uv_at(face, (n0 - s0) / (s1 - s0), (m0 - t0) / (t1 - t0))
    last = uv_at(face, (n1 - s0) / (s1 - s0), (m1 - t0) / (t1 - t0))
    turns = face.get("rotation", 0) // 90 % 4
    # the first corner draws uv corner `turns`, the last one the corner opposite it
    if turns == 0:
        uv = [first[0], first[1], last[0], last[1]]
    elif turns == 1:
        uv = [first[0], last[1], last[0], first[1]]
    elif turns == 2:
        uv = [last[0], last[1], first[0], first[1]]
    else:
        uv = [last[0], first[1], first[0], last[1]]
    face = dict(face)
    face["uv"] = [round(value, 4) for value in uv]
    return face


def side_wall(element, state):
    """Whether the element is the side wall that a connection on that side takes away."""
    start, end = element["from"], element["to"]
    return ((state in ("left", "both") and start[0] == 15 and end[0] == 16)
            or (state in ("right", "both") and start[0] == 0 and end[0] == 1))


def widen(element, state):
    """Stretches the element to the side(s) it is connected on."""
    start, end = list(element["from"]), list(element["to"])
    new_start, new_end = list(start), list(end)
    if state in ("left", "both") and end[0] == 15:
        new_end[0] = 16
    if state in ("right", "both") and start[0] == 1:
        new_start[0] = 0
    if (new_start, new_end) == (start, end):
        return element
    element = copy.deepcopy(element)
    for name, face in element["faces"].items():
        element["faces"][name] = stretch_uv(face, face_rect(name, start, end), face_rect(name, new_start, new_end))
    element["from"], element["to"] = new_start, new_end
    return element


def lock_uv(element, facing, faces):
    """Gives the listed top and bottom faces the texture from where they end up once turned to `facing`."""
    turns = TURNS[facing]
    if turns == 0:
        return element
    element = copy.deepcopy(element)
    for name in faces:
        if name not in element["faces"]:
            continue
        face = dict(element["faces"][name])
        x0, _, z0 = element["from"]
        x1, _, z1 = element["to"]
        corners = [(x0, z0), (x1, z1)]
        for _ in range(turns):
            corners = [(16 - z, x) for x, z in corners]
        wx0, wx1 = sorted(c[0] for c in corners)
        wz0, wz1 = sorted(c[1] for c in corners)
        # keep the base model's offset between the face and its UV
        s0, t0, _, _ = face_rect(name, element["from"], element["to"])
        u0, v0, u1, v1 = face["uv"]
        du, dv = min(u0, u1) - s0, min(v0, v1) - t0
        if name == "up":
            rect = (wx0, wz0, wx1, wz1)
        else:
            rect = (wx0, 16 - wz1, wx1, 16 - wz0)
        face["uv"] = [rect[0] + du, rect[1] + dv, rect[2] + du, rect[3] + dv]
        rotation = (face.get("rotation", 0) + ((4 - turns) * 90 if name == "up" else turns * 90)) % 360
        if rotation:
            face["rotation"] = rotation
        else:
            face.pop("rotation", None)
        element["faces"][name] = face
    return element


def override_for(overrides, facing, state, index):
    """The faces overridden for one element of one variant: the most specific key wins, face by face."""
    faces = {}
    for key in ("*_*", f"*_{state}", f"{facing}_*", f"{facing}_{state}"):
        faces.update(overrides.get(key, {}).get(str(index), {}))
    return faces


def variant_elements(base, spec, facing, state):
    """
    The elements of one variant, made from the base model, each with its index in the base model.
    Faces keep their texture references; overrides may also give texture paths.
    """
    result = []
    for index, element in enumerate(base.get("elements", [])):
        if side_wall(element, state):
            continue
        element = lock_uv(widen(element, state), facing, spec.get("uvlock", []))
        overridden = override_for(spec.get("overrides", {}), facing, state, index)
        if overridden:
            element = copy.deepcopy(element)
            element["faces"].update(copy.deepcopy(overridden))
        result.append((index, element))
    return result


# ---- connected texture buckets


def pick(faces, *names):
    return {name: faces[name] for name in names if name in faces}


def step_bucket(part, is_train, element, bucket, is_bottom2):
    """Faces of `element` that use the connected texture of `bucket` (model-local face)."""
    faces = element.get("faces", {})

    if part == "steps":
        if is_bottom2:
            if bucket == "north":
                return pick(faces, "north", "up")
            if bucket == "up":
                return {}
        elif element.get("name") == "Flat":
            if bucket == "down":
                return pick(faces, "north", "down")
            if bucket == "north":
                return {}
        return pick(faces, bucket)

    if bucket not in faces:
        return {}

    if part == "slide":
        if bucket == "north":
            if is_train:
                return pick(faces, "north", "up", "south", "east", "west")
            return pick(faces, "north", "up", "south")
        if bucket in ("up", "south") or (is_train and bucket in ("east", "west")):
            return {}
    elif part == "pivot":
        if bucket == "up":
            return pick(faces, "up", "south")
        if bucket == "south":
            return {}
    elif part == "flap":
        if bucket == "north":
            return pick(faces, "north", "up")
        if bucket == "up":
            return {}

    return pick(faces, bucket)


def slide_bucket(part, is_train, element, bucket, is_bottom2):
    faces = element.get("faces", {})
    if part in ("bottom", "centre", "top"):
        if bucket == "north":
            return pick(faces, "north", "south", "up")
        if bucket in ("south", "up"):
            return {}
    return pick(faces, bucket)


def bottom2_indices(model):
    indices = set()
    for group in model.get("groups", []):
        if not (isinstance(group, dict) and group.get("name") == "stairs"):
            continue
        for child in group.get("children", []):
            if not (isinstance(child, dict) and child.get("name") == "Bottom"):
                continue
            for child2 in child.get("children", []):
                if isinstance(child2, dict) and child2.get("name") == "Bottom2":
                    indices.update(i for i in child2.get("children", []) if isinstance(i, int))
    return indices


# ---- writing


def retexture(textures, material_texture):
    return {key: (material_texture if value == BASE_TEXTURE else value) for key, value in textures.items()}


def texture_path(textures, reference):
    """The texture a face reference stands for: a "#key" of the model's textures, or a path."""
    if not reference.startswith("#"):
        return reference
    seen = set()
    key = reference[1:]
    while key in textures and key not in seen:
        seen.add(key)
        value = textures[key]
        if not value.startswith("#"):
            return value
        key = value[1:]
    return None


def write_json(path, data):
    with open(path, "w") as file:
        json.dump(data, file, separators=(",", ":"))


def clean_element(element, faces):
    cleaned = {"from": element["from"], "to": element["to"], "faces": faces}
    if "rotation" in element:
        cleaned["rotation"] = element["rotation"]
    if element.get("shade") is False:
        cleaned["shade"] = False
    return cleaned


class MergedModel:
    def __init__(self, particle):
        self.particle = particle
        self.texture_keys = {}
        self.elements = []

    def texture_key(self, texture_path):
        if texture_path not in self.texture_keys:
            self.texture_keys[texture_path] = str(len(self.texture_keys))
        return "#" + self.texture_keys[texture_path]

    def add(self, elements, textures, facing, state, bucket_fn, part, is_train, bottom2, material_texture,
            copied_sides):
        for index, element in elements:
            tagged = []
            for bucket in DIRECTIONS:
                faces = bucket_fn(part, is_train, element, bucket, index in bottom2)
                for face_name, face in faces.items():
                    face = dict(face)
                    path = texture_path(textures, face.get("texture", ""))
                    # Unresolved refs (e.g. Blockbench "#missing") are kept so they still resolve to missingno.
                    if path is not None:
                        face["texture"] = self.texture_key(material_texture if path == BASE_TEXTURE else path)
                    face["tintindex"] = variant_code(facing, state, bucket)
                    copied = copied_sides.get(str(index), {}).get(face_name)
                    if copied is not None:
                        # read back by CTPartialModels.copiedSide
                        face["tintindex"] += COPIED_SIDE_STEP * (DIRECTIONS[copied] + 1)
                    tagged.append((face_name, face))

            # A face direction can only occur once per element, so overflow goes into a copy.
            copies = []
            for face_name, face in tagged:
                target = next((c for c in copies if face_name not in c), None)
                if target is None:
                    target = {}
                    copies.append(target)
                target[face_name] = face
            self.elements.extend(clean_element(element, faces) for faces in copies)

    def to_json(self):
        textures = {key: path for path, key in self.texture_keys.items()}
        textures["particle"] = self.particle
        return {"render_type": "minecraft:cutout_mipped", "textures": textures, "elements": self.elements}


def load_parts(source_folder):
    """The base model and variant settings of every part in a source folder."""
    with open(source_folder / "variants.json") as file:
        specs = json.load(file)
    parts = {}
    for base_file in sorted((source_folder / "parts").glob("*.json")):
        with open(base_file) as file:
            parts[base_file.stem] = (json.load(file), specs.get(base_file.stem, {}))
    return parts


def build(block_name, source_folder, material_texture, bucket_fn, is_train, copycat):
    target = OUTPUT / block_name
    if target.exists():
        shutil.rmtree(target)
    (target / "partial").mkdir(parents=True)

    count = 0
    for source_file in sorted(source_folder.glob("*.json")):
        if source_file.name == "variants.json":
            continue
        with open(source_file) as file:
            model = json.load(file)
        model["textures"] = retexture(model.get("textures", {}), material_texture)
        model.pop("credit", None)
        model.pop("groups", None)
        write_json(target / source_file.name, model)
        count += 1

    for part, (base, spec) in load_parts(source_folder).items():
        merged = MergedModel(material_texture)
        bottom2 = bottom2_indices(base) if part == "steps" else set()
        copied_sides = spec.get("copycat_sides", {}) if copycat else {}
        for facing in FACINGS:
            for state in STATES:
                merged.add(variant_elements(base, spec, facing, state), base.get("textures", {}), facing, state,
                           bucket_fn, part, is_train, bottom2, material_texture, copied_sides)
        write_json(target / "partial" / f"{part}.json", merged.to_json())
        count += 1

    print(f"Generated {block_name}: {count} files")


def main():
    for material, texture in MATERIALS.items():
        is_train = material == "train"
        copycat = material == "copycat"
        build(f"train_step_{material}", SOURCE / ("step_models_train" if is_train else "step_models"),
              texture, step_bucket, is_train, copycat)
        build(f"train_slide_{material}", SOURCE / ("slide_models_train" if is_train else "slide_models"),
              texture, slide_bucket, is_train, copycat)


if __name__ == "__main__":
    main()
