package com.tarkrakov.tearsofink.pantheon;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.travel.CombatAttribution;
import com.tarkrakov.tearsofink.travel.PetTravel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;

public final class PantheonPetDamageGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void capsFinalHealthLossBeforeBossThresholds(GameTestHelper test) {
        var boss = new BudgetBoss(test.getLevel());
        DamageSource damage = boss.damageSources().generic();
        boss.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(3);
        boss.setAbsorptionAmount(3);
        test.assertTrue(boss.hurt(damage, 5), "Small damage accepted");
        assertHealth(test, boss, 98);
        float absorption = boss.getAbsorptionAmount();
        test.assertTrue(absorption == 0, "Vanilla absorption applied before health");
        boss.invulnerableTime = 0;
        test.assertFalse(boss.hurt(damage, Float.NaN), "Nonfinite damage rejected");
        test.assertFalse(boss.hurt(damage, Float.POSITIVE_INFINITY), "Infinite damage rejected");
        test.assertTrue(boss.hurt(damage, 10_000), "Large finite damage accepted");
        assertHealth(test, boss, 90);
        test.assertTrue(boss.lastHealthWrite == 90, "Boss threshold sees capped health");
        boss.invulnerableTime = 0;
        boss.hurt(damage, 50);
        assertHealth(test, boss, 90);
        boss.setHealth(3);
        test.runAfterDelay(1, () -> {
            boss.invulnerableTime = 0;
            boss.hurt(damage, 10_000);
            assertHealth(test, boss, 0);
            test.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void ownedExplosionAndProjectile(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        var owner = test.makeMockServerPlayerInLevel();
        var pet = new TestCreeper(level, owner.getUUID());
        var boss = new BudgetBoss(level);
        var at = test.absolutePos(new BlockPos(1, 2, 1));
        pet.moveTo(at.getX(), at.getY(), at.getZ());
        boss.moveTo(at.getX() + 1, at.getY(), at.getZ());
        test.assertTrue(level.addFreshEntity(pet) && level.addFreshEntity(boss), "Synthetic battle entities spawned");
        var arrow = EntityType.ARROW.create(level);
        arrow.setOwner(pet);
        DamageSource projectile = level.damageSources().arrow(arrow, pet);
        test.assertTrue(CombatAttribution.resolve(level, projectile, entity -> true).actor() == owner,
                "Projectile follows its companion to the real owner");
        test.assertTrue(CombatAttribution.resolve(level, projectile, entity -> entity != pet).actor() == null,
                "A pet outside the allowed area cannot relay a hit");
        DamageSource sharedBlast = level.damageSources().explosion(pet, pet);
        boss.hurt(sharedBlast, 2);
        assertHealth(test, boss, 98);
        boss.invulnerableTime = 0;
        boss.hurt(sharedBlast, 10_000);
        assertHealth(test, boss, 95);
        boss.invulnerableTime = 0;
        level.explode(pet, pet.getX(), pet.getY(), pet.getZ(), 4, Level.ExplosionInteraction.NONE);
        assertHealth(test, boss, 90);
        var ordinary = new Pig(EntityType.PIG, level);
        ordinary.hurt(level.damageSources().generic(), 10_000);
        test.assertTrue(ordinary.isDeadOrDying(), "Ordinary mobs keep the original damage pipeline");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void safetyMoveKeepsTheOriginalCompanion(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        var wolf = test.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 2, 1));
        UUID owner = UUID.randomUUID();
        wolf.setTame(true, false);
        wolf.setOwnerUUID(owner);
        wolf.setOrderedToSit(true);
        wolf.setCustomName(Component.literal("Arena companion"));
        UUID identity = wolf.getUUID();
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                test.setBlock(x, 1, z, Blocks.STONE);
            }
        }
        var hub = test.absolutePos(new BlockPos(3, 2, 3));
        var old = wolf.position();
        test.assertFalse(PetTravel.relocate(level, wolf, hub, body -> false), "An unsafe destination is refused");
        test.assertTrue(wolf.position().equals(old) && level.getEntity(identity) == wolf, "Failed move leaves original in place");
        test.assertTrue(PantheonPets.protect(wolf) && PantheonPets.marked(wolf), "Owned pets are marked before session cleanup");
        test.assertTrue(PetTravel.relocate(level, wolf, hub, body -> !body.contains(old)), "Safe evacuation succeeds");
        test.assertTrue(level.getEntity(identity) == wolf && wolf.isOrderedToSit()
                        && owner.equals(PetTravel.ownerId(wolf)) && wolf.hasCustomName(),
                "The same entity keeps its owner, sitting order and name");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void canceledPlayerTravelLeavesCompanion(GameTestHelper test) {
        ServerLevel origin = test.getLevel();
        ServerLevel destination = origin.getServer().getLevel(Level.NETHER);
        var owner = new TravelPlayer(origin);
        owner.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(1, 2, 1))));
        var wolf = test.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 2, 2));
        wolf.setTame(true, false);
        wolf.setOwnerUUID(owner.getUUID());
        UUID identity = wolf.getUUID();
        test.assertFalse(PetTravel.teleport(owner, destination, Vec3.ZERO, 0, 0), "Player veto honored");
        test.assertTrue(origin.getEntity(identity) == wolf && destination.getEntity(identity) == null,
                "Canceled player transfer leaves the companion in place");
        test.succeed();
    }

    private static final class TravelPlayer extends ServerPlayer {
        TravelPlayer(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "TravelFixture"), ClientInformation.createDefault());
        }

        @Override public boolean teleportTo(ServerLevel target, double x, double y, double z, Set<RelativeMovement> relative,
                                            float yaw, float pitch) {
            return false;
        }
    }

    private static void assertHealth(GameTestHelper test, Pig boss, float expected) {
        test.assertTrue(Math.abs(boss.getHealth() - expected) < 0.001f,
                "Expected health " + expected + ", got " + boss.getHealth());
    }

    private static final class TestCreeper extends Creeper implements OwnableEntity {
        private final UUID owner;
        TestCreeper(ServerLevel level, UUID owner) {
            super(EntityType.CREEPER, level);
            this.owner = owner;
        }
        @Override public UUID getOwnerUUID() { return owner; }
    }

    private static final class BudgetBoss extends Pig implements TrialBoss {
        private float lastHealthWrite;

        BudgetBoss(ServerLevel level) {
            super(EntityType.PIG, level);
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            setHealth(100);
        }

        @Override public void setHealth(float health) {
            lastHealthWrite = health;
            super.setHealth(health);
        }

        @Override public void beginFight(int players) {}
        @Override public int ascensionAuraStage() { return 0; }
        @Override public void setAscensionAuraStage(int stage) {}
        @Override public boolean lethalPending() { return false; }
        @Override public void beginFinale() {}
        @Override public boolean finaleComplete() { return false; }
        @Override public String combatStatus() { return ""; }
    }
}
