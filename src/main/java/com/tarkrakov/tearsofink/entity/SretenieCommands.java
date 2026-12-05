package com.tarkrakov.tearsofink.entity;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class SretenieCommands {
    private SretenieCommands() {}

    static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("tearsofink").then(Commands.literal("sretenie")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("status").executes(context -> status(context.getSource())))
                        .then(Commands.literal("goto")
                                .then(Commands.argument("road", IntegerArgumentType.integer(0, InkLandsLayout.ROADS - 1))
                                        .executes(context -> visit(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "road")))))
                        .then(Commands.literal("rehearse").executes(context -> rehearse(context.getSource()))))));
    }

    private static int status(CommandSourceStack source) {
        ServerLevel level = ModDimensions.lands(source.getServer());
        if (level == null) return error(source, "sretenie.command.no_lands");
        var rows = SreteniePopulation.of(level).status(level);
        rows.forEach(row -> source.sendSuccess(() -> Component.literal(row), false));
        return rows.size();
    }

    private static int visit(CommandSourceStack source, int road) {
        ServerPlayer player = source.getPlayer();
        ServerLevel level = ModDimensions.lands(source.getServer());
        if (player == null || level == null) return error(source, "sretenie.command.no_lands");
        var mob = SreteniePopulation.of(level).loaded(road);
        if (mob == null) return error(source, "sretenie.command.not_loaded");
        Vec3 forward = Vec3.directionFromRotation(0, mob.getYRot());
        Vec3 point = mob.position().add(forward.scale(5.5));
        InkLandsLayout layout = InkLandsLayout.of(level);
        Vec3 safe = layout == null ? null : SretenieRoads.site(level, layout, point, true);
        if (safe == null) return error(source, "sretenie.command.no_site");
        player.teleportTo(level, safe.x, safe.y, safe.z, mob.getYRot() + 180, 0);
        return 1;
    }

    private static int rehearse(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || player.isSpectator()) return error(source, "sretenie.command.no_site");
        ServerLevel level = player.serverLevel();
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 at = player.position().add(forward.scale(5.4));
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout != null) {
            at = SretenieRoads.site(level, layout, at, true);
        } else if (!LoadedFaunaTerrain.free(level, null, SretenieRoads.box(at)) || !level.noCollision(SretenieRoads.box(at))) {
            at = null;
        }
        if (at == null || level.containsAnyLiquid(SretenieRoads.box(at)))
            return error(source, "sretenie.command.no_site");
        SretenieEntity mob = ModMobs.SRETENIE.create(level);
        if (mob == null) return 0;
        mob.moveTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        if (!level.addFreshEntity(mob)) return 0;
        mob.rehearse(player);
        return 1;
    }

    private static int error(CommandSourceStack source, String translation) {
        source.sendFailure(Component.translatable(translation));
        return 0;
    }
}
