/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual.Context;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.OrientedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class GyroscopeVisual extends AbstractBlockEntityVisual<GyroscopeBlockEntity> implements SimpleDynamicVisual {
   private final GyroVariant variant;
   private final Direction mount;
   private final OrientedInstance rotor;
   private final Direction[] shaftSides;
   private final OrientedInstance[] shafts;
   private final FlatLit[] lit;
   private final Quaternionf compensation = new Quaternionf();
   private final Quaternionf spin = new Quaternionf();
   private final Quaternionf rest = new Quaternionf();
   private final Quaternionf rotorOrientation = new Quaternionf();
   private final Quaternionf shaftOrientation = new Quaternionf();

   public GyroscopeVisual(VisualizationContext ctx, GyroscopeBlockEntity be, float partialTick) {
      super(ctx, be, partialTick);
      this.variant = be.variant();
      this.mount = ((GyroBlock)be.getBlockState().getBlock()).mountDirection(be.getBlockState());
      GyroscopePose.rotorRest(this.variant, this.mount, this.rest);
      Vector3f offset = GyroscopePose.rotorOffset(this.variant, this.mount);
      this.rotor = ((OrientedInstance)this.instancerProvider()
            .instancer(InstanceTypes.ORIENTED, Models.partial(GyroscopePartialModels.rotor(this.variant)))
            .createInstance())
         .position(this.getVisualPosition())
         .translatePosition(offset.x, offset.y, offset.z);
      this.shaftSides = GyroscopePose.visibleShafts(this.variant, this.mount);
      this.shafts = new OrientedInstance[this.shaftSides.length];
      var shaftModel = GyroscopePose.shaftScale(this.variant) != 1
         ? Models.partial(AllPartialModels.SHAFT_HALF, this.variant, GyroscopeVisual::transformShaft)
         : Models.partial(AllPartialModels.SHAFT_HALF);

      for (int i = 0; i < this.shafts.length; i++) {
         this.shafts[i] = ((OrientedInstance)this.instancerProvider()
               .instancer(InstanceTypes.ORIENTED, shaftModel)
               .createInstance())
            .position(this.getVisualPosition());
      }

      this.lit = new FlatLit[this.shafts.length + 1];
      this.lit[0] = this.rotor;
      System.arraycopy(this.shafts, 0, this.lit, 1, this.shafts.length);
      this.relight(this.lit);
   }

   /** Transform Create's mesh in memory; never copy its model or texture into our assets. */
   private static void transformShaft(GyroVariant variant, com.mojang.blaze3d.vertex.PoseStack pose) {
      pose.translate(0.5F, 0.5F, 0.5F);
      pose.mulPose(GyroscopePose.shaftTransform(variant, Direction.SOUTH, 0, new Matrix4f()));
      pose.translate(-0.5F, -0.5F, -0.5F);
   }

   public void beginFrame(Context context) {
      float partialTick = context.partialTick();
      float flywheelSpeed = this.blockEntity.effectiveSpeedAt(partialTick) * GyroscopePose.visualSpinMultiplier(this.variant) * 3.0F / 10.0F;
      float flywheelAngle = this.blockEntity.getAngle() + flywheelSpeed * partialTick;
      Direction.Axis axis = ((IRotate)this.blockState.getBlock()).getRotationAxis(this.blockState);
      float shaftAngle = KineticBlockEntityRenderer.getAngleForBe(this.blockEntity, this.pos, axis);
      this.computeCompensation(partialTick, this.compensation);
      GyroscopePose.rotorSpin(this.variant, this.blockState, (float)Math.toRadians(flywheelAngle), shaftAngle, this.spin);
      this.compensation.mul(this.rest, this.rotorOrientation).mul(this.spin);
      this.rotor.rotation(this.rotorOrientation).setChanged();

      for (int i = 0; i < this.shafts.length; i++) {
         GyroscopePose.shaft(this.shaftSides[i], shaftAngle, this.shaftOrientation);
         this.shafts[i].rotation(this.shaftOrientation).setChanged();
      }
   }

   public void updateLight(float partialTick) {
      this.relight(this.lit);
   }

   public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
      consumer.accept(this.rotor);

      for (OrientedInstance shaft : this.shafts) {
         consumer.accept(shaft);
      }
   }

   protected void _delete() {
      this.rotor.delete();

      for (OrientedInstance shaft : this.shafts) {
         shaft.delete();
      }
   }

   private void computeCompensation(float partialTick, Quaternionf dest) {
      ClientSubLevel subLevel = GyroscopePose.isGimballed(this.variant) ? Sable.HELPER.getContainingClient(this.blockEntity) : null;
      if (subLevel == null) {
         dest.identity();
      } else {
         dest.set(subLevel.renderPose(partialTick).orientation()).invert();
      }
   }
}
