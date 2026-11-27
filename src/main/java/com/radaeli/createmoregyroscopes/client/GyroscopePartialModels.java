package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.gyroscope.GyroVariant;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public final class GyroscopePartialModels {
    public static final PartialModel GYROSCOPE_FLYWHEEL = model("gyroscope/flywheel");
    public static final PartialModel GYROSCOPE_INDICATOR = model("gyroscope/indicator");
    public static final PartialModel SLAB_ROTOR = model("gyroscope_slab/rotor");
    public static final PartialModel INLINE_ROTOR = model("inline_gyroscope/rotor");
    public static final PartialModel MINI_ROTOR = model("mini_gyroscope/rotor");
    public static final PartialModel MINI_INDICATOR = model("mini_gyroscope/indicator");

    public static PartialModel rotor(GyroVariant variant) {
        return switch (variant) {
            case STANDARD -> GYROSCOPE_FLYWHEEL;
            case SLAB -> SLAB_ROTOR;
            case INLINE -> INLINE_ROTOR;
            case MINI -> MINI_ROTOR;
        };
    }

    /** Full-footprint plates share the standard strips; the mini plate is narrower. */
    public static PartialModel indicator(GyroVariant variant) {
        return variant == GyroVariant.MINI ? MINI_INDICATOR : GYROSCOPE_INDICATOR;
    }

    private static PartialModel model(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "block/" + path));
    }
    public static void init() {}
    private GyroscopePartialModels() {}
}
