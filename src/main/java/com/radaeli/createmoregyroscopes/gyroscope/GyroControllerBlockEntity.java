package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.api.AttitudeCommandTarget;
import com.radaeli.createmoregyroscopes.api.GyroStatus;
import com.radaeli.createmoregyroscopes.api.YawMode;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Ship-wide controller governing target attitude, yaw mode, and response tuning. */
public class GyroControllerBlockEntity extends BlockEntity
        implements BlockEntitySubLevelActor, IHaveGoggleInformation, AttitudeCommandTarget {
    private static final double TELEMETRY_EPSILON = 0.05;

    private final GyroProfile settings = new GyroProfile();

    private boolean active = false;
    private boolean onSubLevel = false;
    private int stabilizedPercent = 0;
    private int capacityPercent = 0;
    private double installedUnits = 0.0;
    private int gyrosNeeded = 0;
    private double currentTiltXDeg = 0.0;
    private double currentTiltZDeg = 0.0;
    private double currentHeadingDeg = 0.0;

    public GyroControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public GyroControllerBlockEntity(BlockPos pos, BlockState state) {
        this(GyroscopeRegistry.GYRO_CONTROLLER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GyroControllerBlockEntity controller) {
        if (level.isClientSide) {
            return;
        }
        boolean sub = Sable.HELPER.getContaining(controller) instanceof ServerSubLevel;
        if (!sub) {
            if (controller.onSubLevel || controller.active || controller.stabilizedPercent != 0
                    || controller.capacityPercent != 0 || controller.installedUnits != 0.0 || controller.gyrosNeeded != 0) {
                controller.onSubLevel = false;
                controller.active = false;
                controller.stabilizedPercent = 0;
                controller.capacityPercent = 0;
                controller.installedUnits = 0.0;
                controller.gyrosNeeded = 0;
                controller.currentTiltXDeg = 0.0;
                controller.currentTiltZDeg = 0.0;
                controller.currentHeadingDeg = 0.0;
                controller.syncToClient();
            }
        } else if (!controller.onSubLevel) {
            controller.onSubLevel = true;
            controller.syncToClient();
        }
    }

    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        double partialPhysicsTick = SubLevelPhysicsSystem.getCurrentlySteppingSystem().getPartialPhysicsTick();
        GyroscopeController.tick(subLevel, partialPhysicsTick, handle, timeStep);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && !this.level.isClientSide
                && Sable.HELPER.getContaining(this) instanceof ServerSubLevel server) {
            for (BlockEntitySubLevelActor actor : server.getPlot().getBlockEntityActors()) {
                if (actor != this && (actor instanceof GyroParticipant || actor instanceof GyroControllerBlockEntity)) {
                    return;
                }
            }
            GyroscopeController.detach(server);
        }
    }

    public GyroProfile settings() {
        return this.settings;
    }

    public boolean isActiveController() {
        return this.active;
    }

    public boolean isOnSubLevel() {
        return this.onSubLevel;
    }

    void updateTelemetry(boolean active, int stabilizedPercent, int capacityPercent, double installedUnits,
                         int gyrosNeeded, double tiltXDeg, double tiltZDeg, double headingDeg) {
        int clampedStability = Math.clamp(stabilizedPercent, 0, 100);
        int clampedCapacity = Math.clamp(capacityPercent, 0, 100);
        boolean changed = !this.onSubLevel
                || this.active != active
                || this.stabilizedPercent != clampedStability
                || this.capacityPercent != clampedCapacity
                || Double.compare(this.installedUnits, installedUnits) != 0
                || this.gyrosNeeded != gyrosNeeded
                || Math.abs(this.currentTiltXDeg - tiltXDeg) >= TELEMETRY_EPSILON
                || Math.abs(this.currentTiltZDeg - tiltZDeg) >= TELEMETRY_EPSILON
                || Math.abs(this.currentHeadingDeg - headingDeg) >= TELEMETRY_EPSILON;
        this.onSubLevel = true;
        this.active = active;
        this.stabilizedPercent = clampedStability;
        this.capacityPercent = clampedCapacity;
        this.installedUnits = installedUnits;
        this.gyrosNeeded = gyrosNeeded;
        this.currentTiltXDeg = tiltXDeg;
        this.currentTiltZDeg = tiltZDeg;
        this.currentHeadingDeg = headingDeg;
        if (changed) {
            syncToClient();
        }
    }

    // --- AttitudeCommandTarget ---

    @Override
    public void setTarget(double angleXDeg, double angleZDeg) {
        this.settings.setTargetAngleXDeg(angleXDeg);
        this.settings.setTargetAngleZDeg(angleZDeg);
        markUpdated();
    }

    @Override
    public void setStiffness(double x, double z) {
        this.settings.setStiffnessX((int) Math.round(Math.clamp(x, 0.0, 1.0) * 100.0));
        this.settings.setStiffnessZ((int) Math.round(Math.clamp(z, 0.0, 1.0) * 100.0));
        markUpdated();
    }

    public void setStiffnessPercent(int xPercent, int zPercent) {
        this.settings.setStiffnessX(xPercent);
        this.settings.setStiffnessZ(zPercent);
        markUpdated();
    }

    @Override
    public void setYawMode(YawMode mode) {
        if (mode == null) {
            return;
        }
        if (mode == YawMode.HOLD && this.settings.yawMode() != YawMode.HOLD) {
            this.settings.setTargetHeadingDeg(this.currentHeadingDeg);
        }
        this.settings.setYawMode(mode);
        markUpdated();
    }

    @Override
    public void setYawMode(YawMode mode, double headingDeg) {
        if (mode == null) {
            return;
        }
        this.settings.setYawMode(mode);
        this.settings.setTargetHeadingDeg(headingDeg);
        markUpdated();
    }

    public void captureCurrentHeading() {
        this.settings.setTargetHeadingDeg(this.currentHeadingDeg);
        markUpdated();
    }

    public void applyPreset(String preset) {
        if (this.settings.applyPreset(preset)) {
            markUpdated();
        }
    }

    @Override
    public void setAuthorityLimit(int percent) {
        this.settings.setAuthorityLimitPercent(percent);
        markUpdated();
    }

    @Override
    public void setResponse(double omega, double damping) {
        this.settings.setOmega(omega);
        this.settings.setDamping(damping);
        markUpdated();
    }

    public void resetSettings() {
        this.settings.resetToDefaults();
        markUpdated();
    }

    @Override
    public GyroStatus getStatus() {
        return new GyroStatus(
                this.active,
                this.stabilizedPercent,
                this.capacityPercent,
                this.installedUnits,
                this.gyrosNeeded,
                this.currentTiltXDeg,
                this.currentTiltZDeg,
                this.currentHeadingDeg,
                this.settings.targetAngleXDeg(),
                this.settings.targetAngleZDeg(),
                this.settings.stiffnessX() / 100.0,
                this.settings.stiffnessZ() / 100.0,
                this.settings.yawMode(),
                this.settings.targetHeadingDeg(),
                this.settings.omega(),
                this.settings.damping(),
                this.settings.authorityLimitPercent()
        );
    }

    private void markUpdated() {
        this.setChanged();
        syncToClient();
    }

    private void syncToClient() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // --- Persistence & sync ---

    @Override
    protected void saveAdditional(CompoundTag tag, Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Settings", this.settings.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Settings", Tag.TAG_COMPOUND)) {
            this.settings.load(tag.getCompound("Settings"));
        } else {
            this.settings.resetToDefaults();
        }
        if (tag.contains("Active")) {
            this.active = tag.getBoolean("Active");
            this.onSubLevel = tag.getBoolean("OnSubLevel");
            this.stabilizedPercent = Math.clamp(tag.getInt("StabilizedPercent"), 0, 100);
            this.capacityPercent = Math.clamp(tag.getInt("CapacityPercent"), 0, 100);
            this.installedUnits = tag.getDouble("InstalledUnits");
            this.gyrosNeeded = tag.getInt("GyrosNeeded");
            this.currentTiltXDeg = tag.getDouble("TiltX");
            this.currentTiltZDeg = tag.getDouble("TiltZ");
            this.currentHeadingDeg = tag.getDouble("Heading");
        }
    }

    @Override
    public CompoundTag getUpdateTag(Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put("Settings", this.settings.save());
        tag.putBoolean("Active", this.active);
        tag.putBoolean("OnSubLevel", this.onSubLevel);
        tag.putInt("StabilizedPercent", this.stabilizedPercent);
        tag.putInt("CapacityPercent", this.capacityPercent);
        tag.putDouble("InstalledUnits", this.installedUnits);
        tag.putInt("GyrosNeeded", this.gyrosNeeded);
        tag.putDouble("TiltX", this.currentTiltXDeg);
        tag.putDouble("TiltZ", this.currentTiltZDeg);
        tag.putDouble("Heading", this.currentHeadingDeg);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Create goggles tooltip ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        String prefix = "tooltip.create_more_gyroscopes.gyro_controller.";
        Component statusWord = !this.onSubLevel
                ? Component.translatable(prefix + "status.ground").withStyle(ChatFormatting.GRAY)
                : this.active
                ? Component.translatable(prefix + "status.active").withStyle(ChatFormatting.GREEN)
                : Component.translatable(prefix + "status.inactive").withStyle(ChatFormatting.RED);

        tooltip.add(Component.literal("    ")
                .append(Component.translatable(prefix + "header", statusWord).withStyle(ChatFormatting.WHITE)));

        if (this.onSubLevel && !this.active) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable(prefix + "duplicate_note").withStyle(ChatFormatting.GOLD)));
        }

        if (this.onSubLevel && this.active) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable(prefix + "telemetry",
                            this.stabilizedPercent, this.capacityPercent,
                            formatUnits(this.installedUnits), this.gyrosNeeded).withStyle(ChatFormatting.GRAY)));
        }

        String yawKey = prefix + "yaw." + this.settings.yawMode().id();
        Component yawValue = this.settings.yawMode() == YawMode.HOLD
                ? Component.translatable(yawKey, Math.round(this.settings.targetHeadingDeg()))
                : Component.translatable(yawKey);
        tooltip.add(Component.literal("     ")
                .append(Component.translatable(prefix + "yaw_line", yawValue).withStyle(ChatFormatting.GRAY)));

        if (Math.abs(this.settings.targetAngleXDeg()) > 0.05 || Math.abs(this.settings.targetAngleZDeg()) > 0.05) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable(prefix + "target_line",
                            String.format(Locale.ROOT, "%+.1f", this.settings.targetAngleXDeg()),
                            String.format(Locale.ROOT, "%+.1f", this.settings.targetAngleZDeg()))
                            .withStyle(ChatFormatting.GRAY)));
        }

        tooltip.add(Component.empty());
        return true;
    }

    private static String formatUnits(double units) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(units);
    }
}
