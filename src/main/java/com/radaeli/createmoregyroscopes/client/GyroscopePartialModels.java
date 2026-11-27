package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public final class GyroscopePartialModels {
    public static final PartialModel GYROSCOPE_FLYWHEEL = model("flywheel");
    public static final PartialModel GYROSCOPE_INDICATOR = model("indicator");
    private static PartialModel model(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "block/gyroscope/" + path));
    }
    public static void init() {}
    private GyroscopePartialModels() {}
}
