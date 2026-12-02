"""D-098: verify actual armor tuning, mixed pieces, tier ordering and armor recipe economy."""
from pathlib import Path
from itertools import product
import json, math, re

src=Path("src/main/java/com/tarkrakov/tearsofink/item/OrdinaryArmorItem.java").read_text()
weights={}
for name in ("LIGHT","MEDIUM","HEAVY"):
    m=re.search(r'\b'+name+r'\("[^"]+", ArmorMaterials\.\w+, ([\d.]+)f?,(.*?)(?=\b(?:MEDIUM|HEAVY)\("|;)',src,re.S)
    assert m, name
    pieces=[(float(a),int(d),float(v)) for a,d,v in re.findall(r'new Piece\(([\d.]+), (\d+), (-?[\d.]+)\)',m[2])]
    assert len(pieces)==4
    weights[name]=(float(m[1]),pieces)
def stats(mix,tier=0):
    return (sum(weights[w][1][i][0]+tier*.25 for i,w in enumerate(mix)),
            sum(weights[w][0]+tier*.25 for w in mix),
            math.prod(1+weights[w][1][i][2] for i,w in enumerate(mix)))
def received(d,a,t):
    return d*(1-min(20,max(a*.2,a-d/(2+t/4)))/25)
light,medium,heavy=names=("LIGHT","MEDIUM","HEAVY")
for w,armor,tough,speed in zip(names,(9,11,13),(1,2,3),(1.10376036,1,.8580316875)):
    a,t,v=stats([w]*4)
    assert a==armor and t==tough and math.isclose(v,speed)
    for tier in (1,2):
        assert stats([w]*4,tier)==(armor+tier,tough+tier,v)
for mix in product(names,repeat=4):
    for tier in (0,1,2):
        a,t,v=stats(mix,tier)
        for i,w in enumerate(mix):
            if w==heavy: continue
            nxt=list(mix)
            nxt[i]=names[names.index(w)+1]
            aa,tt,vv=stats(nxt,tier)
            assert aa>a and tt>t and vv<v
            for d in (4,6,8,10,12,16):
                assert received(d,aa,tt)<received(d,a,t)
for d in (4,6,8,10,12,16):
    l,m,h=[received(d,*stats([w]*4)[:2]) for w in names]
    assert l>m>h and l/h<1.40, (d,l,m,h)
assert math.isclose(received(6,9,1),4.48)
assert math.isclose(received(6,13,3),3.4036363636363633)
root=Path("src/main/resources/data/tears-of-ink/recipe")
regions={
 "pale":[["headband","quilted_jacket","pants","shoes"],["chain_hood","brigandine","reinforced_leggings","leather_boots"],["closed_helmet","cuirass","plate_leggings","sabatons"]],
 "blood":[["veil","robe","skirt","sandals"],["reinforced_mask","padded_mantle","reinforced_skirt","caligae"],["closed_helmet","chainmail","plate_kilt","armored_boots"]]
}
armor_ids=set()
for region,sets in regions.items():
    for i,ids in enumerate(sets):
        counts={}
        for name in ids:
            id=region+"_"+name
            armor_ids.add(id)
            recipe=json.loads((root/(id+".json")).read_text())
            assert recipe["type"]=="tears-of-ink:forging" and recipe["result"]["id"]=="tears-of-ink:"+id
            for row in recipe["pattern"]:
                for symbol in row:
                    if symbol==" ": continue
                    key=recipe["key"][symbol]["item"]
                    counts[key]=counts.get(key,0)+1
        expected={"tears-of-ink:"+region+"_ingot":(12,20,22)[i]}
        if i==0: expected["tears-of-ink:silk_thread"]=6
        if i==2: expected["tears-of-ink:asphoda"]=6
        assert counts==expected,(region,i,counts,expected)
# Hunter recipes are independent of retired ordinary Ink armor.
hunter_costs = {
    "spire": {"pale_ingot": 24, "pigment": 4, "valor_sigil": 1},
    "blood": {"blood_ingot": 24, "pigment": 4, "crimson_flower": 2},
    "ink": {"ink_ingot": 12, "asphoda": 12, "pigment": 4, "ink_echo": 1},
}
for faction, expected in hunter_costs.items():
    counts = {}
    for slot in ("helmet", "chestplate", "leggings", "boots"):
        item_id = faction + "_hunter_" + slot
        armor_ids.add(item_id)
        recipe = json.loads((root / (item_id + ".json")).read_text())
        assert recipe["type"] == "tears-of-ink:forging"
        assert recipe["result"]["id"] == "tears-of-ink:" + item_id
        pattern = recipe["pattern"]
        assert 1 <= len(pattern) <= 3 and 1 <= len(pattern[0]) <= 3
        assert all(len(row) == len(pattern[0]) for row in pattern)
        for symbol in "".join(pattern):
            if symbol == " ": continue
            ingredient = recipe["key"][symbol]["item"].removeprefix("tears-of-ink:")
            counts[ingredient] = counts.get(ingredient, 0) + 1
        rare = {"spire":"valor_sigil", "blood":"crimson_flower", "ink":"ink_echo"}[faction]
        assert sum(recipe["key"][symbol]["item"] == "tears-of-ink:" + rare
                   for symbol in "".join(pattern) if symbol != " ") == int(
                       slot == "chestplate" or faction == "blood" and slot == "leggings")
    assert counts == expected, (faction, counts, expected)

hunt_java = Path("src/main/java/com/tarkrakov/tearsofink/hunt/Hunt.java").read_text()
hunt_tuning = Path("src/main/java/com/tarkrakov/tearsofink/hunt/HuntTuning.java").read_text()
mad_orders = Path("src/main/java/com/tarkrakov/tearsofink/hunt/MadOrders.java").read_text()
assert "INK_CONTRACT_METAL = {2, 3, 4}" in hunt_tuning
assert "if (a.contract()) give(p, new ItemStack(ModItems.RAW_INK_METAL, HuntTuning.INK_CONTRACT_METAL[a.rank]));" in hunt_java
assert "INK_ORDER_METAL = {0, 4, 6}" in mad_orders
assert "if (o.type == HunterType.INK) give(owner, new ItemStack(ModItems.RAW_INK_METAL, INK_ORDER_METAL[o.rank]));" in mad_orders

def signature(recipe):
    rows=recipe["pattern"]
    if not rows: return None
    if len({len(row) for row in rows})!=1: return None
    cells=[[json.dumps(recipe["key"][c],sort_keys=True) if c!=" " else "" for c in row] for row in rows]
    used=[(y,x) for y,row in enumerate(cells) for x,c in enumerate(row) if c]
    if not used: return None
    y0,y1=min(y for y,x in used),max(y for y,x in used)
    x0,x1=min(x for y,x in used),max(x for y,x in used)
    a=tuple(tuple(row[x0:x1+1]) for row in cells[y0:y1+1])
    b=tuple(tuple(reversed(row)) for row in a)
    return min(a,b)
by_pattern={}
for path in root.glob("*.json"):
    r=json.loads(path.read_text())
    if r.get("type")!="tears-of-ink:forging": continue
    key=signature(r)
    if key is not None: by_pattern.setdefault(key,[]).append(path.stem)
for ids in by_pattern.values():
    assert len(ids)==1 or not armor_ids.intersection(ids), f"armor recipe collision: {ids}"
# Retired Ink equipment must remain unavailable as recipe/loot output.
retired_source=Path("src/main/java/com/tarkrakov/tearsofink/item/RetiredEquipment.java").read_text()
retired=set(re.findall(r'"(ink_[a-z_]+)"', retired_source))
assert len(retired)==17
archive=Path("reserved/ordinary_ink_equipment/recipes")
archived={p.stem for p in archive.glob("*.json")}
assert archived==retired-{"ink_sword","ink_greatsword"}
assert len(armor_ids)==36
for id in archived:
    recipe=json.loads((archive/(id+".json")).read_text())
    assert recipe["result"]["id"]=="tears-of-ink:"+id
    assert not (root/(id+".json")).exists()
for folder in (root, root.parent/"loot_table", root.parent/"advancement"/"recipes"):
    for path in folder.rglob("*.json"):
        data=json.loads(path.read_text())
        def strings(value):
            if isinstance(value,str):
                yield value
            elif isinstance(value,list):
                for v in value: yield from strings(v)
            elif isinstance(value,dict):
                for v in value.values(): yield from strings(v)
        assert not { "tears-of-ink:"+id for id in retired }.intersection(strings(data)), str(path)
print("D-098: 36 active armor recipes (24 ordinary, 12 hunter), 15 reserved recipes, 81 mixed sets x 3 tiers, damage and speed verified")
