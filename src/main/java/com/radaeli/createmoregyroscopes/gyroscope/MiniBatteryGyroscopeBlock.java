package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.serialization.MapCodec;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Compact 8x12x8 autonomous battery gyroscope mounting on any of the six faces, with no shaft. */
public class MiniBatteryGyroscopeBlock extends BaseEntityBlock implements GyroBlock, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<MiniBatteryGyroscopeBlock> CODEC = simpleCodec(MiniBatteryGyroscopeBlock::new);

    private static final VoxelShape DOWN = box(4, 0, 4, 12, 12, 12);
    private static final VoxelShape UP = box(4, 4, 4, 12, 16, 12);
    private static final VoxelShape NORTH = box(4, 4, 0, 12, 12, 12);
    private static final VoxelShape SOUTH = box(4, 4, 4, 12, 12, 16);
    private static final VoxelShape WEST = box(0, 4, 4, 12, 12, 12);
    private static final VoxelShape EAST = box(4, 4, 4, 16, 12, 12);

    public MiniBatteryGyroscopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    private static VoxelShape shapeFor(BlockState state) {
        return switch (state.getValue(FACING)) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public GyroVariant variant() {
        return GyroVariant.MINI_BATTERY;
    }

    @Override
    public Direction mountDirection(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public boolean readsSignalFrom(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PoweredGyroBlockEntity(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(), pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(),
                level.isClientSide ? PoweredGyroBlockEntity::clientTick : PoweredGyroBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return GyroBlock.leaveWrenchToCreate(stack, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return GyroBlock.openScreenOnUse(level, pos, player);
    }
}
