"""Generate an opt-in resource pack for Stage D QA. It has no unlock logic."""
import argparse
import json
from pathlib import Path

ENTRY = "legend_layout_fixture"
PREFIX = f"diary.tears-of-ink.entry.{ENTRY}."

TOPICS = [
    ("абзацы", "paragraphs"), ("заголовки", "headings"), ("строки", "lines"),
    ("поля", "margins"), ("развороты", "spreads"), ("листы", "pages"),
    ("переносы", "wrapping"), ("границы", "boundaries"), ("подписи", "captions"),
    ("сноски", "notes"), ("цитаты", "quotes"), ("пробелы", "spaces"),
    ("разделители", "dividers"), ("иллюстрации", "illustrations"),
    ("отступы", "indents"), ("метки", "markers"), ("плашки", "callouts"),
    ("таблицы", "tables"), ("колонки", "columns"), ("ячейки", "cells"),
    ("цвета", "colors"), ("слои", "layers"), ("масштабы", "scales"),
    ("размеры", "dimensions"), ("шрифты", "fonts"), ("языки", "languages"),
    ("группы", "groups"), ("позиции", "positions"), ("закладки", "bookmarks"),
    ("переходы", "transitions"), ("градиенты", "gradients"), ("ссылки", "links"),
]

PROSE = (
    "Проверка {number}: {topic}. Этот абзац заполняет место на листе, чтобы проверить, "
    "где закончится строка при изменении размера окна. Прочитайте её целиком, затем переверните страницу "
    "и убедитесь, что следующее предложение идёт в ожидаемом порядке. На соседнем листе могут быть другие поля. "
    "Если окно стало уже, попробуйте прокрутить текст до предыдущей строки и вновь вернуться сюда. "
    "В конце сделайте паузу и отметьте номер проверки.",
    "Check {number}: {topic}. This paragraph occupies part of a page so we can see where a line ends "
    "after the window is resized. Read the line in full, turn the page and check that the next sentence "
    "comes in the expected order. The facing page can have different margins. If the window has grown "
    "narrower, scroll to the previous line and then return here. At the end, pause and record the check number.",
)

LABELS = {
    "title": ("Проверка вёрстки Дневника", "Diary layout test"),
    "text": ("Техническая фикстура листания.", "Technical pagination fixture."),
    "titlecard": ("Контрольный образец", "Control sample"),
    "sample": ("«Сверьте номер листа и прочитайте подпись.»", "“Check the page number and read the caption.”"),
    "source": ("— Инструкция к проверке", "— Test instructions"),
    "caption": ("Тестовое изображение · проверка подписи", "Test image · caption check"),
    "recipes": (
        "Проверьте подсказки: [[ink_anvil|крафт]], [[pale_planks|бесформенный крафт]], [[spire_hunter_helmet|ковка]], [[tearbloom_brew|алхимия]].",
        "Check tooltips: [[ink_anvil|crafting]], [[pale_planks|shapeless crafting]], [[spire_hunter_helmet|forging]], [[tearbloom_brew|alchemy]].",
    ),
}


def fixture():
    def block(id_, kind, **fields):
        return {"id": id_, "kind": kind, **fields}

    blocks = [
        block("subtitle", "heading", key=PREFIX + "titlecard"),
        block("sample", "quote", key=PREFIX + "sample", source=PREFIX + "source"),
        block("separator", "divider"),
        block("image", "image", resource="tears-of-ink:textures/gui/diary/temporary_pale_owl.png", caption=PREFIX + "caption"),
        block("recipes", "info", key=PREFIX + "recipes"),
    ]
    langs = [{PREFIX + key: values[i] for key, values in LABELS.items()} for i in range(2)]
    for number, topics in enumerate(TOPICS, 1):
        key = PREFIX + f"part_{number:02}"
        blocks.append(block(f"part-{number:02}", "paragraph", key=key))
        for index, template in enumerate(PROSE):
            langs[index][key] = template.format(number=number, topic=topics[index])
    return {"presentation": "narrative", "blocks": blocks}, dict(zip(("ru_ru", "en_us"), langs))


def write_pack(destination):
    def write(path, data):
        file = destination / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    manifest, langs = fixture()
    write("pack.mcmeta", {"pack": {"pack_format": 34, "description": "Diary Stage D QA (no unlocks)"}})
    write(f"assets/tears-of-ink/diary/{ENTRY}.json", manifest)
    for locale, dictionary in langs.items():
        write(f"assets/tears-of-ink/lang/{locale}.json", dictionary)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination", type=Path)
    write_pack(parser.parse_args().destination)
