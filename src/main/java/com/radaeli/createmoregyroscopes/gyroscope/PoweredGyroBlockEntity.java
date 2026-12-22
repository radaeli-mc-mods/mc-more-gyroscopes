package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the non-kinetic M3 gyroscopes:
 * <ul>
 *   <li>{@link GyroVariant#ELECTRIC}: Forge Energy buffer (&ge; 10x max FE/t), load-scaled draw, blinking LED, does not keep charge on break.</li>
 *   <li>{@link GyroVariant#MINI_BATTERY}: 15-min rechargeable FE battery, drains only on active ships, keeps charge in item DataComponents.</li>
 *   <li>{@link GyroVariant#PASSIVE}: Zero-energy inertial damper contributing only to damping (D-term and yaw).</li>
 * </ul>
 */
public class PoweredGyroBlockEntity extends BlockEntity
        implements BlockEntitySubLevelActor, GyroEntity, IHaveGoggleInformation {
    private static final float SPEED_CHASE_RATE = 0.08F;
    private static final float INDICATOR_CHASE_RATE = 0.15F;
    private static final float ACTIVE_ROTOR_RPM = 256.0F;
    private static final float PASSIVE_ROTOR_RPM = 40.0F;
    private static final double UNIT_TOLERANCE = 1.0E-6;
    private static final int SHIP_ACTIVITY_HOLD_TICKS = 4;

    public enum LedMode {
        OFF,
        LOW,
        ACTIVE
    }

    private final LerpedFloat visualSpeed = LerpedFloat.linear();
    private final LerpedFloat indicatorX = LerpedFloat.linear();
    private final LerpedFloat indicatorZ = LerpedFloat.linear();
    private boolean clientInitialized;
    private float angle;

    private int energyStored;
    private double energyRemainder;
    private double currentPowerScale;
    private double pendingLoadFraction;
    private int lastTickConsumption;
    private int shipActiveCountdown;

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

    private final IEnergyStorage energyCap = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (!canReceive() || toReceive <= 0) return 0;
            int cap = energyCapacity();
            int current = Math.min(energyStored, cap);
            int rateLimit = maxReceiveRate();
            int accepted = Math.min(cap - current, Math.min(toReceive, rateLimit));
            if (accepted > 0 && !simulate) {
                energyStored = current + accepted;
                setChanged();
                syncToClient();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return Math.min(energyStored, energyCapacity());
        }

        @Override
        public int getMaxEnergyStored() {
            return energyCapacity();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return variant().usesEnergy();
        }
    };

    public PoweredGyroBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        if (variant().isPassive()) {
            this.currentPowerScale = 1.0;
        }
    }

    @Nullable
    public IEnergyStorage energyStorage(@Nullable Direction side) {
        return variant().usesEnergy() ? energyCap : null;
    }

    @Override
    public GyroVariant variant() {
        return ((GyroBlock) getBlockState().getBlock()).variant();
    }

    public int energyCapacity() {
        return switch (variant()) {
            case ELECTRIC -> GyroscopeConfig.electricBufferCapacity();
            case MINI_BATTERY -> GyroscopeConfig.miniBatteryCapacity();
            default -> 0;
        };
    }

    private int maxReceiveRate() {
        return switch (variant()) {
            case ELECTRIC -> energyCapacity();
            case MINI_BATTERY -> GyroscopeConfig.miniBatteryMaxChargeRate();
            default -> 0;
        };
    }

    public int getEnergyStored() {
        return Math.min(energyStored, energyCapacity());
    }

    public void setEnergyStored(int energy) {
        int clamped = Math.clamp(energy, 0, energyCapacity());
        if (clamped != this.energyStored) {
            this.energyStored = clamped;
            this.setChanged();
            this.syncToClient();
        }
    }

    public float chargeFraction() {
        int cap = energyCapacity();
        return cap <= 0 ? 0.0F : Math.clamp(getEnergyStored() / (float) cap, 0.0F, 1.0F);
    }

    public int getLastTickConsumption() {
        return lastTickConsumption;
    }

    public boolean isActiveOnShip() {
        return shipActiveCountdown > 0;
    }

    public LedMode ledMode() {
        if (variant() != GyroVariant.ELECTRIC || disabled || currentPowerScale <= 0.01) {
            return LedMode.OFF;
        }
        return currentPowerScale < 0.99 ? LedMode.LOW : LedMode.ACTIVE;
    }

    public float visualSpeedAt(float partialTicks) {
        return visualSpeed.getValue(partialTicks);
    }

    public float getAngle() {
        return angle;
    }

    public float indicatorXAt(float partialTicks) {
        return indicatorX.getValue(partialTicks);
    }

    public float indicatorZAt(float partialTicks) {
        return indicatorZ.getValue(partialTicks);
    }

    @Override
    public double powerScale() {
        if (disabled) return 0.0;
        if (variant().isPassive()) return 1.0;
        return currentPowerScale;
    }

    @Override
    public double authorityMultiplier() {
        return variant().authorityMultiplier();
    }

    @Override
    public boolean isDampingOnly() {
        return variant().isPassive();
    }

    @Override
    public double levelingAuthorityMultiplier() {
        return isDampingOnly() ? 0.0 : authorityMultiplier();
    }

    @Override
    public double dampingAuthorityMultiplier() {
        return authorityMultiplier();
    }

    @Override
    public double stiffnessX() {
        double redstone = 1.0 - getOwnSignalX() / 15.0;
        if (stiffnessReductionX <= 0) return redstone;
        return Math.min((100 - stiffnessReductionX) / 100.0, redstone);
    }

    @Override
    public double stiffnessZ() {
        double redstone = 1.0 - getOwnSignalZ() / 15.0;
        if (stiffnessReductionZ <= 0) return redstone;
        return Math.min((100 - stiffnessReductionZ) / 100.0, redstone);
    }

    @Override
    public boolean isDisabled() {
        return disabled;
    }

    @Override
    public boolean isEnabled() {
        return !disabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        boolean newDisabled = !enabled;
        if (newDisabled != this.disabled) {
            this.disabled = newDisabled;
            if (this.disabled) {
                this.currentPowerScale = 0.0;
                this.lastTickConsumption = 0;
            } else if (variant().isPassive()) {
                this.currentPowerScale = 1.0;
            }
            this.setChanged();
            this.syncToClient();
        }
    }

    @Override
    public int getConfigStiffnessX() {
        return Math.clamp(100 - stiffnessReductionX, 0, 100);
    }

    @Override
    public void setConfigStiffnessX(int stiffnessPercent) {
        int reduction = 100 - Math.clamp(stiffnessPercent, 0, 100);
        if (reduction != stiffnessReductionX) {
            stiffnessReductionX = reduction;
            setChanged();
            syncToClient();
        }
    }

    @Override
    public int getConfigStiffnessZ() {
        return Math.clamp(100 - stiffnessReductionZ, 0, 100);
    }

    @Override
    public void setConfigStiffnessZ(int stiffnessPercent) {
        int reduction = 100 - Math.clamp(stiffnessPercent, 0, 100);
        if (reduction != stiffnessReductionZ) {
            stiffnessReductionZ = reduction;
            setChanged();
            syncToClient();
        }
    }

    @Override
    public int getOwnSignalX() {
        return Byte.toUnsignedInt(ownSignalX);
    }

    @Override
    public int getOwnSignalZ() {
        return Byte.toUnsignedInt(ownSignalZ);
    }

    @Override
    public int getStabilizedPercent() {
        return Byte.toUnsignedInt(stabilizedPercent);
    }

    @Override
    public int getCapacityPercent() {
        return Byte.toUnsignedInt(capacityPercent);
    }

    @Override
    public double getInstalledUnits() {
        return installedUnits;
    }

    @Override
    public int getGyrosNeeded() {
        return gyrosNeeded;
    }

    @Override
    public boolean isControlledByShipController() {
        return controlledByShipController;
    }

    @Override
    public void setControlledByShipController(boolean controlled) {
        if (controlled != controlledByShipController) {
            controlledByShipController = controlled;
            syncToClient();
        }
    }

    @Override
    public void setFleetState(int stabilized, int capacity, double units, int needed) {
        byte clampedStab = (byte) Math.clamp(stabilized, 0, 100);
        byte clampedCap = (byte) Math.clamp(capacity, 0, 100);
        if (clampedStab != stabilizedPercent || clampedCap != capacityPercent || units != installedUnits || needed != gyrosNeeded) {
            stabilizedPercent = clampedStab;
            capacityPercent = clampedCap;
            installedUnits = units;
            gyrosNeeded = needed;
            syncToClient();
        }
    }

    @Override
    public void recordUsage(double loadFraction) {
        double clamped = Math.clamp(loadFraction, 0.0, 1.0);
        if (clamped > pendingLoadFraction) {
            pendingLoadFraction = clamped;
        }
        shipActiveCountdown = SHIP_ACTIVITY_HOLD_TICKS;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PoweredGyroBlockEntity be) {
        be.tickServer();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PoweredGyroBlockEntity be) {
        be.tickClient();
    }

    void tickServer() {
        boolean dirtySync = false;

        // Poll X/Z redstone inputs
        if (level != null) {
            byte newX = (byte) Math.max(signalFrom(Direction.EAST), signalFrom(Direction.WEST));
            byte newZ = (byte) Math.max(signalFrom(Direction.NORTH), signalFrom(Direction.SOUTH));
            if (newX != ownSignalX || newZ != ownSignalZ) {
                ownSignalX = newX;
                ownSignalZ = newZ;
                dirtySync = true;
            }
        }

        double prevScale = currentPowerScale;
        int prevEnergy = energyStored;
        int prevConsumption = lastTickConsumption;
        boolean wasActiveOnShip = shipActiveCountdown > 0;
        if (shipActiveCountdown > 0) {
            shipActiveCountdown--;
        }
        double load = pendingLoadFraction;
        pendingLoadFraction = 0.0;

        GyroVariant v = variant();
        if (disabled) {
            currentPowerScale = 0.0;
            lastTickConsumption = 0;
            energyRemainder = 0.0;
        } else if (v.isPassive()) {
            currentPowerScale = 1.0;
            lastTickConsumption = 0;
        } else if (v == GyroVariant.ELECTRIC) {
            int idle = GyroscopeConfig.electricIdleFePerTick();
            int max = GyroscopeConfig.electricMaxFePerTick();
            double demand = wasActiveOnShip ? idle + (max - idle) * load : idle;
            consumeEnergyForTick(demand);
        } else if (v == GyroVariant.MINI_BATTERY) {
            if (wasActiveOnShip) {
                int idle = GyroscopeConfig.miniBatteryIdleFePerTick();
                int max = GyroscopeConfig.miniBatteryMaxFePerTick();
                double demand = idle + (max - idle) * load;
                consumeEnergyForTick(demand);
            } else {
                // Drains battery ONLY while on an active ship; standing idle keeps full charge and powerScale ready.
                lastTickConsumption = 0;
                energyRemainder = 0.0;
                currentPowerScale = getEnergyStored() > 0 ? 1.0 : 0.0;
            }
        }

        if (energyStored != prevEnergy) {
            setChanged();
            dirtySync = true;
        } else if (Math.abs(currentPowerScale - prevScale) > 1.0E-3
                || lastTickConsumption != prevConsumption
                || (shipActiveCountdown > 0) != wasActiveOnShip) {
            dirtySync = true;
        }

        if (dirtySync) {
            syncToClient();
        }
    }

    private void consumeEnergyForTick(double demand) {
        int cap = energyCapacity();
        if (energyStored > cap) {
            energyStored = cap;
        }
        if (demand <= 0.0) {
            currentPowerScale = 1.0;
            lastTickConsumption = 0;
            return;
        }
        energyRemainder += demand;
        int neededInt = (int) Math.floor(energyRemainder + 1.0E-9);
        if (neededInt <= 0) {
            currentPowerScale = energyStored > 0 ? 1.0 : 0.0;
            lastTickConsumption = 0;
            return;
        }
        int consumed = Math.min(energyStored, neededInt);
        energyStored -= consumed;
        energyRemainder = Math.max(0.0, energyRemainder - neededInt);
        lastTickConsumption = consumed;
        currentPowerScale = Math.clamp(consumed / (double) neededInt, 0.0, 1.0);
    }

    private void tickClient() {
        float targetRpm = targetVisualRpm();
        if (!clientInitialized) {
            visualSpeed.startWithValue(targetRpm);
            indicatorX.startWithValue(getOwnSignalX() / 15.0F);
            indicatorZ.startWithValue(getOwnSignalZ() / 15.0F);
            clientInitialized = true;
        }
        visualSpeed.chase(targetRpm, SPEED_CHASE_RATE, Chaser.EXP);
        visualSpeed.tickChaser();
        angle = (angle + visualSpeed.getValue() * GyroscopePose.visualSpinMultiplier(variant()) * 3.0F / 10.0F) % 360.0F;
        indicatorX.chase(getOwnSignalX() / 15.0F, INDICATOR_CHASE_RATE, Chaser.EXP);
        indicatorZ.chase(getOwnSignalZ() / 15.0F, INDICATOR_CHASE_RATE, Chaser.EXP);
        indicatorX.tickChaser();
        indicatorZ.tickChaser();
    }

    private float targetVisualRpm() {
        if (disabled) return 0.0F;
        return switch (variant()) {
            case PASSIVE -> PASSIVE_ROTOR_RPM;
            case ELECTRIC -> (float) (ACTIVE_ROTOR_RPM * currentPowerScale);
            case MINI_BATTERY -> (shipActiveCountdown > 0 && currentPowerScale > 0.0)
                    ? (float) (ACTIVE_ROTOR_RPM * currentPowerScale)
                    : 0.0F;
            default -> 0.0F;
        };
    }

    private int signalFrom(Direction side) {
        BlockState state = getBlockState();
        if (!((GyroBlock) state.getBlock()).readsSignalFrom(state, side)) {
            return 0;
        }
        return level.getSignal(worldPosition.relative(side), side);
    }

    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        shipActiveCountdown = SHIP_ACTIVITY_HOLD_TICKS;
        double partialPhysicsTick = SubLevelPhysicsSystem.getCurrentlySteppingSystem().getPartialPhysicsTick();
        GyroscopeController.tick(subLevel, partialPhysicsTick, handle, timeStep);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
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

    // Only MINI_BATTERY preserves energy charge across break/place via DataComponents; ELECTRIC drops empty.
    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        if (variant() == GyroVariant.MINI_BATTERY) {
            Integer stored = input.get(GyroscopeRegistry.GYROSCOPE_ENERGY.get());
            if (stored != null) {
                this.energyStored = Math.clamp(stored, 0, energyCapacity());
                this.currentPowerScale = this.energyStored > 0 ? 1.0 : 0.0;
            }
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (variant() == GyroVariant.MINI_BATTERY && getEnergyStored() > 0) {
            components.set(GyroscopeRegistry.GYROSCOPE_ENERGY.get(), getEnergyStored());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, Provider registries) {
        super.loadAdditional(tag, registries);
        this.disabled = tag.contains("ConfigEnabled") && !tag.getBoolean("ConfigEnabled");
        this.stiffnessReductionX = tag.contains("ConfigStiffnessX")
                ? 100 - Math.clamp(tag.getInt("ConfigStiffnessX"), 0, 100) : 0;
        this.stiffnessReductionZ = tag.contains("ConfigStiffnessZ")
                ? 100 - Math.clamp(tag.getInt("ConfigStiffnessZ"), 0, 100) : 0;
        if (variant().usesEnergy()) {
            this.energyStored = Math.clamp(tag.getInt("Energy"), 0, energyCapacity());
            this.currentPowerScale = tag.contains("PowerScale") ? Math.clamp(tag.getDouble("PowerScale"), 0.0, 1.0)
                    : (this.energyStored > 0 ? 1.0 : 0.0);
            this.lastTickConsumption = Math.max(0, tag.getInt("LastConsumption"));
        } else {
            this.currentPowerScale = this.disabled ? 0.0 : 1.0;
        }
        this.shipActiveCountdown = tag.getBoolean("ActiveOnShip") ? SHIP_ACTIVITY_HOLD_TICKS : 0;
        this.stabilizedPercent = tag.getByte("StabilizedPercent");
        this.capacityPercent = tag.getByte("CapacityPercent");
        this.installedUnits = tag.getDouble("InstalledUnits");
        this.gyrosNeeded = tag.getInt("GyrosNeeded");
        this.ownSignalX = tag.getByte("OwnSignalX");
        this.ownSignalZ = tag.getByte("OwnSignalZ");
        this.controlledByShipController = tag.getBoolean("ControlledByShipController");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("ConfigEnabled", !disabled);
        tag.putInt("ConfigStiffnessX", getConfigStiffnessX());
        tag.putInt("ConfigStiffnessZ", getConfigStiffnessZ());
        if (variant().usesEnergy()) {
            tag.putInt("Energy", getEnergyStored());
            tag.putDouble("PowerScale", currentPowerScale);
            tag.putInt("LastConsumption", lastTickConsumption);
        }
        tag.putBoolean("ActiveOnShip", shipActiveCountdown > 0);
        tag.putByte("StabilizedPercent", stabilizedPercent);
        tag.putByte("CapacityPercent", capacityPercent);
        tag.putDouble("InstalledUnits", installedUnits);
        tag.putInt("GyrosNeeded", gyrosNeeded);
        tag.putByte("OwnSignalX", ownSignalX);
        tag.putByte("OwnSignalZ", ownSignalZ);
        tag.putBoolean("ControlledByShipController", controlledByShipController);
    }

    @Override
    public CompoundTag getUpdateTag(Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GyroVariant v = variant();
        int stability = getStabilizedPercent();
        boolean off = disabled || powerScale() <= 0.0;
        boolean underpowered = gyrosNeeded > 0 && installedUnits + UNIT_TOLERANCE < gyrosNeeded;

        ChatFormatting stateColor;
        String stateKey;
        if (off) {
            stateColor = ChatFormatting.GRAY;
            stateKey = "tooltip.create_more_gyroscopes.gyroscope.status.off";
        } else if (stability >= 95) {
            stateColor = ChatFormatting.GREEN;
            stateKey = "tooltip.create_more_gyroscopes.gyroscope.status.level";
        } else if (underpowered) {
            stateColor = ChatFormatting.GOLD;
            stateKey = "tooltip.create_more_gyroscopes.gyroscope.status.underpowered";
        } else if (stability >= 50) {
            stateColor = ChatFormatting.YELLOW;
            stateKey = "tooltip.create_more_gyroscopes.gyroscope.status.steady";
        } else {
            stateColor = ChatFormatting.RED;
            stateKey = "tooltip.create_more_gyroscopes.gyroscope.status.unstable";
        }
        Component stateWord = Component.translatable(stateKey, getCapacityPercent()).withStyle(stateColor);
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.header", stateWord).withStyle(ChatFormatting.WHITE)));

        int sigX = getOwnSignalX();
        int sigZ = getOwnSignalZ();
        boolean showStiffness = sigX > 0 || sigZ > 0;
        Component spacer = showStiffness
                ? Component.translatable("tooltip.create_more_gyroscopes.gyroscope.stability_dots").withStyle(ChatFormatting.DARK_GRAY)
                : Component.literal(" ");
        tooltip.add(Component.literal("     ")
                .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.stability").withStyle(ChatFormatting.GRAY))
                .append(spacer)
                .append(thresholdBar(stability / 100.0F)));

        if (showStiffness) {
            tooltip.add(axisLine("tooltip.create_more_gyroscopes.gyroscope.stiffness.x", sigX, ChatFormatting.GREEN));
            tooltip.add(axisLine("tooltip.create_more_gyroscopes.gyroscope.stiffness.z", sigZ, ChatFormatting.BLUE));
        }

        NumberFormat fmt = NumberFormat.getIntegerInstance(Locale.ROOT);
        if (v == GyroVariant.ELECTRIC) {
            int stored = getEnergyStored();
            int cap = energyCapacity();
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.energy_buffer",
                            fmt.format(stored), fmt.format(cap)).withStyle(ChatFormatting.AQUA)));
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.energy_draw",
                            fmt.format(lastTickConsumption)).withStyle(ChatFormatting.GRAY)));
            if (!disabled && currentPowerScale <= 0.01) {
                tooltip.add(Component.literal("     ")
                        .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.no_energy").withStyle(ChatFormatting.RED)));
            } else if (!disabled && currentPowerScale < 0.99) {
                tooltip.add(Component.literal("     ")
                        .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.low_energy",
                                Math.round(currentPowerScale * 100.0)).withStyle(ChatFormatting.GOLD)));
            }
        } else if (v == GyroVariant.MINI_BATTERY) {
            int stored = getEnergyStored();
            int cap = energyCapacity();
            int pct = cap <= 0 ? 0 : Math.round(stored * 100.0F / cap);
            ChatFormatting chargeColor = pct <= 20 ? ChatFormatting.RED : pct <= 55 ? ChatFormatting.YELLOW : ChatFormatting.GREEN;
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.battery",
                            pct, fmt.format(stored), fmt.format(cap)).withStyle(chargeColor)));
            if (stored <= 0) {
                tooltip.add(Component.literal("     ")
                        .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.battery_depleted").withStyle(ChatFormatting.RED)));
            } else if (!isActiveOnShip()) {
                tooltip.add(Component.literal("     ")
                        .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.battery_standby").withStyle(ChatFormatting.GRAY)));
            } else {
                tooltip.add(Component.literal("     ")
                        .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.energy_draw",
                                fmt.format(lastTickConsumption)).withStyle(ChatFormatting.GRAY)));
            }
        } else if (v == GyroVariant.PASSIVE) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.passive_mode").withStyle(ChatFormatting.AQUA)));
        }

        if (gyrosNeeded > 0) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.units",
                            formatUnits(installedUnits), gyrosNeeded).withStyle(ChatFormatting.GRAY)));
        }
        if (disabled) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.disabled_note").withStyle(ChatFormatting.RED)));
        } else if (controlledByShipController) {
            tooltip.add(Component.literal("     ")
                    .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.controller_override").withStyle(ChatFormatting.GOLD)));
        }
        return true;
    }

    private static String formatUnits(double units) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(units);
    }

    private static Component axisLine(String labelKey, int signal, ChatFormatting color) {
        float stiffness = 1.0F - signal / 15.0F;
        int filled = Math.clamp(Math.round(stiffness * 18.0F), 0, 18);
        return Component.literal("     ")
                .append(Component.translatable("tooltip.create_more_gyroscopes.gyroscope.stiffness_indent").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(labelKey).withStyle(color))
                .append(Component.translatable(labelKey + "_dots").withStyle(ChatFormatting.DARK_GRAY))
                .append(repeatBar(filled, color))
                .append(repeatBar(18 - filled, ChatFormatting.DARK_GRAY));
    }

    private static MutableComponent thresholdBar(float fraction) {
        int filled = Math.clamp(Math.round(fraction * 18.0F), 0, 18);
        int first = Math.min(filled, 9);
        int second = Math.max(0, Math.min(filled, 17) - 9);
        int third = Math.max(0, filled - 17);
        return Component.empty()
                .append(repeatBar(first, ChatFormatting.RED))
                .append(repeatBar(second, ChatFormatting.YELLOW))
                .append(repeatBar(third, ChatFormatting.GREEN))
                .append(repeatBar(18 - filled, ChatFormatting.DARK_GRAY));
    }

    private static MutableComponent repeatBar(int count, ChatFormatting color) {
        return count <= 0 ? Component.empty() : Component.literal("|".repeat(count)).withStyle(color);
    }
}
