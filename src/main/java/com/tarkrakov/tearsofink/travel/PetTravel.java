package com.tarkrakov.tearsofink.travel;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.prologue.Vestibule;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/** Companion transfer for the story's dimension crossings, not global entity teleportation. */
public final class PetTravel {
    private static final int RADIUS = 12;
    private static final int VESTIBULE_RADIUS = 24;
    private static final int MAX_PETS = 16;
    private static final int LANDING_RADIUS = 6;
    private static final int WAIT_TICKS = 40;
    private static final TicketType<ChunkPos> SOURCE_TICKET = TicketType.create("toi_pet_transfer",
            Comparator.comparingLong(ChunkPos::toLong), WAIT_TICKS);
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3};
    private static final ThreadLocal<Entity> TRANSFERRING = new ThreadLocal<>();
    private static final String[] OWNER_KEYS = {"Owner", "OwnerUUID", "owner", "ownerUUID", "ownerUuid", "owner_uuid"};
    private PetTravel() {}

    private record Ownership(UUID owner, boolean staying) {}
    private record Pending(ServerLevel source, ServerLevel target, Vec3 arrival, int until, List<LivingEntity> pets) {}
    private enum Transfer { MOVED, WAIT, FAILED }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(PetTravel::retry);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
    }

    /** Use the vanilla ownership contract first. The fallback is read-only and
     * only for third-party mobs storing a conventional UUID, not names or tags. */
    private static Ownership ownership(LivingEntity entity, boolean readSitting) {
        if (entity instanceof Player) return new Ownership(null, false);
        if (entity instanceof TamableAnimal tame) {
            return new Ownership(tame.isTame() ? tame.getOwnerUUID() : null, tame.isOrderedToSit());
        }
        UUID owner = null;
        try {
            if (entity instanceof OwnableEntity owned) {
                owner = owned.getOwnerUUID();
                if (owner == null || !readSitting) return new Ownership(owner, false);
            }
            String namespace = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace();
            if (!(entity instanceof Mob) || namespace.equals("minecraft") || namespace.equals(TearsOfInk.MOD_ID)) {
                return new Ownership(owner, false);
            }
            CompoundTag tag = entity.saveWithoutId(new CompoundTag());
            // Do not override an explicit null owner from the standard interface.
            if (!(entity instanceof OwnableEntity)) {
                for (String key : OWNER_KEYS) {
                    if (tag.hasUUID(key)) {
                        owner = tag.getUUID(key);
                        break;
                    }
                    String value = tag.getString(key);
                    if (value.isEmpty()) continue;
                    try {
                        owner = UUID.fromString(value);
                        break;
                    } catch (IllegalArgumentException ignored) { }
                }
            }
            boolean staying = tag.getBoolean("Sitting") || tag.getBoolean("OrderedToSit")
                    || tag.getBoolean("sitting") || tag.getBoolean("orderedToSit");
            return new Ownership(owner, staying);
        } catch (RuntimeException ex) {
            // Keep protecting a known owner, but don't assume a foreign pet is following.
            return new Ownership(owner, true);
        }
    }

    public static UUID ownerId(Entity entity) {
        return entity instanceof LivingEntity living ? ownership(living, false).owner() : null;
    }

    /** Other world systems should leave recognized owned mobs under their own AI. */
    public static boolean isOwned(LivingEntity entity) {
        return ownerId(entity) != null;
    }

    private static boolean following(LivingEntity pet, ServerPlayer player) {
        if (!canRelocate(pet)) return false;
        Ownership ownership = ownership(pet, true);
        return player.getUUID().equals(ownership.owner()) && !ownership.staying();
    }

    private static boolean canRelocate(LivingEntity pet) {
        return pet.isAlive() && !pet.isRemoved() && !pet.isPassenger() && !pet.isVehicle()
                && !(pet instanceof Mob mob && mob.isLeashed());
    }

    private static List<LivingEntity> followers(ServerPlayer player, Predicate<Entity> select) {
        if (!player.isAlive() || player.isSpectator()) return List.of();
        ServerLevel level = player.serverLevel();
        int radius = Vestibule.is(level) ? VESTIBULE_RADIUS : RADIUS;
        List<LivingEntity> pets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius), pet -> pet != player
                        && pet.distanceToSqr(player) <= radius * radius && select.test(pet) && following(pet, player)));
        pets.sort(Comparator.comparingDouble(pet -> pet.distanceToSqr(player)));
        return pets;
    }

    public static boolean teleport(ServerPlayer player, ServerLevel target, Vec3 at, float yaw, float pitch) {
        return teleport(player, target, at, yaw, pitch, false);
    }

    public static boolean teleport(ServerPlayer player, ServerLevel target, Vec3 at, float yaw, float pitch,
                                   boolean waitForLanding) {
        ServerLevel source = player.serverLevel();
        List<LivingEntity> pets = source == target ? List.of() : followers(player, pet -> true);
        // Keep the existing player travel path and respect all cancellation hooks.
        if (!player.teleportTo(target, at.x, at.y, at.z, Set.of(), yaw, pitch)
                || player.serverLevel() != target) return false;
        Pending old = PENDING.remove(player.getUUID());
        int failed = Math.max(0, pets.size() - MAX_PETS) + (old == null ? 0 : old.pets().size());
        List<LivingEntity> waiting = new ArrayList<>();
        for (LivingEntity pet : pets.subList(0, Math.min(MAX_PETS, pets.size()))) {
            switch (transfer(player, source, target, pet, waitForLanding)) {
                case MOVED -> { }
                case FAILED -> failed++;
                case WAIT -> {
                    waiting.add(pet);
                    ChunkPos chunk = pet.chunkPosition();
                    source.getChunkSource().addRegionTicket(SOURCE_TICKET, chunk, 2, chunk);
                }
            }
        }
        if (!waiting.isEmpty()) {
            PENDING.put(player.getUUID(), new Pending(source, target, player.position(),
                    player.server.getTickCount() + WAIT_TICKS, waiting));
        }
        reportRemaining(player, failed);
        return true;
    }

    private static void retry(MinecraftServer server) {
        if (PENDING.isEmpty() || server.getTickCount() % 5 != 0) return;
        for (var entry : Map.copyOf(PENDING).entrySet()) {
            Pending pending = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || player.hasDisconnected()
                    || player.serverLevel() != pending.target() || player.distanceToSqr(pending.arrival()) > RADIUS * RADIUS) {
                if (player != null && !player.hasDisconnected()) reportRemaining(player, pending.pets().size());
                PENDING.remove(entry.getKey(), pending);
                continue;
            }
            int failed = 0;
            var pets = pending.pets().iterator();
            boolean wait = pending.until() - server.getTickCount() > 0;
            while (pets.hasNext()) {
                Transfer result = transfer(player, pending.source(), pending.target(), pets.next(), wait);
                if (result == Transfer.WAIT) continue;
                pets.remove();
                if (result == Transfer.FAILED) failed++;
            }
            reportRemaining(player, failed);
            if (pending.pets().isEmpty()) PENDING.remove(entry.getKey(), pending);
        }
    }

    private static Transfer transfer(ServerPlayer player, ServerLevel source, ServerLevel target, LivingEntity pet,
                                     boolean waitForLanding) {
        if (pet.level() != source || !following(pet, player) || target.getEntity(pet.getUUID()) != null)
            return Transfer.FAILED;
        try {
            Vec3 landing = landing(player, target, pet, player.blockPosition(), body -> true);
            if (landing == null) return waitForLanding ? Transfer.WAIT : Transfer.FAILED;
            if (!pet.canChangeDimensions(source, target)) return Transfer.FAILED;
            Entity moved = changeWorld(pet, target, landing);
            if (moved == null || moved.level() != target || target.getEntity(pet.getUUID()) != moved)
                return Transfer.FAILED;
            moved.resetFallDistance();
            return Transfer.MOVED;
        } catch (RuntimeException ex) {
            TearsOfInk.LOGGER.warn("Could not transfer owned companion {}", pet.getUUID(), ex);
            return Transfer.FAILED;
        }
    }

    private static Entity changeWorld(LivingEntity pet, ServerLevel target, Vec3 landing) {
        Entity previous = TRANSFERRING.get();
        TRANSFERRING.set(pet);
        try {
            return pet.changeDimension(new DimensionTransition(target, landing, Vec3.ZERO,
                    pet.getYRot(), pet.getXRot(), DimensionTransition.DO_NOTHING));
        } finally {
            if (previous == null) TRANSFERRING.remove();
            else TRANSFERRING.set(previous);
        }
    }

    public static boolean transferring(Entity entity) {
        return TRANSFERRING.get() == entity;
    }

    public static void bringFollowers(ServerPlayer player, Predicate<Entity> select, Predicate<AABB> area) {
        List<LivingEntity> pets = followers(player, select);
        int failed = 0;
        for (int i = 0; i < pets.size(); i++) {
            if (i >= MAX_PETS || !relocate(player.serverLevel(), pets.get(i), player.blockPosition(), area)) failed++;
        }
        reportRemaining(player, failed);
    }

    /** Same-world safety move. Keep the existing entity, including a sitting pet's order. */
    public static boolean relocate(ServerLevel level, LivingEntity pet, BlockPos center, Predicate<AABB> area) {
        if (pet.level() != level || !canRelocate(pet)) return false;
        Vec3 at = landing(null, level, pet, center, area);
        if (at == null) return false;
        pet.teleportTo(at.x, at.y, at.z);
        if (!pet.position().equals(at)) return false;
        pet.setDeltaMovement(Vec3.ZERO);
        pet.resetFallDistance();
        return true;
    }

    private static void reportRemaining(ServerPlayer player, int failed) {
        if (failed > 0) player.sendSystemMessage(Component.translatable("message.tears-of-ink.pet_travel_incomplete", failed));
    }

    private static Vec3 landing(ServerPlayer player, ServerLevel target, LivingEntity pet, BlockPos center,
                                Predicate<AABB> area) {
        for (int radius = 1; radius <= LANDING_RADIUS; radius++) {
            for (int dy : HEIGHTS) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        BlockPos feet = center.offset(dx, dy, dz);
                        Vec3 at = Vec3.atBottomCenterOf(feet);
                        AABB body = pet.getBoundingBox().move(at.subtract(pet.position()));
                        if (area.test(body) && (pet.level() == target || target.areEntitiesLoaded(ChunkPos.asLong(feet)))
                                && safe(player, target, pet, feet, body)) return at;
                    }
                }
            }
        }
        return null;
    }

    private static boolean safe(ServerPlayer player, ServerLevel level, LivingEntity pet, BlockPos feet, AABB body) {
        if (!level.getWorldBorder().isWithinBounds(body) || body.minY < level.getMinBuildHeight() + 1
                || body.maxY >= level.getMaxBuildHeight()) return false;
        // Bound scans for unusually large modded entities. Never generate chunks for a pet.
        int margin = (int) Math.ceil(Math.max(body.getXsize(), body.getZsize()) / 2) + 2;
        if (margin > 10 || body.getYsize() > 16 || !ModDimensions.chunksReady(level, feet, margin)) return false;
        if (ModDimensions.isLands(level)) {
            for (double x : new double[]{body.minX, body.maxX}) {
                for (double z : new double[]{body.minZ, body.maxZ}) {
                    if (InkLandsLayout.edgeDepth(x, z) < 0 || player == null
                            || !BlackwoodAccess.allowed(player, level, x, z)) return false;
                }
            }
        }
        for (BlockPos floor : BlockPos.betweenClosed(
                BlockPos.containing(body.minX + 1.0E-6, feet.getY() - 1, body.minZ + 1.0E-6),
                BlockPos.containing(body.maxX - 1.0E-6, feet.getY() - 1, body.maxZ - 1.0E-6))) {
            BlockState support = level.getBlockState(floor);
            if (!support.isFaceSturdy(level, floor, Direction.UP) || !support.getFluidState().isEmpty()
                    || FountainLanding.hazard(support)) return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(body.minX, body.minY, body.minZ),
                BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || FountainLanding.hazard(state)) return false;
        }
        return level.noCollision(pet, body) && level.getEntities(pet, body, entity -> entity.isAlive()).isEmpty();
    }
}
