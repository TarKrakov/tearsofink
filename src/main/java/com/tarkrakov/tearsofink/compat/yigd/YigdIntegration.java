package com.tarkrakov.tearsofink.compat.yigd;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** Entry point and protection check that can load without YIGD on the classpath. */
public final class YigdIntegration {
    private static final String SUPPORTED_VERSION = "2.4.18";
    private static final ThreadLocal<Write> WRITE = new ThreadLocal<>();

    private record Write(ServerLevel level, BlockPos pos, BlockState before, BlockState after, boolean relocating) {}

    private YigdIntegration() {}

    public static boolean supported() {
        return FabricLoader.getInstance().getModContainer("yigd")
                .map(mod -> SUPPORTED_VERSION.equals(mod.getMetadata().getVersion().getFriendlyString()))
                .orElse(false);
    }

    public static void init() {
        if (supported()) {
            SanctuaryGraves.init();
        } else if (FabricLoader.getInstance().isModLoaded("yigd")) {
            TearsOfInk.LOGGER.warn("Sanctuary grave integration requires YIGD Fabric {}", SUPPORTED_VERSION);
        }
    }

    public static void registerTravelRespawn(ServerPlayerEvents.AfterRespawn callback) {
        var event = ServerPlayerEvents.AFTER_RESPAWN;
        if (supported()) {
            // YIGD writes the full inventory (including empty slots) in the default phase.
            var phase = TearsOfInk.id("restore_travel_items");
            event.addPhaseOrdering(Event.DEFAULT_PHASE, phase);
            event.register(phase, callback);
        } else {
            event.register(callback);
        }
    }

    public static boolean allowsWrite(Level level, BlockPos pos, BlockState state) {
        Write write = WRITE.get();
        return write != null && level == write.level() && pos.equals(write.pos()) && state.equals(write.after())
                && level.getBlockState(pos).equals(write.before());
    }

    public static boolean relocating(Level level, BlockPos pos) {
        Write write = WRITE.get();
        return write != null && write.relocating() && level == write.level() && pos.equals(write.pos());
    }

    static <T> T write(ServerLevel level, BlockPos pos, BlockState before, BlockState after, boolean relocating,
                       Supplier<T> action) {
        Write previous = WRITE.get();
        WRITE.set(new Write(level, pos, before, after, relocating));
        try {
            return action.get();
        } finally {
            if (previous == null) WRITE.remove();
            else WRITE.set(previous);
        }
    }
}
