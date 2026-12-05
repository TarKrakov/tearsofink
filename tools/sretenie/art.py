"""Original model, pixel atlas and inventory art for Sretenie."""
from dataclasses import dataclass
import math
import random

import numpy as np
from PIL import Image, ImageDraw


SIZE = 256
DENSITY = 2
BONES = {
    # Blockbench coordinates: Y up, face towards -Z.
    "body": (None, (0, 0, 0)),
    "hips": ("body", (0, 23, 1)),
    "torso": ("hips", (0, 29, 1)),
    "hood": ("torso", (-1, 49, -2)),
    "jaw": ("hood", (-1, 53, -8)),
    "captive": ("torso", (5, 37, -8)),
    "sleeve_right": ("torso", (-12, 45, 0)),
    "forearm_right": ("sleeve_right", (-13, 30, -1)),
    "palm": ("forearm_right", (-14, 20, -3)),
    "fingers": ("palm", (-14, 16, -4)),
    "thumb": ("palm", (-11, 19, -5)),
    "sleeve_left": ("torso", (12, 46, 1)),
    "forearm_left": ("sleeve_left", (14, 32, 0)),
    "hem_left": ("hips", (8, 24, 1)),
    "hem_right": ("hips", (-8, 23, 0)),
    "train": ("hips", (0, 25, 7)),
    "thigh_right": ("hips", (-5, 23, 0)),
    "shin_right": ("thigh_right", (-5, 12, 0)),
    "thigh_left": ("hips", (5, 23, 1)),
    "shin_left": ("thigh_left", (5, 12, 1)),
}


@dataclass
class Cube:
    bone: str
    name: str
    minimum: tuple
    size: tuple
    material: str
    rotation: tuple = (0, 0, 0)
    pivot: tuple | None = None

    @property
    def maximum(self):
        return tuple(start + length for start, length in zip(self.minimum, self.size))

    @property
    def origin(self):
        return self.pivot or tuple(start + length / 2 for start, length in zip(self.minimum, self.size))


CUBES = [
    Cube("hips", "bound pelvis", (-10, 19, -6), (20, 10, 14), "cloth"),
    Cube("torso", "gathered mantle", (-12, 30, -7), (24, 20, 16), "cloth", (4, 0, -3)),
    Cube("torso", "spine under cloth", (-9, 33, 6), (18, 19, 7), "back", (-12, 0, -8)),
    Cube("torso", "overlapping lapel", (-12, 26, -10), (10, 24, 5), "seam", (4, -5, -12)),
    Cube("torso", "torn lapel", (6, 27, -10), (7, 22, 4), "seam", (6, 7, 16)),
    Cube("torso", "ink held in the tear", (-4, 27, -9), (12, 20, 5), "ink"),
    Cube("torso", "embedded collarbone", (-1, 39, -11), (11, 3, 3), "skin", (0, 0, 27)),
    Cube("torso", "trapped upper arm", (4, 27, -10), (4, 13, 4), "skin", (2, 0, -23)),
    Cube("torso", "trapped wrist", (-4, 30, -13), (11, 3, 3), "skin", (0, -10, -15)),
    Cube("torso", "folded fingers", (-5, 30, -13), (3, 4, 2), "skin", (-12, 0, -17)),
    Cube("captive", "second face", (2, 34, -13), (7, 8, 6), "captive", (6, -24, 26)),
    Cube("hood", "hood shell", (-11, 49, -7), (20, 12, 17), "hood", (5, 0, -6)),
    Cube("hood", "high bent crown", (-9, 56, 1), (16, 8, 12), "hood", (-18, -7, -13)),
    Cube("hood", "pleat over the crown", (-10, 58, 2), (9, 5, 9), "back", (-26, 4, -16)),
    Cube("hood", "fold at the nape", (-5, 46, 5), (11, 12, 8), "back", (-22, -9, 2)),
    Cube("hood", "cowl above eyes", (-10, 55, -13), (19, 6, 9), "hood", (10, -5, -12)),
    Cube("hood", "frayed left cowl", (5, 46, -11), (5, 13, 9), "seam", (8, -5, 8)),
    Cube("hood", "low hanging cowl", (-11, 44, -12), (5, 15, 9), "seam", (3, 5, -11)),
    Cube("hood", "sunken face", (-6, 50, -10), (11, 9, 6), "face", (5, 0, -7)),
    Cube("jaw", "hanging lower face", (-5, 47, -10), (8, 5, 6), "jaw", (5, -8, -7)),
    Cube("sleeve_right", "heavy shoulder", (-17, 39, -6), (10, 12, 14), "hood", (0, 0, -10)),
    Cube("sleeve_right", "gathered upper sleeve", (-18, 28, -6), (9, 15, 11), "cloth", (-4, 0, -7)),
    Cube("forearm_right", "loose cuff of giving arm", (-19, 20, -8), (10, 13, 11), "seam", (2, 0, -5)),
    Cube("palm", "broad open palm", (-18, 15, -6), (8, 7, 4), "skin", (0, -8, -3)),
    Cube("fingers", "index", (-12, 10, -6), (2, 7, 3), "skin", (-6, 0, 7)),
    Cube("fingers", "middle", (-14, 9, -6), (2, 8, 3), "skin", (-3, 0, 2)),
    Cube("fingers", "ring", (-16, 10, -6), (2, 7, 3), "skin", (2, 0, -4)),
    Cube("fingers", "little", (-18, 12, -6), (2, 5, 2), "skin", (8, 0, -9)),
    Cube("thumb", "opposed thumb", (-11, 15, -9), (2, 6, 3), "skin", (-17, 0, 26)),
    Cube("sleeve_left", "high shoulder bundle", (7, 39, -5), (11, 13, 15), "back", (2, 0, 13)),
    Cube("sleeve_left", "binding sleeve", (10, 29, -5), (10, 14, 10), "cloth", (5, 0, 7)),
    Cube("forearm_left", "clotted wrist", (10, 20, -5), (9, 13, 9), "seam", (-6, 0, -9)),
    Cube("forearm_left", "closed hand", (11, 17, -6), (7, 6, 6), "inkskin", (-11, 0, 5)),
    Cube("forearm_left", "folded knuckles", (10, 17, -8), (6, 4, 3), "skin", (-17, 0, -9)),
    Cube("hem_left", "outer drape", (4, 9, -7), (8, 18, 15), "cloth", (0, 0, 9)),
    Cube("hem_left", "cut front corner", (1, 11, -9), (7, 16, 4), "seam", (8, 6, 13)),
    Cube("hem_right", "low outer drape", (-13, 6, -6), (8, 21, 14), "cloth", (-6, 0, -8)),
    Cube("hem_right", "ragged overlap", (-11, 4, -3), (6, 17, 9), "seam", (-9, 0, -11)),
    Cube("train", "lower back drape", (-10, 8, 5), (19, 19, 7), "back", (-5, 0, -4)),
    Cube("train", "end of the train", (-8, 3, 8), (10, 15, 4), "seam", (-9, 5, -13)),
    Cube("thigh_right", "right thigh", (-10, 10, -5), (9, 15, 10), "inkskin"),
    Cube("shin_right", "right shin", (-9, 3, -4), (7, 12, 8), "cloth"),
    Cube("shin_right", "right toes", (-10, 0, -10), (9, 5, 14), "inkskin"),
    Cube("thigh_left", "left thigh", (1, 10, -4), (8, 15, 10), "inkskin"),
    Cube("shin_left", "left shin", (2, 3, -4), (7, 12, 8), "cloth"),
    Cube("shin_left", "left toes", (1, 0, -8), (9, 5, 13), "inkskin"),
]


# Colors are arranged from occlusion and dyed ground to the lightest thread.
PALETTES = {
    "cloth": ["25252b", "30313b", "3b3b48", "494752", "5a5361", "706473", "8b7884", "a48890"],
    "seam": ["28232b", "372c34", "493942", "59474f", "6c535b", "82666b", "9e817e", "b39a8b"],
    "back": ["272a32", "333842", "41434d", "50525c", "61616d", "77737d", "8d8390", "a0919a"],
    "hood": ["2c252f", "3e323d", "4d3e48", "60505b", "71616b", "84737a", "a08e90", "b2a1a1"],
    "skin": ["30282c", "46383a", "59484a", "735a56", "8e7269", "a38979", "b49e8c", "d3bb9a"],
    "inkskin": ["252031", "332d40", "44354b", "564758", "6d5665", "82707b", "9f8584", "b89f8f"],
    "ink": ["191622", "241b2f", "302138", "3b2945", "513651", "63445e", "80596e", "a16c84"],
}
CLOTH = {"cloth", "seam", "back", "hood"}


def rgb(hexadecimal):
    return tuple(bytes.fromhex(hexadecimal))


def uv_layout(cube, u, v):
    w, h, d = cube.size
    return {
        "east": [u, v+d, u+d, v+d+h],
        "north": [u+d, v+d, u+d+w, v+d+h],
        "west": [u+d+w, v+d, u+2*d+w, v+d+h],
        "south": [u+2*d+w, v+d, u+2*d+2*w, v+d+h],
        "up": [u+d+w, v+d, u+d, v],
        "down": [u+d+2*w, v, u+d+w, v+d],
    }


def pack():
    """Pack vanilla box UV islands with a one-unit transparent gutter."""
    ordered = sorted(CUBES, key=lambda cube: -(cube.size[1] + cube.size[2]))
    positions = {}
    u, v, shelf = 1, 1, 0
    for cube in ordered:
        w, h, d = cube.size
        width, height = 2*(w+d)+2, h+d+2
        if u + width > SIZE:
            u, v, shelf = 1, v+shelf, 0
        if v + height > SIZE:
            raise ValueError(f"{cube.name} exceeds {SIZE} UV units")
        positions[cube.name] = (u, v)
        u += width
        shelf = max(shelf, height)
    return positions


def panel(cube, face, width, height, seed):
    rng = random.Random(seed)
    y, x = np.indices((height, width))
    u, v = (x + .5)/width, (y + .5)/height
    is_cloth = cube.material in CLOTH
    material = "skin" if cube.material in {"face", "captive", "jaw"} else cube.material
    light = {"north": .3, "south": -.35, "east": .14, "west": -.36, "up": 1.0, "down": -1.65}[face]
    if is_cloth:
        folds = rng.randint(2, 4)
        drape = np.sin((u + .12*v + .035*np.sin(v*math.pi*3))*math.tau*folds + rng.uniform(0, 5))
        broad = np.cos((u-.35*v)*math.tau + rng.uniform(0, 2))
        value = 2.8 + light + .88*drape + .82*broad + .54*np.cos(v*math.tau)
        # Clustered abrasion follows raised threads and frayed ends.
        weave = np.sin(x*.65 + y*.16) * np.sin(y*.92)
        value += np.where(weave > .6, .65, 0)
        value -= np.where((v > .88) & (np.sin(x*1.1 + v*3) > .3), .8, 0)
    else:
        ridge = np.maximum(0, 1 - abs(u - .32 - .10*np.sin(v*7))*5)
        marbling = np.sin(u*19 - v*14 + np.sin(v*10)*1.6)
        value = 2.7 + light + 1.28*ridge + .45*marbling + .6*np.cos(v*math.pi*2)
        value += np.where(marbling < -.83, -1.2, 0)
    rng_np = np.random.default_rng(seed)
    value += rng_np.choice([-.52, 0, .34], (height, width), p=[.13, .70, .17])
    palette = np.array([(*rgb(col), 255) for col in PALETTES[material]], dtype=np.uint8)
    image = Image.fromarray(palette[np.clip(np.rint(value), 0, 7).astype(int)])
    draw = ImageDraw.Draw(image)

    def xy(xv, yv):
        return (round((width-1)*xv), round((height-1)*yv))

    def line(points, color, stroke=1):
        draw.line([xy(*point) for point in points], fill="#" + color, width=stroke)

    def patch(points, color):
        draw.polygon([xy(*point) for point in points], fill="#" + color)

    if is_cloth and face in ("north", "south", "east", "west") and min(width, height) >= 8:
        # Drawn seam with interrupted thread and a backing crease.
        if cube.material == "seam" and face in ("north", "south") or "outer drape" in cube.name:
            edge = .22 if face in ("north", "east") else .73
            line([(edge-.07, 0), (edge-.04, .28), (edge, .53), (edge+.05,1)], "302631", 2)
            line([(edge, 0), (edge+.02, .28), (edge+.05, .53), (edge+.11,.96)], "80686d")
            for t in (.18, .24, .56, .63, .82):
                k = edge + .09*t
                line([(k-.05,t+.02), (k+.08,t-.015)], "a78a7e")
        if "drape" in cube.name or "overlap" in cube.name:
            for n in range(3):
                a = rng.uniform(.14,.83)
                b = rng.uniform(.72,.93)
                patch([(a-.045,b), (a+.04,b+.09), (a+.02,1), (a-.06,1)], "2d2530")
        if cube.name == "spine under cloth" and face == "south":
            line([(.55,.02),(.48,.28),(.59,.53),(.47,.80),(.52,.98)], "342b37", 3)
            for t in (.16,.25,.40,.48,.62,.70,.78):
                line([(.47,t+.035),(.60,t-.01)], "8a7175", 2)
    if cube.material in {"face", "captive", "jaw"} and face == "north":
        if cube.material == "face":
            patch([(0,0),(1,0),(1,.58),(.74,.52),(.51,.62),(.20,.56),(0,.72)], "2a2029")
            patch([(.16,.33),(.37,.37),(.43,.58),(.31,.71),(.13,.62)], "17131f")
            patch([(.60,.34),(.88,.29),(.88,.58),(.63,.62)], "17131f")
            line([(.18,.50),(.27,.52),(.36,.56)], "9e8174")
            line([(.65,.49),(.75,.49),(.82,.53)], "b0947f")
            patch([(.50,.39),(.55,.56),(.65,.75),(.48,.79),(.39,.73)], "9f816d")
            line([(.28,.65),(.21,.76),(.25,.97)], "50323f")
            line([(.72,.62),(.67,.75),(.74,.85),(.69,1)], "442b3e", 2)
        elif cube.material == "captive":
            patch([(.08,.27),(.40,.23),(.39,.49),(.18,.48)], "30212d")
            patch([(.59,.24),(.89,.30),(.78,.48),(.59,.43)], "372632")
            line([(.17,.33),(.33,.31)], "b39a87")
            patch([(.40,.56),(.65,.55),(.78,.75),(.68,.94),(.37,.90),(.30,.73)], "251827")
            line([(.41,.62),(.61,.61)], "b39680")
            line([(.22,.51),(.15,.80),(.22,.93)], "583747")
        else:
            patch([(.32,.33),(.47,.20),(.63,.29),(.74,.50),(.64,.75),(.40,.79),(.28,.65)], "291e2a")
            line([(.37,.43),(.49,.35),(.63,.44)], "9e7f72")
            line([(.39,.84),(.52,.93),(.62,.85)], "806961")
    if cube.material == "ink" and face in ("north", "east", "west"):
        line([(.13,0),(.38,.24),(.29,.48),(.64,.72),(.77,1)], "76536c", 2)
        line([(.83,0),(.61,.19),(.72,.44),(.49,.65),(.23,1)], "543b58", 2)
        line([(.37,.24),(.47,.29),(.54,.42)], "95738a")
    if cube.name == "broad open palm" and face in ("south", "north"):
        line([(.16,.26),(.35,.38),(.64,.37),(.89,.62)], "493340")
        line([(.23,.66),(.45,.55),(.68,.58)], "715052")
    if cube.material == "skin" and cube.bone == "fingers" and face == "north":
        patch([(.21,.70),(.75,.72),(.75,.95),(.19,.96)], "b69b82")
    return image


def atlas(positions):
    image = Image.new("RGBA", (SIZE*DENSITY, SIZE*DENSITY))
    occupied = Image.new("1", image.size)
    for index, cube in enumerate(CUBES):
        for face_index, (name, uv) in enumerate(uv_layout(cube, *positions[cube.name]).items()):
            x0, x1 = sorted((DENSITY*uv[0], DENSITY*uv[2]))
            y0, y1 = sorted((DENSITY*uv[1], DENSITY*uv[3]))
            rect = (x0, y0, x1, y1)
            assert x1 <= image.width and y1 <= image.height and not occupied.crop(rect).getbbox(), (cube.name,name,rect)
            image.paste(panel(cube,name,x1-x0,y1-y0,index*11+face_index+174), (x0,y0))
            occupied.paste(1, rect)
    assert image.getchannel("A").getbbox() == occupied.getbbox()
    return image


SHARDS = [
    [(5,22),(11,12),(21,4),(22,9),(28,7),(25,16),(15,26),(8,29)],
    [(6,10),(11,5),(21,4),(28,9),(26,16),(22,19),(23,11),(18,9),(13,14),(14,24),(20,28),(14,29),(6,23)],
    [(13,3),(18,8),(18,13),(26,15),(28,21),(23,26),(14,29),(6,24),(5,18),(11,13)],
    [(5,12),(10,9),(12,4),(20,7),(22,5),(28,13),(26,23),(19,29),(14,25),(8,26),(9,18)],
    [(3,17),(10,10),(17,13),(23,5),(27,9),(26,18),(29,21),(23,28),(15,26),(10,28),(6,24)],
]
FACETS = [
    [[(6,23),(14,15),(21,5),(17,18),(10,26)],[(17,18),(27,8),(24,17),(15,25)]],
    [[(7,11),(12,7),(21,5),(18,9),(12,13),(9,21)],[(12,13),(11,24),(17,28),(8,24)]],
    [[(13,5),(16,9),(16,16),(9,20),(6,19)],[(16,16),(23,17),(27,21),(19,20),(14,27),(10,24)]],
    [[(6,12),(13,7),(19,8),(14,13),(17,18),(10,16)],[(19,8),(27,14),(24,20),(17,18)]],
    [[(5,17),(11,12),(17,15),(24,7),(21,16),(12,20)],[(12,20),(21,16),(26,20),(21,26),(14,24)]],
]


def icon(index):
    image = Image.new("RGBA", (32,32))
    draw = ImageDraw.Draw(image)
    if index < 5:
        draw.polygon(SHARDS[index], fill="#251b2f", outline="#161421")
        draw.polygon(FACETS[index][0], fill="#99647d")
        draw.polygon(FACETS[index][1], fill="#63435f")
        paths = [[(9,24),(13,19),(14,16),(20,9)],[(9,21),(9,15),(13,10),(19,8)],
                 [(9,22),(15,18),(21,19),(24,21)],[(8,13),(13,10),(13,15),(19,17),(23,14)],
                 [(8,18),(12,16),(16,18),(21,15),(24,11)]]
        draw.line(paths[index],fill="#d8a5a4",width=2)
        draw.line(paths[index][1:3],fill="#f3c7b3")
        edge = SHARDS[index]
        draw.line([edge[-3],edge[-2],edge[-1]],fill="#493146")
    else:
        draw.polygon([(3,15),(6,11),(8,7),(13,7),(17,3),(22,5),(27,8),(27,14),(30,17),
                      (27,20),(27,24),(23,28),(16,29),(11,26),(8,27),(4,24),(5,20)],fill="#241a2d",outline="#12121c")
        draw.polygon([(4,15),(9,8),(14,8),(18,4),(24,7),(22,9),(13,11),(8,19),(6,22)],fill="#67465f")
        draw.line([(7,23),(10,24),(15,27),(22,26),(27,20)],fill="#593952",width=2)
        for x,y,face_color in [(8,12,"#af827b"),(17,7,"#c49b86"),(17,16,"#956b79")]:
            draw.polygon([(x,y+2),(x+2,y),(x+5,y+1),(x+7,y+4),(x+5,y+9),(x+2,y+7)],fill=face_color)
            draw.point([(x+2,y+2),(x+5,y+3)],fill="#322137")
            draw.polygon([(x+3,y+4),(x+5,y+4),(x+5,y+6),(x+4,y+7),(x+3,y+6)],fill="#342437")
            draw.point((x+1,y+2),fill="#e1b4a1")
        draw.line([(9,22),(12,21),(14,23),(17,23),(19,25)],fill="#a06d86")
    return image
