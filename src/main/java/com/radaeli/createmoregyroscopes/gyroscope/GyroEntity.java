package com.radaeli.createmoregyroscopes.gyroscope;

import net.minecraft.world.level.block.entity.BlockEntity;

/** Shared contract implemented by kinetic and non-kinetic gyroscope block entities for config UI and networking. */
public interface GyroEntity extends GyroParticipant {
    GyroVariant variant();

    boolean isEnabled();

    void setEnabled(boolean enabled);

    int getConfigStiffnessX();

    void setConfigStiffnessX(int stiffnessPercent);

    int getConfigStiffnessZ();

    void setConfigStiffnessZ(int stiffnessPercent);

    int getOwnSignalX();

    int getOwnSignalZ();

    int getStabilizedPercent();

    int getCapacityPercent();

    double getInstalledUnits();

    int getGyrosNeeded();

    boolean isControlledByShipController();

    default BlockEntity asBlockEntity() {
        return (BlockEntity) this;
    }
}
