package com.radaeli.createmoregyroscopes.gyroscope;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Transforms shared by the block entity renderers, Flywheel visuals, and the item renderer. */
public final class GyroscopePose {
    /**
     * The standard rotor model (flywheel.json) spans y 6..11 around its centre at 8.5 px. Floor-mounted, it sits
     * 2 px higher (rim at y 9..12, hub resting on the half shaft at y 8); ceiling-mounted, the mirror of that.
     * Must match ROTOR_DROP in blockbench/gyroscope/export-assets.mjs.
     */
    private static final float STANDARD_ROTOR_LIFT = 2 / 16F;
    private static final float STANDARD_ROTOR_LIFT_INVERTED = -3 / 16F;
    /** Slab source centre y 6, exported centre y 8. Matches ROTOR_DROP in its exporter. */
    private static final float SLAB_ROTOR_OFFSET = 2 / 16F;
    /** Electric & Mini Battery rotors sit at y 10 on mount DOWN (2 px away from mount). Matches ROTOR_DROP = 2. */
    private static final float MOTOR_ROTOR_LIFT = 2 / 16F;

    /** Rotor model translation from the block origin. */
    public static Vector3f rotorOffset(GyroVariant variant, Direction mount) {
        return switch (variant) {
            case STANDARD -> new Vector3f(0, mount == Direction.UP ? STANDARD_ROTOR_LIFT_INVERTED : STANDARD_ROTOR_LIFT, 0);
            case SLAB -> mount.step().mul(SLAB_ROTOR_OFFSET);
            case ELECTRIC, MINI_BATTERY -> mount.step().mul(-MOTOR_ROTOR_LIFT);
            // Mini, Inline, and Passive rotors are centred at (8,8,8): ROTOR_DROP = 0.
            case MINI, INLINE, PASSIVE -> new Vector3f();
        };
    }

    /**
     * Center of the orientation compensation in the vanilla renderer: every rotor turns about its own center (as the
     * Flywheel visual does), so it stays inside its cage or footprint while the ship tilts.
     */
    public static Vector3f compensationPivot(GyroVariant variant, Direction mount) {
        return new Vector3f(0.5F).add(rotorOffset(variant, mount));
    }

    /**
     * Rotor attitude at rest, before spin and gimbal compensation. The six-way minis turn with the mount;
     * the floor/ceiling variants keep their upright rotor.
     */
    public static Quaternionf rotorRest(GyroVariant variant, Direction mount, Quaternionf dest) {
        return (variant == GyroVariant.MINI || variant == GyroVariant.MINI_BATTERY)
                ? mount(mount, dest)
                : dest.identity();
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

    /** Create's half shaft, shortened only along its length: to the slab's hub at 4 px, the mini's at 6 px. */
    public static float shaftScale(GyroVariant variant) {
        return switch (variant) {
            case SLAB -> 4 / 8F;
            case MINI -> 6 / 8F;
            default -> 1;
        };
    }

    /**
     * Centred model coordinates: keep the mounting end at the block face while shortening the inner end.
     * Shared by the item, vanilla renderer and Flywheel's runtime mesh transform. Width remains 4 px.
     */
    public static Matrix4f shaftTransform(GyroVariant variant, Direction side, float angle, Matrix4f dest) {
        float scale = shaftScale(variant);
        Vector3f offset = side.step().mul((1 - scale) / 2);
        return dest.translation(offset).rotate(shaft(side, angle, new Quaternionf())).scale(1, 1, scale);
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

    /** Mounting sides that show Create's half shaft. Non-kinetic M3 variants have no Create shaft. */
    public static Direction[] visibleShafts(GyroVariant variant, Direction mount) {
        return switch (variant) {
            case STANDARD, SLAB, MINI -> new Direction[]{mount};
            case INLINE -> new Direction[]{mount, mount.getOpposite()};
            case ELECTRIC, PASSIVE, MINI_BATTERY -> new Direction[0];
        };
    }

    private GyroscopePose() {}
}
