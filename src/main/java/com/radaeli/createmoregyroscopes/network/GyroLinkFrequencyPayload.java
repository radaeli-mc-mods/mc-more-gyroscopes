package com.radaeli.createmoregyroscopes.network;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Client-to-server choice of one Redstone Link frequency item of the Gyro Controller. The stack is a ghost
 * reference, as in Create's own frequency slots: it may come from the inventory or from JEI, and no item moves.
 *
 * @param channel the {@code GyroLinkChannel} id
 * @param slot    0..3: increase first, increase second, decrease first, decrease second
 * @param stack   the frequency item, or {@link ItemStack#EMPTY} to empty the slot
 */
public record GyroLinkFrequencyPayload(BlockPos position, String channel, int slot, ItemStack stack)
        implements CustomPacketPayload {
    public static final Type<GyroLinkFrequencyPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "gyro_link_frequency"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GyroLinkFrequencyPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, GyroLinkFrequencyPayload::position,
                    ByteBufCodecs.STRING_UTF8, GyroLinkFrequencyPayload::channel,
                    ByteBufCodecs.VAR_INT, GyroLinkFrequencyPayload::slot,
                    ItemStack.OPTIONAL_STREAM_CODEC, GyroLinkFrequencyPayload::stack,
                    GyroLinkFrequencyPayload::new);

    public GyroLinkFrequencyPayload {
        position = position.immutable();
        channel = channel == null ? "" : channel;
        stack = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
