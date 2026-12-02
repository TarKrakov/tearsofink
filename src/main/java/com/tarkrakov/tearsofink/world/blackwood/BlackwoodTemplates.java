package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

final class BlackwoodTemplates {
    enum Kind {
        WALL("blackwood_wall", 11, 6, 32, 36, 18, 11010, 34,
                "96db03f379af99bb862cfe196f7d0fcfed3ac2dc6e623172c8366437b81b6324"),
        CORNER("blackwood_wall_corner", 6, 0, 52, 43, 52, 29517, 79,
                "1425d9d9278ef8f7ce46555dc44a09356f89bba3169058da5115fa373e24c78c"),
        GATE("blackwood_gate", 8, 6, 81, 36, 23, 23130, 78,
                "c6221445b25e2452f87601b22dc1dc978a787c20e0d341f0e44fc8ca6f164d4e");

        final String name, hash;
        final int offsetX, offsetZ, width, height, depth, blocks, lanterns;

        Kind(String name, int offsetX, int offsetZ, int width, int height, int depth, int blocks, int lanterns, String hash) {
            this.name = name;
            this.offsetX = offsetX;
            this.offsetZ = offsetZ;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.blocks = blocks;
            this.lanterns = lanterns;
            this.hash = hash;
        }
    }

    record Cell(int y, BlockState[] states, CompoundTag entity, boolean closingGrate) {
        BlockState state(Rotation rotation) { return states[rotation.ordinal()]; }
    }

    record Column(List<Cell> cells) {
        int bottom() { return cells.getFirst().y(); }
    }

    private final Map<Kind, Map<Long, Column>> templates = new java.util.EnumMap<>(Kind.class);

    BlackwoodTemplates() {
        for (Kind kind : Kind.values()) templates.put(kind, load(kind));
    }

    Column at(Kind kind, int x, int z) { return templates.get(kind).get(key(x, z)); }

    static long key(int x, int z) { return ((long) x << 32) | (z & 0xFFFFFFFFL); }

    static boolean closingGrate(int x, int y, int z) {
        return x >= 33 && x <= 47 && y >= 0 && y <= 5 && (z == 7 || z == 16);
    }

    private static Map<Long, Column> load(Kind kind) {
        try (var stream = BlackwoodTemplates.class.getResourceAsStream("/data/tears-of-ink/structure/" + kind.name + ".nbt")) {
            if (stream == null) throw new IOException("Missing template " + kind.name);
            byte[] original = stream.readAllBytes();
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(original));
            if (!hash.equals(kind.hash)) throw new IOException("Unexpected SHA-256 for " + kind.name);
            var root = NbtIo.readCompressed(new ByteArrayInputStream(original), NbtAccounter.create(16 * 1024 * 1024));
            var palette = root.getList("palette", Tag.TAG_COMPOUND);
            BlockState[][] states = new BlockState[palette.size()][Rotation.values().length];
            for (int i = 0; i < palette.size(); i++) {
                var state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), palette.getCompound(i));
                if (state.isAir()) throw new IOException("Invalid authored state in " + kind.name);
                for (Rotation rotation : Rotation.values()) states[i][rotation.ordinal()] = state.rotate(rotation);
            }
            var columns = new HashMap<Long, List<Cell>>();
            var positions = new java.util.HashSet<BlockPos>();
            var blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            int lanterns = 0, grates = 0;
            for (int i = 0; i < blocks.size(); i++) {
                var block = blocks.getCompound(i);
                var pos = block.getList("pos", Tag.TAG_INT);
                int x = pos.getInt(0) - kind.offsetX, y = pos.getInt(1), z = pos.getInt(2) - kind.offsetZ;
                if (x < 0 || x >= kind.width || y < 0 || y >= kind.height || z < 0 || z >= kind.depth
                        || !positions.add(new BlockPos(x, y, z))) throw new IOException("Invalid cell in " + kind.name);
                var state = states[block.getInt("state")];
                boolean grate = kind == Kind.GATE && closingGrate(x, y, z);
                if (grate) {
                    if (!state[0].is(ModBlocks.BIG_WALL_RESHETKA)) throw new IOException("Invalid gate mask");
                    grates++;
                }
                CompoundTag entity = block.contains("nbt", Tag.TAG_COMPOUND) ? block.getCompound("nbt") : null;
                if (entity != null) {
                    if (!entity.getString("id").equals("tears-of-ink:lantern_beacon") || !state[0].hasBlockEntity()) {
                        throw new IOException("Invalid block entity in " + kind.name);
                    }
                    lanterns++;
                }
                columns.computeIfAbsent(key(x, z), ignored -> new ArrayList<>()).add(new Cell(y, state, entity, grate));
            }
            if (blocks.size() != kind.blocks || lanterns != kind.lanterns || grates != (kind == Kind.GATE ? 180 : 0)) {
                throw new IOException("Unexpected template contents in " + kind.name);
            }
            var result = new HashMap<Long, Column>();
            columns.forEach((key, cells) -> {
                cells.sort(java.util.Comparator.comparingInt(Cell::y));
                result.put(key, new Column(List.copyOf(cells)));
            });
            return Map.copyOf(result);
        } catch (Exception error) {
            throw new IllegalStateException("Cannot load " + kind.name, error);
        }
    }
}
