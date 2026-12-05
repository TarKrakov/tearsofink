"""Art-directed rotation and position tracks in Blockbench coordinates and server ticks."""
from dataclasses import dataclass

ZERO = (0, 0, 0)
SEATED = {
    "body.position": (0, -10.7, 2.4),
    "torso": (-12, 4, 4), "hood": (10, -5, -9),
    "thigh_right": (82, 2, -8), "shin_right": (-84, 0, 4),
    "thigh_left": (87, -5, 9), "shin_left": (-87, 0, -5),
    "hem_left": (61, -8, 8), "hem_right": (67, 4, -10), "train": (-83, 0, 2),
    "sleeve_right": (19, 3, -9), "forearm_right": (61, 0, -2),
    "sleeve_left": (34, -9, 8), "forearm_left": (42, 0, 5),
}


@dataclass
class Clip:
    name: str
    duration: int
    loop: bool
    tracks: dict


def poses(name, duration, beats, loop=False):
    """Pose rows inherit only the explicit starting pose, so neutral joints stay neutral."""
    tracks = {}
    base = beats[0][1]
    names = dict.fromkeys(key for _, frame in beats for key in frame)
    for bone in names:
        keys = [(tick, frame.get(bone, base.get(bone, ZERO))) for tick, frame in beats]
        if len(set(vector for _, vector in keys)) > 1 or keys[0][1] != ZERO:
            tracks[bone] = keys
    assert beats[0][0] == 0 and beats[-1][0] == duration
    return Clip(name, duration, loop, tracks)


def seat(**changes):
    return SEATED | {key.replace("__", "."): value for key, value in changes.items()}


def stride(name, duration, strength):
    """Opposed legs. One sinks under weight while the other clears the ground."""
    basis = {
        "body.position": [(0, -.2, 0),(-1.0, -1.35, 0),(-.7, .15, 0),(0, -.2, 0),
                          (.8, -1.2, 0),(.7, .25, 0),(0, -.2, 0)],
        "hips": [(0,-6,0),(1,-4,-4),(0,0,-2),(0,6,0),(2,5,4),(1,0,2),(0,-6,0)],
        "torso": [(-4,7,0),(-6,4,3),(-4,-2,2),(-3,-8,0),(-6,-4,-3),(-4,2,-2),(-4,7,0)],
        "thigh_right": [(24,0,-1),(7,0,-2),(-13,0,0),(-23,0,0),(8,0,-2),(29,0,-1),(24,0,-1)],
        "shin_right": [(-9,0,0),(-10,0,0),(-4,0,0),(6,0,0),(-47,0,0),(-29,0,0),(-9,0,0)],
        "thigh_left": [(-23,0,0),(7,0,1),(29,0,2),(24,0,1),(8,0,1),(-13,0,0),(-23,0,0)],
        "shin_left": [(6,0,0),(-47,0,0),(-29,0,0),(-9,0,0),(-10,0,0),(-4,0,0),(6,0,0)],
        "hood": [(2,-3,-5),(3,-1,-5),(1,1,-2),(2,3,-4),(6,2,-5),(4,0,-6),(2,-3,-5)],
        "sleeve_right": [(-17,0,-3),(-14,0,-4),(-4,0,-4),(13,0,-5),(15,0,-5),(-1,0,-4),(-17,0,-3)],
        "sleeve_left": [(12,0,3),(15,0,4),(5,0,6),(-16,0,5),(-13,0,4),(-2,0,3),(12,0,3)],
        "forearm_right": [(12,0,0),(15,0,0),(7,0,0),(3,0,0),(12,0,0),(16,0,0),(12,0,0)],
        "hem_right": [(17,1,-6),(16,0,-6),(5,0,-3),(-8,0,-2),(-4,0,-4),(18,1,-7),(17,1,-6)],
        "hem_left": [(-7,0,2),(-5,1,6),(15,2,7),(18,1,5),(16,1,4),(3,0,3),(-7,0,2)],
        "train": [(-8,-3,3),(-10,-5,2),(-13,0,0),(-9,2,-2),(-10,5,-4),(-11,1,0),(-8,-3,3)],
    }
    times = (0, .18, .34, .50, .68, .84, 1)
    return Clip(name, duration, True,
                {bone: [(round(duration*t), tuple(round(n*strength,2) for n in values[i]))
                        for i,t in enumerate(times)] for bone,values in basis.items()})


def sweep(side):
    sign = 1 if side == "right" else -1
    arm = "sleeve_" + side
    elbow = "forearm_" + side
    return poses("sweep_" + side, 43, [
        (0, {}),
        (8, {"torso": (4, -13*sign, -7*sign), "hood": (-2, 8*sign, 8*sign), arm: (-19,-19*sign,-24*sign)}),
        (16, {"torso": (10, -31*sign, -12*sign), "hips": (0,-11*sign,0), "hood": (-3,18*sign,9*sign),
              arm: (47,-37*sign,-60*sign), elbow: (34,0,13*sign), "train": (-6, -12*sign,0)}),
        (20, {"torso": (-18, 19*sign, 9*sign), "hips": (-4,8*sign,0), "hood": (13,-12*sign,-4*sign),
              arm: (83,17*sign,-28*sign), elbow: (17,5*sign,25*sign), "train": (-12,-15*sign,0)}),
        (23, {"torso": (-22, 38*sign, 14*sign), "hips": (-5,14*sign,0), "hood": (13,-23*sign,-3*sign),
              arm: (84,24*sign,19*sign), elbow: (31,13*sign,23*sign), "train": (-14,-2*sign,0)}),
        (30, {"torso": (-12, 27*sign, 6*sign), "hips": (-1,10*sign,0),
              arm: (55,11*sign,17*sign), elbow: (48,0,9*sign), "train": (-7,10*sign,0)}),
        (43, {}),
    ])


CLIPS = [
    poses("idle", 104, [(0,{}),
        (25, {"torso": (-2,0,-2),"hood": (3,1,-3),"sleeve_right": (3,0,-2),"palm": (3,0,5)}),
        (53, {"body.position": (0,.5,0),"torso": (2,1,-1),"hood": (-2,-4,-4),"captive": (3,2,0),
              "sleeve_left": (-2,0,1),"train": (-2,0,1),"jaw": (-4,0,0)}),
        (76, {"torso": (1,-1,1),"hood": (-2,-3,1),"sleeve_right": (-3,0,-1),"captive": (1,1,-3)}),(104,{})], True),
    stride("walk", 72, .87), stride("combat_walk", 41, 1.18),
    poses("notice", 62, [(0,{}),(8,{"hood":(3,10,-7),"sleeve_right":(3,0,0)}),
        (22,{"hood":(-6,13,-13),"torso":(-2,5,1),"captive":(5,3,-3)}),
        (43,{"hood":(6,-6,-13),"torso":(-4,4,4),"sleeve_right":(6,0,-5),"captive":(6,3,-4)}),
        (62,{"hood":(2,0,-7)})]),
    poses("sit_down", 40, [(0,{}),
        (7,{"torso":(-16,-4,4),"hood":(15,0,-5),"sleeve_left":(16,0,12),"thigh_left":(13,0,3)}),
        (22,seat(body__position=(0,-6.8,1.3),torso=(-27,-2,6),hood=(21,0,-8),
                  thigh_right=(53,0,-9),thigh_left=(65,0,10),shin_right=(-63,0,3),shin_left=(-76,0,-5),
                  hem_left=(42,0,7),hem_right=(48,0,-7),train=(-45,0,0),forearm_right=(32,0,-4))),
        (34,seat(body__position=(0,-11.2,2.4),torso=(-14,3,6),hood=(12,-3,-8))),
        (40,seat())]),
    poses("seated_idle", 164, [(0,seat()),
        (33,seat(torso=(-13,3,4),hood=(6,-17,-10),jaw=(-5,0,0),captive=(6,-3,2))),
        (73,seat(torso=(-10,5,1),hood=(13,9,3),forearm_right=(57,3,2),palm=(-5,0,2))),
        (111,seat(torso=(-12,4,5),hood=(9,4,-10),jaw=(-5,0,0))),
        (143,seat(hood=(12,-8,-11),captive=(4,0,-4))),
        (164,seat())], True),
    poses("offer", 69, [(0,seat()),
        (9,seat(torso=(-19,-2,4),hood=(21,-7,-13),sleeve_right=(20,-14,-13),
                 forearm_right=(59,-11,-4),palm=(7,-14,5),fingers=(-31,0,0),thumb=(-12,0,17))),
        (29,seat(torso=(-20,-12,1),hood=(9,11,-7),sleeve_right=(71,-16,-11),
                  forearm_right=(24,-5,1),palm=(-3,9,-2),fingers=(-6,0,0),thumb=(8,0,4))),
        (35,seat(torso=(-21,-11,1),hood=(11,9,-7),sleeve_right=(74,-12,-12),
                  forearm_right=(22,-4,1),palm=(3,8,-2),fingers=(5,0,0),thumb=(9,0,6))),
        (49,seat(torso=(-19,-8,3),hood=(12,6,-9),sleeve_right=(57,-9,-9),
                  forearm_right=(42,0,1),palm=(9,0,-4),fingers=(-14,0,0),thumb=(-5,0,3))),
        (69,seat())]),
    Clip("stand_up", 40, False, {}),
    poses("howl", 112, [(0,{}),
        (16,{"torso":(-12,4,-3),"hood":(15,1,-11),"jaw":(-13,0,0),"captive":(15,0,-8),"palm":(6,0,7)}),
        (32,{"torso":(16,-3,4),"hood":(-42,5,-11),"jaw":(41,0,4),"captive":(-12,3,3),
              "sleeve_right":(-15,0,-15),"sleeve_left":(-10,0,12)}),
        (49,{"torso":(14,-4,6),"hood":(-34,-8,-10),"jaw":(30,0,-1),"captive":(-17,-2,0),
              "sleeve_right":(-13,0,-13),"sleeve_left":(-8,0,12)}),
        (74,{"torso":(13,3,2),"hood":(-39,3,-7),"jaw":(37,0,3),"captive":(-9,-5,0),
              "sleeve_right":(-12,0,-12),"sleeve_left":(-8,0,14)}),
        (95,{"torso":(-4,2,4),"hood":(4,-2,-9),"jaw":(9,0,1),"captive":(12,0,-5)}),(112,{})]),
    poses("warning", 27, [(0,{}),
        (8,{"torso":(-9,-5,-3),"hood":(10,4,-11),"sleeve_left":(18,0,13),"forearm_left":(26,0,0),"jaw":(17,0,3)}),
        (16,{"torso":(-8,4,2),"hood":(9,-4,4),"sleeve_left":(24,0,19),"forearm_left":(16,0,5),"jaw":(22,0,-3)}),(27,{})]),
    sweep("left"), sweep("right"),
    poses("heavy_smash", 62, [(0,{}),
        (10,{"body.position":(0,-1.7,-.5),"torso":(-8,4,-5),"hood":(8,-5,-6),
             "sleeve_right":(84,-9,-18),"sleeve_left":(64,8,17),"forearm_right":(28,0,0),"forearm_left":(40,0,0)}),
        (24,{"body.position":(0,.35,0),"torso":(14,-3,3),"hood":(-15,0,-6),
             "sleeve_right":(153,-9,-9),"sleeve_left":(145,9,14),"forearm_right":(21,0,0),
             "forearm_left":(14,0,0),"train":(-12,0,0)}),
        (28,{"body.position":(0,-2.8,-1),"torso":(-25,-4,1),"hood":(16,2,-2),
             "sleeve_right":(107,-5,-6),"sleeve_left":(101,6,8),"forearm_right":(6,0,0),"forearm_left":(7,0,0)}),
        (32,{"body.position":(0,-5.7,-1),"torso":(-65,4,3),"hood":(44,-5,-8),
             "sleeve_right":(80,0,-14),"sleeve_left":(77,1,10),"forearm_right":(4,0,0),"forearm_left":(5,0,0),
             "thigh_left":(19,1,4),"thigh_right":(19,0,-4),"shin_left":(-25,0,0),"shin_right":(-28,0,0),
             "hem_right":(23,0,-7),"hem_left":(22,0,7),"train":(-21,0,0)}),
        (40,{"body.position":(0,-3.3,0),"torso":(-43,2,3),"hood":(33,-5,-8),
             "sleeve_right":(74,0,-15),"sleeve_left":(59,1,11),"forearm_left":(12,0,0),"train":(-15,0,0)}),
        (51,{"torso":(-15,0,-4),"hood":(9,0,-3),"sleeve_right":(38,0,-9),"sleeve_left":(24,1,9)}),(62,{})]),
    poses("scream", 49, [(0,{}),(12,{"torso":(13,2,-5),"hood":(-24,4,-7),"jaw":(9,0,0),
                   "sleeve_right":(15,0,-24),"sleeve_left":(19,0,31)}),
        (18,{"torso":(-21,2,3),"hood":(12,-5,-1),"jaw":(42,0,6),"captive":(-13,0,-10),
             "sleeve_right":(-16,0,-38),"sleeve_left":(-12,0,31),"fingers":(11,0,0)}),
        (26,{"torso":(-22,2,3),"hood":(14,3,-7),"jaw":(39,0,-5),"captive":(12,0,9),
             "sleeve_right":(-12,0,-33),"sleeve_left":(-9,0,33)}),
        (38,{"torso":(-8,-3,-4),"hood":(8,3,-9),"jaw":(13,0,0),"sleeve_right":(-5,0,-12)}),(49,{})]),
    poses("hurt", 16, [(0,{}),(3,{"hood":(-12,-7,8),"torso":(5,-9,-8),"sleeve_right":(-9,0,-7),
                                   "captive":(7,1,7)}),
        (8,{"hood":(-6,-5,4),"torso":(4,-4,-4),"sleeve_right":(-5,0,-3)}),(16,{})]),
    poses("death", 76, [(0,{}),
        (10,{"torso":(8,-11,-7),"hood":(-9,9,13),"sleeve_right":(9,0,-17),"jaw":(16,0,-3)}),
        (27,seat(body__position=(-1,-10,1),torso=(-29,-7,8),hood=(25,2,-11),sleeve_right=(55,0,-24),
                  forearm_right=(12,0,0),sleeve_left=(30,0,13),jaw=(15,0,1))),
        (45,seat(body__position=(-2,-14,1),torso=(-44,-5,13),hood=(19,7,-11),sleeve_right=(45,-1,-27),
                  forearm_right=(16,0,0),sleeve_left=(50,0,17),forearm_left=(6,0,0),jaw=(14,0,1))),
        (62,seat(body__position=(-2,-16,1),torso=(-47,-6,19),hood=(24,4,-15),sleeve_right=(40,-6,-29),
                  forearm_right=(18,0,2),sleeve_left=(53,0,15),forearm_left=(2,0,0),jaw=(11,0,0))),
        (76,seat(body__position=(-2,-16,1),torso=(-47,-6,19),hood=(24,4,-15),sleeve_right=(40,-6,-29),
                  forearm_right=(18,0,2),sleeve_left=(53,0,15),forearm_left=(2,0,0),jaw=(11,0,0)))]),
]

sit_down = next(clip for clip in CLIPS if clip.name == "sit_down")
stand_up = next(clip for clip in CLIPS if clip.name == "stand_up")
stand_up.tracks = {bone: [(sit_down.duration-t, value) for t,value in reversed(keys)]
                   for bone,keys in sit_down.tracks.items()}
# The torso rises ahead of the head, so the hood follows the push from the knees.
stand_up.tracks["hood"] = [(0, SEATED["hood"]), (7, (18,-2,-9)), (20,(24,0,-10)), (32,(8,0,-6)), (40,ZERO)]
