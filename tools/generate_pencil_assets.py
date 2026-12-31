"""Regenerate the pencil runtime mesh and nine face textures from the source files.

Inputs:
  model_source/pencil_mob.bbmodel
  model_source/emotions_reference.png

Run from the project root with Pillow installed:
  python tools/generate_pencil_assets.py
"""

import base64
import io
import json
from pathlib import Path

from PIL import Image

PROJECT = Path(__file__).resolve().parents[1]
SOURCE_DIR = PROJECT / "model_source"
BBMODEL_PATH = SOURCE_DIR / "pencil_mob.bbmodel"
EMOTIONS_PATH = SOURCE_DIR / "emotions_reference.png"

bb = json.loads(BBMODEL_PATH.read_text(encoding="utf-8"))
texture_data = bb["textures"][0]["source"].split(",", 1)[1]
base_texture = Image.open(io.BytesIO(base64.b64decode(texture_data))).convert("RGBA")
reference = Image.open(EMOTIONS_PATH).convert("RGBA")

# The supplied reference has five expression tiles on row one and four on row two.
columns = [(0, 190), (200, 390), (400, 590), (600, 790), (800, 990)]
expression_tiles = [reference.crop((left, 0, right, 325)) for left, right in columns]
expression_tiles += [reference.crop((left, 340, right, 665)) for left, right in columns[:4]]

texture_dir = PROJECT / "src/main/resources/assets/butchermod/textures/entity"
texture_dir.mkdir(parents=True, exist_ok=True)

for index, tile in enumerate(expression_tiles):
    # The head UV island is 20x34 pixels at (1, 1) in the 512x512 atlas.
    face = tile.resize((20, 34), Image.Resampling.NEAREST).transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    variant = base_texture.copy()
    variant.paste(face, (1, 1))
    variant.save(texture_dir / f"penang_mood_{index}.png", optimize=True)

base_texture.save(texture_dir / "penang.png", optimize=True)
base_texture.save(texture_dir / "small_penang.png", optimize=True)

# Mesh vertices in a Blockbench mesh are already local to their outliner group.
# Only the group pivots need converting to Minecraft's model coordinate convention.
elements = {element["uuid"]: element for element in bb["elements"]}
node_specs = []


def walk(group, parent_name=None, parent_origin=(0.0, 0.0, 0.0)):
    name = group["name"]
    origin = group.get("origin", [0.0, 0.0, 0.0])
    if parent_name is None:
        this_parent = "root"
        pivot = [0.0, 0.0, 0.0]
    else:
        this_parent = parent_name
        # Blockbench's front face is already on local -Z, matching the
        # standard Minecraft entity-model forward side. Preserve X/Z so
        # right and left limbs do not get mirrored. Only invert Y because
        # model-part coordinates increase downward.
        pivot = [
            origin[0] - parent_origin[0],
            parent_origin[1] - origin[1],
            origin[2] - parent_origin[2],
        ]

    rotation = group.get("rotation", [0.0, 0.0, 0.0])
    node = {
        "name": name,
        "parent": this_parent,
        "pivot": pivot,
        "rotation": [float(value) for value in rotation],
        "meshes": [],
    }
    node_specs.append(node)

    for child in group.get("children", []):
        if isinstance(child, str):
            element = elements[child]
            vertices = element.get("vertices", {})
            faces = []
            for face in element.get("faces", {}).values():
                if face.get("texture") is None:
                    continue
                corners = []
                for vertex_key in face["vertices"]:
                    x, y, z = vertices[vertex_key]
                    u, v = face["uv"][vertex_key]
                    corners.append([x, -y, z, u, v])
                if len(corners) >= 3:
                    faces.append(corners)
            node["meshes"].append({"name": element["name"], "faces": faces})
        else:
            walk(child, name, origin)


walk(bb["outliner"][0])

runtime_mesh = {
    "texture_width": bb["resolution"]["width"],
    "texture_height": bb["resolution"]["height"],
    "root_offset_y": 24,
    "nodes": node_specs,
}
model_dir = PROJECT / "src/main/resources/assets/butchermod/models/entity"
model_dir.mkdir(parents=True, exist_ok=True)
(model_dir / "pencil_mesh.json").write_text(
    json.dumps(runtime_mesh, separators=(",", ":")), encoding="utf-8"
)
(model_dir / "pencil_mob.bbmodel").write_bytes(BBMODEL_PATH.read_bytes())

node_count = len(node_specs)
mesh_count = sum(len(node["meshes"]) for node in node_specs)
face_count = sum(len(mesh["faces"]) for node in node_specs for mesh in node["meshes"])
print(f"Generated pencil mesh: {node_count} nodes, {mesh_count} meshes, {face_count} faces")
print("Generated nine 512x512 mood textures.")
