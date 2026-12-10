package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.createmoregyroscopes.api.YawMode;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel;
import com.radaeli.createmoregyroscopes.gyroscope.GyroProfile;
import com.radaeli.createmoregyroscopes.network.GyroControllerActionPayload;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload;
import com.radaeli.createmoregyroscopes.network.GyroLinkFrequencyPayload;
import com.radaeli.ruilib.ui.Bounds;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ship-wide Gyro Controller configuration screen with a Simple (casual presets + yaw + strength)
 * and Advanced (axis stiffness, target tilt, PID response) toggle.
 */
public final class GyroControllerScreen extends GyroHudScreen {
    private static final String KEY = "gui.create_more_gyroscopes.controller.";
    private static final int WIDTH = 256;
    private static final int REFRESH_TICKS = 10;
    /** The links page shows live signal strengths, so it asks for fresh values more often. */
    private static final int LINK_REFRESH_TICKS = 4;

    enum Tab { ATTITUDE, TUNING }

    private static boolean advancedMode = false;

    private final Consumer<GyroControllerActionPayload> sender;
    private GyroControllerScreenPayload payload;
    private Tab tab = Tab.ATTITUDE;
    private final GyroLinkPage linkPage = new GyroLinkPage(this::sendFrequency);
    private boolean linksOpen = false;
    private final Consumer<GyroLinkFrequencyPayload> frequencySender;
    private int ticks;

    public GyroControllerScreen(GyroControllerScreenPayload payload) {
        this(payload, PacketDistributor::sendToServer, PacketDistributor::sendToServer);
    }

    GyroControllerScreen(GyroControllerScreenPayload payload, Consumer<GyroControllerActionPayload> sender,
                         Consumer<GyroLinkFrequencyPayload> frequencySender) {
        super(Component.translatable("block.create_more_gyroscopes.gyro_controller"));
        this.payload = payload;
        this.sender = sender;
        this.frequencySender = frequencySender;
    }

    static boolean isAdvancedMode() {
        return advancedMode;
    }

    static void setAdvancedMode(boolean advanced) {
        advancedMode = advanced;
    }

    /** Jumps to the Redstone Links page with one channel opened (used by the client smoke test). */
    void showLinks(GyroLinkChannel channel) {
        linksOpen = true;
        linkPage.open(channel);
        resetScroll();
    }

    boolean isFor(BlockPos pos) {
        return payload.position().equals(pos);
    }

    void accept(GyroControllerScreenPayload updated) {
        this.payload = updated;
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % (linksOpen ? LINK_REFRESH_TICKS : REFRESH_TICKS) == 0) {
            send("refresh", 0, 0.0, "");
        }
    }

    private void send(String action, int intValue, double doubleValue, String stringValue) {
        sender.accept(new GyroControllerActionPayload(payload.position(), action, intValue, doubleValue, stringValue));
    }

    private void sendFrequency(GyroLinkChannel channel, int slot, ItemStack stack) {
        frequencySender.accept(new GyroLinkFrequencyPayload(payload.position(), channel.id(), slot, stack));
    }

    /** JEI keeps clear of the panel on the links page, so its items can be dragged onto the frequency slots. */
    @Override
    public Bounds jeiGuiBounds() {
        return linksOpen ? panelBounds() : super.jeiGuiBounds();
    }

    @Override
    protected GyroHudPanel build() {
        var palette = GyroHudPanel.palette();
        int accent = !payload.onSubLevel()
                ? palette.mutedText()
                : payload.active() ? palette.success() : palette.error();
        String statusKey = !payload.onSubLevel()
                ? "status.ground"
                : payload.active() ? "status.active" : "status.inactive";

        GyroHudPanel panel = new GyroHudPanel(WIDTH)
                .accent(accent)
                .rotor(payload.onSubLevel() && payload.active() && payload.capacityPercent() > 0
                        ? 0.25 + 0.75 * payload.stabilizedPercent() / 100.0 : 0.0)
                .header(tr("block.create_more_gyroscopes.gyro_controller"), tr(KEY + statusKey));

        if (payload.onSubLevel() && !payload.active()) {
            panel.highlight(tr(KEY + "duplicate_warning"), palette.error());
        }

        if (linksOpen) {
            linkPage.build(panel, payload, Screen.hasShiftDown(), this::send, () -> {
                linksOpen = false;
                resetScroll();
            });
            return panel;
        }

        panel.buttons(
                List.of(tr(KEY + "mode.simple"), tr(KEY + "mode.advanced")),
                List.of(() -> { advancedMode = false; resetScroll(); },
                        () -> { advancedMode = true; resetScroll(); }),
                advancedMode ? 1 : 0
        );

        if (!advancedMode) {
            buildSimple(panel);
        } else {
            panel.buttons(
                    List.of(tr(KEY + "tab.attitude"), tr(KEY + "tab.tuning")),
                    List.of(() -> { tab = Tab.ATTITUDE; resetScroll(); },
                            () -> { tab = Tab.TUNING; resetScroll(); }),
                    tab.ordinal()
            );
            switch (tab) {
                case ATTITUDE -> buildAttitude(panel);
                case TUNING -> buildTuning(panel);
            }
        }
        GyroLinkPage.entry(panel, payload, () -> {
            linksOpen = true;
            resetScroll();
        });
        return panel;
    }

    private void buildSimple(GyroHudPanel panel) {
        panel.section(tr(KEY + "simple.section.status"));
        if (!payload.onSubLevel()) {
            panel.note(tr(KEY + "ground_note"));
        } else {
            panel.row(tr(KEY + "stability"), payload.stabilizedPercent() + "%");
            panel.row(tr(KEY + "simple.ship_power"),
                    payload.capacityPercent() + "% (" + formatUnits(payload.installedUnits()) + " / " + payload.gyrosNeeded() + ")");
        }

        panel.section(tr(KEY + "simple.section.feel"), tr(KEY + "simple.info.feel"));
        int matched = GyroProfile.matchingPreset(payload.omega(), payload.damping(), payload.maxOmega(), payload.maxDamping());
        panel.buttons(
                List.of(tr(KEY + "simple.preset.gentle"), tr(KEY + "simple.preset.balanced"), tr(KEY + "simple.preset.firm")),
                List.of(() -> send("preset", 0, 0, "gentle"),
                        () -> send("preset", 0, 0, "balanced"),
                        () -> send("preset", 0, 0, "firm")),
                matched
        ).tooltip(tr(KEY + "simple.preset_tip"));
        if (matched < 0) {
            panel.note(tr(KEY + "simple.custom_tuning_note"));
        }

        int strengthStep = Screen.hasShiftDown() ? 25 : 10;
        panel.stepper(tr(KEY + "simple.strength"), GyroLinkPage.shownValue(payload, GyroLinkChannel.AUTHORITY, payload.authorityLimitPercent() + "%"),
                        () -> send("authority_limit", Math.max(0, payload.authorityLimitPercent() - strengthStep), 0, ""),
                        () -> send("authority_limit", Math.min(100, payload.authorityLimitPercent() + strengthStep), 0, ""))
                .tooltip(tr(KEY + "simple.strength_tip"));

        YawMode currentYaw = YawMode.parse(payload.yawMode()).orElse(YawMode.DAMP);
        panel.section(tr(KEY + "simple.section.turning"), tr(KEY + "simple.info.turning"));
        panel.choice(tr(KEY + "simple.yaw.free"), tr(KEY + "simple.yaw.free_note"),
                currentYaw == YawMode.FREE, true, () -> send("yaw_mode", 0, 0, YawMode.FREE.id()));
        panel.choice(tr(KEY + "simple.yaw.damp"), tr(KEY + "simple.yaw.damp_note"),
                currentYaw == YawMode.DAMP, true, () -> send("yaw_mode", 0, 0, YawMode.DAMP.id()));
        panel.choice(tr(KEY + "simple.yaw.hold"), tr(KEY + "simple.yaw.hold_note"),
                currentYaw == YawMode.HOLD, true, () -> send("yaw_mode", 0, 0, YawMode.HOLD.id()));

        if (currentYaw == YawMode.HOLD) {
            double headingStep = Screen.hasShiftDown() ? 15.0 : 5.0;
            panel.stepper(tr(KEY + "target_heading"), GyroLinkPage.shownValue(payload, GyroLinkChannel.HEADING, formatHeading(payload.targetHeadingDeg())),
                    () -> send("target_heading", 0, GyroProfile.wrapHeadingDeg(payload.targetHeadingDeg() - headingStep), ""),
                    () -> send("target_heading", 0, GyroProfile.wrapHeadingDeg(payload.targetHeadingDeg() + headingStep), ""));
            panel.buttons(List.of(tr(KEY + "capture_heading")),
                    List.of(() -> send("capture_heading", 0, 0, "")));
        }
    }

    private void buildAttitude(GyroHudPanel panel) {
        int stiffStep = Screen.hasShiftDown() ? 15 : 5;
        panel.section(tr(KEY + "section.stiffness"), tr(KEY + "info.stiffness"));
        panel.stepper(tr(KEY + "stiffness_x"), GyroLinkPage.shownValue(payload, GyroLinkChannel.STIFFNESS_X, payload.stiffnessX() + "%"),
                () -> send("stiffness_x", Math.max(0, payload.stiffnessX() - stiffStep), 0, ""),
                () -> send("stiffness_x", Math.min(100, payload.stiffnessX() + stiffStep), 0, ""));
        panel.stepper(tr(KEY + "stiffness_z"), GyroLinkPage.shownValue(payload, GyroLinkChannel.STIFFNESS_Z, payload.stiffnessZ() + "%"),
                () -> send("stiffness_z", Math.max(0, payload.stiffnessZ() - stiffStep), 0, ""),
                () -> send("stiffness_z", Math.min(100, payload.stiffnessZ() + stiffStep), 0, ""));

        double angleStep = Screen.hasShiftDown() ? 5.0 : 1.0;
        panel.section(tr(KEY + "section.target_angle"), tr(KEY + "info.target_angle"));
        panel.stepper(tr(KEY + "target_x"), GyroLinkPage.shownValue(payload, GyroLinkChannel.TARGET_X, formatDeg(payload.targetAngleXDeg())),
                () -> send("target_x", 0, round1(GyroProfile.clampAngle(payload.targetAngleXDeg() - angleStep)), ""),
                () -> send("target_x", 0, round1(GyroProfile.clampAngle(payload.targetAngleXDeg() + angleStep)), ""));
        panel.stepper(tr(KEY + "target_z"), GyroLinkPage.shownValue(payload, GyroLinkChannel.TARGET_Z, formatDeg(payload.targetAngleZDeg())),
                () -> send("target_z", 0, round1(GyroProfile.clampAngle(payload.targetAngleZDeg() - angleStep)), ""),
                () -> send("target_z", 0, round1(GyroProfile.clampAngle(payload.targetAngleZDeg() + angleStep)), ""));
        panel.buttons(List.of(tr(KEY + "level_target")), List.of(() -> send("level_target", 0, 0, "")));

        YawMode currentYaw = YawMode.parse(payload.yawMode()).orElse(YawMode.DAMP);
        panel.section(tr(KEY + "section.yaw"), tr(KEY + "info.yaw"));
        for (YawMode mode : YawMode.values()) {
            panel.choice(tr(KEY + "yaw." + mode.id()), "", currentYaw == mode, true,
                    () -> send("yaw_mode", 0, 0, mode.id()));
        }
        if (currentYaw == YawMode.HOLD) {
            double headingStep = Screen.hasShiftDown() ? 15.0 : 5.0;
            panel.stepper(tr(KEY + "target_heading"), GyroLinkPage.shownValue(payload, GyroLinkChannel.HEADING, formatHeading(payload.targetHeadingDeg())),
                    () -> send("target_heading", 0, GyroProfile.wrapHeadingDeg(payload.targetHeadingDeg() - headingStep), ""),
                    () -> send("target_heading", 0, GyroProfile.wrapHeadingDeg(payload.targetHeadingDeg() + headingStep), ""));
            panel.buttons(List.of(tr(KEY + "capture_heading")),
                    List.of(() -> send("capture_heading", 0, 0, "")));
        }
    }

    private void buildTuning(GyroHudPanel panel) {
        panel.section(tr(KEY + "section.telemetry"), tr(KEY + "info.telemetry"));
        if (!payload.onSubLevel()) {
            panel.note(tr(KEY + "ground_note"));
        } else {
            panel.row(tr(KEY + "stability"), payload.stabilizedPercent() + "%");
            panel.row(tr(KEY + "capacity"), payload.capacityPercent() + "%");
            panel.row(tr(KEY + "units"), formatUnits(payload.installedUnits()) + " / " + payload.gyrosNeeded());
            panel.row(tr(KEY + "current_tilt"),
                    formatDeg(payload.currentTiltXDeg()) + " / " + formatDeg(payload.currentTiltZDeg()));
            panel.row(tr(KEY + "current_heading"), formatHeading(payload.currentHeadingDeg()));
        }

        double omegaStep = Screen.hasShiftDown() ? 0.5 : 0.1;
        double dampStep = Screen.hasShiftDown() ? 0.2 : 0.05;
        int limitStep = Screen.hasShiftDown() ? 10 : 5;

        panel.section(tr(KEY + "section.response"), tr(KEY + "info.response"));
        panel.stepper(tr(KEY + "omega"), String.format(Locale.ROOT, "%.2f rad/s", payload.omega()),
                        () -> send("omega", 0, clamp(payload.omega() - omegaStep, 0.1, payload.maxOmega()), ""),
                        () -> send("omega", 0, clamp(payload.omega() + omegaStep, 0.1, payload.maxOmega()), ""))
                .tooltip(tr(KEY + "omega_tip", String.format(Locale.ROOT, "%.2f", payload.maxOmega())));
        panel.stepper(tr(KEY + "damping"), String.format(Locale.ROOT, "%.2f", payload.damping()),
                        () -> send("damping", 0, clamp(payload.damping() - dampStep, 0.1, payload.maxDamping()), ""),
                        () -> send("damping", 0, clamp(payload.damping() + dampStep, 0.1, payload.maxDamping()), ""))
                .tooltip(tr(KEY + "damping_tip", String.format(Locale.ROOT, "%.2f", payload.maxDamping())));
        panel.stepper(tr(KEY + "authority_limit"), GyroLinkPage.shownValue(payload, GyroLinkChannel.AUTHORITY, payload.authorityLimitPercent() + "%"),
                        () -> send("authority_limit", Math.max(0, payload.authorityLimitPercent() - limitStep), 0, ""),
                        () -> send("authority_limit", Math.min(100, payload.authorityLimitPercent() + limitStep), 0, ""))
                .tooltip(tr(KEY + "authority_limit_tip"));

        panel.buttons(List.of(tr(KEY + "reset_defaults")), List.of(() -> send("reset", 0, 0, "")));
    }

    private static double clamp(double value, double min, double max) {
        return Math.round(Math.clamp(value, min, Math.max(min, max)) * 100.0) / 100.0;
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static String formatDeg(double value) {
        return String.format(Locale.ROOT, "%+.1f°", value);
    }

    private static String formatHeading(double value) {
        return String.format(Locale.ROOT, "%03.0f°", GyroProfile.wrapHeadingDeg(value));
    }

    private static String formatUnits(double units) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(units);
    }
}
