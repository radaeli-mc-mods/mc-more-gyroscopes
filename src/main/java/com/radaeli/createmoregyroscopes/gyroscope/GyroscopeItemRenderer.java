/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class GyroscopeItemRenderer extends CustomRenderedItemModelRenderer {
   /** The standard item has always shown its flywheel lower than the placed block does. */
   private static final float STANDARD_ITEM_LIFT = 0.375F;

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
      Direction mount = block.mountDirection(item.getBlock().defaultBlockState());
      // The inline gyroscope is shown upright, as a vertical shaft segment.
      if (variant == GyroVariant.INLINE) {
         mount = Direction.DOWN;
      }

      Vector3f offset = variant == GyroVariant.STANDARD
         ? new Vector3f(0.0F, STANDARD_ITEM_LIFT, 0.0F)
         : GyroscopePose.rotorOffset(variant, mount);
      renderer.render(model.getOriginalModel(), light);
      ms.pushPose();
      ms.translate(offset.x, offset.y, offset.z);
      renderer.render(GyroscopePartialModels.rotor(variant).get(), light);
      ms.popPose();

      for (Direction side : GyroscopePose.visibleShafts(variant, mount)) {
         ms.pushPose();
         ms.mulPose(GyroscopePose.shaft(side, 0.0F, new Quaternionf()));
         renderer.render(AllPartialModels.SHAFT_HALF.get(), light);
         ms.popPose();
      }
   }
}
