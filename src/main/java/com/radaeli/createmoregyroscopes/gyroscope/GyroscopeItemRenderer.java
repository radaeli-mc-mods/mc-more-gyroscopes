/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class GyroscopeItemRenderer extends CustomRenderedItemModelRenderer {
    @Override
    protected void render(
            ItemStack stack,
            CustomRenderedItemModel model,
            PartialItemModelRenderer renderer,
            ItemDisplayContext transformType,
            PoseStack ms,
            MultiBufferSource buffer,
            int light,
            int overlay
    ) {
        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof GyroBlock block)) {
            return;
        }

        GyroVariant variant = block.variant();
        BlockState state = item.getBlock().defaultBlockState();
        Direction mount = block.mountDirection(state);
        // The inline gyroscope is shown upright, as a vertical shaft segment.
        if (variant == GyroVariant.INLINE) {
            mount = Direction.DOWN;
        }

        // The item shows the rotor where the placed block does.
        Vector3f offset = GyroscopePose.rotorOffset(variant, mount);
        renderer.render(model.getOriginalModel(), light);
        ms.pushPose();
        ms.translate(offset.x, offset.y, offset.z);
        renderer.render(GyroscopePartialModels.rotor(variant).get(), light);
        ms.popPose();

        for (Direction side : GyroscopePose.visibleShafts(variant, mount)) {
            ms.pushPose();
            ms.mulPose(GyroscopePose.shaftTransform(variant, side, 0.0F, new Matrix4f()));
            renderer.render(AllPartialModels.SHAFT_HALF.get(), light);
            ms.popPose();
        }

        if (variant == GyroVariant.STANDARD) {
            ms.pushPose();
            ms.translate(-0.5F, -0.5F, -0.5F);
            CachedBuffers.partial(GyroscopePartialModels.indicator(variant), state)
                    .color(GyroscopeRenderer.REDSTONE_OFF)
                    .light(light)
                    .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
            CachedBuffers.partial(GyroscopePartialModels.indicator(variant), state)
                    .translate(0.5F, 0.0F, 0.5F)
                    .rotateYDegrees(90.0F)
                    .translate(-0.5F, 0.0F, -0.5F)
                    .color(GyroscopeRenderer.REDSTONE_OFF)
                    .light(light)
                    .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
            ms.popPose();
        } else if (variant == GyroVariant.ELECTRIC) {
            ms.pushPose();
            ms.translate(-0.5F, -0.5F, -0.5F);
            CachedBuffers.partial(GyroscopePartialModels.ELECTRIC_LED, state)
                    .color(PoweredGyroRenderer.LED_GREEN)
                    .light(LightTexture.FULL_BRIGHT)
                    .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
            ms.popPose();
        } else if (variant == GyroVariant.MINI_BATTERY) {
            ms.pushPose();
            ms.translate(-0.5F, -0.5F, -0.5F);
            PoweredGyroRenderer.renderBatterySegments(state, MiniBatteryGyroscopeItem.chargeFraction(stack), true, ms, buffer, light);
            ms.popPose();
        }
    }
}
