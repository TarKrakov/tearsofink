"""Regression check for the approved Thirsty and Troll death loot."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LOOT = ROOT / "src/main/resources/data/tears-of-ink/loot_table/entities"
EXPECTED = {
    "thirsty": {
        "tears-of-ink:ink": (3, 5, 1),
        "tears-of-ink:blood_clot": (1, 2, 1),
        "minecraft:bone": (4, 7, 1),
    },
    "troll": {
        "tears-of-ink:blood_clot": (8, 14, 1),
        "minecraft:leather": (3, 5, 1),
        "tears-of-ink:pigment": (1, 1, 0.2),
    },
}
for mob, expected in EXPECTED.items():
    table = json.loads((LOOT / f"{mob}.json").read_text(encoding="utf-8"))
    assert table["type"] == "minecraft:entity", mob
    assert table["random_sequence"] == f"tears-of-ink:entities/{mob}", mob
    actual = {}
    for pool in table["pools"]:
        assert pool["rolls"] == 1 and len(pool["entries"]) == 1, mob
        conditions = pool["conditions"]
        assert conditions[0] == {"condition": "minecraft:killed_by_player"}, mob
        assert len(conditions) in (1, 2), mob
        chance = 1
        if len(conditions) == 2:
            assert conditions[1]["condition"] == "minecraft:random_chance", mob
            chance = conditions[1]["chance"]
        entry = pool["entries"][0]
        assert entry["type"] == "minecraft:item", mob
        assert entry["name"] not in actual, mob
        functions = entry.get("functions", [])
        low = high = 1
        if functions:
            assert len(functions) == 1, mob
            assert functions[0]["function"] == "minecraft:set_count", mob
            count = functions[0]["count"]
            assert count["type"] == "minecraft:uniform", mob
            low, high = count["min"], count["max"]
        actual[entry["name"]] = (low, high, chance)
    assert actual == expected, (mob, actual, expected)
print("Thirsty and Troll death loot: OK")
