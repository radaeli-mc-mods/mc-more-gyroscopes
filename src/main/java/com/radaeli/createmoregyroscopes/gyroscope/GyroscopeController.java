/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.api.YawMode;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.neoforge.event.ForgeSableSubLevelContainerReadyEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.joml.Matrix3dc;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class GyroscopeController {
   private static final Map<ServerSubLevel, GyroscopeController> INSTANCES = new WeakHashMap<>();
   private static final Vector3dc WORLD_UP = new Vector3d(0.0, 1.0, 0.0);
   private static final double DISTURBANCE_DELTA_OMEGA_CAP = 1.0;
   private static final double NEVER_TICKED = -1.0;
   private static final double INVERTED_DOT_THRESHOLD = -0.999;
   private static final double SINGULARITY_AXIS_EPSILON_SQ = 1.0e-6;

   private final Vector3d currentUpWorld = new Vector3d();
   private final Vector3d desiredUpLocal = new Vector3d();
   private final Vector3d forwardWorld = new Vector3d();
   private final Vector3d errorAxisWorld = new Vector3d();
   private final Vector3d errorAxisLocal = new Vector3d();
   private final Vector3d angularVelocityWorld = new Vector3d();
   private final Vector3d angularVelocityLocal = new Vector3d();
   private final Vector3d worldUpLocal = new Vector3d();
   private final Vector3d restoringImpulseLocal = new Vector3d();
   private final Vector3d dampingImpulseLocal = new Vector3d();
   private final Vector3d yawDampingImpulseLocal = new Vector3d();
   private final Vector3d deltaOmegaLocal = new Vector3d();
   private final Vector3d prevAngularVelocityLocal = new Vector3d();
   private final Vector3d lastAppliedImpulseLocal = new Vector3d();
   private final Vector3d disturbanceImpulseLocal = new Vector3d();
   private final Vector3d filteredDisturbanceLocal = new Vector3d();
   private final Vector3d disturbanceDeltaOmega = new Vector3d();
   private final Quaterniond targetRotation = new Quaterniond();
   private double lastTickedPartial = NEVER_TICKED;
   private boolean hasObservedTick = false;

   private GyroscopeController() {
   }

   static void detach(ServerSubLevel subLevel) {
      INSTANCES.remove(subLevel);
   }

   public static GyroControllerBlockEntity findActiveController(ServerSubLevel subLevel) {
      return selectActiveController(collectControllers(subLevel));
   }

   public static void tick(ServerSubLevel subLevel, double partialPhysicsTick, RigidBodyHandle handle, double timeStep) {
      INSTANCES.computeIfAbsent(subLevel, ignored -> new GyroscopeController()).step(subLevel, partialPhysicsTick, handle, timeStep);
   }

   private void step(ServerSubLevel subLevel, double partialPhysicsTick, RigidBodyHandle handle, double timeStep) {
      if (partialPhysicsTick != this.lastTickedPartial) {
         this.lastTickedPartial = partialPhysicsTick;
         List<GyroControllerBlockEntity> controllers = collectControllers(subLevel);
         GyroControllerBlockEntity activeController = selectActiveController(controllers);
         GyroProfile profile = activeController != null ? activeController.effectiveSettings() : null;

         GyroscopeController.FleetState fleet = computeFleetState(subLevel, profile);
         MassData mass = subLevel.getMassTracker();
         boolean massInvalid = mass.isInvalid();
         double inertia = massInvalid ? 0.0 : averageInertia(mass);
         int gyrosNeeded = inertia <= 0.0 ? 0 : (int)Math.ceil(inertia / GyroscopeConfig.gyroscopeAuthorityPerUnit());
         double reportedCapacity = fleet.totalLevelingCapacity() > 0.0 ? fleet.totalLevelingCapacity() : fleet.totalDampingCapacity();
         int capacityPercent = inertia <= 0.0 ? 0 : (int)Math.round(Math.min(1.0, reportedCapacity / inertia) * 100.0);

         Quaterniondc orientation = subLevel.logicalPose().orientation();
         orientation.transformInverse(WORLD_UP, this.worldUpLocal);
         double tiltXDeg = computeTiltXDeg(this.worldUpLocal);
         double tiltZDeg = computeTiltZDeg(this.worldUpLocal);
         double headingDeg = computeHeadingDeg(orientation, this.forwardWorld);

         if (fleet.totalLevelingCapacity() <= 0.0 && fleet.totalDampingCapacity() <= 0.0) {
            this.resetObserver();
            pushFleetState(subLevel, controllers, activeController, 0, capacityPercent, fleet.installedUnits(), gyrosNeeded,
                    tiltXDeg, tiltZDeg, headingDeg, 0.0);
         } else if (massInvalid) {
            this.resetObserver();
         } else {
            GyroscopeController.Gains gains = computeGains(inertia, fleet, profile);
            if (gains.levelingScale() <= 0.0 && gains.dampingScale() <= 0.0) {
               this.resetObserver();
               pushFleetState(subLevel, controllers, activeController, 0, capacityPercent, fleet.installedUnits(), gyrosNeeded,
                       tiltXDeg, tiltZDeg, headingDeg, 0.0);
            } else {
               Matrix3dc inertiaTensor = mass.getInertiaTensor();
               Matrix3dc inverseInertia = mass.getInverseInertiaTensor();
               handle.getAngularVelocity(this.angularVelocityWorld);
               orientation.transformInverse(this.angularVelocityWorld, this.angularVelocityLocal);
               double yawRate = this.angularVelocityLocal.dot(this.worldUpLocal);
               this.angularVelocityLocal.fma(-yawRate, this.worldUpLocal);
               this.disturbanceImpulseLocal.zero();
               if (this.hasObservedTick) {
                  this.disturbanceDeltaOmega.set(this.angularVelocityLocal).sub(this.prevAngularVelocityLocal);
                  inverseInertia.transform(this.lastAppliedImpulseLocal, this.deltaOmegaLocal);
                  this.deltaOmegaLocal.fma(-this.deltaOmegaLocal.dot(this.worldUpLocal), this.worldUpLocal);
                  this.disturbanceDeltaOmega.sub(this.deltaOmegaLocal);
                  double distMag = this.disturbanceDeltaOmega.length();
                  if (distMag > DISTURBANCE_DELTA_OMEGA_CAP) {
                     this.disturbanceDeltaOmega.mul(DISTURBANCE_DELTA_OMEGA_CAP / distMag);
                  }

                  inertiaTensor.transform(this.disturbanceDeltaOmega, this.disturbanceImpulseLocal);
                  this.disturbanceImpulseLocal.fma(-this.disturbanceImpulseLocal.dot(this.worldUpLocal), this.worldUpLocal);
               }

               this.filteredDisturbanceLocal.lerp(this.disturbanceImpulseLocal, GyroscopeConfig.gyroscopeFeedForwardSmoothing());
               if (fleet.levelingKX() <= 0.0) {
                  this.filteredDisturbanceLocal.x = 0.0;
               }

               if (fleet.levelingKZ() <= 0.0) {
                  this.filteredDisturbanceLocal.z = 0.0;
               }

               double targetAngleX = profile != null ? profile.targetAngleXDeg() : 0.0;
               double targetAngleZ = profile != null ? profile.targetAngleZDeg() : 0.0;
               if (targetAngleX == 0.0 && targetAngleZ == 0.0) {
                  orientation.transform(WORLD_UP, this.currentUpWorld);
                  this.currentUpWorld.cross(WORLD_UP, this.errorAxisWorld);
                  orientation.transformInverse(this.errorAxisWorld, this.errorAxisLocal);
                  if (this.worldUpLocal.y < INVERTED_DOT_THRESHOLD && this.errorAxisLocal.lengthSquared() < SINGULARITY_AXIS_EPSILON_SQ) {
                     this.errorAxisLocal.set(1.0, 0.0, 0.0);
                  }
               } else {
                  this.targetRotation.identity()
                          .rotateX(Math.toRadians(targetAngleX))
                          .rotateZ(Math.toRadians(targetAngleZ));
                  this.targetRotation.transformInverse(WORLD_UP, this.desiredUpLocal);
                  this.desiredUpLocal.cross(this.worldUpLocal, this.errorAxisLocal);
                  if (this.desiredUpLocal.dot(this.worldUpLocal) < INVERTED_DOT_THRESHOLD
                          && this.errorAxisLocal.lengthSquared() < SINGULARITY_AXIS_EPSILON_SQ) {
                     orthogonalUnitAxis(this.desiredUpLocal, this.errorAxisLocal);
                  }
               }

               this.restoringImpulseLocal.set(this.errorAxisLocal).mul(gains.kp() * timeStep);
               this.dampingImpulseLocal.set(this.angularVelocityLocal).mul(-gains.kd() * timeStep);
               inverseInertia.transform(this.dampingImpulseLocal, this.deltaOmegaLocal);
               this.dampingImpulseLocal.mul(clampingFactor(this.angularVelocityLocal, this.deltaOmegaLocal));
               boolean uniformAxisStiffness = fleet.levelingKX() == fleet.dampingKX() && fleet.levelingKZ() == fleet.dampingKZ();
               if (uniformAxisStiffness) {
                  this.restoringImpulseLocal.add(this.dampingImpulseLocal);
                  double feedForward = gains.levelingScale() * GyroscopeConfig.gyroscopeFeedForwardGain();
                  this.restoringImpulseLocal.fma(-feedForward, this.filteredDisturbanceLocal);
                  this.restoringImpulseLocal.x = this.restoringImpulseLocal.x * fleet.levelingKX();
                  this.restoringImpulseLocal.z = this.restoringImpulseLocal.z * fleet.levelingKZ();
               } else {
                  double feedForward = gains.levelingScale() * GyroscopeConfig.gyroscopeFeedForwardGain();
                  this.restoringImpulseLocal.fma(-feedForward, this.filteredDisturbanceLocal);
                  this.restoringImpulseLocal.x = this.restoringImpulseLocal.x * fleet.levelingKX()
                          + this.dampingImpulseLocal.x * fleet.dampingKX();
                  this.restoringImpulseLocal.z = this.restoringImpulseLocal.z * fleet.levelingKZ()
                          + this.dampingImpulseLocal.z * fleet.dampingKZ();
               }
               double wUpY = this.worldUpLocal.y;
               if (Math.abs(wUpY) > 0.001) {
                  this.restoringImpulseLocal.y = -(this.restoringImpulseLocal.x * this.worldUpLocal.x + this.restoringImpulseLocal.z * this.worldUpLocal.z)
                     / wUpY;
               }

               YawMode yawMode = profile != null ? profile.yawMode() : YawMode.DAMP;
               if (yawMode == YawMode.DAMP) {
                  double yawDampFraction = Math.min(1.0, gains.dampingScale() * GyroscopeConfig.gyroscopeYawDamping() * timeStep);
                  inertiaTensor.transform(this.worldUpLocal, this.yawDampingImpulseLocal);
                  this.yawDampingImpulseLocal.mul(-yawDampFraction * yawRate);
                  this.restoringImpulseLocal.add(this.yawDampingImpulseLocal);
               } else if (yawMode == YawMode.HOLD) {
                  double headingErrorRad = Math.toRadians(wrapDegrees180(profile.targetHeadingDeg() - headingDeg));
                  double pDeltaOmega = -gains.levelingScale() * gains.omega() * gains.omega() * headingErrorRad * timeStep;
                  double dDeltaOmega = -gains.dampingScale() * 2.0 * gains.damping() * gains.omega() * yawRate * timeStep;
                  if (yawRate != 0.0 && Math.abs(dDeltaOmega) > Math.abs(yawRate)) {
                     dDeltaOmega = -yawRate;
                  }
                  inertiaTensor.transform(this.worldUpLocal, this.yawDampingImpulseLocal);
                  this.yawDampingImpulseLocal.mul(pDeltaOmega + dDeltaOmega);
                  this.restoringImpulseLocal.add(this.yawDampingImpulseLocal);
               }

               handle.applyTorqueImpulse(this.restoringImpulseLocal);
               this.prevAngularVelocityLocal.set(this.angularVelocityLocal);
               this.lastAppliedImpulseLocal.set(this.restoringImpulseLocal);
               this.hasObservedTick = true;
               double tiltX = gains.levelingScale() > 0.0 ? this.errorAxisLocal.x() * fleet.levelingKX() : 0.0;
               double tiltZ = gains.levelingScale() > 0.0 ? this.errorAxisLocal.z() * fleet.levelingKZ() : 0.0;
               double omegaX = this.angularVelocityLocal.x() * fleet.dampingKX();
               double omegaZ = this.angularVelocityLocal.z() * fleet.dampingKZ();
               double omegaTarget = gains.omega();
               double phaseDistance = Math.min(
                  1.0, Math.sqrt(tiltX * tiltX + tiltZ * tiltZ + (omegaX * omegaX + omegaZ * omegaZ) / (omegaTarget * omegaTarget))
               );
               int reportedPercent = (int)Math.round((1.0 - phaseDistance) * 100.0);
               double yawLoad = yawMode == YawMode.FREE ? 0.0 : Math.min(1.0, Math.abs(yawRate) / omegaTarget);
               double loadFraction = Math.min(1.0, Math.max(phaseDistance, yawLoad));
               pushFleetState(subLevel, controllers, activeController, reportedPercent, capacityPercent, fleet.installedUnits(), gyrosNeeded,
                       tiltXDeg, tiltZDeg, headingDeg, loadFraction);
            }
         }
      }
   }

   private void resetObserver() {
      this.filteredDisturbanceLocal.zero();
      this.hasObservedTick = false;
   }

   private static List<GyroControllerBlockEntity> collectControllers(ServerSubLevel subLevel) {
      List<GyroControllerBlockEntity> controllers = null;
      for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
         if (actor instanceof GyroControllerBlockEntity controller) {
            if (controllers == null) {
               controllers = new ArrayList<>(1);
            }
            controllers.add(controller);
         }
      }
      return controllers == null ? List.of() : controllers;
   }

   private static GyroControllerBlockEntity selectActiveController(List<GyroControllerBlockEntity> controllers) {
      GyroControllerBlockEntity active = null;
      long bestPos = Long.MAX_VALUE;
      for (GyroControllerBlockEntity controller : controllers) {
         long key = controller.getBlockPos().asLong();
         if (active == null || key < bestPos) {
            active = controller;
            bestPos = key;
         }
      }
      return active;
   }

   private static void pushFleetState(
           ServerSubLevel subLevel,
           List<GyroControllerBlockEntity> controllers,
           GyroControllerBlockEntity activeController,
           int stabilizedPercent,
           int capacityPercent,
           double installedUnits,
           int gyrosNeeded,
           double tiltXDeg,
           double tiltZDeg,
           double headingDeg,
           double loadFraction
   ) {
      boolean hasController = activeController != null;
      for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
         if (actor instanceof GyroParticipant gyro) {
            gyro.setControlledByShipController(hasController);
            gyro.setFleetState(stabilizedPercent, capacityPercent, installedUnits, gyrosNeeded);
            if (!gyro.isDisabled()) {
               gyro.recordUsage(loadFraction);
            }
         }
      }
      for (GyroControllerBlockEntity controller : controllers) {
         controller.updateTelemetry(
                 controller == activeController,
                 stabilizedPercent,
                 capacityPercent,
                 installedUnits,
                 gyrosNeeded,
                 tiltXDeg,
                 tiltZDeg,
                 headingDeg
         );
      }
   }

   private static double averageInertia(MassData mass) {
      Matrix3dc tensor = mass.getInertiaTensor();
      return (tensor.m00() + tensor.m11() + tensor.m22()) / 3.0;
   }

   private static GyroscopeController.FleetState computeFleetState(ServerSubLevel subLevel, GyroProfile profile) {
      double totalLevelingCapacity = 0.0;
      double weightedLevelingPower = 0.0;
      double weightedLevelingKX = 0.0;
      double weightedLevelingKZ = 0.0;
      double installedLevelingUnits = 0.0;

      double totalDampingCapacity = 0.0;
      double weightedDampingPower = 0.0;
      double weightedDampingKX = 0.0;
      double weightedDampingKZ = 0.0;
      double installedDampingUnits = 0.0;

      for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
         if (actor instanceof GyroParticipant gyro) {
            if (gyro.isDisabled()) {
               continue;
            }
            double power = gyro.powerScale();
            double sx = gyro.stiffnessX();
            double sz = gyro.stiffnessZ();

            double units = gyro.authorityMultiplier();
            double levelingUnits = gyro.isDampingOnly() ? 0.0 : units;
            if (levelingUnits > 0.0) {
               double levelingAuth = gyroAuthority(power, levelingUnits);
               totalLevelingCapacity += levelingAuth;
               weightedLevelingPower += power * levelingUnits;
               weightedLevelingKX += levelingAuth * sx;
               weightedLevelingKZ += levelingAuth * sz;
               installedLevelingUnits += levelingUnits;
            }

            double dampingUnits = units;
            if (dampingUnits > 0.0) {
               double dampingAuth = gyroAuthority(power, dampingUnits);
               totalDampingCapacity += dampingAuth;
               weightedDampingPower += power * dampingUnits;
               weightedDampingKX += dampingAuth * sx;
               weightedDampingKZ += dampingAuth * sz;
               installedDampingUnits += dampingUnits;
            }
         }
      }

      // Weighted by size, so a stopped small gyroscope cannot drag the fleet down as much as a large one.
      double meanLevelingPower = installedLevelingUnits > 0.0 ? weightedLevelingPower / installedLevelingUnits : 0.0;
      double meanDampingPower = installedDampingUnits > 0.0 ? weightedDampingPower / installedDampingUnits : 0.0;
      double levelingKX = profile != null ? profile.stiffnessX() / 100.0 : (totalLevelingCapacity > 0.0 ? weightedLevelingKX / totalLevelingCapacity : 1.0);
      double levelingKZ = profile != null ? profile.stiffnessZ() / 100.0 : (totalLevelingCapacity > 0.0 ? weightedLevelingKZ / totalLevelingCapacity : 1.0);
      double dampingKX = profile != null ? profile.stiffnessX() / 100.0 : (totalDampingCapacity > 0.0 ? weightedDampingKX / totalDampingCapacity : 1.0);
      double dampingKZ = profile != null ? profile.stiffnessZ() / 100.0 : (totalDampingCapacity > 0.0 ? weightedDampingKZ / totalDampingCapacity : 1.0);
      double installedUnits = installedLevelingUnits > 0.0 ? installedLevelingUnits : installedDampingUnits;
      return new GyroscopeController.FleetState(
              totalLevelingCapacity, meanLevelingPower, levelingKX, levelingKZ,
              totalDampingCapacity, meanDampingPower, dampingKX, dampingKZ,
              installedUnits
      );
   }

   private static GyroscopeController.Gains computeGains(double inertia, FleetState fleet, GyroProfile profile) {
      double omega = profile != null ? profile.omega() : GyroscopeConfig.gyroscopeOmegaTarget();
      double zeta = profile != null ? profile.damping() : GyroscopeConfig.gyroscopeDampingRatio();
      double authorityScale = profile != null ? profile.authorityLimitPercent() / 100.0 : 1.0;
      double levelingScale = inertia <= 0.0 ? 0.0 : Math.min(fleet.meanLevelingPowerScale(), fleet.totalLevelingCapacity() / inertia);
      double dampingScale = inertia <= 0.0 ? 0.0 : Math.min(fleet.meanDampingPowerScale(), fleet.totalDampingCapacity() / inertia);
      if (profile != null) {
         levelingScale *= authorityScale;
         dampingScale *= authorityScale;
      }
      double kpFull = omega * omega * inertia;
      double kdFull = 2.0 * zeta * omega * inertia;
      return new GyroscopeController.Gains(levelingScale * kpFull, dampingScale * kdFull, levelingScale, dampingScale, omega, zeta);
   }

   private static double gyroAuthority(double powerScale, double units) {
      return powerScale * GyroscopeConfig.gyroscopeAuthorityPerUnit() * units;
   }

   private static void orthogonalUnitAxis(Vector3dc axis, Vector3d dest) {
      if (Math.abs(axis.x()) < 0.9) {
         dest.set(1.0, 0.0, 0.0).cross(axis).normalize();
      } else {
         dest.set(0.0, 0.0, 1.0).cross(axis).normalize();
      }
   }

   private static double computeTiltXDeg(Vector3dc worldUpLocal) {
      return Math.toDegrees(Math.atan2(-worldUpLocal.z(), worldUpLocal.y()));
   }

   private static double computeTiltZDeg(Vector3dc worldUpLocal) {
      return Math.toDegrees(Math.atan2(worldUpLocal.x(), worldUpLocal.y()));
   }

   private static double computeHeadingDeg(Quaterniondc orientation, Vector3d scratch) {
      orientation.transform(scratch.set(0.0, 0.0, -1.0));
      double horizSq = scratch.x * scratch.x + scratch.z * scratch.z;
      if (horizSq < 1.0e-8) {
         return 0.0;
      }
      return GyroProfile.wrapHeadingDeg(Math.toDegrees(Math.atan2(scratch.x, -scratch.z)));
   }

   private static double wrapDegrees180(double deg) {
      double wrapped = ((deg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0;
      return wrapped;
   }

   private static double clampingFactor(Vector3dc currentVelocity, Vector3dc expectedVelocityChange) {
      double k = -currentVelocity.dot(expectedVelocityChange);
      double v = currentVelocity.lengthSquared();
      if (k < 0.0) {
         return 0.0;
      } else if (10.0 * k < v) {
         return 1.0 - k / (2.0 * v);
      } else {
         return v < 1.0E-10 ? v / (k + 1.0E-10) : v * (1.0 - Math.exp(-k / v)) / k;
      }
   }

   @SubscribeEvent
   public static void onSubLevelContainerReady(ForgeSableSubLevelContainerReadyEvent event) {
      SubLevelContainer container = event.getContainer();
      container.addObserver(new SubLevelObserver() {
         public void onSubLevelRemoved(SubLevel subLevel, SubLevelRemovalReason r) {
            if (subLevel instanceof ServerSubLevel s) {
               GyroscopeController.detach(s);
            }
         }
      });
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent event) {
      INSTANCES.clear();
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      INSTANCES.clear();
   }

   private record FleetState(
           double totalLevelingCapacity,
           double meanLevelingPowerScale,
           double levelingKX,
           double levelingKZ,
           double totalDampingCapacity,
           double meanDampingPowerScale,
           double dampingKX,
           double dampingKZ,
           double installedUnits
   ) {
   }

   private record Gains(double kp, double kd, double levelingScale, double dampingScale, double omega, double damping) {
   }
}
