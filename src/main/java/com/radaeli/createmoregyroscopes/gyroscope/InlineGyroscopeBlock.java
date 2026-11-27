package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Encased gyroscope that sits inside a shaft line and passes rotation through. */
public class InlineGyroscopeBlock extends RotatedPillarKineticBlock implements IBE<GyroscopeBlockEntity>, GyroBlock {
    public InlineGyroscopeBlock(Properties properties) {
        super(properties);
    }

    @Override public GyroVariant variant() { return GyroVariant.INLINE; }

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
}
