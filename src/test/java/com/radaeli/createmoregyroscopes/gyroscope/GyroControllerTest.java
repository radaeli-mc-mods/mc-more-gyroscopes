package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.api.AttitudeCommandTarget;
import com.radaeli.createmoregyroscopes.api.GyroControlApi;
import com.radaeli.createmoregyroscopes.api.GyroStatus;
import com.radaeli.createmoregyroscopes.api.YawMode;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeParityTest.Spec;
import com.radaeli.createmoregyroscopes.network.GyroscopeNetwork;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class GyroControllerTest {
    private static final HolderLookup.Provider REGISTRIES = HolderLookup.Provider.create(Stream.empty());

    @BeforeAll
    static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @BeforeEach
    void resetControllers() {
        GyroscopeController.onServerStarting(null);
    }

    private static GyroControllerBlockEntity realController(BlockPos pos) {
        return new GyroControllerBlockEntity(pos, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState());
    }

    private static final class ShipRig {
        final ServerSubLevel sub = mock(ServerSubLevel.class);
        final ServerLevelPlot plot = mock(ServerLevelPlot.class);
        final RigidBodyHandle handle = mock(RigidBodyHandle.class);
        final MassData mass = mock(MassData.class);
        final Pose3d pose = new Pose3d();
        final Vector3d velocity = new Vector3d();
        final List<Vector3d> impulses = new ArrayList<>();
        final List<GyroscopeBlockEntity> gyros = new ArrayList<>();
        final List<GyroControllerBlockEntity> controllers = new ArrayList<>();

        ShipRig(Matrix3d tensor, List<GyroControllerBlockEntity> controllers, Spec... specs) {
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

            List<BlockEntitySubLevelActor> actors = new ArrayList<>();
            for (Spec spec : specs) {
                var gyro = mock(GyroscopeBlockEntity.class);
                when(gyro.currentRpmScale()).thenReturn(spec.rpmScale());
                when(gyro.getOwnSignalX()).thenReturn(spec.signalX());
                when(gyro.getOwnSignalZ()).thenReturn(spec.signalZ());
                when(gyro.powerScale()).thenCallRealMethod();
                when(gyro.stiffnessX()).thenCallRealMethod();
                when(gyro.stiffnessZ()).thenCallRealMethod();
                when(gyro.isDisabled()).thenCallRealMethod();
                when(gyro.authorityMultiplier()).thenReturn(spec.units());
                gyros.add(gyro);
                actors.add(gyro);
            }
            for (GyroControllerBlockEntity c : controllers) {
                var spyController = spy(c);
                doNothing().when(spyController).setChanged();
                this.controllers.add(spyController);
                actors.add(spyController);
            }
            when(plot.getBlockEntityActors()).thenReturn(actors);
        }

        void tick(double stamp, double dt) {
            GyroscopeController.tick(sub, stamp, handle, dt);
        }
    }

    @Test
    void targetAnglesHoldEquilibriumAtDesiredTiltAndRestoreTowardTarget() {
        var controller = realController(BlockPos.ZERO);
        controller.setTarget(15.0, 0.0);
        ShipRig rig = new ShipRig(new Matrix3d().scaling(5000), List.of(controller), new Spec(1.0, 0, 0));

        // Level ship should receive positive X torque to tilt toward +15 deg.
        rig.tick(0.0, 0.0125);
        assertTrue(rig.impulses.getFirst().x > 0.01);

        // Ship oriented at exactly +15 deg around X should receive zero restoring torque and report 100% stability.
        GyroscopeController.onServerStarting(null);
        ShipRig atTarget = new ShipRig(new Matrix3d().scaling(5000), List.of(realController(BlockPos.ZERO)), new Spec(1.0, 0, 0));
        atTarget.controllers.getFirst().setTarget(15.0, 0.0);
        atTarget.pose.orientation().identity().rotateX(Math.toRadians(15.0));
        atTarget.tick(0.0, 0.0125);
        assertEquals(0.0, atTarget.impulses.getFirst().length(), 1e-10);
        assertEquals(100, atTarget.controllers.getFirst().getStatus().stabilizedPercent());
        assertEquals(15.0, atTarget.controllers.getFirst().getStatus().currentTiltXDeg(), 0.1);
    }

    @Test
    void redstoneLinkSignalsMoveTheTargetAttitudeTheFleetChases() {
        // Reference: the same ship told directly to tilt to +14 degrees.
        var direct = realController(BlockPos.ZERO);
        direct.setTarget(14.0, 0.0);
        ShipRig reference = new ShipRig(new Matrix3d().scaling(5000), List.of(direct), new Spec(1.0, 0, 0));
        reference.tick(0.0, 0.0125);

        // Linked: stored target 0, increase power 7 at 2 degrees per power = +14 degrees.
        GyroscopeController.onServerStarting(null);
        var linked = realController(BlockPos.ZERO);
        linked.links().setStep(GyroLinkChannel.TARGET_X, 2.0);
        linked.links().channel(GyroLinkChannel.TARGET_X).setSignal(GyroLinkConfig.Direction.INCREASE, 7);
        ShipRig up = new ShipRig(new Matrix3d().scaling(5000), List.of(linked), new Spec(1.0, 0, 0));
        up.tick(0.0, 0.0125);
        assertTrue(up.impulses.getFirst().x > 0.01);
        assertEquals(reference.impulses.getFirst().x, up.impulses.getFirst().x, 1e-9);
        assertEquals(0.0, linked.settings().targetAngleXDeg(), 1e-12, "the stored target is untouched");

        // The decrease link pulls the other way and cancels an equal increase.
        GyroscopeController.onServerStarting(null);
        var down = realController(BlockPos.ZERO);
        down.links().channel(GyroLinkChannel.TARGET_X).setSignal(GyroLinkConfig.Direction.DECREASE, 5);
        ShipRig downRig = new ShipRig(new Matrix3d().scaling(5000), List.of(down), new Spec(1.0, 0, 0));
        downRig.tick(0.0, 0.0125);
        assertTrue(downRig.impulses.getFirst().x < -0.01);

        GyroscopeController.onServerStarting(null);
        var cancelled = realController(BlockPos.ZERO);
        cancelled.links().channel(GyroLinkChannel.TARGET_X).setSignal(GyroLinkConfig.Direction.INCREASE, 5);
        cancelled.links().channel(GyroLinkChannel.TARGET_X).setSignal(GyroLinkConfig.Direction.DECREASE, 5);
        ShipRig flat = new ShipRig(new Matrix3d().scaling(5000), List.of(cancelled), new Spec(1.0, 0, 0));
        flat.tick(0.0, 0.0125);
        assertEquals(0.0, flat.impulses.getFirst().length(), 1e-10);
    }

    @Test
    void redstoneLinkSignalsDriveStiffnessAndAuthorityOfTheFleet() {
        // Stiffness 0 on X leaves X alone; a link pushing it up to 100 brings the X restoring torque back.
        var ctrl = realController(BlockPos.ZERO);
        ctrl.setStiffnessPercent(0, 100);
        ShipRig off = new ShipRig(new Matrix3d().scaling(5000), List.of(ctrl), new Spec(1.0, 0, 0));
        off.pose.orientation().set(Math.sin(0.2), 0, 0, Math.cos(0.2));
        off.tick(0.0, 0.0125);
        assertEquals(0.0, off.impulses.getFirst().x, 1e-12);

        GyroscopeController.onServerStarting(null);
        var linked = realController(BlockPos.ZERO);
        linked.setStiffnessPercent(0, 100);
        linked.links().setStep(GyroLinkChannel.STIFFNESS_X, 7.0);
        linked.links().channel(GyroLinkChannel.STIFFNESS_X).setSignal(GyroLinkConfig.Direction.INCREASE, 15);
        ShipRig on = new ShipRig(new Matrix3d().scaling(5000), List.of(linked), new Spec(1.0, 0, 0));
        on.pose.orientation().set(Math.sin(0.2), 0, 0, Math.cos(0.2));
        on.tick(0.0, 0.0125);
        assertTrue(on.impulses.getFirst().x < -0.01, "linked stiffness restores the X tilt");
    }

    @Test
    void invertedShipAtExact180DegBreaksSingularityWithFiniteTorque() {
        ShipRig levelTarget = new ShipRig(new Matrix3d().scaling(5000), List.of(), new Spec(1.0, 0, 0));
        levelTarget.pose.orientation().identity().rotateX(Math.PI);
        levelTarget.tick(0.0, 0.0125);
        Vector3d impulse = levelTarget.impulses.getFirst();
        assertTrue(impulse.isFinite());
        assertTrue(impulse.length() > 1.0, "Inverted ship must receive non-zero recovery torque");

        GyroscopeController.onServerStarting(null);
        var controller = realController(BlockPos.ZERO);
        controller.setTarget(12.0, -8.0);
        ShipRig angledTarget = new ShipRig(new Matrix3d().scaling(5000), List.of(controller), new Spec(1.0, 0, 0));
        // Orient ship 180 deg away from desired up.
        angledTarget.pose.orientation().identity().rotateX(Math.toRadians(12.0)).rotateZ(Math.toRadians(-8.0)).rotateX(Math.PI);
        angledTarget.tick(0.0, 0.0125);
        Vector3d angledImpulse = angledTarget.impulses.getFirst();
        assertTrue(angledImpulse.isFinite());
        assertTrue(angledImpulse.length() > 1.0);
    }

    @Test
    void yawModesControlYawFreeDampAndHoldHeading() {
        // FREE: spinning ship receives zero yaw torque.
        var freeCtrl = realController(BlockPos.ZERO);
        freeCtrl.setYawMode(YawMode.FREE);
        ShipRig freeRig = new ShipRig(new Matrix3d().scaling(5000), List.of(freeCtrl), new Spec(1.0, 0, 0));
        freeRig.velocity.y = 2.0;
        freeRig.tick(0.0, 0.0125);
        assertEquals(0.0, freeRig.impulses.getFirst().y, 1e-12);

        // DAMP: spinning ship receives opposing yaw torque.
        GyroscopeController.onServerStarting(null);
        var dampCtrl = realController(BlockPos.ZERO);
        dampCtrl.setYawMode(YawMode.DAMP);
        ShipRig dampRig = new ShipRig(new Matrix3d().scaling(5000), List.of(dampCtrl), new Spec(1.0, 0, 0));
        dampRig.velocity.y = 2.0;
        dampRig.tick(0.0, 0.0125);
        assertTrue(dampRig.impulses.getFirst().y < 0.0);

        // HOLD: ship facing North (0 deg) with target East (90 deg) receives negative Y torque to turn clockwise toward East.
        GyroscopeController.onServerStarting(null);
        var holdCtrl = realController(BlockPos.ZERO);
        holdCtrl.setYawMode(YawMode.HOLD, 90.0);
        ShipRig holdRig = new ShipRig(new Matrix3d().scaling(5000), List.of(holdCtrl), new Spec(1.0, 0, 0));
        holdRig.tick(0.0, 0.0125);
        assertTrue(holdRig.impulses.getFirst().y < -1.0);
    }

    @Test
    void controllerOverridesGyroStiffnessLimitsAuthorityAndCapsResponseAtGlobalConfig() {
        var ctrl = realController(BlockPos.ZERO);
        ctrl.setStiffness(0.5, 0.0);
        ctrl.setAuthorityLimit(50);
        // Attempt to exceed global config bounds: must clamp to global omegaTarget / dampingRatio.
        ctrl.setResponse(999.0, 999.0);
        assertEquals(GyroscopeConfig.gyroscopeOmegaTarget(), ctrl.settings().omega(), 1e-9);
        assertEquals(GyroscopeConfig.gyroscopeDampingRatio(), ctrl.settings().damping(), 1e-9);

        // Even with gyro redstone at 15 (which would release without controller), controller stiffness governs.
        ShipRig rig = new ShipRig(new Matrix3d().scaling(5000), List.of(ctrl), new Spec(1.0, 15, 15));
        rig.pose.orientation().set(Math.sin(0.2), 0, 0, Math.cos(0.2));
        rig.tick(0.0, 0.0125);
        Vector3d impulse = rig.impulses.getFirst();
        assertTrue(impulse.x < 0.0, "Controller 50% X stiffness overrides gyro redstone 15");
        assertEquals(0.0, impulse.z, 1e-12);
        verify(rig.gyros.getFirst()).setControlledByShipController(true);

        // Authority limit 50% halves impulse compared to 100%.
        GyroscopeController.onServerStarting(null);
        var fullCtrl = realController(BlockPos.ZERO);
        fullCtrl.setStiffness(0.5, 0.0);
        fullCtrl.setAuthorityLimit(100);
        ShipRig fullRig = new ShipRig(new Matrix3d().scaling(5000), List.of(fullCtrl), new Spec(1.0, 15, 15));
        fullRig.pose.orientation().set(Math.sin(0.2), 0, 0, Math.cos(0.2));
        fullRig.tick(0.0, 0.0125);
        assertEquals(fullRig.impulses.getFirst().x * 0.5, impulse.x, 1e-10);
    }

    @Test
    void multipleControllersPickOneDeterministicWinnerAndMarkOthersInactive() {
        var low = realController(new BlockPos(0, 0, 0));
        var high = realController(new BlockPos(5, 0, 5));
        ShipRig rig = new ShipRig(new Matrix3d().scaling(5000), List.of(high, low), new Spec(1.0, 0, 0));
        rig.tick(0.0, 0.0125);

        GyroControllerBlockEntity winner = rig.controllers.get(1);
        GyroControllerBlockEntity loser = rig.controllers.get(0);
        assertTrue(winner.isActiveController());
        assertFalse(loser.isActiveController());
        assertSame(winner, GyroscopeController.findActiveController(rig.sub));
        assertSame(winner, GyroControlApi.findController(rig.sub).orElseThrow());
    }

    @Test
    void presetsApplyExpectedTuningAndMatchCleanly() {
        var ctrl = realController(BlockPos.ZERO);
        double maxO = GyroscopeConfig.gyroscopeOmegaTarget();
        double maxD = GyroscopeConfig.gyroscopeDampingRatio();

        ctrl.applyPreset("gentle");
        assertEquals(1.0, ctrl.settings().omega(), 1e-9);
        assertEquals(0.9, ctrl.settings().damping(), 1e-9);
        assertEquals(0, GyroProfile.matchingPreset(ctrl.settings().omega(), ctrl.settings().damping(), maxO, maxD));

        ctrl.applyPreset("balanced");
        assertEquals(2.0, ctrl.settings().omega(), 1e-9);
        assertEquals(0.9, ctrl.settings().damping(), 1e-9);
        assertEquals(1, GyroProfile.matchingPreset(ctrl.settings().omega(), ctrl.settings().damping(), maxO, maxD));

        ctrl.applyPreset("firm");
        assertEquals(maxO, ctrl.settings().omega(), 1e-9);
        assertEquals(maxD, ctrl.settings().damping(), 1e-9);
        assertEquals(2, GyroProfile.matchingPreset(ctrl.settings().omega(), ctrl.settings().damping(), maxO, maxD));

        ctrl.setResponse(1.4, 0.5);
        assertEquals(-1, GyroProfile.matchingPreset(ctrl.settings().omega(), ctrl.settings().damping(), maxO, maxD));
    }

    @Test
    void perGyroDisabledAndCombinedStiffnessWithRedstonePrevailRules() {
        var gyro = new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(), BlockPos.ZERO,
                GyroscopeRegistry.GYROSCOPE.get().defaultBlockState());
        assertTrue(gyro.isEnabled());
        assertFalse(gyro.isDisabled());
        assertEquals(100, gyro.getConfigStiffnessX());
        assertEquals(1.0, gyro.stiffnessX(), 1e-9);

        gyro.setConfigStiffnessX(60);
        assertEquals(0.6, gyro.stiffnessX(), 1e-9);

        // Neighboring redstone signal (12 -> stiffness 0.2) prevails over config 60%.
        var spyGyro = spy(gyro);
        when(spyGyro.getOwnSignalX()).thenReturn(12);
        assertEquals(0.2, spyGyro.stiffnessX(), 1e-9);

        // Disabled gyro contributes zero fleet capacity.
        var disabled = mock(GyroscopeBlockEntity.class);
        when(disabled.powerScale()).thenReturn(1.0);
        when(disabled.authorityMultiplier()).thenReturn(1.0);
        when(disabled.isDisabled()).thenReturn(true);
        var rig = new ShipRig(new Matrix3d().scaling(5000), List.of());
        when(rig.plot.getBlockEntityActors()).thenReturn(List.of(disabled));
        rig.tick(0.0, 0.0125);
        assertTrue(rig.impulses.isEmpty());
        verify(disabled).setFleetState(0, 0, 0.0, 1);
    }

    @Test
    void controllerAndGyroPersistConfigurationInNbtAndExposeApi() {
        var ctrl = realController(BlockPos.ZERO);
        ctrl.setTarget(12.5, -7.5);
        ctrl.setStiffness(0.4, 0.8);
        ctrl.setYawMode(YawMode.HOLD, 215.0);
        ctrl.setResponse(1.8, 0.75);
        ctrl.setAuthorityLimit(65);

        CompoundTag savedCtrl = ctrl.saveWithoutMetadata(REGISTRIES);
        var restoredCtrl = realController(BlockPos.ZERO);
        restoredCtrl.loadWithComponents(savedCtrl, REGISTRIES);

        GyroStatus status = restoredCtrl.getStatus();
        assertEquals(12.5, status.targetAngleXDeg(), 1e-9);
        assertEquals(-7.5, status.targetAngleZDeg(), 1e-9);
        assertEquals(0.4, status.stiffnessX(), 1e-9);
        assertEquals(0.8, status.stiffnessZ(), 1e-9);
        assertEquals(YawMode.HOLD, status.yawMode());
        assertEquals(215.0, status.targetHeadingDeg(), 1e-9);
        assertEquals(1.8, status.omega(), 1e-9);
        assertEquals(0.75, status.damping(), 1e-9);
        assertEquals(65, status.authorityLimitPercent());

        // Public API findTarget works against a loaded Level.
        Level level = mock(Level.class);
        when(level.isLoaded(BlockPos.ZERO)).thenReturn(true);
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(restoredCtrl);
        AttitudeCommandTarget api = GyroControlApi.findTarget(level, BlockPos.ZERO).orElseThrow();
        assertEquals(215.0, api.getStatus().targetHeadingDeg(), 1e-9);

        // Per-gyro NBT persistence.
        var gyro = new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(), BlockPos.ZERO,
                GyroscopeRegistry.GYROSCOPE.get().defaultBlockState());
        gyro.setEnabled(false);
        gyro.setConfigStiffnessX(35);
        gyro.setConfigStiffnessZ(70);
        CompoundTag savedGyro = gyro.saveWithoutMetadata(REGISTRIES);
        var restoredGyro = new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(), BlockPos.ZERO,
                GyroscopeRegistry.GYROSCOPE.get().defaultBlockState());
        restoredGyro.loadWithComponents(savedGyro, REGISTRIES);
        assertFalse(restoredGyro.isEnabled());
        assertEquals(35, restoredGyro.getConfigStiffnessX());
        assertEquals(70, restoredGyro.getConfigStiffnessZ());

        // Placement direction faces opposite horizontal look direction.
        var placeCtx = mock(net.minecraft.world.item.context.BlockPlaceContext.class);
        when(placeCtx.getHorizontalDirection()).thenReturn(Direction.EAST);
        assertEquals(Direction.WEST, GyroscopeRegistry.GYRO_CONTROLLER.get().getStateForPlacement(placeCtx).getValue(GyroControllerBlock.FACING));
    }

    @Test
    void networkReachCheckValidatesLevelAndDistance() {
        ServerLevel level = mock(ServerLevel.class);
        ServerLevel otherLevel = mock(ServerLevel.class);
        ServerPlayer player = mock(ServerPlayer.class);
        when(player.level()).thenReturn(level);
        when(player.chunkPosition()).thenReturn(new ChunkPos(0, 0));

        var ctrl = realController(new BlockPos(10, 64, 10));
        ctrl.setLevel(level);

        when(player.position()).thenReturn(new Vec3(10.5, 64.5, 13.5));
        assertTrue(GyroscopeNetwork.canReach(player, ctrl));

        when(player.position()).thenReturn(new Vec3(30.0, 64.5, 10.5));
        assertFalse(GyroscopeNetwork.canReach(player, ctrl));

        ctrl.setLevel(otherLevel);
        when(player.position()).thenReturn(new Vec3(10.5, 64.5, 10.5));
        assertFalse(GyroscopeNetwork.canReach(player, ctrl));
    }
}
