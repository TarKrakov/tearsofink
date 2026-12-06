package com.tarkrakov.tearsofink.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldInstallations;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldWorldPlan;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** Operator diagnostics of the ACTUAL saved-seed world field, never manual spawning. */
public final class BattlefieldWorldCommands {
    private BattlefieldWorldCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> literal() {
        return Commands.literal("field")
                .then(Commands.literal("locate").executes(ctx -> locateAll(ctx.getSource()))
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, BattlefieldWorldPlan.FIELD_COUNT))
                                .executes(ctx -> locate(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "number")))))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource(), 1))
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, BattlefieldWorldPlan.FIELD_COUNT))
                                .executes(ctx -> status(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "number")))))
                .then(Commands.literal("approach").executes(ctx -> approach(ctx.getSource(), 1))
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, BattlefieldWorldPlan.FIELD_COUNT))
                                .executes(ctx -> approach(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "number")))));
    }

    private static BattlefieldWorldPlan plan(CommandSourceStack source) {
        ServerLevel level = ModDimensions.lands(source.getServer());
        return level == null ? null : BattlefieldWorldPlan.of(InkLandsLayout.of(level));
    }

    private static BattlefieldWorldPlan.Field field(CommandSourceStack source, int number) {
        var plan = plan(source);
        return plan == null || number > plan.fields().size() ? null : plan.fields().get(number - 1);
    }

    private static int locateAll(CommandSourceStack source) {
        var plan = plan(source);
        if (plan == null) return locate(source, 1);
        source.sendSuccess(() -> Component.literal("Запланировано полей боя: " + plan.fields().size()
                + "/" + BattlefieldWorldPlan.FIELD_COUNT + "."), false);
        for (int i = 0; i < plan.fields().size(); i++) describe(source, plan.fields().get(i), i + 1);
        return plan.fields().size();
    }

    private static int locate(CommandSourceStack source, int number) {
        var field = field(source, number);
        if (field == null) {
            source.sendFailure(Component.literal("Поле №" + number
                    + " не запланировано: проверьте стену Чернолесья, сеть храмов и наличие безопасных мест."));
            return 0;
        }
        describe(source, field, number);
        return 1;
    }

    private static void describe(CommandSourceStack source, BattlefieldWorldPlan.Field field, int number) {
        source.sendSuccess(() -> Component.literal(
                "Древнее поле боя №" + number + ": X=" + field.x() + ", Z=" + field.z()
                + (field.road() < 0 ? ". Начало следов в лесу: X=" : ". Начало следов у магистрали: X=") + field.roadX() + ", Z=" + field.roadZ()
                + ". Эпизодов в плане: " + field.placements().size() + "."), false);
    }

    private static int status(CommandSourceStack source, int number) {
        ServerLevel level = ModDimensions.lands(source.getServer());
        var field = field(source, number);
        if (level == null || field == null) return locate(source, number);
        boolean loaded = level.getChunkSource().getChunkNow(field.x() >> 4, field.z() >> 4) != null;
        boolean generated = loaded && BattlefieldInstallations.fieldReady(level, field);
        int historical = 0, scattered = 0, projectiles = 0, fallen = 0, buriedPoles = 0;
        for (var slot : field.placements()) {
            if (slot.id() < 27) historical++;
            else if (slot.kind() == BattlefieldWorldPlan.Kind.RELIC) {
                if (slot.blade() >= 8) buriedPoles++;
                else if (slot.blade() >= 5) projectiles++;
                else scattered++;
            } else fallen++;
        }
        int historyPlaced = BattlefieldInstallations.placedCount(level, field,
                slot -> slot.id() < 27);
        int relicPlaced = BattlefieldInstallations.placedCount(level, field,
                slot -> slot.kind() == BattlefieldWorldPlan.Kind.RELIC && slot.blade() < 5);
        int projectilePlaced = BattlefieldInstallations.placedCount(level, field,
                slot -> slot.kind() == BattlefieldWorldPlan.Kind.RELIC
                        && slot.blade() >= 5 && slot.blade() <= 7);
        int buriedPolePlaced = BattlefieldInstallations.placedCount(level, field,
                slot -> slot.kind() == BattlefieldWorldPlan.Kind.RELIC && slot.blade() >= 8);
        int fallenPlaced = BattlefieldInstallations.placedCount(level, field,
                slot -> slot.id() >= 27 && slot.kind() == BattlefieldWorldPlan.Kind.SCENE);
        int pathsBuilt = BattlefieldInstallations.routeCount(level, field);
        int historicalTotal = historical, relicTotal = scattered, projectileTotal = projectiles,
                fallenTotal = fallen, buriedPoleTotal = buriedPoles;
        source.sendSuccess(() -> Component.literal("Поле №" + number + " " + field.x() + "," + field.z()
                + ": центральный чанк " + (loaded ? "загружен" : "не загружен")
                + "; доказательство генерации: " + (generated ? "найдено" : loaded ? "отсутствует" : "неизвестно")
                + "; сюжетные композиции: " + historyPlaced + "/" + historicalTotal
                + "; россыпи оружия: " + relicPlaced + "/" + relicTotal
                + "; болты/стрелы: " + projectilePlaced + "/" + projectileTotal
                + "; сценовые древки: " + fallenPlaced + "/" + fallenTotal
                + "; вкопанные древки: " + buriedPolePlaced + "/" + buriedPoleTotal
                + "; связующие переходы: " + pathsBuilt + "/" + BattlefieldInstallations.routeTotal()
                + ". Незавершённое догружается в безопасных чанках."), false);
        return 1;
    }

    private static int approach(CommandSourceStack source, int number)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        if (!ModDimensions.isLands(player.level())) {
            source.sendFailure(Component.literal("Сначала войдите в Чернильные Земли."));
            return 0;
        }
        var field = field(source, number);
        if (field == null) return locate(source, number);
        // Explicit OP teleport, never background-force-load on regular players.
        var ground = ModDimensions.onGround(player.serverLevel(), field.roadX(), field.roadZ());
        player.teleportTo(ground.x, ground.y, ground.z);
        source.sendSuccess(() -> Component.literal(
                "Вы у подхода к полю. Ищите следы, ведущие к древнему полю боя."), false);
        return 1;
    }
}
