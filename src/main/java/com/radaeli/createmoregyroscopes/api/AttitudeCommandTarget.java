package com.radaeli.createmoregyroscopes.api;

/** Public attitude and tuning control contract for a ship's Gyro Controller. */
public interface AttitudeCommandTarget {
    void setTarget(double angleXDeg, double angleZDeg);

    void setStiffness(double x, double z);

    void setYawMode(YawMode mode);

    void setYawMode(YawMode mode, double headingDeg);

    void setAuthorityLimit(int percent);

    void setResponse(double omega, double damping);

    GyroStatus getStatus();
}
