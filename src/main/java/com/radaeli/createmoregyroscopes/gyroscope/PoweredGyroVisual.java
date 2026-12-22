package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual.Context;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.OrientedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Flywheel dynamic visual for the spinning/gimbaled rotor of non-kinetic M3 gyroscopes (no Create shaft). */
public class PoweredGyroVisual extends AbstractBlockEntityVisual<PoweredGyroBlockEntity> implements SimpleDynamicVisual {
    private final GyroVariant variant;
    private final OrientedInstance rotor;
    private final Quaternionf compensation = new Quaternionf();
    private final Quaternionf spin = new Quaternionf();
    private final Quaternionf rest = new Quaternionf();
    private final Quaternionf rotorOrientation = new Quaternionf();

    public PoweredGyroVisual(VisualizationContext ctx, PoweredGyroBlockEntity be, float partialTick) {
        super(ctx, be, partialTick);
        this.variant = be.variant();
        Direction mount = ((GyroBlock) be.getBlockState().getBlock()).mountDirection(be.getBlockState());
        GyroscopePose.rotorRest(this.variant, mount, this.rest);
        Vector3f offset = GyroscopePose.rotorOffset(this.variant, mount);
        this.rotor = this.instancerProvider()
                .instancer(InstanceTypes.ORIENTED, Models.partial(GyroscopePartialModels.rotor(this.variant)))
                .createInstance()
                .position(this.getVisualPosition())
                .translatePosition(offset.x, offset.y, offset.z);
        this.relight(this.rotor);
    }

    @Override
    public void beginFrame(Context context) {
        float partialTick = context.partialTick();
        float flywheelSpeed = this.blockEntity.visualSpeedAt(partialTick) * GyroscopePose.visualSpinMultiplier(this.variant) * 3.0F / 10.0F;
        float flywheelAngle = this.blockEntity.getAngle() + flywheelSpeed * partialTick;
        this.computeCompensation(partialTick, this.compensation);
        GyroscopePose.rotorSpin(this.variant, this.blockState, (float) Math.toRadians(flywheelAngle), 0.0F, this.spin);
        this.compensation.mul(this.rest, this.rotorOrientation).mul(this.spin);
        this.rotor.rotation(this.rotorOrientation).setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        this.relight(this.rotor);
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        consumer.accept(this.rotor);
    }

    @Override
    protected void _delete() {
        this.rotor.delete();
    }

    private void computeCompensation(float partialTick, Quaternionf dest) {
        ClientSubLevel subLevel = GyroscopePose.isGimballed(this.variant) ? Sable.HELPER.getContainingClient(this.blockEntity) : null;
        if (subLevel == null) {
            dest.identity();
        } else {
            dest.set(subLevel.renderPose(partialTick).orientation()).invert();
        }
    }
}
