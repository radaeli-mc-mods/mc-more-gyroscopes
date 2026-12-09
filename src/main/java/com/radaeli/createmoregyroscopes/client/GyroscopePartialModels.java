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
    public static final PartialModel CONTROLLER_OUTER_RING = model("gyro_controller/outer_ring");
    public static final PartialModel CONTROLLER_INNER_RING = model("gyro_controller/inner_ring");
    public static final PartialModel CONTROLLER_ROTOR = model("gyro_controller/rotor");

    public static PartialModel rotor(GyroVariant variant) {
        return switch (variant) {
            case STANDARD -> GYROSCOPE_FLYWHEEL;
            case SLAB -> SLAB_ROTOR;
            case INLINE -> INLINE_ROTOR;
            case MINI -> MINI_ROTOR;
        };
    }

    /** Each housing has strips positioned over its own grooves. */
    public static PartialModel indicator(GyroVariant variant) {
        return switch (variant) {
            case STANDARD -> GYROSCOPE_INDICATOR;
            case SLAB -> SLAB_INDICATOR;
            case MINI -> MINI_INDICATOR;
            case INLINE -> INLINE_INDICATOR;
        };
    }

    private static PartialModel model(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "block/" + path));
    }
    public static void init() {}
    private GyroscopePartialModels() {}
}
