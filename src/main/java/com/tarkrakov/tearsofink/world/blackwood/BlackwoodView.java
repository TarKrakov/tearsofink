package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The client needs only three coordinates, once per entry to the dimension. */
public record BlackwoodView(int centerX, int centerZ, int half) implements CustomPacketPayload {
    public static final Type<BlackwoodView> TYPE = new Type<>(TearsOfInk.id("blackwood_wall_view"));
    private static final StreamCodec<RegistryFriendlyByteBuf, BlackwoodView> CODEC = StreamCodec.of(
            (buf, view) -> { buf.writeInt(view.centerX); buf.writeInt(view.centerZ); buf.writeVarInt(view.half); },
            buf -> new BlackwoodView(buf.readInt(), buf.readInt(), buf.readVarInt()));

    static void init() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, before, after) -> {
            if (ModDimensions.isLands(after)) send(player);
        });
    }

    private static void send(ServerPlayer player) {
        if (!ModDimensions.isLands(player.serverLevel()) || !ServerPlayNetworking.canSend(player, TYPE)) return;
        var plan = BlackwoodWall.plan(player.serverLevel());
        ServerPlayNetworking.send(player, plan == null ? new BlackwoodView(0, 0, 0) : new BlackwoodView(plan.centerX(), plan.centerZ(), plan.half()));
    }

    public float openness(double x, double z) {
        if (half == 0) return 0;
        double d = Math.abs(Math.max(Math.abs(x - centerX), Math.abs(z - centerZ)) - (half - 11));
        // A clear foreground overlaps the sparse part of the 23–60 block canopy transition.
        float t = (float) Mth.clamp((64 - d) / 32, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override public Type<BlackwoodView> type() { return TYPE; }
}
