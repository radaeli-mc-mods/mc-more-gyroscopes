package com.radaeli.createmoregyroscopes.gyroscope;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Transforms shared by the block entity renderer, the Flywheel visual and the item renderer. */
public final class GyroscopePose {
    private static final float STANDARD_LIFT = 0.61875F;
    private static final float STANDARD_LIFT_INVERTED = 0.006250024F;
    /** Distance of the slab and mini rotor centers from the block center, towards the mount. */
    private static final float COMPACT_OFFSET = 3 / 16F;

    /** Rotor model translation from the block origin. */
    public static Vector3f rotorOffset(GyroVariant variant, Direction mount) {
        return switch (variant) {
            case STANDARD -> new Vector3f(0, mount == Direction.UP ? STANDARD_LIFT_INVERTED : STANDARD_LIFT, 0);
            case SLAB, MINI -> mount.step().mul(COMPACT_OFFSET);
            case INLINE -> new Vector3f();
        };
    }

    /**
     * Center of the orientation compensation in the vanilla renderer. The standard gyroscope keeps the block
     * center; compact rotors turn about their own center so they stay inside their footprint.
     */
    public static Vector3f compensationPivot(GyroVariant variant, Direction mount) {
        var center = new Vector3f(0.5F);
        return variant == GyroVariant.STANDARD ? center : center.add(rotorOffset(variant, mount));
    }

    /** The inline rotor is fixed to its shaft; every other rotor holds its attitude against the ship. */
    public static boolean isGimballed(GyroVariant variant) { return variant != GyroVariant.INLINE; }

    /** Rotor spin before orientation compensation. */
    public static Quaternionf rotorSpin(GyroVariant variant, BlockState state, float flywheelRadians, float shaftRadians, Quaternionf dest) {
        if (variant != GyroVariant.INLINE) return dest.rotationY(flywheelRadians);
        var positive = ((GyroBlock) state.getBlock()).mountDirection(state).getOpposite().step();
        return dest.rotationTo(new Vector3f(0, 1, 0), positive).rotateY(shaftRadians);
    }

    /** Rotation of Create's south-facing half shaft towards a side, spinning with the kinetic angle. */
    public static Quaternionf shaft(Direction side, float shaftRadians, Quaternionf dest) {
        float sign = side.getAxisDirection().getStep();
        var target = side.step();
        return dest.rotationTo(new Vector3f(0, 0, 1), target).rotateZ(sign * shaftRadians);
    }

    /** Rotation taking a floor-mounted model onto the given mount, keeping X and Z indicators on their axes. */
    public static Quaternionf mount(Direction mount, Quaternionf dest) {
        float quarter = (float) (Math.PI / 2);
        return switch (mount) {
            case DOWN -> dest.identity();
            case UP -> dest.rotationX((float) Math.PI);
            case NORTH -> dest.rotationX(quarter);
            case SOUTH -> dest.rotationX(-quarter);
            case EAST -> dest.rotationZ(quarter);
            case WEST -> dest.rotationZ(-quarter);
        };
    }

    /** Sides that show a half shaft. Compact gyroscopes hide the connection under their base plate. */
    public static Direction[] visibleShafts(GyroVariant variant, Direction mount) {
        return switch (variant) {
            case STANDARD -> new Direction[]{mount};
            case INLINE -> new Direction[]{mount, mount.getOpposite()};
            case SLAB, MINI -> new Direction[0];
        };
    }

    private GyroscopePose() {}
}
