"""Validate shipping diary manifests and the non-shipping Stage D QA pack."""
import json
import re
import struct
from pathlib import Path

from diary_stage_d_fixture import ENTRY, fixture

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / "src/main"
ASSETS = MAIN / "resources/assets"
DIARY = ASSETS / "tears-of-ink/diary"
KEY = r"[a-z0-9][a-z0-9_.-]*"
ID = r"[a-z0-9][a-z0-9_-]{0,63}"
PART = r"[a-z0-9_-]+"
RECIPE = re.compile(r"\[\[([^|\]]+)\|([^\]\r\n]+)\]\]")
PRESENTATIONS = {"narrative", "reference", "bestiary", "document"}
FIELDS = {
    "paragraph": ({"key"}, {"paragraph"}),
    "heading": ({"key"}, {"paragraph"}),
    "divider": (set(), set()),
    "quote": ({"key"}, {"source", "paragraph"}),
    "info": ({"key"}, {"paragraph"}),
    "image": ({"resource"}, {"caption"}),
    "table": ({"headers", "rows"}, set()),
    "schematic": ({"grid", "palette"}, {"caption"}),
}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def strict_json(path):
    def pairs(items):
        result = {}
        for key, value in items:
            require(key not in result, f"{path}: duplicate key {key}")
            result[key] = value
        return result

    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=pairs)


def fields(obj, required, optional=()):
    require(isinstance(obj, dict), "expected an object")
    require(required <= obj.keys() <= required.union(optional),
            f"expected {sorted(required)} and optional {sorted(optional)}, got {sorted(obj)}")


def matches(pattern, value):
    return isinstance(value, str) and re.fullmatch(pattern, value) is not None


def markup(text, key):
    for match in RECIPE.finditer(text):
        recipe, label = match.groups()
        require(matches(rf"{PART}(?:/{PART})*", recipe) and label.strip(),
                f"{key}: malformed recipe link {match[0]}")
        recipe_file = MAIN / f"resources/data/tears-of-ink/recipe/{recipe}.json"
        require(recipe_file.is_file(), f"{key}: missing recipe {recipe}")
    clean = RECIPE.sub("", text)
    require("[[" not in clean and "]]" not in clean, f"{key}: unclosed or malformed recipe link")


def translation(langs, key, paragraph=None, *, allow_blank=False):
    require(matches(KEY, key), f"invalid localization key {key!r}")
    for locale, dictionary in langs.items():
        value = dictionary.get(key)
        require(isinstance(value, str), f"{locale}: missing {key}")
        if paragraph is not None:
            parts = value.split("\n")
            require(type(paragraph) is int and 0 <= paragraph < len(parts),
                    f"{locale}: {key} has no paragraph {paragraph}")
            value = parts[paragraph]
        require(allow_blank or value.strip(), f"{locale}: blank {key}")
        markup(value, key)


def png(resource):
    require(matches(rf"{PART}:textures/(?:{PART}/)*{PART}\.png", resource),
            f"expected a local PNG texture ID, got {resource!r}")
    namespace, name = resource.split(":")
    path = ASSETS / namespace / name
    require(path.is_file() and path.resolve().is_relative_to(ASSETS.resolve()), f"missing or unsafe PNG {resource}")
    with path.open("rb") as file:
        header = file.read(24)
    require(header[:16] == b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR" and len(header) == 24,
            f"invalid PNG header for {resource}")
    width, height = struct.unpack(">II", header[16:24])
    require(1 <= width <= 1024 and 1 <= height <= 1024, f"{resource}: dimensions must be in 1..1024")


def schematic(block):
    layers, palette = block["grid"], block["palette"]
    require(isinstance(layers, list) and 1 <= len(layers) <= 16, "expected 1..16 grid rows")
    require(isinstance(palette, dict) and 1 <= len(palette) <= 16, "expected 1..16 palette entries")
    for symbol, style in palette.items():
        require(matches(r"[A-Z0-9]", symbol), f"invalid palette symbol {symbol!r}")
        fields(style, {"color"}, {"sprite"})
        require(matches(r"#[a-fA-F0-9]{6}", style["color"]), f"invalid color for {symbol}")
        if "sprite" in style:
            png(style["sprite"])
    require(matches(r"[.A-Z0-9]{1,16}", layers[0]), "invalid first grid row")
    width = len(layers[0])
    occupied = set()
    for row in layers:
        require(matches(rf"[.A-Z0-9]{{{width}}}", row), f"invalid grid row {row!r}")
        occupied.update(set(row) - {"."})
    require(occupied and occupied <= palette.keys(), "empty schematic or unknown palette symbol")


def table(langs, block):
    headers, rows = block["headers"], block["rows"]
    require(isinstance(headers, list) and 2 <= len(headers) <= 5, "expected 2..5 table columns")
    require(isinstance(rows, list) and 1 <= len(rows) <= 128, "expected 1..128 table rows")
    for row in [headers, *rows]:
        require(isinstance(row, list) and len(row) == len(headers), "table cell count differs from headers")
        for key in row:
            translation(langs, key)


def validate(entry, manifest, langs):
    require(matches(ID, entry), f"invalid entry ID {entry}")
    fields(manifest, {"presentation", "blocks"})
    require(manifest["presentation"] in PRESENTATIONS, "unknown presentation")
    translation(langs, f"diary.tears-of-ink.entry.{entry}.title")
    fallback = "letter.tears-of-ink.invitation" if entry == "collection_invitation" else f"diary.tears-of-ink.entry.{entry}.text"
    translation(langs, fallback, allow_blank=True)
    require(isinstance(manifest["blocks"], list) and manifest["blocks"], "empty or invalid blocks")
    ids = set()
    readable = False
    for block in manifest["blocks"]:
        require(isinstance(block, dict), "expected a block object")
        id_, kind = block.get("id"), block.get("kind")
        require(matches(ID, id_) and id_ not in ids, f"invalid or duplicate block ID: {id_!r}")
        ids.add(id_)
        require(kind in FIELDS, f"{id_}: unknown block kind {kind!r}")
        required, optional = FIELDS[kind]
        fields(block, {"id", "kind"} | required, optional)
        if "paragraph" in block:
            require(type(block["paragraph"]) is int and block["paragraph"] >= 0, f"{id_}: invalid paragraph")
        if "key" in block:
            translation(langs, block["key"], block.get("paragraph"))
        for field in ("caption", "source"):
            if field in block:
                translation(langs, block[field])
        if kind == "image":
            png(block["resource"])
        elif kind == "table":
            table(langs, block)
        elif kind == "schematic":
            schematic(block)
        readable |= kind not in ("heading", "divider")
    require(readable, "entry contains only headings or dividers")


def check_pilots(manifests, langs):
    font = manifests["ascension_font"]
    rule = (MAIN / "java/com/tarkrakov/tearsofink/weapon/forge/AscensionFont.java").read_text()
    rules = {
        "Math.max(Math.abs(dx), Math.abs(dz))", "ring <= 1", "water(level, p)",
        'family(level, p.below(), "scarlet")', 'family(level, p, "pale")',
        "Math.abs(dx) == 2 && Math.abs(dz) == 2",
        'family(level, p.above(), "scarlet")', 'family(level, p.above(2), "scarlet")',
        "dx = -2; dx <= 2", "dz = -2; dz <= 2", "TOTAL = 42",
        "case DAGGER->HunterType.BLOOD", "case CROSSBOW->HunterType.INK", "case PISTOL->HunterType.SPIRE",
        "case BLOOD -> ModItems.CRIMSON_FLOWER", "case INK -> ModItems.HOPE_MOTE", "default -> ModItems.VALOR_SIGIL",
    }
    require(all(fragment in rule for fragment in rules), "Font layout or affinity rules changed: review the diary")
    diagrams = [block for block in font["blocks"] if block["kind"] == "schematic"]
    require([block["id"] for block in diagrams] == ["floor", "water", "pillars-lower", "pillars-upper"], "Font layer order")
    for level, block in enumerate(diagrams, -1):
        expected = []
        for z in range(-2, 3):
            line = ""
            for x in range(-2, 3):
                ring = max(abs(x), abs(z))
                if level == -1:
                    line += "S" if ring <= 1 else "."
                elif level == 0:
                    line += "W" if ring <= 1 else "P"
                else:
                    line += "S" if abs(x) == abs(z) == 2 else "."
            expected.append(line)
        require(block["grid"] == expected, f"Font layer y={level} differs from game rules")
    costs = next(block for block in font["blocks"] if block["kind"] == "table")
    columns = [re.search(rf"{name}_COST\s*=\s*\{{(\d+),\s*(\d+)\}}", rule) for name in ("PIGMENT", "RESOURCE")]
    require(all(columns) and len(costs["rows"]) == 2, "Font tier count changed")
    for index, row in enumerate(costs["rows"], 1):
        for dictionary in langs.values():
            expected = [column.group(index) for column in columns]
            require(re.findall(r"\d+", dictionary[row[1]]) == expected, "Font price differs from game rules")
    references = [block for block in font["blocks"] if block.get("key") == "diary.tears-of-ink.entry.ascension_font.text"]
    require([block["paragraph"] for block in references] == [0, 1, 2], "Font legacy prose must be shown in order")
    for dictionary in langs.values():
        require(len(dictionary[references[0]["key"]].split("\n")) == len(references), "Font original has new paragraphs")
    letter = manifests["collection_invitation"]["blocks"]
    for locale, dictionary in langs.items():
        original = dictionary["letter.tears-of-ink.invitation"].split("\n")
        require(all(block.get("key") == "letter.tears-of-ink.invitation" for block in letter), "Letter must use original words")
        require([original[block["paragraph"]] for block in letter] == [line for line in original if line],
                f"{locale}: letter wording, order or signature changed")


def check_prestige(manifests, langs):
    titles = {"orion": "Клинок Надежды", "berengar": "Несокрушимый", "azatoth": "Посвящённый"}
    assets = MAIN / "resources/assets/tears-of-ink"
    for boss, title in titles.items():
        trophy = f"{boss}_ascension_trophy"
        memory = f"{boss}_legend_memory"
        entry = f"collection_{trophy}"
        blocks = manifests[entry]["blocks"]
        require([block["kind"] for block in blocks] == ["image", "paragraph", "info"],
                f"{entry}: expected collectible illustration, story and reward")
        require(langs["ru_ru"][f"prestige.tears-of-ink.{boss}.title"] == title,
                f"{boss}: approved title changed")
        for strings in langs.values():
            require(strings[f"diary.tears-of-ink.entry.{entry}.title"] == strings[f"item.tears-of-ink.{trophy}"],
                    f"{entry}: diary title must match the collectible")
            require(strings[f"block.tears-of-ink.{memory}"], f"{memory}: missing anchor name")
        for item in (trophy, memory):
            model = strict_json(assets / f"models/item/{item}.json")
            png(model["textures"]["layer0"].replace(":", ":textures/") + ".png")
        loot = strict_json(MAIN / f"resources/data/tears-of-ink/loot_table/blocks/{memory}.json")
        # Legacy anchors consumed a Memory on placement; reusable anchors do not.
        # Require the exact single-item pool and legacy-only condition to prevent duplication.
        memory_id = f"tears-of-ink:{memory}"
        require(loot["pools"] == [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": memory_id}],
            "conditions": [{
                "condition": "minecraft:block_state_property",
                "block": memory_id,
                "properties": {"reusable": "false"},
            }],
        }], f"{memory}: only legacy anchors must return one corresponding Memory")


def check_rejections(manifest, langs):
    image = {"id": "test", "kind": "image", "resource": "https://example.com/image.png"}
    for illegal in [
        image,
        {**image, "resource": "tears-of-ink:textures/gui/../image.png"},
        {**image, "resource": "tears-of-ink:textures/gui/diary/missing.png"},
        {"id": "missing", "kind": "paragraph", "key": "diary.missing"},
        {**manifest["blocks"][0]},
        {"id": "bad-table", "kind": "table", "headers": [f"diary.tears-of-ink.entry.{ENTRY}.title"] * 2,
         "rows": [[f"diary.tears-of-ink.entry.{ENTRY}.text"]]},
    ]:
        invalid = {**manifest, "blocks": [*manifest["blocks"], illegal]}
        try:
            validate(ENTRY, invalid, langs)
        except ValueError:
            continue
        raise AssertionError(f"unexpectedly accepted invalid diary block {illegal}")


def main():
    langs = {locale: strict_json(ASSETS / f"tears-of-ink/lang/{locale}.json") for locale in ("en_us", "ru_ru")}
    manifests = {}
    for path in sorted(DIARY.glob("*.json")):
        try:
            manifests[path.stem] = strict_json(path)
            validate(path.stem, manifests[path.stem], langs)
        except (ValueError, KeyError, TypeError) as error:
            raise SystemExit(f"{path.relative_to(ROOT)}: {error}") from error
    require(ENTRY not in manifests, "QA fixture must stay outside the release assets")
    for locale, dictionary in langs.items():
        require(not any(f".{ENTRY}." in key for key in dictionary), f"{locale}: QA translations shipped in release")
        for key, value in dictionary.items():
            if key.startswith("diary.tears-of-ink.") and ("[[" in value or "]]" in value):
                markup(value, key)
    check_pilots(manifests, langs)
    check_prestige(manifests, langs)
    manifest, fixture_langs = fixture()
    validate(ENTRY, manifest, fixture_langs)
    check_rejections(manifest, fixture_langs)
    for locale, dictionary in fixture_langs.items():
        words = sum(len(dictionary[block["key"]].split()) for block in manifest["blocks"] if block["kind"] == "paragraph")
        require(1500 <= words <= 3000, f"{locale}: stress-test length is {words} words")
    print(f"Diary: {len(manifests)} manifests, both locales, QA pack, Font parity")


if __name__ == "__main__":
    main()
