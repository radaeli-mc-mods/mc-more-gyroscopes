package com.radaeli.createmoregyroscopes;

import com.radaeli.createmoregyroscopes.gyroscope.GyroVariant;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Aeroworks 1.5.0 control parameters, per-shape multipliers, and M3 FE/battery power settings. */
public final class GyroscopeConfig {
    /** Default FE/t at 100% authority for the full-size Electric Gyroscope. */
    public static final int DEFAULT_ELECTRIC_MAX_FE_PER_TICK = 20;
    public static final int DEFAULT_ELECTRIC_IDLE_FE_PER_TICK = 2;
    /** At least 10x default max FE/t (default 25x = 500 FE). */
    public static final int DEFAULT_ELECTRIC_BUFFER_CAPACITY = 500;
    public static final int MIN_ELECTRIC_BUFFER_MULTIPLIER = 10;

    /** Default FE/t at 100% authority for the Mini Battery Gyroscope (0.25x of Electric). */
    public static final int DEFAULT_MINI_BATTERY_MAX_FE_PER_TICK = 5;
    public static final int DEFAULT_MINI_BATTERY_IDLE_FE_PER_TICK = 1;
    /** 15 minutes at default max consumption: 15 * 60 * 20 * 5 = 90,000 FE. */
    public static final int DEFAULT_MINI_BATTERY_CAPACITY = 15 * 60 * 20 * DEFAULT_MINI_BATTERY_MAX_FE_PER_TICK;
    public static final int DEFAULT_MINI_BATTERY_MAX_CHARGE_RATE = 200;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.DoubleValue OMEGA, DAMPING, AUTHORITY, FEED_FORWARD, SMOOTHING, YAW, RPM, STRESS;
    private static final Map<GyroVariant, ModConfigSpec.DoubleValue> VARIANT_AUTHORITY = new EnumMap<>(GyroVariant.class);
    private static final Map<GyroVariant, ModConfigSpec.DoubleValue> VARIANT_STRESS = new EnumMap<>(GyroVariant.class);
    private static final ModConfigSpec.IntValue ELECTRIC_MAX_FE, ELECTRIC_IDLE_FE, ELECTRIC_BUFFER;
    private static final ModConfigSpec.IntValue MINI_BATTERY_MAX_FE, MINI_BATTERY_IDLE_FE, MINI_BATTERY_CAPACITY, MINI_BATTERY_CHARGE_RATE;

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

        ModConfigSpec.IntValue electricMaxFeVal = null, electricIdleFeVal = null, electricBufferVal = null;
        ModConfigSpec.IntValue miniMaxFeVal = null, miniIdleFeVal = null, miniCapacityVal = null, miniChargeRateVal = null;
        for (var variant : GyroVariant.values()) {
            if (variant == GyroVariant.STANDARD) continue; // The standard gyroscope is the unit of measure.
            builder.push(variant.configKey);
            VARIANT_AUTHORITY.put(variant, builder.comment(variant.isPassive()
                            ? "Damping capacity relative to the standard gyroscope (damping & yaw only)."
                            : "Stabilizing capacity relative to the standard gyroscope.")
                    .defineInRange("authorityMultiplier", variant.defaultAuthorityMultiplier, 0.01, 10.0));
            if (variant.isKinetic()) {
                VARIANT_STRESS.put(variant, builder.comment("Stress impact relative to the standard gyroscope.")
                        .defineInRange("stressMultiplier", variant.defaultStressMultiplier, 0.0, 10.0));
            }
            if (variant == GyroVariant.ELECTRIC) {
                electricMaxFeVal = builder.comment("Forge Energy consumed per tick at full stabilizing load.")
                        .defineInRange("maxFePerTick", DEFAULT_ELECTRIC_MAX_FE_PER_TICK, 1, 100_000);
                electricIdleFeVal = builder.comment("Minimum Forge Energy consumed per tick while enabled.")
                        .defineInRange("idleFePerTick", DEFAULT_ELECTRIC_IDLE_FE_PER_TICK, 0, 100_000);
                electricBufferVal = builder.comment("Internal FE buffer capacity (enforced to at least 10x maxFePerTick; not kept on break).")
                        .defineInRange("bufferCapacity", DEFAULT_ELECTRIC_BUFFER_CAPACITY, 10, 10_000_000);
            } else if (variant == GyroVariant.MINI_BATTERY) {
                miniMaxFeVal = builder.comment("Forge Energy consumed per tick at full load while on an active ship.")
                        .defineInRange("maxFePerTick", DEFAULT_MINI_BATTERY_MAX_FE_PER_TICK, 1, 100_000);
                miniIdleFeVal = builder.comment("Minimum Forge Energy consumed per tick while on an active ship.")
                        .defineInRange("idleFePerTick", DEFAULT_MINI_BATTERY_IDLE_FE_PER_TICK, 0, 100_000);
                miniCapacityVal = builder.comment("Internal rechargeable battery capacity in FE (default: 15 minutes at default maxFePerTick).")
                        .defineInRange("batteryCapacity", DEFAULT_MINI_BATTERY_CAPACITY, 100, 100_000_000);
                miniChargeRateVal = builder.comment("Maximum FE/t accepted while recharging the internal battery.")
                        .defineInRange("maxChargeRate", DEFAULT_MINI_BATTERY_MAX_CHARGE_RATE, 1, 100_000);
            }
            builder.pop();
        }
        ELECTRIC_MAX_FE = electricMaxFeVal;
        ELECTRIC_IDLE_FE = electricIdleFeVal;
        ELECTRIC_BUFFER = electricBufferVal;
        MINI_BATTERY_MAX_FE = miniMaxFeVal;
        MINI_BATTERY_IDLE_FE = miniIdleFeVal;
        MINI_BATTERY_CAPACITY = miniCapacityVal;
        MINI_BATTERY_CHARGE_RATE = miniChargeRateVal;
        builder.pop();
        SPEC = builder.build();
    }

    // Volatile snapshots also provide valid defaults before config loading in tests.
    private static volatile double omega = 3, damping = .9, authority = 5000, feedForward = 1, smoothing = .2, yaw = 1, rpm = 256, stress = 16;
    private static volatile Map<GyroVariant, Double> variantAuthority = Map.of();
    private static volatile Map<GyroVariant, Double> variantStress = Map.of();
    private static volatile int electricMaxFe = DEFAULT_ELECTRIC_MAX_FE_PER_TICK;
    private static volatile int electricIdleFe = DEFAULT_ELECTRIC_IDLE_FE_PER_TICK;
    private static volatile int electricBuffer = DEFAULT_ELECTRIC_BUFFER_CAPACITY;
    private static volatile int miniBatteryMaxFe = DEFAULT_MINI_BATTERY_MAX_FE_PER_TICK;
    private static volatile int miniBatteryIdleFe = DEFAULT_MINI_BATTERY_IDLE_FE_PER_TICK;
    private static volatile int miniBatteryCapacity = DEFAULT_MINI_BATTERY_CAPACITY;
    private static volatile int miniBatteryChargeRate = DEFAULT_MINI_BATTERY_MAX_CHARGE_RATE;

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
        electricMaxFe = ELECTRIC_MAX_FE.get();
        electricIdleFe = Math.min(ELECTRIC_IDLE_FE.get(), electricMaxFe);
        electricBuffer = ELECTRIC_BUFFER.get();
        miniBatteryMaxFe = MINI_BATTERY_MAX_FE.get();
        miniBatteryIdleFe = Math.min(MINI_BATTERY_IDLE_FE.get(), miniBatteryMaxFe);
        miniBatteryCapacity = MINI_BATTERY_CAPACITY.get();
        miniBatteryChargeRate = MINI_BATTERY_CHARGE_RATE.get();
    }

    public static double gyroscopeOmegaTarget() { return omega; }
    public static double gyroscopeDampingRatio() { return damping; }
    public static double gyroscopeAuthorityPerUnit() { return authority; }
    public static double gyroscopeFeedForwardGain() { return feedForward; }
    public static double gyroscopeFeedForwardSmoothing() { return smoothing; }
    public static double gyroscopeYawDamping() { return yaw; }
    public static double gyroscopeReferenceRpm() { return rpm; }
    public static double gyroscopeStressImpact() { return stress; }

    public static int electricMaxFePerTick() { return electricMaxFe; }
    public static int electricIdleFePerTick() { return Math.min(electricIdleFe, electricMaxFe); }
    /** Always at least 10x maxFePerTick so high-load bursts never starve inside a single tick window. */
    public static int electricBufferCapacity() { return Math.max(electricBuffer, electricMaxFe * MIN_ELECTRIC_BUFFER_MULTIPLIER); }

    public static int miniBatteryMaxFePerTick() { return miniBatteryMaxFe; }
    public static int miniBatteryIdleFePerTick() { return Math.min(miniBatteryIdleFe, miniBatteryMaxFe); }
    public static int miniBatteryCapacity() { return miniBatteryCapacity; }
    public static int miniBatteryMaxChargeRate() { return miniBatteryChargeRate; }

    private GyroscopeConfig() {}
}
