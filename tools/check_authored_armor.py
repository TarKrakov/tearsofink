#!/usr/bin/env python3
"""Verify authored armor BB texture links, slot groups and 3D item previews.
Does not change artist resources or require external Python dependencies.
"""
import json
import re
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/tears-of-ink"
MODELS = {
    "pale_heavy_armor": (
        "pale_closed_helmet", "pale_cuirass", "pale_plate_leggings", "pale_sabatons"),
    "pale_medium_armor": (
        "pale_chain_hood", "pale_brigandine", "pale_reinforced_leggings", "pale_leather_boots"),
    "pale_light_armor": (
        "pale_headband", "pale_quilted_jacket", "pale_pants", "pale_shoes"),
    "blood_light_armor": (
        "blood_veil", "blood_robe", "blood_skirt", "blood_sandals"),
    "blood_medium_armor": (
        "blood_reinforced_mask", "blood_padded_mantle", "blood_reinforced_skirt", "blood_caligae"),
    "blood_heavy_armor": (
        "blood_closed_helmet", "blood_chainmail", "blood_plate_kilt", "blood_armored_boots"),
    "spire_hunter_armor": ("spire_hunter_helmet", "spire_hunter_chestplate", "spire_hunter_leggings", "spire_hunter_boots"),
    "blood_hunter_armor": ("blood_hunter_helmet", "blood_hunter_chestplate", "blood_hunter_leggings", "blood_hunter_boots"),
    "ink_hunter_armor": ("ink_hunter_helmet", "ink_hunter_chestplate", "ink_hunter_leggings", "ink_hunter_boots"),
}
SLOT_GROUPS = {
    "helmet": "head",
    "chestplate": "body",
    "chestplate_right_arm": "right_arm",
    "chestplate_left_arm": "left_arm",
    "leggings_waist": "body",
    "leggings_right": "right_leg",
    "leggings_left": "left_leg",
    "boot_right": "right_leg",
    "boot_left": "left_leg",
}
BONES = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"}
SLOT_TYPE = {
    "helmet": "head", "chestplate": "chest",
    "chestplate_right_arm": "chest", "chestplate_left_arm": "chest",
    "leggings_waist": "legs", "leggings_right": "legs", "leggings_left": "legs",
    "boot_right": "feet", "boot_left": "feet",
}


def validate(model_name, ids):
    model_path = ROOT / "blockbench" / f"{model_name}.bbmodel"
    model = json.loads(model_path.read_text(encoding="utf-8"))
    textures = model["textures"]
    assert len(textures) == 1, f"{model_name}: expected one texture"
    tex = textures[0]
    filename = tex["name"]
    assert re.fullmatch(r"[a-z0-9_.-]+\.png", filename), (model_name, filename)
    hunter = model_name.endswith("_hunter_armor")
    png_path = ASSETS / ("textures/entity/hunter" if hunter else "textures/armor") / filename
    if hunter:
        import base64
        assert base64.b64decode(tex["source"].split(",", 1)[1]) == png_path.read_bytes(), model_name
        original = json.loads((ROOT / "blockbench/hunter_model.bbmodel").read_text(encoding="utf-8"))
        old_cubes = {c["uuid"]: c for c in original["elements"]}
        # Faction geometry is canonical: all six gear groups share the same suffix.
        suffix = {"spire_hunter_armor": 1, "blood_hunter_armor": 2, "ink_hunter_armor": 3}[model_name]
        original_groups = {g["uuid"]: g for g in original["groups"]}
        faction_by_bone = {
            original_groups[bone["uuid"]]["name"]: {
                child for variant in bone["children"]
                if isinstance(variant, dict)
                and original_groups[variant["uuid"]]["name"].endswith(f"_{suffix}")
                for child in variant["children"]
            } for bone in original["outliner"]
        }
        gear_ids = set().union(*faction_by_bone.values())
        assert filename == model_name.removesuffix("_hunter_armor") + ".png"
        assert len(faction_by_bone) == 6 and all(faction_by_bone.values()), model_name
        selected = set()
        for cube in model["elements"]:
            uuid = cube["uuid"]
            assert uuid in gear_ids and uuid not in selected, (model_name, uuid)
            selected.add(uuid)
            old = old_cubes[uuid]
            for key in ("from", "to", "origin", "rotation", "inflate", "uv_offset"):
                assert cube.get(key) == old.get(key), (model_name, uuid, key)
            assert {k: {a: b for a, b in face.items() if a != "texture"}
                    for k, face in cube["faces"].items()} == old["faces"], (model_name, uuid, "UV")
        assert selected == gear_ids, (model_name, "missing faction gear")
        # No base NPC body cubes, duplicated geometry or painted replacements.
        expected = {"spire_hunter_armor": [36,16,4,8], "blood_hunter_armor": [24,26,6,6], "ink_hunter_armor": [15,23,6,6]}[model_name]
    assert png_path.is_file(), f"{model_name}: missing PNG {png_path}"
    png = png_path.read_bytes()
    assert png[:16] == b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR", (model_name, "bad PNG")
    width, height = struct.unpack(">II", png[16:24])
    assert width == tex["width"] and height == tex["height"], (model_name, "PNG dimensions")
    resolution = model["resolution"]
    u = tex.get("uv_width", resolution["width"])
    v = tex.get("uv_height", resolution["height"])
    groups = {x["uuid"]: x for x in model["groups"]}
    cubes = {x["uuid"]: x for x in model["elements"]}
    counts = {"head": 0, "chest": 0, "legs": 0, "feet": 0}
    walked = set()

    def walk(nodes, bone=None, slot=None):
        for node in nodes:
            if isinstance(node, str):
                assert node in cubes, (model_name, "unknown cube", node)
                if slot is None:
                    continue  # Mannequin/reference geometry
                cube = cubes[node]
                if cube.get("export", True) is False:
                    continue
                assert cube.get("type", "cube") == "cube", (model_name, "unsupported element")
                assert bone == SLOT_GROUPS[slot], (model_name, "wrong bone", slot)
                if hunter:
                    assert node in faction_by_bone[bone] and node not in walked, (model_name, bone, node)
                    walked.add(node)
                counts[SLOT_TYPE[slot]] += 1
                for face in cube.get("faces", {}).values():
                    if face.get("enabled", True) is False or face.get("texture") is None:
                        continue
                    assert face["texture"] == 0, (model_name, "texture index")
                    u0, v0, u1, v1 = face["uv"]
                    # Hunter box UVs include intentional negative offsets from the NPC source;
                    # checked for exact equality above, never clamp or redraw them here.
                    if not hunter:
                        assert 0 <= min(u0, u1) and max(u0, u1) <= u, (model_name, "UV U range")
                        assert 0 <= min(v0, v1) and max(v0, v1) <= v, (model_name, "UV V range")
            else:
                group = groups[node["uuid"]]
                name = group["name"]
                if group.get("export", True) is False:
                    continue
                next_bone = name if name in BONES else bone
                next_slot = None if name in BONES else name if name in SLOT_GROUPS else slot
                walk(node["children"], next_bone, next_slot)

    walk(model["outliner"])
    assert all(counts.values()), (model_name, "missing slot geometry", counts)
    if hunter:
        assert walked == gear_ids, (model_name, "missing bound faction gear")
        assert list(counts.values()) == expected, (model_name, counts, expected)
        source_bones = {original_groups[b["uuid"]]["name"]: original_groups[b["uuid"]]
                        for b in original["outliner"]}
        for branch in model["outliner"]:
            bone = groups[branch["uuid"]]
            assert bone["origin"] == source_bones[bone["name"]]["origin"], (model_name, "pivot", bone["name"])
    for item_id in ids:
        json_path = ASSETS / "models/item" / f"{item_id}.json"
        item = json.loads(json_path.read_text(encoding="utf-8"))
        assert item["parent"] == "tears-of-ink:item/authored_armor_preview", (item_id, "item preview")
    print(f"{model_name}: OK — {filename}, {width}x{height}, slots {counts}")


if __name__ == "__main__":
    for model, items in MODELS.items():
        validate(model, items)
    print("Authored armor models and textures OK")
