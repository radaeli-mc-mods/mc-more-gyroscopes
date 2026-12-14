package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.gyroscope.GyroVariant;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public final class GyroscopePartialModels {
    public static final PartialModel GYROSCOPE_FLYWHEEL = model("gyroscope/flywheel");
    public static final PartialModel GYROSCOPE_INDICATOR = model("gyroscope/indicator");
    public static final PartialModel SLAB_ROTOR = model("gyroscope_slab/rotor");
    public static final PartialModel SLAB_INDICATOR = model("gyroscope_slab/indicator");
    public static final PartialModel INLINE_ROTOR = model("inline_gyroscope/rotor");
    public static final PartialModel INLINE_INDICATOR = model("inline_gyroscope/indicator");
    public static final PartialModel MINI_ROTOR = model("mini_gyroscope/rotor");
    public static final PartialModel MINI_INDICATOR = model("mini_gyroscope/indicator");
    public static final PartialModel ELECTRIC_ROTOR = model("electric_gyroscope/rotor");
    public static final PartialModel ELECTRIC_INDICATOR = model("electric_gyroscope/indicator");
    public static final PartialModel ELECTRIC_LED = model("electric_gyroscope/led");
    public static final PartialModel PASSIVE_ROTOR = model("passive_gyroscope/rotor");
    public static final PartialModel PASSIVE_INDICATOR = model("passive_gyroscope/indicator");
    public static final PartialModel MINI_BATTERY_ROTOR = model("mini_battery_gyroscope/rotor");
    public static final PartialModel MINI_BATTERY_INDICATOR = model("mini_battery_gyroscope/indicator");
    public static final PartialModel MINI_BATTERY_SEGMENT = model("mini_battery_gyroscope/battery_segment");
    public static final PartialModel CONTROLLER_SWASHPLATE = model("gyro_controller/swashplate");
    public static final PartialModel CONTROLLER_PUSHROD = model("gyro_controller/pushrod");

    public static PartialModel rotor(GyroVariant variant) {
        return switch (variant) {
            case STANDARD -> GYROSCOPE_FLYWHEEL;
            case SLAB -> SLAB_ROTOR;
            case INLINE -> INLINE_ROTOR;
            case MINI -> MINI_ROTOR;
            case ELECTRIC -> ELECTRIC_ROTOR;
            case PASSIVE -> PASSIVE_ROTOR;
            case MINI_BATTERY -> MINI_BATTERY_ROTOR;
        };
    }

    /** Each housing has strips positioned over its own grooves. */
    public static PartialModel indicator(GyroVariant variant) {
        return switch (variant) {
            case STANDARD -> GYROSCOPE_INDICATOR;
            case SLAB -> SLAB_INDICATOR;
            case MINI -> MINI_INDICATOR;
            case INLINE -> INLINE_INDICATOR;
            case ELECTRIC -> ELECTRIC_INDICATOR;
            case PASSIVE -> PASSIVE_INDICATOR;
            case MINI_BATTERY -> MINI_BATTERY_INDICATOR;
        };
    }

    private static PartialModel model(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "block/" + path));
    }

    public static void init() {}

    private GyroscopePartialModels() {}
}
