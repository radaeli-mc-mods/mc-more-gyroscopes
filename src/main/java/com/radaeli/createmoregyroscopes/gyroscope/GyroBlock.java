package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.network.GyroscopeNetwork;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** What the shared block entity and renderers need to know about a gyroscope block. */
public interface GyroBlock {
    GyroVariant variant();

    /** Side of the block holding the base plate that carries the redstone indicators. */
    Direction mountDirection(BlockState state);

    default boolean readsSignalFrom(BlockState state, Direction side) { return true; }

    /**
     * Every block of this mod opens a screen on use, so a held wrench must skip that and reach
     * {@code WrenchItem.useOn}, which rotates the block or, while sneaking, picks it up. An empty main
     * hand also skips it for an off-hand wrench, otherwise the off-hand pass would never run.
     */
    static ItemInteractionResult leaveWrenchToCreate(ItemStack stack, Player player, InteractionHand hand) {
        boolean offHandWrench = hand == InteractionHand.MAIN_HAND && stack.isEmpty() && isWrench(player.getOffhandItem());
        return isWrench(stack) || offHandWrench
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean isWrench(ItemStack stack) {
        return AllItems.WRENCH.isIn(stack) || stack.is(Tags.Items.TOOLS_WRENCH);
    }

    /** Opens the per-gyro configuration screen on empty-hand interaction. */
    static InteractionResult openScreenOnUse(Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof GyroEntity gyro) {
            GyroscopeNetwork.openGyro(serverPlayer, pos, gyro);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
