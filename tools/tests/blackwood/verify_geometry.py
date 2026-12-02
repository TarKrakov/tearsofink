#!/usr/bin/env python3
"""Check the authored templates and a complete set of in-game Blackwood diagnostics."""

import argparse
import hashlib
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[3]
STRUCTURES = ROOT / "src/main/resources/data/tears-of-ink/structure"
HASHES = {
    "blackwood_wall.nbt": "96db03f379af99bb862cfe196f7d0fcfed3ac2dc6e623172c8366437b81b6324",
    "blackwood_wall_corner.nbt": "1425d9d9278ef8f7ce46555dc44a09356f89bba3169058da5115fa373e24c78c",
    "blackwood_gate.nbt": "c6221445b25e2452f87601b22dc1dc978a787c20e0d341f0e44fc8ca6f164d4e",
}
GEOMETRY = re.compile(
    r"Blackwood geometry (gate|corner) (\d+) checked=(\d+) differences=(\d+) "
    r"unloaded=(\d+) grates=(\d+) lanterns=(\d+)"
)


def verify_templates():
    for name, expected in HASHES.items():
        digest = hashlib.sha256((STRUCTURES / name).read_bytes()).hexdigest()
        if digest != expected:
            raise AssertionError(f"{name} SHA-256 {digest}, expected {expected}")


def verify_log(path, opened):
    results = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        match = GEOMETRY.search(line)
        if match is None:
            continue
        kind, number, *counts = match.groups()
        results[kind, int(number)] = tuple(int(value) for value in counts)
    expected = {}
    if not opened:
        for number in range(1, 5):
            expected["corner", number] = (29517, 0, 0, 0, 79)
    for number in range(1, 6):
        expected["gate", number] = (23130, 0, 0, 0 if opened else 180, 78)
    for key, counts in expected.items():
        if results.get(key) != counts:
            raise AssertionError(f"{path.name} {key} {results.get(key)}, expected {counts}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("logs", nargs="*", type=Path)
    parser.add_argument("--opened", action="store_true", help="check five opened gates after a world victory")
    options = parser.parse_args()
    verify_templates()
    for log in options.logs:
        verify_log(log, options.opened)
    print(f"Three original templates and {len(options.logs)} server log(s) verified")


if __name__ == "__main__":
    main()
