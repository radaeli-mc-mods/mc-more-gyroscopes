package com.radaeli.createmoregyroscopes.network;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client-to-server action for the ship-wide Gyro Controller screen. */
public record GyroControllerActionPayload(
        BlockPos position,
        String action,
        int intValue,
        double doubleValue,
        String stringValue
) implements CustomPacketPayload {
    public static final Type<GyroControllerActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "gyro_controller_action"));

    public static final StreamCodec<ByteBuf, GyroControllerActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, GyroControllerActionPayload::position,
            ByteBufCodecs.STRING_UTF8, GyroControllerActionPayload::action,
            ByteBufCodecs.VAR_INT, GyroControllerActionPayload::intValue,
            ByteBufCodecs.DOUBLE, GyroControllerActionPayload::doubleValue,
            ByteBufCodecs.STRING_UTF8, GyroControllerActionPayload::stringValue,
            GyroControllerActionPayload::new);

    public GyroControllerActionPayload {
        position = position.immutable();
        action = action == null ? "" : action;
        stringValue = stringValue == null ? "" : stringValue;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
