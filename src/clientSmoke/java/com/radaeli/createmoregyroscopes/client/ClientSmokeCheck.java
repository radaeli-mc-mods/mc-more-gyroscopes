package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.*;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import java.nio.file.*;
import org.slf4j.LoggerFactory;

/** Compiled only with -PclientSmokeTest; checks real client registrations after model baking. */
@EventBusSubscriber(modid=CreateMoreGyroscopes.MOD_ID,value=Dist.CLIENT)
public final class ClientSmokeCheck {
    private static boolean finished;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        var mc=Minecraft.getInstance();
        if(finished || !(mc.screen instanceof TitleScreen) || mc.getOverlay()!=null) return;
        finished=true;
        var missing=mc.getModelManager().getMissingModel();
        var block=GyroscopeRegistry.GYROSCOPE.get();
        for(var state:block.getStateDefinition().getPossibleStates()) {
            require(mc.getBlockRenderer().getBlockModel(state)!=missing,"block model "+state);
        }
        var be=new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(),BlockPos.ZERO,block.defaultBlockState());
        require(mc.getBlockEntityRenderDispatcher().getRenderer(be) instanceof GyroscopeRenderer,"block renderer");
        var stack=new ItemStack(GyroscopeRegistry.GYROSCOPE_ITEM.get());
        require(mc.getItemRenderer().getModel(stack,null,null,0) instanceof CustomRenderedItemModel,"custom baked item model");
        require(IClientItemExtensions.of(stack).getCustomRenderer() instanceof GyroscopeItemRenderer,"item renderer");
        for(var partial:new dev.engine_room.flywheel.lib.model.baked.PartialModel[]{GyroscopePartialModels.GYROSCOPE_FLYWHEEL,GyroscopePartialModels.GYROSCOPE_INDICATOR}) {
            require(partial.get()!=missing,"partial model");
            require(!partial.get().getQuads(null,null,RandomSource.create()).isEmpty(),"partial geometry");
        }
        Files.writeString(Path.of("gyroscope-client-smoke.json"),"{\"status\":\"passed\",\"checks\":[\"title screen\",\"both mounts baked\",\"block renderer\",\"item model\",\"item renderer\",\"flywheel geometry\",\"indicator geometry\"]}\n");
        LoggerFactory.getLogger(CreateMoreGyroscopes.MOD_ID).info("GYROSCOPE_CLIENT_SMOKE_PASSED: title screen, block mounts, renderers, item and both partial models");
        mc.stop();
    }
    private static void require(boolean condition,String check) { if(!condition) throw new IllegalStateException("Gyroscope client smoke failed: "+check); }
}
