package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.*;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.LoggerFactory;

/**
 * Compiled only with -PclientSmokeTest. Checks client registrations after model baking, then builds an
 * isolated flat world to check kinetics, sublevel stabilization and rendering of every gyroscope shape.
 */
@EventBusSubscriber(modid=CreateMoreGyroscopes.MOD_ID,value=Dist.CLIENT)
public final class ClientSmokeCheck {
    static final List<String> checks=new ArrayList<>();
    private static boolean started;

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        var mc=Minecraft.getInstance();
        if(started) { SmokeWorld.tick(mc); return; }
        if(!(mc.screen instanceof TitleScreen) || mc.getOverlay()!=null) return;
        started=true;
        checkRegistrations(mc);
        SmokeWorld.create(mc);
    }

    private static void checkRegistrations(Minecraft mc) {
        var missing=mc.getModelManager().getMissingModel();
        for(var holder:GyroscopeRegistry.blocks()) {
            var block=holder.get();
            var variant=((GyroBlock)block).variant();
            for(var state:block.getStateDefinition().getPossibleStates()) {
                var model=mc.getBlockRenderer().getBlockModel(state);
                require(model!=missing,"block model "+state);
                // The compact variants include their neutral rotor in the bounds comparison.
                var expected=state.getCollisionShape(mc.level,BlockPos.ZERO,CollisionContext.empty()).bounds();
                var actual=bakedBounds(model,state,new org.joml.Vector3f());
                if(variant==GyroVariant.MINI || variant==GyroVariant.SLAB || variant==GyroVariant.MINI_BATTERY) {
                    var mount=((GyroBlock)block).mountDirection(state);
                    var offset=GyroscopePose.rotorOffset(variant,mount);
                    var rest=GyroscopePose.rotorRest(variant,mount,new org.joml.Quaternionf());
                    actual=actual.minmax(bakedBounds(GyroscopePartialModels.rotor(variant).get(),null,offset,rest));
                }
                require(close(expected,actual),"baked bounds "+state+" expected "+expected+" got "+actual);
                if(variant.isKinetic()) {
                    var be=new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(),BlockPos.ZERO,state);
                    require(mc.getBlockEntityRenderDispatcher().getRenderer(be) instanceof GyroscopeRenderer,"block renderer "+state);
                } else {
                    var be=new PoweredGyroBlockEntity(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(),BlockPos.ZERO,state);
                    require(mc.getBlockEntityRenderDispatcher().getRenderer(be) instanceof PoweredGyroRenderer,"powered block renderer "+state);
                }
            }
            var stack=new ItemStack(block);
            require(mc.getItemRenderer().getModel(stack,null,null,0) instanceof CustomRenderedItemModel,"custom item model "+variant);
            require(IClientItemExtensions.of(stack).getCustomRenderer() instanceof GyroscopeItemRenderer,"item renderer "+variant);
            var partials=new ArrayList<dev.engine_room.flywheel.lib.model.baked.PartialModel>(
                    List.of(GyroscopePartialModels.rotor(variant),GyroscopePartialModels.indicator(variant)));
            if(variant==GyroVariant.ELECTRIC) partials.add(GyroscopePartialModels.ELECTRIC_LED);
            if(variant==GyroVariant.MINI_BATTERY) partials.add(GyroscopePartialModels.MINI_BATTERY_SEGMENT);
            for(var partial:partials) {
                require(partial.get()!=missing,"partial model "+variant);
                require(hasQuads(partial.get()),"partial geometry "+variant);
            }
            checks.add(variant.id+": states, baked bounds, renderers, item and partial models");
        }
        var ctrlBlock=GyroscopeRegistry.GYRO_CONTROLLER.get();
        for(var state:ctrlBlock.getStateDefinition().getPossibleStates()) {
            var model=mc.getBlockRenderer().getBlockModel(state);
            require(model!=missing,"block model "+state);
            var expected=state.getCollisionShape(mc.level,BlockPos.ZERO,CollisionContext.empty()).bounds();
            var actual=bakedBounds(model,state,new org.joml.Vector3f());
            require(close(expected,actual),"baked bounds "+state+" expected "+expected+" got "+actual);
        }
        require(mc.getItemRenderer().getModel(new ItemStack(ctrlBlock),null,null,0)!=missing,"gyro_controller item model");
        checks.add("gyro_controller: states, baked bounds and item model");
    }

    static void checkTabAndRecipes(Level level) {
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), false, level.registryAccess());
        var tab = GyroscopeRegistry.GYROSCOPES_TAB.get();
        require(tab.getIconItem().is(GyroscopeRegistry.SLAB_GYROSCOPE_ITEM.get()), "Slab Gyroscope tab icon");
        var tabItems = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
        require(tabItems.equals(GyroscopeRegistry.allTabItems().stream().map(holder -> holder.get()).toList()),
                "creative tab displays all seven gyroscopes and the gyro controller in order");
        checks.add("creative tab: Slab Gyroscope icon and all " + tabItems.size() + " mod items");

        var mechanism = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath("simulated", "gyroscopic_mechanism")).orElseThrow();
        var recipes = level.getRecipeManager();
        for (var holder : GyroscopeRegistry.allTabItems()) {
            var recipe = (ShapedRecipe) recipes.byKey(holder.getId()).orElseThrow().value();
            var stacks = recipe.getIngredients().stream().map(ingredient ->
                    ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0]).toList();
            require(stacks.stream().filter(stack -> stack.is(mechanism)).count() == 1,
                    "exactly one Gyroscopic Mechanism in " + holder.getId());
            var input = CraftingInput.of(recipe.getWidth(), recipe.getHeight(), stacks);
            var matched = recipes.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
            var result = matched.value().assemble(input, level.registryAccess());
            require(result.is(holder.get()) && result.getCount() == 1, "crafting result for " + holder.getId());
        }
        checks.add("crafting: " + GyroscopeRegistry.allTabItems().size() + " shaped recipes, each using one Gyroscopic Mechanism");
    }

    private static boolean hasQuads(net.minecraft.client.resources.model.BakedModel model) {
        var rand = RandomSource.create();
        if (!model.getQuads(null, null, rand).isEmpty()) return true;
        for (var side : net.minecraft.core.Direction.values()) {
            if (!model.getQuads(null, side, rand).isEmpty()) return true;
        }
        return false;
    }

    private static AABB bakedBounds(net.minecraft.client.resources.model.BakedModel model,BlockState state,org.joml.Vector3f offset) {
        return bakedBounds(model,state,offset,new org.joml.Quaternionf());
    }

    /** Model bounds after turning it about the block centre (the rotor's rest attitude) and moving it by offset. */
    private static AABB bakedBounds(net.minecraft.client.resources.model.BakedModel model,BlockState state,org.joml.Vector3f offset,org.joml.Quaternionf turn) {
        double[] min={9,9,9}, max={-9,-9,-9};
        var sides=new ArrayList<net.minecraft.core.Direction>(List.of(net.minecraft.core.Direction.values()));
        sides.add(null);
        for(var side:sides) {
            for(var quad:model.getQuads(state,side,RandomSource.create())) {
                int[] data=quad.getVertices();
                for(int vertex=0;vertex<4;vertex++) {
                    var p=new org.joml.Vector3f(Float.intBitsToFloat(data[vertex*8]),Float.intBitsToFloat(data[vertex*8+1]),Float.intBitsToFloat(data[vertex*8+2]));
                    p.sub(.5f,.5f,.5f).rotate(turn).add(.5f,.5f,.5f).add(offset);
                    for(int axis=0;axis<3;axis++) { min[axis]=Math.min(min[axis],p.get(axis)); max[axis]=Math.max(max[axis],p.get(axis)); }
                }
            }
        }
        return new AABB(min[0],min[1],min[2],max[0],max[1],max[2]);
    }

    private static boolean close(AABB a,AABB b) {
        double e=1e-4;
        return Math.abs(a.minX-b.minX)<e&&Math.abs(a.minY-b.minY)<e&&Math.abs(a.minZ-b.minZ)<e
                &&Math.abs(a.maxX-b.maxX)<e&&Math.abs(a.maxY-b.maxY)<e&&Math.abs(a.maxZ-b.maxZ)<e;
    }

    static void finish(Minecraft mc) throws Exception {
        var json=new com.google.gson.JsonObject();
        json.addProperty("status","passed");
        json.addProperty("backend",dev.engine_room.flywheel.api.backend.Backend.REGISTRY.getId(
                dev.engine_room.flywheel.api.backend.BackendManager.currentBackend()).toString());
        json.addProperty("visualization",dev.engine_room.flywheel.api.visualization.VisualizationManager.supportsVisualization(mc.level));
        var list=new com.google.gson.JsonArray(); checks.forEach(list::add); json.add("checks",list);
        Files.writeString(Path.of("gyroscope-client-smoke.json"),new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json));
        LoggerFactory.getLogger(CreateMoreGyroscopes.MOD_ID).info("GYROSCOPE_CLIENT_SMOKE_PASSED: {}",checks);
        mc.stop();
    }

    static void require(boolean condition,String check) { if(!condition) throw new IllegalStateException("Gyroscope client smoke failed: "+check); }
}
