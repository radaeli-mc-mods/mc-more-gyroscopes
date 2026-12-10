package com.radaeli.createmoregyroscopes.gyroscope;

import java.util.Locale;
import java.util.Optional;

/**
 * An analog controller setting that Redstone Links can drive. Each channel listens to an <i>increase</i> and a
 * <i>decrease</i> link; the redstone power (0..15) of each is multiplied by the channel's {@code step} and the
 * difference is added to the configured value: {@code value = base + (increase - decrease) * step}.
 */
public enum GyroLinkChannel {
    TARGET_X("target_x", Unit.DEGREES, 0.5, 3.0, 0.5, 1.0),
    TARGET_Z("target_z", Unit.DEGREES, 0.5, 3.0, 0.5, 1.0),
    STIFFNESS_X("stiffness_x", Unit.PERCENT, 1.0, 7.0, 1.0, 5.0),
    STIFFNESS_Z("stiffness_z", Unit.PERCENT, 1.0, 7.0, 1.0, 5.0),
    HEADING("heading", Unit.COMPASS, 1.0, 24.0, 1.0, 6.0),
    AUTHORITY("authority_limit", Unit.PERCENT, 1.0, 7.0, 1.0, 5.0);

    /** Strongest redstone signal a link can carry. */
    public static final int MAX_SIGNAL = 15;

    /** How a channel's value is shown and bounded. */
    public enum Unit {
        /** Signed tilt in degrees, bounded by the controller's target-angle limits. */
        DEGREES("°"),
        /** Whole percent, bounded 0..100. */
        PERCENT("%"),
        /** Compass heading in degrees, wrapping at 360. */
        COMPASS("°");

        private final String suffix;

        Unit(String suffix) {
            this.suffix = suffix;
        }

        public String suffix() {
            return suffix;
        }
    }

    private final String id;
    private final Unit unit;
    private final double minStep;
    private final double maxStep;
    private final double stepIncrement;
    private final double defaultStep;

    GyroLinkChannel(String id, Unit unit, double minStep, double maxStep, double stepIncrement, double defaultStep) {
        this.id = id;
        this.unit = unit;
        this.minStep = minStep;
        this.maxStep = maxStep;
        this.stepIncrement = stepIncrement;
        this.defaultStep = defaultStep;
    }

    public String id() {
        return id;
    }

    public Unit unit() {
        return unit;
    }

    public double minStep() {
        return minStep;
    }

    public double maxStep() {
        return maxStep;
    }

    public double stepIncrement() {
        return stepIncrement;
    }

    public double defaultStep() {
        return defaultStep;
    }

    public static Optional<GyroLinkChannel> parse(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String wanted = id.trim().toLowerCase(Locale.ROOT);
        for (GyroLinkChannel channel : values()) {
            if (channel.id.equals(wanted)) {
                return Optional.of(channel);
            }
        }
        return Optional.empty();
    }

    /** Snaps a requested step onto this channel's grid and bounds; non-finite values fall back to the default. */
    public double clampStep(double step) {
        if (!Double.isFinite(step)) {
            return defaultStep;
        }
        double snapped = Math.round(step / stepIncrement) * stepIncrement;
        return Math.clamp(snapped, minStep, maxStep);
    }

    /** Largest change one link direction can make: full signal times the step. */
    public double maxSwing(double step) {
        return MAX_SIGNAL * clampStep(step);
    }

    /** The configured (base) value of this channel in {@code profile}. */
    public double read(GyroProfile profile) {
        return switch (this) {
            case TARGET_X -> profile.targetAngleXDeg();
            case TARGET_Z -> profile.targetAngleZDeg();
            case STIFFNESS_X -> profile.stiffnessX();
            case STIFFNESS_Z -> profile.stiffnessZ();
            case HEADING -> profile.targetHeadingDeg();
            case AUTHORITY -> profile.authorityLimitPercent();
        };
    }

    /** Writes an already resolved value into {@code profile} through its clamping setters. */
    public void write(GyroProfile profile, double value) {
        switch (this) {
            case TARGET_X -> profile.setTargetAngleXDeg(value);
            case TARGET_Z -> profile.setTargetAngleZDeg(value);
            case STIFFNESS_X -> profile.setStiffnessX((int) Math.round(value));
            case STIFFNESS_Z -> profile.setStiffnessZ((int) Math.round(value));
            case HEADING -> profile.setTargetHeadingDeg(value);
            case AUTHORITY -> profile.setAuthorityLimitPercent((int) Math.round(value));
        }
    }

    /** {@code base + net * step}, bounded (or wrapped, for headings) like the setting itself. */
    public double resolve(double base, int net, double step) {
        double raw = base + net * clampStep(step);
        return switch (unit) {
            case DEGREES -> GyroProfile.clampAngle(raw);
            case PERCENT -> Math.clamp(Double.isFinite(raw) ? raw : 0.0, 0.0, 100.0);
            case COMPASS -> GyroProfile.wrapHeadingDeg(raw);
        };
    }

    /** True when the swing reaches the whole range of a heading, so the preview should read "full circle". */
    public boolean isFullCircle(double step) {
        return unit == Unit.COMPASS && 2 * maxSwing(step) >= 360.0;
    }

    // --- Preview text (locale independent) ---

    public String formatValue(double value) {
        return switch (unit) {
            case DEGREES -> String.format(Locale.ROOT, "%+.1f%s", value, unit.suffix);
            case PERCENT -> String.format(Locale.ROOT, "%d%s", Math.round(value), unit.suffix);
            case COMPASS -> String.format(Locale.ROOT, "%03.0f%s", GyroProfile.wrapHeadingDeg(value), unit.suffix);
        };
    }

    /** The step as shown on the stepper, e.g. {@code 2.0°} or {@code 5%}. */
    public String formatStep(double step) {
        double clamped = clampStep(step);
        return unit == Unit.PERCENT
                ? String.format(Locale.ROOT, "%d%s", Math.round(clamped), unit.suffix)
                : String.format(Locale.ROOT, "%.1f%s", clamped, unit.suffix);
    }

    /** The swing preview, e.g. {@code ±30.0°} for a 2.0° step. */
    public String formatSwing(double step) {
        double swing = maxSwing(step);
        return unit == Unit.PERCENT
                ? String.format(Locale.ROOT, "±%d%s", Math.round(swing), unit.suffix)
                : String.format(Locale.ROOT, "±%.1f%s", swing, unit.suffix);
    }

    /**
     * The values the channel can actually reach from {@code base} with the swing above, after the setting's own
     * bounds, e.g. {@code -30.0° … +30.0°} or {@code 0% … 100%}.
     */
    public String formatReach(double base, double step) {
        if (isFullCircle(step)) {
            return "0" + unit.suffix + " … 360" + unit.suffix;
        }
        double low = resolve(base, -MAX_SIGNAL, step);
        double high = resolve(base, MAX_SIGNAL, step);
        return formatValue(low) + " … " + formatValue(high);
    }
}
