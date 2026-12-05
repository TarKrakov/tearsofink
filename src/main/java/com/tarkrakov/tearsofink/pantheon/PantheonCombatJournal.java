package com.tarkrakov.tearsofink.pantheon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/** Records session ownership independently of the existing scene journal. */
final class PantheonCombatJournal {
    private PantheonCombatJournal() {}

    static PantheonMode readMode(CompoundTag tag, int version) throws IOException {
        if (!tag.contains("Mode") && version < 5) return PantheonMode.NORMAL;
        PantheonMode mode = PantheonMode.byId(tag.getString("Mode"));
        if (mode == null) throw new IOException("Unknown or missing Pantheon mode: " + tag.get("Mode"));
        return mode;
    }

    static CompoundTag read(MinecraftServer server) throws IOException {
        return NbtIo.read(path(server));
    }

    static void save(MinecraftServer server, CompoundTag data) throws IOException {
        write(path(server), data);
    }

    static void write(Path file, CompoundTag data) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "pantheon-combat-", ".tmp");
        try {
            NbtIo.write(data, temp);
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** The append-only first-win history has no arena or pending-reward state. */
    static PantheonVictories readHistory(MinecraftServer server) throws IOException {
        return readHistory(historyPath(server));
    }

    static PantheonVictories readHistory(Path file) throws IOException {
        var history = new PantheonVictories();
        CompoundTag data = NbtIo.read(file);
        if (data == null) return history;
        if (data.getInt("Version") != 1 || !data.contains("Victories", net.minecraft.nbt.Tag.TAG_LIST))
            throw new IOException("Invalid Pantheon victory history");
        history.decode(data.getList("Victories", net.minecraft.nbt.Tag.TAG_COMPOUND));
        return history;
    }

    static void saveHistory(MinecraftServer server, PantheonVictories victories) throws IOException {
        writeHistory(historyPath(server), victories);
    }

    static void writeHistory(Path file, PantheonVictories victories) throws IOException {
        var data = new CompoundTag();
        data.putInt("Version", 1);
        data.put("Victories", victories.encode());
        write(file, data);
    }

    private static Path historyPath(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data/tearsofink_pantheon_victories_v1.dat");
    }

    static void clear(MinecraftServer server) throws IOException {
        Files.deleteIfExists(path(server));
    }

    private static Path path(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data/tearsofink_pantheon_combat_v1.dat");
    }
}
