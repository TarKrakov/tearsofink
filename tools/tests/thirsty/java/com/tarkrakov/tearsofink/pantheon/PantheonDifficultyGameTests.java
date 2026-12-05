package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

public final class PantheonDifficultyGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void idsModifiersAndLegacyJournal(GameTestHelper test) throws IOException {
        String[] ids = {"normal", "bloodlust", "frenzy", "ascension_1", "ascension_2", "ascension_3"};
        int[][] percentages = {
                {100, 100, 100, 100, 100, 100, 100},
                {140, 100, 100, 100, 100, 100, 175},
                {100, 100, 85, 100, 100, 175, 100},
                {125, 110, 95, 125, 150, 125, 125},
                {150, 120, 90, 150, 200, 150, 150},
                {180, 130, 85, 175, 250, 175, 175}
        };
        var journalEntry = new CompoundTag();
        for (int version = 1; version <= 4; version++)
            test.assertTrue(PantheonCombatJournal.readMode(journalEntry, version) == PantheonMode.NORMAL, "Legacy entry");
        rejectsMode(test, journalEntry, 5);
        for (int i = 0; i < ids.length; i++) {
            var mode = PantheonMode.MENU_ORDER.get(i);
            journalEntry.putString("Mode", ids[i]);
            test.assertTrue(mode == PantheonMode.byId(ids[i]) && mode.id().equals(ids[i])
                    && mode == PantheonCombatJournal.readMode(journalEntry, 5), "Stable mode ID");
            int[] p = percentages[i];
            test.assertTrue(mode.healthPercent() == p[0] && mode.damagePercent() == p[1]
                    && mode.cooldownPercent() == p[2] && mode.resourcePercent() == p[3]
                    && mode.pigmentPercent() == p[4] && mode.inkPercent() == p[5] && mode.bloodPercent() == p[6],
                    "Configured multipliers");
            test.assertTrue(Math.abs(mode.attackDamage(17f) - 17f * p[1] / 100) < .0001f, "One damage multiplier");
            test.assertTrue(mode.techniqueCooldown(100, 20) == p[2], "Scaled named cooldown");
            test.assertTrue(mode.techniqueCooldown(42, 42) == 42, "An excluded cooldown keeps its duration");
            test.assertTrue(mode.techniqueCooldown(10, 9) >= 9, "Individual floor");
        }
        journalEntry.putString("Mode", "unregistered");
        rejectsMode(test, journalEntry, 4);
        rejectsMode(test, journalEntry, 5);
        journalEntry.putInt("Mode", 1);
        rejectsMode(test, journalEntry, 5);
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void recoverIndependentHistoryAndPlayerBackup(GameTestHelper test) throws IOException {
        var orion = TearsOfInk.id("orion_trial");
        var berengar = TearsOfInk.id("berengar_trial");
        UUID player = UUID.randomUUID(), ally = UUID.randomUUID(), first = UUID.randomUUID(), other = UUID.randomUUID();
        var original = new PantheonVictories();
        original.record(player, orion, PantheonMode.NORMAL, first);
        original.record(player, orion, PantheonMode.ASCENSION_1, other);
        original.record(ally, berengar, PantheonMode.ASCENSION_3, first);
        var dir = Files.createTempDirectory("pantheon-history-test");
        var file = dir.resolve("victories.dat");
        try {
            PantheonCombatJournal.writeHistory(file, original);
            var recovered = new PantheonVictories();
            // The session file may be absent or predate the latest clear.
            recovered.record(player, orion, PantheonMode.NORMAL, first);
            test.assertTrue(recovered.merge(PantheonCombatJournal.readHistory(file))
                    && recovered.unlocked(player, orion, PantheonMode.ASCENSION_2), "Independent history restores exact unlock");
            test.assertTrue(!recovered.merge(PantheonCombatJournal.readHistory(file)), "Replay is idempotent");
            var personal = new PantheonVictories();
            test.assertTrue(personal.mergePlayer(player, original.encodePlayer(player))
                    && personal.unlocked(player, orion, PantheonMode.ASCENSION_2)
                    && personal.firstWin(ally, berengar, PantheonMode.ASCENSION_3) == null,
                    "Personal backup restores only its owner");
            test.assertTrue(!personal.unlocked(player, orion, PantheonMode.ASCENSION_3), "No inferred victories");
            try {
                personal.mergePlayer(player, original.encode());
                test.fail("Reject foreign player backup");
            } catch (IOException expected) {
                test.assertTrue(personal.firstWin(ally, berengar, PantheonMode.ASCENSION_3) == null,
                        "Rejected backup does not mutate history");
            }
            personal.record(player, orion, PantheonMode.ASCENSION_3, first);
            var stale = new PantheonVictories();
            stale.record(player, orion, PantheonMode.ASCENSION_3, other);
            test.assertTrue(!personal.merge(stale)
                    && first.equals(personal.firstWin(player, orion, PantheonMode.ASCENSION_3)),
                    "Backup cannot replace existing trophy identity");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void legendMemoryLegacyAndReusableDrops(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        for (var reward : PrestigeReward.ALL) {
            var item = LegendMemories.item(reward);
            var block = ((net.minecraft.world.item.BlockItem) item).getBlock();
            var legacy = block.defaultBlockState();
            test.assertTrue(!legacy.getValue(LegendMemories.REUSABLE), "Old saved anchor defaults to recoverable");
            var modern = legacy.setValue(LegendMemories.REUSABLE, true);
            var oldDrops = net.minecraft.world.level.block.Block.getDrops(legacy, level, pos, null);
            test.assertTrue(oldDrops.size() == 1 && oldDrops.getFirst().is(item)
                    && oldDrops.getFirst().getCount() == 1, "Previously consumed memory remains recoverable");
            test.assertTrue(net.minecraft.world.level.block.Block.getDrops(modern, level, pos, null).isEmpty(),
                    "Unlimited new projections cannot duplicate the reward item");
        }
        test.succeed();
    }

    private static void rejectsMode(GameTestHelper test, CompoundTag entry, int version) {
        try {
            PantheonCombatJournal.readMode(entry, version);
            test.fail("An explicitly invalid mode must fail closed");
        } catch (IOException expected) {
            test.assertTrue(expected.getMessage().contains("Pantheon mode"), "Recovery diagnosis");
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void personalEntitlementsRoundTrip(GameTestHelper test) throws IOException {
        var orion = TearsOfInk.id("orion_trial");
        var azatoth = TearsOfInk.id("azatoth_trial");
        UUID player = UUID.randomUUID(), ally = UUID.randomUUID(), first = UUID.randomUUID(), repeat = UUID.randomUUID();
        var victories = new PantheonVictories();
        test.assertTrue(victories.unlocked(player, orion, PantheonMode.NORMAL), "Normal available at entry");
        test.assertTrue(victories.unlocked(player, orion, PantheonMode.BLOODLUST), "Bloodlust available at entry");
        test.assertTrue(victories.unlocked(player, orion, PantheonMode.FRENZY), "Frenzy available at entry");
        victories.record(player, orion, PantheonMode.ASCENSION_2, first);
        test.assertTrue(victories.unlocked(player, orion, PantheonMode.ASCENSION_3), "Co-op clear unlocks next tier");
        test.assertTrue(!victories.unlocked(player, orion, PantheonMode.ASCENSION_1)
                && !victories.unlocked(player, orion, PantheonMode.ASCENSION_2), "No inferred lower-tier wins");
        test.assertTrue(!victories.unlocked(ally, orion, PantheonMode.ASCENSION_3)
                && !victories.unlocked(player, azatoth, PantheonMode.ASCENSION_3), "Separate participants and bosses");
        victories.record(player, orion, PantheonMode.ASCENSION_3, first);
        victories.record(player, orion, PantheonMode.ASCENSION_3, first);
        victories.record(player, orion, PantheonMode.ASCENSION_3, repeat);
        victories.record(ally, orion, PantheonMode.NORMAL, first);
        var snapshot = new CompoundTag();
        snapshot.put("Victories", victories.encode());
        var dir = Files.createTempDirectory("pantheon-victory-test");
        var path = dir.resolve("journal.dat");
        try {
            PantheonCombatJournal.write(path, snapshot);
            var recovered = new PantheonVictories();
            recovered.decode(NbtIo.read(path).getList("Victories", Tag.TAG_COMPOUND));
            test.assertTrue(first.equals(recovered.firstWin(player, orion, PantheonMode.ASCENSION_3)), "Stable trophy key");
            test.assertTrue(recovered.unlocked(ally, orion, PantheonMode.ASCENSION_1), "Saved personal unlock");
            test.assertTrue(recovered.firstWin(ally, orion, PantheonMode.ASCENSION_3) == null, "Separate ally entitlement");
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(dir);
        }
        test.succeed();
    }
}
