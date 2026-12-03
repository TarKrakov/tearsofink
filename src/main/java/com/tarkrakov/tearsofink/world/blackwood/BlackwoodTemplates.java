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

public final class BlackwoodTemplates {
    public enum Kind {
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

    private record Template(Column[] columns, byte[] foundation) {}

    private final Template[] templates = new Template[Kind.values().length];

    BlackwoodTemplates() {
        for (Kind kind : Kind.values()) templates[kind.ordinal()] = load(kind);
    }

    Column at(Kind kind, int x, int z) { return templates[kind.ordinal()].columns[x * kind.depth + z]; }

    /** Visits non-air cells in a normalized, unrotated authored slice. */
    public static void visitSlice(Kind kind, BlockPos min, BlockPos max,
                                  java.util.function.BiConsumer<BlockPos, BlockState> visit) {
        Template template = ArenaSources.TEMPLATES.get(kind);
        for (int x = min.getX(); x <= max.getX(); x++) for (int z = min.getZ(); z <= max.getZ(); z++) {
            Column column = template.columns[x * kind.depth + z];
            if (column == null) continue;
            for (Cell cell : column.cells()) {
                if (cell.y >= min.getY() && cell.y <= max.getY())
                    visit.accept(new BlockPos(x, cell.y, z), cell.state(Rotation.NONE));
            }
        }
    }

    private static final class ArenaSources {
        static final Map<Kind, Template> TEMPLATES = Map.of(Kind.GATE, load(Kind.GATE), Kind.WALL, load(Kind.WALL));
    }

    int foundationDistance(BlackwoodPlan.Piece piece, int x, int z) {
        int margin = BlackwoodTerrain.WALL_MARGIN;
        Kind kind = piece.kind();
        if (x < -margin || x >= piece.width() + margin || z < -margin || z >= kind.depth + margin) return margin;
        // The clipped straight panels join a neighbor on each end. Use their end slice for the shoulder.
        int anchor = Math.clamp(x, 0, piece.width() - 1);
        return Math.max(Math.abs(anchor - x), templates[kind.ordinal()].foundation[
                (anchor + piece.first()) * (kind.depth + 2 * margin) + z + margin]);
    }

    static boolean closingGrate(int x, int y, int z) {
        return x >= 33 && x <= 47 && y >= 0 && y <= 5 && (z == 7 || z == 16);
    }

    private static Template load(Kind kind) {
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
            var columns = new HashMap<Integer, List<Cell>>();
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
                columns.computeIfAbsent(x * kind.depth + z, ignored -> new ArrayList<>()).add(new Cell(y, state, entity, grate));
            }
            if (blocks.size() != kind.blocks || lanterns != kind.lanterns || grates != (kind == Kind.GATE ? 180 : 0)) {
                throw new IOException("Unexpected template contents in " + kind.name);
            }
            var result = new Column[kind.width * kind.depth];
            columns.forEach((index, cells) -> {
                cells.sort(java.util.Comparator.comparingInt(Cell::y));
                result[index] = new Column(List.copyOf(cells));
            });
            return new Template(result, foundation(kind, result));
        } catch (Exception error) {
            throw new IllegalStateException("Cannot load " + kind.name, error);
        }
    }

    private static byte[] foundation(Kind kind, Column[] columns) {
        int margin = BlackwoodTerrain.WALL_MARGIN;
        int depth = kind.depth + 2 * margin;
        var distances = new byte[kind.width * depth];
        java.util.Arrays.fill(distances, (byte) margin);
        for (int x = 0; x < kind.width; x++) for (int z = 0; z < kind.depth; z++) {
            Column column = columns[x * kind.depth + z];
            if (column == null || column.bottom() != 0) continue;
            for (int nx = Math.max(0, x - margin + 1); nx < Math.min(kind.width, x + margin); nx++) {
                for (int nz = z - margin + 1; nz < z + margin; nz++) {
                    int index = nx * depth + nz + margin;
                    distances[index] = (byte) Math.min(distances[index], Math.max(Math.abs(x - nx), Math.abs(z - nz)));
                }
            }
        }
        return distances;
    }
}
