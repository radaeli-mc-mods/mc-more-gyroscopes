package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import java.lang.reflect.Field;
import java.util.*;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

/** Compares actual production impulses against unmodified Aeroworks 1.5.0 bytecode. */
class GyroscopeParityTest {
    @BeforeEach void reset() throws Exception {
        GyroscopeController.onServerStarting(null);
        com.mred231.aeroworks.content.gyroscope.GyroscopeController.onServerStarting(null);
        String[] upstream = {"gyroscopeOmegaTarget", "gyroscopeDampingRatio", "gyroscopeAuthorityPerUnit", "gyroscopeFeedForwardGain", "gyroscopeFeedForwardSmoothing", "gyroscopeYawDamping", "gyroscopeReferenceRpm", "gyroscopeStressImpact"};
        double[] values = {3, .9, 5000, 1, .2, 1, 256, 16};
        for (int i=0; i<upstream.length; i++) {
            Field field = com.mred231.aeroworks.Config.class.getDeclaredField(upstream[i]);
            field.setAccessible(true); field.setDouble(null, values[i]);
        }
    }

    record Spec(double rpmScale, int signalX, int signalZ, double units) {
        Spec(double rpmScale, int signalX, int signalZ) { this(rpmScale, signalX, signalZ, 1); }
    }
    static final class Rig {
        final ServerSubLevel sub = mock(ServerSubLevel.class);
        final ServerLevelPlot plot = mock(ServerLevelPlot.class);
        final RigidBodyHandle handle = mock(RigidBodyHandle.class);
        final MassData mass = mock(MassData.class);
        final Pose3d pose = new Pose3d();
        final Vector3d velocity = new Vector3d();
        final List<Vector3d> impulses = new ArrayList<>();
        final List<int[]> reports = new ArrayList<>();
        final List<Double> installedUnits = new ArrayList<>();
        Rig(boolean reference, Matrix3d tensor, Spec... specs) {
            when(sub.getPlot()).thenReturn(plot);
            when(sub.getMassTracker()).thenReturn(mass);
            when(sub.logicalPose()).thenReturn(pose);
            when(mass.getInertiaTensor()).thenReturn(tensor);
            when(mass.getInverseInertiaTensor()).thenReturn(new Matrix3d(tensor).invert());
            when(handle.getAngularVelocity(any(Vector3d.class))).thenAnswer(call -> ((Vector3d)call.getArgument(0)).set(velocity));
            doAnswer(call -> { impulses.add(new Vector3d((Vector3dc)call.getArgument(0))); return null; }).when(handle).applyTorqueImpulse(any());
            List<BlockEntitySubLevelActor> actors = new ArrayList<>();
            for (Spec spec : specs) {
                if (reference) {
                    var gyro = mock(com.mred231.aeroworks.content.gyroscope.GyroscopeBlockEntity.class);
                    when(gyro.currentRpmScale()).thenReturn(spec.rpmScale());
                    when(gyro.getOwnSignalX()).thenReturn(spec.signalX()); when(gyro.getOwnSignalZ()).thenReturn(spec.signalZ());
                    doAnswer(call -> { reports.add(new int[]{call.getArgument(0),call.getArgument(1),call.getArgument(2),call.getArgument(3)}); return null; })
                            .when(gyro).setFleetState(anyInt(),anyInt(),anyInt(),anyInt());
                    actors.add(gyro);
                } else {
                    var gyro = mock(GyroscopeBlockEntity.class);
                    when(gyro.currentRpmScale()).thenReturn(spec.rpmScale());
                    when(gyro.getOwnSignalX()).thenReturn(spec.signalX()); when(gyro.getOwnSignalZ()).thenReturn(spec.signalZ());
                    // The participant contract runs the real block entity code on top of the stubbed inputs.
                    when(gyro.powerScale()).thenCallRealMethod();
                    when(gyro.stiffnessX()).thenCallRealMethod(); when(gyro.stiffnessZ()).thenCallRealMethod();
                    when(gyro.authorityMultiplier()).thenReturn(spec.units());
                    doAnswer(call -> {
                        double units = call.getArgument(2);
                        installedUnits.add(units);
                        reports.add(new int[]{call.getArgument(0),call.getArgument(1),(int)units,call.getArgument(3)}); return null; })
                            .when(gyro).setFleetState(anyInt(),anyInt(),anyDouble(),anyInt());
                    actors.add(gyro);
                }
            }
            actors.add(mock(BlockEntitySubLevelActor.class)); // Unrelated actors must not contribute.
            when(plot.getBlockEntityActors()).thenReturn(actors);
        }
        void tick(boolean reference, double stamp, double dt) {
            if (reference) com.mred231.aeroworks.content.gyroscope.GyroscopeController.tick(sub, stamp, handle, dt);
            else GyroscopeController.tick(sub, stamp, handle, dt);
        }
    }

    @Test void impulsesAndReportsMatchOriginalAcrossFleetsOrientationsAndSubsteps() {
        var random = new Random(0x6A7B2026);
        for (int scenario=0; scenario<64; scenario++) {
            Spec[] fleet = new Spec[scenario % 5];
            for (int i=0; i<fleet.length; i++) fleet[i] = new Spec(scenario%8==0 ? 0 : random.nextDouble(), random.nextInt(16), random.nextInt(16));
            var tensor = new Matrix3d().scaling(100+random.nextDouble()*30000, 100+random.nextDouble()*15000, 100+random.nextDouble()*40000);
            Rig actual = new Rig(false,tensor,fleet), expected = new Rig(true,tensor,fleet);
            for (int step=0; step<12; step++) {
                var q = new Quaterniond().rotationXYZ(random.nextDouble()*Math.PI,random.nextDouble()*Math.PI,random.nextDouble()*Math.PI);
                actual.pose.orientation().set(q); expected.pose.orientation().set(q);
                var v = new Vector3d(random.nextDouble()*4-2,random.nextDouble()*4-2,random.nextDouble()*4-2);
                actual.velocity.set(v); expected.velocity.set(v);
                when(actual.mass.isInvalid()).thenReturn(step==6); when(expected.mass.isInvalid()).thenReturn(step==6);
                double dt = step%2==0 ? 1.0/80 : 1.0/40;
                actual.tick(false,step,dt); expected.tick(true,step,dt);
                // Duplicate block callbacks in the same substep must not apply another impulse.
                actual.tick(false,step,dt); expected.tick(true,step,dt);
                assertEquals(expected.impulses.size(),actual.impulses.size());
                for (int i=0; i<expected.impulses.size(); i++) {
                    var a=actual.impulses.get(i); var e=expected.impulses.get(i);
                    assertTrue(a.isFinite());
                    assertEquals(e.x,a.x,1e-10); assertEquals(e.y,a.y,1e-10); assertEquals(e.z,a.z,1e-10);
                }
                assertEquals(expected.reports.size(),actual.reports.size());
                for (int i=0; i<expected.reports.size(); i++) assertArrayEquals(expected.reports.get(i),actual.reports.get(i));
            }
        }
    }

    @Test void aLevelStationaryShipReceivesNoTorqueAndReportsFullStability() {
        Rig rig=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        rig.tick(false,0,.0125);
        assertEquals(1,rig.impulses.size()); assertEquals(0,rig.impulses.getFirst().length(),1e-12);
        assertArrayEquals(new int[]{100,100,1,1},rig.reports.getFirst());
    }
    @Test void redstoneFifteenReleasesBothRestoringAxes() {
        Rig rig=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,15,15));
        rig.pose.orientation().rotationXYZ(.4,0,.6); rig.tick(false,0,.0125);
        assertEquals(0,rig.impulses.getFirst().length(),1e-12);
    }
    @Test void tiltReceivesRestoringTorqueAndYawReceivesOpposingDamping() throws Exception {
        Rig tilt=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        // Explicit axis-angle components keep the fixture independent of JOML's rotation builders.
        tilt.pose.orientation().set(Math.sin(.2),0,0,Math.cos(.2));
        tilt.tick(false,0,.0125);
        assertTrue(tilt.impulses.getFirst().x<0);
        Rig yaw=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        yaw.velocity.y=2; yaw.tick(false,0,.0125);
        assertTrue(yaw.impulses.getFirst().y<0);
    }
    @Test void stoppedFleetAndInvalidMassDoNotApplyForces() {
        Rig off=new Rig(false,new Matrix3d().scaling(10000),new Spec(0,0,0));
        off.tick(false,0,.0125); assertTrue(off.impulses.isEmpty());
        assertArrayEquals(new int[]{0,0,1,2},off.reports.getFirst());
        Rig invalid=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        when(invalid.mass.isInvalid()).thenReturn(true); invalid.tick(false,0,.0125);
        assertTrue(invalid.impulses.isEmpty());
    }
    @Test void substepDeduplicationAndLifecycleResetDoNotSuppressFreshControllers() {
        Rig rig=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        rig.tick(false,0,.0125); rig.tick(false,0,.0125); assertEquals(1,rig.impulses.size());
        GyroscopeController.detach(rig.sub); rig.tick(false,0,.0125); assertEquals(2,rig.impulses.size());
        GyroscopeController.onServerStopping(null); rig.tick(false,0,.0125); assertEquals(3,rig.impulses.size());
    }
    @Test void sublevelUnloadAndRemovalDetachTheirControllers() {
        var container=mock(dev.ryanhcode.sable.api.sublevel.SubLevelContainer.class);
        var event=new dev.ryanhcode.sable.neoforge.event.ForgeSableSubLevelContainerReadyEvent(null,container);
        GyroscopeController.onSubLevelContainerReady(event);
        var captor=org.mockito.ArgumentCaptor.forClass(dev.ryanhcode.sable.api.sublevel.SubLevelObserver.class);
        verify(container).addObserver(captor.capture());
        Rig rig=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        rig.tick(false,0,.0125);
        for(var reason:dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.values()) {
            int previous=rig.impulses.size();
            captor.getValue().onSubLevelRemoved(rig.sub,reason);
            rig.tick(false,0,.0125); assertEquals(previous+1,rig.impulses.size());
        }
    }
    @Test void lowRpmAndUnpoweredFleetMembersPreserveOriginalAuthorityScaling() {
        Rig full=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
        Rig slow=new Rig(false,new Matrix3d().scaling(5000),new Spec(.25,0,0));
        Rig mixed=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0),new Spec(0,0,0));
        for(var rig:List.of(full,slow,mixed)) { rig.pose.orientation().set(Math.sin(.2),0,0,Math.cos(.2)); rig.tick(false,0,.0125); }
        assertEquals(full.impulses.getFirst().x*.25,slow.impulses.getFirst().x,1e-10);
        assertEquals(full.impulses.getFirst().x*.5,mixed.impulses.getFirst().x,1e-10);
        assertEquals(25,slow.reports.getFirst()[1]); assertEquals(2,mixed.reports.getFirst()[2]);
    }
    @Test void dampingCannotReverseAngularVelocityWithinOneStep() {
        for(double speed:new double[]{1e-12,.01,1,100}) {
            Rig rig=new Rig(false,new Matrix3d().scaling(5000),new Spec(1,0,0));
            rig.velocity.x=speed; rig.tick(false,0,.5);
            double change=rig.impulses.getFirst().x/5000;
            assertTrue(change<=0); assertTrue(speed+change>=-1e-12);
        }
    }
}
