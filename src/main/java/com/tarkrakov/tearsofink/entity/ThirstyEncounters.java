package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.tarkrakov.tearsofink.entity.ThirstyRules.*;

final class ThirstyEncounters {
    private static final int INTERVAL = 240, CANDIDATES = 8, MEMBER_SITES = 24;

    private ThirstyEncounters() {}

    static void init() {
        ServerTickEvents.END_WORLD_TICK.register(ThirstyEncounters::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ThirstyEntity thirsty && thirsty.isAlive()) thirsty.join(level);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof ThirstyEntity thirsty) thirsty.leaveActiveRound(level);
        });
    }

    private static void tick(ServerLevel level) {
        if (!ModDimensions.isLands(level) || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;

        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()
                    || Math.floorMod(level.getGameTime() + player.getUUID().hashCode(), INTERVAL) != 0
                    || !LoadedFaunaTerrain.search(level)) continue;
            attempt(level, player);
        }
    }

    private static void attempt(ServerLevel level, ServerPlayer player) {
        ThirstyPacks data = ThirstyPacks.of(level);
        int size = packSize(level.random.nextInt(10), level.random.nextInt(3));
        for (int i = 0; i < CANDIDATES; i++) {
            double angle = level.random.nextDouble() * Math.TAU;
            double radius = SPAWN_MIN + 8 + level.random.nextDouble() * (SPAWN_MAX - SPAWN_MIN - 8);
            int x = player.getBlockX() + Mth.floor(Math.cos(angle) * radius);
            int z = player.getBlockZ() + Mth.floor(Math.sin(angle) * radius);
            BlockPos center = site(level, player, x, z);
            if (center == null || !data.separated(center, null)) continue;
            List<BlockPos> sites = new ArrayList<>(size);
            sites.add(center);
            for (int n = 0; n < MEMBER_SITES && sites.size() < size; n++) {
                int dx = level.random.nextInt(17) - 8, dz = level.random.nextInt(17) - 8;
                BlockPos next = site(level, player, x + dx, z + dz);
                if (next != null && sites.stream().allMatch(old -> ThirstyPacks.distanceSq(old, next) >= 9)) sites.add(next);
            }
            if (sites.size() == size && spawn(level, center, sites)) return;
        }
    }

    private static BlockPos site(ServerLevel level, ServerPlayer player, int x, int z) {
        BlockPos column = new BlockPos(x, player.getBlockY(), z);
        if (!spawnDistance(ThirstyPacks.distanceSq(column, player.blockPosition()))) return null;
        for (ServerPlayer other : level.players()) {
            if (other.isAlive() && !other.isSpectator()
                    && ThirstyPacks.distanceSq(column, other.blockPosition()) < SPAWN_MIN * SPAWN_MIN) return null;
        }
        BlockPos feet = ThirstyTerrain.surface(level, x, z, true);
        if (feet == null) feet = ThirstyTerrain.surface(level, x, z, false);
        if (feet == null || !level.isPositionEntityTicking(feet) || !ThirstyTerrain.forest(level, feet)) return null;
        var body = ThirstyTerrain.body(Vec3.atBottomCenterOf(feet));
        if (!level.noCollision(body) || !level.getEntitiesOfClass(LivingEntity.class, body).isEmpty()) return null;
        return feet;
    }

    private static boolean spawn(ServerLevel level, BlockPos center, List<BlockPos> sites) {
        UUID pack = UUID.randomUUID();
        List<ThirstyEntity> added = new ArrayList<>(sites.size());
        for (BlockPos feet : sites) {
            ThirstyEntity mob = ModMobs.THIRSTY.create(level);
            if (mob == null) break;
            Vec3 at = Vec3.atBottomCenterOf(feet);
            mob.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
            mob.bind(pack, center, true);
            if (!level.addFreshEntity(mob)) break;
            added.add(mob);
        }
        if (added.size() == sites.size()) return true;
        for (ThirstyEntity mob : added) mob.discard();
        return false;
    }
}
