package com.radaeli.createmoregyroscopes.api;

/** Snapshot of the fleet and controller configuration exposed to integrations and screens. */
public record GyroStatus(
        boolean controllerActive,
        int stabilizedPercent,
        int capacityPercent,
        double installedUnits,
        int gyrosNeeded,
        double currentTiltXDeg,
        double currentTiltZDeg,
        double currentHeadingDeg,
        double targetAngleXDeg,
        double targetAngleZDeg,
        double stiffnessX,
        double stiffnessZ,
        YawMode yawMode,
        double targetHeadingDeg,
        double omega,
        double damping,
        int authorityLimitPercent
) {
}
