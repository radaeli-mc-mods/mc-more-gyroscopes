package com.radaeli.createmoregyroscopes.api;

import java.util.Locale;
import java.util.Optional;

/** Yaw stabilization behavior used when a {@code gyro_controller} governs the ship. */
public enum YawMode {
    FREE("free"),
    DAMP("damp"),
    HOLD("hold");

    private final String id;

    YawMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<YawMode> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (YawMode mode : values()) {
            if (mode.id.equals(normalized)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
