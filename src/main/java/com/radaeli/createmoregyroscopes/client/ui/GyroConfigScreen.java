package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.createmoregyroscopes.network.GyroConfigActionPayload;
import com.radaeli.createmoregyroscopes.network.GyroConfigScreenPayload;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Simple configuration screen for an individual gyroscope (on/off and per-axis stiffness). */
public final class GyroConfigScreen extends GyroHudScreen {
    private static final String KEY = "gui.create_more_gyroscopes.gyro.";
    private static final int WIDTH = 236;
    private static final int REFRESH_TICKS = 10;

    private final Consumer<GyroConfigActionPayload> sender;
    private GyroConfigScreenPayload payload;
    private int ticks;

    public GyroConfigScreen(GyroConfigScreenPayload payload) {
        this(payload, PacketDistributor::sendToServer);
    }

    GyroConfigScreen(GyroConfigScreenPayload payload, Consumer<GyroConfigActionPayload> sender) {
        super(Component.translatable("block.create_more_gyroscopes." + payload.variantId()));
        this.payload = payload;
        this.sender = sender;
    }

    boolean isFor(BlockPos pos) {
        return payload.position().equals(pos);
    }

    void accept(GyroConfigScreenPayload updated) {
        this.payload = updated;
    }

    @Override
    public void tick() {
        if (++ticks % REFRESH_TICKS == 0) {
            send("refresh", 0);
        }
    }

    private void send(String action, int value) {
        sender.accept(new GyroConfigActionPayload(payload.position(), action, value));
    }

    @Override
    protected GyroHudPanel build() {
        var palette = GyroHudPanel.palette();
        boolean disabled = !payload.enabled();
        boolean noPower = payload.rpmScale() <= 0.0;
        int stability = payload.stabilizedPercent();
        int accent;
        String statusText;
        if (disabled) {
            accent = palette.mutedText();
            statusText = tr(KEY + "status.disabled");
        } else if (noPower) {
            accent = palette.mutedText();
            statusText = tr("tooltip.create_more_gyroscopes.gyroscope.status.off");
        } else if (stability >= 95) {
            accent = palette.success();
            statusText = tr("tooltip.create_more_gyroscopes.gyroscope.status.level");
        } else if (payload.gyrosNeeded() > 0 && payload.installedUnits() + 1.0e-6 < payload.gyrosNeeded()) {
            accent = palette.warning();
            statusText = tr("tooltip.create_more_gyroscopes.gyroscope.status.underpowered", payload.capacityPercent());
        } else if (stability >= 50) {
            accent = palette.warning();
            statusText = tr("tooltip.create_more_gyroscopes.gyroscope.status.steady");
        } else {
            accent = palette.error();
            statusText = tr("tooltip.create_more_gyroscopes.gyroscope.status.unstable");
        }

        GyroHudPanel panel = new GyroHudPanel(WIDTH)
                .accent(accent)
                .rotor(disabled || noPower ? 0.0 : payload.rpmScale())
                .header(tr("block.create_more_gyroscopes." + payload.variantId()), statusText);

        if (payload.controlledByShipController()) {
            panel.highlight(tr(KEY + "controller_override"), palette.warning());
        }

        panel.section(tr(KEY + "section.status"), tr(KEY + "info.status"));
        panel.row(tr(KEY + "stability"), stability + "%");
        panel.row(tr(KEY + "capacity"), payload.capacityPercent() + "%");
        panel.row(tr(KEY + "power"), Math.round(payload.rpmScale() * 100.0) + "%");
        if (payload.gyrosNeeded() > 0) {
            panel.row(tr(KEY + "units"), formatUnits(payload.installedUnits()) + " / " + payload.gyrosNeeded());
        }

        panel.section(tr(KEY + "section.control"), tr(KEY + "info.control"));
        panel.choice(tr(KEY + "enabled"), tr(payload.enabled() ? KEY + "on" : KEY + "off"),
                        payload.enabled(), true, () -> send("toggle_enabled", 0))
                .tooltip(tr(KEY + "enabled_tip"));

        int step = Screen.hasShiftDown() ? 15 : 5;
        panel.stepper(tr(KEY + "stiffness_x"), payload.stiffnessX() + "%",
                        () -> send("stiffness_x", Math.max(0, payload.stiffnessX() - step)),
                        () -> send("stiffness_x", Math.min(100, payload.stiffnessX() + step)))
                .tooltip(tr(KEY + "stiffness_tip"));
        panel.stepper(tr(KEY + "stiffness_z"), payload.stiffnessZ() + "%",
                        () -> send("stiffness_z", Math.max(0, payload.stiffnessZ() - step)),
                        () -> send("stiffness_z", Math.min(100, payload.stiffnessZ() + step)))
                .tooltip(tr(KEY + "stiffness_tip"));

        if (payload.signalX() > 0 || payload.signalZ() > 0) {
            panel.note(tr(KEY + "redstone_cap", payload.signalX(), payload.signalZ()));
        }
        return panel;
    }

    private static String formatUnits(double units) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(units);
    }
}
