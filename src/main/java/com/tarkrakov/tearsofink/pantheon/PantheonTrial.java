package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.entity.berengar.BerengarEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Registered relic, scene, spawn and target lifecycle for a single trial. */
record PantheonTrial(ResourceLocation id, Supplier<Item> relic, PantheonArenaScenes.Scene scene,
                     BlockPos spawn, Function<ServerLevel, Mob> create, Consumer<Mob> activate,
                     Consumer<UUID> defeated, Consumer<Mob> cleanup, boolean difficultyModes) {
    private static final PantheonTrial FOREST = new PantheonTrial(TearsOfInk.id("forest_trial"),
            () -> ModItems.PANTHEON_TEST_RELIC, PantheonArenaScenes.Scene.FOREST,
            PantheonTemple.world(new BlockPos(58, 2, 86)),
            level -> {
                Mob target = EntityType.VINDICATOR.create(level);
                if (target != null) target.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
                return target;
            }, target -> target.setNoAi(false), id -> {}, Mob::discard, false);
    private static final PantheonTrial ORION = new PantheonTrial(TearsOfInk.id("orion_trial"),
            () -> ModItems.PANTHEON_TEST_RELIC, PantheonArenaScenes.Scene.ORION_BATTLEFIELD_V1,
            PantheonTemple.world(new BlockPos(58, 2, 86)), level -> ModMobs.ORION.create(level),
            target -> target.setNoAi(false), id -> {}, Mob::discard, true);
    private static final PantheonTrial BERENGAR = new PantheonTrial(TearsOfInk.id("berengar_trial"),
            () -> ModItems.BERENGAR_TEST_RELIC, PantheonArenaScenes.Scene.BERENGAR_GATE_V1,
            BerengarGate.SPAWN, level -> {
                var boss = ModMobs.BERENGAR.create(level);
                if (boss != null) boss.setEncounter(new BerengarEncounter() {
                    @Override public List<ServerPlayer> opponents() {
                        return PantheonCombat.opponents(boss);
                    }
                    @Override public boolean allows(Vec3 destination) {
                        return PantheonCombat.canMoveBerengar(boss, destination);
                    }
                    @Override public boolean elevatedEntrance() { return true; }
                    @Override public Vec3 entranceLanding() {
                        return Vec3.atBottomCenterOf(BerengarGate.LANDING);
                    }
                });
                return boss;
            }, target -> target.setNoAi(false), id -> {}, Mob::discard, true);
    private static final PantheonTrial AZATOTH = new PantheonTrial(TearsOfInk.id("azatoth_trial"),
            () -> ModItems.AZATOTH_TEST_RELIC, PantheonArenaScenes.Scene.AZATOTH_ARENA_V1,
            PantheonTemple.world(new BlockPos(58, 2, 86)), level -> ModMobs.AZATOTH.create(level),
            target -> target.setNoAi(true), id -> {}, Mob::discard, true);
    private static final List<PantheonTrial> REGISTERED = List.of(ORION, BERENGAR, AZATOTH);

    static List<PantheonTrial> registered() { return REGISTERED; }

    boolean supports(PantheonMode mode) { return mode != null && (mode == PantheonMode.NORMAL || difficultyModes); }

    static PantheonTrial forRelic(ItemStack stack) {
        for (PantheonTrial trial : REGISTERED) {
            if (ItemStack.isSameItemSameComponents(stack, new ItemStack(trial.relic().get()))) return trial;
        }
        return null;
    }

    static PantheonTrial lookup(ResourceLocation id) {
        if (legacyId(id)) return FOREST;
        for (PantheonTrial trial : REGISTERED) {
            if (trial.id().equals(id)) return trial;
        }
        return null;
    }

    static boolean legacyId(ResourceLocation id) { return FOREST.id().equals(id); }
    static PantheonTrial starter() { return ORION; }

    ItemStack relicStack() { return new ItemStack(relic.get()); }
}
