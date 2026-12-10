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
    public static boolean showControllerLinks(String channelId, int pickSlot) {
        var channel = com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.parse(channelId);
        if (channel.isPresent() && Minecraft.getInstance().screen instanceof GyroControllerScreen open) {
            open.showLinks(channel.get(), pickSlot);
            return true;
        }
        return false;
    }

    /**
     * Presses and releases the mouse over the first hotbar slot of the open picker grid, exactly where a player's
     * click would land; for the client smoke test. Returns whether the grid took the click.
     */
    public static boolean clickControllerPickerHotbarSlot() {
        if (!(Minecraft.getInstance().screen instanceof GyroHudScreen screen)) {
            return false;
        }
        for (var widget : screen.panelWidgets()) {
            if (widget.component() instanceof com.radaeli.ruilib.ui.InventoryGrid grid) {
                var b = grid.bounds();
                double x = b.x() + grid.slotSize() / 2.0, y = b.y() + b.height() - grid.slotSize() / 2.0;
                boolean pressed = screen.mouseClicked(x, y, 0);
                return screen.mouseReleased(x, y, 0) && pressed;
            }
        }
        return false;
    }

    public static void setControllerAdvanced(boolean advanced) {
        GyroControllerScreen.setAdvancedMode(advanced);
    }
}
