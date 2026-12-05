package com.tarkrakov.tearsofink.compat.yigd;

import com.b1n_ry.yigd.Yigd;
import com.b1n_ry.yigd.block.entity.GraveBlockEntity;
import com.b1n_ry.yigd.components.GraveComponent;
import com.b1n_ry.yigd.components.RespawnComponent;
import com.b1n_ry.yigd.config.YigdConfig;
import com.b1n_ry.yigd.data.DeathInfoManager;
import com.b1n_ry.yigd.data.GraveStatus;
import com.b1n_ry.yigd.events.GraveGenerationEvent;
import com.b1n_ry.yigd.util.GraveCompassHelper;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public final class SanctuaryGraves {
    private static final String MESSAGE = "message.tears-of-ink.pantheon.grave.";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final List<BlockPos> SLOTS = List.of(
            new BlockPos(-4, 81, 13), new BlockPos(-4, 81, 14), new BlockPos(-3, 81, 11),
            new BlockPos(-3, 81, 15), new BlockPos(5, 81, 10), new BlockPos(4, 81, 15));
    // Open floor near the entrance. Used for virtual records and configured ground drops.
    public static final BlockPos HUB = new BlockPos(0, 81, 10);

    private SanctuaryGraves() {}

    static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var recover = Commands.literal("recover_grave").executes(ctx -> claimVirtual(ctx.getSource(), null))
                    .then(Commands.argument("id", UuidArgument.uuid())
                            .executes(ctx -> claimVirtual(ctx.getSource(), UuidArgument.getUuid(ctx, "id"))));
            dispatcher.register(Commands.literal("pantheon").then(recover));
            var relocate = Commands.literal("relocate").then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(ctx -> relocate(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "pos"))));
            dispatcher.register(Commands.literal("tearsofink").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("pantheon").then(Commands.literal("grave").then(relocate))));
        });
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
            if (!(player instanceof ServerPlayer serverPlayer) || !PantheonTemple.isTemple(level)
                    || !SLOTS.contains(pos) || !(entity instanceof GraveBlockEntity grave)) return true;
            // Honor YIGD's break-to-claim setting without granting permission to break a block.
            if (serverPlayer.isAlive() && !serverPlayer.isSpectator()
                    && YigdConfig.getConfig().graveConfig.retrieveMethods.onBreak) {
                DeathInfoManager.INSTANCE.getGrave(grave.getGraveId()).filter(component ->
                        component.getStatus() == GraveStatus.UNCLAIMED && component.getPos().equals(pos)
                                && component.getWorld() == level).ifPresent(component ->
                        component.claim(serverPlayer, serverPlayer.serverLevel(), grave.getPreviousState(), pos,
                                serverPlayer.getMainHandItem()));
            }
            return false;
        });
    }

    public static Vec3 dropPosition(ServerLevel level, Vec3 original) {
        return PantheonTemple.isTemple(level) && PantheonTemple.ready(level) ? HUB.getCenter() : original;
    }

    public static void enqueue(GraveComponent grave, ServerPlayer player, ServerLevel level, RespawnComponent respawn) {
        // YIGD may intentionally generate an empty grave without making a backup for it.
        if (grave.isEmpty() && DeathInfoManager.INSTANCE.getGrave(grave.getGraveId()).isEmpty()) grave.backUp();
        Yigd.END_OF_TICK.add(() -> {
            if (DeathInfoManager.INSTANCE.getGrave(grave.getGraveId()).orElse(null) != grave
                    || grave.getStatus() != GraveStatus.UNCLAIMED) return;
            ((ManagedGrave) grave).tearsOfInk$markManaged();
            BlockPos placed = place(grave, level);
            move(grave, level, placed == null ? HUB : placed);
            respawn.setGraveGenerated(true);
            DeathInfoManager.INSTANCE.setDirty();
            player.sendSystemMessage(placed == null
                    ? Component.translatable(MESSAGE + "virtual", grave.getGraveId().toString())
                    : Component.translatable(MESSAGE + "placed", placed.toShortString()));
        });
    }

    private static BlockPos place(GraveComponent grave, ServerLevel level) {
        if (!PantheonTemple.ready(level)) return null;
        for (BlockPos pos : SLOTS) {
            BlockState original = level.getBlockState(pos);
            Direction facing = pos.getX() < 0 ? Direction.EAST : Direction.WEST;
            BlockPos approach = pos.relative(facing);
            if (!original.isAir() || level.getBlockEntity(pos) != null || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(approach).isAir()
                    || !level.getBlockState(approach.above()).isAir()
                    || !level.getBlockState(approach.below()).isFaceSturdy(level, approach.below(), Direction.UP)
                    || !GraveGenerationEvent.EVENT.invoker().canGenerateAt(level, pos, 2)) continue;
            BlockState state = Yigd.GRAVE_BLOCK.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            if (!YigdIntegration.write(level, pos, original, state, false, () -> level.setBlock(pos, state, FLAGS))) continue;
            if (level.getBlockEntity(pos) instanceof GraveBlockEntity entity) {
                entity.setPreviousState(original);
                entity.setComponent(grave);
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
                return pos;
            }
            // Registered grave blocks normally create their BlockEntity during setBlock.
            YigdIntegration.write(level, pos, state, original, false, () -> level.setBlock(pos, original, FLAGS));
            TearsOfInk.LOGGER.error("YIGD grave block at {} had no grave block entity", pos);
        }
        return null;
    }

    private static void move(GraveComponent grave, ServerLevel level, BlockPos pos) {
        if (grave.getWorld() == level && grave.getPos().equals(pos)) return;
        boolean indexed = grave.getStatus() == GraveStatus.UNCLAIMED && YigdConfig.getConfig().extraFeatures.graveCompass.pointToClosest
                != YigdConfig.ExtraFeatures.GraveCompassConfig.CompassGraveTarget.DISABLED;
        if (indexed) GraveCompassHelper.setClaimed(grave.getWorldRegistryKey(), grave.getPos());
        grave.setWorld(level);
        grave.setPos(pos);
        if (indexed) grave.getOwner().id().ifPresent(id -> GraveCompassHelper.addGravePosition(level.dimension(), pos, id));
    }

    public static <T> T restore(GraveComponent grave, BlockState replacement, Supplier<T> action) {
        ServerLevel level = grave.getWorld();
        BlockPos pos = grave.getPos();
        // All managed physical graves start on air. Refuse stale UUIDs and arbitrary previous states.
        if (level != null && PantheonTemple.isTemple(level) && SLOTS.contains(pos) && replacement.isAir()
                && level.getBlockEntity(pos) instanceof GraveBlockEntity entity && grave.getGraveId().equals(entity.getGraveId())) {
            return YigdIntegration.write(level, pos, level.getBlockState(pos), replacement, false, action);
        }
        return action.get();
    }

    private static int claimVirtual(CommandSourceStack source, UUID requested) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        if (!player.isAlive() || player.isSpectator() || !PantheonTemple.isTemple(level) || !PantheonTemple.ready(level)
                || !PantheonTemple.entrance().closerToCenterThan(player.position(), 5)
                || !level.getBlockState(HUB).isAir() || level.getBlockEntity(HUB) != null) {
            source.sendFailure(Component.translatable(MESSAGE + "near_entrance"));
            return 0;
        }
        var graves = DeathInfoManager.INSTANCE.getBackupData(new ResolvableProfile(player.getGameProfile()));
        for (GraveComponent grave : graves) {
            UUID id = grave.getGraveId();
            if (grave.getStatus() != GraveStatus.UNCLAIMED || !((ManagedGrave) grave).tearsOfInk$isManaged()
                    || !grave.getWorldRegistryKey().equals(level.dimension())
                    || !grave.getOwner().id().filter(player.getUUID()::equals).isPresent()
                    || requested != null && !requested.equals(id)) continue;
            // Chunk and SavedData can reach disk in either order. Always defer to a physical copy if present.
            if (SLOTS.stream().anyMatch(pos -> level.getBlockEntity(pos) instanceof GraveBlockEntity entity
                    && id.equals(entity.getGraveId()))) continue;
            move(grave, level, HUB);
            return grave.claim(player, level, null, HUB, player.getMainHandItem()).consumesAction() ? 1 : 0;
        }
        source.sendFailure(Component.translatable(MESSAGE + "none"));
        return 0;
    }

    private static int relocate(CommandSourceStack source, BlockPos pos) {
        ServerLevel level = source.getLevel();
        if (!PantheonTemple.isTemple(level) || SLOTS.contains(pos) || !level.hasChunkAt(pos)
                || !(level.getBlockEntity(pos) instanceof GraveBlockEntity entity) || entity.getGraveId() == null) {
            source.sendFailure(Component.translatable(MESSAGE + "legacy_missing"));
            return 0;
        }
        GraveComponent grave = DeathInfoManager.INSTANCE.getGrave(entity.getGraveId()).orElse(null);
        BlockState previous = entity.getPreviousState();
        if (grave == null || !pos.equals(grave.getPos()) || !level.dimension().equals(grave.getWorldRegistryKey())
                || previous == null || previous.hasBlockEntity()) {
            source.sendFailure(Component.translatable(MESSAGE + "legacy_unsafe"));
            return 0;
        }
        if (!YigdIntegration.write(level, pos, level.getBlockState(pos), previous, true,
                () -> level.setBlock(pos, previous, FLAGS))) return 0;
        // Flush the old location before the grave is advertised as available for virtual recovery.
        level.getChunkSource().save(true);
        if (grave.getStatus() == GraveStatus.UNCLAIMED) {
            ((ManagedGrave) grave).tearsOfInk$markManaged();
            move(grave, level, HUB);
            DeathInfoManager.INSTANCE.setDirty();
            grave.getOwner().id().map(level.getServer().getPlayerList()::getPlayer).ifPresent(player ->
                    player.sendSystemMessage(Component.translatable(MESSAGE + "virtual", grave.getGraveId().toString())));
        }
        source.sendSuccess(() -> Component.translatable(MESSAGE + "legacy_restored", grave.getGraveId().toString()), true);
        return 1;
    }
}
