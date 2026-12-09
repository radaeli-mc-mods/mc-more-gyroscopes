package com.radaeli.createmoregyroscopes.network;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server state for the ship-wide Gyro Controller configuration screen. */
public record GyroControllerScreenPayload(
        BlockPos position,
        boolean active,
        boolean onSubLevel,
        int stabilizedPercent,
        int capacityPercent,
        double installedUnits,
        int gyrosNeeded,
        double currentTiltXDeg,
        double currentTiltZDeg,
        double currentHeadingDeg,
        int stiffnessX,
        int stiffnessZ,
        double targetAngleXDeg,
        double targetAngleZDeg,
        String yawMode,
        double targetHeadingDeg,
        double omega,
        double damping,
        double maxOmega,
        double maxDamping,
        int authorityLimitPercent
) implements CustomPacketPayload {
    public static final Type<GyroControllerScreenPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "gyro_controller_screen"));

    public static final StreamCodec<ByteBuf, GyroControllerScreenPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                BlockPos.STREAM_CODEC.encode(buf, payload.position);
                ByteBufCodecs.BOOL.encode(buf, payload.active);
                ByteBufCodecs.BOOL.encode(buf, payload.onSubLevel);
                ByteBufCodecs.VAR_INT.encode(buf, payload.stabilizedPercent);
                ByteBufCodecs.VAR_INT.encode(buf, payload.capacityPercent);
                ByteBufCodecs.DOUBLE.encode(buf, payload.installedUnits);
                ByteBufCodecs.VAR_INT.encode(buf, payload.gyrosNeeded);
                ByteBufCodecs.DOUBLE.encode(buf, payload.currentTiltXDeg);
                ByteBufCodecs.DOUBLE.encode(buf, payload.currentTiltZDeg);
                ByteBufCodecs.DOUBLE.encode(buf, payload.currentHeadingDeg);
                ByteBufCodecs.VAR_INT.encode(buf, payload.stiffnessX);
                ByteBufCodecs.VAR_INT.encode(buf, payload.stiffnessZ);
                ByteBufCodecs.DOUBLE.encode(buf, payload.targetAngleXDeg);
                ByteBufCodecs.DOUBLE.encode(buf, payload.targetAngleZDeg);
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.yawMode);
                ByteBufCodecs.DOUBLE.encode(buf, payload.targetHeadingDeg);
                ByteBufCodecs.DOUBLE.encode(buf, payload.omega);
                ByteBufCodecs.DOUBLE.encode(buf, payload.damping);
                ByteBufCodecs.DOUBLE.encode(buf, payload.maxOmega);
                ByteBufCodecs.DOUBLE.encode(buf, payload.maxDamping);
                ByteBufCodecs.VAR_INT.encode(buf, payload.authorityLimitPercent);
            },
            buf -> new GyroControllerScreenPayload(
                    BlockPos.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf)));

    public GyroControllerScreenPayload {
        position = position.immutable();
        yawMode = yawMode == null ? "damp" : yawMode;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
