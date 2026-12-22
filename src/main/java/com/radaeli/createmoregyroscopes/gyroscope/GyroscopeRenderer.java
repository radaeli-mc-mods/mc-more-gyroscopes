/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class GyroscopeRenderer extends SafeBlockEntityRenderer<GyroscopeBlockEntity> {
   static final int REDSTONE_OFF = -11140863;
   private static final int REDSTONE_ON = -3342336;

   public GyroscopeRenderer(Context context) {
   }

   protected void renderSafe(GyroscopeBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
      renderRedstoneStrips(be, partialTicks, ms, buffer, light);
      if (hasMotionBlurTrails(be.variant())) {
         renderMotionBlurTrails(be, partialTicks, ms, buffer, light);
      }
      if (!VisualizationManager.supportsVisualization(be.getLevel())) {
         VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
         BlockState state = be.getBlockState();
         GyroVariant variant = be.variant();
         Direction mount = ((GyroBlock)state.getBlock()).mountDirection(state);
         float flywheelSpeed = be.effectiveSpeedAt(partialTicks) * GyroscopePose.visualSpinMultiplier(variant) * 3.0F / 10.0F;
         float flywheelAngle = be.getAngle() + flywheelSpeed * partialTicks;
         float shaftAngle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), ((IRotate)state.getBlock()).getRotationAxis(state));
         ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);
         Quaternionf comp = subLevel != null && GyroscopePose.isGimballed(variant)
            ? new Quaternionf(subLevel.renderPose(partialTicks).orientation()).invert()
            : null;
         Vector3f offset = GyroscopePose.rotorOffset(variant, mount);
         Quaternionf spin = GyroscopePose.rotorSpin(variant, state, (float)Math.toRadians(flywheelAngle), shaftAngle, new Quaternionf());
         ms.pushPose();
         if (comp != null) {
            Vector3f pivot = GyroscopePose.compensationPivot(variant, mount);
            ms.translate(pivot.x, pivot.y, pivot.z);
            ms.mulPose(comp);
            ms.translate(-pivot.x, -pivot.y, -pivot.z);
         }

         CachedBuffers.partial(GyroscopePartialModels.rotor(variant), state)
            .translate(0.5F + offset.x, 0.5F + offset.y, 0.5F + offset.z)
            .rotate(GyroscopePose.rotorRest(variant, mount, new Quaternionf()))
            .rotate(spin)
            .translate(-0.5F, -0.5F, -0.5F)
            .light(light)
            .renderInto(ms, vb);
         ms.popPose();

         for (Direction side : GyroscopePose.visibleShafts(variant, mount)) {
            ms.pushPose();
            ms.translate(0.5F, 0.5F, 0.5F);
            ms.mulPose(GyroscopePose.shaftTransform(variant, side, shaftAngle, new Matrix4f()));
            ms.translate(-0.5F, -0.5F, -0.5F);
            CachedBuffers.partial(AllPartialModels.SHAFT_HALF, state)
               .light(light)
               .renderInto(ms, vb);
            ms.popPose();
         }
      }
   }

   private static boolean hasMotionBlurTrails(GyroVariant variant) {
      return switch (variant) {
         case STANDARD, SLAB, INLINE, MINI -> true;
         default -> false;
      };
   }

   private static void renderMotionBlurTrails(GyroscopeBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light) {
      float rpm = be.effectiveSpeedAt(partialTicks);
      float absRpm = Math.abs(rpm);
      float blur = Math.clamp((absRpm - 64.0F) / (256.0F - 64.0F), 0.0F, 1.0F);
      if (blur <= 0.01F) {
         return;
      }
      BlockState state = be.getBlockState();
      GyroVariant variant = be.variant();
      Direction mount = ((GyroBlock)state.getBlock()).mountDirection(state);
      float flywheelSpeed = rpm * GyroscopePose.visualSpinMultiplier(variant) * 3.0F / 10.0F;
      float flywheelAngle = be.getAngle() + flywheelSpeed * partialTicks;
      float shaftAngle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), ((IRotate)state.getBlock()).getRotationAxis(state));
      ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);
      Quaternionf comp = subLevel != null && GyroscopePose.isGimballed(variant)
         ? new Quaternionf(subLevel.renderPose(partialTicks).orientation()).invert()
         : null;
      Vector3f offset = GyroscopePose.rotorOffset(variant, mount);
      Quaternionf rest = GyroscopePose.rotorRest(variant, mount, new Quaternionf());
      VertexConsumer translucentVb = buffer.getBuffer(RenderType.translucent());
      float sign = Math.signum(rpm);

      float[] trailOffsets = { -16.0F, -32.0F };
      float[] trailScales = { 0.996F, 0.992F };
      int[] trailAlphas = { Math.round(80 * blur), Math.round(40 * blur) };
      int[][] trailRgb = { { 255, 240, 200 }, { 255, 232, 185 } };

      for (int i = 0; i < trailOffsets.length; i++) {
         float trailRad = (float)Math.toRadians(trailOffsets[i] * sign);
         Quaternionf spin = GyroscopePose.rotorSpin(variant, state,
            (float)Math.toRadians(flywheelAngle) + trailRad,
            shaftAngle + trailRad,
            new Quaternionf());
         ms.pushPose();
         if (comp != null) {
            Vector3f pivot = GyroscopePose.compensationPivot(variant, mount);
            ms.translate(pivot.x, pivot.y, pivot.z);
            ms.mulPose(comp);
            ms.translate(-pivot.x, -pivot.y, -pivot.z);
         }
         ms.translate(0.5F + offset.x, 0.5F + offset.y, 0.5F + offset.z);
         ms.scale(trailScales[i], trailScales[i], trailScales[i]);
         ms.translate(-0.5F - offset.x, -0.5F - offset.y, -0.5F - offset.z);

         CachedBuffers.partial(GyroscopePartialModels.rotor(variant), state)
            .translate(0.5F + offset.x, 0.5F + offset.y, 0.5F + offset.z)
            .rotate(rest)
            .rotate(spin)
            .translate(-0.5F, -0.5F, -0.5F)
            .color(trailRgb[i][0], trailRgb[i][1], trailRgb[i][2], trailAlphas[i])
            .light(light)
            .renderInto(ms, translucentVb);
         ms.popPose();
      }
   }

   private static void renderRedstoneStrips(GyroscopeBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light) {
      BlockState state = be.getBlockState();
      Direction mount = ((GyroBlock)state.getBlock()).mountDirection(state);
      VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
      ms.pushPose();
      if (mount != Direction.DOWN) {
         ms.translate(0.5F, 0.5F, 0.5F);
         ms.mulPose(GyroscopePose.mount(mount, new Quaternionf()));
         ms.translate(-0.5F, -0.5F, -0.5F);
      }

      CachedBuffers.partial(GyroscopePartialModels.indicator(be.variant()), state)
         .color(redstoneTint(be.indicatorZAt(partialTicks)))
         .light(light)
         .renderInto(ms, vb);
      CachedBuffers.partial(GyroscopePartialModels.indicator(be.variant()), state)
         .translate(0.5F, 0.0F, 0.5F)
         .rotateYDegrees(90.0F)
         .translate(-0.5F, 0.0F, -0.5F)
         .color(redstoneTint(be.indicatorXAt(partialTicks)))
         .light(light)
         .renderInto(ms, vb);
      ms.popPose();
   }

   private static int redstoneTint(float fraction) {
      return Color.mixColors(REDSTONE_OFF, REDSTONE_ON, fraction);
   }
}
