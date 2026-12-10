package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.api.YawMode;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

/** Flight control settings owned by a {@link GyroControllerBlockEntity}. */
public final class GyroProfile {
    public static final double MIN_TARGET_ANGLE_DEG = -45.0;
    public static final double MAX_TARGET_ANGLE_DEG = 45.0;
    public static final double MIN_RESPONSE = 0.1;

    private static final double PRESET_GENTLE_OMEGA = 1.0;
    private static final double PRESET_BALANCED_OMEGA = 2.0;
    private static final double PRESET_DEFAULT_DAMPING = 0.9;
    private static final double PRESET_EPSILON = 0.05;

    private int stiffnessX = 100;
    private int stiffnessZ = 100;
    private double targetAngleXDeg = 0.0;
    private double targetAngleZDeg = 0.0;
    private YawMode yawMode = YawMode.DAMP;
    private double targetHeadingDeg = 0.0;
    private double omega = GyroscopeConfig.gyroscopeOmegaTarget();
    private double damping = GyroscopeConfig.gyroscopeDampingRatio();
    private int authorityLimitPercent = 100;

    public int stiffnessX() { return stiffnessX; }
    public int stiffnessZ() { return stiffnessZ; }
    public double targetAngleXDeg() { return targetAngleXDeg; }
    public double targetAngleZDeg() { return targetAngleZDeg; }
    public YawMode yawMode() { return yawMode; }
    public double targetHeadingDeg() { return targetHeadingDeg; }

    public double omega() {
        return clampOmega(omega);
    }

    public double damping() {
        return clampDamping(damping);
    }

    public int authorityLimitPercent() { return authorityLimitPercent; }

    public void setStiffnessX(int percent) {
        this.stiffnessX = Math.clamp(percent, 0, 100);
    }

    public void setStiffnessZ(int percent) {
        this.stiffnessZ = Math.clamp(percent, 0, 100);
    }

    public void setTargetAngleXDeg(double deg) {
        this.targetAngleXDeg = clampAngle(deg);
    }

    public void setTargetAngleZDeg(double deg) {
        this.targetAngleZDeg = clampAngle(deg);
    }

    public void setYawMode(YawMode mode) {
        if (mode != null) {
            this.yawMode = mode;
        }
    }

    public void setTargetHeadingDeg(double deg) {
        this.targetHeadingDeg = wrapHeadingDeg(deg);
    }

    public void setOmega(double omega) {
        this.omega = clampOmega(omega);
    }

    public void setDamping(double damping) {
        this.damping = clampDamping(damping);
    }

    public void setAuthorityLimitPercent(int percent) {
        this.authorityLimitPercent = Math.clamp(percent, 0, 100);
    }

    public boolean applyPreset(String preset) {
        if (preset == null) {
            return false;
        }
        switch (preset.trim().toLowerCase(Locale.ROOT)) {
            case "gentle" -> {
                this.omega = clampOmega(PRESET_GENTLE_OMEGA);
                this.damping = clampDamping(PRESET_DEFAULT_DAMPING);
                return true;
            }
            case "balanced" -> {
                this.omega = clampOmega(PRESET_BALANCED_OMEGA);
                this.damping = clampDamping(PRESET_DEFAULT_DAMPING);
                return true;
            }
            case "firm" -> {
                this.omega = clampOmega(GyroscopeConfig.gyroscopeOmegaTarget());
                this.damping = clampDamping(GyroscopeConfig.gyroscopeDampingRatio());
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** Returns 0 (gentle), 1 (balanced), 2 (firm), or -1 if customized. */
    public static int matchingPreset(double omega, double damping, double maxOmega, double maxDamping) {
        double gentleOmega = Math.clamp(PRESET_GENTLE_OMEGA, MIN_RESPONSE, Math.max(MIN_RESPONSE, maxOmega));
        double balancedOmega = Math.clamp(PRESET_BALANCED_OMEGA, MIN_RESPONSE, Math.max(MIN_RESPONSE, maxOmega));
        double firmOmega = Math.max(MIN_RESPONSE, maxOmega);
        double stdDamping = Math.clamp(PRESET_DEFAULT_DAMPING, MIN_RESPONSE, Math.max(MIN_RESPONSE, maxDamping));
        double firmDamping = Math.max(MIN_RESPONSE, maxDamping);

        if (close(omega, firmOmega) && close(damping, firmDamping)) return 2;
        if (close(omega, balancedOmega) && close(damping, stdDamping)) return 1;
        if (close(omega, gentleOmega) && close(damping, stdDamping)) return 0;
        return -1;
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < PRESET_EPSILON;
    }

    /** An independent copy, so a derived profile (for example with link offsets) never aliases the stored one. */
    public GyroProfile copy() {
        GyroProfile copy = new GyroProfile();
        copy.stiffnessX = stiffnessX;
        copy.stiffnessZ = stiffnessZ;
        copy.targetAngleXDeg = targetAngleXDeg;
        copy.targetAngleZDeg = targetAngleZDeg;
        copy.yawMode = yawMode;
        copy.targetHeadingDeg = targetHeadingDeg;
        copy.omega = omega;
        copy.damping = damping;
        copy.authorityLimitPercent = authorityLimitPercent;
        return copy;
    }

    public void resetToDefaults() {
        this.stiffnessX = 100;
        this.stiffnessZ = 100;
        this.targetAngleXDeg = 0.0;
        this.targetAngleZDeg = 0.0;
        this.yawMode = YawMode.DAMP;
        this.targetHeadingDeg = 0.0;
        this.omega = GyroscopeConfig.gyroscopeOmegaTarget();
        this.damping = GyroscopeConfig.gyroscopeDampingRatio();
        this.authorityLimitPercent = 100;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("StiffnessX", stiffnessX);
        tag.putInt("StiffnessZ", stiffnessZ);
        tag.putDouble("TargetAngleX", targetAngleXDeg);
        tag.putDouble("TargetAngleZ", targetAngleZDeg);
        tag.putString("YawMode", yawMode.id());
        tag.putDouble("TargetHeading", targetHeadingDeg);
        tag.putDouble("Omega", omega());
        tag.putDouble("Damping", damping());
        tag.putInt("AuthorityLimit", authorityLimitPercent);
        return tag;
    }

    public void load(CompoundTag tag) {
        resetToDefaults();
        if (tag == null) {
            return;
        }
        if (tag.contains("StiffnessX")) setStiffnessX(tag.getInt("StiffnessX"));
        if (tag.contains("StiffnessZ")) setStiffnessZ(tag.getInt("StiffnessZ"));
        if (tag.contains("TargetAngleX")) setTargetAngleXDeg(tag.getDouble("TargetAngleX"));
        if (tag.contains("TargetAngleZ")) setTargetAngleZDeg(tag.getDouble("TargetAngleZ"));
        if (tag.contains("YawMode")) YawMode.parse(tag.getString("YawMode")).ifPresent(this::setYawMode);
        if (tag.contains("TargetHeading")) setTargetHeadingDeg(tag.getDouble("TargetHeading"));
        if (tag.contains("Omega")) setOmega(tag.getDouble("Omega"));
        if (tag.contains("Damping")) setDamping(tag.getDouble("Damping"));
        if (tag.contains("AuthorityLimit")) setAuthorityLimitPercent(tag.getInt("AuthorityLimit"));
    }

    public static double clampOmega(double value) {
        double max = Math.max(MIN_RESPONSE, GyroscopeConfig.gyroscopeOmegaTarget());
        if (!Double.isFinite(value)) return max;
        return Math.clamp(value, MIN_RESPONSE, max);
    }

    public static double clampDamping(double value) {
        double max = Math.max(MIN_RESPONSE, GyroscopeConfig.gyroscopeDampingRatio());
        if (!Double.isFinite(value)) return max;
        return Math.clamp(value, MIN_RESPONSE, max);
    }

    public static double clampAngle(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        return Math.clamp(deg, MIN_TARGET_ANGLE_DEG, MAX_TARGET_ANGLE_DEG);
    }

    public static double wrapHeadingDeg(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        double wrapped = ((deg % 360.0) + 360.0) % 360.0;
        return wrapped >= 360.0 ? 0.0 : wrapped;
    }
}
