package com.radaeli.createmoregyroscopes.network;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client-to-server action for an individual gyroscope configuration screen. */
public record GyroConfigActionPayload(BlockPos position, String action, int value) implements CustomPacketPayload {
    public static final Type<GyroConfigActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "gyro_config_action"));

    public static final StreamCodec<ByteBuf, GyroConfigActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, GyroConfigActionPayload::position,
            ByteBufCodecs.STRING_UTF8, GyroConfigActionPayload::action,
            ByteBufCodecs.VAR_INT, GyroConfigActionPayload::value,
            GyroConfigActionPayload::new);

    public GyroConfigActionPayload {
        position = position.immutable();
        action = action == null ? "" : action;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
