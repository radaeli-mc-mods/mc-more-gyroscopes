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
         int capacityPercent = inertia <= 0.0 ? 0 : (int)Math.round(Math.min(1.0, fleet.totalCapacity() / inertia) * 100.0);

         Quaterniondc orientation = subLevel.logicalPose().orientation();
         orientation.transformInverse(WORLD_UP, this.worldUpLocal);
         double tiltXDeg = computeTiltXDeg(this.worldUpLocal);
         double tiltZDeg = computeTiltZDeg(this.worldUpLocal);
         double headingDeg = computeHeadingDeg(orientation, this.forwardWorld);

         if (fleet.totalCapacity() <= 0.0) {
            this.resetObserver();
            pushFleetState(subLevel, controllers, activeController, 0, capacityPercent, fleet.installedUnits(), gyrosNeeded,
                    tiltXDeg, tiltZDeg, headingDeg);
         } else if (massInvalid) {
            this.resetObserver();
         } else {
            GyroscopeController.Gains gains = computeGains(inertia, fleet.totalCapacity(), fleet.meanPowerScale(), profile);
            if (gains.scale() <= 0.0) {
               this.resetObserver();
               pushFleetState(subLevel, controllers, activeController, 0, capacityPercent, fleet.installedUnits(), gyrosNeeded,
                       tiltXDeg, tiltZDeg, headingDeg);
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
               if (fleet.kX() <= 0.0) {
                  this.filteredDisturbanceLocal.x = 0.0;
               }

               if (fleet.kZ() <= 0.0) {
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
               this.restoringImpulseLocal.add(this.dampingImpulseLocal);
               double feedForward = gains.scale() * GyroscopeConfig.gyroscopeFeedForwardGain();
               this.restoringImpulseLocal.fma(-feedForward, this.filteredDisturbanceLocal);
               this.restoringImpulseLocal.x = this.restoringImpulseLocal.x * fleet.kX();
               this.restoringImpulseLocal.z = this.restoringImpulseLocal.z * fleet.kZ();
               double wUpY = this.worldUpLocal.y;
               if (Math.abs(wUpY) > 0.001) {
                  this.restoringImpulseLocal.y = -(this.restoringImpulseLocal.x * this.worldUpLocal.x + this.restoringImpulseLocal.z * this.worldUpLocal.z)
                     / wUpY;
               }

               YawMode yawMode = profile != null ? profile.yawMode() : YawMode.DAMP;
               if (yawMode == YawMode.DAMP) {
                  double yawDampFraction = Math.min(1.0, gains.scale() * GyroscopeConfig.gyroscopeYawDamping() * timeStep);
                  inertiaTensor.transform(this.worldUpLocal, this.yawDampingImpulseLocal);
                  this.yawDampingImpulseLocal.mul(-yawDampFraction * yawRate);
                  this.restoringImpulseLocal.add(this.yawDampingImpulseLocal);
               } else if (yawMode == YawMode.HOLD) {
                  double headingErrorRad = Math.toRadians(wrapDegrees180(profile.targetHeadingDeg() - headingDeg));
                  double pDeltaOmega = -gains.scale() * gains.omega() * gains.omega() * headingErrorRad * timeStep;
                  double dDeltaOmega = -gains.scale() * 2.0 * gains.damping() * gains.omega() * yawRate * timeStep;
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
               double tiltX = this.errorAxisLocal.x() * fleet.kX();
               double tiltZ = this.errorAxisLocal.z() * fleet.kZ();
               double omegaX = this.angularVelocityLocal.x() * fleet.kX();
               double omegaZ = this.angularVelocityLocal.z() * fleet.kZ();
               double omegaTarget = gains.omega();
               double phaseDistance = Math.min(
                  1.0, Math.sqrt(tiltX * tiltX + tiltZ * tiltZ + (omegaX * omegaX + omegaZ * omegaZ) / (omegaTarget * omegaTarget))
               );
               int reportedPercent = (int)Math.round((1.0 - phaseDistance) * 100.0);
               pushFleetState(subLevel, controllers, activeController, reportedPercent, capacityPercent, fleet.installedUnits(), gyrosNeeded,
                       tiltXDeg, tiltZDeg, headingDeg);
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
           double headingDeg
   ) {
      boolean hasController = activeController != null;
      for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
         if (actor instanceof GyroParticipant gyro) {
            gyro.setControlledByShipController(hasController);
            gyro.setFleetState(stabilizedPercent, capacityPercent, installedUnits, gyrosNeeded);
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
      double totalCapacity = 0.0;
      double weightedPower = 0.0;
      double weightedKX = 0.0;
      double weightedKZ = 0.0;
      double installedUnits = 0.0;

      for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
         if (actor instanceof GyroParticipant gyro) {
            if (gyro.isDisabled()) {
               continue;
            }
            double power = gyro.powerScale();
            double units = gyro.authorityMultiplier();
            double authority = gyroAuthority(power, units);
            totalCapacity += authority;
            weightedPower += power * units;
            weightedKX += authority * gyro.stiffnessX();
            weightedKZ += authority * gyro.stiffnessZ();
            installedUnits += units;
         }
      }

      // Weighted by size, so a stopped small gyroscope cannot drag the fleet down as much as a large one.
      double meanPowerScale = installedUnits > 0.0 ? weightedPower / installedUnits : 0.0;
      double kX = profile != null ? profile.stiffnessX() / 100.0 : (totalCapacity > 0.0 ? weightedKX / totalCapacity : 1.0);
      double kZ = profile != null ? profile.stiffnessZ() / 100.0 : (totalCapacity > 0.0 ? weightedKZ / totalCapacity : 1.0);
      return new GyroscopeController.FleetState(totalCapacity, meanPowerScale, kX, kZ, installedUnits);
   }

   private static GyroscopeController.Gains computeGains(double inertia, double totalCapacity, double meanRpmScale, GyroProfile profile) {
      double omega = profile != null ? profile.omega() : GyroscopeConfig.gyroscopeOmegaTarget();
      double zeta = profile != null ? profile.damping() : GyroscopeConfig.gyroscopeDampingRatio();
      double authorityScale = profile != null ? profile.authorityLimitPercent() / 100.0 : 1.0;
      double scale = inertia <= 0.0 ? 0.0 : Math.min(meanRpmScale, totalCapacity / inertia);
      if (profile != null) {
         scale *= authorityScale;
      }
      double kpFull = omega * omega * inertia;
      double kdFull = 2.0 * zeta * omega * inertia;
      return new GyroscopeController.Gains(scale * kpFull, scale * kdFull, scale, omega, zeta);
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

   private record FleetState(double totalCapacity, double meanPowerScale, double kX, double kZ, double installedUnits) {
   }

   private record Gains(double kp, double kd, double scale, double omega, double damping) {
   }
}
