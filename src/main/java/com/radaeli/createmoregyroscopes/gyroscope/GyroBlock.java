package com.radaeli.createmoregyroscopes.gyroscope;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** What the shared block entity and renderers need to know about a gyroscope block. */
public interface GyroBlock {
    GyroVariant variant();

    /** Side of the block holding the base plate that carries the redstone indicators. */
    Direction mountDirection(BlockState state);

    default boolean readsSignalFrom(BlockState state, Direction side) { return true; }
}
