package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticEffectHandler;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.electronwill.nightconfig.core.CommentedConfig;
import net.neoforged.fml.config.IConfigSpec;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class GyroscopeBlockEntityTest {
    @BeforeAll static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }
    static final HolderLookup.Provider REGISTRIES=HolderLookup.Provider.create(Stream.empty());
    static GyroscopeBlock block() { return GyroscopeRegistry.GYROSCOPE.get(); }
    static GyroscopeBlockEntity gyro() {
        return new GyroscopeBlockEntity(GyroscopeRegistry.GYROSCOPE_ENTITY.get(),BlockPos.ZERO,block().defaultBlockState());
    }
    static void set(Object target,Class<?> owner,String field,Object value) throws Exception {
        var f=owner.getDeclaredField(field); f.setAccessible(true); f.set(target,value);
    }
    static void effective(GyroscopeBlockEntity gyro,float rpm) throws Exception {
        var f=GyroscopeBlockEntity.class.getDeclaredField("effectiveSpeed"); f.setAccessible(true);
        ((LerpedFloat)f.get(gyro)).startWithValue(rpm);
    }

    @Test void everyClickedFaceKeepsOriginalVerticalMountAndShaftRules() {
        var context=mock(BlockPlaceContext.class);
        assertEquals(2,block().getStateDefinition().getPossibleStates().size());
        for (var clicked:Direction.values()) {
            when(context.getClickedFace()).thenReturn(clicked);
            var state=block().getStateForPlacement(context);
            var expected=clicked==Direction.DOWN ? Direction.UP : Direction.DOWN;
            assertEquals(expected,state.getValue(GyroscopeBlock.FACING));
            assertEquals(Direction.Axis.Y,block().getRotationAxis(state));
            for (var face:Direction.values()) assertEquals(face==expected,block().hasShaftTowards(null,BlockPos.ZERO,state,face));
            // The girder cage fills the block: collision and outline are the full cube for both mounts.
            var full=new net.minecraft.world.phys.AABB(0,0,0,1,1,1);
            assertEquals(full,block().getCollisionShape(state,null,BlockPos.ZERO,CollisionContext.empty()).bounds());
            assertEquals(full,block().getShape(state,null,BlockPos.ZERO,CollisionContext.empty()).bounds());
        }
    }
    @Test void registeredBlockCreatesTheKineticSableActorAndConsumesOriginalStress() {
        var state=block().defaultBlockState();
        var be=block().newBlockEntity(BlockPos.ZERO,state);
        assertInstanceOf(GyroscopeBlockEntity.class,be); assertInstanceOf(BlockEntitySubLevelActor.class,be);
        assertTrue(GyroscopeRegistry.GYROSCOPE_ENTITY.get().isValid(state));
        assertEquals(16,gyro().calculateStressApplied());
        assertEquals(GyroscopeRegistry.GYROSCOPE_ITEM.get(),block().asItem());
    }
    @Test void effectiveRpmUsesMagnitudeAndSaturatesAtReferenceSpeed() throws Exception {
        var gyro=gyro();
        for (float rpm:new float[]{0,32,128,256,512,-32,-128,-256,-512}) {
            effective(gyro,rpm);
            assertEquals(Math.min(Math.abs(rpm)/256.0,1),gyro.currentRpmScale(),1e-9);
        }
    }
    @Test void redstoneReadsOppositeSideMaximaAndRpmRampsOnTheServerTick() throws Exception {
        var gyro=spy(gyro()); var level=mock(Level.class);
        when(level.tickRateManager()).thenReturn(mock(net.minecraft.world.TickRateManager.class));
        // Keep superclass world/network initialization outside this unit; the gyro tick itself is real.
        gyro.setLevel(level); gyro.updateSpeed=false;
        set(gyro,KineticBlockEntity.class,"effects",new KineticEffectHandler(gyro));
        doNothing().when(gyro).initialize(); doNothing().when(gyro).lazyTick(); doNothing().when(gyro).sendData();
        set(gyro,KineticBlockEntity.class,"validationCountdown",Integer.MAX_VALUE);
        when(level.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        when(level.getSignal(BlockPos.ZERO.east(),Direction.EAST)).thenReturn(7);
        when(level.getSignal(BlockPos.ZERO.west(),Direction.WEST)).thenReturn(12);
        when(level.getSignal(BlockPos.ZERO.north(),Direction.NORTH)).thenReturn(15);
        when(level.getSignal(BlockPos.ZERO.south(),Direction.SOUTH)).thenReturn(2);
        gyro.setSpeed(0); gyro.tick();
        assertEquals(12,gyro.getOwnSignalX()); assertEquals(15,gyro.getOwnSignalZ());
        verify(gyro,times(1)).sendData();
        gyro.setSpeed(256); gyro.tick();
        assertEquals(4,gyro.effectiveSpeedAt(1),1e-6); // 256 * 1/64.
        verify(gyro,times(1)).sendData(); // Unchanged signals don't resend.
        for (int i=0;i<200;i++) gyro.tick();
        assertTrue(gyro.currentRpmScale()>.95);
    }
    @Test void clientPacketsRoundTripFleetSignalsAndClampPercentages() throws Exception {
        var source=spy(gyro()); doNothing().when(source).sendData();
        source.setFleetState(140,-5,3,8);
        source.setFleetState(140,-5,3,8);
        verify(source,times(1)).sendData();
        set(source,GyroscopeBlockEntity.class,"ownSignalX",(byte)15);
        set(source,GyroscopeBlockEntity.class,"ownSignalZ",(byte)7);
        CompoundTag packet=source.writeClient(new CompoundTag(),REGISTRIES);
        var restored=gyro(); restored.readClient(packet,REGISTRIES);
        assertEquals(100,restored.getStabilizedPercent());
        assertEquals(15,restored.getOwnSignalX()); assertEquals(7,restored.getOwnSignalZ());
        assertEquals(0,packet.getByte("CapacityPercent")); assertEquals(3,packet.getDouble("InstalledUnits")); assertEquals(8,packet.getInt("GyrosNeeded"));
        var disk=source.saveWithoutMetadata(REGISTRIES);
        for (String key:List.of("StabilizedPercent","CapacityPercent","InstalledUnits","GyrosNeeded","OwnSignalX","OwnSignalZ")) assertFalse(disk.contains(key));
    }
    @Test void gogglesRetainStatusPriorityAndPerAxisStiffnessLines() throws Exception {
        var gyro=spy(gyro());
        // Vanilla kinetic-stat formatting requires a client Font; test our tooltip independently.
        doReturn(0f).when(gyro).calculateStressApplied();
        int[] stability={0,49,50,94,95,100};
        String[] status={"unstable","unstable","steady","steady","level","level"};
        effective(gyro,256);
        for(int i=0;i<stability.length;i++) {
            gyro.setFleetState(stability[i],100,1,1);
            var lines=new ArrayList<Component>(); assertTrue(gyro.addToGoggleTooltip(lines,false));
            assertTrue(lines.getFirst().toString().contains("status."+status[i]));
        }
        gyro.setFleetState(40,10,1,10);
        var lines=new ArrayList<Component>(); gyro.addToGoggleTooltip(lines,false);
        assertTrue(lines.getFirst().toString().contains("status.underpowered"));
        effective(gyro,0); lines.clear(); gyro.addToGoggleTooltip(lines,false);
        assertTrue(lines.getFirst().toString().contains("status.off"));
        set(gyro,GyroscopeBlockEntity.class,"ownSignalX",(byte)15); lines.clear(); gyro.addToGoggleTooltip(lines,false);
        assertTrue(lines.toString().contains("stiffness.x")); assertTrue(lines.toString().contains("stiffness.z"));
    }
}
