package com.radaeli.createmoregyroscopes.gyroscope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Redstone Link wiring of the Gyro Controller against a stand-in for Create's link network. */
class GyroControllerLinksTest {
    private static final HolderLookup.Provider REGISTRIES = HolderLookup.Provider.create(Stream.empty());
    private static final BlockPos POS = new BlockPos(3, 70, -2);

    /** Joins like Create's handler: a receiver is handed the power of its frequency pair as soon as it joins. */
    private static final class FakeNetwork implements GyroControllerBlockEntity.LinkNetwork {
        final List<IRedstoneLinkable> members = new ArrayList<>();
        final List<String> log = new ArrayList<>();
        final Map<Couple<Frequency>, Integer> power = new HashMap<>();

        @Override
        public void add(Level level, IRedstoneLinkable link) {
            members.add(link);
            log.add("add");
            link.setReceivedStrength(power.getOrDefault(link.getNetworkKey(), 0));
        }

        @Override
        public void remove(Level level, IRedstoneLinkable link) {
            members.remove(link);
            log.add("remove");
        }

        /** A transmitter on {@code key} changes power; every listening member of that network is told. */
        void broadcast(Couple<Frequency> key, int strength) {
            power.put(key, strength);
            for (IRedstoneLinkable member : List.copyOf(members)) {
                if (member.getNetworkKey().equals(key)) {
                    member.setReceivedStrength(strength);
                }
            }
        }
    }

    private FakeNetwork network;
    private ServerLevel level;

    @BeforeAll
    static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @BeforeEach
    void installFakeNetwork() {
        network = new FakeNetwork();
        GyroControllerBlockEntity.useLinkNetwork(network);
        level = mock(ServerLevel.class);
        when(level.isLoaded(POS)).thenReturn(true);
    }

    @AfterEach
    void restoreNetwork() {
        GyroControllerBlockEntity.useLinkNetwork(null);
    }

    private GyroControllerBlockEntity controller() {
        var controller = new GyroControllerBlockEntity(POS, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState());
        controller.setLevel(level);
        when(level.getBlockEntity(POS)).thenReturn(controller);
        return controller;
    }

    private static Couple<Frequency> key(ItemStack first, ItemStack second) {
        return Couple.create(Frequency.of(first), Frequency.of(second));
    }

    private static final ItemStack TORCH = new ItemStack(Items.REDSTONE_TORCH);
    private static final ItemStack LEVER = new ItemStack(Items.LEVER);
    private static final ItemStack REPEATER = new ItemStack(Items.REPEATER);

    @Test
    void anUnwiredControllerJoinsNothingAndKeepsItsSettings() {
        var controller = controller();
        controller.registerLinks();

        assertTrue(network.members.isEmpty());
        assertSame(controller.settings(), controller.effectiveSettings());
    }

    @Test
    void onlyLinksWithAFrequencyJoinTheNetworkUnderTheirPair() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 1, LEVER);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 3, REPEATER);

        controller.registerLinks();
        controller.registerLinks(); // joining twice must not duplicate the members

        assertEquals(2, network.members.size());
        var keys = network.members.stream().map(IRedstoneLinkable::getNetworkKey).toList();
        assertTrue(keys.contains(key(TORCH, LEVER)), "increase link listens on its two frequencies");
        assertTrue(keys.contains(key(ItemStack.EMPTY, REPEATER)), "decrease link may use a single frequency");
        for (IRedstoneLinkable member : network.members) {
            assertTrue(member.isListening());
            assertEquals(0, member.getTransmittedStrength());
            assertEquals(POS, member.getLocation());
            assertTrue(member.isAlive());
        }
    }

    @Test
    void theAppliedTargetFollowsTheLinksAndReachesTheClientWithTheBlockUpdate() {
        var controller = controller();
        controller.setTarget(4.0, 0.0);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);
        controller.links().setStep(GyroLinkChannel.TARGET_X, 2.0);
        controller.registerLinks();
        assertEquals(4.0, controller.appliedTargetXDeg(), 1e-12);

        network.broadcast(key(TORCH, ItemStack.EMPTY), 5);
        assertEquals(14.0, controller.appliedTargetXDeg(), 1e-12, "the swashplate target is the applied one");
        assertEquals(4.0, controller.settings().targetAngleXDeg(), 1e-12);

        // What the server sends to the client carries the applied target, which the client cannot derive itself.
        var update = controller.getUpdateTag(REGISTRIES);
        var client = new GyroControllerBlockEntity(POS, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState());
        client.loadAdditional(update, REGISTRIES);
        assertEquals(14.0, client.appliedTargetXDeg(), 1e-12);
        assertEquals(4.0, client.settings().targetAngleXDeg(), 1e-12);

        // Dropping the signal, or the whole link, brings the plate back to the stored target.
        network.broadcast(key(TORCH, ItemStack.EMPTY), 0);
        assertEquals(4.0, controller.appliedTargetXDeg(), 1e-12);
        network.broadcast(key(TORCH, ItemStack.EMPTY), 15);
        assertEquals(34.0, controller.appliedTargetXDeg(), 1e-12);
        controller.unregisterLinks();
        assertEquals(4.0, controller.appliedTargetXDeg(), 1e-12);
    }

    @Test
    void receivedPowerOnTheIncreaseAndDecreaseLinksSteersTheEffectiveValue() {
        var controller = controller();
        controller.setTarget(4.0, 0.0);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 2, LEVER);
        controller.links().setStep(GyroLinkChannel.TARGET_X, 2.0);
        controller.registerLinks();

        network.broadcast(key(TORCH, ItemStack.EMPTY), 5);
        assertEquals(14.0, controller.effectiveSettings().targetAngleXDeg(), 1e-12);
        assertEquals(4.0, controller.settings().targetAngleXDeg(), 1e-12, "the stored value is what the player set");

        network.broadcast(key(LEVER, ItemStack.EMPTY), 15);
        assertEquals(4.0 + (5 - 15) * 2.0, controller.effectiveSettings().targetAngleXDeg(), 1e-12);

        network.broadcast(key(TORCH, ItemStack.EMPTY), 0);
        network.broadcast(key(LEVER, ItemStack.EMPTY), 0);
        assertSame(controller.settings(), controller.effectiveSettings());
    }

    @Test
    void theApiStatusReportsWhatTheLinksCurrentlyApply() {
        var controller = controller();
        controller.setStiffnessPercent(50, 50);
        controller.setLinkFrequency(GyroLinkChannel.STIFFNESS_X, 0, TORCH);
        controller.registerLinks();
        network.broadcast(key(TORCH, ItemStack.EMPTY), 4); // default step 5 -> +20

        var status = controller.getStatus();
        assertEquals(0.70, status.stiffnessX(), 1e-12);
        assertEquals(0.50, status.stiffnessZ(), 1e-12);
    }

    @Test
    void changingAFrequencyLeavesTheOldPairBeforeJoiningTheNewOne() {
        var controller = controller();
        controller.setAuthorityLimit(50);
        controller.setLinkFrequency(GyroLinkChannel.AUTHORITY, 0, TORCH);
        controller.registerLinks();
        network.broadcast(key(TORCH, ItemStack.EMPTY), 3); // default step 5 -> +15
        assertEquals(65, controller.effectiveSettings().authorityLimitPercent());

        controller.setLinkFrequency(GyroLinkChannel.AUTHORITY, 1, LEVER);

        assertEquals(1, network.members.size());
        assertEquals(key(TORCH, LEVER), network.members.getFirst().getNetworkKey());
        assertEquals(List.of("add", "remove", "add"), network.log);
        assertEquals(50, controller.effectiveSettings().authorityLimitPercent(),
                "the signal of the old pair is dropped until the new pair reports power");
        network.broadcast(key(TORCH, LEVER), 2);
        assertEquals(60, controller.effectiveSettings().authorityLimitPercent());
    }

    @Test
    void aNewlyJoinedLinkPicksUpThePowerAlreadyOnItsNetwork() {
        var controller = controller();
        network.power.put(key(TORCH, ItemStack.EMPTY), 6);
        controller.setLinkFrequency(GyroLinkChannel.STIFFNESS_Z, 0, TORCH);
        controller.setStiffnessPercent(10, 10);

        controller.registerLinks();

        assertEquals(40, controller.effectiveSettings().stiffnessZ());
        assertEquals(10, controller.effectiveSettings().stiffnessX());
    }

    @Test
    void clearingAChannelLeavesTheNetworkAndStopsSteering() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.TARGET_Z, 0, TORCH);
        controller.registerLinks();
        network.broadcast(key(TORCH, ItemStack.EMPTY), 8);
        assertEquals(8.0, controller.effectiveSettings().targetAngleZDeg(), 1e-12);

        controller.clearLinkChannel(GyroLinkChannel.TARGET_Z);

        assertTrue(network.members.isEmpty());
        assertEquals(0.0, controller.effectiveSettings().targetAngleZDeg(), 1e-12);
        assertEquals(0, controller.links().channel(GyroLinkChannel.TARGET_Z).configuredCount());
    }

    @Test
    void removalLeavesTheNetworkAndDropsEverySignal() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.HEADING, 0, TORCH);
        controller.registerLinks();
        network.broadcast(key(TORCH, ItemStack.EMPTY), 9);
        assertFalse(controller.links().channel(GyroLinkChannel.HEADING).net() == 0);

        controller.unregisterLinks();

        assertTrue(network.members.isEmpty());
        assertEquals(0, controller.links().channel(GyroLinkChannel.HEADING).net());
        controller.registerLinks();
        assertEquals(1, network.members.size(), "a reloaded controller joins again");
    }

    @Test
    void settingTheStepNeedsNoRejoinAndIsClamped() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);
        controller.registerLinks();
        network.log.clear();

        controller.setLinkStep(GyroLinkChannel.TARGET_X, 99.0);

        assertTrue(network.log.isEmpty());
        assertEquals(GyroLinkChannel.TARGET_X.maxStep(), controller.links().channel(GyroLinkChannel.TARGET_X).step(), 1e-12);
        network.broadcast(key(TORCH, ItemStack.EMPTY), 15);
        assertEquals(45.0, controller.effectiveSettings().targetAngleXDeg(), 1e-12);
    }

    @Test
    void aDeadOrUnloadedControllerReportsItsLinksAsNotAlive() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);
        controller.registerLinks();
        IRedstoneLinkable member = network.members.getFirst();
        assertTrue(member.isAlive());

        when(level.isLoaded(POS)).thenReturn(false);
        assertFalse(member.isAlive());

        when(level.isLoaded(POS)).thenReturn(true);
        when(level.getBlockEntity(POS)).thenReturn(null);
        assertFalse(member.isAlive());
    }

    @Test
    void theClientSideNeverJoinsTheNetwork() {
        Level clientLevel = mock(Level.class);
        setClientSide(clientLevel);
        var controller = new GyroControllerBlockEntity(POS, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState());
        controller.setLevel(clientLevel);
        controller.links().setFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);

        controller.registerLinks();

        assertTrue(network.members.isEmpty());
    }

    private static void setClientSide(Level level) {
        try {
            var field = Level.class.getField("isClientSide");
            field.setAccessible(true);
            field.setBoolean(level, true);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void wiringIsSavedWithTheControllerAndRestoredOnLoad() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, TORCH);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 2, LEVER);
        controller.setLinkStep(GyroLinkChannel.TARGET_X, 2.0);
        controller.registerLinks();
        network.broadcast(key(TORCH, ItemStack.EMPTY), 5);

        CompoundTag saved = controller.saveWithFullMetadata(REGISTRIES);
        assertTrue(saved.contains("Links"));

        var restored = new GyroControllerBlockEntity(POS, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState());
        restored.loadWithComponents(saved, REGISTRIES);
        var x = restored.links().channel(GyroLinkChannel.TARGET_X);
        assertEquals(2.0, x.step(), 1e-12);
        assertEquals(2, x.configuredCount());
        assertTrue(ItemStack.isSameItemSameComponents(TORCH, x.frequency(0)));
        assertEquals(0, x.net(), "signals come back from the network, not from disk");
        assertNotNull(restored.effectiveSettings());
    }

    @Test
    void anUnwiredControllerWritesNoLinkData() {
        var controller = controller();
        assertFalse(controller.saveWithFullMetadata(REGISTRIES).contains("Links"));
    }
}
