package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PoweredGyroTest {
    @BeforeAll static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @BeforeEach void resetControllers() {
        GyroscopeController.onServerStarting(null);
    }

    private static PoweredGyroBlockEntity poweredEntity(BlockState state) {
        return new PoweredGyroBlockEntity(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(), BlockPos.ZERO, state);
    }

    private static PoweredGyroBlockEntity withMockLevel(BlockState state) {
        var be = poweredEntity(state);
        var level = mock(Level.class);
        be.setLevel(level);
        return be;
    }

    private static final class PhysicsRig {
        final ServerSubLevel sub = mock(ServerSubLevel.class);
        final ServerLevelPlot plot = mock(ServerLevelPlot.class);
        final RigidBodyHandle handle = mock(RigidBodyHandle.class);
        final MassData mass = mock(MassData.class);
        final Pose3d pose = new Pose3d();
        final Vector3d velocity = new Vector3d();
        final List<Vector3d> impulses = new ArrayList<>();

        PhysicsRig(Matrix3d tensor, BlockEntitySubLevelActor... actors) {
            when(sub.getPlot()).thenReturn(plot);
            when(sub.getMassTracker()).thenReturn(mass);
            when(sub.logicalPose()).thenReturn(pose);
            when(mass.getInertiaTensor()).thenReturn(tensor);
            when(mass.getInverseInertiaTensor()).thenReturn(new Matrix3d(tensor).invert());
            when(handle.getAngularVelocity(any(Vector3d.class)))
                    .thenAnswer(call -> ((Vector3d) call.getArgument(0)).set(velocity));
            doAnswer(call -> {
                impulses.add(new Vector3d((Vector3dc) call.getArgument(0)));
                return null;
            }).when(handle).applyTorqueImpulse(any());
            when(plot.getBlockEntityActors()).thenReturn(List.of(actors));
        }

        void tick(double stamp, double dt) {
            GyroscopeController.tick(sub, stamp, handle, dt);
        }
    }

    // Electric Gyroscope

    @Test void electricBufferIsAtLeastTenTimesMaxDrawAndScalesWithLoad() {
        int maxFe = GyroscopeConfig.electricMaxFePerTick();
        int idleFe = GyroscopeConfig.electricIdleFePerTick();
        int buffer = GyroscopeConfig.electricBufferCapacity();
        assertEquals(20, maxFe);
        assertEquals(2, idleFe);
        assertTrue(buffer >= maxFe * 10, "Electric buffer must be >= 10x max FE/t");

        var be = withMockLevel(GyroscopeRegistry.ELECTRIC_GYROSCOPE.get().defaultBlockState());
        var cap = be.energyStorage(Direction.DOWN);
        assertNotNull(cap);
        assertTrue(cap.canReceive());
        assertFalse(cap.canExtract());
        assertEquals(0, cap.extractEnergy(100, false));
        assertEquals(buffer, cap.getMaxEnergyStored());

        // Fill buffer
        assertEquals(buffer, cap.receiveEnergy(buffer + 500, false));
        assertEquals(buffer, be.getEnergyStored());

        // Idle draw (off-ship)
        be.tickServer();
        assertEquals(idleFe, be.getLastTickConsumption());
        assertEquals(buffer - idleFe, be.getEnergyStored());
        assertEquals(1.0, be.powerScale(), 1e-6);
        assertEquals(PoweredGyroBlockEntity.LedMode.ACTIVE, be.ledMode());

        // Full load draw (on-ship)
        be.recordUsage(1.0);
        be.tickServer();
        assertEquals(maxFe, be.getLastTickConsumption());
        assertEquals(1.0, be.powerScale(), 1e-6);
        assertEquals(PoweredGyroBlockEntity.LedMode.ACTIVE, be.ledMode());

        // Half load draw
        be.recordUsage(0.5);
        be.tickServer();
        int expectedHalf = (int) Math.floor(idleFe + (maxFe - idleFe) * 0.5 + 1e-9);
        assertEquals(expectedHalf, be.getLastTickConsumption());
        assertEquals(1.0, be.powerScale(), 1e-6);
    }

    @Test void electricBrownoutScalesPowerAndLedAndDropsEmptyOnBreak() {
        var be = withMockLevel(GyroscopeRegistry.ELECTRIC_GYROSCOPE.get().defaultBlockState());
        int maxFe = GyroscopeConfig.electricMaxFePerTick();

        // Empty -> OFF
        be.tickServer();
        assertEquals(0.0, be.powerScale(), 1e-6);
        assertEquals(PoweredGyroBlockEntity.LedMode.OFF, be.ledMode());

        // Partial buffer -> brownout (LOW LED, proportional powerScale)
        int partial = maxFe / 2;
        be.setEnergyStored(partial);
        be.recordUsage(1.0);
        be.tickServer();
        assertEquals(partial, be.getLastTickConsumption());
        assertEquals(partial / (double) maxFe, be.powerScale(), 1e-6);
        assertEquals(PoweredGyroBlockEntity.LedMode.LOW, be.ledMode());

        // Electric buffer does NOT persist charge in DataComponents when broken
        be.setEnergyStored(500);
        var builder = DataComponentMap.builder();
        be.collectImplicitComponents(builder);
        assertNull(builder.build().get(GyroscopeRegistry.GYROSCOPE_ENERGY.get()));
    }

    // Mini Battery Gyroscope

    @Test void miniBatteryHoldsFifteenMinutesAtMaxDrawAndDrainsOnlyOnActiveShip() {
        int maxFe = GyroscopeConfig.miniBatteryMaxFePerTick();
        int idleFe = GyroscopeConfig.miniBatteryIdleFePerTick();
        int capacity = GyroscopeConfig.miniBatteryCapacity();
        assertEquals(5, maxFe);
        assertEquals(90_000, capacity);
        assertEquals(15 * 60 * 20 * maxFe, capacity, "Battery must run 15 minutes at default max power");

        var be = withMockLevel(GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState());
        var cap = be.energyStorage(Direction.DOWN);
        assertNotNull(cap);
        assertEquals(capacity, cap.getMaxEnergyStored());

        // Recharge respects maxChargeRate
        int rate = GyroscopeConfig.miniBatteryMaxChargeRate();
        assertEquals(rate, cap.receiveEnergy(rate * 5, false));
        assertEquals(rate, be.getEnergyStored());

        // Off-ship: does NOT drain
        be.tickServer();
        assertEquals(0, be.getLastTickConsumption());
        assertEquals(rate, be.getEnergyStored());
        assertEquals(1.0, be.powerScale(), 1e-6);

        // On active ship at full load: drains maxFe/t
        be.recordUsage(1.0);
        be.tickServer();
        assertEquals(maxFe, be.getLastTickConsumption());
        assertEquals(rate - maxFe, be.getEnergyStored());
        assertEquals(1.0, be.powerScale(), 1e-6);

        // On active ship at zero load: drains idleFe/t
        be.recordUsage(0.0);
        be.tickServer();
        assertEquals(idleFe, be.getLastTickConsumption());
        assertEquals(rate - maxFe - idleFe, be.getEnergyStored());
    }

    @Test void miniBatteryPreservesChargeInDataComponentsAndItemBar() {
        var be = withMockLevel(GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState());
        int cap = GyroscopeConfig.miniBatteryCapacity();
        int stored = cap / 2;
        be.setEnergyStored(stored);

        var builder = DataComponentMap.builder();
        be.collectImplicitComponents(builder);
        DataComponentMap collected = builder.build();
        assertEquals(stored, collected.get(GyroscopeRegistry.GYROSCOPE_ENERGY.get()));

        var item = (MiniBatteryGyroscopeItem) GyroscopeRegistry.MINI_BATTERY_GYROSCOPE_ITEM.get();
        var placedStack = new ItemStack(item);
        placedStack.applyComponents(collected);

        // Placing back restores the charge via BlockEntity.applyComponentsFromItemStack
        var placed = withMockLevel(GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState());
        placed.applyComponentsFromItemStack(placedStack);
        assertEquals(stored, placed.getEnergyStored());
        assertEquals(1.0, placed.powerScale(), 1e-6);

        // Item charge bar & color thresholds
        var stack = new ItemStack(item);
        assertEquals(0, MiniBatteryGyroscopeItem.storedEnergy(stack));
        assertEquals(0, item.getBarWidth(stack));
        assertEquals(MiniBatteryGyroscopeItem.COLOR_LOW, item.getBarColor(stack));

        MiniBatteryGyroscopeItem.setStoredEnergy(stack, (int) (cap * 0.40));
        assertEquals(MiniBatteryGyroscopeItem.COLOR_MID, item.getBarColor(stack));

        MiniBatteryGyroscopeItem.setStoredEnergy(stack, cap);
        assertEquals(13, item.getBarWidth(stack));
        assertEquals(MiniBatteryGyroscopeItem.COLOR_HIGH, item.getBarColor(stack));
    }

    @Test void miniBatteryIgnoresRedstoneFromItsMountFace() {
        var state = GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState()
                .setValue(MiniBatteryGyroscopeBlock.FACING, Direction.EAST);
        var be = withMockLevel(state);
        var level = be.getLevel();
        when(level.getSignal(BlockPos.ZERO.east(), Direction.EAST)).thenReturn(15);
        when(level.getSignal(BlockPos.ZERO.west(), Direction.WEST)).thenReturn(6);
        be.tickServer();
        assertEquals(6, be.getOwnSignalX());
        assertEquals(0, be.getOwnSignalZ());
    }

    // Passive Gyroscope

    @Test void passiveUsesNoEnergyAndContributesOnlyDampingNeverLeveling() {
        var passive = withMockLevel(GyroscopeRegistry.PASSIVE_GYROSCOPE.get().defaultBlockState());
        assertNull(passive.energyStorage(Direction.DOWN));
        assertEquals(0, passive.energyCapacity());
        assertEquals(1.0, passive.powerScale(), 1e-6);
        assertTrue(passive.isDampingOnly());
        assertEquals(0.0, passive.levelingAuthorityMultiplier(), 1e-6);
        assertEquals(1.0, passive.dampingAuthorityMultiplier(), 1e-6);

        // 1) Tilted ship with zero angular velocity + ONLY passive gyro => ZERO restoring torque!
        var tiltedRig = new PhysicsRig(new Matrix3d().scaling(5000), passive);
        tiltedRig.pose.orientation().set(Math.sin(0.25), 0, 0, Math.cos(0.25));
        tiltedRig.tick(0, 0.0125);
        assertEquals(1, tiltedRig.impulses.size());
        assertEquals(0.0, tiltedRig.impulses.getFirst().length(), 1e-10,
                "Passive gyro must apply zero restoring torque when angular velocity is zero");

        // 2) Level ship with pitch + yaw angular velocity + ONLY passive gyro => opposes both rates!
        GyroscopeController.onServerStarting(null);
        var spinningRig = new PhysicsRig(new Matrix3d().scaling(5000), passive);
        spinningRig.velocity.set(1.5, 2.0, -1.0);
        spinningRig.tick(0, 0.0125);
        assertEquals(1, spinningRig.impulses.size());
        var imp = spinningRig.impulses.getFirst();
        assertTrue(imp.x < -1.0, "Passive gyro damps positive X rate: " + imp);
        assertTrue(imp.y < -1.0, "Passive gyro damps positive yaw rate: " + imp);
        assertTrue(imp.z > 1.0, "Passive gyro damps negative Z rate: " + imp);

        // 3) Mixed fleet: adding passive gyro to an active gyro on an under-capacity ship keeps leveling identical, boosts damping!
        var activeOnly = withMockLevel(GyroscopeRegistry.ELECTRIC_GYROSCOPE.get().defaultBlockState());
        activeOnly.setEnergyStored(GyroscopeConfig.electricBufferCapacity());
        activeOnly.tickServer();

        GyroscopeController.onServerStarting(null);
        var activeTilted = new PhysicsRig(new Matrix3d().scaling(10000), activeOnly);
        activeTilted.pose.orientation().set(Math.sin(0.2), 0, 0, Math.cos(0.2));
        activeTilted.tick(0, 0.0125);

        GyroscopeController.onServerStarting(null);
        var mixedTilted = new PhysicsRig(new Matrix3d().scaling(10000), activeOnly, passive);
        mixedTilted.pose.orientation().set(Math.sin(0.2), 0, 0, Math.cos(0.2));
        mixedTilted.tick(0, 0.0125);
        assertEquals(activeTilted.impulses.getFirst().x, mixedTilted.impulses.getFirst().x, 1e-10,
                "Passive gyro must not increase leveling P-term torque");

        GyroscopeController.onServerStarting(null);
        var activeDamp = new PhysicsRig(new Matrix3d().scaling(10000), activeOnly);
        activeDamp.velocity.set(1.0, 1.0, 0.0);
        activeDamp.tick(0, 0.0125);

        GyroscopeController.onServerStarting(null);
        var mixedDamp = new PhysicsRig(new Matrix3d().scaling(10000), activeOnly, passive);
        mixedDamp.velocity.set(1.0, 1.0, 0.0);
        mixedDamp.tick(0, 0.0125);
        assertTrue(Math.abs(mixedDamp.impulses.getFirst().x) > Math.abs(activeDamp.impulses.getFirst().x) * 1.5,
                "Passive gyro boosts pitch damping on an under-capacity ship");
        assertTrue(Math.abs(mixedDamp.impulses.getFirst().y) > Math.abs(activeDamp.impulses.getFirst().y) * 1.5,
                "Passive gyro boosts yaw damping on an under-capacity ship");
    }
}
