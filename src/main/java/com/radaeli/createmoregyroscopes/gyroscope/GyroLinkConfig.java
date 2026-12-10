package com.radaeli.createmoregyroscopes.gyroscope;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * The Redstone Link wiring of one Gyro Controller: for every {@link GyroLinkChannel}, an increase link and a
 * decrease link (each a pair of frequency items, as on a Create Redstone Link) and the step that one point of
 * redstone power is worth. Also holds the latest received signals, which are runtime-only.
 */
public final class GyroLinkConfig {
    /** Frequency slots per channel: two for the increase link, then two for the decrease link. */
    public static final int SLOTS = 4;

    public enum Direction {
        INCREASE(0),
        DECREASE(2);

        private final int firstSlot;

        Direction(int firstSlot) {
            this.firstSlot = firstSlot;
        }

        public int firstSlot() {
            return firstSlot;
        }

        public static Direction ofSlot(int slot) {
            return slot < DECREASE.firstSlot ? INCREASE : DECREASE;
        }
    }

    /** One channel's wiring and live signals. */
    public static final class Channel {
        private final GyroLinkChannel type;
        private final ItemStack[] frequencies = new ItemStack[SLOTS];
        private double step;
        private volatile int increase;
        private volatile int decrease;

        private Channel(GyroLinkChannel type) {
            this.type = type;
            this.step = type.defaultStep();
            Arrays.fill(frequencies, ItemStack.EMPTY);
        }

        public GyroLinkChannel type() {
            return type;
        }

        public ItemStack frequency(int slot) {
            return frequencies[slot];
        }

        public double step() {
            return step;
        }

        /** Strength last received by the link in {@code direction}, 0..15. */
        public int signal(Direction direction) {
            return direction == Direction.INCREASE ? increase : decrease;
        }

        /** Signed redstone difference that moves the value: increase minus decrease. */
        public int net() {
            return increase - decrease;
        }

        /** A link listens only once at least one of its two frequency slots holds an item. */
        public boolean isConfigured(Direction direction) {
            int first = direction.firstSlot();
            return !frequencies[first].isEmpty() || !frequencies[first + 1].isEmpty();
        }

        public int configuredCount() {
            return (isConfigured(Direction.INCREASE) ? 1 : 0) + (isConfigured(Direction.DECREASE) ? 1 : 0);
        }

        /** The value this channel produces from {@code base} with the current signals. */
        public double resolve(double base) {
            return type.resolve(base, net(), step);
        }

        void setSignal(Direction direction, int strength) {
            int clamped = Math.clamp(strength, 0, GyroLinkChannel.MAX_SIGNAL);
            if (direction == Direction.INCREASE) {
                increase = clamped;
            } else {
                decrease = clamped;
            }
        }

        private boolean isDefault() {
            if (step != type.defaultStep()) {
                return false;
            }
            for (ItemStack stack : frequencies) {
                if (!stack.isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }

    private final Map<GyroLinkChannel, Channel> channels = new EnumMap<>(GyroLinkChannel.class);

    public GyroLinkConfig() {
        for (GyroLinkChannel type : GyroLinkChannel.values()) {
            channels.put(type, new Channel(type));
        }
    }

    public Channel channel(GyroLinkChannel type) {
        return channels.get(type);
    }

    /** Sets one frequency slot; the item is stored as a single-count copy, like a Redstone Link ghost slot. */
    public void setFrequency(GyroLinkChannel type, int slot, ItemStack stack) {
        checkSlot(slot);
        channel(type).frequencies[slot] = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    public void setStep(GyroLinkChannel type, double step) {
        channel(type).step = type.clampStep(step);
    }

    /** Empties all four slots of a channel and restores its default step. */
    public void clear(GyroLinkChannel type) {
        Channel channel = channel(type);
        Arrays.fill(channel.frequencies, ItemStack.EMPTY);
        channel.step = type.defaultStep();
        channel.setSignal(Direction.INCREASE, 0);
        channel.setSignal(Direction.DECREASE, 0);
    }

    public int configuredLinkCount() {
        int count = 0;
        for (Channel channel : channels.values()) {
            count += channel.configuredCount();
        }
        return count;
    }

    public int configuredChannelCount() {
        int count = 0;
        for (Channel channel : channels.values()) {
            if (channel.configuredCount() > 0) {
                count++;
            }
        }
        return count;
    }

    public boolean hasActiveSignal() {
        for (Channel channel : channels.values()) {
            if (channel.net() != 0) {
                return true;
            }
        }
        return false;
    }

    public void resetSignals() {
        for (Channel channel : channels.values()) {
            channel.setSignal(Direction.INCREASE, 0);
            channel.setSignal(Direction.DECREASE, 0);
        }
    }

    /**
     * The settings the flight controller should use: {@code base} itself while no link is pushing a value (so the
     * unwired controller stays bit-for-bit what it was), otherwise a copy with every driven channel resolved.
     */
    public GyroProfile effective(GyroProfile base) {
        GyroProfile result = null;
        for (Channel channel : channels.values()) {
            if (channel.net() == 0) {
                continue;
            }
            if (result == null) {
                result = base.copy();
            }
            channel.type.write(result, channel.resolve(channel.type.read(base)));
        }
        return result == null ? base : result;
    }

    private static void checkSlot(int slot) {
        if (slot < 0 || slot >= SLOTS) {
            throw new IllegalArgumentException("Link frequency slot out of range: " + slot);
        }
    }

    // --- Persistence ---

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        for (Channel channel : channels.values()) {
            if (channel.isDefault()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putDouble("Step", channel.step);
            ListTag slots = new ListTag();
            for (ItemStack stack : channel.frequencies) {
                slots.add(stack.saveOptional(registries));
            }
            entry.put("Frequencies", slots);
            tag.put(channel.type.id(), entry);
        }
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        for (GyroLinkChannel type : GyroLinkChannel.values()) {
            clear(type);
        }
        if (tag == null) {
            return;
        }
        for (GyroLinkChannel type : GyroLinkChannel.values()) {
            if (!tag.contains(type.id(), Tag.TAG_COMPOUND)) {
                continue;
            }
            CompoundTag entry = tag.getCompound(type.id());
            if (entry.contains("Step")) {
                setStep(type, entry.getDouble("Step"));
            }
            ListTag slots = entry.getList("Frequencies", Tag.TAG_COMPOUND);
            for (int slot = 0; slot < Math.min(SLOTS, slots.size()); slot++) {
                setFrequency(type, slot, ItemStack.parseOptional(registries, slots.getCompound(slot)));
            }
        }
    }
}
