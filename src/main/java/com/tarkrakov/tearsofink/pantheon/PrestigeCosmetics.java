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
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1f, .86f, .36f), .95f);
    private static final DustParticleOptions INK = new DustParticleOptions(new Vector3f(.56f, .30f, .90f), .95f);
    private static final DustParticleOptions SIGIL = new DustParticleOptions(new Vector3f(.81f, .67f, 1f), .80f);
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
        emit(player, ModParticles.INK_DRIP_FALL, player.position().add(0, .13, 0), 18, .38, .12, .025);
        emit(player, INK, player.position().add(0, .25, 0), 9, .45, .16, .025);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (var player : server.getPlayerList().getPlayers()) {
            Dash dash = DASHES.get(player.getUUID());
            int age = dash == null ? Integer.MAX_VALUE : now - dash.start();
            boolean trail = age <= 6 && age % 2 == 0 && dash.world().equals(player.level().dimension());
            boolean ambient = (now + player.getId()) % 4 == 0;
            if (eligible(player, PrestigeReward.ORION)) {
                if (trail) emit(player, GOLD, player.position().add(0, .65, 0), 6, .22, .22, .008);
                if (ambient) emit(player, GOLD, player.position().add(0, .95, 0), 4, .45, .48, .012);
            } else if (ambient && eligible(player, PrestigeReward.BERENGAR)) {
                // A visible ink haze at rest as well as the original landing splash.
                emit(player, INK, player.position().add(0, .72, 0), 4, .44, .36, .012);
                if ((now + player.getId()) % 8 == 0)
                    emit(player, ModParticles.INK_DRIP_FALL, player.position().add(0, .75, 0), 3, .40, .28, .01);
            } else if (ambient && eligible(player, PrestigeReward.AZATOTH)) {
                // Dust makes the selected effect visible even to its owner in first person.
                emit(player, SIGIL, player.position().add(0, 1.05, 0), 3, .46, .40, .008);
            }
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
