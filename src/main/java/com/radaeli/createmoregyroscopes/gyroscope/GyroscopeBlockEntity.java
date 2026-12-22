/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class GyroscopeBlockEntity extends KineticBlockEntity implements BlockEntitySubLevelActor, GyroEntity {
   private static final float CHASE_RATE = 0.015625F;
   private static final float INDICATOR_CHASE_RATE = 0.15F;
   private static final int UNSTABLE_THRESHOLD = 50;
   private static final int LEVEL_THRESHOLD = 95;
   private static final int BAR_LENGTH = 18;
   private static final double UNIT_TOLERANCE = 1.0E-6;
   private final LerpedFloat effectiveSpeed = LerpedFloat.linear();
   private final LerpedFloat indicatorX = LerpedFloat.linear();
   private final LerpedFloat indicatorZ = LerpedFloat.linear();
   private float angle;
   private boolean effectiveSpeedInitialized = false;
   private byte stabilizedPercent;
   private byte capacityPercent;
   private double installedUnits;
   private int gyrosNeeded;
   private byte ownSignalX;
   private byte ownSignalZ;
   private boolean disabled;
   private int stiffnessReductionX;
   private int stiffnessReductionZ;
   private boolean controlledByShipController;

   public float effectiveSpeedAt(float partialTicks) {
      return this.effectiveSpeed.getValue(partialTicks);
   }

   public float getAngle() {
      return this.angle;
   }

   public double currentRpmScale() {
      return Math.min(Math.abs(this.effectiveSpeed.getValue()) / GyroscopeConfig.gyroscopeReferenceRpm(), 1.0);
   }

   public int getStabilizedPercent() {
      return Byte.toUnsignedInt(this.stabilizedPercent);
   }

   public int getOwnSignalX() {
      return Byte.toUnsignedInt(this.ownSignalX);
   }

   public int getOwnSignalZ() {
      return Byte.toUnsignedInt(this.ownSignalZ);
   }

   public float indicatorXAt(float partialTicks) {
      return this.indicatorX.getValue(partialTicks);
   }

   public float indicatorZAt(float partialTicks) {
      return this.indicatorZ.getValue(partialTicks);
   }

   public GyroVariant variant() {
      return ((GyroBlock)this.getBlockState().getBlock()).variant();
   }

   @Override
   public double powerScale() {
      return this.currentRpmScale();
   }

   @Override
   public double authorityMultiplier() {
      return this.variant().authorityMultiplier();
   }

   @Override
   public double stiffnessX() {
      double redstone = 1.0 - this.getOwnSignalX() / 15.0;
      if (this.stiffnessReductionX <= 0) {
         return redstone;
      }
      return Math.min((100 - this.stiffnessReductionX) / 100.0, redstone);
   }

   @Override
   public double stiffnessZ() {
      double redstone = 1.0 - this.getOwnSignalZ() / 15.0;
      if (this.stiffnessReductionZ <= 0) {
         return redstone;
      }
      return Math.min((100 - this.stiffnessReductionZ) / 100.0, redstone);
   }

   @Override
   public boolean isDisabled() {
      return this.disabled;
   }

   public boolean isEnabled() {
      return !this.disabled;
   }

   public void setEnabled(boolean enabled) {
      boolean newDisabled = !enabled;
      if (newDisabled != this.disabled) {
         this.disabled = newDisabled;
         this.setChanged();
         this.sendData();
      }
   }

   public int getConfigStiffnessX() {
      return Math.clamp(100 - this.stiffnessReductionX, 0, 100);
   }

   public void setConfigStiffnessX(int stiffnessPercent) {
      int clamped = Math.clamp(stiffnessPercent, 0, 100);
      int reduction = 100 - clamped;
      if (reduction != this.stiffnessReductionX) {
         this.stiffnessReductionX = reduction;
         this.setChanged();
         this.sendData();
      }
   }

   public int getConfigStiffnessZ() {
      return Math.clamp(100 - this.stiffnessReductionZ, 0, 100);
   }

   public void setConfigStiffnessZ(int stiffnessPercent) {
      int clamped = Math.clamp(stiffnessPercent, 0, 100);
      int reduction = 100 - clamped;
      if (reduction != this.stiffnessReductionZ) {
         this.stiffnessReductionZ = reduction;
         this.setChanged();
         this.sendData();
      }
   }

   public boolean isControlledByShipController() {
      return this.controlledByShipController;
   }

   @Override
   public void setControlledByShipController(boolean controlled) {
      if (controlled != this.controlledByShipController) {
         this.controlledByShipController = controlled;
         this.sendData();
      }
   }

   public int getCapacityPercent() {
      return Byte.toUnsignedInt(this.capacityPercent);
   }

   public double getInstalledUnits() {
      return this.installedUnits;
   }

   public int getGyrosNeeded() {
      return this.gyrosNeeded;
   }

   @Override
   public void setFleetState(int stabilized, int capacity, double units, int needed) {
      byte clampedStability = (byte)Math.max(0, Math.min(100, stabilized));
      byte clampedCapacity = (byte)Math.max(0, Math.min(100, capacity));
      if (clampedStability != this.stabilizedPercent || clampedCapacity != this.capacityPercent || units != this.installedUnits || needed != this.gyrosNeeded) {
         this.stabilizedPercent = clampedStability;
         this.capacityPercent = clampedCapacity;
         this.installedUnits = units;
         this.gyrosNeeded = needed;
         this.sendData();
      }
   }

   public GyroscopeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   protected AABB createRenderBoundingBox() {
      if (this.variant() != GyroVariant.STANDARD) {
         return new AABB(this.worldPosition);
      }
      return new AABB(
         this.worldPosition.getX() - 1,
         this.worldPosition.getY(),
         this.worldPosition.getZ() - 1,
         this.worldPosition.getX() + 2,
         this.worldPosition.getY() + 1,
         this.worldPosition.getZ() + 2
      );
   }

   public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
   }

   protected void read(CompoundTag compound, Provider registries, boolean clientPacket) {
      super.read(compound, registries, clientPacket);
      this.disabled = compound.contains("ConfigEnabled") && !compound.getBoolean("ConfigEnabled");
      this.stiffnessReductionX = compound.contains("ConfigStiffnessX")
         ? 100 - Math.clamp(compound.getInt("ConfigStiffnessX"), 0, 100)
         : 0;
      this.stiffnessReductionZ = compound.contains("ConfigStiffnessZ")
         ? 100 - Math.clamp(compound.getInt("ConfigStiffnessZ"), 0, 100)
         : 0;
      if (clientPacket) {
         this.effectiveSpeed.chase(this.getSpeed(), 0.015625, Chaser.EXP);
         this.stabilizedPercent = compound.getByte("StabilizedPercent");
         this.capacityPercent = compound.getByte("CapacityPercent");
         this.installedUnits = compound.getDouble("InstalledUnits");
         this.gyrosNeeded = compound.getInt("GyrosNeeded");
         this.ownSignalX = compound.getByte("OwnSignalX");
         this.ownSignalZ = compound.getByte("OwnSignalZ");
         this.controlledByShipController = compound.getBoolean("ControlledByShipController");
      }
   }

   public void write(CompoundTag compound, Provider registries, boolean clientPacket) {
      super.write(compound, registries, clientPacket);
      compound.putBoolean("ConfigEnabled", !this.disabled);
      compound.putInt("ConfigStiffnessX", this.getConfigStiffnessX());
      compound.putInt("ConfigStiffnessZ", this.getConfigStiffnessZ());
      if (clientPacket) {
         compound.putByte("StabilizedPercent", this.stabilizedPercent);
         compound.putByte("CapacityPercent", this.capacityPercent);
         compound.putDouble("InstalledUnits", this.installedUnits);
         compound.putInt("GyrosNeeded", this.gyrosNeeded);
         compound.putByte("OwnSignalX", this.ownSignalX);
         compound.putByte("OwnSignalZ", this.ownSignalZ);
         compound.putBoolean("ControlledByShipController", this.controlledByShipController);
      }
   }

   public void tick() {
      super.tick();
      float target = this.getSpeed();
      if (!this.effectiveSpeedInitialized) {
         this.effectiveSpeed.startWithValue(target);
         this.indicatorX.startWithValue(this.getOwnSignalX() / 15.0F);
         this.indicatorZ.startWithValue(this.getOwnSignalZ() / 15.0F);
         this.effectiveSpeedInitialized = true;
      }

      this.effectiveSpeed.chase(target, 0.015625, Chaser.EXP);
      this.effectiveSpeed.tickChaser();
      if (this.level != null) {
         if (this.level.isClientSide) {
            this.angle = this.angle + this.effectiveSpeed.getValue() * GyroscopePose.visualSpinMultiplier(this.variant()) * 3.0F / 10.0F;
            this.angle %= 360.0F;
            this.indicatorX.chase(this.getOwnSignalX() / 15.0F, 0.15F, Chaser.EXP);
            this.indicatorZ.chase(this.getOwnSignalZ() / 15.0F, 0.15F, Chaser.EXP);
            this.indicatorX.tickChaser();
            this.indicatorZ.tickChaser();
         } else {
            byte newX = (byte)Math.max(this.signalFrom(Direction.EAST), this.signalFrom(Direction.WEST));
            byte newZ = (byte)Math.max(this.signalFrom(Direction.NORTH), this.signalFrom(Direction.SOUTH));
            if (newX != this.ownSignalX || newZ != this.ownSignalZ) {
               this.ownSignalX = newX;
               this.ownSignalZ = newZ;
               this.sendData();
            }
         }
      }
   }

   private int signalFrom(Direction side) {
      BlockState state = this.getBlockState();
      if (!((GyroBlock)state.getBlock()).readsSignalFrom(state, side)) {
         return 0;
      }
      return this.level.getSignal(this.worldPosition.relative(side), side);
   }

   public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
      double partialPhysicsTick = SubLevelPhysicsSystem.getCurrentlySteppingSystem().getPartialPhysicsTick();
      GyroscopeController.tick(subLevel, partialPhysicsTick, handle, timeStep);
   }

   public void remove() {
      super.remove();
      if (this.level != null && !this.level.isClientSide) {
         if (Sable.HELPER.getContaining(this) instanceof ServerSubLevel server) {
            for (BlockEntitySubLevelActor actor : server.getPlot().getBlockEntityActors()) {
               if (actor != this && actor instanceof GyroParticipant) {
                  return;
               }
            }

            GyroscopeController.detach(server);
         }
      }
   }

   public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
      int stability = this.getStabilizedPercent();
      boolean underpowered = this.installedUnits + UNIT_TOLERANCE < this.gyrosNeeded;
      GyroscopeBlockEntity.StatusTier tier = GyroscopeBlockEntity.StatusTier.of(stability, this.effectiveSpeed.getValue() == 0.0F, underpowered);
      Component stateWord = Component.translatable(tier.langKey, new Object[]{Byte.toUnsignedInt(this.capacityPercent)}).withStyle(tier.color);
      tooltip.add(
         Component.literal("    ")
            .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.header", new Object[]{stateWord}).withStyle(ChatFormatting.WHITE))
      );
      int redBreak = (int)Math.round(9.0);
      int sigX = this.getOwnSignalX();
      int sigZ = this.getOwnSignalZ();
      boolean showStiffness = sigX > 0 || sigZ > 0;
      Component stabilitySpacer = showStiffness
         ? Component.translatable("tooltip.create_more_gyroscopes.gyroscope.stability_dots").withStyle(ChatFormatting.DARK_GRAY)
         : Component.literal(" ");
      tooltip.add(
         Component.literal("     ")
            .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.stability").withStyle(ChatFormatting.GRAY))
            .append(stabilitySpacer)
            .append(thresholdBar(stability / 100.0F, redBreak, 17, ChatFormatting.RED, ChatFormatting.YELLOW, ChatFormatting.GREEN))
      );
      if (showStiffness) {
         tooltip.add(axisLine("tooltip.create_more_gyroscopes.gyroscope.stiffness.x", sigX, ChatFormatting.GREEN));
         tooltip.add(axisLine("tooltip.create_more_gyroscopes.gyroscope.stiffness.z", sigZ, ChatFormatting.BLUE));
      }

      tooltip.add(Component.literal("     ").append(Component.translatable(
            "tooltip.create_more_gyroscopes.gyroscope.default_power_factor",
            Math.round(100 * this.variant().defaultAuthorityMultiplier)).withStyle(ChatFormatting.GRAY)));

      if (this.gyrosNeeded > 0) {
         Object[] units = new Object[]{formatUnits(this.installedUnits), this.gyrosNeeded};
         tooltip.add(
            Component.literal("     ")
               .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.units", units).withStyle(ChatFormatting.GRAY))
         );
      }
      if (this.disabled) {
         tooltip.add(
            Component.literal("     ")
               .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.disabled_note").withStyle(ChatFormatting.RED))
         );
      } else if (this.controlledByShipController) {
         tooltip.add(
            Component.literal("     ")
               .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.controller_override").withStyle(ChatFormatting.GOLD))
         );
      }

      tooltip.add(Component.empty());
      super.addToGoggleTooltip(tooltip, isPlayerSneaking);
      return true;
   }

   private static String formatUnits(double units) {
      return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(units);
   }

   private static Component axisLine(String labelKey, int signal, ChatFormatting color) {
      float stiffness = 1.0F - signal / 15.0F;
      return Component.literal("     ")
         .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.stiffness_indent").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.translatable(labelKey).withStyle(color))
         .append(Component.translatable(labelKey + "_dots").withStyle(ChatFormatting.DARK_GRAY))
         .append(stiffnessBar(stiffness, 18, color, ChatFormatting.DARK_GRAY));
   }

   private static MutableComponent stiffnessBar(float fraction, int total, ChatFormatting filledColor, ChatFormatting emptyColor) {
      int filled = Math.max(0, Math.min(total, Math.round(fraction * total)));
      return Component.empty().append(repeatBar(filled, filledColor)).append(repeatBar(total - filled, emptyColor));
   }

   private static MutableComponent thresholdBar(
      float fraction, int firstBreak, int secondBreak, ChatFormatting first, ChatFormatting second, ChatFormatting third
   ) {
      int filled = Math.max(0, Math.min(18, Math.round(fraction * 18.0F)));
      int firstFilled = Math.min(filled, firstBreak);
      int secondFilled = Math.max(0, Math.min(filled, secondBreak) - firstBreak);
      int thirdFilled = Math.max(0, filled - secondBreak);
      int empty = 18 - filled;
      return Component.empty()
         .append(repeatBar(firstFilled, first))
         .append(repeatBar(secondFilled, second))
         .append(repeatBar(thirdFilled, third))
         .append(repeatBar(empty, ChatFormatting.DARK_GRAY));
   }

   private static MutableComponent repeatBar(int count, ChatFormatting color) {
      return count <= 0 ? Component.empty() : Component.literal("|".repeat(count)).withStyle(color);
   }

   private enum StatusTier {
      OFF(ChatFormatting.GRAY, "tooltip.create_more_gyroscopes.gyroscope.status.off"),
      UNSTABLE(ChatFormatting.RED, "tooltip.create_more_gyroscopes.gyroscope.status.unstable"),
      UNDERPOWERED(ChatFormatting.GOLD, "tooltip.create_more_gyroscopes.gyroscope.status.underpowered"),
      STEADY(ChatFormatting.YELLOW, "tooltip.create_more_gyroscopes.gyroscope.status.steady"),
      LEVEL(ChatFormatting.GREEN, "tooltip.create_more_gyroscopes.gyroscope.status.level");

      final ChatFormatting color;
      final String langKey;

      StatusTier(final ChatFormatting color, final String langKey) {
         this.color = color;
         this.langKey = langKey;
      }

      static GyroscopeBlockEntity.StatusTier of(int stability, boolean off, boolean underpowered) {
         if (off) {
            return OFF;
         } else if (stability >= 95) {
            return LEVEL;
         } else if (underpowered) {
            return UNDERPOWERED;
         } else {
            return stability >= 50 ? STEADY : UNSTABLE;
         }
      }
   }
}

