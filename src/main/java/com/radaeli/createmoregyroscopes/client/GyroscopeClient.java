package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.*;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = CreateMoreGyroscopes.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GyroscopeClient {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        GyroscopePartialModels.init();
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(GyroscopeRegistry.GYROSCOPE_ENTITY.get())
                .factory(GyroscopeVisual::new).neverSkipVanillaRender().apply());
    }
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(GyroscopeRegistry.GYROSCOPE_ENTITY.get(), GyroscopeRenderer::new);
    }
    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        var renderer = new GyroscopeItemRenderer();
        event.registerItem(new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return renderer; }
        }, GyroscopeRegistry.GYROSCOPE_ITEM.get());
    }
    @SubscribeEvent
    public static void models(ModelEvent.ModifyBakingResult event) {
        var key = new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath(CreateMoreGyroscopes.MOD_ID, "placeholder_gyroscope"), "inventory");
        var original = event.getModels().get(key);
        if (original != null) event.getModels().put(key, new CustomRenderedItemModel(original));
    }
    private GyroscopeClient() {}
}
