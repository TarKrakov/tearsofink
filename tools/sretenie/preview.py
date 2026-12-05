"""Orthographic textured renders from the Blockbench sources, using nearest sampling."""
import base64
import io
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from build_art import ASSETS, BLOCKBENCH, ITEMS, REPO

OUT = REPO / "docs/previews/sretenie"
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"

# Indices of each consistently wound face of a Blockbench cuboid.
FACES = {
    "north": (0, 1, 5, 4), "south": (3, 2, 6, 7),
    "west": (2, 0, 4, 6), "east": (1, 3, 7, 5),
    "up": (6, 7, 5, 4), "down": (0, 1, 3, 2),
}
UV = ((0,0), (1,0), (1,1), (0,1))
LIGHT = np.array([-.57,.72,-.39])


def radians(degrees):
    x,y,z = (math.radians(n) for n in degrees)
    cx,cy,cz = map(math.cos,(x,y,z))
    sx,sy,sz = map(math.sin,(x,y,z))
    rx = np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
    ry = np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])
    rz = np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    return rz @ ry @ rx


def about(pivot, angles, move=(0,0,0)):
    rotation = radians(angles)
    transform = np.identity(4)
    transform[:3,:3] = rotation
    transform[:3,3] = np.array(pivot) - rotation @ pivot + move
    return transform


def load(name, override=None):
    data = json.loads((BLOCKBENCH / f"{name}.bbmodel").read_bytes())
    if override is not None:
        image = Image.open(override).convert("RGBA")
    else:
        source = data["textures"][0]["source"].partition(",")[2]
        image = Image.open(io.BytesIO(base64.b64decode(source))).convert("RGBA")
    return data,np.asarray(image)


def sample(clip, time):
    if not clip:
        return {}
    if clip["loop"] == "loop":
        time %= clip["length"]
    transform = {}
    for key, animator in clip["animators"].items():
        channels = {}
        for channel in ("rotation","position"):
            keys = [k for k in animator.get("keyframes",[]) if k["channel"] == channel]
            if not keys:
                continue
            ticks = [k["time"] for k in keys]
            try:
                values = np.array([[float(k["data_points"][0][axis]) for axis in "xyz"] for k in keys])
            except (TypeError, ValueError):
                continue
            channels[channel] = np.array([np.interp(time,ticks,values[:,j]) for j in range(3)])
        transform[key] = channels
    return transform


def cuboid(begin,end):
    return np.array([[x,y,z,1] for y in (end[1],begin[1]) for z in (begin[2],end[2]) for x in (end[0],begin[0])])


def gather(data, clip_name=None, time=0):
    groups = {g["uuid"]:g for g in data.get("groups",[])}
    cubes = {el["uuid"]:el for el in data["elements"] if el.get("type","cube") == "cube" and "from" in el}
    clip = next((clip for clip in data.get("animations",[]) if clip["name"] == clip_name),None)
    animated = sample(clip,time)

    def visit(children, stack):
        for item in children:
            if isinstance(item,str):
                if item not in cubes or not cubes[item].get("export",True):
                    continue
                el = cubes[item]
                delta = el.get("inflate",0)
                begin, end = np.array(el["from"])-delta, np.array(el["to"])+delta
                matrix = stack @ about(el.get("origin",(0,0,0)),el.get("rotation",(0,0,0)))
                points = (cuboid(begin,end) @ matrix.T)[:,:3]
                for face, entry in el["faces"].items():
                    if entry.get("texture") is None:
                        continue
                    u0,v0,u1,v1 = entry["uv"]
                    coords = np.array([(u0+(u1-u0)*u,v0+(v1-v0)*v) for u,v in UV])
                    if face in ("up","down"):
                        coords = np.roll(coords,2,axis=0)
                    yield points[list(FACES[face])],coords
                continue
            g = groups.get(item["uuid"],item)
            if not g.get("export",True):
                continue
            state = animated.get(item["uuid"],{})
            rot = np.array(g.get("rotation",(0,0,0))) + state.get("rotation",0)
            move = state.get("position",(0,0,0))
            yield from visit(item["children"],stack @ about(g.get("origin",(0,0,0)),rot,move))

    return list(visit(data["outliner"],np.identity(4)))


def draw_model(faces, texture, resolution, screen, depth, camera, scale, origin):
    texture_scale = np.array([texture.shape[1]/resolution["width"],texture.shape[0]/resolution["height"]])
    yaw,pitch = map(math.radians,camera)
    towards = np.array([math.sin(yaw)*math.cos(pitch), math.sin(pitch), -math.cos(yaw)*math.cos(pitch)])
    right = np.array([-math.cos(yaw),0,-math.sin(yaw)])
    up = np.cross(right,towards)
    up = -up
    for xyz,uv in faces:
        ax,ay = xyz[1]-xyz[0],xyz[3]-xyz[0]
        normal = np.cross(ay,ax)
        length = np.linalg.norm(normal)
        if length < 1e-8:
            continue
        normal /= length
        # Derive the visible face from projected winding; both orientations are
        # rasterized so assets with negative axis spans still preview correctly.
        light = .71 + .31*abs(float(normal @ LIGHT))
        projected = np.column_stack((xyz @ right, -(xyz @ up))) * scale + origin
        z = xyz @ towards
        limit = np.array([screen.shape[1],screen.shape[0]])
        p_min = np.clip(np.floor(projected.min(axis=0)).astype(int),0,limit)
        p_max = np.clip(np.ceil(projected.max(axis=0)).astype(int),0,limit)
        left,top = p_min
        rightmost,bottom = p_max
        if left >= rightmost or top >= bottom:
            continue
        a,b = projected[1]-projected[0],projected[3]-projected[0]
        determinant = a[0]*b[1]-a[1]*b[0]
        if abs(determinant) < 1e-9:
            continue
        y,x = np.indices((bottom-top,rightmost-left))
        dx,dy = x+left+.5-projected[0,0],y+top+.5-projected[0,1]
        s,t = (dx*b[1]-dy*b[0])/determinant,(dy*a[0]-dx*a[1])/determinant
        z_pixels = z[0] + (z[1]-z[0])*s + (z[3]-z[0])*t
        z_view = depth[top:bottom,left:rightmost]
        mask = (s>=0)&(s<1)&(t>=0)&(t<1)&(z_pixels>z_view)
        if not mask.any():
            continue
        s,t = s[mask],t[mask]
        pixels = (uv[0] + np.outer(s,uv[1]-uv[0]) + np.outer(t,uv[3]-uv[0]))*texture_scale
        pixels = np.clip(pixels.astype(int),0,[texture.shape[1]-1,texture.shape[0]-1])
        texels = texture[pixels[:,1],pixels[:,0]]
        visible = texels[:,3] > 127
        if visible.any():
            iy,ix = np.nonzero(mask)
            iy,ix = iy[visible],ix[visible]
            z_view[iy,ix] = z_pixels[iy,ix]
            screen[top:bottom,left:rightmost][iy,ix] = np.rint(texels[visible,:3]*light).astype(np.uint8)


def panel(models, camera=(23,10), size=(310,330), scale=4.0, ground=None, bg=(38,38,44)):
    width,height = size
    ground = ground or height-42
    pixels = np.zeros((height,width,3),dtype=np.uint8)
    for y in range(height):
        pixels[y,::] = np.clip(np.array(bg)+min(16,max(0,int((ground-y)/18))),0,255)
    stage = Image.fromarray(pixels)
    draw = ImageDraw.Draw(stage)
    draw.line((16,ground,width-16,ground),fill=tuple(v+11 for v in bg))
    for _,_,_,offset,_ in models:
        x = width//2 + offset
        draw.ellipse((x-scale*11,ground-scale*2,x+scale*11,ground+scale*2),fill=tuple(v-7 for v in bg))
    pixels = np.array(stage)
    depth = np.full((height,width),-np.inf)
    for data,texture,faces,offset,multiplier in models:
        draw_model(faces,texture,data["resolution"],pixels,depth,camera,scale*multiplier,(width//2+offset,ground))
    return Image.fromarray(pixels)


def title(draw, point, text, size=17, color="#e1d6d3"):
    draw.text(point,text,font=ImageFont.truetype(FONT,size),fill=color)


def one(data,texture,clip=None,time=0,offset=0,scale=1):
    return data,texture,gather(data,clip,time),offset,scale


def player():
    data = {"resolution": {"width":16,"height":16},"animations":[],"outliner":[],"groups":[],"elements":[]}
    tex = np.empty((48,16,4),dtype=np.uint8)
    palette = [(118,89,75),(70,111,116),(62,61,83)]
    for i,c in enumerate(palette):
        tex[i*16:(i+1)*16] = (*c,255)
        tex[i*16:(i+1)*16:4,::2,:3] = tuple(n-8 for n in c)
    data["resolution"]["height"] = 48
    for i,(start,end,color) in enumerate([
        ((-4,24,-4),(4,32,4),0),((-4,12,-2),(4,24,2),1),
        ((-8,12,-2),(-4,24,2),1),((4,12,-2),(8,24,2),1),
        ((-4,0,-2),(0,12,2),2),((0,0,-2),(4,12,2),2),
    ]):
        face = {"texture":0,"uv":[0,color*16,16,(color+1)*16]}
        data["elements"].append({"uuid":str(i),"from":start,"to":end,"faces":dict.fromkeys(FACES,face)})
        data["outliner"].append(str(i))
    return data,tex


def overview(data,texture):
    labels = [("Front",(0,7)),("Profile",(90,7)),("Back",(180,7)),("Three-quarter",(-30,13))]
    page = Image.new("RGB",(1240,420),"#211e27")
    draw=ImageDraw.Draw(page)
    title(draw,(27,19),"SRETENIE / model turnaround",25)
    title(draw,(27,54),f"Blockbench atlas · {len(data['elements'])} cuboids · 64 units / 4 blocks",15,"#b6a8b1")
    for i,(name,angle) in enumerate(labels):
        img = panel([one(data,texture)], angle, (303,320), 3.94)
        page.paste(img,(11+i*307,78))
        title(draw,(25+i*307,382),name,15)
    page.save(OUT/"turnaround.jpg",quality=96,subsampling=0)


def contact(data,texture):
    reference = [
        ("Player (scale proxy)",player(),1),
        ("Thirsty",load("thirsty",BLOCKBENCH/"thirsty_texture.png"),1),
        ("Troll",load("troll",BLOCKBENCH/"troll_texture.png"),.75),
        ("Sretenie",(data,texture),1),
        ("Orion",load("sunctuary_boss_orion_animated",BLOCKBENCH/"orion_texture.png"),.82),
        ("Berengar",load("world_boss_berengar",BLOCKBENCH/"berengar_texture.png"),.83),
    ]
    width,height=1540,465
    page=Image.new("RGB",(width,height),"#211e27")
    draw=ImageDraw.Draw(page)
    title(draw,(28,20),"TEARS OF INK / creature scale and material study",26)
    title(draw,(29,57),"Shared scale: 16 model units per block. Model pose and renderer scale where applicable.",15,"#b6a8b1")
    models=[one(*pair,offset=-640+i*255,scale=mult) for i,(_,pair,mult) in enumerate(reference)]
    page.paste(panel(models,(23,8),(width,360),3.7,310),(0,83))
    for i,(name,_,_) in enumerate(reference):
        title(draw,(32+i*255,417),name,16)
    page.save(OUT/"scale-study.jpg",quality=96,subsampling=0)


def closeups(data,texture):
    page = Image.new("RGB",(1080,570),"#211e27")
    draw = ImageDraw.Draw(page)
    title(draw,(30,16),"SRETENIE / the face, the captive, the giving hand",24)
    model = one(data,texture)
    left = panel([model],(8,3),(520,830),10.2,740).crop((0,75,520,560))
    right = panel([one(data,texture,"offer",1.75)],(48,24),(520,660),8.8,550).crop((0,100,520,585))
    page.paste(left,(12,60))
    page.paste(right,(548,60))
    title(draw,(25,525),"Face and torn collar",16)
    title(draw,(566,525),"The palm at the release frame",16)
    page.save(OUT/"closeups.jpg",quality=96,subsampling=0)


def frames(data,texture):
    rows = [
        ("Peaceful encounter", [("notice",.9),("sit_down",1.1),("seated_idle",3.6),("offer",1.75),("stand_up",1.2)]),
        ("Walk / contact and weight transfer", [("walk",t) for t in (0,.65,1.22,1.8,2.45)]),
        ("Heavy smash / anticipation, impact and recovery", [("heavy_smash",t) for t in (.5,1.2,1.4,1.6,2.4)]),
        ("Death / the cloak collapses around its weight", [("death",t) for t in (.5,1.35,2.25,3.1,3.8)]),
    ]
    w,h=234,230
    page=Image.new("RGB",(5*w+16,len(rows)*(h+28)+64),"#211e27")
    draw=ImageDraw.Draw(page)
    title(draw,(22,16),"SRETENIE / key poses",26)
    for line,(name,keys) in enumerate(rows):
        yp=60+line*(h+28)
        title(draw,(18,yp-9),name,17)
        for i,(clip,time) in enumerate(keys):
            xp=8+i*w
            camera = (54,12) if clip == "offer" else (42,9) if clip == "heavy_smash" else (24,9)
            page.paste(panel([one(data,texture,clip,time)],camera,(w-3,h-10),2.43,190),(xp,yp+17))
            title(draw,(xp+10,yp+h-3),f"{clip.replace('_',' ')}   {time:.2f} s",14)
    page.save(OUT/"key-poses.jpg",quality=94,subsampling=0)


def objects():
    page=Image.new("RGB",(1010,349),"#211e27")
    draw=ImageDraw.Draw(page)
    title(draw,(24,18),"HOWLING SHARDS / five silhouettes and the amulet",24)
    for i,name in enumerate(ITEMS):
        icon=Image.open(ASSETS/f"textures/item/{name}.png").convert("RGBA")
        x=24+i*164
        draw.rounded_rectangle((x,63,x+139,204),5,fill="#554b55")
        full=icon.resize((128,128),Image.Resampling.NEAREST)
        small=icon.resize((16,16),Image.Resampling.NEAREST)
        page.paste(full,(x+6,69),full)
        draw.rectangle((x+1,231,x+19,249),fill="#8b8b8b",outline="#4c4c4c")
        page.paste(small,(x+2,232),small)
        title(draw,(x,275),name.replace("howling_","").replace("_"," ").title(),18)
    title(draw,(24,318),"32 × 32 original art · 16 × 16 inventory samples",15,"#b6a8b1")
    page.save(OUT/"items.png")


if __name__ == "__main__":
    OUT.mkdir(parents=True,exist_ok=True)
    data,texture=load("sretenie")
    overview(data,texture)
    contact(data,texture)
    closeups(data,texture)
    frames(data,texture)
    objects()
