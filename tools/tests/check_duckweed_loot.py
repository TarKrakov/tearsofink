"""Keep duckweed harvest player-only without changing the shears or manual drop rate."""
import json
from pathlib import Path

path = Path("src/main/resources/data/tears-of-ink/loot_table/blocks/duckweed.json")
table = json.loads(path.read_text())
assert table["type"] == "minecraft:block"
assert len(table["pools"]) == 1
pool = table["pools"][0]
assert pool["rolls"] == 1 and pool["bonus_rolls"] == 0
assert len(pool["entries"]) == 1
entry = pool["entries"][0]
assert entry["type"] == "minecraft:alternatives"
assert entry["children"] == [
    {"type": "minecraft:item", "name": "tears-of-ink:duckweed",
     "conditions": [{"condition": "minecraft:match_tool",
                     "predicate": {"items": "minecraft:shears"}}]},
    {"type": "minecraft:item", "name": "tears-of-ink:duckweed_pods",
     "conditions": [{"condition": "minecraft:entity_properties",
                     "entity": "this", "predicate": {"type": "minecraft:player"}},
                    {"condition": "minecraft:random_chance", "chance": 0.5}]}
]
print("Duckweed: shears unchanged, 50% manual pod harvest, no unsupported-vine pod drops")
