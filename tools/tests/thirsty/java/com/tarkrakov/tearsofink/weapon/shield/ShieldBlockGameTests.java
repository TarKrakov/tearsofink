package com.tarkrakov.tearsofink.weapon.shield;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.ink.InkData;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.item.fixture.TestPlayerAccessor;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import com.tarkrakov.tearsofink.skill.SkillInput;
import com.tarkrakov.tearsofink.skill.Skills;
import com.tarkrakov.tearsofink.vow.SoulFeats;
import com.tarkrakov.tearsofink.vow.SoulRank;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.vow.VowData;
import com.tarkrakov.tearsofink.vow.Vows;
import com.tarkrakov.tearsofink.weapon.SoulShieldItem;
import com.tarkrakov.tearsofink.weapon.WeaponAbilities;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class ShieldBlockGameTests implements FabricGameTest {
    private static Level fixtureLevel;
    private static ResourceKey<Level> fixtureDimension;

    public static ResourceKey<Level> dimensionFor(Object level) {
        return level == fixtureLevel ? fixtureDimension : null;
    }

    private static void withDimension(GameTestHelper test, ResourceKey<Level> dimension, Runnable body) {
        // Vanilla GameTest boots its Overworld only. Use its actual server and combat
        // engine, substituting the dimension key only within this synchronous fixture.
        fixtureLevel = test.getLevel();
        fixtureDimension = dimension;
        try {
            body.run();
        } finally {
            fixtureLevel = null;
            fixtureDimension = null;
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void paidSingleMainHandAndCooldown(GameTestHelper test) {
        var p = player(test);
        var attacker = test.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        front(p, attacker);
        var shield = new ItemStack(ModItems.RAM_SHIELD);
        p.setItemInHand(InteractionHand.MAIN_HAND, shield);
        withDimension(test, ModDimensions.INK_LANDS, () -> {
            p.resources(Vow.SOUL, 0, 5.5f, true);
            p.raise(InteractionHand.MAIN_HAND, 5);
            test.assertTrue(p.isBlocking(), "Vanilla shield raised");
            p.hurt(p.damageSources().mobAttack(attacker), 10);
            near(test, p.getHealth(), 20, "Exact payment protects health");
            near(test, p.soul(), 0, "One exact payment");
            test.assertTrue(shield.getDamageValue() == 11, "Vanilla wear is floor(hit) + 1");
            near(test, p.getAttachedOrCreate(SoulFeats.DATA).blocked(), 10, "Paid block counts for Stoicism");
            test.assertTrue(p.getAttachedOrCreate(SoulFeats.DATA).perfect() == 0 && ShieldStance.charge(p) == 0
                    && !ShieldStance.takeRiposte(p), "Single block has no pair state");
            p.releaseUsingItem();
            near(test, attacker.getHealth(), attacker.getMaxHealth(), "Single release deals no damage");

            // A prior unblocked 8 HP contact establishes the cooldown baseline.
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(attacker), 8);
            float health = p.getHealth();
            p.resources(Vow.INK, 0, 20, true);
            p.raise(InteractionHand.MAIN_HAND, 6);
            p.hurt(p.damageSources().mobAttack(attacker), 6);
            near(test, p.soul(), 20, "Hit rejected by vanilla cooldown adds no Soul cost");
            near(test, p.getHealth(), health, "Redundant cooldown hit does no damage");
            p.hurt(p.damageSources().mobAttack(attacker), 10);
            near(test, p.soul(), 14.5f, "Stronger same-window hit needs payment");
            near(test, p.getHealth(), health, "Payment protects from the stronger hit's damage delta");
        });
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fractionalOffhandBreachUsesArmor(GameTestHelper test) {
        var p = player(test);
        var attacker = test.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        front(p, attacker);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        var shield = new ItemStack(ModItems.RADIANT_SHIELD);
        ShieldAscension.RUBRICS.apply(shield);
        p.setItemInHand(InteractionHand.OFF_HAND, shield);
        withDimension(test, ModDimensions.INK_LANDS, () -> {
            p.resources(Vow.SOUL, 15, 3.5f, true);
            p.raise(InteractionHand.OFF_HAND, 6);
            var source = p.damageSources().mobAttack(attacker);
            p.hurt(source, 10);
            near(test, p.soul(), .26f, "Real offhand profile, tier and rank each apply once");
            near(test, p.getHealth(), 20, "Offhand shield protects");
            int wear = shield.getDamageValue();
            p.invulnerableTime = 0;
            var chestplate = new ItemStack(Items.IRON_CHESTPLATE);
            chestplate.enchant(p.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION), 4);
            p.setItemSlot(EquipmentSlot.CHEST, chestplate);
            p.getAttribute(Attributes.ARMOR).setBaseValue(6);
            p.hurt(source, 10);
            float afterArmor = CombatRules.getDamageAfterAbsorb(p, 10, source, 6, 0);
            near(test, p.getHealth(), 20 - afterArmor * .84f, "Breach follows normal armor and Protection IV calculation");
            near(test, p.soul(), .26f, "Failed payment keeps the fractional remainder");
            test.assertTrue(!p.isUsingItem() && shield.getDamageValue() == wear && p.damageEvents == 1
                    && !p.getCooldowns().isOnCooldown(shield.getItem()), "Breach lowers shield, hits once and adds neither wear nor cooldown");
            p.invulnerableTime = 0;
            p.resources(Vow.INK, 15, 0, false);
            p.raise(InteractionHand.OFF_HAND, 6);
            p.hurt(source, 4);
            test.assertTrue(!p.isUsingItem() && p.damageEvents == 2, "Zero Soul still breaches before inside sync");
        });
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void directionWindupProjectilesAndAxes(GameTestHelper test) {
        var p = player(test);
        var attacker = test.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var shield = new ItemStack(ModItems.MERCY_SHIELD);
        p.setItemInHand(InteractionHand.MAIN_HAND, shield);
        withDimension(test, ModDimensions.INK_LANDS, () -> {
            p.resources(Vow.INK, 50, 20, true);
            front(p, attacker);
            p.raise(InteractionHand.MAIN_HAND, 4);
            p.hurt(p.damageSources().mobAttack(attacker), 3);
            near(test, p.getHealth(), 17, "Four ticks is still the vanilla raising delay");
            p.invulnerableTime = 0;
            attacker.setPos(p.getX(), p.getY(), p.getZ() - 2);
            p.raise(InteractionHand.MAIN_HAND, 6);
            p.hurt(p.damageSources().mobAttack(attacker), 3);
            near(test, p.getHealth(), 14, "Rear attack passes the single shield");
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().fall(), 3);
            near(test, p.getHealth(), 11, "Fall damage bypasses shield");
            near(test, p.soul(), 20, "No payment for raising delay, rear or fall");
            test.assertTrue(shield.getDamageValue() == 0, "No wear for unblocked damage");

            p.invulnerableTime = 0;
            p.raise(InteractionHand.MAIN_HAND, 6);
            front(p, attacker);
            var arrow = new TestArrow(p.serverLevel(), attacker);
            front(p, arrow);
            arrow.setDeltaMovement(0, 0, -1);
            arrow.setBaseDamage(6);
            arrow.hit(p);
            near(test, p.soul(), 17, "An actual arrow collision spends Soul");
            near(test, p.getHealth(), 11, "Arrow blocked");
            test.assertTrue(arrow.getDeltaMovement().z > 0 && arrow.getOwner() == attacker, "Vanilla arrow bounce, no pair reflection");
            p.invulnerableTime = 0;
            var piercing = new TestArrow(p.serverLevel(), attacker);
            piercing.piercing();
            front(p, piercing);
            p.hurt(p.damageSources().arrow(piercing, attacker), 3);
            near(test, p.getHealth(), 8, "Piercing bypasses vanilla block");
            near(test, p.soul(), 17, "Piercing costs no Soul");

            p.invulnerableTime = 0;
            attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.soul(), 15, "Axe contact pays the successful block without an Ink-vow rank discount");
            test.assertTrue(!p.isUsingItem() && p.getCooldowns().isOnCooldown(shield.getItem())
                    && !p.getCooldowns().isOnCooldown(Items.SHIELD), "Vanilla axe disable cools the used Soul shield");
        });
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void landsContextForeignShieldAndCancelledHits(GameTestHelper test) {
        var p = player(test);
        var attacker = test.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        front(p, attacker);
        var shield = new ItemStack(ModItems.MERCY_SHIELD);
        p.setItemInHand(InteractionHand.MAIN_HAND, shield);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        p.resources(Vow.SOUL, 0, 10, true);
        p.raise(InteractionHand.MAIN_HAND, 6);
        p.hurt(p.damageSources().mobAttack(attacker), 4);
        near(test, p.soul(), 10, "Outside Lands leaves Soul untouched");
        withDimension(test, PantheonTemple.DIMENSION, () -> {
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.soul(), 8, "Soul shield in Sanctuary is single even with a foreign shield");
            int wear = shield.getDamageValue();
            p.invulnerableTime = 0;
            attacker.addTag("toi.pantheon.target");
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.soul(), 8, "Sanctuary rejects protected trial hits before payment");
            test.assertTrue(shield.getDamageValue() == wear, "Cancelled hit causes no wear");
            attacker.removeTag("toi.pantheon.target");

            p.raise(InteractionHand.OFF_HAND, 6);
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.soul(), 8, "Actually used foreign shield blocks without Soul");
            p.invulnerableTime = 0;
            p.stopUsingItem();
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.getHealth(), 16, "No raised shield gives no block");
            p.getAbilities().instabuild = true;
            p.invulnerableTime = 0;
            p.raise(InteractionHand.MAIN_HAND, 6);
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.soul(), 8, "Creative exemption");
            test.assertTrue(shield.getDamageValue() == wear, "Creative does not wear the shield");
            p.getAbilities().instabuild = false;
            p.invulnerableTime = 0;
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INK_CROSSBOW));
            p.setItemInHand(InteractionHand.OFF_HAND, shield);
            p.raise(InteractionHand.OFF_HAND, 6);
            p.hurt(p.damageSources().mobAttack(attacker), 4);
            near(test, p.getHealth(), 12, "Crossbow blocks offhand; stale raise does not protect");
            near(test, p.soul(), 8, "Crossbow conflict spends no Soul");
        });
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mixedPairPerfectReleaseAndResonance(GameTestHelper test) {
        var p = player(test);
        var attacker = test.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        front(p, attacker);
        var ram = new ItemStack(ModItems.WORN_RAM_SHIELD);
        var light = new ItemStack(ModItems.RADIANT_SHIELD);
        ShieldAscension.RUBRICS.apply(light);
        p.setItemInHand(InteractionHand.MAIN_HAND, ram);
        p.setItemInHand(InteractionHand.OFF_HAND, light);
        withDimension(test, ModDimensions.INK_LANDS, () -> {
            p.resources(Vow.SOUL, 30, 50, true);
            float price = ShieldTuning.blockPrice(10, (1.1f + .8f * .9f) / 2, SoulRank.LUMINOUS);
            near(test, SoulShieldItem.pairPower(p), .85f, "Tier does not alter Resonance or release power");
            near(test, SoulShieldItem.pairBlockCost(p), .91f, "Pair averages effective prices");
            p.setItemInHand(InteractionHand.MAIN_HAND, light);
            p.setItemInHand(InteractionHand.OFF_HAND, ram);
            near(test, SoulShieldItem.pairBlockCost(p), .91f, "Pair price is hand invariant");
            p.raise(InteractionHand.MAIN_HAND, 0);
            var source = p.damageSources().mobAttack(attacker);
            p.hurt(source, 10);
            near(test, p.soul(), 50, "Pair perfect remains free");
            test.assertTrue(ShieldStance.charge(p) == 2 && ShieldStance.takeRiposte(p), "Pair perfect grants two charges and a riposte");
            p.stopUsingItem();
            p.raise(InteractionHand.MAIN_HAND, 0);
            p.hurt(source, 10);
            near(test, p.soul(), 50 - price, "Pair re-raise respects perfect anti-spam");
            test.assertTrue(ShieldStance.charge(p) == 3 && light.getDamageValue() == 0, "Pair pays and accumulates without wear");

            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.releaseUsingItem();
            near(test, attacker.getHealth(), attacker.getMaxHealth(), "Release after leaving pair cannot spend stored damage");
            test.assertTrue(ShieldStance.charge(p) == 0 && !ShieldStance.takeRiposte(p), "Leaving pair clears stored state");
            test.assertTrue(WeaponAbilities.boundAbility(p, false) == WeaponAbilities.RADIANCE, "Single hand keeps its own R");
            p.setItemInHand(InteractionHand.OFF_HAND, ram);
            p.raise(InteractionHand.MAIN_HAND, 6);
            p.hurt(source, 10);
            test.assertTrue(WeaponAbilities.boundAbility(p, false) == Resonance.SKILL
                    && WeaponAbilities.boundAbility(p, true) == WeaponAbilities.RAM, "Pair R and Shift+R keep their bindings");
            float before = p.soul();
            test.assertTrue(Skills.activate(p, Resonance.SKILL, new SkillInput(0, 0, false)),
                    "Real pair Resonance is available");
            near(test, p.soul(), before - ResonanceTuning.SOUL_COST, "Ascension does not discount Resonance");
            test.assertTrue(ShieldStance.charge(p) == 0, "Resonance consumes pair charges");
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            ShieldStance.equipmentChanged(p);
            p.setItemInHand(InteractionHand.OFF_HAND, ram);
            ShieldStance.equipmentChanged(p);
            test.assertTrue(Skills.remaining(p, Resonance.SKILL) > 0, "Pair transition leaves the ability cooldown intact");

            p.raise(InteractionHand.MAIN_HAND, 6);
            attacker.setPos(p.getX(), p.getY(), p.getZ() - 2);
            p.hurt(source, 6);
            near(test, p.getHealth(), 17, "Pair rear contact still applies half damage");
            p.invulnerableTime = 0;
            front(p, attacker);
            p.resources(Vow.SOUL, 30, 0, true);
            p.hurt(source, 6);
            near(test, p.getHealth(), 11, "Pair resource breach remains intact");
            test.assertTrue(!p.isUsingItem() && ShieldStance.charge(p) == 0, "Pair breach clears stance");

            p.resources(Vow.SOUL, 30, 20, true);
            p.raise(InteractionHand.MAIN_HAND, 6);
            p.hurt(source, 6);
            p.releaseUsingItem();
            test.assertTrue(ShieldStance.charge(p) == 0 && attacker.getHealth() < attacker.getMaxHealth(),
                    "An intact pair still releases its stored damage");
        });
        test.succeed();
    }

    private static TestPlayer player(GameTestHelper test) {
        var p = new TestPlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "ShieldTest"));
        Vec3 pos = Vec3.atBottomCenterOf(test.absolutePos(BlockPos.ZERO.above()));
        p.setPos(pos.x, pos.y, pos.z);
        p.setYRot(0);
        p.setXRot(0);
        return p;
    }

    private static void front(TestPlayer p, net.minecraft.world.entity.Entity e) {
        e.setPos(p.getX(), p.getY(), p.getZ() + 2);
    }

    private static void near(GameTestHelper test, float value, float expected, String message) {
        test.assertTrue(Math.abs(value - expected) < .001f, message + " (" + value + " vs " + expected + ")");
    }

    private static final class TestPlayer extends ServerPlayer {
        int damageEvents;

        TestPlayer(ServerLevel level, GameProfile profile) {
            super(level.getServer(), level, profile, ClientInformation.createDefault());
            ((TestPlayerAccessor) (ServerPlayer) this).tearsofink$setSpawnProtection(0);
            connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND),
                    this, CommonListenerCookie.createInitial(profile, false));
        }

        void raise(InteractionHand hand, int ticks) {
            stopUsingItem();
            startUsingItem(hand);
            useItemRemaining -= ticks;
        }

        void resources(Vow vow, int extra, float soul, boolean inside) {
            setAttached(Vows.DATA, VowData.fresh().withVow(vow));
            setAttached(InkPowers.DATA, InkData.fresh().withExtra(extra).withSoul(soul).withInside(inside));
        }

        float soul() {
            return InkPowers.get(this).soul();
        }

        @Override
        protected void actuallyHurt(DamageSource source, float damage) {
            if (damage > 0) damageEvents++;
            super.actuallyHurt(source, damage);
        }
    }

    private static final class TestArrow extends Arrow {
        TestArrow(ServerLevel level, LivingEntity owner) {
            super(EntityType.ARROW, level);
            setOwner(owner);
        }

        void hit(LivingEntity target) {
            onHitEntity(new EntityHitResult(target));
        }

        void piercing() {
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putByte("PierceLevel", (byte) 1);
            readAdditionalSaveData(tag);
        }
    }
}
