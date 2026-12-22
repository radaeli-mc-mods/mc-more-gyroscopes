package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeParityTest.Rig;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeParityTest.Spec;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticEffectHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GyroscopeVariantTest {
    @BeforeAll static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }
    @BeforeEach void resetControllers() { GyroscopeController.onServerStarting(null); }

    static GyroscopeBlockEntity entity(BlockState state) {
        return new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(), BlockPos.ZERO, state);
    }
    static AABB bounds(BlockState state) {
        return state.getCollisionShape(null, BlockPos.ZERO, CollisionContext.empty()).bounds();
    }
    static Rig tilted(Spec... fleet) {
        Rig rig = new Rig(false, new Matrix3d().scaling(5000), fleet);
        rig.pose.orientation().set(Math.sin(.2), 0, 0, Math.cos(.2));
        rig.tick(false, 0, .0125);
        return rig;
    }

    // Fleet behaviour

    @Test void fourMiniGyroscopesActExactlyLikeOneStandard() {
        var mini = new Spec(1, 0, 0, .25);
        Rig standard = tilted(new Spec(1, 0, 0)), minis = tilted(mini, mini, mini, mini);
        assertEquals(standard.impulses.getFirst(), minis.impulses.getFirst());
        assertArrayEquals(standard.reports.getFirst(), minis.reports.getFirst());
        assertEquals(1.0, minis.installedUnits.getFirst());
    }
    @Test void capacityAddsTheSizeOfEveryShape() {
        Rig rig = new Rig(false, new Matrix3d().scaling(10000), new Spec(1, 0, 0), new Spec(1, 0, 0, .5));
        rig.tick(false, 0, .0125);
        assertEquals(75, rig.reports.getFirst()[1]);
        assertEquals(2, rig.reports.getFirst()[3]);
        assertEquals(1.5, rig.installedUnits.getFirst());
    }
    @Test void aStoppedSmallGyroscopeOnlyCostsItsOwnShareOfTheFleet() {
        Rig full = tilted(new Spec(1, 0, 0));
        Rig withStoppedMini = tilted(new Spec(1, 0, 0), new Spec(0, 0, 0, .25));
        Rig withStoppedStandard = tilted(new Spec(1, 0, 0), new Spec(0, 0, 0));
        assertEquals(full.impulses.getFirst().x * .8, withStoppedMini.impulses.getFirst().x, 1e-10);
        assertEquals(full.impulses.getFirst().x * .5, withStoppedStandard.impulses.getFirst().x, 1e-10);
    }
    @Test void axisReleaseIsWeightedBySize() {
        // Releasing the small gyroscope on X removes a fifth of the stiffness, not half of it.
        Rig rigid = tilted(new Spec(1, 0, 0), new Spec(1, 0, 0, .25));
        Rig released = tilted(new Spec(1, 0, 0), new Spec(1, 15, 0, .25));
        assertEquals(rigid.impulses.getFirst().x * .8, released.impulses.getFirst().x, 1e-10);
    }

    // Blocks

    @Test void everyShapeSharesTheBlockEntityAndHasItsOwnStress() {
        double[] stress = {16, 8, 12, 4};
        var blocks = GyroscopeRegistry.blocks();
        assertEquals(GyroVariant.values().length, blocks.size());
        for (int i = 0; i < blocks.size(); i++) {
            assertEquals(GyroscopeRegistry.items().get(i).get(), blocks.get(i).get().asItem());
        }
        var kinetic = GyroscopeRegistry.kineticBlocks();
        assertEquals(stress.length, kinetic.size());
        for (int i = 0; i < kinetic.size(); i++) {
            var state = kinetic.get(i).get().defaultBlockState();
            assertTrue(GyroscopeRegistry.GYROSCOPE_ENTITY.get().isValid(state));
            assertFalse(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get().isValid(state));
            var be = entity(state);
            assertEquals(((GyroBlock) kinetic.get(i).get()).variant(), be.variant());
            assertEquals(stress[i], be.calculateStressApplied());
        }
        var powered = GyroscopeRegistry.poweredBlocks();
        assertEquals(3, powered.size());
        for (var holder : powered) {
            var block = holder.get();
            var state = block.defaultBlockState();
            assertFalse(block instanceof IRotate, "M3 non-kinetic variant must not implement IRotate: " + holder.getId());
            assertFalse(GyroscopeRegistry.GYROSCOPE_ENTITY.get().isValid(state));
            assertTrue(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get().isValid(state));
            var be = new PoweredGyroBlockEntity(GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(), BlockPos.ZERO, state);
            assertEquals(((GyroBlock) block).variant(), be.variant());
        }
    }
    @Test void slabStaysInsideItsHalfBlockOnBothMounts() {
        var block = GyroscopeRegistry.SLAB_GYROSCOPE.get();
        var context = mock(BlockPlaceContext.class);
        for (var clicked : Direction.values()) {
            when(context.getClickedFace()).thenReturn(clicked);
            var state = block.getStateForPlacement(context);
            var facing = clicked == Direction.DOWN ? Direction.UP : Direction.DOWN;
            assertEquals(facing, state.getValue(GyroscopeBlock.FACING));
            var expected = facing == Direction.DOWN ? new AABB(0, 0, 0, 1, .5, 1) : new AABB(0, .5, 0, 1, 1, 1);
            assertEquals(expected, bounds(state));
            assertEquals(expected, state.getShape(null, BlockPos.ZERO, CollisionContext.empty()).bounds());
            for (var face : Direction.values()) assertEquals(face == facing, block.hasShaftTowards(null, BlockPos.ZERO, state, face));
        }
    }
    @Test void inlinePassesAShaftThroughBothEndsOfEveryAxis() {
        var block = GyroscopeRegistry.INLINE_GYROSCOPE.get();
        assertEquals(3, block.getStateDefinition().getPossibleStates().size());
        for (var state : block.getStateDefinition().getPossibleStates()) {
            var axis = state.getValue(InlineGyroscopeBlock.AXIS);
            assertEquals(axis, block.getRotationAxis(state));
            for (var face : Direction.values()) assertEquals(face.getAxis() == axis, block.hasShaftTowards(null, BlockPos.ZERO, state, face));
            assertEquals(axis, block.mountDirection(state).getAxis());
            var expected = switch (axis) {
                case X -> new AABB(0, 1/16.0, 1/16.0, 1, 15/16.0, 15/16.0);
                case Y -> new AABB(1/16.0, 0, 1/16.0, 15/16.0, 1, 15/16.0);
                case Z -> new AABB(1/16.0, 1/16.0, 0, 15/16.0, 15/16.0, 1);
            };
            assertEquals(expected, bounds(state));
            assertEquals(expected, state.getShape(null, BlockPos.ZERO, CollisionContext.empty()).bounds());
        }
    }
    @Test void miniSticksToTheClickedFaceWithTheCompactOpenRotorBounds() {
        var block = GyroscopeRegistry.MINI_GYROSCOPE.get();
        var context = mock(BlockPlaceContext.class);
        for (var clicked : Direction.values()) {
            when(context.getClickedFace()).thenReturn(clicked);
            var state = block.getStateForPlacement(context);
            var mount = clicked.getOpposite();
            assertEquals(mount, state.getValue(MiniGyroscopeBlock.FACING));
            var box = bounds(state);
            int depth = 10;
            assertEquals(8 * depth * 8 / 4096.0, box.getXsize() * box.getYsize() * box.getZsize(), 1e-9);
            assertEquals(depth / 16.0, box.max(mount.getAxis()) - box.min(mount.getAxis()), 1e-9);
            // The box touches the support face and is centered on the other two axes.
            double face = mount.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(mount.getAxis()) : box.min(mount.getAxis());
            assertEquals(mount.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0, face);
            for (var axis : Direction.Axis.values()) if (axis != mount.getAxis()) {
                assertEquals(.5, box.getCenter().get(axis), 1e-9);
                assertEquals(8 / 16.0, box.max(axis) - box.min(axis), 1e-9);
            }
            for (var side : Direction.values()) {
                assertEquals(side == mount, block.hasShaftTowards(null, BlockPos.ZERO, state, side));
                assertEquals(side != mount, block.readsSignalFrom(state, side));
            }
            assertEquals(mount.getAxis(), ((IRotate) block).getRotationAxis(state));
        }
    }
    @Test void miniIgnoresRedstoneComingThroughItsSupport() throws Exception {
        var state = GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState().setValue(MiniGyroscopeBlock.FACING, Direction.EAST);
        var gyro = spy(entity(state));
        var level = mock(Level.class);
        when(level.tickRateManager()).thenReturn(mock(net.minecraft.world.TickRateManager.class));
        gyro.setLevel(level); gyro.updateSpeed = false;
        GyroscopeBlockEntityTest.set(gyro, KineticBlockEntity.class, "effects", new KineticEffectHandler(gyro));
        doNothing().when(gyro).initialize(); doNothing().when(gyro).lazyTick(); doNothing().when(gyro).sendData();
        GyroscopeBlockEntityTest.set(gyro, KineticBlockEntity.class, "validationCountdown", Integer.MAX_VALUE);
        when(level.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        when(level.getSignal(BlockPos.ZERO.east(), Direction.EAST)).thenReturn(15);
        when(level.getSignal(BlockPos.ZERO.west(), Direction.WEST)).thenReturn(4);
        gyro.tick();
        assertEquals(4, gyro.getOwnSignalX());
        assertEquals(0, gyro.getOwnSignalZ());
    }
    @Test void gogglesCompareInstalledSizeInsteadOfBlockCount() throws Exception {
        var gyro = spy(entity(GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState()));
        doReturn(0f).when(gyro).calculateStressApplied();
        doNothing().when(gyro).sendData();
        GyroscopeBlockEntityTest.effective(gyro, 256);
        gyro.setFleetState(40, 75, .75, 1);
        var lines = new ArrayList<Component>(); gyro.addToGoggleTooltip(lines, false);
        assertTrue(lines.getFirst().toString().contains("status.underpowered"));
        assertTrue(lines.toString().contains("gyroscope.units"));
        assertTrue(lines.toString().contains("0.75"));
        gyro.setFleetState(60, 100, 1.0, 1);
        lines.clear(); gyro.addToGoggleTooltip(lines, false);
        assertTrue(lines.getFirst().toString().contains("status.steady"));
    }

    // Rendering math

    @Test void shaftRotationPointsAtItsSideAndKeepsTheOriginalVerticalSpin() {
        float angle = .7f;
        for (var side : Direction.values()) {
            var tip = new Vector3f(0, 0, 1).rotate(GyroscopePose.shaft(side, angle, new Quaternionf()));
            assertTrue(tip.distance(side.step()) < 1e-5, side.toString());
        }
        for (var side : new Direction[]{Direction.UP, Direction.DOWN}) {
            boolean up = side == Direction.UP;
            var original = new Quaternionf().rotateX((float) (up ? -Math.PI / 2 : Math.PI / 2)).rotateZ(up ? angle : -angle);
            var corner = new Vector3f(.3f, .2f, .5f);
            assertTrue(corner.rotate(original, new Vector3f()).distance(corner.rotate(GyroscopePose.shaft(side, angle, new Quaternionf()), new Vector3f())) < 1e-5);
        }
    }
    @Test void mountRotationCarriesTheBasePlateOntoTheMountFace() {
        for (var mount : Direction.values()) {
            var down = new Vector3f(0, -1, 0).rotate(GyroscopePose.mount(mount, new Quaternionf()));
            assertTrue(down.distance(mount.step()) < 1e-5, mount.toString());
        }
    }
    @Test void variantRotorsUseTheirExportOffsetAndTurnAboutTheirOwnCenter() {
        for (var variant : List.of(GyroVariant.MINI, GyroVariant.SLAB)) {
            // The slab rotor sits 2 px towards its mount; the heavy mini rotor is centred in the block.
            float toMount = variant == GyroVariant.SLAB ? 2 / 16f : 0;
            for (var mount : Direction.values()) {
                var offset = GyroscopePose.rotorOffset(variant, mount);
                assertTrue(offset.distance(mount.step().mul(toMount)) < 1e-6);
                assertTrue(GyroscopePose.compensationPivot(variant, mount).distance(offset.add(.5f, .5f, .5f)) < 1e-6);
                assertArrayEquals(new Direction[]{mount}, GyroscopePose.visibleShafts(variant, mount));
                // The mini rotor turns with its mount, so its spin axis always runs along the shaft.
                var axis = new Vector3f(0, -1, 0).rotate(GyroscopePose.rotorRest(variant, mount, new Quaternionf()));
                var expected = variant == GyroVariant.MINI ? mount.step() : new Vector3f(0, -1, 0);
                assertTrue(axis.distance(expected) < 1e-5, variant + " " + mount + " rotor axis");
            }
        }
        // The polished standard rotor sits at y 10 on mount DOWN (symmetric +-2/16 offsets on DOWN and UP).
        assertTrue(GyroscopePose.rotorOffset(GyroVariant.STANDARD, Direction.DOWN).distance(0, 2 / 16f, 0) < 1e-6);
        assertTrue(GyroscopePose.rotorOffset(GyroVariant.STANDARD, Direction.UP).distance(0, -2 / 16f, 0) < 1e-6);
        assertTrue(GyroscopePose.compensationPivot(GyroVariant.STANDARD, Direction.DOWN).distance(.5f, .5f + 2 / 16f, .5f) < 1e-6);
        assertTrue(GyroscopePose.compensationPivot(GyroVariant.STANDARD, Direction.UP).distance(.5f, .5f - 2 / 16f, .5f) < 1e-6);
        assertEquals(1.5f, GyroscopePose.visualSpinMultiplier(GyroVariant.STANDARD));
        assertEquals(1.5f, GyroscopePose.visualSpinMultiplier(GyroVariant.SLAB));
        assertEquals(1.5f, GyroscopePose.visualSpinMultiplier(GyroVariant.MINI));
        assertEquals(1.0f, GyroscopePose.visualSpinMultiplier(GyroVariant.INLINE));
        assertEquals(1.5f, GyroscopePose.visualSpinMultiplier(GyroVariant.ELECTRIC));
        assertEquals(1.0f, GyroscopePose.visualSpinMultiplier(GyroVariant.PASSIVE));
        assertEquals(1.5f, GyroscopePose.visualSpinMultiplier(GyroVariant.MINI_BATTERY));
        assertFalse(GyroscopePose.isGimballed(GyroVariant.INLINE));
    }

    @Test void shortenedShaftsKeepTheirMountingEndAndWidthOnEveryFace() {
        for (var variant : GyroVariant.values()) for (var side : Direction.values()) {
            float length = switch (variant) { case SLAB -> 4 / 16f; case MINI -> 6 / 16f; default -> .5f; };
            for (float angle : new float[]{0, .7f}) {
                var transform = GyroscopePose.shaftTransform(variant, side, angle, new org.joml.Matrix4f());
                var outer = transform.transformPosition(new Vector3f(0, 0, .5f));
                var inner = transform.transformPosition(new Vector3f());
                assertTrue(outer.distance(side.step().mul(.5f)) < 1e-6, variant + " " + side + " mounting end");
                assertTrue(inner.distance(side.step().mul(.5f-length)) < 1e-6, variant + " " + side + " inner end");
                assertEquals(length, outer.distance(inner), 1e-6);
                var left = transform.transformPosition(new Vector3f(-2 / 16f, 0, 0));
                var right = transform.transformPosition(new Vector3f(2 / 16f, 0, 0));
                assertEquals(4 / 16f, left.distance(right), 1e-6, "Only the length shrinks");
            }
        }
    }

    @Test void miniBatterySticksToClickedFaceWith8x12x8BoundsAndNoShaft() {
        var block = GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get();
        var context = mock(BlockPlaceContext.class);
        for (var clicked : Direction.values()) {
            when(context.getClickedFace()).thenReturn(clicked);
            var state = block.getStateForPlacement(context);
            var mount = clicked.getOpposite();
            assertEquals(mount, state.getValue(MiniBatteryGyroscopeBlock.FACING));
            var box = bounds(state);
            int depth = 12;
            assertEquals(8 * depth * 8 / 4096.0, box.getXsize() * box.getYsize() * box.getZsize(), 1e-9);
            assertEquals(depth / 16.0, box.max(mount.getAxis()) - box.min(mount.getAxis()), 1e-9);
            double face = mount.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(mount.getAxis()) : box.min(mount.getAxis());
            assertEquals(mount.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0, face);
            for (var axis : Direction.Axis.values()) if (axis != mount.getAxis()) {
                assertEquals(.5, box.getCenter().get(axis), 1e-9);
                assertEquals(8 / 16.0, box.max(axis) - box.min(axis), 1e-9);
            }
            for (var side : Direction.values()) {
                assertEquals(side != mount, block.readsSignalFrom(state, side));
            }
            assertEquals(0, GyroscopePose.visibleShafts(GyroVariant.MINI_BATTERY, mount).length);
            var offset = GyroscopePose.rotorOffset(GyroVariant.MINI_BATTERY, mount);
            assertTrue(offset.distance(mount.step().mul(-2 / 16f)) < 1e-6);
            var axis = new Vector3f(0, -1, 0).rotate(GyroscopePose.rotorRest(GyroVariant.MINI_BATTERY, mount, new Quaternionf()));
            assertTrue(axis.distance(mount.step()) < 1e-5);
        }
    }

    @Test void electricAndPassiveMountUpOrDownWithFullCubeBoundsAndNoShaft() {
        for (var block : List.of(GyroscopeRegistry.ELECTRIC_GYROSCOPE.get(), GyroscopeRegistry.PASSIVE_GYROSCOPE.get())) {
            var variant = block.variant();
            var context = mock(BlockPlaceContext.class);
            for (var clicked : Direction.values()) {
                when(context.getClickedFace()).thenReturn(clicked);
                var state = block.getStateForPlacement(context);
                var expectedMount = clicked == Direction.DOWN ? Direction.UP : Direction.DOWN;
                assertEquals(expectedMount, state.getValue(PoweredGyroBlock.FACING));
                assertEquals(new AABB(0, 0, 0, 1, 1, 1), bounds(state));
                assertEquals(0, GyroscopePose.visibleShafts(variant, expectedMount).length);
                var expectedOffset = variant == GyroVariant.ELECTRIC ? expectedMount.step().mul(-2 / 16f) : new Vector3f();
                assertTrue(GyroscopePose.rotorOffset(variant, expectedMount).distance(expectedOffset) < 1e-6);
            }
        }
    }

    @Test void inlineRotorStaysCentredAndFollowsTheThroughShaftOnAllAxes() {
        for (var state : GyroscopeRegistry.INLINE_GYROSCOPE.get().getStateDefinition().getPossibleStates()) {
            var mount = ((GyroBlock)state.getBlock()).mountDirection(state);
            assertEquals(new Vector3f(), GyroscopePose.rotorOffset(GyroVariant.INLINE, mount));
            assertEquals(new Vector3f(.5f), GyroscopePose.compensationPivot(GyroVariant.INLINE, mount));
            assertArrayEquals(new Direction[]{mount,mount.getOpposite()}, GyroscopePose.visibleShafts(GyroVariant.INLINE, mount));
            for (float angle : new float[]{0,.7f,2.1f}) {
                var spin = GyroscopePose.rotorSpin(GyroVariant.INLINE,state,9f,angle,new Quaternionf());
                assertTrue(new Vector3f(0,1,0).rotate(spin).distance(mount.getOpposite().step())<1e-6);
                var withDifferentFlywheelAngle = GyroscopePose.rotorSpin(GyroVariant.INLINE,state,0f,angle,new Quaternionf());
                assertEquals(spin,withDifferentFlywheelAngle,"Inline follows shaft angle, independently of free flywheel angle");
            }
        }
    }
}
