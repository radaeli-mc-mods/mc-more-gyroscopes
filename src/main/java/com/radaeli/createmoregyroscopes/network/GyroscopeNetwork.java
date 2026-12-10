package com.radaeli.createmoregyroscopes.network;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.api.GyroStatus;
import com.radaeli.createmoregyroscopes.api.YawMode;
import com.radaeli.createmoregyroscopes.gyroscope.GyroControllerBlockEntity;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkConfig;
import com.radaeli.createmoregyroscopes.gyroscope.GyroProfile;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers and dispatches screen sync and action payloads for gyroscopes and the Gyro Controller. */
public final class GyroscopeNetwork {
    private static final double MAX_REACH_SQR = 64.0;

    private GyroscopeNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(GyroConfigScreenPayload.TYPE, GyroConfigScreenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        com.radaeli.createmoregyroscopes.client.ui.GyroscopeScreens.openOrUpdate(payload);
                    }
                }));
        registrar.playToServer(GyroConfigActionPayload.TYPE, GyroConfigActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> handleGyroAction(payload, context.player())));

        registrar.playToClient(GyroControllerScreenPayload.TYPE, GyroControllerScreenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        com.radaeli.createmoregyroscopes.client.ui.GyroscopeScreens.openOrUpdate(payload);
                    }
                }));
        registrar.playToServer(GyroControllerActionPayload.TYPE, GyroControllerActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> handleControllerAction(payload, context.player())));
    }

    public static void openGyro(ServerPlayer player, BlockPos pos, GyroscopeBlockEntity gyro) {
        if (!canReach(player, gyro)) {
            return;
        }
        sendGyro(player, pos, gyro);
    }

    public static void openController(ServerPlayer player, BlockPos pos, GyroControllerBlockEntity controller) {
        if (!canReach(player, controller)) {
            return;
        }
        sendController(player, pos, controller);
    }

    /** Reach check in shared world coordinates so blocks assembled on a Sable sublevel remain reachable. */
    public static boolean canReach(ServerPlayer player, BlockEntity entity) {
        if (player == null || entity == null || entity.getLevel() != player.level()) {
            return false;
        }
        return entityWorldPosition(player).distanceToSqr(blockWorldPosition(entity)) <= MAX_REACH_SQR;
    }

    private static Vec3 entityWorldPosition(Entity entity) {
        SubLevel subLevel = Sable.HELPER.getContaining(entity);
        return subLevel == null ? entity.position() : subLevel.logicalPose().transformPosition(entity.position());
    }

    private static Vec3 blockWorldPosition(BlockEntity entity) {
        Vec3 local = Vec3.atCenterOf(entity.getBlockPos());
        SubLevel subLevel = entity.getLevel() == null ? null : Sable.HELPER.getContaining(entity);
        return subLevel == null ? local : subLevel.logicalPose().transformPosition(local);
    }

    private static void sendGyro(ServerPlayer player, BlockPos pos, GyroscopeBlockEntity gyro) {
        PacketDistributor.sendToPlayer(player, new GyroConfigScreenPayload(
                pos,
                gyro.variant().id,
                gyro.isEnabled(),
                gyro.getConfigStiffnessX(),
                gyro.getConfigStiffnessZ(),
                gyro.getOwnSignalX(),
                gyro.getOwnSignalZ(),
                gyro.getStabilizedPercent(),
                gyro.getCapacityPercent(),
                gyro.getInstalledUnits(),
                gyro.getGyrosNeeded(),
                gyro.currentRpmScale(),
                gyro.isControlledByShipController()));
    }

    private static void sendController(ServerPlayer player, BlockPos pos, GyroControllerBlockEntity controller) {
        GyroStatus status = controller.getStatus();
        GyroProfile settings = controller.settings();
        PacketDistributor.sendToPlayer(player, new GyroControllerScreenPayload(
                pos,
                status.controllerActive(),
                controller.isOnSubLevel(),
                status.stabilizedPercent(),
                status.capacityPercent(),
                status.installedUnits(),
                status.gyrosNeeded(),
                status.currentTiltXDeg(),
                status.currentTiltZDeg(),
                status.currentHeadingDeg(),
                settings.stiffnessX(),
                settings.stiffnessZ(),
                settings.targetAngleXDeg(),
                settings.targetAngleZDeg(),
                settings.yawMode().id(),
                settings.targetHeadingDeg(),
                settings.omega(),
                settings.damping(),
                GyroscopeConfig.gyroscopeOmegaTarget(),
                GyroscopeConfig.gyroscopeDampingRatio(),
                settings.authorityLimitPercent(),
                linkViews(controller)));
    }

    /** Snapshots every Redstone Link channel of a controller for the screen. */
    static List<GyroControllerScreenPayload.LinkView> linkViews(GyroControllerBlockEntity controller) {
        GyroProfile base = controller.settings();
        List<GyroControllerScreenPayload.LinkView> views = new ArrayList<>();
        for (GyroLinkChannel type : GyroLinkChannel.values()) {
            GyroLinkConfig.Channel channel = controller.links().channel(type);
            List<ItemStack> frequencies = new ArrayList<>(GyroLinkConfig.SLOTS);
            for (int slot = 0; slot < GyroLinkConfig.SLOTS; slot++) {
                frequencies.add(channel.frequency(slot));
            }
            views.add(new GyroControllerScreenPayload.LinkView(type.id(), frequencies, channel.step(),
                    channel.signal(GyroLinkConfig.Direction.INCREASE), channel.signal(GyroLinkConfig.Direction.DECREASE),
                    channel.resolve(type.read(base))));
        }
        return views;
    }

    private static void handleGyroAction(GyroConfigActionPayload payload, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        BlockPos pos = payload.position();
        if (!serverPlayer.level().hasChunkAt(pos)
                || !(serverPlayer.level().getBlockEntity(pos) instanceof GyroscopeBlockEntity gyro)
                || !canReach(serverPlayer, gyro)) {
            return;
        }
        switch (payload.action()) {
            case "toggle_enabled" -> gyro.setEnabled(!gyro.isEnabled());
            case "stiffness_x" -> gyro.setConfigStiffnessX(payload.value());
            case "stiffness_z" -> gyro.setConfigStiffnessZ(payload.value());
            case "refresh" -> { }
            default -> { return; }
        }
        sendGyro(serverPlayer, pos, gyro);
    }

    private static void handleControllerAction(GyroControllerActionPayload payload, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        BlockPos pos = payload.position();
        if (!serverPlayer.level().hasChunkAt(pos)
                || !(serverPlayer.level().getBlockEntity(pos) instanceof GyroControllerBlockEntity controller)
                || !canReach(serverPlayer, controller)) {
            return;
        }
        GyroProfile settings = controller.settings();
        switch (payload.action()) {
            case "refresh" -> { }
            case "preset" -> controller.applyPreset(payload.stringValue());
            case "stiffness_x" -> controller.setStiffnessPercent(payload.intValue(), settings.stiffnessZ());
            case "stiffness_z" -> controller.setStiffnessPercent(settings.stiffnessX(), payload.intValue());
            case "target_x" -> controller.setTarget(payload.doubleValue(), settings.targetAngleZDeg());
            case "target_z" -> controller.setTarget(settings.targetAngleXDeg(), payload.doubleValue());
            case "level_target" -> controller.setTarget(0.0, 0.0);
            case "yaw_mode" -> YawMode.parse(payload.stringValue()).ifPresent(controller::setYawMode);
            case "target_heading" -> controller.setYawMode(settings.yawMode(), payload.doubleValue());
            case "capture_heading" -> controller.captureCurrentHeading();
            case "omega" -> controller.setResponse(payload.doubleValue(), settings.damping());
            case "damping" -> controller.setResponse(settings.omega(), payload.doubleValue());
            case "authority_limit" -> controller.setAuthorityLimit(payload.intValue());
            case "reset" -> controller.resetSettings();
            case "link_slot" -> {
                if (!applyLinkSlot(controller, serverPlayer, payload)) {
                    return;
                }
            }
            case "link_step" -> GyroLinkChannel.parse(payload.stringValue())
                    .ifPresent(channel -> controller.setLinkStep(channel, payload.doubleValue()));
            case "link_clear" -> GyroLinkChannel.parse(payload.stringValue()).ifPresent(controller::clearLinkChannel);
            default -> { return; }
        }
        sendController(serverPlayer, pos, controller);
    }

    /**
     * {@code link_slot}: {@code stringValue} is {@code "<channel>:<slot>"}; {@code intValue} is the index of an item in
     * the player's own inventory to copy as the frequency, or a negative number to empty the slot. The item is read
     * from the server-side inventory, never taken from the client.
     */
    static boolean applyLinkSlot(GyroControllerBlockEntity controller, ServerPlayer player,
                                 GyroControllerActionPayload payload) {
        String[] parts = payload.stringValue().split(":", 2);
        if (parts.length != 2) {
            return false;
        }
        var channel = GyroLinkChannel.parse(parts[0]);
        int slot;
        try {
            slot = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return false;
        }
        if (channel.isEmpty() || slot < 0 || slot >= GyroLinkConfig.SLOTS) {
            return false;
        }
        if (payload.intValue() < 0) {
            controller.setLinkFrequency(channel.get(), slot, ItemStack.EMPTY);
            return true;
        }
        var inventory = player.getInventory();
        if (payload.intValue() >= inventory.getContainerSize()) {
            return false;
        }
        ItemStack held = inventory.getItem(payload.intValue());
        if (held.isEmpty()) {
            return false;
        }
        controller.setLinkFrequency(channel.get(), slot, held);
        return true;
    }
}
