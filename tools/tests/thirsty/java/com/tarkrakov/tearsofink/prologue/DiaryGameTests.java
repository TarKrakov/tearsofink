package com.tarkrakov.tearsofink.prologue;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.impl.attachment.AttachmentTargetImpl;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

public final class DiaryGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void diaryAttachmentsSurviveSaveAndDeath(GameTestHelper test) throws IOException {
		var old = player(test);
		var other = player(test);
		var data = List.of("intro", DiaryEntries.COLLECTION_INVITATION, "draft_unknown");
		var read = List.of("intro#63", "closed#1", "draft_unknown#64");
		old.setAttached(DiaryEntries.DATA, data);
		old.setAttached(DiaryEntries.READ, read);
		other.setAttached(DiaryEntries.DATA, List.of("closed"));

		// Encode an old character with no diary_seen, then load it into a fresh entity.
		var loaded = player(test);
		loaded.load(roundTrip(old));
		test.assertTrue(DiaryEntries.migrateSeen(loaded).equals(List.of("intro")), "one old leaf becomes seen");
		test.assertTrue(!DiaryEntries.acknowledgeSeen(loaded, "closed"), "another player's entry is rejected");
		test.assertTrue(DiaryEntries.acknowledgeSeen(loaded, DiaryEntries.COLLECTION_INVITATION), "unlocked entry accepted");
		test.assertTrue(!DiaryEntries.acknowledgeSeen(loaded, DiaryEntries.COLLECTION_INVITATION), "duplicate is idempotent");
		test.assertTrue(other.getAttachedOrElse(DiaryEntries.SEEN, List.of()).isEmpty(), "other player unaffected");

		var seen = List.of("intro", DiaryEntries.COLLECTION_INVITATION);
		var reconnect = player(test);
		reconnect.load(roundTrip(loaded));
		test.assertTrue(DiaryEntries.migrateSeen(reconnect).equals(seen), "new marks survive NBT round trip");
		var respawn = player(test);
		AttachmentTargetImpl.transfer(reconnect, respawn, true);
		test.assertTrue(DiaryEntries.migrateSeen(respawn).equals(seen), "Fabric death copy keeps marks");
		test.assertTrue(respawn.getAttached(DiaryEntries.DATA).equals(data), "DATA stays intact");
		test.assertTrue(respawn.getAttached(DiaryEntries.READ).equals(read), "READ stays intact");
		test.succeed();
	}

	private static ServerPlayer player(GameTestHelper test) {
		var level = test.getLevel();
		String id = UUID.randomUUID().toString();
		return new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), id.substring(0, 12)),
				ClientInformation.createDefault());
	}

	private static CompoundTag roundTrip(ServerPlayer player) throws IOException {
		var bytes = new ByteArrayOutputStream();
		NbtIo.writeCompressed(player.saveWithoutId(new CompoundTag()), bytes);
		return NbtIo.readCompressed(new ByteArrayInputStream(bytes.toByteArray()), NbtAccounter.unlimitedHeap());
	}
}
