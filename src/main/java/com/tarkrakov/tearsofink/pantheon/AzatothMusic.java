package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Sends the current score only to the players fighting or witnessing their own finale. */
public final class AzatothMusic {
    public enum Stage { OFF, FIRST, AIR, SECOND, FINALE }

    private static final Sync STOP = new Sync(new UUID(0, 0), Stage.OFF);
    private static final Map<UUID, Sync> SENT = new HashMap<>();

    private AzatothMusic() {}

    public record Sync(UUID fight, Stage stage) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(TearsOfInk.id("azatoth_music"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of(
                (buf, message) -> {
                    buf.writeUUID(message.fight());
                    buf.writeEnum(message.stage());
                },
                buf -> new Sync(buf.readUUID(), buf.readEnum(Stage.class)));

        @Override public Type<Sync> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Sync.TYPE, Sync.CODEC);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SENT.clear());
    }

    static void sync(MinecraftServer server, UUID fight, Stage stage, List<ServerPlayer> fighters) {
        Sync score = fight == null || stage == Stage.OFF ? STOP : new Sync(fight, stage);
        Set<ServerPlayer> participants = Set.copyOf(fighters);
        Set<UUID> connected = new HashSet<>();
        boolean heartbeat = server.getTickCount() % 20 == 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if (!ServerPlayNetworking.canSend(player, Sync.TYPE)) continue;
            connected.add(id);
            if (score != STOP && participants.contains(player)) {
                if (!score.equals(SENT.get(id)) || heartbeat) {
                    ServerPlayNetworking.send(player, score);
                    SENT.put(id, score);
                }
            } else if (SENT.remove(id) != null) {
                ServerPlayNetworking.send(player, STOP);
            }
        }
        SENT.keySet().retainAll(connected);
    }
}
