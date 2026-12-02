package com.tarkrakov.tearsofink.travel;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.prologue.Vestibule;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Companion transfer for the story's dimension crossings, not global entity teleportation. */
public final class PetTravel {
    private static final int RADIUS = 12;
    private static final int VESTIBULE_RADIUS = 24;
    private static final int MAX_PETS = 16;
    private static final int LANDING_RADIUS = 6;
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3};
    private static final String[] OWNER_KEYS = {"Owner", "OwnerUUID", "owner", "ownerUUID", "ownerUuid", "owner_uuid"};
    private PetTravel() {}

    private record Ownership(UUID owner, boolean staying) {}

    /** Use the vanilla ownership contract first. The fallback is read-only and
     * only for third-party mobs storing a conventional UUID, not names or tags. */
    private static Ownership ownership(LivingEntity entity) {
        if (entity instanceof Player) return new Ownership(null, false);
        if (entity instanceof TamableAnimal tame) {
            return new Ownership(tame.isTame() ? tame.getOwnerUUID() : null, tame.isOrderedToSit());
        }
        try {
            UUID owner = entity instanceof OwnableEntity owned ? owned.getOwnerUUID() : null;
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
            // A foreign entity with an unsupported serialization contract is not ours to move.
            return new Ownership(null, false);
        }
    }

    /** Other world systems should leave recognized owned mobs under their own AI. */
    public static boolean isOwned(LivingEntity entity) {
        return ownership(entity).owner() != null;
    }

    private static boolean following(LivingEntity pet, ServerPlayer player) {
        if (!pet.isAlive() || pet.isRemoved() || pet.isPassenger() || pet.isVehicle()
                || pet instanceof Mob mob && mob.isLeashed()) return false;
        Ownership ownership = ownership(pet);
        return player.getUUID().equals(ownership.owner()) && !ownership.staying();
    }

    public static void teleport(ServerPlayer player, ServerLevel target, Vec3 at, float yaw, float pitch) {
        ServerLevel source = player.serverLevel();
        List<LivingEntity> pets = new ArrayList<>();
        if (source != target && player.isAlive() && !player.isSpectator()) {
            int radius = Vestibule.is(source) ? VESTIBULE_RADIUS : RADIUS;
            pets.addAll(source.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                    pet -> pet != player && pet.distanceToSqr(player) <= radius * radius && following(pet, player)));
            pets.sort(Comparator.comparingDouble(pet -> pet.distanceToSqr(player)));
        }
        // Keep the existing player travel path and respect all cancellation hooks.
        if (!player.teleportTo(target, at.x, at.y, at.z, Set.of(), yaw, pitch)
                || player.serverLevel() != target) return;
        int failed = 0;
        for (int i = 0; i < pets.size(); i++) {
            LivingEntity pet = pets.get(i);
            if (i >= MAX_PETS || pet.level() != source || !pet.isAlive() || pet.isRemoved()
                    || target.getEntity(pet.getUUID()) != null) {
                failed++;
                continue;
            }
            try {
                if (!pet.canChangeDimensions(source, target)) {
                    failed++;
                    continue;
                }
                Vec3 landing = landing(player, target, pet);
                if (landing == null) {
                    failed++;
                    continue;
                }
                // Vanilla moves the persistent identity and modded saved data;
                // do not spawn our own copy or discard the original on failure.
                Entity moved = pet.changeDimension(new DimensionTransition(target, landing, Vec3.ZERO,
                        pet.getYRot(), pet.getXRot(), DimensionTransition.DO_NOTHING));
                if (moved == null || moved.level() != target) {
                    failed++;
                } else {
                    moved.resetFallDistance();
                }
            } catch (RuntimeException ex) {
                TearsOfInk.LOGGER.warn("Could not transfer owned companion {}", pet.getUUID(), ex);
                failed++;
            }
        }
        if (failed > 0) player.sendSystemMessage(Component.translatable("message.tears-of-ink.pet_travel_incomplete", failed));
    }

    private static Vec3 landing(ServerPlayer player, ServerLevel target, LivingEntity pet) {
        BlockPos center = player.blockPosition();
        for (int radius = 1; radius <= LANDING_RADIUS; radius++) {
            for (int dy : HEIGHTS) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        BlockPos feet = center.offset(dx, dy, dz);
                        Vec3 at = Vec3.atBottomCenterOf(feet);
                        if (safe(player, target, pet, feet, at)) return at;
                    }
                }
            }
        }
        return null;
    }

    private static boolean safe(ServerPlayer player, ServerLevel level, LivingEntity pet, BlockPos feet, Vec3 at) {
        AABB body = pet.getBoundingBox().move(at.subtract(pet.position()));
        if (!level.getWorldBorder().isWithinBounds(body) || body.minY < level.getMinBuildHeight() + 1
                || body.maxY >= level.getMaxBuildHeight()) return false;
        // Bound scans for unusually large modded entities. Never generate chunks for a pet.
        int margin = (int) Math.ceil(Math.max(body.getXsize(), body.getZsize()) / 2) + 2;
        if (margin > 10 || body.getYsize() > 16 || !ModDimensions.chunksReady(level, feet, margin)) return false;
        if (ModDimensions.isLands(level)) {
            for (double x : new double[]{body.minX, body.maxX}) {
                for (double z : new double[]{body.minZ, body.maxZ}) {
                    if (InkLandsLayout.edgeDepth(x, z) < 0 || !BlackwoodAccess.allowed(player, level, x, z)) return false;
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
