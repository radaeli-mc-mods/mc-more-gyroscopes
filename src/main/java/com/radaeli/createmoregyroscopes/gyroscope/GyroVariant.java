package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;

/** Gyroscope shapes. Multipliers are relative to the standard gyroscope and configurable. */
public enum GyroVariant {
    STANDARD("gyroscope", "standard", 1.0, 1.0),
    SLAB("gyroscope_slab", "slab", 0.5, 0.5),
    INLINE("inline_gyroscope", "inline", 0.75, 0.75),
    MINI("mini_gyroscope", "mini", 0.25, 0.25);

    /** Registry path of the block and item. */
    public final String id;
    public final String configKey;
    public final double defaultAuthorityMultiplier;
    public final double defaultStressMultiplier;

    GyroVariant(String id, String configKey, double authorityMultiplier, double stressMultiplier) {
        this.id = id;
        this.configKey = configKey;
        this.defaultAuthorityMultiplier = authorityMultiplier;
        this.defaultStressMultiplier = stressMultiplier;
    }

    public double authorityMultiplier() { return GyroscopeConfig.authorityMultiplier(this); }

    public double stressImpact() { return GyroscopeConfig.gyroscopeStressImpact() * GyroscopeConfig.stressMultiplier(this); }
}
