package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.network.GyroscopeNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What the shared block entity and renderers need to know about a gyroscope block. */
public interface GyroBlock {
    GyroVariant variant();

    /** Side of the block holding the base plate that carries the redstone indicators. */
    Direction mountDirection(BlockState state);

    default boolean readsSignalFrom(BlockState state, Direction side) { return true; }

    /** Opens the per-gyro configuration screen on empty-hand interaction. */
    static InteractionResult openScreenOnUse(Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof GyroscopeBlockEntity gyro) {
            GyroscopeNetwork.openGyro(serverPlayer, pos, gyro);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
