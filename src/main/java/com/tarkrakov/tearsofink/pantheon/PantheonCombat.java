package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.travel.CombatAttribution;
import com.tarkrakov.tearsofink.travel.PetTravel;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothEntity;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothCrystal;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.tarkrakov.tearsofink.item.VictoryPrizeItem;
import com.tarkrakov.tearsofink.item.BerengarRewardItem;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodEncounter;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import com.tarkrakov.tearsofink.entity.orion.OrionEntity;
import com.tarkrakov.tearsofink.entity.berengar.BerengarEntity;
import com.tarkrakov.tearsofink.mixin.PantheonPlayerListAccessor;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static com.tarkrakov.tearsofink.pantheon.PantheonArenaScenes.Scene.*;

/** One cooperative trial. The altar owns the scene independently of the active fight. */
public final class PantheonCombat {
    private static final int ENTRY_WINDOW = 10 * 20;
    private static final int EMPTY_TIMEOUT = 120 * 20;
    private static final int TRANSITION_TIMEOUT = 60 * 20;
    private static final int PASSAGE_Z = 39;
    private static final int HUB_LIMIT_Z = 19;
    private static final AABB PET_ENTRY = new AABB(-46, 80, PASSAGE_Z + 1, 48, 102, 133);
    private static final String ENTITY_TAG = "toi.pantheon.session.";
    private static final String TARGET_TAG = "toi.pantheon.target";
    private static final String LEAVE_BALCONY = "/pantheon leave_balcony";
    private static final String LANG = "message.tears-of-ink.pantheon.combat.";

    private enum Phase {
        PREPARING, OPEN, FIGHT, FINALE, RETAINED_WON, RETAINED_FAILED, RETAINED_STOPPED, RESETTING;

        boolean retained() {
            return this == RETAINED_WON || this == RETAINED_FAILED || this == RETAINED_STOPPED;
        }
    }

    private static final class Session {
        final UUID id, initiator;
        final PantheonTrial trial;
        final PantheonMode mode;
        final boolean practice;
        final UUID target;
        final PantheonArenaScenes.Scene scene;
        final Set<UUID> admittedFollowers = new LinkedHashSet<>();
        final Set<UUID> members = new LinkedHashSet<>();
        final Set<UUID> eliminated = new LinkedHashSet<>();
        final Set<UUID> viewers = new LinkedHashSet<>();
        Phase phase = Phase.PREPARING;
        long deadline;
        long entryEnds;
        long deathTick = Long.MIN_VALUE;
        boolean cleared;
        boolean restored;
        boolean completed;
        boolean waitingForPets;
        String reason = "";

        Session(UUID id, UUID initiator, PantheonTrial trial, UUID target, PantheonArenaScenes.Scene scene,
                PantheonMode mode, boolean practice) {
            this.id = id;
            this.initiator = initiator;
            this.trial = trial;
            this.target = target;
            this.scene = scene;
            this.mode = mode;
            this.practice = practice;
        }
    }

    private record Prize(UUID session, UUID player, String trial, PantheonMode mode) {}
    private static final List<Prize> pendingPrizes = new ArrayList<>();

    private static final Set<UUID> practicePlayers = new LinkedHashSet<>();
    private static final PantheonVictories victories = new PantheonVictories();
    private static final AttachmentType<CompoundTag> VICTORY_BACKUP = AttachmentRegistry.<CompoundTag>builder()
            .persistent(CompoundTag.CODEC).copyOnDeath().buildAndRegister(TearsOfInk.id("pantheon_victory_backup"));
    private static ListTag savedHistory;
    private static boolean historyWritable = true;

    private static Session session;
    private static final Set<UUID> pendingHub = new LinkedHashSet<>();
    private static String recoveryError;
    private static boolean unreadableJournal;
    private static String lastResult;
    private static boolean pendingDirty;
    private static boolean reconciling;
    private static volatile boolean stopping;

    private PantheonCombat() {}

    static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("tearsofink").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("pantheon").then(Commands.literal("combat")
                                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                                .then(Commands.literal("azatoth").then(Commands.argument("attack", StringArgumentType.word())
                                        .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                AzatothEntity.diagnostics(), builder))
                                        .executes(ctx -> azatothDiagnostic(ctx.getSource(), StringArgumentType.getString(ctx, "attack")))))
                                .then(Commands.literal("progress").then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> progress(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                                .then(Commands.literal("practice").then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(ctx ->
                                                setPractice(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        BoolArgumentType.getBool(ctx, "enabled"))))))
                                .then(Commands.literal("abort").executes(ctx -> abort(ctx.getSource())))))));
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("pantheon").then(Commands.literal("leave_balcony")
                        .executes(ctx -> leaveBalcony(ctx.getSource().getPlayerOrException()) ? 1 : 0))));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer viewer) || !observing(viewer)) return InteractionResult.PASS;
            if (PantheonBalcony.EXIT.equals(hit.getBlockPos()) && leaveBalcony(viewer)) return InteractionResult.SUCCESS;
            return InteractionResult.FAIL;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> observing(player)
                ? InteractionResultHolder.fail(player.getItemInHand(hand))
                : InteractionResultHolder.pass(player.getItemInHand(hand)));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                observing(player) || observing(entity) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                observing(player) || observing(entity) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
                observing(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        ServerLifecycleEvents.SERVER_STARTED.register(PantheonCombat::recover);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> stopping = true);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            session = null;
            pendingHub.clear();
            pendingPrizes.clear();
            victories.clear();
            savedHistory = null;
            historyWritable = true;
            practicePlayers.clear();
            unreadableJournal = false;
            pendingDirty = false;
            reconciling = false;
            recoveryError = null;
            lastResult = null;
        });
        ServerTickEvents.START_WORLD_TICK.register(level -> {
            if (activeCombat() && PantheonTemple.isTemple(level)) enforcePlayers(level);
        });
        OrionMusic.init();
        BerengarMusic.init();
        AzatothMusic.init();
        PantheonPrestige.init();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tick(server);
            syncOrionMusic(server);
            syncBerengarMusic(server);
            syncAzatothMusic(server);
            if (server.getTickCount() % 40 == 0 && !reconciling && recoveryError == null)
                server.getPlayerList().getPlayers().forEach(PantheonCombat::syncVictoryBackup);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            onArrival(handler.player);
            syncVictoryBackup(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            // Shutdown disconnects can run on Netty, after the arena has released its scene.
            // Leave the durable combat journal for startup recovery in that case.
            if (!stopping) server.execute(() -> {
                if (!stopping && server.isRunning()) forfeit(handler.player);
            });
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((previous, next, alive) -> onArrival(next));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if (PantheonTemple.isTemple(origin)) {
                if (session != null && session.viewers.remove(player.getUUID())) {
                    pendingHub.remove(player.getUUID());
                    persist(origin);
                }
                forfeit(player);
            }
            if (PantheonTemple.isTemple(destination)) onArrival(player);
        });
        ServerEntityEvents.ENTITY_LOAD.register(PantheonCombat::entityLoaded);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> allowDamage(victim, source));
        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            if (isTrialTarget(victim) && session != null && session.target.equals(victim.getUUID())
                    && session.phase == Phase.FIGHT) session.deathTick = victim.level().getGameTime();
        });
    }

    static boolean sceneOwned() { return session != null || recoveryError != null || PantheonAltar.hasTransfer(); }

    static boolean activeCombat() {
        return recoveryError != null || session != null && !session.phase.retained();
    }

    static boolean canExtract() {
        return !reconciling && recoveryError == null && (session == null
                ? PantheonArena.neutralReady() : session.phase.retained()
                && session.completed && PantheonArena.ready(sceneFor(session)));
    }

    static boolean canStart(ServerLevel level) {
        return !sceneOwned() && !PantheonEditor.active() && PantheonTemple.ready(level)
                && PantheonArena.neutralReady() && PantheonAltar.placed(level) != null;
    }

    /** Only a boss bound to the current combat session can access its modifiers. */
    public static PantheonMode modeFor(Mob boss) {
        return !reconciling && recoveryError == null && session != null && session.phase == Phase.FIGHT
                && session.target.equals(boss.getUUID()) && isTrialTarget(boss) && boss.getTags().contains(ownershipTag())
                ? session.mode : PantheonMode.NORMAL;
    }

    /**
     * Durable entitlement for prestige rewards. The tuple is its idempotency key.
     * A trophy provider must persist its receipt with the reward before acknowledging the grant.
     */
    public record FirstAscensionVictory(UUID player, ResourceLocation trial, UUID session) {}

    public static Optional<FirstAscensionVictory> firstAscensionVictory(
            MinecraftServer server, UUID player, ResourceLocation trial) {
        if (!server.isSameThread()) throw new IllegalStateException("Pantheon victories require the server thread");
        if (recoveryError != null || reconciling) return Optional.empty();
        return Optional.ofNullable(victories.firstWin(player, trial, PantheonMode.ASCENSION_3))
                .map(won -> new FirstAscensionVictory(player, trial, won));
    }

    static boolean unlocked(ServerPlayer player, PantheonTrial trial, PantheonMode mode) {
        return trial.supports(mode) && (practice(player) || victories.unlocked(player.getUUID(), trial.id(), mode));
    }

    static boolean practice(ServerPlayer player) { return practicePlayers.contains(player.getUUID()); }
    static boolean activePractice() { return session != null && session.practice; }
    static PantheonMode activeMode() { return session == null ? null : session.mode; }

    static UUID sceneOwner() { return session == null ? null : session.id; }

    static boolean relicExtracted(ServerLevel level, UUID owner) {
        if (owner == null) return session == null;
        if (session == null || !owner.equals(session.id)) return false;
        if (session.phase == Phase.RESETTING) return true;
        if (!session.phase.retained() || !session.completed || PantheonAltar.occupied(level)) return false;
        phase(level, Phase.RESETTING, TRANSITION_TIMEOUT);
        return persist(level);
    }

    static boolean holdsGate() {
        return reconciling || activeCombat() && (session == null || session.phase != Phase.OPEN);
    }

    static boolean canStop(ServerPlayer player) {
        return !reconciling && session != null && !observing(player)
                && (session.initiator.equals(player.getUUID()) || player.hasPermissions(2))
                && (session.phase == Phase.PREPARING || session.phase == Phase.OPEN || session.phase == Phase.FIGHT);
    }

    static boolean stop(ServerPlayer player, ServerLevel level) {
        if (!canStop(player)) return false;
        retain(level, Phase.RETAINED_STOPPED, "cancelled");
        return true;
    }

    static boolean start(ServerPlayer player, ServerLevel level, PantheonTrial trial, PantheonMode mode) {
        if (!(player.containerMenu instanceof PantheonAltarMenu menu) || !menu.stillValid(player)
                || trial == null || trial != PantheonAltar.placed(level) || !canStart(level) || !eligible(player)) {
            player.sendSystemMessage(Component.translatable(LANG + "busy"));
            return false;
        }
        if (!unlocked(player, trial, mode)) return false;
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendSystemMessage(Component.translatable(LANG + "error", "Peaceful"));
            return false;
        }
        String problem = PantheonArena.preparationProblem(trial.scene());
        if (problem != null) {
            player.sendSystemMessage(Component.translatable(LANG + "error", problem));
            return false;
        }
        session = new Session(UUID.randomUUID(), player.getUUID(), trial, UUID.randomUUID(), trial.scene(), mode, practice(player));
        phase(level, Phase.PREPARING, TRANSITION_TIMEOUT);
        if (!persist(level)) return false;
        problem = PantheonArena.changeScene(level, session.scene);
        if (problem != null) {
            error(level, problem);
            return false;
        }
        PantheonArena.retainCombatArea(level, true);
        announce(level, "preparing");
        for (ServerPlayer present : level.players()) announceMode(present);
        return true;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(PantheonTemple.DIMENSION);
        if (level == null) return;
        if ((session == null || !session.phase.retained()) && PantheonTemple.ready(level)) {
            PantheonPets.evacuateArena(level, pet -> !keepsPetOnArena(level, pet));
        }
        if (reconciling && PantheonTemple.ready(level)) reconcile(level);
        if (reconciling) return;
        if (recoveryError != null) {
            if (PantheonTemple.ready(level) && PantheonArena.clearGatePets(level))
                PantheonArena.closeCombatGate(level);
            return;
        }
        if (!pendingPrizes.isEmpty() && level.getGameTime() % 20 == 0) {
            deliverPrizes(level);
            if (recoveryError != null) return;
        }
        if (session == null) {
            if (pendingDirty) persist(level);
            return;
        }
        long now = level.getGameTime();
        switch (session.phase) {
            case PREPARING -> {
                if (PantheonArena.ready(session.scene)) {
                    try {
                        open(level);
                    } catch (RuntimeException ex) {
                        TearsOfInk.LOGGER.error("Pantheon target creation failed", ex);
                        error(level, "target creation failed");
                    }
                }
                else if (PantheonArena.failure() != null) error(level, PantheonArena.failure());
                else if (now >= session.deadline) error(level, "preparing timeout");
            }
            case OPEN -> tickOpen(level, now);
            case FIGHT -> tickFight(level);
            case FINALE -> tickFinale(level);
            case RETAINED_WON, RETAINED_FAILED, RETAINED_STOPPED -> tickRetained(level);
            case RESETTING -> tickReset(level);
        }
    }

    private static void syncOrionMusic(MinecraftServer server) {
        ServerLevel level = server.getLevel(PantheonTemple.DIMENSION);
        if (level != null && session != null && session.phase == Phase.FIGHT
                && recoveryError == null && !reconciling && target(level) instanceof OrionEntity orion) {
            OrionMusic.sync(server, session.id, orion.musicStage(), opponents(orion));
        } else {
            OrionMusic.sync(server, null, OrionMusic.Stage.OFF, List.of());
        }
    }

    private static void syncBerengarMusic(MinecraftServer server) {
        BerengarMusic.sync(server, sanctuaryBerengarScore(server),
                com.tarkrakov.tearsofink.world.blackwood.BlackwoodEncounter.score(server));
    }

    private static BerengarMusic.Score sanctuaryBerengarScore(MinecraftServer server) {
        ServerLevel level = server.getLevel(PantheonTemple.DIMENSION);
        if (level != null && session != null && recoveryError == null && !reconciling
                && (session.phase == Phase.FIGHT || session.phase == Phase.FINALE)
                && target(level) instanceof BerengarEntity berengar) {
            if (session.phase == Phase.FINALE) {
                // Keep the music channel claimed while the warrior dies, including after his score has faded.
                return new BerengarMusic.Score(session.id, BerengarMusic.Stage.FINALE, finaleWitnesses(level));
            } else {
                return new BerengarMusic.Score(session.id, berengar.musicStage(), opponents(berengar));
            }
        }
        return null;
    }

    private static void syncAzatothMusic(MinecraftServer server) {
        ServerLevel level = server.getLevel(PantheonTemple.DIMENSION);
        if (level != null && session != null && recoveryError == null && !reconciling
                && (session.phase == Phase.FIGHT || session.phase == Phase.FINALE)
                && target(level) instanceof AzatothEntity azatoth) {
            List<ServerPlayer> listeners = session.phase == Phase.FINALE ? finaleWitnesses(level) : opponents(azatoth);
            AzatothMusic.sync(server, session.id, azatoth.musicStage(), listeners);
        } else {
            AzatothMusic.sync(server, null, AzatothMusic.Stage.OFF, List.of());
        }
    }

    private static List<ServerPlayer> finaleWitnesses(ServerLevel level) {
        return level.players().stream().filter(player -> session.members.contains(player.getUUID())
                && !session.eliminated.contains(player.getUUID()) && eligible(player) && inside(player)).toList();
    }

    private static void open(ServerLevel level) {
        Mob mob = session.trial.create().apply(level);
        var block = session.trial.spawn();
        Vec3 at = Vec3.atBottomCenterOf(block);
        if (mob == null || !targetInside(mob, at) || !level.getFluidState(block).isEmpty()
                || !level.getBlockState(block.below()).isFaceSturdy(level, block.below(), Direction.UP)
                || !level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(at))) {
            error(level, "unsafe target spawn " + block.toShortString());
            return;
        }
        mob.setUUID(session.target);
        mob.moveTo(at.x, at.y, at.z, 180, 0);
        mob.setNoAi(true);
        mob.setInvulnerable(true);
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        mob.skipDropExperience();
        mob.addTag(TARGET_TAG);
        mob.addTag(ownershipTag());
        syncAscensionAura(mob);
        if (session.scene == BERENGAR_GATE_V1 && mob instanceof BerengarEntity berengar
                && !berengar.canIntroduce()) {
            retain(level, Phase.RETAINED_FAILED, "blocked_entrance");
            TearsOfInk.LOGGER.warn("Berengar entrance path blocked from {} to {}", BerengarGate.SPAWN, BerengarGate.LANDING);
            return;
        }
        if (!level.addFreshEntity(mob)) {
            error(level, "target spawn rejected");
            return;
        }
        phase(level, Phase.OPEN, EMPTY_TIMEOUT);
        if (!persist(level)) return;
        if (!PantheonArena.openCombatGate(level)) {
            error(level, "could not open combat gate");
            return;
        }
        announce(level, "open");
    }

    private static void tickOpen(ServerLevel level, long now) {
        Mob mob = target(level);
        if (mob == null || !mob.isAlive() || !targetInside(mob)) {
            retain(level, Phase.RETAINED_FAILED, "missing");
            return;
        }
        Set<UUID> entrants = new LinkedHashSet<>();
        for (ServerPlayer player : level.players()) {
            if (eligible(player) && inside(player)) entrants.add(player.getUUID());
        }
        if (!entrants.equals(session.members)) {
            session.members.clear();
            session.members.addAll(entrants);
            if (!persist(level)) return;
        }
        if (entrants.isEmpty()) {
            session.entryEnds = 0;
            if (now >= session.deadline) retain(level, Phase.RETAINED_FAILED, "empty");
            return;
        }
        if (session.entryEnds == 0) {
            session.entryEnds = now + ENTRY_WINDOW;
            announce(level, "entry");
        }
        if (now < session.entryEnds) return;
        for (ServerPlayer player : level.players()) {
            if (entrants.contains(player.getUUID()) && session.admittedFollowers.add(player.getUUID()))
                PantheonPets.admit(player, body -> PET_ENTRY.contains(body.minX, body.minY, body.minZ)
                        && PET_ENTRY.contains(body.maxX, body.maxY, body.maxZ));
        }
        session.admittedFollowers.retainAll(entrants);
        if (!PantheonArena.clearGatePets(level)) {
            PantheonArena.warnBlockedByPets(level);
            return;
        }
        if (!PantheonArena.closeCombatGate(level)) {
            error(level, "could not close combat gate");
            return;
        }
        pendingHub.addAll(entrants);
        phase(level, Phase.FIGHT, 0);
        if (!persist(level)) return;
        enforcePlayers(level);
        mob.setInvulnerable(false);
        session.trial.activate().accept(mob);
        if (mob instanceof TrialBoss boss) boss.beginFight(entrants.size());
        if (session.scene == BERENGAR_GATE_V1 && mob instanceof BerengarEntity berengar && !berengar.introducing()) {
            retain(level, Phase.RETAINED_FAILED, "blocked_entrance");
            return;
        }
        announce(level, "fight");
    }

    private static void tickFight(ServerLevel level) {
        enforcePlayers(level);
        if (session.phase != Phase.FIGHT) return;
        Mob mob = target(level);
        if (level.players().stream().noneMatch(PantheonCombat::fighter)) {
            retain(level, Phase.RETAINED_FAILED, "party");
        } else if (mob instanceof TrialBoss boss && boss.lethalPending()) {
            // The end of the lethal tick is the arbitration point. Party defeat wins ties.
            phase(level, Phase.FINALE, TRANSITION_TIMEOUT);
            if (persist(level)) boss.beginFinale();
        } else if (session.deathTick != Long.MIN_VALUE) {
            if (level.getGameTime() > session.deathTick) retain(level, Phase.RETAINED_WON, "won");
        } else if (mob == null || !mob.isAlive() || !targetInside(mob)) {
            retain(level, Phase.RETAINED_FAILED, "missing");
        }
    }

    private static void tickFinale(ServerLevel level) {
        enforcePlayers(level);
        Mob mob = target(level);
        if (mob instanceof TrialBoss boss && !boss.finaleComplete()) return;
        // FINALE is durable before the animation begins. Recovery completes the saved victory scene.
        clearOwned(level);
        var victory = victoryScene(session);
        if (PantheonArena.ready(victory)) {
            retain(level, Phase.RETAINED_WON, "won");
        } else if (!PantheonArena.preparing()) {
            if (PantheonArena.failure() != null) {
                failClosed(level, "finale: " + PantheonArena.failure());
                return;
            }
            String problem = PantheonArena.changeScene(level, victory);
            if (problem != null) failClosed(level, problem);
        }
    }

    private static PantheonArenaScenes.Scene sceneFor(Session current) {
        return current.phase == Phase.RETAINED_WON ? victoryScene(current) : current.scene;
    }

    private static PantheonArenaScenes.Scene victoryScene(Session current) {
        return current.scene == ORION_BATTLEFIELD_V1 ? ORION_BLOOM_V1 : current.scene;
    }

    private static void retain(ServerLevel level, Phase result, String reason) {
        returnViewers(level);
        session.reason = reason;
        phase(level, result, 0);
        if (!persist(level)) return;
        lastResult = result + " / " + reason;
        TearsOfInk.LOGGER.info("Pantheon combat {}: {}", session.id, lastResult);
        tickRetained(level);
    }

    private static void clearOwned(ServerLevel level) {
        if (session.cleared) return;
        var owned = StreamSupport.stream(level.getAllEntities().spliterator(), false)
                .filter(entity -> entity.getTags().contains(ownershipTag())).toList();
        for (Entity entity : owned) {
            if (protectPet(entity)) continue;
            if (entity.getUUID().equals(session.target) && entity instanceof Mob mob)
                session.trial.cleanup().accept(mob);
            else entity.discard();
        }
        session.cleared = true;
    }

    private static void tickRetained(ServerLevel level) {
        clearOwned(level);
        if (PantheonArena.preparing()) return;
        var scene = sceneFor(session);
        if (!PantheonArena.ready(scene)) {
            // An interrupted PREPARING can precede the scene journal entirely.
            if (PantheonArena.neutralReady() && !session.completed && session.restored) {
                String problem = PantheonArena.changeScene(level, scene);
                if (problem == null) return;
                failClosed(level, problem);
            } else failClosed(level, "retained scene does not match: " + PantheonArena.sceneStatus());
            return;
        }
        boolean petsClear = PantheonPets.evacuateArena(level, pet -> !keepsPetOnArena(level, pet));
        if (session.completed && !session.restored) {
            if (session.waitingForPets && petsClear) {
                PantheonArena.retainCombatArea(level, false);
                session.waitingForPets = false;
            }
            return;
        }
        if (!PantheonArena.openCombatGate(level)) {
            failClosed(level, "could not reopen the retained arena");
            return;
        }
        session.waitingForPets = !petsClear;
        if (petsClear) PantheonArena.retainCombatArea(level, false);
        else PantheonArena.retainCombatArea(level, true);
        for (ServerPlayer player : level.players()) {
            UUID id = player.getUUID();
            if (session.members.contains(id) && !session.eliminated.contains(id)
                    && eligible(player) && !session.restored) pendingHub.remove(id);
        }
        boolean notify = !session.completed;
        boolean creditVictory = notify && session.phase == Phase.RETAINED_WON && !session.practice;
        if (creditVictory) {
            String trial = session.trial.id().getPath();
            if (VictoryPrizeItem.supports(trial)) {
                for (UUID member : session.members) {
                    victories.record(member, session.trial.id(), session.mode, session.id);
                    pendingPrizes.add(new Prize(session.id, member, trial, session.mode));
                }
            }
        }
        session.completed = true;
        session.restored = false;
        if (persist(level) && notify) {
            if (creditVictory) {
                for (UUID member : session.members) {
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(member);
                    if (player != null) syncVictoryBackup(player);
                }
                session.trial.defeated().accept(session.id);
            }
            announce(level, session.reason);
        }
    }

    /** Persist the entitlement before handing out a bag. A player-save receipt covers replay
     *  between inventory insertion and journal acknowledgement. Full/offline inventories wait. */
    private static void deliverPrizes(ServerLevel level) {
        for (Prize prize : List.copyOf(pendingPrizes)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(prize.player());
            if (player == null || !player.isAlive() || player.hasDisconnected()) continue;
            // A missed/legacy story victory can be made up by a personal Sanctuary win.
            if ("berengar_trial".equals(prize.trial()) && BlackwoodEncounter.storyDefeated(level.getServer())
                    && !player.isCreative() && !player.isSpectator()
                    && com.tarkrakov.tearsofink.vow.Vows.vow(player) != com.tarkrakov.tearsofink.vow.Vow.NONE
                    && !BerengarRewardItem.deliver(player)) continue;
            String receipt = "toi.prize." + prize.session();
            if (!player.getTags().contains(receipt) && !deliverPrize(player, prize, receipt)) continue;
            pendingPrizes.remove(prize);
            if (!persist(level)) {
                pendingPrizes.add(prize);
                return;
            }
            player.removeTag(receipt);
            player.sendSystemMessage(Component.translatable("message.tears-of-ink.victory_prize.received"));
        }
    }

    private static boolean deliverPrize(ServerPlayer player, Prize prize, String receipt) {
        ItemStack bag = VictoryPrizeItem.create(prize.trial(), prize.mode());
        var inventory = player.getInventory();
        int slot = inventory.getSlotWithRemainingSpace(bag);
        if (slot < 0) slot = inventory.getFreeSlot();
        if (slot < 0 || !player.addTag(receipt)) return false;
        ItemStack before = inventory.getItem(slot).copy();
        try {
            if (inventory.add(slot, bag) && bag.isEmpty()) {
                var server = player.server;
                boolean host = server.isSingleplayerOwner(player.getGameProfile());
                ((PantheonPlayerListAccessor) server.getPlayerList()).tearsofink$savePantheonPlayer(player);
                if (host) server.saveAllChunks(true, true, true);
                // PlayerList.save logs write errors internally. Confirm the item and its receipt reached the same save.
                var tags = PantheonRecovery.savedPlayerData(server, player.getUUID(), host)
                        .getList("Tags", Tag.TAG_STRING);
                if (tags.contains(StringTag.valueOf(receipt))) return true;
                TearsOfInk.LOGGER.warn("Missing saved Pantheon prize receipt {} for {}", receipt, player.getUUID());
            }
        } catch (IOException | RuntimeException ex) {
            TearsOfInk.LOGGER.error("Cannot save Pantheon prize {} for {}", receipt, player.getUUID(), ex);
        }
        inventory.setItem(slot, before);
        player.removeTag(receipt);
        return false;
    }

    private static void tickReset(ServerLevel level) {
        if (PantheonAltar.occupied(level)) {
            failClosed(level, "reset journal requires an empty altar");
            return;
        }
        enforcePlayers(level);
        if (PantheonArena.preparing()) return;
        if (PantheonArena.neutralReady()) {
            if (!PantheonArena.openCombatGate(level)) {
                failClosed(level, "could not reopen the neutral arena");
                return;
            }
            session = null;
            if (persist(level)) announce(level, "restored");
            return;
        }
        String problem = PantheonArena.changeScene(level, NEUTRAL);
        if (problem != null) failClosed(level, problem);
    }

    private static void enforcePlayers(ServerLevel level) {
        for (ServerPlayer player : level.players()) enforcePlayer(player);
    }

    private static void enforcePlayer(ServerPlayer player) {
        if (!activeCombat() || !player.isAlive()) return;
        if (observing(player)) {
            if (!PantheonBalcony.contains(player)) PantheonBalcony.arrive(player);
            return;
        }
        if (registeredFighter(player)) {
            if (!eligible(player) || !inside(player)) {
                forfeit(player);
                PantheonArena.sendToHub(player);
            }
            return;
        }
        if (session != null && session.phase == Phase.OPEN && eligible(player)) return;
        if (session != null && session.phase == Phase.FINALE
                && session.members.contains(player.getUUID()) && !session.eliminated.contains(player.getUUID())
                && inside(player) && eligible(player)) return;
        if (player.getZ() >= (session != null && session.phase == Phase.FIGHT ? HUB_LIMIT_Z : PASSAGE_Z))
            PantheonArena.sendToHub(player);
    }

    private static void onArrival(ServerPlayer player) {
        if (!player.isAlive()) return;
        UUID id = player.getUUID();
        if (PantheonTemple.isTemple(player.level())) {
            if (session != null && !session.phase.retained() && session.phase != Phase.RESETTING) announceMode(player);
            if (observing(player)) {
                if (!PantheonBalcony.contains(player)) PantheonBalcony.arrive(player);
                player.sendSystemMessage(Component.translatable(LANG + "balcony",
                        Component.translatable(LANG + "leave_balcony").withStyle(style ->
                                style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, LEAVE_BALCONY)))));
                return;
            }
            if (pendingHub.contains(id)) {
                PantheonArena.sendToHub(player);
                if (!PantheonBalcony.ready() && watchingPossible() && session.eliminated.contains(id))
                    player.sendSystemMessage(Component.translatable(LANG + "observer"));
            }
            enforcePlayer(player);
        }
        if (!activeCombat() && pendingHub.remove(id)) {
            ((PantheonPlayerListAccessor) player.server.getPlayerList()).tearsofink$savePantheonPlayer(player);
            pendingDirty = true;
        }
    }

    public static void playerDied(ServerPlayer player) {
        UUID id = player.getUUID();
        if (session == null || !PantheonTemple.isTemple(player.level())) return;
        if (session.phase == Phase.FINALE && session.members.contains(id) && session.eliminated.add(id)) {
            PantheonPets.evacuateOwner(player.serverLevel(), id);
            persist(player.serverLevel());
        } else if (registeredFighter(player)) forfeit(player);
        else return;
        if (PantheonBalcony.ready() && watchingPossible()) session.viewers.add(id);
    }

    private static boolean watchingPossible() {
        return recoveryError == null && !reconciling && session != null
                && (session.phase == Phase.FIGHT || session.phase == Phase.FINALE);
    }

    public static boolean observing(Entity entity) {
        return entity instanceof ServerPlayer player && PantheonTemple.isTemple(player.level())
                && watchingPossible() && session.viewers.contains(player.getUUID());
    }

    private static boolean leaveBalcony(ServerPlayer player) {
        if (!observing(player) || !player.isAlive()) return false;
        session.viewers.remove(player.getUUID());
        pendingHub.remove(player.getUUID());
        PantheonArena.sendToHub(player);
        persist(player.serverLevel());
        return true;
    }

    private static void returnViewers(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && session.viewers.contains(player.getUUID())) PantheonArena.sendToHub(player);
        }
        session.viewers.clear();
    }

    private static void forfeit(ServerPlayer player) {
        if (session == null || !session.members.contains(player.getUUID())
                || session.phase != Phase.FIGHT && session.phase != Phase.FINALE
                || !session.eliminated.add(player.getUUID())) return;
        ServerLevel level = player.server.getLevel(PantheonTemple.DIMENSION);
        if (level == null) return;
        PantheonPets.evacuateOwner(level, player.getUUID());
        if (persist(level) && session.phase == Phase.FIGHT && level.players().stream().noneMatch(PantheonCombat::fighter))
            retain(level, Phase.RETAINED_FAILED, "party");
    }

    private static boolean registeredFighter(ServerPlayer player) {
        return session != null && session.phase == Phase.FIGHT && session.members.contains(player.getUUID())
                && !session.eliminated.contains(player.getUUID());
    }

    public static boolean fighter(ServerPlayer player) {
        return registeredFighter(player) && PantheonTemple.isTemple(player.level()) && eligible(player) && inside(player);
    }

    public static List<ServerPlayer> opponents(Mob boss) {
        if (!(boss.level() instanceof ServerLevel level) || !combatant(boss)) return List.of();
        return level.players().stream().filter(PantheonCombat::fighter).toList();
    }

    public static boolean canMoveOrion(OrionEntity orion, Vec3 at) {
        if (!isTrialTarget(orion)) return false;
        return at.x >= -40.25 && at.x <= 40.25 && at.z >= 46.25 && at.z <= 126.75
                && at.y >= 80 && at.y < 102;
    }

    public static boolean canMoveBerengar(Mob boss, Vec3 at) {
        return isTrialTarget(boss) && (elevatedEntrance(boss, at) || Math.abs(at.x) <= 39 && at.z >= 47 && at.z <= 125
                && at.y >= 80 && at.y < 96);
    }

    public static boolean canMoveAzatoth(AzatothEntity boss, Vec3 point) {
        return session != null && isTrialTarget(boss) && session.target.equals(boss.getUUID())
                && session.scene == AZATOTH_ARENA_V1 && Math.abs(point.x - 1.5) <= 28
                && Math.abs(point.z - 86.5) <= 28 && point.y >= 82 && point.y <= 88;
    }

    public static boolean ownCrystal(AzatothEntity boss, AzatothCrystal crystal) {
        return combatant(boss) && crystal.addTag(ownershipTag());
    }

    private static boolean activeCrystal(AzatothCrystal crystal) {
        return session != null && session.phase == Phase.FIGHT && session.scene == AZATOTH_ARENA_V1
                && crystal.getTags().contains(ownershipTag()) && session.target.equals(crystal.bossId())
                && inside(crystal) && crystal.isAlive();
    }

    private static int azatothDiagnostic(CommandSourceStack source, String move) {
        ServerLevel level = source.getLevel();
        if (session != null && session.phase == Phase.FIGHT && PantheonTemple.isTemple(level)
                && target(level) instanceof AzatothEntity boss && boss.diagnose(move)) {
            source.sendSuccess(() -> Component.literal(boss.combatStatus()), false);
            return 1;
        }
        source.sendFailure(Component.literal("Azatoth requires an active trial and a legal, available attack."));
        return 0;
    }

    private static boolean elevatedEntrance(Entity target, Vec3 at) {
        return session != null && session.scene == BERENGAR_GATE_V1 && session.target.equals(target.getUUID())
                && target instanceof BerengarEntity berengar && berengar.introducing() && BerengarGate.entrance(at);
    }

    private static boolean targetInside(Mob target, Vec3 at) {
        return inside(at.x, at.y, at.z) || elevatedEntrance(target, at);
    }

    private static boolean targetInside(Mob target) { return targetInside(target, target.position()); }

    private static boolean eligible(ServerPlayer player) {
        GameType mode = player.gameMode.getGameModeForPlayer();
        return player.isAlive() && !player.hasDisconnected() && (mode == GameType.SURVIVAL || mode == GameType.ADVENTURE);
    }

    /** The entire Sanctuary, including its hub, regardless of scene or combat state. */
    public static boolean preservesHunger(ServerPlayer player) {
        return PantheonTemple.isTemple(player.level());
    }

    private static boolean inside(Entity entity) { return inside(entity.getX(), entity.getY(), entity.getZ()); }

    private static boolean inside(double x, double y, double z) {
        return x >= -46 && x < 48 && y >= 80 && y < 102 && z >= PASSAGE_Z && z < 133;
    }

    private static String ownershipTag() { return ENTITY_TAG + session.id; }

    private static Mob target(ServerLevel level) {
        return level.getEntity(session.target) instanceof Mob mob && mob.getTags().contains(ownershipTag()) ? mob : null;
    }

    public static boolean isTrialTarget(Entity entity) {
        return PantheonTemple.isTemple(entity.level()) && entity.getTags().contains(TARGET_TAG);
    }

    private static boolean keepsPetOnArena(ServerLevel level, LivingEntity pet) {
        if (session == null || recoveryError != null || reconciling || session.restored) return false;
        UUID id = PetTravel.ownerId(pet);
        if (id == null || session.eliminated.contains(id)) return false;
        if (!(level.getEntity(id) instanceof ServerPlayer player) || !eligible(player) || observing(player)) return false;
        return switch (session.phase) {
            case OPEN -> true;
            case FIGHT -> fighter(player) && inside(pet);
            case FINALE, RETAINED_WON -> session.members.contains(id) && inside(player) && inside(pet);
            default -> false;
        };
    }

    private static boolean protectPet(Entity entity) {
        if (!PantheonPets.protect(entity)) return false;
        entity.getTags().removeIf(tag -> tag.startsWith(ENTITY_TAG) || tag.equals(TARGET_TAG));
        return true;
    }

    private static boolean combatant(Entity entity) {
        if (entity instanceof ServerPlayer player) return fighter(player);
        return entity instanceof Mob mob && mob.isAlive() && session != null && session.phase == Phase.FIGHT
                && session.target.equals(mob.getUUID()) && isTrialTarget(mob) && targetInside(mob);
    }

    private static boolean inCombatArea(Entity entity) {
        return entity instanceof Mob mob && isTrialTarget(mob) ? targetInside(mob) : inside(entity);
    }

    private static Entity actor(Entity entity) {
        return entity != null && entity.level() instanceof ServerLevel level
                ? CombatAttribution.resolve(level, entity, ignored -> true).actor() : null;
    }

    // Cosmetic state is independent of modeFor(), which deliberately excludes OPEN and FINALE.
    private static void syncAscensionAura(Entity entity) {
        if (!(entity instanceof TrialBoss boss)) return;
        int stage = session != null && session.target.equals(entity.getUUID())
                && isTrialTarget(entity) && entity.getTags().contains(ownershipTag())
                && !session.phase.retained() && session.phase != Phase.RESETTING
                ? session.mode.ascensionAuraStage() : 0;
        boss.setAscensionAuraStage(stage);
    }

    private static void entityLoaded(Entity entity, ServerLevel level) {
        if (!PantheonTemple.isTemple(level) || entity instanceof ServerPlayer) return;
        if (protectPet(entity)) return;
        syncAscensionAura(entity);
        if (observing(actor(entity))) {
            entity.discard();
            return;
        }
        if (entity.getTags().stream().anyMatch(tag -> tag.startsWith(ENTITY_TAG))) {
            if (session == null || !entity.getTags().contains(ownershipTag())
                    || session.restored || session.phase.retained() || session.phase == Phase.RESETTING) entity.discard();
        } else if (session != null && entity instanceof TraceableEntity && combatant(actor(entity))) {
            entity.addTag(ownershipTag());
        }
    }

    public static boolean mayTick(Entity entity) {
        if (!PantheonTemple.isTemple(entity.level())) return true;
        if ((PantheonPets.marked(entity) || entity.getTags().stream().anyMatch(tag -> tag.startsWith(ENTITY_TAG)))
                && protectPet(entity)) return true;
        if (!activeCombat() && !isTrialTarget(entity)) {
            if (entity.getTags().stream().noneMatch(tag -> tag.startsWith(ENTITY_TAG))) return true;
            entity.discard();
            return false;
        }
        if (isTrialTarget(entity)) return session != null
                && (session.phase == Phase.OPEN || session.phase == Phase.FIGHT || session.phase == Phase.FINALE);
        if (entity instanceof AzatothCrystal crystal) {
            if (activeCrystal(crystal)) return true;
            crystal.discard();
            return false;
        }
        if (!(entity instanceof TraceableEntity) || protectPet(entity)) return true;
        Entity owner = actor(entity);
        if (observing(owner)) {
            entity.discard();
            return false;
        }
        if (entity.getTags().stream().anyMatch(tag -> tag.startsWith(ENTITY_TAG))
                && !combatant(owner)) {
            entity.discard();
            return false;
        }
        if (entity.getZ() >= PASSAGE_Z && !combatant(owner)
                && session != null && session.phase == Phase.FIGHT) {
            entity.discard();
            return false;
        }
        return true;
    }

    public static ServerPlayer responsibleFighter(LivingEntity target, DamageSource source) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || recoveryError != null
                || !(target instanceof AzatothCrystal crystal ? activeCrystal(crystal) : combatant(target))) return null;
        ServerPlayer player = CombatAttribution.resolve(level, source, PantheonCombat::inCombatArea).player();
        return player != null && fighter(player) ? player : null;
    }

    /** Explosion also pushes entities when hurt() rejects the hit. Guard both effects. */
    public static boolean permitsExplosion(Entity recipient, DamageSource damage, Vec3 center) {
        if (!PantheonTemple.isTemple(recipient.level())) return true;
        if (isTrialTarget(recipient) || recipient instanceof AzatothCrystal) {
            return recipient instanceof LivingEntity living && inside(center.x, center.y, center.z)
                    && responsibleFighter(living, damage) != null;
        }
        return !(recipient instanceof LivingEntity living) || allowDamage(living, damage);
    }

    private static boolean allowDamage(LivingEntity recipient, DamageSource damage) {
        if (!PantheonTemple.isTemple(recipient.level())) return true;
        if (observing(recipient)) return false;
        if (damage.is(DamageTypes.GENERIC_KILL))
            return !isTrialTarget(recipient) || session != null && session.phase == Phase.FIGHT;
        if (isTrialTarget(recipient) || recipient instanceof AzatothCrystal)
            return responsibleFighter(recipient, damage) != null;

        ServerLevel level = (ServerLevel) recipient.level();
        Entity source = damage.getDirectEntity() != null ? damage.getDirectEntity() : damage.getEntity();
        var hit = CombatAttribution.resolve(level, damage, ignored -> true);
        Entity attacker = hit.actor();
        Entity victim = actor(recipient);
        if (attacker instanceof ServerPlayer && victim instanceof ServerPlayer && session != null) {
            if (session.phase == Phase.OPEN && inside(recipient) && attacker != victim) return false;
            if ((session.phase == Phase.FIGHT || session.phase == Phase.FINALE)
                    && (hit.companion() || victim != recipient || attacker != victim)
                    && session.members.contains(victim.getUUID()) && session.members.contains(attacker.getUUID()))
                return false;
        }
        return permitsInteraction(recipient, source, attacker, level);
    }

    /** Guard damage, sourced status effects, projectiles, targeting and collisions at their endpoints. */
    public static boolean permitsInteraction(Entity recipient, Entity source) {
        if (!(recipient.level() instanceof ServerLevel level) || !PantheonTemple.isTemple(level)) return true;
        return permitsInteraction(recipient, source, actor(source), level);
    }

    private static boolean permitsInteraction(Entity recipient, Entity source, Entity actor, ServerLevel level) {
        if (observing(recipient) || observing(source) || observing(actor)) return false;
        if (recipient instanceof AzatothCrystal crystal)
            return activeCrystal(crystal) && participatingSource(level, source, actor);
        if (source instanceof AzatothCrystal) return false;
        if ((isTrialTarget(recipient) || source != null && isTrialTarget(source))
                && (session == null || session.phase != Phase.FIGHT)) return false;
        if (session == null || session.phase != Phase.FIGHT) return true;
        if (source == null) return true;
        boolean activeSource = actor instanceof ServerPlayer
                ? participatingSource(level, source, actor) : combatant(actor) && inCombatArea(source);
        return (combatant(recipient) || participatingSource(level, recipient, actor(recipient))) == activeSource;
    }

    private static boolean participatingSource(ServerLevel level, Entity source, Entity actor) {
        return actor instanceof ServerPlayer player && fighter(player)
                && CombatAttribution.resolve(level, source, PantheonCombat::inCombatArea).actor() == player;
    }

    private static void phase(ServerLevel level, Phase phase, int timeout) {
        session.phase = phase;
        session.deadline = level.getGameTime() + timeout;
    }

    private static void announceMode(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable(LANG + (session.practice ? "practice_mode" : "mode"),
                Component.translatable(session.mode.translationKey())));
    }

    private static void announce(ServerLevel level, String message) {
        for (ServerPlayer player : level.players()) player.sendSystemMessage(Component.translatable(LANG + message));
    }

    static void altarConflict(ServerLevel level) { failClosed(level, "altar transfer requires recovery"); }

    private static void error(ServerLevel level, String reason) { failClosed(level, reason); }

    private static void failClosed(ServerLevel level, String reason) {
        if (recoveryError != null) return;
        if (session != null) returnViewers(level);
        recoveryError = reason;
        if (PantheonTemple.ready(level) && PantheonArena.clearGatePets(level)) PantheonArena.closeCombatGate(level);
        PantheonArena.retainCombatArea(level, false);
        enforcePlayers(level);
        for (ServerPlayer player : level.players())
            player.sendSystemMessage(Component.translatable(LANG + "error", reason));
        TearsOfInk.LOGGER.error("Pantheon combat {} closed: {}", sceneOwner(), reason);
    }

    private static int abort(CommandSourceStack source) {
        if (unreadableJournal) {
            source.sendFailure(Component.translatable(LANG + "error", recoveryError));
            return 0;
        }
        ServerLevel level = source.getServer().getLevel(PantheonTemple.DIMENSION);
        if (level == null || session == null && !PantheonAltar.hasTransfer()) {
            source.sendFailure(Component.translatable(LANG + "nothing_to_abort"));
            return 0;
        }
        if (recoveryError != null) {
            recoveryError = null;
            reconciling = true;
            if (PantheonArena.failure() != null && !PantheonArena.preparing())
                PantheonArena.changeScene(level, PantheonArena.selected());
            return 1;
        }
        if (session.phase == Phase.PREPARING || session.phase == Phase.OPEN || session.phase == Phase.FIGHT) {
            retain(level, Phase.RETAINED_STOPPED, "cancelled");
            return 1;
        }
        source.sendFailure(Component.translatable(LANG + "nothing_to_abort"));
        return 0;
    }

    private static int setPractice(CommandSourceStack source, ServerPlayer player, boolean enabled) {
        if (enabled) practicePlayers.add(player.getUUID());
        else practicePlayers.remove(player.getUUID());
        source.sendSuccess(() -> Component.literal("Sanctuary practice for " + player.getScoreboardName() + ": " + enabled), false);
        return 1;
    }

    private static int progress(CommandSourceStack source, ServerPlayer player) {
        for (PantheonTrial trial : PantheonTrial.registered()) {
            List<String> wins = PantheonMode.MENU_ORDER.stream()
                    .filter(mode -> victories.firstWin(player.getUUID(), trial.id(), mode) != null)
                    .map(PantheonMode::id).toList();
            source.sendSuccess(() -> Component.literal(player.getScoreboardName() + " (" + player.getUUID()
                    + ") / " + trial.id() + " / " + wins), false);
        }
        return 1;
    }

    private static int status(CommandSourceStack source) {
        String state = recoveryError != null ? "ERROR / " + recoveryError
                : session == null ? "IDLE" : session.phase.name();
        if (session != null) state += (recoveryError == null ? "" : " / " + session.phase) + " / " + session.id + " / trial "
                + session.trial.id() + " / mode " + session.mode.id() + (session.practice ? " (practice)" : "")
                + " / target " + session.target
                + " / members " + session.members.size() + " " + session.members
                + " / eliminated " + session.eliminated.size() + " " + session.eliminated
                + (session.reason.isEmpty() ? "" : " / " + session.reason);
        ServerLevel temple = source.getServer().getLevel(PantheonTemple.DIMENSION);
        Mob target = temple == null || session == null ? null : target(temple);
        if (target instanceof TrialBoss boss)
            state += " / hp " + target.getHealth() + "/" + target.getMaxHealth()
                    + " / " + boss.combatStatus();
        String text = state + " / scene " + PantheonArena.sceneStatus()
                + (lastResult == null ? "" : " / last " + lastResult);
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static ListTag writeIds(Set<UUID> ids) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(StringTag.valueOf(id.toString())));
        return list;
    }

    private static void readIds(CompoundTag data, String key, Set<UUID> result) {
        for (Tag tag : data.getList(key, Tag.TAG_STRING)) result.add(UUID.fromString(tag.getAsString()));
    }

    /** A player save also carries its own exact first wins, independent of arena files. */
    private static void syncVictoryBackup(ServerPlayer player) {
        if (reconciling || recoveryError != null || unreadableJournal || stopping || player.hasDisconnected()) return;
        CompoundTag before = player.getAttached(VICTORY_BACKUP);
        if (before != null) {
            try {
                if (!before.contains("Victories", Tag.TAG_LIST))
                    throw new IOException("Missing personal victory backup");
                if (victories.mergePlayer(player.getUUID(), before.getList("Victories", Tag.TAG_COMPOUND))) {
                    ServerLevel temple = player.server.getLevel(PantheonTemple.DIMENSION);
                    pendingDirty = true;
                    if (temple == null || !persist(temple)) return;
                    TearsOfInk.LOGGER.info("Restored Pantheon first wins from player backup for {}", player.getUUID());
                }
            } catch (IOException | RuntimeException ex) {
                TearsOfInk.LOGGER.error("Cannot read Pantheon player victory backup for {}", player.getUUID(), ex);
                return; // Do not overwrite an unreadable backup.
            }
        }
        ListTag own = victories.encodePlayer(player.getUUID());
        if (own.isEmpty() || before != null && own.equals(before.getList("Victories", Tag.TAG_COMPOUND))) return;
        var next = new CompoundTag();
        next.put("Victories", own);
        player.setAttached(VICTORY_BACKUP, next);
        try {
            ((PantheonPlayerListAccessor) player.server.getPlayerList()).tearsofink$savePantheonPlayer(player);
            if (player.server.isSingleplayerOwner(player.getGameProfile()))
                player.server.saveAllChunks(true, true, true);
        } catch (RuntimeException ex) {
            TearsOfInk.LOGGER.error("Cannot save Pantheon player victory backup for {}", player.getUUID(), ex);
        }
    }

    private static void mirrorVictories(MinecraftServer server) {
        if (!historyWritable || victories.isEmpty()) return;
        ListTag encoded = victories.encode();
        if (encoded.equals(savedHistory)) return;
        try {
            PantheonCombatJournal.saveHistory(server, victories);
            savedHistory = encoded;
        } catch (IOException ex) {
            TearsOfInk.LOGGER.error("Cannot save independent Pantheon victory history", ex);
        }
    }

    private static boolean persist(ServerLevel level) {
        if (unreadableJournal) return false;
        try {
            if (session == null && pendingHub.isEmpty() && pendingPrizes.isEmpty() && victories.isEmpty())
                PantheonCombatJournal.clear(level.getServer());
            else {
                CompoundTag data = new CompoundTag();
                data.putInt("Version", 5);
                data.put("ReturnToHub", writeIds(pendingHub));
                ListTag prizes = new ListTag();
                for (Prize prize : pendingPrizes) {
                    CompoundTag entry = new CompoundTag();
                    entry.putUUID("Session", prize.session());
                    entry.putUUID("Player", prize.player());
                    entry.putString("Trial", prize.trial());
                    entry.putString("Mode", prize.mode().id());
                    prizes.add(entry);
                }
                data.put("PendingPrizes", prizes);
                data.put("Victories", victories.encode());
                if (session != null) {
                    CompoundTag record = new CompoundTag();
                    record.putUUID("Id", session.id);
                    record.putUUID("Initiator", session.initiator);
                    record.putUUID("Target", session.target);
                    if (session.trial != null) record.putString("Trial", session.trial.id().toString());
                    record.putString("Scene", session.scene.id());
                    record.putString("Mode", session.mode.id());
                    record.putBoolean("Practice", session.practice);
                    record.putString("Phase", session.phase.name());
                    record.put("Members", writeIds(session.members));
                    record.put("Eliminated", writeIds(session.eliminated));
                    record.putString("Reason", session.reason);
                    record.putBoolean("Completed", session.completed);
                    data.put("Session", record);
                }
                PantheonCombatJournal.save(level.getServer(), data);
            }
            mirrorVictories(level.getServer());
            pendingDirty = false;
            reconciling = false;
            recoveryError = null;
            return true;
        } catch (IOException ex) {
            recoveryError = ex.toString();
            if (session != null) {
                if (PantheonTemple.ready(level) && PantheonArena.clearGatePets(level))
                    PantheonArena.closeCombatGate(level);
            }
            TearsOfInk.LOGGER.error("Cannot persist Pantheon combat recovery", ex);
            announce(level, "save_failed");
            return false;
        }
    }

    private static void recover(MinecraftServer server) {
        stopping = false;
        try {
            PantheonAltar.loadTransfer(server);
            CompoundTag saved = PantheonCombatJournal.read(server);
            if (saved != null) {
                int version = saved.getInt("Version");
                if (version > 5) throw new IOException("Unsupported Pantheon journal version: " + version);
                readIds(saved, "ReturnToHub", pendingHub);
                victories.decode(saved.getList("Victories", Tag.TAG_COMPOUND));
                for (Tag tag : saved.getList("PendingPrizes", Tag.TAG_COMPOUND)) {
                    CompoundTag entry = (CompoundTag) tag;
                    String trial = entry.getString("Trial");
                    if (!VictoryPrizeItem.supports(trial)) throw new IOException("Unknown prize trial " + trial);
                    Prize prize = new Prize(entry.getUUID("Session"), entry.getUUID("Player"), trial, PantheonCombatJournal.readMode(entry, version));
                    if (!pendingPrizes.contains(prize)) pendingPrizes.add(prize);
                    // Legacy entitlements are durable evidence of an actual win.
                    if (!saved.contains("Victories")) {
                        victories.record(prize.player(), TearsOfInk.id(trial), prize.mode(), prize.session());
                        pendingDirty = true;
                    }
                }
                if (saved.contains("Session", Tag.TAG_COMPOUND)) {
                    CompoundTag record = saved.getCompound("Session");
                    ResourceLocation key = ResourceLocation.parse(record.getString("Trial"));
                    PantheonTrial trial = PantheonTrial.lookup(key);
                    if (trial == null) throw new IOException("Unknown trial " + key);
                    var scene = record.contains("Scene") ? PantheonArena.byId(record.getString("Scene"))
                            : trial.scene() == BERENGAR_GATE_V1 ? BERENGAR_BATTLEFIELD : trial.scene();
                    if (scene != trial.scene() && !(scene == BERENGAR_BATTLEFIELD && trial.scene() == BERENGAR_GATE_V1))
                        throw new IOException("Unexpected scene " + scene.id() + " for " + trial.id());
                    PantheonMode mode = PantheonCombatJournal.readMode(record, version);
                    if (!trial.supports(mode)) throw new IOException("Unsupported mode " + mode.id() + " for " + trial.id());
                    session = new Session(record.getUUID("Id"), record.getUUID("Initiator"), trial, record.getUUID("Target"),
                            scene, mode, record.getBoolean("Practice"));
                    readIds(record, "Members", session.members);
                    readIds(record, "Eliminated", session.eliminated);
                    session.reason = record.getString("Reason");
                    session.completed = record.getBoolean("Completed");
                    String previous = record.getString("Phase");
                    session.phase = version < 2 ? switch (previous) {
                        case "WON" -> Phase.RETAINED_WON;
                        case "CLEANUP" -> "won".equals(session.reason) ? Phase.RETAINED_WON : Phase.RETAINED_FAILED;
                        case "FAILED", "ERROR" -> Phase.RETAINED_FAILED;
                        default -> Phase.valueOf(previous);
                    } : Phase.valueOf(previous);
                    if (!saved.contains("Victories") && !session.practice && session.completed && session.phase == Phase.RETAINED_WON
                            && "won".equals(session.reason) && VictoryPrizeItem.supports(trial.id().getPath())) {
                        for (UUID member : session.members) victories.record(member, trial.id(), session.mode, session.id);
                    }
                    // Before journal v4, Azatoth was not eligible for a prize. Recover the
                    // still-retained completed victory once, with the original session receipt.
                    if (version == 3 && session.completed
                            && session.phase == Phase.RETAINED_WON && "won".equals(session.reason)
                            && "azatoth_trial".equals(trial.id().getPath())) {
                        for (UUID member : session.members) {
                            Prize prize = new Prize(session.id, member, "azatoth_trial", PantheonMode.NORMAL);
                            if (!pendingPrizes.contains(prize)) pendingPrizes.add(prize);
                        }
                    }
                    session.restored = true;
                    if (session.phase == Phase.OPEN || version < 3 && !session.phase.retained())
                        pendingHub.addAll(session.members);
                }
            }
            try {
                var history = PantheonCombatJournal.readHistory(server);
                savedHistory = history.encode();
                if (victories.merge(history)) {
                    pendingDirty = true;
                    TearsOfInk.LOGGER.info("Restored missing Pantheon first wins from independent history");
                }
            } catch (IOException | RuntimeException ex) {
                historyWritable = false;
                TearsOfInk.LOGGER.error("Cannot read independent Pantheon victory history; leaving file untouched", ex);
            }
            reconciling = session != null || PantheonAltar.hasTransfer();
            if (!reconciling && (PantheonArena.selected() == ORION_BATTLEFIELD_V1
                    || PantheonArena.selected() == ORION_BLOOM_V1
                    || PantheonArena.selected() == BERENGAR_BATTLEFIELD || PantheonArena.selected() == BERENGAR_GATE_V1
                    || PantheonArena.selected() == AZATOTH_ARENA_V1))
                throw new IOException("Trial arena has no session journal");
            // Migrate old worlds immediately, not only after another fight.
            mirrorVictories(server);
            TearsOfInk.LOGGER.info("Loaded Pantheon victory history: {} player/trial records", victories.encode().size());
        } catch (Exception ex) {
            unreadableJournal = true;
            reconciling = false;
            recoveryError = ex.toString();
            TearsOfInk.LOGGER.error("Cannot read the Pantheon recovery journal", ex);
        }
    }

    private static void reconcile(ServerLevel level) {
        reconciling = false;
        if (!PantheonAltar.recoverTransfer(level)) {
            failClosed(level, "cannot reconcile the altar transfer");
            return;
        }
        if (session == null) return;
        if (session.phase == Phase.RESETTING && !PantheonAltar.occupied(level)) return;
        if (!PantheonAltar.matches(level, session.trial)) {
            failClosed(level, "the journal and the altar disagree");
            return;
        }
        // A saved finale can recover without a scene transition (Berengar). Balcony occupants
        // still need to leave even when the arena was already committed.
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && pendingHub.contains(player.getUUID())) PantheonArena.sendToHub(player);
        }
        if (session.phase == Phase.FINALE) return;
        if (!session.phase.retained()) {
            phase(level, Phase.RETAINED_FAILED, 0);
            session.reason = "restart";
        }
        persist(level);
    }
}
