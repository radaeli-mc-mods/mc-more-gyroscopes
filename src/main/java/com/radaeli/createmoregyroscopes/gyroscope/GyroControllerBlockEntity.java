package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.api.AttitudeCommandTarget;
import com.radaeli.createmoregyroscopes.api.GyroStatus;
import com.radaeli.createmoregyroscopes.api.YawMode;
import com.simibubi.create.Create;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Ship-wide controller governing target attitude, yaw mode, and response tuning. */
public class GyroControllerBlockEntity extends BlockEntity
        implements BlockEntitySubLevelActor, IHaveGoggleInformation, AttitudeCommandTarget {
    private static final double TELEMETRY_EPSILON = 0.05;

    /** Joins and leaves Create's Redstone Link network; replaceable so tests need no running Create. */
    interface LinkNetwork {
        void add(Level level, IRedstoneLinkable link);

        void remove(Level level, IRedstoneLinkable link);
    }

    private static final LinkNetwork CREATE_NETWORK = new LinkNetwork() {
        @Override
        public void add(Level level, IRedstoneLinkable link) {
            Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, link);
        }

        @Override
        public void remove(Level level, IRedstoneLinkable link) {
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, link);
        }
    };

    private static LinkNetwork linkNetwork = CREATE_NETWORK;

    static void useLinkNetwork(LinkNetwork network) {
        linkNetwork = network == null ? CREATE_NETWORK : network;
    }

    private final GyroProfile settings = new GyroProfile();
    private final GyroLinkConfig links = new GyroLinkConfig();
    private final List<GyroLinkReceiver> linkReceivers = new ArrayList<>();
    private boolean linksRegistered = false;
    /**
     * The target attitude the controller applies (stored target plus link offsets). The server keeps it current and
     * sends it with the block update, so the swashplate on the client follows the links, which only the server sees.
     */
    private double appliedTargetXDeg = 0.0;
    private double appliedTargetZDeg = 0.0;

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
        for (GyroLinkChannel channel : GyroLinkChannel.values()) {
            for (GyroLinkConfig.Direction direction : GyroLinkConfig.Direction.values()) {
                this.linkReceivers.add(new GyroLinkReceiver(this, this.links.channel(channel), direction));
            }
        }
    }

    public GyroControllerBlockEntity(BlockPos pos, BlockState state) {
        this(GyroscopeRegistry.GYRO_CONTROLLER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GyroControllerBlockEntity controller) {
        if (level.isClientSide) {
            return;
        }
        controller.registerLinks();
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
        unregisterLinks();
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

    /** The stored settings; what the player configured, before any Redstone Link offsets. */
    public GyroProfile settings() {
        return this.settings;
    }

    /**
     * The settings the flight controller applies: the stored ones plus the offsets that Redstone Links currently
     * drive. With no link pushing a value this is {@link #settings()} itself.
     */
    public GyroProfile effectiveSettings() {
        return this.links.effective(this.settings);
    }

    /** The target X the swashplate shows: what the controller applies, on the server and on the client alike. */
    public double appliedTargetXDeg() {
        return this.appliedTargetXDeg;
    }

    public double appliedTargetZDeg() {
        return this.appliedTargetZDeg;
    }

    /** Recomputes the applied target from the stored one and the link signals; true if it changed. */
    private boolean refreshApplied() {
        GyroProfile applied = effectiveSettings();
        boolean changed = Double.compare(this.appliedTargetXDeg, applied.targetAngleXDeg()) != 0
                || Double.compare(this.appliedTargetZDeg, applied.targetAngleZDeg()) != 0;
        this.appliedTargetXDeg = applied.targetAngleXDeg();
        this.appliedTargetZDeg = applied.targetAngleZDeg();
        return changed;
    }

    public GyroLinkConfig links() {
        return this.links;
    }

    // --- Redstone Link channels ---

    /** Joins every configured link to the Redstone Link network; a no-op if already joined or off the server. */
    void registerLinks() {
        Level current = this.level;
        if (this.linksRegistered || current == null || current.isClientSide || this.isRemoved()) {
            return;
        }
        this.linksRegistered = true;
        for (GyroLinkReceiver receiver : this.linkReceivers) {
            if (this.links.channel(receiver.channelType()).isConfigured(receiver.direction())) {
                linkNetwork.add(current, receiver);
                receiver.setRegistered(true);
            }
        }
    }

    /** Leaves the network and drops the received signals, so a removed or reconfigured link stops steering. */
    void unregisterLinks() {
        Level current = this.level;
        if (this.linksRegistered && current != null && !current.isClientSide) {
            for (GyroLinkReceiver receiver : this.linkReceivers) {
                if (receiver.isRegistered()) {
                    linkNetwork.remove(current, receiver);
                    receiver.setRegistered(false);
                }
            }
        }
        this.linksRegistered = false;
        this.links.resetSignals();
        if (refreshApplied()) {
            syncToClient();
        }
    }

    void onLinkSignalChanged() {
        // Signals are runtime state the physics step reads directly; only the applied target is worth a client sync.
        if (refreshApplied()) {
            syncToClient();
        }
    }

    private void reconfigureLinks(Runnable change) {
        boolean wasRegistered = this.linksRegistered;
        unregisterLinks();
        change.run();
        markUpdated();
        if (wasRegistered) {
            registerLinks();
        }
    }

    public void setLinkFrequency(GyroLinkChannel channel, int slot, ItemStack stack) {
        reconfigureLinks(() -> this.links.setFrequency(channel, slot, stack));
    }

    public void setLinkStep(GyroLinkChannel channel, double step) {
        this.links.setStep(channel, step);
        markUpdated();
    }

    public void clearLinkChannel(GyroLinkChannel channel) {
        reconfigureLinks(() -> this.links.clear(channel));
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
        GyroProfile applied = effectiveSettings();
        return new GyroStatus(
                this.active,
                this.stabilizedPercent,
                this.capacityPercent,
                this.installedUnits,
                this.gyrosNeeded,
                this.currentTiltXDeg,
                this.currentTiltZDeg,
                this.currentHeadingDeg,
                applied.targetAngleXDeg(),
                applied.targetAngleZDeg(),
                applied.stiffnessX() / 100.0,
                applied.stiffnessZ() / 100.0,
                applied.yawMode(),
                applied.targetHeadingDeg(),
                applied.omega(),
                applied.damping(),
                applied.authorityLimitPercent()
        );
    }

    private void markUpdated() {
        refreshApplied();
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
        CompoundTag linkTag = this.links.save(registries);
        if (!linkTag.isEmpty()) {
            tag.put("Links", linkTag);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Settings", Tag.TAG_COMPOUND)) {
            this.settings.load(tag.getCompound("Settings"));
        } else {
            this.settings.resetToDefaults();
        }
        this.links.load(tag.contains("Links", Tag.TAG_COMPOUND) ? tag.getCompound("Links") : null, registries);
        if (tag.contains("AppliedTargetX")) {
            this.appliedTargetXDeg = tag.getDouble("AppliedTargetX");
            this.appliedTargetZDeg = tag.getDouble("AppliedTargetZ");
        } else {
            refreshApplied();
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
        tag.putDouble("AppliedTargetX", this.appliedTargetXDeg);
        tag.putDouble("AppliedTargetZ", this.appliedTargetZDeg);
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
