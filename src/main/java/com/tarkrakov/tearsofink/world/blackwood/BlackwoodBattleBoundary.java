package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.entity.LoadedFaunaTerrain;
import com.tarkrakov.tearsofink.travel.CombatAttribution;
import com.tarkrakov.tearsofink.travel.PetTravel;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Temporary separation from other mobs at the gate where Berengar is fighting. */
public final class BlackwoodBattleBoundary {
    // Measured from the combat footprint, beyond the Pale crossbow's 24-block range.
    private static final int BUFFER = 40;
    private static final int RETREAT_INTERVAL = 8;
    private final BlackwoodPlan.Gate gate;
    private final BlackwoodPlan plan;
    private final UUID boss;
    private final AABB area;

    BlackwoodBattleBoundary(ServerLevel level, BlackwoodPlan.Gate gate, UUID boss) {
        this.gate = gate;
        this.plan = BlackwoodWall.plan(level);
        this.boss = boss;
        var bounds = gate.piece().bounds(40 - BlackwoodPlan.ARENA_HALF, BlackwoodPlan.ARENA_BACK,
                40 + BlackwoodPlan.ARENA_HALF, -2).expand(BUFFER);
        area = new AABB(bounds.minX(), level.getMinBuildHeight(), bounds.minZ(),
                bounds.maxX() + 1, level.getMaxBuildHeight(), bounds.maxZ() + 1);
    }

    static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, amount) ->
                !blocksAttack(target, source.getEntity()) && !blocksAttack(target, source.getDirectEntity()));
    }

    public static boolean suppressesSpawn(ServerLevel level, double x, double z) {
        var zone = BlackwoodEncounter.boundary(level);
        return zone != null && x >= zone.area.minX && x < zone.area.maxX
                && z >= zone.area.minZ && z < zone.area.maxZ;
    }

    public static boolean rejectsSpawn(ServerLevel level, Entity entity) {
        if (!(entity instanceof Mob)) return false;
        var zone = BlackwoodEncounter.boundary(level);
        return zone != null && !zone.isBoss(entity) && zone.area.intersects(entity.getBoundingBox())
                && !zone.participantPet(level, entity);
    }

    public static boolean blocksAttack(Entity target, Entity source) {
        if (source == null || !(target.level() instanceof ServerLevel level) || source.level() != level) return false;
        var zone = BlackwoodEncounter.boundary(level);
        if (zone == null) return false;
        if (zone.isBoss(target) && zone.participantPet(level, source)) return false;
        var hit = CombatAttribution.resolve(level, source, entity -> true);
        if (hit.companion() && target instanceof ServerPlayer player && zone.gate.arena(player.blockPosition()))
            return true;
        Entity actor = source instanceof Mob ? source
                : source instanceof TraceableEntity traced ? traced.getOwner()
                : source instanceof OwnableEntity owned ? owned.getOwner() : source;
        if (!(actor instanceof Mob)) return false;
        return !zone.isBoss(actor)
                && (zone.isBoss(target) || target instanceof ServerPlayer player && zone.gate.arena(player.blockPosition()));
    }

    public static boolean mayTick(ServerLevel level, Entity entity) {
        if (!(entity instanceof Mob mob) || !mob.isAlive()) return true;
        var zone = BlackwoodEncounter.boundary(level);
        if (zone == null || zone.isBoss(mob) || !zone.area.intersects(mob.getBoundingBox())) return true;
        // A pet may follow its owner through the outer buffer under its own AI. Its attacks
        // still need both endpoints inside the actual arena.
        if (PetTravel.isOwned(mob)) return true;
        if (mob.getTarget() != null) mob.setTarget(null);
        mob.setAggressive(false);
        // Keep player transport and leads intact. Their attacks still go through blocksAttack.
        if (mob.getPassengers().stream().anyMatch(ServerPlayer.class::isInstance)
                || mob.getLeashHolder() instanceof ServerPlayer) return true;
        mob.getNavigation().stop();
        mob.setDeltaMovement(Vec3.ZERO);
        if (Math.floorMod(level.getGameTime() + mob.getId(), RETREAT_INTERVAL) == 0) zone.retreat(level, mob);
        // The mob cannot resume pursuit before it has a safe place outside.
        return false;
    }

    private boolean participantPet(ServerLevel level, Entity source) {
        var hit = CombatAttribution.resolve(level, source, entity -> gate.arena(entity.blockPosition()));
        ServerPlayer owner = hit.player();
        return hit.companion() && owner != null && !owner.isSpectator() && !owner.isCreative();
    }

    private boolean isBoss(Entity entity) { return boss.equals(entity.getUUID()); }

    private void retreat(ServerLevel level, Mob mob) {
        boolean insideWall = plan.distance(mob.getX(), mob.getZ()) <= 0;
        // Look outwards from the mob, trying neighbouring directions when the route is obstructed.
        Vec3 center = area.getCenter();
        double angle = Math.atan2(mob.getZ() - center.z, mob.getX() - center.x);
        double radius = Math.max(area.getXsize(), area.getZsize()) / 2;
        for (int i = 0; i < 16; i++) {
            double ray = angle + ((i + 1) / 2) * ((i & 1) == 0 ? 1 : -1) * Math.PI / 8;
            double distance = radius + 7 + (i % 3) * 5;
            int x = Mth.floor(center.x + Math.cos(ray) * distance);
            int z = Mth.floor(center.z + Math.sin(ray) * distance);
            if ((plan.distance(x + .5, z + .5) <= 0) != insideWall) continue;
            var at = new BlockPos(x, 0, z);
            var chunk = LoadedFaunaTerrain.chunk(level, at);
            if (chunk == null) continue;
            int y = LoadedFaunaTerrain.surface(chunk, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos foot = at.atY(y);
            var floor = chunk.getBlockState(foot.below());
            if (!floor.isFaceSturdy(level, foot.below(), Direction.UP) || !floor.getFluidState().isEmpty()
                    || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)) continue;
            Vec3 destination = Vec3.atBottomCenterOf(foot).add(0, mob.isNoGravity() ? 5 : 0, 0);
            AABB box = mob.getBoundingBox().move(destination.subtract(mob.position()));
            if (area.intersects(box) || !LoadedFaunaTerrain.free(level, mob, box) || !level.noCollision(mob, box)
                    || level.containsAnyLiquid(box)) continue;
            mob.stopRiding();
            mob.teleportTo(destination.x, destination.y, destination.z);
            mob.resetFallDistance();
            return;
        }
    }
}
