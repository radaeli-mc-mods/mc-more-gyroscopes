package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.GyroControllerRenderer;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeItemRenderer;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeRenderer;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeVisual;
import com.radaeli.createmoregyroscopes.gyroscope.PoweredGyroRenderer;
import com.radaeli.createmoregyroscopes.gyroscope.PoweredGyroVisual;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

@EventBusSubscriber(modid = CreateMoreGyroscopes.MOD_ID, value = Dist.CLIENT)
public final class GyroscopeClient {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        GyroscopePartialModels.init();
        event.enqueueWork(() -> {
            SimpleBlockEntityVisualizer.builder(GyroscopeRegistry.GYROSCOPE_ENTITY.get())
                    .factory(GyroscopeVisual::new).neverSkipVanillaRender().apply();
            SimpleBlockEntityVisualizer.builder(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get())
                    .factory(PoweredGyroVisual::new).neverSkipVanillaRender().apply();
        });
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(GyroscopeRegistry.GYROSCOPE_ENTITY.get(), GyroscopeRenderer::new);
        event.registerBlockEntityRenderer(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(), PoweredGyroRenderer::new);
        event.registerBlockEntityRenderer(GyroscopeRegistry.GYRO_CONTROLLER_ENTITY.get(), GyroControllerRenderer::new);
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        var renderer = new GyroscopeItemRenderer();
        var extension = new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return renderer; }
        };
        GyroscopeRegistry.items().forEach(item -> event.registerItem(extension, item.get()));
    }

    @SubscribeEvent
    public static void models(ModelEvent.ModifyBakingResult event) {
        for (DeferredItem<?> item : GyroscopeRegistry.items()) {
            var key = ModelResourceLocation.inventory(item.getId());
            var original = event.getModels().get(key);
            if (original != null) event.getModels().put(key, new CustomRenderedItemModel(original));
        }
    }

    private GyroscopeClient() {}
}
