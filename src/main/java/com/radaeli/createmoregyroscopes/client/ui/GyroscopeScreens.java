package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.createmoregyroscopes.network.GyroConfigScreenPayload;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload;
import net.minecraft.client.Minecraft;

/** Client-only dispatcher that opens or refreshes M2 configuration screens. */
public final class GyroscopeScreens {
    private GyroscopeScreens() {
    }

    public static void openOrUpdate(GyroConfigScreenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof GyroConfigScreen open && open.isFor(payload.position())) {
            open.accept(payload);
        } else {
            minecraft.setScreen(new GyroConfigScreen(payload));
        }
    }

    public static void openOrUpdate(GyroControllerScreenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof GyroControllerScreen open && open.isFor(payload.position())) {
            open.accept(payload);
        } else {
            minecraft.setScreen(new GyroControllerScreen(payload));
        }
    }

    /** Shows the open Gyro Controller screen's Redstone Links page on {@code channelId}; for the client smoke test. */
    public static boolean showControllerLinks(String channelId) {
        var channel = com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.parse(channelId);
        if (channel.isPresent() && Minecraft.getInstance().screen instanceof GyroControllerScreen open) {
            open.showLinks(channel.get());
            return true;
        }
        return false;
    }

    /**
     * Drags the first hotbar slot of the open inventory onto one increase frequency slot (0 or 1), with the mouse
     * events a player's drag would send; for the client smoke test. Returns whether the screen took both.
     */
    public static boolean dragHotbarToFrequencySlot(int slot) {
        if (!(Minecraft.getInstance().screen instanceof GyroHudScreen screen)) {
            return false;
        }
        for (var widget : screen.panelWidgets()) {
            if (widget.component() instanceof com.radaeli.ruilib.ui.InventoryGrid grid) {
                var b = grid.bounds();
                double x = b.x() + grid.slotSize() / 2.0, y = b.y() + b.height() - grid.slotSize() / 2.0;
                var target = frequencySlot(screen, slot);
                return target != null && screen.mouseClicked(x, y, 0)
                        && screen.mouseReleased(target.centerX(), target.centerY(), 0);
            }
        }
        return false;
    }

    /** Right-clicks one increase frequency slot, which empties it; for the client smoke test. */
    public static boolean rightClickFrequencySlot(int slot) {
        if (!(Minecraft.getInstance().screen instanceof GyroHudScreen screen)) {
            return false;
        }
        var target = frequencySlot(screen, slot);
        if (target == null) {
            return false;
        }
        boolean pressed = screen.mouseClicked(target.centerX(), target.centerY(), 1);
        return screen.mouseReleased(target.centerX(), target.centerY(), 1) && pressed;
    }

    private static com.radaeli.ruilib.ui.Bounds frequencySlot(GyroHudScreen screen, int slot) {
        for (var widget : screen.panelWidgets()) {
            if (widget.component() instanceof com.radaeli.ruilib.compat.create.RedstoneLinkFrequencySlots pair) {
                return pair.quickFillSlots().get(slot).bounds();
            }
        }
        return null;
    }

    public static void setControllerAdvanced(boolean advanced) {
        GyroControllerScreen.setAdvancedMode(advanced);
    }
}
