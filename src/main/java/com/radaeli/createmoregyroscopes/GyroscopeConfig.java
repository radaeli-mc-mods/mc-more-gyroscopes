package com.radaeli.createmoregyroscopes;

import com.radaeli.createmoregyroscopes.gyroscope.GyroVariant;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Aeroworks 1.5.0 control parameters, with the original defaults and bounds, plus per-shape multipliers. */
public final class GyroscopeConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.DoubleValue OMEGA, DAMPING, AUTHORITY, FEED_FORWARD, SMOOTHING, YAW, RPM, STRESS;
    private static final Map<GyroVariant, ModConfigSpec.DoubleValue> VARIANT_AUTHORITY = new EnumMap<>(GyroVariant.class);
    private static final Map<GyroVariant, ModConfigSpec.DoubleValue> VARIANT_STRESS = new EnumMap<>(GyroVariant.class);
    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("gyroscope");
        OMEGA = builder.comment("Target natural frequency in rad/s.").defineInRange("omegaTarget", 3.0, 0.1, 10.0);
        DAMPING = builder.comment("Closed-loop damping ratio.").defineInRange("dampingRatio", 0.9, 0.1, 2.0);
        AUTHORITY = builder.comment("Ship inertia stabilized by one gyro at reference RPM.").defineInRange("authorityPerUnit", 5000.0, 100.0, 1_000_000.0);
        FEED_FORWARD = builder.comment("Fraction of observed external disturbances cancelled.").defineInRange("feedForwardGain", 1.0, 0.0, 1.0);
        SMOOTHING = builder.comment("Exponential disturbance filter factor per physics substep.").defineInRange("feedForwardSmoothing", 0.2, 0.01, 1.0);
        YAW = builder.comment("Fraction of yaw rate damped per second at full authority.").defineInRange("yawDamping", 1.0, 0.0, 20.0);
        RPM = builder.comment("RPM at which effectiveness saturates.").defineInRange("referenceRpm", 256.0, 1.0, 4096.0);
        STRESS = builder.comment("Stress impact in SU per RPM.").defineInRange("stressImpact", 16.0, 0.0, 1024.0);
        for (var variant : GyroVariant.values()) {
            if (variant == GyroVariant.STANDARD) continue; // The standard gyroscope is the unit of measure.
            builder.push(variant.configKey);
            VARIANT_AUTHORITY.put(variant, builder.comment("Stabilizing capacity relative to the standard gyroscope.")
                    .defineInRange("authorityMultiplier", variant.defaultAuthorityMultiplier, 0.01, 10.0));
            VARIANT_STRESS.put(variant, builder.comment("Stress impact relative to the standard gyroscope.")
                    .defineInRange("stressMultiplier", variant.defaultStressMultiplier, 0.0, 10.0));
            builder.pop();
        }
        builder.pop();
        SPEC = builder.build();
    }
    // Volatile snapshots also provide valid defaults before config loading in tests.
    private static volatile double omega = 3, damping = .9, authority = 5000, feedForward = 1, smoothing = .2, yaw = 1, rpm = 256, stress = 16;
    private static volatile Map<GyroVariant, Double> variantAuthority = Map.of();
    private static volatile Map<GyroVariant, Double> variantStress = Map.of();
    public static double authorityMultiplier(GyroVariant variant) {
        return variantAuthority.getOrDefault(variant, variant.defaultAuthorityMultiplier);
    }
    public static double stressMultiplier(GyroVariant variant) {
        return variantStress.getOrDefault(variant, variant.defaultStressMultiplier);
    }
    private static Map<GyroVariant, Double> snapshot(Map<GyroVariant, ModConfigSpec.DoubleValue> values) {
        var result = new EnumMap<GyroVariant, Double>(GyroVariant.class);
        values.forEach((variant, value) -> result.put(variant, value.get()));
        return result;
    }
    public static void reload() {
        variantAuthority = snapshot(VARIANT_AUTHORITY);
        variantStress = snapshot(VARIANT_STRESS);
        omega = OMEGA.get(); damping = DAMPING.get(); authority = AUTHORITY.get();
        feedForward = FEED_FORWARD.get(); smoothing = SMOOTHING.get(); yaw = YAW.get(); rpm = RPM.get(); stress = STRESS.get();
    }
    public static double gyroscopeOmegaTarget() { return omega; }
    public static double gyroscopeDampingRatio() { return damping; }
    public static double gyroscopeAuthorityPerUnit() { return authority; }
    public static double gyroscopeFeedForwardGain() { return feedForward; }
    public static double gyroscopeFeedForwardSmoothing() { return smoothing; }
    public static double gyroscopeYawDamping() { return yaw; }
    public static double gyroscopeReferenceRpm() { return rpm; }
    public static double gyroscopeStressImpact() { return stress; }
    private GyroscopeConfig() {}
}
