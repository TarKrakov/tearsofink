package com.tarkrakov.tearsofink.skill;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.effect.ModEffects;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.ink.InkData;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.vow.VowData;
import com.tarkrakov.tearsofink.vow.Vows;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public final class BookSkillGameTests implements FabricGameTest {
    private static final SkillInput INPUT = new SkillInput(0, 0, false);
    private static ServerLevel fixture;

    public static boolean isLandsFixture(Object level) {
        return level == fixture;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void inkBooksAndBlockedCast(GameTestHelper test) {
        var player = player(test, Vow.INK);
        var zombie = test.spawn(EntityType.ZOMBIE, new BlockPos(0, 1, 3));
        var troll = ModMobs.TROLL.create(test.getLevel());
        var wrong = read(player, ModItems.SKILL_BOOK_GRACE);
        test.assertTrue(wrong.getCount() == 1 && !Skills.knows(player, ModSkills.GRACE), "Other Vow keeps the book");
        test.assertTrue(!Skills.activate(player, ModSkills.INK_GRASP, INPUT), "Direct activation requires learning");
        for (Item item : List.of(ModItems.SKILL_BOOK_INK_GRASP, ModItems.SKILL_BOOK_PREDATOR_TRAIL,
                ModItems.SKILL_BOOK_WEIGHTLESSNESS, ModItems.SKILL_BOOK_AGONY)) {
            test.assertTrue(read(player, item).isEmpty(), "Own Vow learns and consumes the book");
        }
        test.assertTrue(read(player, ModItems.SKILL_BOOK_INK_GRASP).getCount() == 1, "Duplicate book is kept");
        test.assertTrue(!Skills.activate(player, ModSkills.INK_GRASP, INPUT), "Stored inside flag never authorizes another dimension");
        lands(test, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
            player.startUsingItem(InteractionHand.MAIN_HAND);
            var wall = new BlockPos(0, 2, 1);
            test.setBlock(wall, Blocks.STONE);
            test.assertTrue(!Skills.activate(player, ModSkills.INK_GRASP, INPUT) && player.isUsingItem(),
                    "A wall blocks grasp without interrupting the shield");
            near(test, InkPowers.get(player).ink(), 30, "Rejected grasp keeps Ink");
            test.setBlock(wall, Blocks.AIR);
            zombie.setNoAi(true);
            test.assertTrue(!Skills.activate(player, ModSkills.INK_GRASP, INPUT), "A scripted immobile target rejects the cast");
            near(test, InkPowers.get(player).ink(), 30, "An immobile target costs no Ink");
            zombie.setNoAi(false);
            test.assertTrue(Skills.activate(player, ModSkills.INK_GRASP, INPUT), "Grasp reaches a visible enemy");
            test.assertTrue(zombie.getDeltaMovement().z < 0 && zombie.getHealth() == zombie.getMaxHealth(),
                    "Grasp moves toward the caster without damage");
            near(test, InkPowers.get(player).ink(), 18, "Grasp charges exactly once");
            test.assertTrue(Skills.remaining(player, ModSkills.INK_GRASP) == 180, "Grasp cooldown in ticks");
            var freshCaster = player(test, Vow.INK);
            Skills.learn(freshCaster, ModSkills.INK_GRASP);
            test.assertTrue(!Skills.activate(freshCaster, ModSkills.INK_GRASP, INPUT), "Second caster cannot chain an impulse");
            zombie.die(test.getLevel().damageSources().playerAttack(player));
            test.assertTrue(ModSkills.PREDATOR_TRAIL.timeLeft(player) == 100, "Hostile death triggers Predator’s Trail");
            troll.setPos(player.getX(), player.getY(), player.getZ() + 3);
            test.getLevel().addFreshEntity(troll);
            test.assertTrue(!Skills.activate(freshCaster, ModSkills.INK_GRASP, INPUT), "Troll is immune");
            troll.discard();
            player.setHealth(5);
            test.assertTrue(ModSkills.AGONY.timeLeft(player) == 0, "Exactly 25% does not trigger Agony");
            player.setHealth(4);
            test.assertTrue(ModSkills.AGONY.timeLeft(player) == 1200, "Crossing the threshold starts Agony's internal cooldown");
            near(test, player.magicDamage(test.getLevel().damageSources().fall(), 10), 4, "Fall damage reduced by 60%");
            test.assertTrue(CombatCooldowns.snapshot(player).books().stream().map(CombatCooldowns.Entry::id).toList()
                    .equals(List.of("ink_grasp")), "HUD includes only learned actives of this path");
        });
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void graceSoloAndOneTeammate(GameTestHelper test) {
        var solo = player(test, Vow.SOUL);
        var caster = player(test, Vow.SOUL);
        var aligned = player(test, Vow.INK);
        var nearer = player(test, Vow.SOUL);
        var stranger = player(test, Vow.SOUL);
        var scoreboard = test.getLevel().getScoreboard();
        var team = scoreboard.addPlayerTeam("grace_test");
        for (var member : List.of(caster, aligned, nearer)) scoreboard.addPlayerToTeam(member.getScoreboardName(), team);
        for (var recipient : List.of(aligned, nearer, stranger)) {
            recipient.setHealth(8);
            test.getLevel().addNewPlayer(recipient);
        }
        aligned.setPos(caster.getX() + .2, caster.getY(), caster.getZ() + 4);
        nearer.setPos(caster.getX() + 1.4, caster.getY(), caster.getZ() + 2.5);
        stranger.setPos(caster.getX(), caster.getY(), caster.getZ() + 2);
        try {
            lands(test, () -> {
                read(solo, ModItems.SKILL_BOOK_GRACE);
                test.assertTrue(!Skills.activate(solo, ModSkills.GRACE, INPUT), "No healing available at full health");
                near(test, InkPowers.get(solo).soul(), 60, "Failed heal keeps Soul");
                solo.setHealth(9);
                test.assertTrue(Skills.activate(solo, ModSkills.GRACE, INPUT), "Grace heals the caster alone");
                near(test, solo.getHealth(), 15, "Grace solo restores exactly 6 HP");
                near(test, InkPowers.get(solo).soul(), 40, "Grace costs exactly 20 Soul");
                var loaded = player(test, Vow.NONE);
                loaded.load(solo.saveWithoutId(new CompoundTag()));
                test.assertTrue(Skills.knows(loaded, ModSkills.GRACE) && Skills.remaining(loaded, ModSkills.GRACE) == 500,
                        "Learning and 25-second cooldown survive saving and loading");
                test.assertTrue(!Skills.activate(loaded, ModSkills.GRACE, INPUT), "Cooldown gates the reconnected player");

                read(caster, ModItems.SKILL_BOOK_GRACE);
                caster.setHealth(8);
                test.assertTrue(Skills.activate(caster, ModSkills.GRACE, INPUT), "Grace works with allies in its sector");
                near(test, caster.getHealth(), 14, "Grace still heals its caster");
                near(test, aligned.getHealth(), 14, "More aligned teammate gets exactly 6 HP");
                near(test, nearer.getHealth(), 8, "Closer teammate outside the best alignment gets no healing");
                near(test, stranger.getHealth(), 8, "An unrelated player in the center does not receive healing");
            });
        } finally {
            for (var recipient : List.of(aligned, nearer, stranger)) {
                test.getLevel().removePlayerImmediately(recipient, Entity.RemovalReason.DISCARDED);
            }
            scoreboard.removePlayerTeam(team);
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void soulBookDefenseAndBossImmunity(GameTestHelper test) {
        var player = player(test, Vow.SOUL);
        var boss = ModMobs.BERENGAR.create(test.getLevel());
        var enemy = test.spawn(EntityType.ZOMBIE, new BlockPos(0, 1, 2));
        lands(test, () -> {
            for (Item item : List.of(ModItems.SKILL_BOOK_TEMPERED_SPIRIT, ModItems.SKILL_BOOK_LAST_BASTION,
                    ModItems.SKILL_BOOK_CLEANSING, ModItems.SKILL_BOOK_REPULSION)) {
                test.assertTrue(read(player, item).isEmpty(), "Soul book is learned");
            }
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            near(test, player.getEffect(MobEffects.POISON).getDuration(), 75, "Repeated application shortens only the new instance");
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0), boss);
            near(test, player.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration(), 45, "Boss effect keeps its duration");
            player.addEffect(new MobEffectInstance(ModEffects.SOUL_LOSS, MobEffectInstance.INFINITE_DURATION, 0));
            test.assertTrue(Skills.activate(player, ModSkills.CLEANSING, INPUT), "Ordinary poison can be cleansed");
            test.assertTrue(!player.hasEffect(MobEffects.POISON) && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                    && player.hasEffect(ModEffects.SOUL_LOSS), "Cleansing preserves boss and story effects");
            near(test, InkPowers.get(player).soul(), 45, "Cleansing costs 15 Soul");

            boss.setPos(player.getX() + 2, player.getY(), player.getZ());
            test.getLevel().addFreshEntity(boss);
            test.assertTrue(Skills.activate(player, ModSkills.REPULSION, INPUT), "Repulsion finds the nearby zombie");
            test.assertTrue(enemy.getDeltaMovement().z > 0 && enemy.getHealth() == enemy.getMaxHealth()
                    && boss.getDeltaMovement().equals(Vec3.ZERO), "Repulsion only moves ordinary enemies and deals no damage");
            near(test, InkPowers.get(player).soul(), 33, "Repulsion costs 12 Soul");
            boss.discard();

            player.setHealth(4);
            var source = test.getLevel().damageSources().mobAttack(enemy);
            test.assertTrue(ModSkills.LAST_BASTION.timeLeft(player) == 1200, "Last Bastion triggers at the health threshold");
            near(test, player.magicDamage(source, 10), 8, "Last Bastion reduces damage without granting immunity");
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            near(test, player.magicDamage(source, 10), 8, "Last Bastion and Resistance do not stack");
        });
        test.succeed();
    }

    private static void lands(GameTestHelper test, Runnable body) {
        fixture = test.getLevel();
        try {
            body.run();
        } finally {
            fixture = null;
        }
    }

    private static TestPlayer player(GameTestHelper test, Vow vow) {
        var profile = new GameProfile(UUID.randomUUID(), "Skill" + UUID.randomUUID().toString().substring(0, 8));
        var player = new TestPlayer(test.getLevel(), profile);
        Vec3 at = Vec3.atBottomCenterOf(test.absolutePos(BlockPos.ZERO.above()));
        player.moveTo(at.x, at.y, at.z, 0, 0);
        player.setAttached(Vows.DATA, VowData.fresh().withVow(vow));
        player.setAttached(InkPowers.DATA, InkData.fresh().withInkBonus(15).withInk(30).withSoul(60).withInside(true));
        return player;
    }

    private static ItemStack read(TestPlayer player, Item item) {
        var book = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        item.use(player.level(), player, InteractionHand.MAIN_HAND);
        return book;
    }

    private static void near(GameTestHelper test, float value, float expected, String message) {
        test.assertTrue(Math.abs(value - expected) < .001f, message + " (" + value + " vs " + expected + ")");
    }

    private static final class TestPlayer extends ServerPlayer {
        TestPlayer(ServerLevel level, GameProfile profile) {
            super(level.getServer(), level, profile, ClientInformation.createDefault());
            connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND),
                    this, CommonListenerCookie.createInitial(profile, false));
        }

        float magicDamage(DamageSource source, float damage) {
            return getDamageAfterMagicAbsorb(source, damage);
        }
    }
}
