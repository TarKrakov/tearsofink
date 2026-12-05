package com.tarkrakov.tearsofink.client.pantheon;

import com.tarkrakov.tearsofink.pantheon.PrestigeReward;
import com.tarkrakov.tearsofink.pantheon.PrestigeSelection;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public final class PrestigeClient {
    private static final Map<Integer, PrestigeSelection.Active> TRACKED = new HashMap<>();
    private static String title = "";
    private static String effect = "";

    private PrestigeClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(PrestigeSelection.Active.TYPE, (active, context) -> {
            if (active.personal()) {
                title = active.title();
                effect = active.effect();
            }
            if (active.title().isEmpty() && active.effect().isEmpty()) TRACKED.remove(active.entity());
            else TRACKED.put(active.entity(), active);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            TRACKED.clear();
            title = "";
            effect = "";
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) ->
                TRACKED.remove(entity.getId()));
    }

    public static String selected(boolean cosmetic) {
        return cosmetic ? effect : title;
    }

    public static void select(boolean cosmetic, String id) {
        if (ClientPlayNetworking.canSend(PrestigeSelection.Select.TYPE))
            ClientPlayNetworking.send(new PrestigeSelection.Select(cosmetic, id));
    }

    public static PrestigeReward active(Player player, boolean cosmetic) {
        var active = TRACKED.get(player.getId());
        return active == null || !active.player().equals(player.getUUID()) ? null
                : PrestigeReward.find(cosmetic ? active.effect() : active.title());
    }
}
