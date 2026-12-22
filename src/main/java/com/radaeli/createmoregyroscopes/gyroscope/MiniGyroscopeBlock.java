package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Open mini rotor on a compact bearing foot; FACING points at its mounting face. */
public class MiniGyroscopeBlock extends DirectionalKineticBlock implements IBE<GyroscopeBlockEntity>, GyroBlock {
    private static final VoxelShape DOWN = box(4, 0, 4, 12, 10, 12);
    private static final VoxelShape UP = box(4, 6, 4, 12, 16, 12);
    // The rotor turns with the mount (coaxial with the shaft), so every face uses the same 8x8x10 envelope.
    private static final VoxelShape NORTH = box(4, 4, 0, 12, 12, 10);
    private static final VoxelShape SOUTH = box(4, 4, 6, 12, 12, 16);
    private static final VoxelShape WEST = box(0, 4, 4, 10, 12, 12);
    private static final VoxelShape EAST = box(6, 4, 4, 16, 12, 12);

    private final GyroVariant variant;

    public MiniGyroscopeBlock(Properties properties) {
        this(properties, GyroVariant.MINI);
    }

    public MiniGyroscopeBlock(Properties properties, GyroVariant variant) {
        super(properties);
        this.variant = variant;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    @Override public GyroVariant variant() { return this.variant; }

    @Override public Direction mountDirection(BlockState state) { return state.getValue(FACING); }

    /** The mounted face touches the support block, so it is not a control input. */
    @Override public boolean readsSignalFrom(BlockState state, Direction side) { return side != state.getValue(FACING); }

    @Override public Direction.Axis getRotationAxis(BlockState state) { return state.getValue(FACING).getAxis(); }

    @Override public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override public Class<GyroscopeBlockEntity> getBlockEntityClass() { return GyroscopeBlockEntity.class; }

    @Override public BlockEntityType<? extends GyroscopeBlockEntity> getBlockEntityType() {
        return GyroscopeRegistry.GYROSCOPE_ENTITY.get();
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
