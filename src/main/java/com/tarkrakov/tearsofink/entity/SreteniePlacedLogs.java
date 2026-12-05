package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.world.ModDimensions;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Records player-placed breakable stock, including placements adjacent to naturally grown trees. */
public final class SreteniePlacedLogs extends SavedData {
    private static final Factory<SreteniePlacedLogs> FACTORY =
            new Factory<>(SreteniePlacedLogs::new, SreteniePlacedLogs::load, null);
    private final LongOpenHashSet placed = new LongOpenHashSet();

    private SreteniePlacedLogs() {}

    private static SreteniePlacedLogs of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "toi_sretenie_placed_logs");
    }

    static void init() {
        PlayerBlockBreakEvents.AFTER.register((world, player, at, before, blockEntity) -> {
            if (world instanceof ServerLevel level && ModDimensions.isLands(level) && SretenieTrees.isRegionalLog(before)) {
                var data = of(level);
                if (data.placed.remove(at.asLong())) data.setDirty();
            }
        });
    }

    public static void placed(ServerLevel level, BlockPos pos, BlockState state) {
        if (!ModDimensions.isLands(level) || !SretenieTrees.isRegionalLog(state)) return;
        var data = of(level);
        if (data.placed.add(pos.asLong())) data.setDirty();
    }

    static boolean contains(ServerLevel level, BlockPos pos) { return of(level).placed.contains(pos.asLong()); }

    private static SreteniePlacedLogs load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new SreteniePlacedLogs();
        for (long pos : tag.getLongArray("Placed")) data.placed.add(pos);
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Placed", placed.toLongArray());
        return tag;
    }
}
