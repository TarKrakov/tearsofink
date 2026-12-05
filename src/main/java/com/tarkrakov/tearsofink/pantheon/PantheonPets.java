package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.travel.PetTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.UUID;
import java.util.function.Predicate;

final class PantheonPets {
    private static final String COMPANION = "toi.pantheon.companion";
    private static final int HUB_LIMIT_Z = 19;
    private static final BlockPos HUB = PantheonTemple.entrance();
    private static final AABB PASSAGE_AND_ARENA = new AABB(-57, 78, HUB_LIMIT_Z, 60, 110, 140);

    private PantheonPets() {}

    static boolean marked(Entity entity) {
        return entity.getTags().contains(COMPANION);
    }

    // Remember recognized companions across unload/recovery even if a foreign ownership lookup later fails.
    static boolean protect(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof ServerPlayer) return false;
        if (marked(entity)) return true;
        if (PetTravel.ownerId(entity) == null) return false;
        entity.addTag(COMPANION);
        return true;
    }

    static void admit(ServerPlayer player, Predicate<AABB> area) {
        PetTravel.bringFollowers(player, pet -> !area.test(pet.getBoundingBox()), area);
    }

    static void evacuateOwner(ServerLevel level, UUID owner) {
        evacuate(level, PASSAGE_AND_ARENA, pet -> owner.equals(PetTravel.ownerId(pet)));
    }

    static boolean evacuate(ServerLevel level, AABB area, Predicate<LivingEntity> select) {
        boolean clear = true;
        for (LivingEntity pet : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && protect(entity) && select.test(entity))) {
            if (!PetTravel.relocate(level, pet, HUB, body -> body.maxZ <= HUB_LIMIT_Z)) clear = false;
        }
        return clear;
    }

    static boolean evacuateArena(ServerLevel level, Predicate<LivingEntity> select) {
        return evacuate(level, PASSAGE_AND_ARENA, select);
    }
}
