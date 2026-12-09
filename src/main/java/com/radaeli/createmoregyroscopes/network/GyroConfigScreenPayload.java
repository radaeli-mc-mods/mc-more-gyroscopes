package com.radaeli.createmoregyroscopes.network;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server state for an individual gyroscope configuration screen. */
public record GyroConfigScreenPayload(
        BlockPos position,
        String variantId,
        boolean enabled,
        int stiffnessX,
        int stiffnessZ,
        int signalX,
        int signalZ,
        int stabilizedPercent,
        int capacityPercent,
        double installedUnits,
        int gyrosNeeded,
        double rpmScale,
        boolean controlledByShipController
) implements CustomPacketPayload {
    public static final Type<GyroConfigScreenPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "gyro_config_screen"));

    public static final StreamCodec<ByteBuf, GyroConfigScreenPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                BlockPos.STREAM_CODEC.encode(buf, payload.position);
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.variantId);
                ByteBufCodecs.BOOL.encode(buf, payload.enabled);
                ByteBufCodecs.VAR_INT.encode(buf, payload.stiffnessX);
                ByteBufCodecs.VAR_INT.encode(buf, payload.stiffnessZ);
                ByteBufCodecs.VAR_INT.encode(buf, payload.signalX);
                ByteBufCodecs.VAR_INT.encode(buf, payload.signalZ);
                ByteBufCodecs.VAR_INT.encode(buf, payload.stabilizedPercent);
                ByteBufCodecs.VAR_INT.encode(buf, payload.capacityPercent);
                ByteBufCodecs.DOUBLE.encode(buf, payload.installedUnits);
                ByteBufCodecs.VAR_INT.encode(buf, payload.gyrosNeeded);
                ByteBufCodecs.DOUBLE.encode(buf, payload.rpmScale);
                ByteBufCodecs.BOOL.encode(buf, payload.controlledByShipController);
            },
            buf -> new GyroConfigScreenPayload(
                    BlockPos.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)));

    public GyroConfigScreenPayload {
        position = position.immutable();
        variantId = variantId == null ? "" : variantId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
