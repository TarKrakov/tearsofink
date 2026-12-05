"""Generate the editable Sretenie project and export its Java geometry/animations.

Run from any directory. --export keeps manual Blockbench edits and extracts
the embedded atlas and Java classes. --check validates the committed export.
"""
import argparse
import base64
import io
import json
import math
from pathlib import Path
import uuid

from PIL import Image, ImageChops

from art import BONES, CUBES, DENSITY, SIZE, atlas, icon, pack, uv_layout
from motion import CLIPS

REPO = Path(__file__).resolve().parents[2]
BLOCKBENCH = REPO / "blockbench"
CLIENT = REPO / "src/client/java/com/tarkrakov/tearsofink/client/entity"
ASSETS = REPO / "src/main/resources/assets/tears-of-ink"
ITEMS = tuple(f"howling_shard_{n}" for n in range(1, 6)) + ("howling_amulet",)


def uid(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "tearsofink/sretenie/" + name))


def png(image):
    buffer = io.BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    return buffer.getvalue()


def structured(data):
    return (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()


def make_source():
    positions = pack()
    elements = []
    groups = []
    for cube in CUBES:
        elements.append({
            "name": cube.name, "uuid": uid("cube/" + cube.name), "type": "cube", "export": True,
            "box_uv": True, "autouv": 0, "from": cube.minimum, "to": cube.maximum,
            "origin": cube.origin, "rotation": cube.rotation, "uv_offset": positions[cube.name],
            "faces": {name: {"uv": uv, "texture": 0}
                      for name, uv in uv_layout(cube, *positions[cube.name]).items()},
        })
    for name, (_, pivot) in BONES.items():
        groups.append({"name": name, "uuid": uid("bone/" + name), "origin": pivot,
                       "rotation": [0,0,0], "export": True, "visibility": True, "children": [], "isOpen": True})

    def tree(name):
        return {"uuid": uid("bone/" + name), "isOpen": True,
                "children": [uid("cube/" + c.name) for c in CUBES if c.bone == name]
                + [tree(bone) for bone, (parent, _) in BONES.items() if parent == name]}

    animations = []
    for clip in CLIPS:
        animators = {}
        for track, keys in clip.tracks.items():
            name, _, channel = track.partition(".")
            channel = channel or "rotation"
            animator = animators.setdefault(uid("bone/" + name), {"name": name, "type": "bone", "keyframes": []})
            for tick, values in keys:
                animator["keyframes"].append({
                    "channel": channel, "time": tick/20, "interpolation": "linear",
                    "data_points": [dict(zip("xyz", map(str, values)))],
                    "uuid": uid(f"{clip.name}/{name}/{channel}/{tick}"), "color": -1,
                })
        animations.append({"uuid": uid("clip/" + clip.name), "name": clip.name, "length": clip.duration/20,
                           "loop": "loop" if clip.loop else "once", "override": False,
                           "snapping": 20, "animators": animators})
    return {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": "sretenie", "model_identifier": "sretenie", "modded_entity_version": "1.21 Mojang",
        "modded_entity_flip_y": True, "visible_box": [4, 5, 0],
        "resolution": {"width": SIZE, "height": SIZE},
        "elements": elements, "groups": groups, "outliner": [tree("body")],
        "textures": [{"name": "sretenie_texture.png", "uuid": uid("texture"), "id": "0", "visible": True,
                      "mode": "bitmap", "internal": True, "width": SIZE*DENSITY, "height": SIZE*DENSITY,
                      "uv_width": SIZE, "uv_height": SIZE,
                      "source": "data:image/png;base64," + base64.b64encode(png(atlas(positions))).decode()}],
        "animations": animations,
    }


def f(value):
    return f"{float(value):.6f}".rstrip("0").rstrip(".") + "f"


def vec(values):
    return ", ".join(map(f, values))


def part_pose(origin, parent, rotation):
    x,y,z = (component-base for component,base in zip(origin,parent))
    degrees = (-rotation[0], -rotation[1], rotation[2])
    return f"PartPose.offsetAndRotation({vec((-x,-y,z))}, {vec(map(math.radians,degrees))})"


def geometry(source):
    elements = {el["uuid"]: el for el in source["elements"]}
    groups = {g["uuid"]: g for g in source["groups"]}
    lines = []
    seen = set()

    def walk(children, parent, pivot):
        for entry in children:
            if isinstance(entry, str):
                el = elements[entry]
                assert entry not in seen and el.get("box_uv") and not el.get("mirror_uv")
                seen.add(entry)
                name = el["name"].replace(" ", "_")
                origin, rotation = el["origin"], el.get("rotation", [0,0,0])
                begin,end = el["from"], el["to"]
                dimensions = [b-a for a,b in zip(begin,end)]
                x, y = origin[0]-end[0], origin[1]-end[1]
                z = begin[2]-origin[2]
                u,v = el["uv_offset"]
                lines.append(f'        {parent}.addOrReplaceChild("{name}", CubeListBuilder.create().texOffs({u}, {v})')
                lines.append(f'                .addBox({vec((x,y,z))}, {vec(dimensions)}),')
                lines.append(f'                {part_pose(origin,pivot,rotation)});')
            else:
                g = groups[entry["uuid"]]
                name, origin = g["name"], g["origin"]
                assert entry["uuid"] not in seen and name.isidentifier()
                seen.add(entry["uuid"])
                java_name = "bone_" + name
                lines.append(f'        PartDefinition {java_name} = {parent}.addOrReplaceChild("{name}",')
                lines.append(f'                CubeListBuilder.create(), {part_pose(origin,pivot,g.get("rotation",[0,0,0]))});')
                walk(entry["children"], java_name, origin)
    walk(source["outliner"], "mesh.getRoot()", (0,24,0))
    assert seen == elements.keys() | groups.keys()
    width,height = source["resolution"]["width"], source["resolution"]["height"]
    return """package com.tarkrakov.tearsofink.client.entity;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated from blockbench/sretenie.bbmodel by tools/sretenie/build_art.py. */
final class SretenieGeometry {
    static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
""" + "\n".join(lines) + f"""
        return LayerDefinition.create(mesh, {width}, {height});
    }}
}}
"""


def animations(source):
    header = """package com.tarkrakov.tearsofink.client.entity;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/** Generated from blockbench/sretenie.bbmodel by tools/sretenie/build_art.py. */
final class SretenieAnimations {
"""
    fields = []
    methods = []
    names = {g["uuid"]: g["name"] for g in source["groups"]}
    for clip in source["animations"]:
        name = clip["name"]
        assert name.isidentifier() and clip["length"] > 0
        fields.append(f"    static final AnimationDefinition {name.upper()} = {name}();")
        loop = ".looping()" if clip["loop"] == "loop" else ""
        lines = [f"    private static AnimationDefinition {name}() {{",
                 f"        return AnimationDefinition.Builder.withLength({f(clip['length'])}){loop}"]
        for uuid_, animator in clip["animators"].items():
            bone = names[uuid_]
            for channel, helper in (("position", "posVec"), ("rotation", "degreeVec")):
                keys = [k for k in animator["keyframes"] if k["channel"] == channel]
                if not keys:
                    continue
                lines.append(f'                .addAnimation("{bone}", new AnimationChannel(AnimationChannel.Targets.{channel.upper()},')
                for i,key in enumerate(keys):
                    time = key["time"]
                    assert 0 <= time <= clip["length"] and (i == 0 or time > keys[i-1]["time"])
                    assert key["interpolation"] in {"linear","catmullrom"} and len(key["data_points"]) == 1
                    transform = key["data_points"][0]
                    x,y,z = (float(transform[axis]) for axis in "xyz")
                    assert all(math.isfinite(n) for n in (x,y,z))
                    mapped = (-x,-y,z) if channel == "rotation" else (-x,y,z)
                    end = ")))" if i == len(keys)-1 else "),"
                    lines.append(f"                        new Keyframe({f(time)}, KeyframeAnimations.{helper}({vec(mapped)}),"
                                 f" AnimationChannel.Interpolations.{key['interpolation'].upper()}{end}")
        lines.extend(["                .build();", "    }"])
        methods.append("\n".join(lines))
    return header + "\n".join(fields) + "\n\n" + "\n\n".join(methods) + "\n}\n"


def validate(source, texture):
    width,height = source["resolution"]["width"], source["resolution"]["height"]
    assert texture.mode == "RGBA" and texture.size == (DENSITY*width,DENSITY*height)
    occupancy = Image.new("L", texture.size)
    for el in source["elements"]:
        assert all(end > start for start,end in zip(el["from"],el["to"]))
        assert set(el["faces"]) == {"north","east","south","west","up","down"}
        for face in el["faces"].values():
            assert face["texture"] == 0
            x0,y0,x1,y1 = face["uv"]
            left,right = sorted((x0,x1))
            top,bottom = sorted((y0,y1))
            assert 0 <= left < right <= width and 0 <= top < bottom <= height
            area = tuple(DENSITY*k for k in (left,top,right,bottom))
            assert not occupancy.crop(area).getbbox()
            occupancy.paste(255, area)
    assert not ImageChops.difference(texture.getchannel("A"), occupancy).getbbox()
    assert len({clip["name"] for clip in source["animations"]}) == len(CLIPS)
    assert set(clip["name"] for clip in source["animations"]) == {clip.name for clip in CLIPS}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--export", action="store_true")
    mode.add_argument("--check", action="store_true")
    args = parser.parse_args()
    project = BLOCKBENCH / "sretenie.bbmodel"
    source = json.loads(project.read_bytes()) if args.export or args.check else make_source()
    texture_bytes = base64.b64decode(source["textures"][0]["source"].partition(",")[2])
    with Image.open(io.BytesIO(texture_bytes)) as texture:
        validate(source, texture)
    arts = {BLOCKBENCH / "sretenie_texture.png": texture_bytes,
            ASSETS / "textures/entity/sretenie.png": texture_bytes,
            CLIENT / "SretenieGeometry.java": geometry(source).encode(),
            CLIENT / "SretenieAnimations.java": animations(source).encode()}
    if not args.export:
        arts |= {ASSETS / f"textures/item/{name}.png": png(icon(i)) for i,name in enumerate(ITEMS)}
    if not args.export and not args.check:
        arts[project] = structured(source)
    for path, data in arts.items():
        if args.check:
            assert path.read_bytes() == data, path
        else:
            path.write_bytes(data)
    print(f"{len(source['elements'])} cuboids, {len(source['groups'])} bones, {len(source['animations'])} clips")


if __name__ == "__main__":
    main()
