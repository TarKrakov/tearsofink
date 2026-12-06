package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModBiomes;
import com.tarkrakov.tearsofink.world.RoadTerrain;
import com.tarkrakov.tearsofink.world.TempleNetwork;
import com.tarkrakov.tearsofink.world.herald.BloodHerald;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tarkrakov.tearsofink.world.blackwood.BlackwoodTemplates.Kind;

public final class BlackwoodPlan {
    static final int VERSION = 1;
    static final int ARENA_BACK = -34;
    static final int ARENA_HALF = 24;
    static final int ROAD_JOIN = -74;
    static final int INNER_END = 45;
    private static final Rotation[] TURNS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    record Piece(Kind kind, BlockPos origin, int first, int width, Rotation rotation) {
        BlockPos at(int x, int y, int z) { return origin.offset(turn(new BlockPos(x, y, z), rotation)); }

        BlockPos local(int x, int z) {
            int dx = x - origin.getX(), dz = z - origin.getZ();
            return switch (rotation) {
                case NONE -> new BlockPos(dx, 0, dz);
                case CLOCKWISE_90 -> new BlockPos(dz, 0, -dx);
                case CLOCKWISE_180 -> new BlockPos(-dx, 0, -dz);
                case COUNTERCLOCKWISE_90 -> new BlockPos(-dz, 0, dx);
            };
        }

        BlackwoodTemplates.Column column(BlackwoodTemplates templates, BlockPos local) {
            int x = local.getX(), z = local.getZ();
            if (x < 0 || x >= width || z < 0 || z >= kind.depth) return null;
            return templates.at(kind, x + first, z);
        }

        Bounds bounds(int x0, int z0, int x1, int z1) {
            var a = at(x0, 0, z0);
            var b = at(x1, 0, z1);
            return new Bounds(Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()));
        }
    }

    record Bounds(int minX, int minZ, int maxX, int maxZ) {
        boolean intersects(Bounds other) {
            return minX <= other.maxX && maxX >= other.minX && minZ <= other.maxZ && maxZ >= other.minZ;
        }

        Bounds expand(int by) {
            return new Bounds(minX - by, minZ - by, maxX + by, maxZ + by);
        }

        boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    public record Gate(int road, Piece piece, int joinX, int joinY, int joinZ) {
        public BlockPos front() { return piece.at(40, 0, -9); }
        public BlockPos center() { return piece.at(40, 0, 11); }
        public BlockPos landing() { return piece.at(40, 0, -7); }
        public BlockPos launch() { return piece.at(40, 30, 6); }
        public Direction outward() { return piece.rotation.rotate(Direction.NORTH); }
        boolean entrance(Vec3 pos) {
            BlockPos local = piece.local(Mth.floor(pos.x), Mth.floor(pos.z));
            return Math.abs(local.getX() - 40) <= 5 && local.getZ() >= -9 && local.getZ() <= 7
                    && pos.y >= front().getY() - 1 && pos.y <= front().getY() + 38;
        }
        public boolean arena(BlockPos pos) {
            var p = piece.local(pos.getX(), pos.getZ());
            return Math.abs(p.getX() - 40) <= ARENA_HALF && p.getZ() >= ARENA_BACK && p.getZ() <= -2
                    && pos.getY() >= front().getY() - 5 && pos.getY() <= front().getY() + 42;
        }
        public boolean trigger(BlockPos pos) {
            var p = piece.local(pos.getX(), pos.getZ());
            return Math.abs(p.getX() - 40) <= 11 && p.getZ() >= -23 && p.getZ() <= -4
                    && Math.abs(pos.getY() - front().getY()) <= 3;
        }

        /** Floor local to the approach. At the outer endpoint it matches the existing road profile. */
        int floor(int x, int z, int natural) {
            int y = piece.origin.getY() - 1;
            if (z >= 0 && z <= 22) return Math.abs(x - 40) <= (z >= 8 && z <= 15 ? 8 : 6) ? y : Integer.MIN_VALUE;
            if (z > 22 && z <= INNER_END && Math.abs(x - 40) <= 4) {
                int reach = z - 22;
                return y + Mth.clamp(natural - y, -reach / 3, reach / 3);
            }
            if (z < 0 && z >= ARENA_BACK && Math.abs(x - 40) <= ARENA_HALF) return y;
            if (z >= ARENA_BACK || z < joinZ) return Integer.MIN_VALUE;
            double t = approachProgress(z);
            double axis = approachAxis(t);
            if (Math.abs(x - axis) > 3.2) return Integer.MIN_VALUE;
            return (int) Math.round(Mth.lerp(t, y, joinY));
        }

        double approachProgress(int z) {
            return (double) (ARENA_BACK - z) / (ARENA_BACK - joinZ);
        }

        double approachAxis(double t) { return Mth.lerp(t * t, 40, joinX); }
    }

    private record Road(int road, int side, int center, double distance, double joinDistance) {
        Road(int road, int side, int center, double distance) {
            this(road, side, center, distance, Double.NaN);
        }
    }
    private record Square(int x, int z, int half, List<Road> roads, double score) {
        BlockPos corner(int side) { return new BlockPos(x, 0, z).offset(turn(new BlockPos(-half, 0, -half), TURNS[side])); }
    }
    private record Draft(Kind kind, BlockPos origin, int first, int width, Rotation rotation, Road road) {}

    private final int x, z, half;
    private final boolean graded;
    private final List<Piece> pieces;
    private final List<Gate> gates;
    private final Map<Long, List<Piece>> piecesByChunk;
    private final Map<Long, List<Gate>> approachesByChunk;
    private final Map<Long, List<BlockPos>> gratesByChunk;

    private BlackwoodPlan(int x, int z, int half, List<Piece> pieces, List<Gate> gates, boolean graded) {
        this.x = x;
        this.z = z;
        this.half = half;
        this.graded = graded;
        this.pieces = List.copyOf(pieces);
        validateLoop();
        this.gates = gates.stream().sorted(Comparator.comparingInt(Gate::road)).toList();
        var indexedPieces = new HashMap<Long, List<Piece>>();
        var indexedGates = new HashMap<Long, List<Gate>>();
        for (Piece piece : pieces) {
            var bounds = piece.bounds(0, 0, piece.width - 1, piece.kind.depth - 1);
            index(indexedPieces, piece, bounds.expand(graded ? BlackwoodTerrain.WALL_MARGIN : 1));
        }
        for (Gate gate : gates) {
            int low = Math.min(40 - ARENA_HALF, gate.joinX - 6), high = Math.max(40 + ARENA_HALF, gate.joinX + 6);
            var bounds = gate.piece.bounds(low, gate.joinZ, high, INNER_END);
            index(indexedGates, gate, bounds.expand(graded ? BlackwoodTerrain.ARENA_MARGIN + BlackwoodTerrain.PLANT_MARGIN : 1));
        }
        indexedPieces.replaceAll((key, value) -> List.copyOf(value));
        indexedGates.replaceAll((key, value) -> List.copyOf(value));
        piecesByChunk = Map.copyOf(indexedPieces);
        approachesByChunk = Map.copyOf(indexedGates);
        var grates = new HashMap<Long, List<BlockPos>>();
        for (var gate : gates) {
            for (int gx = 33; gx <= 47; gx++) for (int y = 0; y <= 5; y++) for (int gz : new int[]{7, 16}) {
                var pos = gate.piece.at(gx, y, gz);
                grates.computeIfAbsent(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4), ignored -> new ArrayList<>()).add(pos);
            }
        }
        grates.replaceAll((key, value) -> List.copyOf(value));
        gratesByChunk = Map.copyOf(grates);
    }

    private void validateLoop() {
        int cursor = 0;
        for (int side = 0; side < 4; side++) {
            var corner = pieces.get(cursor++);
            BlockPos expected = new BlockPos(x, 0, z).offset(turn(new BlockPos(-half, 0, -half), TURNS[side]));
            if (corner.kind != Kind.CORNER || corner.rotation != TURNS[side] || !corner.origin.atY(0).equals(expected)
                    || corner.first != 0 || corner.width != Kind.CORNER.width) throw new IllegalArgumentException("Invalid Blackwood corner " + side);
            int along = Kind.CORNER.width;
            while (cursor < pieces.size() && pieces.get(cursor).kind != Kind.CORNER) {
                var piece = pieces.get(cursor++);
                var local = corner.local(piece.origin.getX(), piece.origin.getZ());
                int transverse = piece.kind == Kind.GATE ? -1 : 2;
                if (piece.rotation != corner.rotation || local.getX() != along || local.getZ() != transverse
                        || piece.kind == Kind.GATE && (piece.first != 0 || piece.width != Kind.GATE.width)) {
                    throw new IllegalArgumentException("Blackwood side has a gap or overlaps at " + piece.origin);
                }
                along += piece.width;
            }
            if (along != 2 * half - Kind.CORNER.width + 1) throw new IllegalArgumentException("Unclosed Blackwood side " + side);
        }
        if (cursor != pieces.size()) throw new IllegalArgumentException("Unexpected fifth side of Blackwood wall");
        for (int i = 0; i < pieces.size(); i++) {
            int y = pieces.get(i).origin.getY();
            int neighbor = pieces.get((i + 1) % pieces.size()).origin.getY();
            if (Math.abs(y - neighbor) > 1) throw new IllegalArgumentException("Unwalkable Blackwood seam at " + pieces.get(i).origin);
        }
    }

    int sampledCoverage(InkLandsLayout layout) {
        int inside = 0, total = 0;
        for (int px = -840; px <= 840; px += 32) for (int pz = -840; pz <= 840; pz += 32) {
            if (layout.pick(px, pz, null) != ModBiomes.INKWOOD) continue;
            total++;
            if (distance(px, pz) < -9) inside++;
        }
        return total == 0 ? 0 : (100 * inside + total / 2) / total;
    }

    public int centerX() { return x; }
    public int centerZ() { return z; }
    public int half() { return half; }
    public List<Gate> gates() { return gates; }

    public Gate nearestGate(double x, double z) {
        return gates.stream().min(Comparator.comparingDouble(gate -> {
            BlockPos front = gate.front();
            return Vec3.atBottomCenterOf(front).distanceToSqr(x, front.getY(), z);
        })).orElseThrow();
    }

    List<Piece> pieces() { return pieces; }
    List<Piece> pieces(long chunk) { return piecesByChunk.getOrDefault(chunk, List.of()); }
    List<Gate> approaches(long chunk) { return approachesByChunk.getOrDefault(chunk, List.of()); }
    boolean graded() { return graded; }
    Map<Long, List<BlockPos>> grates() { return gratesByChunk; }
    Set<Long> affectedChunks() {
        var result = new java.util.HashSet<>(piecesByChunk.keySet());
        result.addAll(approachesByChunk.keySet());
        return result;
    }
    public List<BlockPos> corners() { return pieces.stream().filter(p -> p.kind == Kind.CORNER).map(p -> p.at(12, 0, 12)).toList(); }

    /** Signed distance to the middle of the masonry, negative on the inside. */
    public double distance(double wx, double wz) { return Math.max(Math.abs(wx - x), Math.abs(wz - z)) - (half - 11); }

    private static <T> void index(Map<Long, List<T>> map, T value, Bounds bounds) {
        for (int cx = bounds.minX >> 4; cx <= bounds.maxX >> 4; cx++) {
            for (int cz = bounds.minZ >> 4; cz <= bounds.maxZ >> 4; cz++) {
                map.computeIfAbsent(ChunkPos.asLong(cx, cz), key -> new ArrayList<>()).add(value);
            }
        }
    }

    static BlackwoodPlan create(InkLandsLayout layout, RoadTerrain terrain, TempleNetwork temples, List<Bounds> heralds) {
        Square square = choose(layout, temples, heralds);
        var drafts = new ArrayList<Draft>();
        for (int side = 0; side < 4; side++) {
            Rotation turn = TURNS[side];
            BlockPos corner = square.corner(side);
            drafts.add(new Draft(Kind.CORNER, corner, 0, Kind.CORNER.width, turn, null));
            int cursor = 52;
            for (Road gate : square.roads) {
                if (gate.side != side) continue;
                int start = gate.center - 40;
                straight(drafts, corner, turn, cursor, start);
                drafts.add(new Draft(Kind.GATE, corner.offset(turn(new BlockPos(start, 0, -1), turn)), 0, Kind.GATE.width, turn, gate));
                cursor = start + Kind.GATE.width;
            }
            straight(drafts, corner, turn, cursor, square.half * 2 - 51);
        }

        // Clamp each whole module against the others around the closed loop. A seam is at most one block high.
        int[] preferred = new int[drafts.size()];
        int[][] joins = new int[drafts.size()][];
        for (int i = 0; i < drafts.size(); i++) {
            var draft = drafts.get(i);
            if (draft.road == null) {
                var center = draft.origin.offset(turn(new BlockPos(draft.kind == Kind.CORNER ? 12 : draft.width / 2, 0, 9), draft.rotation));
                preferred[i] = terrain.surface(center.getX(), center.getZ()) + 1;
            } else {
                joins[i] = findJoin(layout, terrain, draft);
                preferred[i] = (int) Math.round(layout.roadHeight(draft.road.road, draft.road.distance, terrain)) + 1;
            }
        }
        int[] heights = smooth(preferred, joins, terrain.level().getMinBuildHeight() + 8, terrain.level().getMaxBuildHeight() - 55);
        // Keep the wall even when roads lie at incompatible heights. Lengthen
        // a steep approach wherever it can safely reconnect before the outpost.
        for (int i = 0; i < drafts.size(); i++) {
            var draft = drafts.get(i);
            if (draft.road == null || Math.abs(heights[i] - 1 - joins[i][1]) <= ARENA_BACK - joins[i][2]) continue;
            joins[i] = extendJoin(layout, terrain, square, draft, temples, heralds, heights[i] - 1, joins[i]);
            if (Math.abs(heights[i] - 1 - joins[i][1]) > ARENA_BACK - joins[i][2]) {
                com.tarkrakov.tearsofink.TearsOfInk.LOGGER.warn(
                        "Blackwood gate {} requires a steep approach at {},{}; keeping the wall",
                        draft.road.road + 1, draft.origin.getX(), draft.origin.getZ());
            }
        }
        var pieces = new ArrayList<Piece>();
        var gates = new ArrayList<Gate>();
        for (int i = 0; i < drafts.size(); i++) {
            var draft = drafts.get(i);
            var piece = new Piece(draft.kind, draft.origin.atY(heights[i]), draft.first, draft.width, draft.rotation);
            pieces.add(piece);
            if (draft.road != null) gates.add(new Gate(draft.road.road, piece, joins[i][0], joins[i][1], joins[i][2]));
        }
        return new BlackwoodPlan(square.x, square.z, square.half, pieces, gates, true);
    }

    /**
     * Keep the original solution on compatible layouts. Road elevations are
     * preferences, not an absolute veto on a mandatory world structure.
     * Enlarge the vertical allowance only when the old intervals conflict.
     */
    static int[] smooth(int[] preferred, int[][] joins, int min, int max) {
        int n = preferred.length;
        int[] allowance = new int[n];
        Arrays.fill(allowance, 17);
        if (!heightIntervalsFit(joins, allowance, min, max, 0)) {
            for (int i = 0; i < n; i++)
                if (joins[i] != null) allowance[i] = Math.max(17, ARENA_BACK - joins[i][2]);
        }
        // An upper bound that permits every gate to meet every legal wall
        // height. The search is finite even on terrain with extreme heights.
        int extra = 0;
        if (!heightIntervalsFit(joins, allowance, min, max, 0)) {
            int upper = 0;
            for (int[] join : joins) if (join != null) {
                int y = join[1] + 1;
                upper = Math.max(upper, Math.max(Math.abs(y - min), Math.abs(y - max)));
            }
            int lower = 0;
            while (lower + 1 < upper) {
                int mid = lower + (upper - lower) / 2;
                if (heightIntervalsFit(joins, allowance, min, max, mid)) upper = mid;
                else lower = mid;
            }
            extra = upper;
        }
        int[] heights = new int[n];
        for (int i = 0; i < n; i++) {
            int low = min, high = max;
            double sum = 0, weight = 0;
            for (int j = 0; j < n; j++) {
                int d = Math.min(Math.abs(i - j), n - Math.abs(i - j));
                if (joins[j] != null) {
                    int reach = allowance[j] + extra + d;
                    low = Math.max(low, joins[j][1] + 1 - reach);
                    high = Math.min(high, joins[j][1] + 1 + reach);
                }
                if (d > 7) continue;
                double w = (8 - d) * (joins[j] == null ? 1 : 8);
                weight += w;
                sum += preferred[j] * w;
            }
            heights[i] = Mth.clamp((int) Math.round(sum / weight), low, high);
        }
        // Both cyclic envelopes change by at most one block per module;
        // their rounded average is continuous around all four corners.
        int[] original = heights.clone();
        for (int i = 0; i < n; i++) {
            int upper = max, lower = min;
            for (int j = 0; j < n; j++) {
                int d = Math.min(Math.abs(i - j), n - Math.abs(i - j));
                upper = Math.min(upper, original[j] + d);
                lower = Math.max(lower, original[j] - d);
            }
            heights[i] = (upper + lower) >> 1;
        }
        return heights;
    }

    private static boolean heightIntervalsFit(int[][] joins, int[] allowance, int min, int max, int extra) {
        for (int i = 0; i < joins.length; i++) {
            int low = min, high = max;
            for (int j = 0; j < joins.length; j++) {
                if (joins[j] == null) continue;
                int d = Math.min(Math.abs(i - j), joins.length - Math.abs(i - j));
                int reach = allowance[j] + extra + d;
                low = Math.max(low, joins[j][1] + 1 - reach);
                high = Math.min(high, joins[j][1] + 1 + reach);
            }
            if (low > high) return false;
        }
        return true;
    }

    private static int[] extendJoin(InkLandsLayout layout, RoadTerrain terrain, Square square, Draft draft,
                                    TempleNetwork temples, List<Bounds> heralds, int floor, int[] original) {
        Road road = draft.road;
        double current = joinAlong(layout, draft.origin, draft.rotation, road);
        double limit = Math.min(layout.outpostDistance(0) - 24, current + 420);
        int[] best = original;
        double bestSlope = (double)Math.abs(floor - original[1]) / Math.max(1, ARENA_BACK - original[2]);
        for (double along = current + 8; along <= limit; along += 8) {
            Road candidate = new Road(road.road, road.side, road.center, road.distance, along);
            if (!approachClear(layout, square, candidate, heralds, temples)) continue;
            var at = localRoad(layout, draft.origin, draft.rotation, road.road, along);
            int[] join = {(int)Math.round(at[0]), (int)Math.round(layout.roadHeight(road.road, along, terrain)),
                    (int)Math.round(at[1])};
            if (join[2] >= original[2]) continue;
            double slope = (double)Math.abs(floor - join[1]) / Math.max(1, ARENA_BACK - join[2]);
            if (slope < bestSlope) { best = join; bestSlope = slope; }
            if (bestSlope <= 1) return best;
        }
        return best;
    }

    private static int[] findJoin(InkLandsLayout layout, RoadTerrain terrain, Draft gate) {
        int road = gate.road.road;
        double along = joinAlong(layout, gate.origin, gate.rotation, gate.road);
        var at = localRoad(layout, gate.origin, gate.rotation, road, along);
        return new int[]{(int) Math.round(at[0]), (int) Math.round(layout.roadHeight(road, along, terrain)), (int) Math.round(at[1])};
    }

    private static double joinAlong(InkLandsLayout layout, BlockPos origin, Rotation turn, Road crossing) {
        if (Double.isFinite(crossing.joinDistance)) return crossing.joinDistance;
        double lo = crossing.distance, hi = lo + 260;
        for (int i = 0; i < 20; i++) {
            double mid = (lo + hi) / 2;
            if (localRoad(layout, origin, turn, crossing.road, mid)[1] > ROAD_JOIN) lo = mid;
            else hi = mid;
        }
        return Math.max(hi, InkLandsLayout.ROAD_END_RADIUS + InkLandsLayout.BROKEN_BRIDGE_LEN + 4);
    }

    /** The wall repeats the four-column masonry motif at 8..11. Full panels retain all authored details. */
    private static void straight(List<Draft> drafts, BlockPos corner, Rotation turn, int from, int to) {
        for (int cursor = from; cursor < to;) {
            int phase = (cursor - 52) & 3;
            int length = to - cursor;
            int first = phase == 0 && length >= 32 ? 0 : 8 + phase;
            int width = Math.min(length, first == 0 ? 32 : 4 - phase);
            drafts.add(new Draft(Kind.WALL, corner.offset(turn(new BlockPos(cursor, 0, 2), turn)), first, width, turn, null));
            cursor += width;
        }
    }

    static List<Bounds> heraldBounds(InkLandsLayout layout,
            net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager structures) {
        var result = new ArrayList<Bounds>();
        var shape = BloodHerald.layout(structures);
        var template = structures.getOrCreate(BloodHerald.TEMPLATE);
        int minX = shape.trunk().getX(), maxX = minX, minZ = shape.trunk().getZ(), maxZ = minZ;
        var settings = BloodHerald.settings();
        var blocks = com.tarkrakov.tearsofink.block.ModBlocks.SCARLET;
        for (var block : List.of(blocks.log(), blocks.wood(), blocks.strippedLog(), blocks.strippedWood(),
                net.minecraft.world.level.block.Blocks.GLOWSTONE, blocks.leaves())) {
            for (var info : template.filterBlocks(BlockPos.ZERO, settings, block)) {
                var pos = info.pos();
                minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
                minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
            }
        }
        for (var pump : shape.pumps()) {
            minX = Math.min(minX, pump.getX()); maxX = Math.max(maxX, pump.getX());
            minZ = Math.min(minZ, pump.getZ()); maxZ = Math.max(maxZ, pump.getZ());
        }
        for (var center : layout.heraldCenters(1340)) {
            int x = center.getX() - shape.trunk().getX(), z = center.getZ() - shape.trunk().getZ();
            result.add(new Bounds(x + minX - 2, z + minZ - 2, x + maxX + 2, z + maxZ + 2));
        }
        return result;
    }

    private static boolean intersectsStrip(Bounds bounds, int x, int z, int half) {
        int inner = half - 23;
        int outer = half + 2;
        return bounds.minX <= x + outer && bounds.maxX >= x - outer && bounds.minZ <= z + outer && bounds.maxZ >= z - outer
                && !(bounds.minX > x - inner && bounds.maxX < x + inner && bounds.minZ > z - inner && bounds.maxZ < z + inner);
    }

    private static Square choose(InkLandsLayout layout, TempleNetwork temples, List<Bounds> heralds) {
        Square best = null;
        int lakeClear = 0, templeClear = 0, heraldClear = 0, roadClear = 0;
        var core = new ArrayList<BlockPos>();
        for (int x = -840; x <= 840; x += 32) for (int z = -840; z <= 840; z += 32) {
            if (layout.pick(x, z, null) == ModBiomes.INKWOOD) core.add(new BlockPos(x, 0, z));
        }
        for (int half = 522; half <= 938; half += 8) {
            for (int x = -216; x <= 216; x += 24) for (int z = -216; z <= 216; z += 24) {
                double lake = Math.abs(Math.max(Math.abs(layout.lakeCenter().getX() - x), Math.abs(layout.lakeCenter().getZ() - z)) - (half - 11));
                if (lake < InkLandsLayout.LAKE_WATER_RADIUS + InkLandsLayout.LAKE_WOBBLE + 14) continue;
                lakeClear++;
                if (temples != null && collides(temples, x, z, half)) continue;
                templeClear++;
                boolean crossesHerald = false;
                for (var herald : heralds) {
                    if (intersectsStrip(herald, x, z, half)) { crossesHerald = true; break; }
                }
                if (crossesHerald) continue;
                heraldClear++;
                var roads = roads(layout, x, z, half);
                if (roads == null) continue;
                var square = new Square(x, z, half, roads, 0);
                roads = fitApproaches(layout, square, heralds, temples);
                if (roads == null) continue;
                roadClear++;
                int outside = 0;
                for (BlockPos p : core) {
                    if (Math.max(Math.abs(p.getX() - x), Math.abs(p.getZ() - z)) > half - 20) outside++;
                }
                double score = outside * 15 + Math.abs(half - 640) * 2 + (Math.abs(x) + Math.abs(z)) * 0.6;
                for (Road r : roads) {
                    var at = layout.roadPoint(r.road, r.distance);
                    var c = new BlockPos(x, 0, z).offset(turn(new BlockPos(-half, 0, -half), TURNS[r.side]));
                    var local = c.offset(turn(new BlockPos(r.center, 0, 11), TURNS[r.side]));
                    score += 1.6 * Math.hypot(local.getX() - at[0], local.getZ() - at[1]);
                    if (layout.nearLake(local.getX(), local.getZ(), InkLandsLayout.LAKE_ZONE_RADIUS + 35)) score += 250;
                }
                if (best == null || score < best.score) best = new Square(x, z, half, roads, score);
            }
        }
        // Keep every formerly successful seed's exact plan. Only failed
        // layouts enter recovery, with more flexible gate fitting.
        if (best == null) {
            best = recover(layout, temples, heralds, false);
            if (best == null) best = recover(layout, temples, heralds, true);
            if (best != null) {
                com.tarkrakov.tearsofink.TearsOfInk.LOGGER.info("Blackwood recovery selected square {},{} half {}",
                        best.x, best.z, best.half);
                return best;
            }
        }
        if (best == null) throw new IllegalStateException("No Blackwood square clears the lake, temples, heralds and five roads (including recovery): "
                + lakeClear + "/" + templeClear + "/" + heraldClear + "/" + roadClear);
        return best;
    }

    /**
     * Recovery only: retain square architecture and all five roads, but don't
     * discard a square just because a gate needs a longer or shifted approach.
     * Critical structures and the major lake stay reserved.
     */
    private static Square recover(InkLandsLayout layout, TempleNetwork temples, List<Bounds> heralds, boolean wide) {
        var candidates = new ArrayList<Square>();
        int shiftLimit = wide ? 336 : 216;
        int step = wide ? 16 : 24;
        var core = new ArrayList<BlockPos>();
        for (int x = -840; x <= 840; x += 32) for (int z = -840; z <= 840; z += 32)
            if (layout.pick(x, z, null) == ModBiomes.INKWOOD) core.add(new BlockPos(x, 0, z));
        for (int half = 522; half <= 938; half += 8) {
            for (int x = -shiftLimit; x <= shiftLimit; x += step) for (int z = -shiftLimit; z <= shiftLimit; z += step) {
                double lake = Math.abs(Math.max(Math.abs(layout.lakeCenter().getX() - x),
                        Math.abs(layout.lakeCenter().getZ() - z)) - (half - 11));
                // Keep the Smolyanoye Lake intact; natural ravines and rivers
                // elsewhere are handled by the masonry/foundation phase.
                if (lake < InkLandsLayout.LAKE_WATER_RADIUS + InkLandsLayout.LAKE_WOBBLE + 14) continue;
                if (temples != null && collides(temples, x, z, half)) continue;
                boolean blocked = false;
                for (var herald : heralds) if (intersectsStrip(herald, x, z, half)) { blocked = true; break; }
                if (blocked) continue;
                var crossings = recoveryCrossings(layout, x, z, half);
                if (crossings == null) continue;
                int outside = 0;
                for (var p : core) if (Math.max(Math.abs(p.getX()-x), Math.abs(p.getZ()-z)) > half-20) outside++;
                double score = outside * 15 + Math.abs(half - 640) * 2 + (Math.abs(x) + Math.abs(z)) * .6;
                candidates.add(new Square(x,z,half,crossings,score));
            }
        }
        candidates.sort(Comparator.comparingDouble(Square::score).thenComparingInt(Square::half)
                .thenComparingInt(Square::x).thenComparingInt(Square::z));
        for (var square : candidates) {
            var fitted = new ArrayList<Road>();
            if (fitRecovery(layout, square, heralds, temples, 0, fitted, wide ? 240 : 160, new java.util.HashSet<>()))
                return new Square(square.x,square.z,square.half,List.copyOf(fitted),square.score);
        }
        return null;
    }

    private static List<Road> recoveryCrossings(InkLandsLayout layout, int x, int z, int half) {
        var result = new ArrayList<Road>();
        // Allow crossings closer to a corner or the first outpost than the
        // original preliminary filter: actual gate and join validation follows.
        for (int road = 0; road < InkLandsLayout.ROADS; road++) {
            double lo = 0, hi = layout.outpostDistance(0) - 25;
            if (squareDistance(layout.roadPoint(road, hi), x, z) < half - 11) return null;
            for (int i = 0; i < 16; i++) {
                double mid = (lo + hi) / 2;
                if (squareDistance(layout.roadPoint(road, mid), x, z) < half - 11) lo = mid;
                else hi = mid;
            }
            if (hi < 470) return null;
            var p = layout.roadPoint(road, hi);
            double dx = p[0] - x, dz = p[1] - z;
            int side = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
            double tangent = switch (side) { case 0 -> dx; case 1 -> dz; case 2 -> -dx; default -> -dz; };
            int center = Mth.clamp(4 * (int) Math.round((tangent + half) / 4), 104, 2 * half - 104);
            result.add(new Road(road, side, center, hi));
        }
        result.sort(Comparator.comparingInt(Road::side).thenComparingInt(Road::center).thenComparingInt(Road::road));
        return result;
    }

    private static boolean fitRecovery(InkLandsLayout layout, Square square, List<Bounds> heralds,
                                       TempleNetwork temples, int index, List<Road> fitted, int maxShift, Set<Long> failed) {
        if (index == square.roads.size()) return true;
        Road road = square.roads.get(index);
        int prior = !fitted.isEmpty() && fitted.getLast().side == road.side ? fitted.getLast().center : -1;
        long state = ((long) index << 32) | (prior & 0xffffffffL);
        if (failed.contains(state)) return false;
        for (int magnitude = 0; magnitude <= maxShift; magnitude += 8) {
            for (int sign = 0; sign < (magnitude == 0 ? 1 : 2); sign++) {
                int center = road.center + (sign == 0 ? magnitude : -magnitude);
                if (center < 104 || center > square.half * 2 - 104) continue;
                if (!fitted.isEmpty()) {
                    var previous = fitted.getLast();
                    if (previous.side == road.side && center - previous.center < Kind.GATE.width + 12) continue;
                }
                var rotation = TURNS[road.side];
                var origin = square.corner(road.side).offset(turn(new BlockPos(center - 40, 0, -1), rotation));
                double start = Math.max(road.distance + 24, InkLandsLayout.ROAD_END_RADIUS + InkLandsLayout.BROKEN_BRIDGE_LEN + 4);
                double limit = Math.min(road.distance + 420, layout.outpostDistance(0) - 24);
                Road chosen = null;
                // Prefer the first valid connection. Longer joins can go
                // around an awkward crossing without moving a temple or gate.
                for (double along = start; along <= limit; along += 8) {
                    var join = localRoad(layout, origin, rotation, road.road, along);
                    if (join[1] > ROAD_JOIN || Math.abs(join[0] - 40) > (ARENA_BACK - join[1]) * 2.35) continue;
                    var candidate = new Road(road.road, road.side, center, road.distance, along);
                    if (approachClear(layout,square,candidate,heralds,temples)) { chosen = candidate; break; }
                }
                if (chosen == null) continue;
                fitted.add(chosen);
                if (fitRecovery(layout,square,heralds,temples,index+1,fitted,maxShift,failed)) return true;
                fitted.removeLast();
            }
        }
        failed.add(state);
        return false;
    }

    private static List<Road> fitApproaches(InkLandsLayout layout, Square square, List<Bounds> heralds, TempleNetwork temples) {
        var fitted = new ArrayList<Road>();
        for (Road road : square.roads) {
            Road chosen = null;
            for (int shift : new int[]{0, -8, 8, -16, 16, -24, 24, -32, 32, -40, 40}) {
                int center = road.center + shift;
                if (center < 104 || center > square.half * 2 - 104) continue;
                if (!fitted.isEmpty()) {
                    var previous = fitted.getLast();
                    if (previous.side == road.side && center - previous.center < Kind.GATE.width + 12) continue;
                }
                var candidate = new Road(road.road, road.side, center, road.distance);
                if (approachClear(layout, square, candidate, heralds, temples)) {
                    chosen = candidate;
                    break;
                }
            }
            if (chosen == null) return null;
            fitted.add(chosen);
        }
        return fitted;
    }

    private static boolean approachClear(InkLandsLayout layout, Square square, Road road, List<Bounds> heralds, TempleNetwork temples) {
        var turn = TURNS[road.side];
        var gate = new Piece(Kind.GATE, square.corner(road.side).offset(turn(new BlockPos(road.center - 40, 0, -1), turn)),
                0, Kind.GATE.width, turn);
        var arena = gate.bounds(40 - ARENA_HALF, ARENA_BACK, 40 + ARENA_HALF, -1);
        double along = joinAlong(layout, gate.origin, turn, road);
        var join = localRoad(layout, gate.origin, turn, road.road, along);
        if (join[1] > ARENA_BACK - 25 || Math.abs(join[0] - 40) > (ARENA_BACK - join[1]) * 2.35) return false;
        for (var herald : heralds) {
            if (arena.intersects(herald) || approachIntersects(gate, join, herald)) return false;
        }
        if (temples != null) for (var temple : temples.temples()) {
            var bounds = new Bounds(temple.x() - 22, temple.z() - 22, temple.x() + 22, temple.z() + 22);
            if (arena.intersects(bounds) || approachIntersects(gate, join, bounds)) return false;
        }
        return true;
    }

    private static boolean approachIntersects(Piece gate, double[] join, Bounds bound) {
        int joinX = (int) Math.round(join[0]), joinZ = (int) Math.round(join[1]);
        var approach = new Gate(-1, gate, joinX, 0, joinZ);
        int outerWidth = (int) Math.ceil(BlackwoodTerrain.roadHalfWidth(approach, 1));
        if (!gate.bounds(Math.min(40, joinX) - outerWidth, joinZ, Math.max(40, joinX) + outerWidth, ARENA_BACK).intersects(bound)) return false;
        for (int z = joinZ; z < ARENA_BACK; z++) {
            double t = approach.approachProgress(z);
            double x = approach.approachAxis(t), width = BlackwoodTerrain.roadHalfWidth(approach, t);
            if (gate.bounds(Mth.floor(x - width), z, Mth.ceil(x + width), z).intersects(bound)) return true;
        }
        return false;
    }

    private static boolean collides(TempleNetwork temples, int x, int z, int half) {
        for (var temple : temples.temples()) {
            int distance = Math.max(Math.abs(temple.x() - x), Math.abs(temple.z() - z));
            if (Math.abs(distance - (half - 11)) < 45 && Math.abs(temple.x() - x) <= half + 45
                    && Math.abs(temple.z() - z) <= half + 45) return true;
        }
        return false;
    }

    private static List<Road> roads(InkLandsLayout layout, int x, int z, int half) {
        var result = new ArrayList<Road>();
        for (int road = 0; road < InkLandsLayout.ROADS; road++) {
            double lo = 0, hi = 1450;
            if (squareDistance(layout.roadPoint(road, hi), x, z) < half - 11) return null;
            for (int i = 0; i < 16; i++) {
                double mid = (lo + hi) / 2;
                if (squareDistance(layout.roadPoint(road, mid), x, z) < half - 11) lo = mid;
                else hi = mid;
            }
            if (hi < 470 || hi + 100 >= layout.outpostDistance(0)) return null;
            var p = layout.roadPoint(road, hi);
            double dx = p[0] - x, dz = p[1] - z;
            int side = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
            double tangent = switch (side) { case 0 -> dx; case 1 -> dz; case 2 -> -dx; default -> -dz; };
            int center = Mth.clamp(4 * (int) Math.round((tangent + half) / 4), 104, 2 * half - 104);
            var corner = new BlockPos(x, 0, z).offset(turn(new BlockPos(-half, 0, -half), TURNS[side]));
            var gate = corner.offset(turn(new BlockPos(center - 40, 0, -1), TURNS[side]));
            var beyond = localRoad(layout, gate, TURNS[side], road, Math.max(hi + 170, InkLandsLayout.ROAD_END_RADIUS + 60));
            if (Math.abs(tangent + half - center) > 85 || beyond[1] > ROAD_JOIN || Math.abs(beyond[0] - 40) > 240) return null;
            result.add(new Road(road, side, center, hi));
        }
        result.sort(Comparator.comparingInt(Road::side).thenComparingInt(Road::center));
        for (int i = 1; i < result.size(); i++) {
            var a = result.get(i - 1);
            var b = result.get(i);
            if (a.side == b.side && b.center - a.center < Kind.GATE.width + 12) return null;
        }
        return result;
    }

    private static double squareDistance(double[] pos, int x, int z) {
        return Math.max(Math.abs(pos[0] - x), Math.abs(pos[1] - z));
    }

    private static double[] localRoad(InkLandsLayout layout, BlockPos origin, Rotation turn, int road, double d) {
        var p = layout.roadPoint(road, d);
        double x = p[0] - origin.getX(), z = p[1] - origin.getZ();
        return switch (turn) {
            case NONE -> new double[]{x, z};
            case CLOCKWISE_90 -> new double[]{z, -x};
            case CLOCKWISE_180 -> new double[]{-x, -z};
            case COUNTERCLOCKWISE_90 -> new double[]{-z, x};
        };
    }

    private static BlockPos turn(BlockPos pos, Rotation rotation) {
        return StructureTemplate.transform(pos, net.minecraft.world.level.block.Mirror.NONE, rotation, BlockPos.ZERO);
    }

    CompoundTag save() {
        var root = new CompoundTag();
        root.putIntArray("Square", new int[]{x, z, half});
        root.putBoolean("GradedTerrain", graded);
        var parts = new ListTag();
        for (Piece part : pieces) {
            var tag = new CompoundTag();
            tag.putIntArray("Piece", new int[]{part.kind.ordinal(), part.origin.getX(), part.origin.getY(), part.origin.getZ(), part.first, part.width, part.rotation.ordinal()});
            for (Gate gate : gates) {
                if (gate.piece == part) tag.putIntArray("Gate", new int[]{gate.road, gate.joinX, gate.joinY, gate.joinZ});
            }
            parts.add(tag);
        }
        root.put("Pieces", parts);
        return root;
    }

    static BlackwoodPlan load(CompoundTag root) {
        int[] square = root.getIntArray("Square");
        if (square.length != 3 || square[2] < 522 || square[2] > 938) throw new IllegalArgumentException("Invalid frozen Blackwood square");
        var parts = root.getList("Pieces", Tag.TAG_COMPOUND);
        if (parts.size() > 550) throw new IllegalArgumentException("Too many Blackwood modules");
        var pieces = new ArrayList<Piece>();
        var gates = new ArrayList<Gate>();
        for (int i = 0; i < parts.size(); i++) {
            var tag = parts.getCompound(i);
            int[] p = tag.getIntArray("Piece");
            if (p.length != 7) throw new IllegalArgumentException("Invalid Blackwood module");
            var piece = new Piece(Kind.values()[p[0]], new BlockPos(p[1], p[2], p[3]), p[4], p[5], Rotation.values()[p[6]]);
            if (piece.first < 0 || piece.width < 1 || piece.width + piece.first > piece.kind.width) throw new IllegalArgumentException("Invalid Blackwood segment width");
            pieces.add(piece);
            if (piece.kind == Kind.GATE) {
                int[] gate = tag.getIntArray("Gate");
                if (gate.length != 4) throw new IllegalArgumentException("Invalid Blackwood gate");
                gates.add(new Gate(gate[0], piece, gate[1], gate[2], gate[3]));
            }
        }
        if (!Arrays.equals(gates.stream().mapToInt(Gate::road).sorted().toArray(), new int[]{0, 1, 2, 3, 4})
                || pieces.stream().filter(p -> p.kind == Kind.CORNER).count() != 4) throw new IllegalArgumentException("Incomplete Blackwood plan");
        return new BlackwoodPlan(square[0], square[1], square[2], pieces, gates, root.getBoolean("GradedTerrain"));
    }
}
