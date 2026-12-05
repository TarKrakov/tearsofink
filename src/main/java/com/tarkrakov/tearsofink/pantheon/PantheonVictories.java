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

    ListTag encode() { return encodePlayer(null); }

    ListTag encodePlayer(UUID player) {
        var result = new ListTag();
        firstWins.forEach((key, modes) -> {
            if (player != null && !player.equals(key.player())) return;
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

    /** Existing canonical IDs win; backups can add only missing, explicitly recorded victories. */
    boolean merge(PantheonVictories backup) {
        boolean changed = false;
        for (var entry : backup.firstWins.entrySet()) {
            var key = entry.getKey();
            for (var win : entry.getValue().entrySet()) {
                if (firstWin(key.player(), key.trial(), win.getKey()) == null) {
                    record(key.player(), key.trial(), win.getKey(), win.getValue());
                    changed = true;
                }
            }
        }
        return changed;
    }

    boolean mergePlayer(UUID player, ListTag encoded) throws IOException {
        var backup = new PantheonVictories();
        backup.decode(encoded);
        for (var key : backup.firstWins.keySet())
            if (!player.equals(key.player())) throw new IOException("Foreign owner in Pantheon victory backup");
        return merge(backup);
    }

    void decode(ListTag encoded) throws IOException {
        for (Tag tag : encoded) {
            var entry = (CompoundTag) tag;
            UUID player = entry.getUUID("Player");
            ResourceLocation trial = ResourceLocation.parse(entry.getString("Trial"));
            if (!entry.contains("FirstWins", Tag.TAG_COMPOUND))
                throw new IOException("Missing Pantheon victory modes");
            var wins = entry.getCompound("FirstWins");
            for (String id : wins.getAllKeys()) {
                PantheonMode mode = PantheonMode.byId(id);
                if (mode == null || !wins.hasUUID(id)) throw new IOException("Invalid Pantheon victory: " + id);
                record(player, trial, mode, wins.getUUID(id));
            }
        }
    }
}
