package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.particle.ModParticles;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PrestigeCosmetics {
    public static final int RANGE = 24;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1f, .74f, .30f), .55f);
    private record Dash(int start, ResourceKey<Level> world) {}
    private static final Map<UUID, Dash> DASHES = new HashMap<>();
    private static final Map<UUID, Integer> LANDINGS = new HashMap<>();

    private PrestigeCosmetics() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(PrestigeCosmetics::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> {
            DASHES.remove(handler.player.getUUID());
            LANDINGS.remove(handler.player.getUUID());
        }));
    }

    /** Applies player and team privacy before emitting anything at the player's position. */
    public static boolean visibleTo(Player player, Player viewer) {
        if (!player.isAlive() || player.isSpectator() || player.isInvisible() || player.isShiftKeyDown()
                || player.level() != viewer.level() || !ModDimensions.hasLandsRules(player.level())
                || player.distanceToSqr(viewer) > RANGE * RANGE) return false;
        if (player == viewer) return true;
        var team = player.getTeam();
        if (team == null) return true;
        var viewerTeam = viewer.getTeam();
        return switch (team.getNameTagVisibility()) {
            case ALWAYS -> true;
            case NEVER -> false;
            case HIDE_FOR_OTHER_TEAMS -> viewerTeam == null || team.isAlliedTo(viewerTeam);
            case HIDE_FOR_OWN_TEAM -> viewerTeam == null || !team.isAlliedTo(viewerTeam);
        };
    }

    private static boolean eligible(ServerPlayer player, PrestigeReward reward) {
        return visibleTo(player, player) && !PantheonCombat.observing(player)
                && reward.id().equals(PrestigeSelection.effect(player));
    }

    public static void dash(ServerPlayer player) {
        if (!eligible(player, PrestigeReward.ORION)) return;
        int now = player.server.getTickCount();
        Dash earlier = DASHES.get(player.getUUID());
        if (earlier == null || now - earlier.start() >= 30)
            DASHES.put(player.getUUID(), new Dash(now, player.level().dimension()));
    }

    public static void land(ServerPlayer player) {
        if (!eligible(player, PrestigeReward.BERENGAR)) return;
        int now = player.server.getTickCount();
        Integer last = LANDINGS.get(player.getUUID());
        if (last != null && now - last < 24) return;
        LANDINGS.put(player.getUUID(), now);
        emit(player, ModParticles.INK_DRIP_FALL, player.position().add(0, .13, 0), 6, .28, .09, .025);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (var player : server.getPlayerList().getPlayers()) {
            Dash dash = DASHES.get(player.getUUID());
            int age = dash == null ? Integer.MAX_VALUE : now - dash.start();
            boolean trail = age <= 6 && age % 2 == 0 && dash.world().equals(player.level().dimension());
            boolean ambient = (now + player.getId()) % 64 == 0;
            if ((!trail && !ambient) || !eligible(player, PrestigeReward.ORION)) continue;
            if (trail) emit(player, GOLD, player.position().add(0, .6, 0), 2, .15, .12, .005);
            else emit(player, GOLD, player.position().add(0, .65, 0), 4, .27, .32, .008);
        }
    }

    private static void emit(ServerPlayer player, ParticleOptions particles, Vec3 at,
                             int count, double width, double height, double speed) {
        send(player, player, particles, at, count, width, height, speed);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player && visibleTo(player, viewer) && viewer.hasLineOfSight(player))
                send(player, viewer, particles, at, count, width, height, speed);
        }
    }

    private static void send(ServerPlayer player, ServerPlayer viewer, ParticleOptions particles, Vec3 at,
                             int count, double width, double height, double speed) {
        player.serverLevel().sendParticles(viewer, particles, false, at.x, at.y, at.z,
                count, width, height, width, speed);
    }
}
