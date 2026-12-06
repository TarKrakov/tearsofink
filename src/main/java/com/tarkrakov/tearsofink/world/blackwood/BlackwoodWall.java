package com.tarkrakov.tearsofink.world.blackwood;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.ModBiomes;
import com.tarkrakov.tearsofink.world.RoadTerrain;
import com.tarkrakov.tearsofink.world.TempleNetwork;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.dimension.DimensionType;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAccumulator;
import java.util.concurrent.atomic.LongAdder;

import static com.tarkrakov.tearsofink.world.blackwood.BlackwoodTemplates.Kind;

public final class BlackwoodWall {
    private static final AttachmentType<Integer> DECORATED = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).buildAndRegister(TearsOfInk.id("blackwood_wall_version"));
    private static volatile World active;

    private BlackwoodWall() {}

    static final class World {
        final ServerLevel level;
        final BlackwoodPlan plan;
        final BlackwoodTemplates templates;
        final List<BlackwoodPlan.Bounds> protectedTerrain;
        final String disabled;
        final Map<Long, BlockPos> conflicts = new ConcurrentHashMap<>();
        final LongAdder decorated = new LongAdder();
        final LongAdder placementNanos = new LongAdder();
        final LongAccumulator maxNanos = new LongAccumulator(Long::max, 0);
        final int coreCoverage;
        BlockPos openingGrate;

        World(ServerLevel level, BlackwoodPlan plan, BlackwoodTemplates templates, String disabled, int coreCoverage,
              List<BlackwoodPlan.Bounds> protectedTerrain) {
            this.level = level;
            this.plan = plan;
            this.templates = templates;
            this.disabled = disabled;
            this.coreCoverage = coreCoverage;
            this.protectedTerrain = List.copyOf(protectedTerrain);
        }
    }

    public static void init() {
        BlackwoodTrees.init();
        BlackwoodView.init();
        BlackwoodEncounter.init();
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) ->
                !(level instanceof ServerLevel server) || !protectedAt(server, pos));
        ServerWorldEvents.LOAD.register((server, level) -> {
            if (ModDimensions.isLands(level)) active = load(level);
        });
        ServerWorldEvents.UNLOAD.register((server, level) -> {
            if (ModDimensions.isLands(level)) active = null;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("tearsofink")
                .then(Commands.literal("blackwood").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("status").executes(c -> status(c.getSource())))
                        .then(Commands.literal("abort").executes(c -> abort(c.getSource())))
                        .then(Commands.literal("gate").then(Commands.argument("number", IntegerArgumentType.integer(1, 5))
                                .executes(c -> teleport(c.getSource(), IntegerArgumentType.getInteger(c, "number"), true))))
                        .then(Commands.literal("corner").then(Commands.argument("number", IntegerArgumentType.integer(1, 4))
                                .executes(c -> teleport(c.getSource(), IntegerArgumentType.getInteger(c, "number"), false))))
                        .then(Commands.literal("check").then(Commands.literal("gate").then(Commands.argument("number", IntegerArgumentType.integer(1, 5))
                                .executes(c -> check(c.getSource(), IntegerArgumentType.getInteger(c, "number"), true))))
                                .then(Commands.literal("corner").then(Commands.argument("number", IntegerArgumentType.integer(1, 4))
                                .executes(c -> check(c.getSource(), IntegerArgumentType.getInteger(c, "number"), false))))))));
    }

    static World world(ServerLevel level) {
        var world = active;
        return world != null && world.level == level && world.disabled.isEmpty() ? world : null;
    }

    public static BlackwoodPlan plan(ServerLevel level) {
        var world = world(level);
        return world == null ? null : world.plan;
    }

    /**
     * Read-only snapshot for dependent worldgen planners. Null means the wall
     * has not been successfully planned: never cache a battlefield before it.
     * Even a plan disabled for old terrain remains a reservation.
     */
    public static BlackwoodPlan battlefieldBoundary(InkLandsLayout layout) {
        World world = active;
        return world != null && layout != null
                && world.level.getChunkSource().randomState().sampler() == layout.sampler()
                ? world.plan : null;
    }

    /** New structure starts keep their terrain outside the wall and gate approaches. */
    public static boolean reserves(InkLandsLayout layout, int x, int z, int radius) {
        return reserves(layout, x, z, radius, true);
    }

    static boolean reserves(InkLandsLayout layout, int x, int z, int radius, boolean earthworks) {
        World world = active;
        if (world == null || !world.disabled.isEmpty() || world.level.getChunkSource().randomState().sampler() != layout.sampler()) return false;
        var plan = world.plan;
        boolean graded = earthworks && plan.graded();
        if (Math.abs(plan.distance(x, z)) <= radius + (graded ? BlackwoodTerrain.WALL_MARGIN + 13 : 16)) return true;
        for (var gate : plan.gates()) {
            var local = gate.piece().local(x, z);
            int gx = local.getX(), gz = local.getZ();
            int margin = graded ? BlackwoodTerrain.ARENA_MARGIN + radius : radius;
            if (gz >= BlackwoodPlan.ARENA_BACK - margin && gz <= BlackwoodPlan.INNER_END + margin
                    && Math.abs(gx - 40) <= BlackwoodPlan.ARENA_HALF + margin) return true;
            if (gz < BlackwoodPlan.ARENA_BACK + radius && gz >= gate.joinZ() - radius) {
                int low = Math.min(40, gate.joinX()), high = Math.max(40, gate.joinX());
                int shoulder = graded ? BlackwoodTerrain.ARENA_MARGIN : 4;
                if (gx >= low - radius - shoulder && gx <= high + radius + shoulder) return true;
            }
        }
        return false;
    }

    /** Road generation reserves these columns for the authored modules and gate approaches. */
    public static boolean ownsRoadColumn(ServerLevel level, int road, int x, int z) {
        var world = world(level);
        if (world == null) return false;
        if (world.plan.graded()) {
            var gate = world.plan.gates().get(road);
            var local = gate.piece().local(x, z);
            // Replace the superseded end of this road, including its off-axis cut and lamp posts.
            if (local.getZ() >= gate.joinZ() && local.getZ() <= BlackwoodPlan.INNER_END
                    && Math.abs(local.getX() - 40) <= Math.abs(gate.joinX() - 40) + BlackwoodPlan.ARENA_HALF) return true;
        }
        long chunk = ChunkPos.asLong(x >> 4, z >> 4);
        for (var gate : world.plan.approaches(chunk)) {
            var local = gate.piece().local(x, z);
            if (floor(world.plan, gate, local.getX(), local.getZ(), 0) != Integer.MIN_VALUE) return true;
        }
        for (var piece : world.plan.pieces(chunk)) {
            var local = piece.local(x, z);
            if (piece.column(world.templates, local) != null || bridge(piece, local) || ladder(piece, local)) return true;
        }
        return false;
    }

    static void observeChunk(World world, ChunkAccess chunk) {
        Integer version = chunk.getAttached(DECORATED);
        if (version != null && version == -BlackwoodPlan.VERSION) {
            world.conflicts.putIfAbsent(chunk.getPos().toLong(), chunk.getPos().getMiddleBlockPosition(0));
        }
    }

    static boolean ready(World world, BlackwoodPlan.Gate gate) {
        // A FULL chunk can exist before its entities are visible after a teleport or a spectator return.
        // Wait for the entrance route to tick before reserving the world encounter.
        for (BlockPos at : List.of(gate.launch(), gate.landing(), gate.front())) {
            long key = ChunkPos.asLong(at.getX() >> 4, at.getZ() >> 4);
            if (!world.level.isPositionEntityTicking(at) || !world.level.areEntitiesLoaded(key)) return false;
            if (!ModDimensions.chunksReady(world.level, at, 2)) return false;
            var chunk = world.level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
            if (!Integer.valueOf(BlackwoodPlan.VERSION).equals(chunk.getAttached(DECORATED))) return false;
            if (!world.level.getBlockState(at.below()).isSolid() || !world.level.getBlockState(at).isAir()) return false;
        }
        return true;
    }

    public static boolean allowsWrite(ServerLevel level, BlockPos at, BlockState replacement) {
        var world = world(level);
        if (world == null || at.equals(world.openingGrate) || !protectedAt(level, at)) return true;
        return level.getBlockState(at).is(replacement.getBlock());
    }

    public static boolean protectedAt(ServerLevel level, BlockPos at) {
        var world = world(level);
        if (world == null) return false;
        long key = ChunkPos.asLong(at.getX() >> 4, at.getZ() >> 4);
        if (world.plan.pieces(key).isEmpty()) return false;
        var chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
        if (chunk == null || chunk.getAttached(DECORATED) == null) return false;
        BlockState observed = chunk.getBlockState(at);
        for (var piece : world.plan.pieces(key)) {
            var local = piece.local(at.getX(), at.getZ());
            int y = at.getY() - piece.origin().getY();
            if (y < 0 && !observed.is(ModBlocks.BIG_WALL_DOP)) continue;
            var column = piece.column(world.templates, local);
            if (y < 0 && column != null && column.bottom() == 0) return true;
            if (y == -1 && piece.kind() == Kind.GATE && Math.abs(local.getX() - 40) <= 8
                    && local.getZ() >= 0 && local.getZ() <= 22) return true;
            if (y == 29 && bridge(piece, local) && observed.is(ModBlocks.BIG_WALL_DOP)) return true;
            if (y >= 0 && y <= 29 && ladder(piece, local) && observed.is(Blocks.LADDER)) return true;
            if (column != null) for (var cell : column.cells()) {
                if (y == cell.y() && observed.is(cell.state(piece.rotation()).getBlock())) return true;
            }
        }
        return false;
    }

    static void openGrate(ServerLevel level, BlockPos at) {
        var world = world(level);
        if (world == null || !level.getBlockState(at).is(ModBlocks.BIG_WALL_RESHETKA)) return;
        world.openingGrate = at;
        try {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        } finally {
            world.openingGrate = null;
        }
    }

    private static World load(ServerLevel level) {
        var server = level.getServer();
        Path root = server.getWorldPath(LevelResource.ROOT);
        Path file = root.resolve("data").resolve("tearsofink_blackwood_wall.dat");
        try {
            var templates = new BlackwoodTemplates();
            BlackwoodPlan plan;
            String disabled = "";
            var layout = InkLandsLayout.of(level);
            if (layout == null) throw new IllegalStateException("Ink Lands generator has no layout");
            var source = level.getChunkSource();
            var height = LevelHeightAccessor.create(level.getMinBuildHeight(), level.getHeight());
            var terrain = new RoadTerrain(source.getGenerator(), height, source.randomState());
            var templeInputs = new TempleNetwork.Inputs(terrain, level.registryAccess(), level.getStructureManager(), level.getSeed());
            List<BlackwoodPlan.Bounds> heralds = List.of();
            if (Files.exists(file)) {
                var saved = NbtIo.readCompressed(file, NbtAccounter.create(2 * 1024 * 1024));
                if (saved.getInt("Version") != BlackwoodPlan.VERSION || saved.getLong("LayoutSeed") != layout.seed()) {
                    throw new IllegalStateException("Blackwood plan version or world seed mismatch");
                }
                plan = BlackwoodPlan.load(saved);
                disabled = saved.getString("Disabled");
                if (plan.graded() && disabled.isEmpty()) heralds = BlackwoodPlan.heraldBounds(layout, level.getStructureManager());
            } else {
                var temples = layout.hasTempleNetwork() ? layout.prepareTempleNetwork(templeInputs) : null;
                heralds = BlackwoodPlan.heraldBounds(layout, level.getStructureManager());
                plan = BlackwoodPlan.create(layout, terrain, temples, heralds);
                Path region = DimensionType.getStorageFolder(ModDimensions.INK_LANDS, root).resolve("region");
                List<ChunkPos> old = savedChunks(region, plan);
                if (!old.isEmpty()) disabled = "Existing terrain in " + old.size() + " reserved chunks; first " + old.getFirst();
                var saved = plan.save();
                saved.putInt("Version", BlackwoodPlan.VERSION);
                saved.putLong("LayoutSeed", layout.seed());
                saved.putString("Disabled", disabled);
                Files.createDirectories(file.getParent());
                var temp = file.resolveSibling(file.getFileName() + ".tmp");
                NbtIo.writeCompressed(saved, temp);
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE);
            }
            if (!disabled.isEmpty()) TearsOfInk.LOGGER.warn("Blackwood wall disabled: {}", disabled);
            else TearsOfInk.LOGGER.info("Blackwood wall v{} center {},{} half {} gates {}", BlackwoodPlan.VERSION,
                    plan.centerX(), plan.centerZ(), plan.half(), plan.gates().stream().map(BlackwoodPlan.Gate::front).toList());
            var protectedTerrain = new ArrayList<>(heralds);
            if (disabled.isEmpty()) {
                for (var temple : com.tarkrakov.tearsofink.world.ruins.Ruins.templePoints(layout)) {
                    protectedTerrain.add(new BlackwoodPlan.Bounds(temple[0], temple[1], temple[0], temple[1]).expand(22));
                }
            }
            return new World(level, plan, templates, disabled, plan.sampledCoverage(layout), protectedTerrain);
        } catch (IOException | RuntimeException error) {
            TearsOfInk.LOGGER.error("Could not prepare Blackwood wall", error);
            return new World(level, null, null, error.toString(), 0, List.of());
        }
    }

    /** Read Anvil location tables only. No chunk is loaded and no region file is edited. */
    private static List<ChunkPos> savedChunks(Path region, BlackwoodPlan plan) throws IOException {
        var old = new ArrayList<ChunkPos>();
        var files = new HashMap<Path, List<ChunkPos>>();
        for (long key : plan.affectedChunks()) {
            var chunk = new ChunkPos(key);
            var file = region.resolve("r." + (chunk.x >> 5) + "." + (chunk.z >> 5) + ".mca");
            if (Files.exists(file)) files.computeIfAbsent(file, ignored -> new ArrayList<>()).add(chunk);
        }
        for (var entry : files.entrySet()) {
            try (var file = new RandomAccessFile(entry.getKey().toFile(), "r")) {
                long length = file.length();
                if (length == 0) continue;
                if (length < 8192) throw new IOException("Truncated region " + entry.getKey());
                for (ChunkPos chunk : entry.getValue()) {
                    long offset = 4L * ((chunk.x & 31) + (chunk.z & 31) * 32);
                    file.seek(offset);
                    if (file.readInt() != 0) old.add(chunk);
                }
            }
        }
        old.sort(java.util.Comparator.comparingLong(ChunkPos::toLong));
        return old;
    }

    public static void finishDecoration(ServerLevel level, ChunkAccess chunk) {
        World world = world(level);
        if (world == null || !(chunk instanceof ProtoChunk) || chunk instanceof ImposterProtoChunk) return;
        if (chunk.hasAttached(DECORATED)) return;
        var cp = chunk.getPos();
        var pieces = world.plan.pieces(cp.toLong());
        var gates = world.plan.approaches(cp.toLong());
        if (pieces.isEmpty() && gates.isEmpty()) return;
        long start = System.nanoTime();
        var pos = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) {
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                decorateColumn(world, chunk, pos.set(x, 0, z), pieces, gates);
            }
        }
        chunk.setAttached(DECORATED, world.conflicts.containsKey(cp.toLong()) ? -BlackwoodPlan.VERSION : BlackwoodPlan.VERSION);
        chunk.setUnsaved(true);
        long elapsed = System.nanoTime() - start;
        world.placementNanos.add(elapsed);
        world.maxNanos.accumulate(elapsed);
        world.decorated.increment();
    }

    private static void decorateColumn(World world, ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                       List<BlackwoodPlan.Piece> pieces, List<BlackwoodPlan.Gate> gates) {
        int x = pos.getX(), z = pos.getZ();
        boolean graded = world.plan.graded();
        int natural = Integer.MIN_VALUE;
        int floor = Integer.MIN_VALUE;
        BlockState decor = null;
        BlackwoodTerrain.Grade shoulder = null;
        boolean cleanup = false;
        for (var gate : gates) {
            var local = gate.piece().local(x, z);
            int gx = local.getX(), gz = local.getZ();
            if (gz > 22 && gz <= BlackwoodPlan.INNER_END + 12 && Math.abs(gx - 40) <= 16) {
                natural = graded ? natural(chunk, pos) : chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
            }
            int next = floor(world.plan, gate, gx, gz, natural == Integer.MIN_VALUE ? 0 : natural);
            if (next > floor) {
                floor = next;
                var style = BlackwoodArenaDecor.at(local);
                decor = style == null ? null : style.rotate(gate.piece().rotation());
            }
            if (graded) {
                var grade = BlackwoodTerrain.shoulder(gate, gx, gz, natural == Integer.MIN_VALUE ? gate.front().getY() - 1 : natural);
                if (grade != null) {
                    cleanup = true;
                    if (grade.active() && (shoulder == null || grade.distance() < shoulder.distance())) shoulder = grade;
                }
            } else if (floor == Integer.MIN_VALUE) {
                cleanup |= gate.floor(gx - 1, gz, 0) != Integer.MIN_VALUE || gate.floor(gx + 1, gz, 0) != Integer.MIN_VALUE
                        || gate.floor(gx, gz - 1, 0) != Integer.MIN_VALUE || gate.floor(gx, gz + 1, 0) != Integer.MIN_VALUE;
            }
        }
        BlackwoodTerrain.Grade foundation = null;
        for (var piece : pieces) {
            var local = piece.local(x, z);
            var column = piece.column(world.templates, local);
            boolean ladder = ladder(piece, local), deck = bridge(piece, local);
            if (column != null || deck || ladder) {
                placeColumn(world, chunk, pos, piece, column, deck, ladder, floor != Integer.MIN_VALUE);
                return;
            }
            if (graded) {
                var grade = BlackwoodTerrain.foundation(world.templates, piece, local.getX(), local.getZ());
                if (grade != null && (foundation == null || grade.distance() < foundation.distance())) foundation = grade;
            } else {
                cleanup |= world.templates.foundationDistance(piece, local.getX(), local.getZ()) <= 2;
            }
        }
        if (floor != Integer.MIN_VALUE) {
            if (placeFloor(world, chunk, pos, floor) && decor != null && decor.getBlock() instanceof net.minecraft.world.level.block.EntityBlock block) {
                var at = pos.setY(floor + 1).immutable();
                chunk.setBlockState(at, decor, false);
                chunk.setBlockEntity(block.newBlockEntity(at, decor));
            }
            return;
        }
        if (shoulder != null || foundation != null) {
            if (natural == Integer.MIN_VALUE) natural = natural(chunk, pos);
            if (natural >= chunk.getMinBuildHeight()) {
                // Approaches take precedence over embankments alongside the masonry.
                var slope = shoulder != null ? shoulder : foundation;
                if (!preservesTerrain(world, x, z)) grade(chunk, pos, natural, slope);
            }
            cleanup = true;
        }
        if (cleanup) markPlants(chunk, pos);
    }

    private static int floor(BlackwoodPlan plan, BlackwoodPlan.Gate gate, int x, int z, int natural) {
        return plan.graded() ? BlackwoodTerrain.floor(gate, x, z, natural) : gate.floor(x, z, natural);
    }

    private static boolean preservesTerrain(World world, int x, int z) {
        for (var bounds : world.protectedTerrain) {
            if (bounds.contains(x, z)) return true;
        }
        return false;
    }

    private static boolean bridge(BlackwoodPlan.Piece piece, BlockPos local) {
        if (piece.kind() != Kind.GATE || ladder(piece, local)) return false;
        return local.getX() >= 32 && local.getX() <= 48 && (local.getZ() >= 9 && local.getZ() <= 13
                || Math.abs(local.getX() - 40) <= 2 && local.getZ() >= 5 && local.getZ() <= 8);
    }

    private static boolean ladder(BlackwoodPlan.Piece piece, BlockPos local) {
        return piece.kind() == Kind.GATE && local.getX() == 32 && local.getZ() == 11;
    }

    private static void placeColumn(World world, ChunkAccess chunk, BlockPos.MutableBlockPos pos, BlackwoodPlan.Piece piece,
                                    BlackwoodTemplates.Column column, boolean deck, boolean ladder, boolean passage) {
        int base = piece.origin().getY();
        int ceiling = top(chunk, pos);
        if (!editableColumn(world, chunk, pos, passage ? base - 1 : base, ceiling, true)) return;
        var masonry = ModBlocks.BIG_WALL_DOP.defaultBlockState();
        if (passage || column != null && column.bottom() == 0) {
            fill(chunk, pos, passage ? base - 2 : base - 1, ModBlocks.ASPHODELITE_ROCK.defaultBlockState(), world.plan.graded() && !preservesTerrain(world, pos.getX(), pos.getZ()));
            if (passage) chunk.setBlockState(pos.setY(base - 1), masonry, false);
        }
        // Clear only occupied horizontal template columns. Empty template air elsewhere has no ownership.
        clear(chunk, pos, base, ceiling);
        if (deck) chunk.setBlockState(pos.setY(base + 29), masonry, false);
        if (ladder) {
            var state = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING,
                    piece.rotation().rotate(net.minecraft.core.Direction.EAST));
            for (int y = base; y <= base + 29; y++) chunk.setBlockState(pos.setY(y), state, false);
        }
        if (column == null) return;
        for (var cell : column.cells()) {
            var at = pos.setY(base + cell.y());
            var state = cell.state(piece.rotation());
            chunk.setBlockState(at, state, false);
            if (cell.entity() != null) {
                var nbt = cell.entity().copy();
                nbt.putInt("x", at.getX());
                nbt.putInt("y", at.getY());
                nbt.putInt("z", at.getZ());
                var entity = BlockEntity.loadStatic(at.immutable(), state, nbt, world.level.registryAccess());
                if (entity == null) throw new IllegalStateException("Cannot restore Blackwood lantern " + at);
                chunk.setBlockEntity(entity);
            }
        }
    }

    private static boolean placeFloor(World world, ChunkAccess chunk, BlockPos.MutableBlockPos pos, int y) {
        int ceiling = top(chunk, pos);
        if (!editableColumn(world, chunk, pos, y, ceiling, false)) return false;
        fill(chunk, pos, y - 1, ModBlocks.ASPHODELITE_ROCK.defaultBlockState(), world.plan.graded() && !preservesTerrain(world, pos.getX(), pos.getZ()));
        chunk.setBlockState(pos.setY(y), ModBlocks.ASHEN_PATH.defaultBlockState(), false);
        clear(chunk, pos, y + 1, ceiling);
        return true;
    }

    private static int top(ChunkAccess chunk, BlockPos pos) {
        // FEATURES and later update the final maps. The WG maps can still point below a plant or tree.
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX() & 15, pos.getZ() & 15);
    }

    private static int natural(ChunkAccess chunk, BlockPos.MutableBlockPos pos) {
        int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX() & 15, pos.getZ() & 15);
        for (int y = top; y >= Math.max(chunk.getMinBuildHeight(), top - 48); y--) {
            var state = chunk.getBlockState(pos.setY(y));
            if (ground(state)) return y;
            if (!editable(state)) break;
        }
        return Integer.MIN_VALUE;
    }

    private static void grade(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int natural, BlackwoodTerrain.Grade slope) {
        var original = chunk.getBlockState(pos.setY(natural));
        if (original.is(ModBlocks.ASHEN_PATH)) return;
        int top = top(chunk, pos);
        int shore = natural;
        while (shore < top && chunk.getBlockState(pos.setY(shore + 1)).is(Blocks.WATER)) shore++;
        int y = slope.height(shore);
        // Make a gradual bank where a fill meets a pond. Keep its water level and leave tar alone.
        if (y == shore || shore > natural && y < shore) return;
        for (int at = Math.min(y, natural + 1); at <= top; at++) {
            var state = chunk.getBlockState(pos.setY(at));
            if (!editable(state) || !state.getFluidState().isEmpty() && !(state.is(Blocks.WATER) && at <= shore)) return;
        }
        BlockState skin = original;
        if (skin.getBlock() instanceof FallingBlock || !(skin.is(ModBlocks.ASHEN_SOIL) || skin.is(ModBlocks.BLOOD_SOIL)
                || skin.is(ModBlocks.TAR_SOIL) || skin.is(BlockTags.DIRT))) {
            var biome = chunk.getNoiseBiome(pos.getX() >> 2, natural >> 2, pos.getZ() >> 2);
            skin = (biome.is(ModBiomes.INKWOOD) ? ModBlocks.TAR_SOIL
                    : biome.is(ModBiomes.BLOODWOOD) ? ModBlocks.BLOOD_SOIL : ModBlocks.ASHEN_SOIL).defaultBlockState();
        }
        fill(chunk, pos, y - 1, ModBlocks.ASPHODELITE_ROCK.defaultBlockState(), false);
        chunk.setBlockState(pos.setY(y), skin, false);
        clear(chunk, pos, y + 1, top);
    }

    private static boolean editableColumn(World world, ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                          int bottom, int top, boolean masonry) {
        // Called only for a virgin ProtoChunk's owned masonry/road footprint.
        // Generated ordinary obstacles yield; temples and major landmarks do not.
        if (world.plan.graded() && !preservesTerrain(world, pos.getX(), pos.getZ())) return true;
        for (int y = bottom; y <= top; y++) {
            var state = chunk.getBlockState(pos.setY(y));
            if (!editable(state) && !(masonry && authored(state))) {
                conflict(world, chunk, pos);
                return false;
            }
        }
        return true;
    }

    private static void clear(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int bottom, int top) {
        for (int y = bottom; y <= top; y++) {
            var state = chunk.getBlockState(pos.setY(y));
            if (state.isAir()) continue;
            if (state.hasBlockEntity()) chunk.removeBlockEntity(pos);
            chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
        }
    }

    private static void markPlants(ChunkAccess chunk, BlockPos.MutableBlockPos pos) {
        int top = top(chunk, pos);
        int bottom = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX() & 15, pos.getZ() & 15);
        if (top < bottom || bottom < chunk.getMinBuildHeight()) return;
        for (int y = top; y >= Math.max(chunk.getMinBuildHeight(), bottom - 48); y--) {
            var state = chunk.getBlockState(pos.setY(y));
            if (ground(state)) break;
            var block = state.getBlock();
            if (block instanceof BushBlock || block instanceof DoublePlantBlock || block instanceof VineBlock || block instanceof MultifaceBlock) {
                // Vanilla checks both sides of the chunk border once the surrounding chunks are ready.
                chunk.markPosForPostprocessing(pos);
            }
        }
    }

    public static BlockState recheckVine(ServerLevel level, ChunkAccess chunk, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof VineBlock)) return state;
        var world = world(level);
        if (world == null || !world.plan.graded()
                || !Integer.valueOf(BlackwoodPlan.VERSION).equals(chunk.getAttached(DECORATED))) return state;
        var stem = new BlockPos.MutableBlockPos();
        var support = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var face = VineBlock.getPropertyForFace(direction);
            if (!state.getValue(face)) continue;
            stem.set(pos);
            while (true) {
                var anchor = support.setWithOffset(stem, direction);
                if (VineBlock.isAcceptableNeighbour(level, anchor, direction)) break;
                var above = level.getBlockState(stem.move(Direction.UP));
                if (!above.is(state.getBlock()) || !above.getValue(face)) {
                    state = state.setValue(face, false);
                    break;
                }
            }
        }
        // Vanilla processes from lower sections upward. Validate the entire stem before keeping a face.
        if (state.getValue(VineBlock.UP)) return state;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (state.getValue(VineBlock.getPropertyForFace(direction))) return state;
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static void fill(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int from, BlockState fill, boolean priority) {
        int solid = 0;
        for (int y = from; y >= chunk.getMinBuildHeight(); y--) {
            var state = chunk.getBlockState(pos.setY(y));
            if (ground(state) && !(state.getBlock() instanceof FallingBlock)) {
                if (++solid == 3) break;
            } else {
                if (!editable(state) && !priority) break;
                solid = 0;
                if (state.hasBlockEntity()) chunk.removeBlockEntity(pos);
                chunk.setBlockState(pos, fill, false);
            }
        }
    }

    private static void conflict(World world, ChunkAccess chunk, BlockPos pos) {
        if (world.conflicts.putIfAbsent(chunk.getPos().toLong(), pos.immutable()) == null) {
            TearsOfInk.LOGGER.warn("Blackwood wall preserved {} at {} in {}", chunk.getBlockState(pos), pos, chunk.getPos());
        }
    }

    private static boolean authored(BlockState state) {
        var id = id(state);
        return id.getNamespace().equals(TearsOfInk.MOD_ID) && (id.getPath().startsWith("big_wall_")
                || state.is(ModBlocks.INK_LANTERN));
    }

    private static boolean editable(BlockState state) {
        return state.isAir() || state.canBeReplaced() && !state.hasBlockEntity() || state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock
                || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.VINE)
                || ground(state) || state.is(ModBlocks.PALE_PLANKS) || state.is(ModBlocks.PALE_FENCE) || state.is(ModBlocks.PALE_STAIRS)
                || state.is(ModBlocks.TEARBLOOM) || state.is(Blocks.GLOW_LICHEN) || state.is(ModBlocks.BOGLEAF) || state.is(ModBlocks.BLOODROOT)
                || state.is(ModBlocks.FLESHBERRY) || state.is(ModBlocks.INKROOT) || state.is(ModBlocks.TARWEED)
                || state.is(ModBlocks.WATERBLOOM) || state.is(ModBlocks.DUCKWEED);
    }

    private static boolean ground(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(ModBlocks.ASPHODELITE_ROCK) || state.is(ModBlocks.ASH) || state.is(ModBlocks.ASHEN_SOIL)
                || state.is(ModBlocks.TAR_SOIL) || state.is(ModBlocks.BLOOD_SOIL) || state.is(ModBlocks.ASHEN_PATH)
                || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.BEDROCK) || state.is(Blocks.CALCITE) || state.is(Blocks.SNOW_BLOCK)) return true;
        var id = id(state);
        String path = id.getPath();
        return (id.getNamespace().equals(TearsOfInk.MOD_ID) && path.endsWith("_soil"))
                || path.endsWith("_ore");
    }

    private static ResourceLocation id(BlockState state) { return BuiltInRegistries.BLOCK.getKey(state.getBlock()); }

    private static int status(CommandSourceStack source) {
        World world = active;
        if (world == null || world.level.getServer() != source.getServer()) return 0;
        var plan = world.plan;
        String description = !world.disabled.isEmpty() ? world.disabled : "v" + BlackwoodPlan.VERSION + " center " + plan.centerX()
                + "," + plan.centerZ() + " half " + plan.half() + " with " + plan.pieces().size() + " modules, " + world.conflicts.size()
                + " conflicts, terrain=" + (plan.graded() ? "graded" : "original");
        source.sendSuccess(() -> Component.literal("Blackwood wall: " + description), false);
        if (plan != null) {
            long generated = world.decorated.sum();
            long averageMicros = generated == 0 ? 0 : world.placementNanos.sum() / generated / 1_000;
            source.sendSuccess(() -> Component.literal("Core sample inside=" + world.coreCoverage + "% chunks this run=" + generated
                    + " placement avg=" + averageMicros + "us max=" + world.maxNanos.get() / 1_000 + "us"), false);
            if (world.disabled.isEmpty()) source.sendSuccess(() -> Component.literal("Berengar: " + BlackwoodEncounter.of(world.level).status(world.level)), false);
            for (int i = 0; i < plan.corners().size(); i++) {
                var corner = plan.corners().get(i);
                int number = i + 1;
                source.sendSuccess(() -> Component.literal("Corner " + number + " " + corner.toShortString()), false);
            }
            for (var gate : plan.gates()) source.sendSuccess(() -> Component.literal("Gate " + (gate.road() + 1) + " " + gate.front().toShortString()), false);
            for (var pos : world.conflicts.values().stream().limit(8).toList()) source.sendSuccess(() -> Component.literal("Conflict " + pos.toShortString()), false);
        }
        return 1;
    }

    /** Diagnostic only: reads the local loaded module and compares state, orientation and block entities. */
    private static int check(CommandSourceStack source, int number, boolean gate) {
        var level = ModDimensions.lands(source.getServer());
        var world = level == null ? null : world(level);
        if (world == null) return 0;
        var piece = gate ? world.plan.gates().get(number - 1).piece() : world.plan.pieces().stream()
                .filter(p -> p.kind() == Kind.CORNER).toList().get(number - 1);
        boolean open = gate && BlackwoodEncounter.opened(level);
        int checked = 0, missing = 0, skipped = 0, grates = 0, lanterns = 0, connections = 0;
        BlockPos first = null;
        for (int x = 0; x < piece.width(); x++) for (int z = 0; z < piece.kind().depth; z++) {
            var column = world.templates.at(piece.kind(), x, z);
            if (column == null) continue;
            var origin = piece.at(x, 0, z);
            var chunk = level.getChunkSource().getChunkNow(origin.getX() >> 4, origin.getZ() >> 4);
            if (chunk == null) { skipped += column.cells().size(); continue; }
            for (var cell : column.cells()) {
                var pos = origin.above(cell.y());
                var observed = chunk.getBlockState(pos);
                checked++;
                if (cell.closingGrate() && observed.is(ModBlocks.BIG_WALL_RESHETKA)) grates++;
                if (cell.entity() != null && chunk.getBlockEntity(pos) != null) lanterns++;
                var expected = open && cell.closingGrate() ? Blocks.AIR.defaultBlockState() : cell.state(piece.rotation());
                if (observed != expected && observed.is(ModBlocks.BIG_WALL_RESHETKA) && expected.is(ModBlocks.BIG_WALL_RESHETKA)
                        && observed.getFluidState() == expected.getFluidState()) {
                    // Vanilla joins a decorative grate to its new neighbor across a module seam.
                    connections++;
                } else if (observed != expected || cell.entity() != null && chunk.getBlockEntity(pos) == null) {
                    missing++;
                    if (first == null) first = pos;
                }
            }
        }
        var message = Component.literal("Blackwood geometry " + (gate ? "gate " : "corner ") + number + " checked=" + checked
                + " differences=" + missing + " unloaded=" + skipped + " grates=" + grates + " lanterns=" + lanterns + " connections=" + connections
                + (first == null ? "" : " first=" + first.toShortString()));
        source.sendSuccess(() -> message, false);
        return missing == 0 && skipped == 0 ? 1 : 0;
    }

    private static int abort(CommandSourceStack source) {
        var level = ModDimensions.lands(source.getServer());
        if (level == null || !BlackwoodEncounter.of(level).abort(level)) return 0;
        source.sendSuccess(() -> Component.literal("Blackwood encounter cancelled"), false);
        return 1;
    }

    private static int teleport(CommandSourceStack source, int number, boolean gate) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var level = ModDimensions.lands(source.getServer());
        var plan = level == null ? null : plan(level);
        if (plan == null) return 0;
        var site = gate ? plan.gates().get(number - 1) : null;
        var pos = gate ? site.front().relative(site.outward(), 20) : plan.corners().get(number - 1).above(45);
        var player = source.getPlayerOrException();
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        return 1;
    }
}
