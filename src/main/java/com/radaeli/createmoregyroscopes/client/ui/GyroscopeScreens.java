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

    public static void setControllerAdvanced(boolean advanced) {
        GyroControllerScreen.setAdvancedMode(advanced);
    }
}
