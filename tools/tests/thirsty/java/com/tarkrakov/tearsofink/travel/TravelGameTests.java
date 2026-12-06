package com.tarkrakov.tearsofink.travel;

import com.mojang.authlib.GameProfile;
import com.tarkrakov.tearsofink.item.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.impl.attachment.AttachmentTargetImpl;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

public final class TravelGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void protectedItemsSurviveSaveBeforeRespawn(GameTestHelper test) {
		var profile = new GameProfile(UUID.randomUUID(), "travel_test");
		var original = player(test, profile);
		var diary = new ItemStack(ModItems.DIARY);
		diary.set(DataComponents.CUSTOM_NAME, Component.literal("Saved diary"));
		var mirror = new ItemStack(ModItems.DIM_MIRROR);
		mirror.set(DataComponents.CUSTOM_NAME, Component.literal("Saved mirror"));
		original.getInventory().setItem(0, diary);
		original.getInventory().setItem(1, mirror);
		original.getInventory().setItem(2, new ItemStack(Items.STONE));

		ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(original, original.damageSources().generic(), 20);
		test.assertTrue(original.getInventory().getItem(0).isEmpty()
				&& original.getInventory().getItem(1).isEmpty(), "protected items are removed before death drops");
		test.assertTrue(original.getInventory().getItem(2).is(Items.STONE), "ordinary items are left for death drops");

		var loaded = player(test, profile);
		loaded.load(original.saveWithoutId(new CompoundTag()));
		var respawned = player(test, profile);
		AttachmentTargetImpl.transfer(loaded, respawned, true);
		Travel.restoreKeptItems(respawned);
		test.assertTrue(ItemStack.matches(respawned.getInventory().getItem(0), diary), "saved diary keeps its components");
		test.assertTrue(ItemStack.matches(respawned.getInventory().getItem(1), mirror), "saved mirror keeps its components");

		var reloaded = player(test, profile);
		reloaded.load(respawned.saveWithoutId(new CompoundTag()));
		Travel.restoreKeptItems(reloaded);
		test.assertTrue(reloaded.getInventory().countItem(ModItems.DIARY) == 1
				&& reloaded.getInventory().countItem(ModItems.DIM_MIRROR) == 1, "delivery is consumed in the next save");

		var legacy = player(test, new GameProfile(UUID.randomUUID(), "legacy_travel"));
		Travel.set(legacy, Travel.get(legacy).withKeepMirror(1));
		Travel.restoreKeptItems(legacy);
		Travel.restoreKeptItems(legacy);
		test.assertTrue(legacy.getInventory().countItem(ModItems.DIM_MIRROR) == 1
				&& Travel.get(legacy).keepMirror() == 0, "legacy pending mirrors are still delivered once");
		test.succeed();
	}

	private static ServerPlayer player(GameTestHelper test, GameProfile profile) {
		var level = test.getLevel();
		return new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
	}
}
