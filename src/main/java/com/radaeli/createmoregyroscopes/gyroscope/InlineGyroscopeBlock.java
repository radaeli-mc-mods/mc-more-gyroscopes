package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Open spool gyroscope that sits inside a shaft line and passes rotation through. */
public class InlineGyroscopeBlock extends RotatedPillarKineticBlock implements IBE<GyroscopeBlockEntity>, GyroBlock {
    private static final VoxelShape X = box(0, 1, 1, 16, 15, 15);
    private static final VoxelShape Y = box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape Z = box(1, 1, 0, 15, 15, 16);

    private final GyroVariant variant;

    public InlineGyroscopeBlock(Properties properties) {
        this(properties, GyroVariant.INLINE);
    }

    public InlineGyroscopeBlock(Properties properties, GyroVariant variant) {
        super(properties);
        this.variant = variant;
    }

    @Override public GyroVariant variant() { return this.variant; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override public Direction mountDirection(BlockState state) {
        return Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
    }

    @Override public Direction.Axis getRotationAxis(BlockState state) { return state.getValue(AXIS); }

    @Override public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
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
