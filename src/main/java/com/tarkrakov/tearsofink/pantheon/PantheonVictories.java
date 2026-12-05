package com.tarkrakov.tearsofink.pantheon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Compact personal history. It is committed in the same journal write as pending prizes. */
final class PantheonVictories {
    private record Key(UUID player, ResourceLocation trial) {}

    private final Map<Key, EnumMap<PantheonMode, UUID>> firstWins = new LinkedHashMap<>();

    boolean isEmpty() { return firstWins.isEmpty(); }
    void clear() { firstWins.clear(); }

    UUID firstWin(UUID player, ResourceLocation trial, PantheonMode mode) {
        var modes = firstWins.get(new Key(player, trial));
        return modes == null ? null : modes.get(mode);
    }

    boolean unlocked(UUID player, ResourceLocation trial, PantheonMode mode) {
        return mode.prerequisite() == null || firstWin(player, trial, mode.prerequisite()) != null;
    }

    void record(UUID player, ResourceLocation trial, PantheonMode mode, UUID session) {
        firstWins.computeIfAbsent(new Key(player, trial), ignored -> new EnumMap<>(PantheonMode.class))
                .putIfAbsent(mode, session);
    }

    ListTag encode() {
        var result = new ListTag();
        firstWins.forEach((key, modes) -> {
            var entry = new CompoundTag();
            entry.putUUID("Player", key.player());
            entry.putString("Trial", key.trial().toString());
            var wins = new CompoundTag();
            modes.forEach((mode, session) -> wins.putUUID(mode.id(), session));
            entry.put("FirstWins", wins);
            result.add(entry);
        });
        return result;
    }

    void decode(ListTag encoded) throws IOException {
        for (Tag tag : encoded) {
            var entry = (CompoundTag) tag;
            UUID player = entry.getUUID("Player");
            ResourceLocation trial = ResourceLocation.parse(entry.getString("Trial"));
            var wins = entry.getCompound("FirstWins");
            for (String id : wins.getAllKeys()) {
                PantheonMode mode = PantheonMode.byId(id);
                if (mode == null || !wins.hasUUID(id)) throw new IOException("Invalid Pantheon victory: " + id);
                record(player, trial, mode, wins.getUUID(id));
            }
        }
    }
}
