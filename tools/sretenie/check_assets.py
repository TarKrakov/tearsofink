"""Check the Sretenie runtime registrations and production files against the art sources."""
import json
import re
import subprocess
import sys

from build_art import ASSETS, ITEMS, REPO
from audio import SOUND_BANK

JAVA = REPO / "src/main/java/com/tarkrakov/tearsofink"
LANG = [json.loads((ASSETS / f"lang/{key}.json").read_bytes()) for key in ("en_us", "ru_ru")]
DATA = REPO / "src/main/resources/data/tears-of-ink"


def main():
    subprocess.run([sys.executable, str(REPO/"tools/sretenie/build_art.py"), "--check"], check=True)
    subprocess.run([sys.executable, str(REPO/"tools/sretenie/audio.py"), "--check"], check=True)
    project = json.loads((REPO/"blockbench/sretenie.bbmodel").read_bytes())
    enum = (JAVA/"entity/SretenieClip.java").read_text().split("private static final")[0]
    for clip in project["animations"]:
        match = re.search(r"\b" + clip["name"].upper() + r"\((\d+)(?:, (\d+))?\)", enum)
        assert match and int(match.group(1))/20 == clip["length"], clip["name"]
        if match.group(2):
            tick = int(match.group(2))
            assert 0 < tick < int(match.group(1)), clip["name"]
            assert any(k["time"] == tick/20 for anim in clip["animators"].values() for k in anim["keyframes"]) or clip["name"] == "howl"
    sounds = json.loads((ASSETS/"sounds.json").read_bytes())
    sound_registrations = (JAVA/"sound/ModSounds.java").read_text()
    mixer = (REPO/"src/client/java/com/tarkrakov/tearsofink/client/audio/AudioMixer.java").read_text()
    keys = {"entity.tears-of-ink.sretenie", "mixer.tears-of-ink.group.sretenie",
            "message.tears-of-ink.sretenie_sanctuary"}
    for kind,(_,count,_) in SOUND_BANK.items():
        name = f"sretenie_{kind}"
        event = sounds[name]
        registration = re.search(rf'register\("{name}", (\d+)\)', sound_registrations)
        assert registration and re.search(rf'id\("{name}"\), Group\.SRETENIE', mixer)
        assert len(event["sounds"]) == count
        keys.add(event["subtitle"])
        for entry in event["sounds"]:
            assert entry["attenuation_distance"] == int(registration.group(1))
            _,_,path = entry["name"].partition(":")
            assert (ASSETS/f"sounds/{path}.ogg").is_file()
    assert {v["attenuation_distance"] for v in sounds["sretenie_howl"]["sounds"]} == {112}

    recipe = json.loads((DATA/"recipe/howling_amulet.json").read_bytes())
    assert recipe["type"] == "minecraft:crafting_shapeless"
    assert recipe["result"] == {"id":"tears-of-ink:howling_amulet", "count":1}
    ingredients = ["tears-of-ink:" + item for item in ITEMS[:5]]
    assert [entry["item"] for entry in recipe["ingredients"]] == ingredients
    discovery = json.loads((DATA/"advancement/recipes/misc/howling_amulet.json").read_bytes())
    assert discovery["rewards"]["recipes"] == [recipe["result"]["id"]]
    assert discovery["requirements"] == [list(discovery["criteria"])]
    assert [criterion["conditions"]["items"][0]["items"] for criterion in discovery["criteria"].values()] == ingredients
    loot = (DATA/"loot_table/entities/sretenie.json").read_text()
    pools = json.loads(loot)["pools"]
    expected = {"tears-of-ink:pigment": (16, 28, 1.0),
                "tears-of-ink:raw_pale_metal": (8, 12, 1.0),
                "tears-of-ink:raw_ink_metal": (4, 8, 0.4)}
    actual = {}
    for pool in pools:
        assert pool["rolls"] == 1 and len(pool["entries"]) == 1
        conditions = pool["conditions"]
        assert {"condition": "minecraft:killed_by_player"} in conditions
        chance = next((c["chance"] for c in conditions if c["condition"] == "minecraft:random_chance"), 1.0)
        entry = pool["entries"][0]
        count = entry["functions"][0]["count"]
        actual[entry["name"]] = (count["min"], count["max"], chance)
    assert len(pools) == 3 and actual == expected, actual
    assert all(item not in loot for item in ITEMS)
    for i,item in enumerate(ITEMS):
        model = json.loads((ASSETS/f"models/item/{item}.json").read_bytes())
        assert model["textures"]["layer0"] == f"tears-of-ink:item/{item}"
        keys.add(f"item.tears-of-ink.{item}")
        if i < 5:
            keys.add(f"diary.tears-of-ink.entry.collection_{item}.title")
            keys.add(f"diary.tears-of-ink.entry.collection_{item}.text")
    for language in LANG:
        assert all(language.get(key) for key in keys), keys - language.keys()
    print("Sretenie atlas, clips, audio, localization, recipe and loot match the shipped sources")


if __name__ == "__main__":
    main()
