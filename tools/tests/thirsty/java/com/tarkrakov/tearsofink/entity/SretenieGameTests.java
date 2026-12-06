package com.tarkrakov.tearsofink.entity;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;

public final class SretenieGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void rosterMigrationAndSnapshot(GameTestHelper test) {
        var access = test.getLevel().registryAccess();
        var legacy = SreteniePopulation.load(new CompoundTag(), access);
        CompoundTag first = legacy.save(new CompoundTag(), access);
        ListTag roads = first.getList("Roads", Tag.TAG_COMPOUND);
        test.assertTrue(roads.size() == 5, "A world with no prior record should still have five road slots");

        UUID uuid = UUID.randomUUID();
        CompoundTag wounded = roads.getCompound(2);
        wounded.putDouble("Along", 1030.5);
        wounded.putDouble("Offset", -23);
        wounded.putInt("Direction", 1);
        wounded.putFloat("Health", 132);
        wounded.putLong("RespawnAt", 12650);
        wounded.putLong("PauseUntil", 40);
        wounded.putLong("AttackReady", 87);
        wounded.putBoolean("HadBody", true);
        wounded.putUUID("LastBody", uuid);
        CompoundTag duplicate = wounded.copy();
        duplicate.putFloat("Health", 1);
        roads.add(duplicate);
        var reloaded = SreteniePopulation.load(first, access);
        var saved = reloaded.save(new CompoundTag(), access).getList("Roads", Tag.TAG_COMPOUND);
        assertRoads(test, saved);
        CompoundTag after = saved.getCompound(2);
        test.assertTrue(after.getDouble("Along") == 1030.5 && after.getDouble("Offset") == -23
                && after.getInt("Direction") == 1 && after.getFloat("Health") == 132,
                "Preserve wounded identity and road progress");
        test.assertTrue(after.getLong("RespawnAt") == 12650 && after.getLong("PauseUntil") == 40
                && after.getLong("AttackReady") == 87, "Preserve independent server tick deadlines");
        test.assertTrue(!after.getBoolean("HadBody") && uuid.equals(after.getUUID("LastBody"))
                && reloaded.loaded(2) == null, "A saved physical UUID never reserves a new entity");
        test.assertTrue(SreteniePopulation.RESPAWN_TICKS == 12_000, "Ten minutes in server ticks");
        test.succeed();
    }

    private static void assertRoads(GameTestHelper test, ListTag roads) {
        test.assertTrue(roads.size() == 5, "A duplicate entry never increases the population");
        for (int id = 0; id < 5; id++) test.assertTrue(roads.getCompound(id).getInt("Road") == id,
                "Stable road ID " + id);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void giftReceiptSurvivesCapacityAndCannotIssueTwice(GameTestHelper test) {
        var level = test.getLevel();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "HowlingGiftTest"),
                ClientInformation.createDefault()) {
            @Override
            public void displayClientMessage(net.minecraft.network.chat.Component message, boolean actionbar) {}
        };
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        test.assertTrue(SretenieGifts.eligible(player, 0), "First visit is personal and independent of capacity");
        test.assertTrue(SretenieGifts.offer(player, 0), "A full inventory accepts a pending receipt");
        test.assertTrue(!SretenieGifts.offer(player, 0), "A pending receipt cannot be issued again");
        test.assertTrue(!player.getInventory().contains(new ItemStack(ModItems.SRETENIE_SHARDS.getFirst())),
                "Excess gift must never be ejected into the world");
        test.assertTrue(SretenieGifts.eligible(player, 1), "Another road still offers its own shard");

        long first = 580;
        var pending = new SretenieGifts.Claim(-1, false, false).award(first);
        test.assertTrue(!pending.eligible(Long.MAX_VALUE), "A pending receipt cannot recover after a timeout");
        var delivered = pending.delivered();
        test.assertTrue(!delivered.eligible(first + 71_999) && delivered.eligible(first + 72_000),
                "Recovery grace period uses server ticks");
        test.assertTrue(!delivered.award(first + 72_000).delivered().eligible(Long.MAX_VALUE),
                "An individual shard may only be recovered once");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void amuletNeedsEveryDistinctShard(GameTestHelper test) {
        var level = test.getLevel();
        var stack = new ArrayList<ItemStack>();
        ModItems.SRETENIE_SHARDS.reversed().forEach(item -> stack.add(new ItemStack(item)));
        stack.addAll(Collections.nCopies(4, ItemStack.EMPTY));
        var input = CraftingInput.of(3, 3, stack);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        test.assertTrue(recipe.isPresent() && recipe.get().id().equals(TearsOfInk.id("howling_amulet")),
                "All five fit the ordinary crafting recipe in any order");
        test.assertTrue(recipe.get().value().assemble(input, level.registryAccess()).is(ModItems.HOWLING_AMULET),
                "Assembly returns the registered amulet");
        stack.set(4, stack.getFirst().copy());
        test.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, stack), level)
                .filter(candidate -> candidate.id().equals(TearsOfInk.id("howling_amulet"))).isEmpty(),
                "A duplicate does not substitute for a missing road");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void expandedSmashAndScream(GameTestHelper test) {
        Vec3 forward = new Vec3(0, 0, 1);
        for (Vec3 near : new Vec3[]{new Vec3(0,0,-4), new Vec3(4,0,0), new Vec3(-4,0,0), new Vec3(0,0,4)})
            test.assertTrue(SretenieEntity.inSmash(near, forward), "Four-block impact in every direction");
        test.assertTrue(SretenieEntity.inSmash(new Vec3(0,0,8), forward), "Eight-block forward impact");
        test.assertTrue(SretenieEntity.inSmash(new Vec3(2,0,6), forward), "Wide forward impact");
        test.assertTrue(!SretenieEntity.inSmash(new Vec3(0,0,8.01), forward), "Forward limit");
        test.assertTrue(!SretenieEntity.inSmash(new Vec3(0,0,-4.01), forward), "Rear limit");
        test.assertTrue(!SretenieEntity.inSmash(new Vec3(4.01,0,0), forward), "Side limit");
        test.assertTrue(!SretenieEntity.inSmash(new Vec3(0,2.61,4), forward), "Vertical limit");
        test.assertTrue(SretenieEntity.inSmash(new Vec3(-8,0,0), new Vec3(-1,0,0)), "Impact rotates with attack yaw");
        test.assertTrue(SretenieEntity.SCREAM_DAMAGE == 5.0f, "Scream deals five base HP");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void strikeEnvelopeAndCueOrder(GameTestHelper test) {
        Vec3 forward = new Vec3(0, 0, 1);
        test.assertTrue(SretenieEntity.inStrike(new Vec3(1, 0, 4), forward, 4.7, .38), "Sweep catches forward target");
        test.assertTrue(!SretenieEntity.inStrike(new Vec3(0, 0, -4), forward, 4.7, .38), "Sweep cannot hit behind its arc");
        test.assertTrue(!SretenieEntity.inSmash(new Vec3(0, 3, 2), forward), "Smash is bounded vertically");
        test.assertTrue(!SretenieEntity.inStrike(new Vec3(0, 0, 9.1), forward, 9, .65), "Scream has finite reach");
        int encounter = SretenieClip.NOTICE.duration + SretenieClip.SIT_DOWN.duration + SretenieClip.SEATED_IDLE.duration
                + SretenieClip.OFFER.duration + SretenieClip.STAND_UP.duration;
        test.assertTrue(encounter == 375 && SretenieClip.OFFER.cue == 35, "Gift timing matches the 18.75-second scene");
        test.assertTrue(SretenieClip.HEAVY_SMASH.cue > SretenieClip.SWEEP_LEFT.cue, "Smash telegraph is longer than sweep");
        test.succeed();
    }
}
