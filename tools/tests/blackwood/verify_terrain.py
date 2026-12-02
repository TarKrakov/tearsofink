#!/usr/bin/env python3
"""Read-only checks on a saved Ink Lands world after force-loading the five approaches.

Requires nbtlib. For each gate, load both the outer road beyond the junction and
the entire approach up to the arena before saving. See verify_geometry.py for
the separate in-game checks of template state, orientation and block entities.
"""

import argparse
from collections import Counter, deque
from functools import lru_cache
import io
from pathlib import Path
import zlib

import nbtlib

AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
ROAD = {"tears-of-ink:ashen_path", "tears-of-ink:pale_planks"}
PLANTS = {"short_grass", "tall_grass", "pale_grass", "tall_pale_grass", "scarlet_grass",
          "tall_scarlet_grass", "ink_grass", "tall_ink_grass", "shore_reed", "tall_shore_reed",
          "tearbloom"}
NEIGHBORS = ((1, 0), (-1, 0), (0, 1), (0, -1))


def offset(x, z, rotation):
    return ((x, z), (-z, x), (-x, -z), (z, -x))[rotation]


class World:
    def __init__(self, path):
        self.region = path / "dimensions/tears-of-ink/ink_lands/region"

    @lru_cache(maxsize=256)
    def sections(self, cx, cz):
        path = self.region / f"r.{cx >> 5}.{cz >> 5}.mca"
        with path.open("rb") as region:
            region.seek(4 * ((cz & 31) * 32 + (cx & 31)))
            location = int.from_bytes(region.read(4), "big") >> 8
            if location == 0:
                raise ValueError(f"Generate chunk [{cx}, {cz}] before checking terrain")
            region.seek(location * 4096)
            size = int.from_bytes(region.read(4), "big")
            if region.read(1) != b"\x02":
                raise ValueError(f"Expected a zlib-compressed chunk in {path.name}")
            chunk = nbtlib.File.parse(io.BytesIO(zlib.decompress(region.read(size - 1))))
        result = {}
        for section in chunk["sections"]:
            if "block_states" not in section:
                continue
            states = section["block_states"]
            palette = [(str(state["Name"]), str(state.get("Properties", {}).get("half", ""))) for state in states["palette"]]
            bits = max(4, (len(palette) - 1).bit_length())
            result[int(section["Y"])] = (palette, tuple(map(int, states.get("data", ()))), bits)
        return result

    def state(self, x, y, z):
        section = self.sections(x >> 4, z >> 4).get(y >> 4)
        if section is None:
            return "minecraft:air", ""
        palette, data, bits = section
        if not data:
            return palette[0]
        cell = (y & 15) * 256 + (z & 15) * 16 + (x & 15)
        entry, lane = divmod(cell, 64 // bits)
        return palette[(data[entry] >> (lane * bits)) & ((1 << bits) - 1)]


def verify_gate(world, piece, gate):
    _, ox, base, oz, _, _, rotation = map(int, piece)
    number, join_x, join_y, join_z = map(int, gate)
    floor = base - 1
    walkable = set()
    orphans = Counter()
    for z in range(join_z - 6, 0):
        for x in range(min(9, join_x - 17), max(71, join_x + 17) + 1):
            dx, dz = offset(x, z, rotation)
            wx, wz = ox + dx, oz + dz
            for y in range(min(floor, join_y) - 3, max(floor, join_y) + 4):
                if world.state(wx, y, wz)[0] in ROAD and all(
                    world.state(wx, y + dy, wz)[0] in AIR for dy in (1, 2)
                ):
                    walkable.add((x, z, y))
            # Inspect the arena crest and shoulders, including a tree-height band above the cut.
            if z < -48 or not 9 <= x <= 71:
                continue
            for y in range(floor - 15, floor + 57):
                name, half = world.state(wx, y, wz)
                if name.split(":")[1] not in PLANTS:
                    continue
                below, below_half = world.state(wx, y - 1, wz)
                supported = below not in AIR
                if half == "upper":
                    supported = (below, below_half) == (name, "lower")
                if half == "lower":
                    supported &= world.state(wx, y + 1, wz) == (name, "upper")
                if not supported:
                    orphans[name] += 1
    start = (40, -8, floor)
    visited = {start} if start in walkable else set()
    queue = deque(visited)
    while queue:
        x, z, y = queue.popleft()
        for dx, dz in NEIGHBORS:
            for dy in (-1, 0, 1):
                neighbor = (x + dx, z + dz, y + dy)
                if neighbor in walkable and neighbor not in visited:
                    visited.add(neighbor)
                    queue.append(neighbor)
    reaches_road = any(z < join_z for _, z, _ in visited)
    print(f"Gate {number + 1} reaches outer road={reaches_road}, unsupported plants={dict(orphans)}")
    if not reaches_road or orphans:
        raise AssertionError(f"Terrain check failed at gate {number + 1}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", type=Path)
    world_path = parser.parse_args().world
    plan = nbtlib.load(world_path / "data/tearsofink_blackwood_wall.dat")
    world = World(world_path)
    gates = [entry for entry in plan["Pieces"] if "Gate" in entry]
    if len(gates) != 5:
        raise AssertionError("Expected five stored gates")
    for gate in gates:
        verify_gate(world, gate["Piece"], gate["Gate"])


if __name__ == "__main__":
    main()
