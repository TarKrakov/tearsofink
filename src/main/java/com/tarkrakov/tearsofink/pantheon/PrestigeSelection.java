package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.prologue.PersonalSlots;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PrestigeSelection {
    private static final String TITLE = "title";
    private static final String EFFECT = "effect";
    private static final Map<UUID, Integer> LAST_REQUEST = new HashMap<>();

    private PrestigeSelection() {}

    public record Select(boolean effect, String id) implements CustomPacketPayload {
        public static final Type<Select> TYPE = new Type<>(TearsOfInk.id("prestige_select"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Select> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Select::effect, ByteBufCodecs.stringUtf8(48), Select::id, Select::new);

        @Override public Type<Select> type() { return TYPE; }
    }

    public record Active(int entity, UUID player, boolean personal, String title, String effect)
            implements CustomPacketPayload {
        public static final Type<Active> TYPE = new Type<>(TearsOfInk.id("prestige_active"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Active> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Active::entity, UUIDUtil.STREAM_CODEC, Active::player,
                ByteBufCodecs.BOOL, Active::personal, ByteBufCodecs.stringUtf8(48), Active::title,
                ByteBufCodecs.stringUtf8(48), Active::effect, Active::new);

        @Override public Type<Active> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Select.TYPE, Select.CODEC);
        PayloadTypeRegistry.playS2C().register(Active.TYPE, Active.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Select.TYPE, (message, context) -> select(context.player(), message));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> publish(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> LAST_REQUEST.remove(handler.player.getUUID())));
        ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> publish(after));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, before, after) -> publish(player));
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayer player && player != viewer) send(viewer, active(player, false));
        });
        EntityTrackingEvents.STOP_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayer player && player != viewer)
                send(viewer, new Active(player.getId(), player.getUUID(), false, "", ""));
        });
    }

    private static void select(ServerPlayer player, Select request) {
        if (player.server.getPlayerList().getPlayer(player.getUUID()) != player || !player.isAlive()
                || player.isSpectator() || PantheonCombat.observing(player) || !ModDimensions.hasLandsRules(player.level())
                || (!PersonalSlots.get(player, PersonalSlots.DIARY).is(ModItems.DIARY)
                    && !player.getInventory().contains(new ItemStack(ModItems.DIARY)))) return;
        int now = player.server.getTickCount();
        Integer last = LAST_REQUEST.get(player.getUUID());
        if (last != null && now - last < 5) return;
        LAST_REQUEST.put(player.getUUID(), now);
        var reward = PrestigeReward.find(request.id());
        if (!request.id().isEmpty() && (reward == null || !PantheonPrestige.opened(player, reward))) return;
        PantheonPrestige.select(player, request.effect() ? EFFECT : TITLE, request.id());
        publish(player);
    }

    static String effect(ServerPlayer player) {
        return PantheonPrestige.selected(player, EFFECT);
    }

    private static Active active(ServerPlayer player, boolean personal) {
        return new Active(player.getId(), player.getUUID(), personal,
                PantheonPrestige.selected(player, TITLE), effect(player));
    }

    private static void publish(ServerPlayer player) {
        send(player, active(player, true));
        var active = active(player, false);
        for (var viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) send(viewer, active);
        }
    }

    private static void send(ServerPlayer viewer, Active active) {
        if (ServerPlayNetworking.canSend(viewer, Active.TYPE)) ServerPlayNetworking.send(viewer, active);
    }
}
