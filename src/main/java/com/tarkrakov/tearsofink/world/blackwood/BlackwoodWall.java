package com.tarkrakov.tearsofink.world.blackwood;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.RoadTerrain;
import com.tarkrakov.tearsofink.world.TempleNetwork;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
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
        final String disabled;
        final Map<Long, BlockPos> conflicts = new ConcurrentHashMap<>();

        World(ServerLevel level, BlackwoodPlan plan, BlackwoodTemplates templates, String disabled) {
            this.level = level;
            this.plan = plan;
            this.templates = templates;
            this.disabled = disabled;
        }
    }

    public static void init() {
        ServerWorldEvents.LOAD.register((server, level) -> {
            if (ModDimensions.isLands(level)) active = load(level);
        });
        ServerWorldEvents.UNLOAD.register((server, level) -> {
            if (ModDimensions.isLands(level)) active = null;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("tearsofink")
                .then(Commands.literal("blackwood").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("status").executes(c -> status(c.getSource())))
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

    /** New structure starts keep their terrain outside the wall and gate approaches. */
    public static boolean reserves(InkLandsLayout layout, int x, int z, int radius) {
        World world = active;
        if (world == null || !world.disabled.isEmpty() || world.level.getChunkSource().randomState().sampler() != layout.sampler()) return false;
        var plan = world.plan;
        if (Math.abs(plan.distance(x, z)) <= radius + 16) return true;
        for (var gate : plan.gates()) {
            var local = gate.piece().local(x, z);
            int gx = local.getX(), gz = local.getZ();
            if (gz >= BlackwoodPlan.ARENA_BACK - radius && gz <= BlackwoodPlan.INNER_END + radius
                    && Math.abs(gx - 40) <= BlackwoodPlan.ARENA_HALF + radius) return true;
            if (gz < BlackwoodPlan.ARENA_BACK + radius && gz >= gate.joinZ() - radius) {
                int low = Math.min(40, gate.joinX()), high = Math.max(40, gate.joinX());
                if (gx >= low - radius - 4 && gx <= high + radius + 4) return true;
            }
        }
        return false;
    }

    /** Road generation reserves these columns for the authored modules and gate approaches. */
    public static boolean ownsRoadColumn(ServerLevel level, int x, int z) {
        var world = world(level);
        if (world == null) return false;
        long chunk = ChunkPos.asLong(x >> 4, z >> 4);
        for (var gate : world.plan.approaches(chunk)) {
            var local = gate.piece().local(x, z);
            if (gate.floor(local.getX(), local.getZ(), 0) != Integer.MIN_VALUE) return true;
        }
        for (var piece : world.plan.pieces(chunk)) {
            var local = piece.local(x, z);
            if (piece.column(world.templates, local) != null || bridge(piece, local) || ladder(piece, local)) return true;
        }
        return false;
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
            if (Files.exists(file)) {
                var saved = NbtIo.readCompressed(file, NbtAccounter.create(2 * 1024 * 1024));
                if (saved.getInt("Version") != BlackwoodPlan.VERSION || saved.getLong("LayoutSeed") != layout.seed()) {
                    throw new IllegalStateException("Blackwood plan version or world seed mismatch");
                }
                plan = BlackwoodPlan.load(saved);
                disabled = saved.getString("Disabled");
            } else {
                var source = level.getChunkSource();
                var height = LevelHeightAccessor.create(level.getMinBuildHeight(), level.getHeight());
                var terrain = new RoadTerrain(source.getGenerator(), height, source.randomState());
                var temples = layout.hasTempleNetwork() ? layout.prepareTempleNetwork(new TempleNetwork.Inputs(
                        terrain, level.registryAccess(), level.getStructureManager(), level.getSeed())) : null;
                plan = BlackwoodPlan.create(layout, terrain, temples, level.getStructureManager());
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
            return new World(level, plan, templates, disabled);
        } catch (IOException | RuntimeException error) {
            TearsOfInk.LOGGER.error("Could not prepare Blackwood wall", error);
            return new World(level, null, null, error.toString());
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
                for (ChunkPos chunk : entry.getValue()) {
                    long offset = 4L * ((chunk.x & 31) + (chunk.z & 31) * 32);
                    if (file.length() == 0) break;
                    if (file.length() < 8192) throw new IOException("Truncated region " + entry.getKey());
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
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) {
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                var pos = new BlockPos.MutableBlockPos(x, 0, z);
                int natural = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
                int floor = Integer.MIN_VALUE;
                for (var gate : gates) {
                    var local = gate.piece().local(x, z);
                    floor = Math.max(floor, gate.floor(local.getX(), local.getZ(), natural));
                }
                for (var piece : pieces) {
                    var local = piece.local(x, z);
                    var column = piece.column(world.templates, local);
                    boolean deck = bridge(piece, local);
                    if (column == null && !deck && !ladder(piece, local)) continue;
                    if (floor != Integer.MIN_VALUE) placeFloor(world, chunk, pos, floor, true);
                    placeColumn(world, chunk, pos, piece, column, deck, ladder(piece, local));
                    floor = Integer.MIN_VALUE;
                    break;
                }
                if (floor != Integer.MIN_VALUE) placeFloor(world, chunk, pos, floor, false);
            }
        }
        chunk.setAttached(DECORATED, world.conflicts.containsKey(cp.toLong()) ? -BlackwoodPlan.VERSION : BlackwoodPlan.VERSION);
        chunk.setUnsaved(true);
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
                                    BlackwoodTemplates.Column column, boolean deck, boolean ladder) {
        int base = piece.origin().getY();
        int ceiling = Math.max(top(chunk, pos), base + piece.kind().height + 2);
        for (int y = base; y <= ceiling; y++) {
            var at = pos.setY(y);
            var state = chunk.getBlockState(at);
            if (!editable(state) && !authored(state)) {
                conflict(world, chunk, pos);
                return;
            }
        }
        if (column != null && column.bottom() == 0) fill(chunk, pos, base - 1, ModBlocks.BIG_WALL_DOP.defaultBlockState());
        // Clear only occupied horizontal template columns. Empty template air elsewhere has no ownership.
        for (int y = base; y <= ceiling; y++) {
            var at = pos.setY(y);
            if (!chunk.getBlockState(at).isAir()) {
                chunk.removeBlockEntity(at);
                chunk.setBlockState(at, Blocks.AIR.defaultBlockState(), false);
            }
        }
        if (deck) chunk.setBlockState(pos.setY(base + 29), ModBlocks.BIG_WALL_DOP.defaultBlockState(), false);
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

    private static void placeFloor(World world, ChunkAccess chunk, BlockPos.MutableBlockPos pos, int y, boolean underWall) {
        int ceiling = Math.max(top(chunk, pos), y + 4);
        for (int at = y; at <= ceiling; at++) {
            if (!editable(chunk.getBlockState(pos.setY(at)))) {
                conflict(world, chunk, pos);
                return;
            }
        }
        fill(chunk, pos, y - 1, ModBlocks.ASPHODELITE_ROCK.defaultBlockState());
        chunk.setBlockState(pos.setY(y), (underWall ? ModBlocks.BIG_WALL_DOP : ModBlocks.ASHEN_PATH).defaultBlockState(), false);
        for (int at = y + 1; at <= ceiling; at++) {
            if (!chunk.getBlockState(pos.setY(at)).isAir()) chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
        }
    }

    private static int top(ChunkAccess chunk, BlockPos pos) {
        return Math.min(chunk.getMaxBuildHeight() - 1, chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX() & 15, pos.getZ() & 15) + 1);
    }

    private static void fill(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int from, BlockState fill) {
        int solid = 0;
        for (int y = from; y >= chunk.getMinBuildHeight(); y--) {
            var state = chunk.getBlockState(pos.setY(y));
            if (ground(state) || !editable(state)) {
                if (++solid == 3 || !editable(state)) break;
            } else {
                solid = 0;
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
        return id(state).getNamespace().equals(TearsOfInk.MOD_ID) && (id(state).getPath().startsWith("big_wall_")
                || state.is(ModBlocks.INK_LANTERN));
    }

    private static boolean editable(BlockState state) {
        return state.isAir() || state.canBeReplaced() && !state.hasBlockEntity() || !state.getFluidState().isEmpty() && !state.hasBlockEntity()
                || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.VINE)
                || ground(state) || state.is(ModBlocks.PALE_PLANKS) || state.is(ModBlocks.PALE_FENCE) || state.is(ModBlocks.PALE_STAIRS)
                || state.is(ModBlocks.TEARBLOOM) || state.is(Blocks.GLOW_LICHEN) || state.is(ModBlocks.BOGLEAF) || state.is(ModBlocks.BLOODROOT)
                || state.is(ModBlocks.FLESHBERRY) || state.is(ModBlocks.INKROOT) || state.is(ModBlocks.TARWEED)
                || state.is(ModBlocks.WATERBLOOM) || state.is(ModBlocks.DUCKWEED);
    }

    private static boolean ground(BlockState state) {
        var id = id(state);
        String path = id.getPath();
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.BEDROCK) || state.is(Blocks.CALCITE) || state.is(Blocks.SNOW_BLOCK)
                || (id.getNamespace().equals(TearsOfInk.MOD_ID) && (path.contains("asphodelite") || path.endsWith("_soil")
                || path.equals("ash") || path.equals("ashen_path"))) || path.endsWith("_ore");
    }

    private static ResourceLocation id(BlockState state) { return BuiltInRegistries.BLOCK.getKey(state.getBlock()); }

    private static int status(CommandSourceStack source) {
        World world = active;
        if (world == null || world.level.getServer() != source.getServer()) return 0;
        var plan = world.plan;
        String description = !world.disabled.isEmpty() ? world.disabled : "v" + BlackwoodPlan.VERSION + " center " + plan.centerX()
                + "," + plan.centerZ() + " half " + plan.half() + " with " + plan.pieces().size() + " modules, " + world.conflicts.size() + " conflicts";
        source.sendSuccess(() -> Component.literal("Blackwood wall: " + description), false);
        if (plan != null) {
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
        int checked = 0, missing = 0, skipped = 0, grates = 0, lanterns = 0;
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
                if (observed != cell.state(piece.rotation()) || cell.entity() != null && chunk.getBlockEntity(pos) == null) {
                    missing++;
                    if (first == null) first = pos;
                }
            }
        }
        var message = Component.literal("Blackwood geometry " + (gate ? "gate " : "corner ") + number + " checked=" + checked
                + " differences=" + missing + " unloaded=" + skipped + " grates=" + grates + " lanterns=" + lanterns
                + (first == null ? "" : " first=" + first.toShortString()));
        source.sendSuccess(() -> message, false);
        return missing == 0 && skipped == 0 ? 1 : 0;
    }

    private static int teleport(CommandSourceStack source, int number, boolean gate) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var level = ModDimensions.lands(source.getServer());
        var plan = level == null ? null : plan(level);
        if (plan == null) return 0;
        var pos = gate ? plan.gates().get(number - 1).front() : plan.corners().get(number - 1).above(45);
        var player = source.getPlayerOrException();
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        return 1;
    }
}
