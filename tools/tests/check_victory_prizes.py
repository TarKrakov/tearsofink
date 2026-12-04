"""Guard the approved Sanctuary resource tables and victory-only entitlement hook."""
import json
from pathlib import Path

root = Path("src/main/resources/data/tears-of-ink/loot_table/gameplay")
expected = {
    "orion_trial": {"pigment": (6, 8), "asphoda": (12, 16), "raw_pale_metal": (8, 12), "ink": (4, 6), "blood_clot": (4, 6)},
    "berengar_trial": {"pigment": (8, 10), "asphoda": (8, 12), "raw_ink_metal": (3, 5), "ink": (12, 18), "blood_clot": (6, 10)},
}
for trial, amounts in expected.items():
    table = json.loads((root / f"victory_prize_{trial}.json").read_text())
    assert table["type"] == "minecraft:gift"
    actual = {}
    bonus = []
    guaranteed = []
    for pool in table["pools"]:
        assert pool["rolls"] == 1 and len(pool["entries"]) == 1
        entry = pool["entries"][0]
        assert entry["type"] == "minecraft:item"
        name = entry["name"].removeprefix("tears-of-ink:")
        if "conditions" in pool:
            assert pool["conditions"] == [{"condition": "minecraft:random_chance", "chance": 0.1}]
            assert name == "ink_echo" and "functions" not in entry
            bonus.append(name)
        elif "functions" not in entry:
            assert pool == {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "tears-of-ink:azatoth_test_relic"}]}
            guaranteed.append(name)
        else:
            assert name not in actual and len(entry["functions"]) == 1
            fn = entry["functions"][0]
            assert fn["function"] == "minecraft:set_count" and fn["count"]["type"] == "minecraft:uniform"
            actual[name] = (fn["count"]["min"], fn["count"]["max"])
    assert actual == amounts
    assert bonus == (["ink_echo"] if trial == "berengar_trial" else [])
    assert guaranteed == (["azatoth_test_relic"] if trial == "orion_trial" else [])
print("Victory prize tables match approved resources and Orion's guaranteed Azatoth relic.")
