package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;

/** Gyroscope shapes and power sources. Multipliers are relative to the standard gyroscope and configurable. */
public enum GyroVariant {
    STANDARD("gyroscope", "standard", 1.0, 1.0, PowerSource.KINETIC),
    SLAB("gyroscope_slab", "slab", 0.5, 0.5, PowerSource.KINETIC),
    INLINE("inline_gyroscope", "inline", 0.75, 0.75, PowerSource.KINETIC),
    MINI("mini_gyroscope", "mini", 0.25, 0.25, PowerSource.KINETIC),
    ELECTRIC("electric_gyroscope", "electric", 1.0, 0.0, PowerSource.ELECTRIC),
    PASSIVE("passive_gyroscope", "passive", 1.0, 0.0, PowerSource.PASSIVE),
    MINI_BATTERY("mini_battery_gyroscope", "mini_battery", 0.25, 0.0, PowerSource.BATTERY);

    public enum PowerSource {
        KINETIC,
        ELECTRIC,
        PASSIVE,
        BATTERY
    }

    /** Registry path of the block and item. */
    public final String id;
    public final String configKey;
    public final double defaultAuthorityMultiplier;
    public final double defaultStressMultiplier;
    public final PowerSource powerSource;

    GyroVariant(String id, String configKey, double authorityMultiplier, double stressMultiplier, PowerSource powerSource) {
        this.id = id;
        this.configKey = configKey;
        this.defaultAuthorityMultiplier = authorityMultiplier;
        this.defaultStressMultiplier = stressMultiplier;
        this.powerSource = powerSource;
    }

    public boolean isKinetic() { return powerSource == PowerSource.KINETIC; }

    public boolean usesEnergy() { return powerSource == PowerSource.ELECTRIC || powerSource == PowerSource.BATTERY; }

    public boolean isPassive() { return powerSource == PowerSource.PASSIVE; }

    public double authorityMultiplier() { return GyroscopeConfig.authorityMultiplier(this); }

    public double stressImpact() { return isKinetic() ? GyroscopeConfig.gyroscopeStressImpact() * GyroscopeConfig.stressMultiplier(this) : 0.0; }
}
