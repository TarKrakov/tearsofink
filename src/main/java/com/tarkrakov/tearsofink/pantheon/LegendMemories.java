package com.tarkrakov.tearsofink.pantheon;

import com.mojang.serialization.MapCodec;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.entity.patrol.BarricadeGates;
import com.tarkrakov.tearsofink.world.sanctuary.Sanctuary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.ChatFormatting;
import java.util.List;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.LinkedHashMap;
import java.util.Map;

public final class LegendMemories {
    private static final Map<PrestigeReward, Anchor> BLOCKS = new LinkedHashMap<>();
    private static final Map<PrestigeReward, Item> ITEMS = new LinkedHashMap<>();
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    // Missing property in old saves resolves to false, so previously consumed items remain recoverable.
    public static final BooleanProperty REUSABLE = BooleanProperty.create("reusable");
    private static BlockEntityType<Memory> type;

    private LegendMemories() {}

    public static void register() {
        for (var reward : PrestigeReward.ALL) {
            if (!ENVELOPES.containsKey(reward)) continue;
            var id = TearsOfInk.id(reward.id() + "_legend_memory");
            var block = Registry.register(BuiltInRegistries.BLOCK, id, new Anchor(reward,
                    BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.METAL)
                            .strength(.6f).noCollission().noOcclusion()));
            BLOCKS.put(reward, block);
            ITEMS.put(reward, Registry.register(BuiltInRegistries.ITEM, id,
                    new MemoryItem(block, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC))));
        }
        type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TearsOfInk.id("legend_memory"),
                BlockEntityType.Builder.of(Memory::new, BLOCKS.values().toArray(Block[]::new)).build(null));
    }

    public static BlockEntityType<Memory> type() { return type; }
    public static Item item(PrestigeReward reward) { return ITEMS.get(reward); }

    // Measured from the transformed cubes of the three fixed poses (Azatoth without staff).
    // The local model faces north. The margins cover the anchor and keep the projection clear.
    private static final Map<PrestigeReward, AABB> ENVELOPES = Map.of(
            PrestigeReward.ORION, new AABB(-1.25, 0, -1.85, 1.25, 5.45, .8),
            PrestigeReward.BERENGAR, new AABB(-2.05, 0, -1.85, 2.05, 6.05, 1.4),
            PrestigeReward.AZATOTH, new AABB(-1.85, 0, -2.25, 1.75, 5.85, 1.15));

    private static AABB bounds(PrestigeReward reward, BlockPos pos, Direction facing) {
        AABB box = ENVELOPES.get(reward);
        AABB oriented = switch (facing) {
            case SOUTH -> new AABB(-box.maxX, 0, -box.maxZ, -box.minX, box.maxY, -box.minZ);
            case WEST -> new AABB(box.minZ, 0, -box.maxX, box.maxZ, box.maxY, -box.minX);
            case EAST -> new AABB(-box.maxZ, 0, box.minX, -box.minZ, box.maxY, box.maxX);
            default -> box;
        };
        return oriented.move(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
    }

    public static final class Memory extends BlockEntity {
        private Memory(BlockPos pos, BlockState state) { super(type, pos, state); }

        public PrestigeReward reward() { return ((Anchor) getBlockState().getBlock()).reward; }
        public Direction facing() { return getBlockState().getValue(FACING); }
        public AABB bounds() { return LegendMemories.bounds(reward(), getBlockPos(), facing()); }
    }

    private static final class Anchor extends BaseEntityBlock {
        private static final VoxelShape OUTLINE = Block.box(2, 0, 2, 14, 3, 14);
        private final PrestigeReward reward;

        private Anchor(PrestigeReward reward, Properties properties) {
            super(properties);
            this.reward = reward;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(REUSABLE, false));
        }

        /** Each variant is registered explicitly, so its runtime codec keeps that variant. */
        @Override protected MapCodec<Anchor> codec() {
            return simpleCodec(props -> new Anchor(reward, props));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, REUSABLE);
        }

        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Memory(pos, state); }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return OUTLINE;
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(REUSABLE, true);
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return rotate(state, mirror.getRotation(state.getValue(FACING)));
        }
    }

    private static final class MemoryItem extends BlockItem {
        private final PrestigeReward reward;

        private MemoryItem(Anchor block, Properties properties) {
            super(block, properties);
            reward = block.reward;
        }

        // The large projection volume is validated by the server, not predicted by the client.
        // In particular, never show a temporary anchor that disappears on server rejection.
        @Override public InteractionResult useOn(UseOnContext context) {
            if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
            InteractionResult result = super.useOn(context);
            if (!result.consumesAction() && context.getPlayer() instanceof ServerPlayer player)
                player.displayClientMessage(Component.translatable("message.tears-of-ink.legend_memory.place_failed"), true);
            return result;
        }

        @Override public InteractionResult place(BlockPlaceContext context) {
            ItemStack stack = context.getItemInHand();
            int count = stack.getCount();
            InteractionResult result = super.place(context);
            // Keep vanilla placement, permission checks, sounds and advancements;
            // only undo the one-item consumption on a successful server placement.
            if (!context.getLevel().isClientSide && result.consumesAction()) stack.setCount(count);
            return result;
        }

        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                              List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("item.tears-of-ink.legend_memory.reusable").withStyle(ChatFormatting.GOLD));
        }

        @Override protected boolean canPlace(BlockPlaceContext context, BlockState state) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            var player = context.getPlayer();
            if (player == null || !player.mayBuild() || context.getClickedFace() != Direction.UP
                    || !level.isEmptyBlock(pos) || !(Level.OVERWORLD.equals(level.dimension()) || ModDimensions.isLands(level))
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
            if (level instanceof ServerLevel server && !clear(server, context, bounds(reward, pos, state.getValue(FACING)))) return false;
            return super.canPlace(context, state);
        }

        private boolean clear(ServerLevel level, BlockPlaceContext context, AABB area) {
            var anchor = context.getClickedPos();
            var player = context.getPlayer();
            if (Sanctuary.intersects(level, area) || PantheonTemple.protectedAt(level, anchor.below())
                    || BarricadeGates.protectedAt(level, anchor.below())) return false;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ),
                    BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
                if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.mayInteract(player, pos) || PantheonTemple.protectedAt(level, pos)
                        || BarricadeGates.protectedAt(level, pos)) return false;
                var state = level.getBlockState(pos);
                if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty()
                        || state.getBlock() instanceof Anchor) return false;
            }
            return true;
        }
    }
}
