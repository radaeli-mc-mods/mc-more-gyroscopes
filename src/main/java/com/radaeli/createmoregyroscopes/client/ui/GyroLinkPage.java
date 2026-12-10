package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkConfig;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload.LinkView;
import com.radaeli.ruilib.compat.create.RedstoneLinkFrequencySlots;
import com.radaeli.ruilib.ui.InventoryGrid;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The Redstone Links page of the Gyro Controller screen: one radio row per analog channel and, for the opened one,
 * its increase and decrease frequency slots (R-Ui Lib's {@link RedstoneLinkFrequencySlots}), the player inventory
 * that fills them, the step and a live preview of what that step makes reachable. The page sits behind a single key
 * on the main page so a long channel list never crowds the first view.
 */
final class GyroLinkPage {
    private static final String KEY = "gui.create_more_gyroscopes.controller.links.";

    /** Sends one action to the server: name, int, double, string, like {@code GyroControllerActionPayload}. */
    @FunctionalInterface
    interface Sender {
        void send(String action, int intValue, double doubleValue, String stringValue);
    }

    /** Sends one frequency choice to the server: channel, slot 0..3 and the ghost item (empty to clear). */
    @FunctionalInterface
    interface FrequencySender {
        void send(GyroLinkChannel channel, int slot, ItemStack stack);
    }

    private final FrequencySender frequencySender;
    private GyroLinkChannel openChannel;
    /** The increase and decrease pairs of {@link #pairChannel}; kept between frames so the components keep state. */
    private final List<Pair> pairs = new ArrayList<>(2);
    private GyroLinkChannel pairChannel;
    private InventoryGrid inventory;

    GyroLinkPage(FrequencySender frequencySender) {
        this.frequencySender = frequencySender;
    }

    void reset() {
        open(null);
    }

    /** Opens a channel's section, or closes the open one when {@code channel} is null. */
    void open(GyroLinkChannel channel) {
        openChannel = channel;
        if (channel != pairChannel) {
            // A discarded slot may still hold the keyboard focus, so it must stop reacting to Delete.
            pairs.forEach(pair -> pair.slots.setEnabled(false));
            pairs.clear();
            pairChannel = null;
        }
    }

    /**
     * One direction's slot pair. It reports the player's changes and takes the server's values only when those
     * change, so a refresh that left before a choice was applied does not undo it on screen.
     */
    static final class Pair {
        final RedstoneLinkFrequencySlots slots = new RedstoneLinkFrequencySlots();
        private final int firstSlot;
        private final ItemStack[] shown = {ItemStack.EMPTY, ItemStack.EMPTY};
        private final ItemStack[] server = {ItemStack.EMPTY, ItemStack.EMPTY};
        private boolean syncing;

        Pair(GyroLinkChannel channel, int firstSlot, FrequencySender sender) {
            this.firstSlot = firstSlot;
            slots.setOnFrequencyChanged((first, second) -> {
                if (syncing) {
                    return;
                }
                ItemStack[] now = {first, second};
                for (int index = 0; index < 2; index++) {
                    if (!ItemStack.matches(shown[index], now[index])) {
                        shown[index] = now[index];
                        sender.send(channel, firstSlot + index, now[index]);
                    }
                }
            });
        }

        void sync(List<ItemStack> frequencies) {
            ItemStack first = frequencies.get(firstSlot);
            ItemStack second = frequencies.get(firstSlot + 1);
            if (ItemStack.matches(server[0], first) && ItemStack.matches(server[1], second)) {
                return;
            }
            server[0] = shown[0] = first.copy();
            server[1] = shown[1] = second.copy();
            syncing = true;
            try {
                slots.setFrequency(first, second);
            } finally {
                syncing = false;
            }
        }
    }

    // --- Pure helpers (tested without a game window) ---

    static Optional<LinkView> view(List<LinkView> views, GyroLinkChannel channel) {
        for (LinkView view : views) {
            if (view.channel().equals(channel.id())) {
                return Optional.of(view);
            }
        }
        return Optional.empty();
    }

    /** How many of the twelve links (an increase and a decrease per channel) have at least one frequency item. */
    static int linkedCount(List<LinkView> views) {
        int count = 0;
        for (LinkView view : views) {
            List<ItemStack> frequencies = view.frequencies();
            for (int direction = 0; direction < 2; direction++) {
                int first = direction * 2;
                if (frequencies.size() > first + 1
                        && (!frequencies.get(first).isEmpty() || !frequencies.get(first + 1).isEmpty())) {
                    count++;
                }
            }
        }
        return count;
    }

    static int totalLinks() {
        return GyroLinkChannel.values().length * 2;
    }

    /** The stored (base) value of a channel as the screen payload carries it. */
    static double baseValue(GyroControllerScreenPayload payload, GyroLinkChannel channel) {
        return switch (channel) {
            case TARGET_X -> payload.targetAngleXDeg();
            case TARGET_Z -> payload.targetAngleZDeg();
            case STIFFNESS_X -> payload.stiffnessX();
            case STIFFNESS_Z -> payload.stiffnessZ();
            case HEADING -> payload.targetHeadingDeg();
            case AUTHORITY -> payload.authorityLimitPercent();
        };
    }

    /**
     * What a main-page stepper shows for a channel: the stored value, and when Redstone Links are pushing it off that
     * value, an arrow and the value the controller actually applies. The stepper keeps editing the stored value.
     */
    static String shownValue(GyroControllerScreenPayload payload, GyroLinkChannel channel, String stored) {
        Optional<LinkView> view = view(payload.links(), channel);
        if (view.isPresent() && Math.abs(view.get().effective() - baseValue(payload, channel)) > 1.0e-6) {
            return stored + " → " + channel.formatValue(view.get().effective());
        }
        return stored;
    }

    /** The step after pressing the stepper: one grid increment (two with Shift), kept inside the channel's bounds. */
    static double nextStep(GyroLinkChannel channel, double step, int direction, boolean shift) {
        double change = channel.stepIncrement() * (shift ? 2 : 1) * Integer.signum(direction);
        return channel.clampStep(step + change);
    }

    /** The "range preview": the swing a full signal makes and the values that reaches from {@code base}. */
    static String previewSwing(GyroLinkChannel channel, double step) {
        return channel.formatSwing(step);
    }

    static String previewReach(GyroLinkChannel channel, double base, double step) {
        return channel.formatReach(base, step);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    // --- Panel ---

    /** The entry section on the main page: a summary and the key that opens this page. */
    static void entry(GyroHudPanel panel, GyroControllerScreenPayload payload, Runnable open) {
        int linked = linkedCount(payload.links());
        panel.section(tr(KEY + "section.entry"), tr(KEY + "info.entry"));
        panel.row(tr(KEY + "summary"), linked == 0 ? tr(KEY + "none") : tr(KEY + "linked", linked, totalLinks()));
        panel.buttons(List.of(tr(KEY + "open")), List.of(open));
    }

    void build(GyroHudPanel panel, GyroControllerScreenPayload payload, boolean shift, Sender sender, Runnable back) {
        panel.buttons(List.of(tr(KEY + "back")), List.of(() -> {
            reset();
            back.run();
        }));
        panel.section(tr(KEY + "section.channels"), tr(KEY + "info.channels"));
        for (GyroLinkChannel channel : GyroLinkChannel.values()) {
            Optional<LinkView> found = view(payload.links(), channel);
            if (found.isEmpty()) {
                continue;
            }
            LinkView view = found.get();
            boolean open = channel == openChannel;
            panel.choice(tr(KEY + "channel." + channel.id()), channelNote(channel, view), open, true,
                    () -> open(open ? null : channel));
            if (open) {
                buildChannel(panel, payload, channel, view, shift, sender);
            }
        }
    }

    private static String channelNote(GyroLinkChannel channel, LinkView view) {
        int linked = linkedCount(List.of(view));
        return linked == 0
                ? tr(KEY + "channel_idle")
                : tr(KEY + "channel_note", channel.formatStep(view.step()), linked);
    }

    private void buildChannel(GyroHudPanel panel, GyroControllerScreenPayload payload, GyroLinkChannel channel,
                              LinkView view, boolean shift, Sender sender) {
        if (pairChannel != channel) {
            pairChannel = channel;
            pairs.add(new Pair(channel, 0, frequencySender));
            pairs.add(new Pair(channel, 2, frequencySender));
        }
        pairs.forEach(pair -> pair.sync(view.frequencies()));
        panel.linkSlots(tr(KEY + "increase"), pairs.get(0).slots, view.increase(), tr(KEY + "slot_hint"));
        panel.linkSlots(tr(KEY + "decrease"), pairs.get(1).slots, view.decrease(), tr(KEY + "slot_hint"));
        panel.section(tr(KEY + "section.inventory"), tr(KEY + "info.inventory"));
        if (inventory == null) {
            inventory = InventoryGrid.playerInventory();
        }
        panel.inventory(inventory);

        double step = view.step();
        double base = baseValue(payload, channel);
        panel.stepper(tr(KEY + "step"), channel.formatStep(step),
                        () -> sender.send("link_step", 0, nextStep(channel, step, -1, shift), channel.id()),
                        () -> sender.send("link_step", 0, nextStep(channel, step, 1, shift), channel.id()))
                .tooltip(tr(KEY + "step_tip", GyroLinkChannel.MAX_SIGNAL));
        panel.row(tr(KEY + "swing"), previewSwing(channel, step));
        panel.row(tr(KEY + "reach"), previewReach(channel, base, step));
        int net = view.increase() - view.decrease();
        panel.row(tr(KEY + "output"), channel.formatValue(view.effective()),
                net != 0 ? GyroTheme.BRASS_BRIGHT : GyroHudPanel.palette().text(), null);
        panel.buttons(List.of(tr(KEY + "clear")), List.of(() -> sender.send("link_clear", 0, 0, channel.id())));
    }
}
