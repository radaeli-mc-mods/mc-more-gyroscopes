package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkConfig;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload.LinkView;
import com.radaeli.ruilib.ui.InventoryGrid;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The Redstone Links page of the Gyro Controller screen: one radio row per analog channel and, for the opened one,
 * its increase and decrease frequency slots, the step and a live preview of what that step makes reachable. The
 * page sits behind a single key on the main page so a long channel list never crowds the first view.
 */
final class GyroLinkPage {
    private static final String KEY = "gui.create_more_gyroscopes.controller.links.";

    /** Sends one action to the server: name, int, double, string, like {@code GyroControllerActionPayload}. */
    @FunctionalInterface
    interface Sender {
        void send(String action, int intValue, double doubleValue, String stringValue);
    }

    private GyroLinkChannel openChannel;
    private GyroLinkChannel pickChannel;
    private int pickSlot = -1;
    private InventoryGrid picker;
    /** The sender of the frame being built; the picker callback fires between frames and uses the latest one. */
    private Sender sender = (action, intValue, doubleValue, stringValue) -> { };

    void reset() {
        openChannel = null;
        closePicker();
    }

    /** Opens a channel's section, and optionally its slot picker ({@code pickSlot} 0..3, or -1 for none). */
    void open(GyroLinkChannel channel, int pickSlot) {
        openChannel = channel;
        closePicker();
        if (pickSlot >= 0 && pickSlot < GyroLinkConfig.SLOTS) {
            togglePicker(channel, pickSlot);
        }
    }

    boolean isPicking() {
        return picker != null;
    }

    private void closePicker() {
        pickChannel = null;
        pickSlot = -1;
        picker = null;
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
        this.sender = sender;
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
            panel.choice(tr(KEY + "channel." + channel.id()), channelNote(channel, view), open, true, () -> {
                openChannel = open ? null : channel;
                closePicker();
            });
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
        List<ItemStack> frequencies = view.frequencies();
        panel.linkSlots(tr(KEY + "increase"), frequencies.get(0), frequencies.get(1), view.increase(),
                selectedIn(channel, 0), tr(KEY + "slot_hint"), () -> togglePicker(channel, 0), () -> togglePicker(channel, 1));
        panel.linkSlots(tr(KEY + "decrease"), frequencies.get(2), frequencies.get(3), view.decrease(),
                selectedIn(channel, 2), tr(KEY + "slot_hint"), () -> togglePicker(channel, 2), () -> togglePicker(channel, 3));

        if (pickChannel == channel && picker != null) {
            buildPicker(panel, channel, sender);
        }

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
        panel.buttons(List.of(tr(KEY + "clear")), List.of(() -> {
            closePicker();
            sender.send("link_clear", 0, 0, channel.id());
        }));
    }

    /** Which slot of the pair starting at {@code firstSlot} is being picked: 0, 1, or -1 for neither. */
    private int selectedIn(GyroLinkChannel channel, int firstSlot) {
        if (pickChannel != channel || picker == null) {
            return -1;
        }
        int offset = pickSlot - firstSlot;
        return offset == 0 || offset == 1 ? offset : -1;
    }

    private void togglePicker(GyroLinkChannel channel, int slot) {
        if (picker != null && pickChannel == channel && pickSlot == slot) {
            closePicker();
            return;
        }
        pickChannel = channel;
        pickSlot = slot;
        // PICKER mode only works inside R-Ui's own UiScreen (it reads the vanilla container slots); this screen
        // forwards the mouse to the grid itself, so the grid has to report raw interactions (CUSTOM mode).
        picker = InventoryGrid.playerInventory()
                .setInteractionMode(InventoryGrid.InteractionMode.CUSTOM)
                .setOnInteraction(event -> {
                    if (event.action() == InventoryGrid.Action.RELEASE && event.slotIndex() >= 0) {
                        pick(inventoryIndex(event.slotIndex()), event.stack());
                    }
                });
    }

    /**
     * The player inventory grid lists the 27 main slots first and the hotbar last, while the server reads
     * {@code Inventory} indices (hotbar 0..8, main 9..35). Converts the grid's display index to the latter.
     */
    static int inventoryIndex(int displayIndex) {
        return displayIndex < 27 ? displayIndex + 9 : displayIndex - 27;
    }

    private void pick(int inventoryIndex, ItemStack stack) {
        if (pickChannel == null || stack == null || stack.isEmpty()) {
            return;
        }
        sender.send("link_slot", inventoryIndex, 0, pickChannel.id() + ":" + pickSlot);
        closePicker();
    }

    private void buildPicker(GyroHudPanel panel, GyroLinkChannel channel, Sender sender) {
        int slot = pickSlot;
        panel.section(tr(KEY + "section.pick", tr(KEY + (GyroLinkConfig.Direction.ofSlot(slot)
                == GyroLinkConfig.Direction.INCREASE ? "increase" : "decrease")).toLowerCase(java.util.Locale.ROOT)),
                tr(KEY + "info.pick"));
        panel.inventory(picker);
        panel.buttons(List.of(tr(KEY + "pick_empty"), tr(KEY + "pick_cancel")), List.of(() -> {
            sender.send("link_slot", -1, 0, channel.id() + ":" + slot);
            closePicker();
        }, this::closePicker));
    }
}
