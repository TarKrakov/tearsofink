package com.tarkrakov.tearsofink.client.fog;

import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodView;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;

public final class BlackwoodClarity {
    private static BlackwoodView view;
    private BlackwoodClarity() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(BlackwoodView.TYPE, (payload, context) -> context.client().execute(() -> view = payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> view = null);
    }

    public static float openness(ClientLevel level, double x, double z) {
        return view == null || !ModDimensions.isLands(level) ? 0f : view.openness(x, z);
    }

    public static float particles(ClientLevel level, double x, double z) {
        float density = 1f - openness(level, x, z);
        return density * density;
    }
}
