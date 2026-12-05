package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.block.BattlefieldBannerBlockEntity;
import com.tarkrakov.tearsofink.block.BattlefieldSceneBlockEntity;
import com.tarkrakov.tearsofink.block.BattlefieldRelicPatchBlockEntity;
import com.tarkrakov.tearsofink.block.lantern.LanternBeaconBlockEntity;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.mojang.serialization.Codec;
import java.util.Arrays;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tarkrakov.tearsofink.pantheon.PantheonArenaScenes.*;
import static com.tarkrakov.tearsofink.pantheon.PantheonArenaScenes.Scene.*;

/** One server-owned reconstruction job in the installed author's temple. */
final class PantheonArena {
    private static final int VISITS = 4096, WRITES = 512;
    private static final long BUDGET_NS = 3_000_000;
    private static final int LOAD_TIMEOUT = 400;
    private static final String JOURNAL = "tearsofink_pantheon_scene_v1.txt";
    private static final TicketType<ChunkPos> TICKET = TicketType.create("tearsofink_pantheon_arena",
            Comparator.comparingLong(ChunkPos::toLong));
    private static final TicketType<ChunkPos> COMBAT_TICKET = TicketType.create("tearsofink_pantheon_combat",
            Comparator.comparingLong(ChunkPos::toLong));
    private static final BlockState CLOSED_GATE = Blocks.TINTED_GLASS.defaultBlockState();
    private static final BlockState OPEN_GATE = Blocks.AIR.defaultBlockState();
    private static final List<BlockPos> GATE = List.of(
            PantheonTemple.world(new BlockPos(57, 2, 39)), PantheonTemple.world(new BlockPos(58, 2, 39)),
            PantheonTemple.world(new BlockPos(57, 3, 39)), PantheonTemple.world(new BlockPos(58, 3, 39)));
    private static final AABB GATE_SPACE = new AABB(GATE.getFirst()).minmax(new AABB(GATE.getLast()));
    private static final AttachmentType<String> SCENE_DECOR = AttachmentRegistry.<String>builder()
            .persistent(Codec.STRING).buildAndRegister(TearsOfInk.id("pantheon_scene_decor"));
    private static final String ORION_PLAN = "orion_battlefield_v1";
    private static final ThreadLocal<Write> WRITE = new ThreadLocal<>();
    private static final AABB INTERIOR = new AABB(
            Vec3.atLowerCornerOf(PantheonTemple.world(new BlockPos(MIN_X, FLOOR, MIN_Z))),
            Vec3.atLowerCornerOf(PantheonTemple.world(new BlockPos(MAX_X + 1, CEILING + 1, MAX_Z + 1))));

    private enum Phase { LOADING, CHECKING, APPLYING }
    private record Write(ServerLevel level, BlockPos pos, BlockState state) {}
    private record Cell(BlockPos pos, BlockState[] states, BlockState oldBattlefield, BlockState oldBloom, boolean removableLantern) {
        BlockState state(Scene scene) { return states[scene.ordinal()]; }

        boolean accepts(BlockState state, Job job) {
            // A held/restarting V1 scene may still contain the former floor and bloom.
            // Accept only exact legacy states at their original coordinates.
            if ((job.source == ORION_BATTLEFIELD_V1 || job.target == ORION_BATTLEFIELD_V1)
                    && state.equals(oldBattlefield)) return true;
            if ((job.source == ORION_BLOOM_V1 || job.target == ORION_BLOOM_V1)
                    && state.equals(oldBloom)) return true;
            return state.equals(state(job.target)) || (job.source != null && state.equals(state(job.source)))
                    || (job.source == null && (state.equals(state(NEUTRAL))
                    || state.equals(state(FOREST)) || state.equals(state(ISLAND))));
        }
    }
    private record Layout(List<Cell> cells, List<ChunkPos> chunks, int freeColumns, BlockPos gateConflict) {}
    private record Stats(int writes, double durationMs, double peakMs) {}

    private static Scene selected = NEUTRAL;
    private static Scene transitionSource = NEUTRAL;
    private static Layout layout;
    private static Job job;
    private static boolean locked;
    private static boolean badJournal;
    private static String failure;
    private static Stats last;

    private static final class Job {
        final Scene source, target;
        final boolean inPlace;
        final long began = System.nanoTime();
        final Map<Long, LevelChunk> chunks = new HashMap<>();
        Phase phase = Phase.LOADING;
        int loadingTicks;
        int cursor;
        int writes;
        long peak;
        boolean tickets;

        Job(Scene source, Scene target) {
            this.source = source;
            this.target = target;
            this.inPlace = target == ORION_BLOOM_V1 && (source == ORION_BATTLEFIELD_V1 || source == target)
                    || target == ORION_BATTLEFIELD_V1 && source == target;
        }
    }

    private PantheonArena() {}

    static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var arena = Commands.literal("arena")
                    .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                    .then(Commands.literal("reset").executes(ctx -> request(ctx.getSource(), NEUTRAL)));
            for (Scene scene : Scene.values()) {
                if (scene == ORION_BATTLEFIELD_V1 || scene == ORION_BLOOM_V1 || scene == BERENGAR_BATTLEFIELD || scene == BERENGAR_GATE_V1 || scene == AZATOTH_ARENA_V1) continue;
                arena.then(Commands.literal(scene.id()).executes(ctx -> request(ctx.getSource(), scene)));
            }
            dispatcher.register(Commands.literal("tearsofink").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("pantheon").then(arena)));
        });
        ServerLifecycleEvents.SERVER_STARTED.register(PantheonArena::restore);
        ServerTickEvents.END_SERVER_TICK.register(PantheonArena::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> evacuate(handler.player));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            release(server.getLevel(PantheonTemple.DIMENSION));
            job = null;
            layout = null;
            locked = false;
            badJournal = false;
            failure = null;
            last = null;
            selected = NEUTRAL;
            transitionSource = NEUTRAL;
        });
    }

    static boolean allowsWrite(Level level, BlockPos pos, BlockState state) {
        Write permission = WRITE.get();
        return permission != null && permission.level() == level && permission.pos().equals(pos)
                && permission.state().equals(state);
    }

    private static boolean put(ServerLevel level, BlockPos pos, BlockState state) {
        WRITE.set(new Write(level, pos, state));
        try {
            return level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        } finally {
            WRITE.remove();
        }
    }

    private static Layout inspect() throws Exception {
        return inspect(PantheonEditor.baselineTemplate(), PantheonEditor.hasBaseline());
    }

    static void validateEditedTemplate(PantheonTemple.Template template) throws Exception {
        inspect(template, true);
    }

    static void invalidateLayout() { layout = null; }

    private static Layout inspect(PantheonTemple.Template template, boolean edited) throws Exception {
        var free = new boolean[WIDTH][DEPTH];
        var orionFree = new boolean[WIDTH][DEPTH];
        var original = edited ? PantheonTemple.load() : template;
        int columns = 0;
        for (int x = MIN_X; x <= MAX_X; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                BlockState floor = PantheonTemple.authored(template, new BlockPos(x, FLOOR, z));
                if (edited) {
                    if (floor.hasBlockEntity() || !floor.getFluidState().isEmpty()
                            || !floor.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, new BlockPos(x, FLOOR, z))) continue;
                } else if (!floor.is(ModBlocks.SANCTUM_FLOOR_TILE) && !floor.is(ModBlocks.SANCTUM_CARVED_TILE)) continue;
                boolean clear = true, battlefieldClear = true;
                for (int y = 2; y <= 21; y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    BlockState state = PantheonTemple.authored(template, at);
                    if (!state.isAir()) {
                        clear = false;
                        if (!OrionBattlefield.innerColumnPart(at, state, original)) battlefieldClear = false;
                    }
                }
                free[x - MIN_X][z - MIN_Z] = clear;
                orionFree[x - MIN_X][z - MIN_Z] = battlefieldClear;
                if (clear) columns++;
            }
        }
        // The 57x47 approved central footprint must still be made of the original planar tiles.
        if (!edited) {
            for (int x = 30; x <= 86; x++) {
                for (int z = 63; z <= 109; z++) {
                    if (!free[x - MIN_X][z - MIN_Z]) throw new IOException("Изменилась геометрия центрального поля");
                }
            }
        } else {
            // Preserve a walkable arrival route and the registered test target spawn.
            for (int x = 57; x <= 59; x++) for (int z = 45; z <= 86; z++) {
                if (!free[x - MIN_X][z - MIN_Z])
                    throw new IOException("Оставьте свободным центральный проход X 57..59, Z 45..86 (координаты схемы), полный пол и воздух над ним: " + x + ", " + z);
            }
        }
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        GATE.forEach(pos -> chunks.add(new ChunkPos(pos)));
        chunks.add(new ChunkPos(PantheonTemple.entrance()));
        List<Cell> cells = new ArrayList<>();
        Scene[] presets = Scene.values();
        Map<BlockPos, BlockState> gate = BerengarGate.blocks();
        BlockPos gateConflict = gate.keySet().stream()
                .filter(p -> !PantheonTemple.authored(template, p).isAir()
                        || !PantheonTemple.authored(template, p.atY(FLOOR))
                                .isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, p.atY(FLOOR)))
                .findFirst().orElse(null);
        // Keep the original iteration order, with only the gate's upper courses added above the mask.
        var positions = new ArrayList<BlockPos>(VOLUME + gate.size());
        for (int index = 0; index < VOLUME; index++) positions.add(local(index));
        gate.keySet().stream().filter(p -> p.getY() > CEILING).forEach(positions::add);
        for (BlockPos p : positions) {
            BlockState neutral = PantheonTemple.authored(template, p);
            if (PantheonBalcony.reserved(p) && neutral.isAir()) continue;
            BlockState gateState = gateConflict == null ? gate.get(p) : null;
            boolean withinMask = p.getY() <= CEILING;

            boolean baseFree = withinMask && free[p.getX() - MIN_X][p.getZ() - MIN_Z];
            boolean battleFree = withinMask && orionFree[p.getX() - MIN_X][p.getZ() - MIN_Z];
            boolean remove = withinMask && OrionBattlefield.innerColumnPart(p, neutral, original);
            if (!baseFree && !battleFree && !remove && gateState == null) continue;
            boolean lantern = remove && neutral.is(ModBlocks.INK_LANTERN);
            BlockState oldBattle = baseFree ? OrionBattlefield.legacyBlock(p, neutral, free, false) : neutral;
            BlockState oldBloom = baseFree ? OrionBattlefield.legacyBlock(p, neutral, free, true) : neutral;
            BlockState[] states = new BlockState[presets.length];
            boolean changes = false;
            for (Scene preset : presets) {
                boolean orion = preset == ORION_BATTLEFIELD_V1 || preset == ORION_BLOOM_V1
                        || preset == BERENGAR_BATTLEFIELD || preset == BERENGAR_GATE_V1;
                BlockState state = neutral;
                if (orion && (battleFree || remove)) {
                    BlockState stripped = remove ? Blocks.AIR.defaultBlockState() : neutral;
                    state = battleFree ? preset.block(p, stripped, orionFree) : stripped;
                } else if (!orion && baseFree) state = preset.block(p, neutral, free);
                if (preset == BERENGAR_GATE_V1 && gateState != null) state = gateState;
                if (neutral.hasBlockEntity() && !lantern
                        || state.hasBlockEntity() && !(lantern && state.equals(neutral)) && !ownsDecorState(state, preset))
                    throw new IOException("Блок-сущность в маске арены");
                states[preset.ordinal()] = state;
                changes |= !state.equals(neutral);
            }
            if (!changes && oldBattle.equals(neutral) && oldBloom.equals(neutral)) continue;
            BlockPos world = PantheonTemple.world(p);
            cells.add(new Cell(world, states, oldBattle, oldBloom, lantern));
            chunks.add(new ChunkPos(world));
        }
        verifyBasin(template, cells);
        return new Layout(List.copyOf(cells), List.copyOf(chunks), columns, gateConflict);
    }

    private static void verifyBasin(PantheonTemple.Template template, List<Cell> cells) throws IOException {
        var island = new HashMap<BlockPos, BlockState>();
        for (Cell cell : cells) island.put(PantheonTemple.local(cell.pos()), cell.states()[Scene.ISLAND.ordinal()]);
        for (var entry : island.entrySet()) {
            if (!entry.getValue().is(Blocks.WATER)) continue;
            BlockPos source = entry.getKey();
            for (Direction direction : List.of(Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
                BlockPos neighbor = source.relative(direction);
                BlockState state = island.get(neighbor);
                if (state == null) state = PantheonTemple.authored(template, neighbor);
                if (direction != Direction.DOWN && state.is(Blocks.WATER)) continue;
                if (!state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, neighbor)) {
                    throw new IOException("Негерметичная граница бассейна " + neighbor.toShortString());
                }
            }
        }
    }

    private static Path journal(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(JOURNAL);
    }

    private static void restore(MinecraftServer server) {
        // The edit journal owns the neutral world until save/cancel, including after a restart.
        if (PantheonEditor.active()) return;
        Path file = journal(server);
        if (Files.notExists(file)) return;
        locked = true;
        try {
            String[] ids = Files.readString(file).strip().split("\\s+");
            if (ids.length < 1 || ids.length > 2) throw new IOException("Invalid arena scene journal");
            Scene destination = byId(ids[ids.length - 1]);
            Scene from = ids.length == 1 ? null : byId(ids[0]);
            if (from == null && (destination == ORION_BATTLEFIELD_V1 || destination == ORION_BLOOM_V1))
                throw new IOException("Missing prior scene in Orion transition");
            layout = inspect();
            verifyGateLayout(from, destination);
            transitionSource = from;
            selected = destination;
            job = new Job(from, destination);
        } catch (Exception ex) {
            badJournal = true;
            failure = ex.getMessage();
            TearsOfInk.LOGGER.error("Pantheon arena: cannot restore its saved scene", ex);
        }
    }

    static String preparationProblem(Scene target) {
        if (target != BERENGAR_GATE_V1) return null;
        try {
            prepareLayout(NEUTRAL, target);
            return null;
        } catch (Exception ex) {
            return ex.toString();
        }
    }

    private static void prepareLayout(Scene source, Scene target) throws Exception {
        if (layout == null) layout = inspect();
        verifyGateLayout(source, target);
    }

    private static void verifyGateLayout(Scene source, Scene target) throws IOException {
        if ((source == BERENGAR_GATE_V1 || target == BERENGAR_GATE_V1) && layout.gateConflict() != null)
            throw new IOException("Конфликт ворот Беренгара с основанием храма: " + layout.gateConflict().toShortString());
    }

    static Scene byId(String id) throws IOException {
        for (Scene scene : Scene.values()) if (scene.id().equals(id)) return scene;
        throw new IOException("Unknown arena scene: " + id);
    }

    private static void save(MinecraftServer server, Scene source, Scene target) throws IOException {
        Path file = journal(server);
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "pantheon-arena-", ".tmp");
        try {
            Files.writeString(temp, (source == null ? "" : source.id() + " ") + target.id() + "\n");
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    static Scene selected() { return selected; }
    static boolean preparing() { return job != null; }

    static boolean neutralReady() { return ready(NEUTRAL); }
    static boolean ready(Scene scene) { return !locked && job == null && selected == scene; }
    static String sceneStatus() { return selected.id() + (failure == null ? "" : " / " + failure); }
    static String failure() { return failure; }

    static void retainCombatArea(ServerLevel level, boolean keep) {
        if (layout == null) return;
        for (ChunkPos pos : layout.chunks()) {
            if (keep) level.getChunkSource().addRegionTicket(COMBAT_TICKET, pos, 2, pos);
            else level.getChunkSource().removeRegionTicket(COMBAT_TICKET, pos, 2, pos);
        }
    }

    static boolean clearGatePets(ServerLevel level) {
        return PantheonPets.evacuate(level, GATE_SPACE, pet -> true);
    }

    static boolean closeCombatGate(ServerLevel level) { return gate(level, CLOSED_GATE); }
    static boolean openCombatGate(ServerLevel level) { return gate(level, OPEN_GATE); }

    static int request(CommandSourceStack source, Scene target) {
        if (PantheonCombat.sceneOwned()) {
            source.sendFailure(Component.translatable("message.tears-of-ink.pantheon.combat.busy"));
            return 0;
        }
        ServerLevel level = source.getServer().getLevel(PantheonTemple.DIMENSION);
        String problem = changeScene(level, target);
        if (problem != null) {
            source.sendFailure(Component.literal(problem));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Началась смена сцены на " + target.id()
                + ". Проход откроется автоматически."), false);
        return 1;
    }

    static String changeScene(ServerLevel level, Scene target) {
        if (PantheonEditor.active()) return "Пантеон в режиме редактирования.";
        if (level == null || !PantheonTemple.ready(level) || badJournal || job != null)
            return "Арена сейчас недоступна. Проверьте arena status.";
        Scene from = locked ? transitionSource : selected;
        if (locked && target != selected) return "Retry the interrupted scene first.";
        try {
            prepareLayout(from, target);
            save(level.getServer(), from, target);
        } catch (Exception ex) {
            return "Арена: не удалось сохранить переход. " + ex.getMessage();
        }
        transitionSource = from;
        selected = target;
        locked = true;
        failure = null;
        job = new Job(from, target);
        for (ServerPlayer player : List.copyOf(level.players())) evacuate(player);
        return null;
    }

    private static void evacuate(ServerPlayer player) {
        if (!locked || job != null && job.inPlace || !PantheonTemple.isTemple(player.level()) || !player.isAlive() || player.getZ() < 39) return;
        sendToHub(player);
    }

    static void sendToHub(ServerPlayer player) {
        PantheonPets.evacuateOwner(player.serverLevel(), player.getUUID());
        Vec3 to = Vec3.atBottomCenterOf(PantheonTemple.entrance());
        player.stopRiding();
        player.connection.teleport(to.x, to.y, to.z, 0, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private static void tick(MinecraftServer server) {
        if (!locked) return;
        ServerLevel level = server.getLevel(PantheonTemple.DIMENSION);
        if (level == null) return;
        for (ServerPlayer player : List.copyOf(level.players())) evacuate(player);
        Job active = job;
        if (active == null || !PantheonTemple.ready(level)) return;

        if (active.phase == Phase.LOADING) {
            if (!active.tickets) {
                for (ChunkPos pos : layout.chunks()) level.getChunkSource().addRegionTicket(TICKET, pos, 2, pos);
                active.tickets = true;
            }
            if (++active.loadingTicks > LOAD_TIMEOUT) {
                fail(level, "истёк срок загрузки чанков");
                return;
            }
            for (ChunkPos pos : layout.chunks()) {
                var chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
                // Chunk blocks can be ready before persistent entities are read from disk.
                if (chunk == null || !chunk.getFullStatus().isOrAfter(FullChunkStatus.ENTITY_TICKING)
                        || !level.areEntitiesLoaded(pos.toLong())) return;
                active.chunks.put(pos.toLong(), chunk);
            }
            if (!clearGatePets(level)) {
                active.loadingTicks = 0;
                warnBlockedByPets(level);
                return;
            }
            if (!gate(level, CLOSED_GATE)) {
                fail(level, "проём занят посторонним блоком");
                return;
            }
            active.phase = Phase.CHECKING;
            return;
        }

        // This also runs again for entities loaded while a batch was in progress.
        if (!PantheonPets.evacuateArena(level, pet -> true)) {
            warnBlockedByPets(level);
            return;
        }
        if (!active.inPlace && active.target != NEUTRAL
                && (occupied(level, INTERIOR) || (active.target == BERENGAR_GATE_V1 || active.source == BERENGAR_GATE_V1)
                && occupied(level, BerengarGate.UPPER_MASONRY))) {
            fail(level, "внутри маски осталась сущность");
            return;
        }
        runBatch(level, active);
    }

    static void warnBlockedByPets(ServerLevel level) {
        if (level.getGameTime() % 100 != 0) return;
        for (ServerPlayer player : level.players())
            player.displayClientMessage(Component.translatable("message.tears-of-ink.pantheon.pets_waiting"), true);
    }

    private static boolean occupied(ServerLevel level, AABB area) {
        return !level.getEntitiesOfClass(Entity.class, area, entity -> !(entity instanceof ServerPlayer)).isEmpty();
    }

    private static void runBatch(ServerLevel level, Job active) {
        long start = System.nanoTime();
        int writes = 0;
        int visited = 0;
        while (active.cursor < layout.cells().size() && visited++ < VISITS && writes < WRITES
                && System.nanoTime() - start < BUDGET_NS) {
            Cell cell = layout.cells().get(active.cursor++);
            BlockPos pos = cell.pos();
            var chunk = active.chunks.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
            BlockState existing = chunk.getBlockState(pos);
            if (!cell.accepts(existing, active) || !ownedDecor(chunk, pos, existing, cell.removableLantern())) {
                fail(level, "посторонний блок " + pos.toShortString());
                return;
            }
            if (active.phase == Phase.CHECKING) continue;
            BlockState target = cell.state(active.target);
            if (!existing.equals(target)) {
                if (!put(level, pos, target)) {
                    fail(level, "запись отклонена в " + pos.toShortString());
                    return;
                }
                if (target.hasBlockEntity() && !markDecor(level, pos, target, cell.removableLantern(), active.target)) {
                    fail(level, "не создана декорация в " + pos.toShortString());
                    return;
                }
                writes++;
            }
        }
        active.writes += writes;
        active.peak = Math.max(active.peak, System.nanoTime() - start);
        if (active.cursor != layout.cells().size()) return;
        if (active.phase == Phase.CHECKING) {
            active.phase = Phase.APPLYING;
            active.cursor = 0;
            return;
        }
        if (!PantheonCombat.holdsGate() && !gate(level, OPEN_GATE)) {
            fail(level, "проём изменён");
            return;
        }
        // Flush the previous transition before replacing its intent with a new one.
        try {
            level.getChunkSource().save(true);
            save(level.getServer(), active.target, active.target);
            transitionSource = active.target;
        } catch (Exception ex) {
            fail(level, "cannot commit arena transition: " + ex.getMessage());
            return;
        }
        last = new Stats(active.writes, (System.nanoTime() - active.began) / 1_000_000.0, active.peak / 1_000_000.0);
        TearsOfInk.LOGGER.info("Pantheon arena: READY {} | {} writes | {} ms | max batch {} ms",
                selected.id(), last.writes(), last.durationMs(), last.peakMs());
        release(level);
        job = null;
        locked = false;
        if (PantheonCombat.sceneOwned()) return;
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(Component.translatable(selected == NEUTRAL
                    ? "message.tears-of-ink.pantheon.arena.restored"
                    : "message.tears-of-ink.pantheon.arena.ready"), true);
        }
    }

    private static boolean ownsDecorState(BlockState state, Scene scene) {
        return (scene == ORION_BATTLEFIELD_V1 || scene == ORION_BLOOM_V1 || scene == BERENGAR_BATTLEFIELD || scene == BERENGAR_GATE_V1)
                && (state.is(ModBlocks.BATTLEFIELD_BANNER) || state.is(ModBlocks.BATTLEFIELD_SCENE)
                || state.is(ModBlocks.BATTLEFIELD_RELIC_PATCH))
                || scene == BERENGAR_GATE_V1 && state.is(ModBlocks.INK_LANTERN);
    }

    private static boolean ownedDecor(LevelChunk chunk, BlockPos pos, BlockState state, boolean removableLantern) {
        var entity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK);
        if (!state.hasBlockEntity()) return entity == null;
        if (removableLantern && state.is(ModBlocks.INK_LANTERN)) return entity instanceof LanternBeaconBlockEntity;
        if (entity == null) return false;
        String plan = entity.getAttached(SCENE_DECOR);
        if (state.is(ModBlocks.INK_LANTERN))
            return BERENGAR_GATE_V1.id().equals(plan) && entity instanceof LanternBeaconBlockEntity;
        if (!ORION_PLAN.equals(plan) && !BERENGAR_BATTLEFIELD.id().equals(plan)
                && !BERENGAR_GATE_V1.id().equals(plan)) return false;
        if (state.is(ModBlocks.BATTLEFIELD_BANNER)) return entity instanceof BattlefieldBannerBlockEntity;
        if (state.is(ModBlocks.BATTLEFIELD_RELIC_PATCH)) return entity instanceof BattlefieldRelicPatchBlockEntity
                && Arrays.equals(entity.getUpdateTag(chunk.getLevel().registryAccess()).getIntArray("Contacts"),
                        OrionBattlefield.patchContacts(state, pos));
        return state.is(ModBlocks.BATTLEFIELD_SCENE) && entity instanceof BattlefieldSceneBlockEntity
                && Arrays.equals(entity.getUpdateTag(chunk.getLevel().registryAccess()).getIntArray("Contacts"),
                        OrionBattlefield.contacts(state));
    }

    private static boolean markDecor(ServerLevel level, BlockPos pos, BlockState state, boolean removableLantern, Scene target) {
        var entity = level.getBlockEntity(pos);
        if (removableLantern && state.is(ModBlocks.INK_LANTERN)) return entity instanceof LanternBeaconBlockEntity;
        if (state.is(ModBlocks.BATTLEFIELD_RELIC_PATCH) && entity instanceof BattlefieldRelicPatchBlockEntity patch)
            patch.configure(OrionBattlefield.patchContacts(state, pos));
        else if (state.is(ModBlocks.BATTLEFIELD_SCENE) && entity instanceof BattlefieldSceneBlockEntity scene)
            scene.configure(OrionBattlefield.contacts(state));
        else if (!(state.is(ModBlocks.BATTLEFIELD_BANNER) && entity instanceof BattlefieldBannerBlockEntity)
                && !(target == BERENGAR_GATE_V1 && state.is(ModBlocks.INK_LANTERN)
                && entity instanceof LanternBeaconBlockEntity))
            return false;
        entity.setAttached(SCENE_DECOR, target == BERENGAR_BATTLEFIELD || target == BERENGAR_GATE_V1 ? target.id() : ORION_PLAN);
        entity.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        return true;
    }

    private static boolean gate(ServerLevel level, BlockState target) {
        for (BlockPos pos : GATE) {
            BlockState state = level.getBlockState(pos);
            if (!state.equals(OPEN_GATE) && !state.equals(CLOSED_GATE)) return false;
        }
        for (BlockPos pos : GATE) {
            if (!level.getBlockState(pos).equals(target) && !put(level, pos, target)) return false;
        }
        return true;
    }

    private static void fail(ServerLevel level, String why) {
        failure = why;
        release(level);
        job = null;
        TearsOfInk.LOGGER.error("Pantheon arena remains closed: {}", why);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(Component.translatable("message.tears-of-ink.pantheon.arena.failed", why), false);
        }
    }

    private static void release(ServerLevel level) {
        if (level == null || job == null || !job.tickets) return;
        for (ChunkPos pos : layout.chunks()) level.getChunkSource().removeRegionTicket(TICKET, pos, 2, pos);
    }

    private static int status(CommandSourceStack source) {
        String phase = failure != null ? "CLOSED — " + failure
                : job != null ? (selected == NEUTRAL ? "RESTORING " : "PREPARING ") + job.phase
                + " " + job.cursor + "/" + layout.cells().size() + ", записей " + job.writes
                : selected == NEUTRAL ? "NEUTRAL" : "READY";
        String mask = layout == null ? "" : ", колонны маски " + layout.freeColumns() + ", ячеек " + layout.cells().size()
                + ", чанков " + layout.chunks().size();
        String timing = last == null ? "" : String.format(java.util.Locale.ROOT,
                ", последний переход %.1f мс, пик порции %.2f мс, записей %d", last.durationMs(), last.peakMs(), last.writes());
        source.sendSuccess(() -> Component.literal("Pantheon arena: " + phase + " | " + selected.id()
                + " | " + selected.lighting + " | конверт " + WIDTH + "×" + DEPTH + "×" + (CEILING - FLOOR + 1)
                + mask + timing), false);
        return 1;
    }
}
