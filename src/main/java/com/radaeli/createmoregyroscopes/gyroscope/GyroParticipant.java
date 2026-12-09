package com.radaeli.createmoregyroscopes.gyroscope;

/** Anything on a sublevel that feeds the shared {@link GyroscopeController}. */
public interface GyroParticipant {
    /** Fraction of full power currently available, from 0 to 1. */
    double powerScale();

    /** Size of this gyroscope in standard-gyroscope units. */
    double authorityMultiplier();

    /** Correction strength on the grid X axis, from 0 (released) to 1 (full). */
    double stiffnessX();

    /** Correction strength on the grid Z axis, from 0 (released) to 1 (full). */
    double stiffnessZ();

    /** Whether this gyroscope is disabled by its own per-block configuration. */
    default boolean isDisabled() {
        return false;
    }

    /** Whether a ship-wide Gyro Controller is currently overriding individual gyroscope stiffness. */
    default void setControlledByShipController(boolean controlled) {
    }

    void setFleetState(int stabilizedPercent, int capacityPercent, double installedUnits, int gyrosNeeded);
}
