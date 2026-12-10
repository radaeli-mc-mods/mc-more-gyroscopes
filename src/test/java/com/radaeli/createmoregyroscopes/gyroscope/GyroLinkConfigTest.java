package com.radaeli.createmoregyroscopes.gyroscope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkConfig.Direction;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GyroLinkConfigTest {
    private static final HolderLookup.Provider REGISTRIES = HolderLookup.Provider.create(Stream.empty());

    @BeforeAll
    static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @Test
    void startsEmptyWithDefaultStepsAndNoSignals() {
        var config = new GyroLinkConfig();
        for (GyroLinkChannel type : GyroLinkChannel.values()) {
            var channel = config.channel(type);
            assertEquals(type.defaultStep(), channel.step(), 1e-12);
            assertEquals(0, channel.net());
            assertEquals(0, channel.configuredCount());
            for (int slot = 0; slot < GyroLinkConfig.SLOTS; slot++) {
                assertTrue(channel.frequency(slot).isEmpty());
            }
        }
        assertEquals(0, config.configuredLinkCount());
        assertFalse(config.hasActiveSignal());
        assertTrue(config.save(REGISTRIES).isEmpty(), "an unwired controller saves nothing");
    }

    @Test
    void aLinkListensOnceEitherOfItsTwoFrequencySlotsHoldsAnItem() {
        var config = new GyroLinkConfig();
        var channel = config.channel(GyroLinkChannel.TARGET_X);
        assertFalse(channel.isConfigured(Direction.INCREASE));

        config.setFrequency(GyroLinkChannel.TARGET_X, 1, new ItemStack(Items.REDSTONE_TORCH, 5));
        assertTrue(channel.isConfigured(Direction.INCREASE));
        assertFalse(channel.isConfigured(Direction.DECREASE));
        assertEquals(1, channel.frequency(1).getCount(), "stored as a single-count ghost item");

        config.setFrequency(GyroLinkChannel.TARGET_X, 3, new ItemStack(Items.LEVER));
        assertTrue(channel.isConfigured(Direction.DECREASE));
        assertEquals(2, channel.configuredCount());
        assertEquals(1, config.configuredChannelCount());
        assertEquals(2, config.configuredLinkCount());

        config.setFrequency(GyroLinkChannel.TARGET_X, 1, ItemStack.EMPTY);
        assertFalse(channel.isConfigured(Direction.INCREASE));
        assertThrows(IllegalArgumentException.class, () -> config.setFrequency(GyroLinkChannel.TARGET_X, 4, ItemStack.EMPTY));
        assertThrows(IllegalArgumentException.class, () -> config.setFrequency(GyroLinkChannel.TARGET_X, -1, ItemStack.EMPTY));
    }

    @Test
    void directionOfSlotSplitsTheFourSlotsIntoIncreaseAndDecreasePairs() {
        assertEquals(Direction.INCREASE, Direction.ofSlot(0));
        assertEquals(Direction.INCREASE, Direction.ofSlot(1));
        assertEquals(Direction.DECREASE, Direction.ofSlot(2));
        assertEquals(Direction.DECREASE, Direction.ofSlot(3));
        assertEquals(0, Direction.INCREASE.firstSlot());
        assertEquals(2, Direction.DECREASE.firstSlot());
    }

    @Test
    void effectiveSettingsAreTheStoredOnesWhileNoLinkDrivesAValue() {
        var config = new GyroLinkConfig();
        var base = new GyroProfile();
        assertSame(base, config.effective(base));

        // Equal increase and decrease cancel out.
        config.channel(GyroLinkChannel.TARGET_X).setSignal(Direction.INCREASE, 6);
        config.channel(GyroLinkChannel.TARGET_X).setSignal(Direction.DECREASE, 6);
        assertSame(base, config.effective(base));
    }

    @Test
    void increaseAndDecreaseSignalsMoveTheValueByPowerTimesStep() {
        var config = new GyroLinkConfig();
        var base = new GyroProfile();
        base.setTargetAngleXDeg(5.0);
        config.setStep(GyroLinkChannel.TARGET_X, 2.0);
        config.channel(GyroLinkChannel.TARGET_X).setSignal(Direction.INCREASE, 7);

        GyroProfile up = config.effective(base);
        assertNotSame(base, up);
        assertEquals(19.0, up.targetAngleXDeg(), 1e-12);
        assertEquals(5.0, base.targetAngleXDeg(), 1e-12, "the stored settings are never touched");

        config.channel(GyroLinkChannel.TARGET_X).setSignal(Direction.DECREASE, 10);
        assertEquals(5.0 + (7 - 10) * 2.0, config.effective(base).targetAngleXDeg(), 1e-12);
    }

    @Test
    void everyChannelDrivesOnlyItsOwnSettingAndKeepsTheRestUntouched() {
        var config = new GyroLinkConfig();
        var base = new GyroProfile();
        base.setStiffnessX(50);
        base.setStiffnessZ(50);
        base.setAuthorityLimitPercent(60);
        base.setTargetHeadingDeg(90.0);
        base.setYawMode(com.radaeli.createmoregyroscopes.api.YawMode.HOLD);
        for (GyroLinkChannel type : GyroLinkChannel.values()) {
            config.channel(type).setSignal(Direction.INCREASE, 2);
        }
        GyroProfile applied = config.effective(base);
        assertEquals(1.0 * 2, applied.targetAngleXDeg(), 1e-12);
        assertEquals(1.0 * 2, applied.targetAngleZDeg(), 1e-12);
        assertEquals(60, applied.stiffnessX());
        assertEquals(60, applied.stiffnessZ());
        assertEquals(70, applied.authorityLimitPercent());
        assertEquals(102.0, applied.targetHeadingDeg(), 1e-12);
        assertEquals(base.yawMode(), applied.yawMode());
        assertEquals(base.omega(), applied.omega(), 1e-12);
        assertEquals(base.damping(), applied.damping(), 1e-12);
    }

    @Test
    void signalsAreClampedToTheRedstoneRangeAndCanBeReset() {
        var config = new GyroLinkConfig();
        var channel = config.channel(GyroLinkChannel.STIFFNESS_X);
        channel.setSignal(Direction.INCREASE, 99);
        channel.setSignal(Direction.DECREASE, -4);
        assertEquals(15, channel.signal(Direction.INCREASE));
        assertEquals(0, channel.signal(Direction.DECREASE));
        assertTrue(config.hasActiveSignal());
        config.resetSignals();
        assertFalse(config.hasActiveSignal());
    }

    @Test
    void clearingAChannelEmptiesItsSlotsStepAndSignals() {
        var config = new GyroLinkConfig();
        config.setFrequency(GyroLinkChannel.HEADING, 0, new ItemStack(Items.COMPASS));
        config.setStep(GyroLinkChannel.HEADING, 12.0);
        config.channel(GyroLinkChannel.HEADING).setSignal(Direction.INCREASE, 9);
        config.setFrequency(GyroLinkChannel.AUTHORITY, 2, new ItemStack(Items.TORCH));

        config.clear(GyroLinkChannel.HEADING);

        var heading = config.channel(GyroLinkChannel.HEADING);
        assertEquals(0, heading.configuredCount());
        assertEquals(GyroLinkChannel.HEADING.defaultStep(), heading.step(), 1e-12);
        assertEquals(0, heading.net());
        assertEquals(1, config.channel(GyroLinkChannel.AUTHORITY).configuredCount(), "other channels are left alone");
    }

    @Test
    void wiringAndStepsSurviveNbtButSignalsDoNot() {
        var config = new GyroLinkConfig();
        config.setFrequency(GyroLinkChannel.TARGET_Z, 0, new ItemStack(Items.REDSTONE_TORCH));
        config.setFrequency(GyroLinkChannel.TARGET_Z, 1, new ItemStack(Items.LEVER));
        config.setFrequency(GyroLinkChannel.TARGET_Z, 3, new ItemStack(Items.REPEATER));
        config.setStep(GyroLinkChannel.TARGET_Z, 2.5);
        config.setStep(GyroLinkChannel.AUTHORITY, 3.0);
        config.channel(GyroLinkChannel.TARGET_Z).setSignal(Direction.INCREASE, 11);

        CompoundTag tag = config.save(REGISTRIES);
        assertFalse(tag.contains(GyroLinkChannel.TARGET_X.id()), "default channels are not written");

        var restored = new GyroLinkConfig();
        restored.setFrequency(GyroLinkChannel.TARGET_X, 0, new ItemStack(Items.TORCH)); // must be wiped by load
        restored.load(tag, REGISTRIES);

        var z = restored.channel(GyroLinkChannel.TARGET_Z);
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.REDSTONE_TORCH), z.frequency(0)));
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.LEVER), z.frequency(1)));
        assertTrue(z.frequency(2).isEmpty());
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.REPEATER), z.frequency(3)));
        assertEquals(2.5, z.step(), 1e-12);
        assertEquals(3.0, restored.channel(GyroLinkChannel.AUTHORITY).step(), 1e-12);
        assertEquals(0, z.signal(Direction.INCREASE), "signals are runtime state");
        assertEquals(0, restored.channel(GyroLinkChannel.TARGET_X).configuredCount());
    }

    @Test
    void loadingMissingOrDamagedDataFallsBackToDefaults() {
        var config = new GyroLinkConfig();
        config.setFrequency(GyroLinkChannel.TARGET_X, 0, new ItemStack(Items.LEVER));
        config.load(null, REGISTRIES);
        assertEquals(0, config.configuredLinkCount());

        CompoundTag tag = new CompoundTag();
        CompoundTag entry = new CompoundTag();
        entry.putDouble("Step", Double.NaN);
        tag.put(GyroLinkChannel.HEADING.id(), entry);
        config.load(tag, REGISTRIES);
        assertEquals(GyroLinkChannel.HEADING.defaultStep(), config.channel(GyroLinkChannel.HEADING).step(), 1e-12);
    }
}
