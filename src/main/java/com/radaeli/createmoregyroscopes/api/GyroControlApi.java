package com.radaeli.createmoregyroscopes.api;

import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeController;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Entry point for external integrations (ComputerCraft, Fly by Instruments, addons) to locate and command a Gyro Controller. */
public final class GyroControlApi {
    private GyroControlApi() {
    }

    public static Optional<AttitudeCommandTarget> findTarget(Level level, BlockPos pos) {
        if (level == null || pos == null || !level.isLoaded(pos)) {
            return Optional.empty();
        }
        if (level.getBlockEntity(pos) instanceof AttitudeCommandTarget target) {
            return Optional.of(target);
        }
        return Optional.empty();
    }

    public static Optional<AttitudeCommandTarget> findController(ServerSubLevel subLevel) {
        if (subLevel == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(GyroscopeController.findActiveController(subLevel));
    }
}
