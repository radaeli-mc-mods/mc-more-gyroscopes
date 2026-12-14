package com.radaeli.createmoregyroscopes.client;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.client.ui.GyroscopeScreens;
import com.radaeli.createmoregyroscopes.gyroscope.*;
import com.radaeli.createmoregyroscopes.network.GyroscopeNetwork;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** In-world part of the client smoke check. */
final class SmokeWorld {
    private static final int Y = -56;
    private static final BlockPos SLAB_WORKSHOP = new BlockPos(44, Y + 2, 12);
    private static final double TILT = Math.toRadians(30);
    private record Placed(String name, BlockPos pos, BlockState state, BlockPos downstream) {}
    private static final List<Placed> ROW = new ArrayList<>();
    private static ServerSubLevel powered, control;
    private static com.simibubi.create.content.redstone.link.IRedstoneLinkable linkTransmitter;
    private static net.minecraft.core.BlockPos linkControllerPos;
    private static int ticks;

    static void create(Minecraft mc) {
        var settings = new LevelSettings("gyro-smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("gyro-smoke", settings, new WorldOptions(1L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }

    static void tick(Minecraft mc) throws Exception {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.level == null || mc.player == null) return;
        ticks++;
        if (ticks == 60) {
            ClientSmokeCheck.checkTabAndRecipes(mc.level);
            run(server, SmokeWorld::buildRow);
        }
        if (ticks == 70) run(server, SmokeWorld::buildShips);
        // Hold both ships level and high up while the flywheels spin up.
        if (ticks > 75 && ticks < 300 && ticks % 5 == 0) run(server, level -> { hold(level, powered, 60, 0); hold(level, control, 90, 0); });
        if (ticks == 200) run(server, SmokeWorld::checkKinetics);
        view(mc, server, 210, 5.0, -56.0, 4.6, 22);
        shot(mc, 250, "standard-and-slab.png");
        view(mc, server, 255, 16.5, -56.0, 4.2, 22);
        shot(mc, 290, "inline.png");
        if (ticks == 300) run(server, level -> { hold(level, powered, 60, TILT); hold(level, control, 90, TILT); });
        view(mc, server, 305, 3.8, -56.0, 16.2, 24);
        shot(mc, 345, "mini-a.png");
        if (ticks == 380) run(server, SmokeWorld::checkPhysics);
        view(mc, server, 385, 12.8, -56.0, 16.2, 24);
        shot(mc, 425, "mini-b.png");
        if (ticks == 430) {
            mc.options.hideGui = false;
            run(server, level -> {
                var player = level.getServer().getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var items = GyroscopeRegistry.allTabItems();
                for (int i = 0; i < items.size(); i++) player.getInventory().setItem(i, new ItemStack(items.get(i).get()));
                var chargedMini = new ItemStack(GyroscopeRegistry.MINI_BATTERY_GYROSCOPE_ITEM.get());
                MiniBatteryGyroscopeItem.setStoredEnergy(chargedMini, (int) (com.radaeli.createmoregyroscopes.GyroscopeConfig.miniBatteryCapacity() * 0.75));
                player.getInventory().setItem(items.size(), chargedMini);
                player.inventoryMenu.broadcastChanges();
                player.teleportTo(level, 4.5, -54, 8, 180, -20);
            });
        }
        if (ticks == 460) mc.setScreen(new InventoryScreen(mc.player));
        shot(mc, 470, "items.png");
        if (ticks == 475) mc.setScreen(null);
        if (ticks == 490) run(server, SmokeWorld::buildMiniWorkshop);
        view(mc, server, 500, 24.5, -54.25, 14.8, 22);
        shot(mc, 540, "mini-workshop-connected.png");
        view(mc, server, 545, 27.5, -54.25, 14.8, 22);
        shot(mc, 585, "mini-workshop-unconnected.png");
        view(mc, server, 590, 24.5, -55.9, 14.4, -5);
        shot(mc, 630, "mini-workshop-socket.png");
        if (ticks == 650) {
            run(server, level -> {
                var mini = (GyroscopeBlockEntity) level.getBlockEntity(new BlockPos(24, Y + 2, 12));
                ClientSmokeCheck.require(mini != null && mini.getOwnSignalX() == 15 && mini.getOwnSignalZ() == 15,
                        "mini workshop X/Z strips receive full signal");
                ClientSmokeCheck.checks.add("mini workshop: exposed shaft, unconnected socket, powered X/Z strips and close-up screenshots");
            });
            run(server, SmokeWorld::buildInlineWorkshop);
        }
        view(mc,server,660,31.2,-54.3,14.8,210,20);
        shot(mc,700,"inline-workshop-connected.png");
        view(mc,server,705,34.2,-54.3,14.8,210,20);
        shot(mc,745,"inline-workshop-unconnected.png");
        view(mc,server,750,35.5,-54.2,14.4,180,12);
        shot(mc,790,"inline-workshop-socket.png");
        view(mc,server,795,37.2,-54.1,14.8,210,26);
        shot(mc,835,"inline-workshop-powered-y.png");
        if (ticks == 850) {
            run(server, level -> {
                var horizontal=(GyroscopeBlockEntity)level.getBlockEntity(new BlockPos(32,Y+2,12));
                var vertical=(GyroscopeBlockEntity)level.getBlockEntity(new BlockPos(38,Y+2,12));
                var output=(KineticBlockEntity)level.getBlockEntity(new BlockPos(32,Y+2,13));
                ClientSmokeCheck.require(horizontal!=null&&Math.abs(horizontal.getSpeed())==256&&horizontal.getOwnSignalX()==15,
                        "inline open spool powered on Z with X signal");
                ClientSmokeCheck.require(output!=null&&output.getSpeed()==horizontal.getSpeed(),"inline workshop through-shaft speed");
                ClientSmokeCheck.require(vertical!=null&&Math.abs(vertical.getSpeed())==256&&vertical.getOwnSignalX()==15&&vertical.getOwnSignalZ()==15,
                        "inline mirrored flange strips receive X/Z signal");
                ClientSmokeCheck.checks.add("inline workshop: connected/unconnected spool, exposed sockets, powered flange strips, through-shaft and close-up screenshots");
            });
            run(server, SmokeWorld::buildSlabWorkshop);
        }
        view(mc, server, 860, 44.5, -54.95, 14.3, 12);
        shot(mc, 900, "slab-workshop-floor.png");
        view(mc, server, 905, 47.5, -55.8, 14.3, -12);
        shot(mc, 945, "slab-workshop-ceiling.png");
        view(mc, server, 950, 50.5, -56.55, 14.3, -24);
        shot(mc, 990, "slab-workshop-socket.png");
        view(mc, server, 995, 49.35, -54.45, 14.2, 214, 25);
        shot(mc, 1035, "slab-workshop-well.png");
        if (ticks == 1045) {
            run(server, level -> {
                var floor = (GyroscopeBlockEntity) level.getBlockEntity(SLAB_WORKSHOP);
                var ceiling = (GyroscopeBlockEntity) level.getBlockEntity(SLAB_WORKSHOP.east(3));
                ClientSmokeCheck.require(floor != null && Math.abs(floor.getSpeed()) == 256
                        && floor.getOwnSignalX() == 15, "slab floor shaft and X signal");
                ClientSmokeCheck.require(ceiling != null && Math.abs(ceiling.getSpeed()) == 256
                        && ceiling.getOwnSignalZ() == 15, "slab ceiling shaft and Z signal");
                ClientSmokeCheck.checks.add("slab workshop: connected floor and ceiling, exposed socket, powered X/Z strips and close-up screenshots");
            });
            run(server, SmokeWorld::buildControllerWorkshop);
        }
        view(mc, server, 1055, 56.8, -54.5, 9.6, 35, 22);
        shot(mc, 1095, "gyro-controller-workshop.png");
        if (ticks == 1105) {
            mc.options.hideGui = false;
            run(server, level -> {
                var ctrl = (GyroControllerBlockEntity) level.getBlockEntity(SLAB_WORKSHOP.east(12));
                ClientSmokeCheck.require(ctrl != null && ctrl.settings().authorityLimitPercent() == 100,
                        "gyro controller workshop placed and initialized");

                var subCtrl = GyroscopeController.findActiveController(powered);
                ClientSmokeCheck.require(subCtrl != null, "active gyro controller found on powered ship");
                var player = level.getServer().getPlayerList().getPlayers().getFirst();
                player.teleportTo(level, 0, -50, 0, 0, 0);
                ClientSmokeCheck.require(!GyroscopeNetwork.canReach(player, subCtrl),
                        "distant player cannot reach sublevel gyro controller");
                var worldPos = powered.logicalPose().transformPosition(net.minecraft.world.phys.Vec3.atCenterOf(subCtrl.getBlockPos()));
                player.teleportTo(level, worldPos.x, worldPos.y + 1.0, worldPos.z, 0, 0);
                ClientSmokeCheck.require(GyroscopeNetwork.canReach(player, subCtrl),
                        "nearby player can reach sublevel gyro controller");
                subCtrl.setLinkFrequency(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.TARGET_X, 0,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE_TORCH));
                subCtrl.setLinkFrequency(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.TARGET_X, 1,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEVER));
                subCtrl.setLinkFrequency(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.TARGET_X, 2,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REPEATER));
                subCtrl.setLinkStep(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.TARGET_X, 2.0);
                subCtrl.setLinkFrequency(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.STIFFNESS_Z, 0,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS));
                GyroscopeScreens.setControllerAdvanced(false);
                GyroscopeNetwork.openController(player, subCtrl.getBlockPos(), subCtrl);
                ClientSmokeCheck.checks.add("gyro controller workshop: swashplate placement, sublevel reach check and open screen");
            });
        }
        shot(mc, 1112, "gyro-controller-ui-simple.png");
        if (ticks == 1114) GyroscopeScreens.setControllerAdvanced(true);
        shot(mc, 1118, "gyro-controller-ui-advanced.png");
        if (ticks == 1120) {
            GyroscopeScreens.setControllerAdvanced(false);
            ClientSmokeCheck.require(GyroscopeScreens.showControllerLinks("target_x"),
                    "controller links page opens on the open controller screen");
        }
        if (ticks == 1121) {
            // A real Create Redstone Link transmitter on the frequencies of the wired Target X increase link.
            run(server, level -> {
                var subCtrl = GyroscopeController.findActiveController(powered);
                var pos = subCtrl.getBlockPos();
                var torch = com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE_TORCH));
                var lever = com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEVER));
                var key = net.createmod.catnip.data.Couple.create(torch, lever);
                linkTransmitter = new com.simibubi.create.content.redstone.link.IRedstoneLinkable() {
                    @Override public int getTransmittedStrength() { return 5; }
                    @Override public void setReceivedStrength(int power) { }
                    @Override public boolean isListening() { return false; }
                    @Override public boolean isAlive() { return true; }
                    @Override public net.createmod.catnip.data.Couple<
                            com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency> getNetworkKey() { return key; }
                    @Override public net.minecraft.core.BlockPos getLocation() { return pos; }
                };
                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, linkTransmitter);
            });
        }
        if (ticks == 1124) {
            // Target X is stored at 0 with step 2, so five power on the increase link applies 10 degrees,
            // and the client's copy of the block entity (what the swashplate renders) must follow.
            run(server, level -> {
                var subCtrl = GyroscopeController.findActiveController(powered);
                double applied = subCtrl.effectiveSettings().targetAngleXDeg();
                ClientSmokeCheck.require(Math.abs(applied - 10.0) < 1e-6,
                        "a real Redstone Link transmitter steers the controller's applied target X (got " + applied + ")");
                ClientSmokeCheck.require(subCtrl.settings().targetAngleXDeg() == 0.0,
                        "the stored target X is left alone by the link");
                linkControllerPos = subCtrl.getBlockPos();
            });
        }
        if (ticks == 1125) {
            var clientCtrl = (GyroControllerBlockEntity) mc.level.getBlockEntity(linkControllerPos);
            ClientSmokeCheck.require(clientCtrl != null && Math.abs(clientCtrl.appliedTargetXDeg() - 10.0) < 1e-6,
                    "the client's controller (swashplate) follows the link: applied target X "
                            + (clientCtrl == null ? "missing" : clientCtrl.appliedTargetXDeg()));
        }
        if (ticks == 1127) {
            run(server, level -> com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER
                    .removeFromNetwork(level, linkTransmitter));
        }
        if (ticks == 1130) {
            var clientCtrl = (GyroControllerBlockEntity) mc.level.getBlockEntity(linkControllerPos);
            ClientSmokeCheck.require(clientCtrl != null && clientCtrl.appliedTargetXDeg() == 0.0,
                    "the client's applied target X returns to the stored one when the link goes quiet");
        }
        shot(mc, 1126, "gyro-controller-ui-links.png");
        if (ticks == 1127) {
            run(server, level -> level.getServer().getPlayerList().getPlayers().getFirst().getInventory()
                    .setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL)));
        }
        if (ticks == 1128) GyroscopeScreens.showControllerLinks("target_x");
        if (ticks == 1132) {
            // A real drag from hotbar slot 1 of the inventory onto the second increase frequency slot.
            ClientSmokeCheck.require(GyroscopeScreens.dragHotbarToFrequencySlot(1),
                    "an inventory item drags onto a frequency slot");
        }
        shot(mc, 1133, "gyro-controller-ui-links-frequency.png");
        if (ticks == 1134) {
            run(server, level -> {
                var subCtrl = GyroscopeController.findActiveController(powered);
                var picked = subCtrl.links().channel(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.TARGET_X)
                        .frequency(1);
                ClientSmokeCheck.require(picked.is(net.minecraft.world.item.Items.ENDER_PEARL),
                        "dragging an inventory item stores it as the link frequency (got " + picked + ")");
            });
        }
        if (ticks == 1136) {
            ClientSmokeCheck.require(GyroscopeScreens.rightClickFrequencySlot(1),
                    "a right click on a frequency slot is taken");
        }
        if (ticks == 1138) {
            run(server, level -> ClientSmokeCheck.require(GyroscopeController.findActiveController(powered).links()
                            .channel(com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel.TARGET_X)
                            .frequency(1).isEmpty(),
                    "a right click empties the link frequency"));
        }
        if (ticks == 1140) {
            mc.setScreen(null);
            run(server, SmokeWorld::buildM3Workshop);
        }
        view(mc, server, 1150, 68.5, -53.8, 15.2, 180, 20);
        shot(mc, 1185, "m3-electric-and-passive.png");
        view(mc, server, 1190, 68.5, -55.7, 15.0, 180, -18);
        shot(mc, 1225, "m3-electric-passive-below.png");
        view(mc, server, 1230, 77.2, -54.0, 14.9, 180, 20);
        shot(mc, 1265, "m3-mini-battery.png");
        if (ticks == 1275) {
            run(server, SmokeWorld::checkM3Workshop);
            ClientSmokeCheck.finish(mc);
        }
        if (ticks > 1500) throw new IllegalStateException("Gyroscope client smoke timed out");
    }

    private interface ServerStep { void run(ServerLevel level) throws Exception; }

    private static void run(MinecraftServer server, ServerStep step) {
        // join() rethrows server-side failures on the client thread so the run fails loudly.
        server.submit(() -> {
            try {
                step.run(server.overworld());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }).join();
    }

    private static void view(Minecraft mc, MinecraftServer server, int at, double x, double y, double z, float pitch) {
        view(mc, server, at, x, y, z, 180, pitch);
    }

    private static void view(Minecraft mc, MinecraftServer server, int at, double x, double y, double z, float yaw, float pitch) {
        if (ticks != at) return;
        mc.options.hideGui = true;
        run(server, level -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(level, x, y, z, yaw, pitch);
        });
    }

    private static void shot(Minecraft mc, int at, String name) {
        if (ticks != at) return;
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
    }

    private static void motor(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing), 3);
        BlockEntityBehaviour.get(level, pos, ScrollValueBehaviour.TYPE).setValue(256);
    }

    private static void place(ServerLevel level, String name, BlockPos pos, BlockState state, Direction shaftSide, boolean through) {
        level.setBlock(pos, state, 3);
        motor(level, pos.relative(shaftSide), shaftSide.getOpposite());
        BlockPos downstream = null;
        if (through) {
            downstream = pos.relative(shaftSide.getOpposite());
            level.setBlock(downstream, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, shaftSide.getAxis()), 3);
        }
        ROW.add(new Placed(name, pos, state, downstream));
    }

    private static void buildRow(ServerLevel level) {
        level.setDayTime(6000);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        var standard = GyroscopeRegistry.GYROSCOPE.get().defaultBlockState();
        var slab = GyroscopeRegistry.SLAB_GYROSCOPE.get().defaultBlockState();
        int x = 0;
        for (var base : List.of(standard, slab)) {
            for (var facing : new Direction[]{Direction.DOWN, Direction.UP}) {
                place(level, base.getBlock().getDescriptionId() + " " + facing, new BlockPos(x, Y, 0),
                        base.setValue(GyroscopeBlock.FACING, facing), facing, false);
                x += 3;
            }
        }
        level.setBlock(new BlockPos(7, Y, 0), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        for (var axis : Direction.Axis.values()) {
            var side = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
            place(level, "inline " + axis, new BlockPos(x + 1, Y, 0),
                    GyroscopeRegistry.INLINE_GYROSCOPE.get().defaultBlockState().setValue(InlineGyroscopeBlock.AXIS, axis), side, true);
            x += 3;
        }
        x = 0;
        for (var facing : Direction.values()) {
            place(level, "mini " + facing, new BlockPos(x, Y, 12),
                    GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState().setValue(MiniGyroscopeBlock.FACING, facing), facing, false);
            x += 3;
        }
    }

    private static void checkKinetics(ServerLevel level) {
        for (var placed : ROW) {
            var gyro = (KineticBlockEntity) level.getBlockEntity(placed.pos());
            ClientSmokeCheck.require(gyro != null && Math.abs(gyro.getSpeed()) == 256, "powered " + placed.name());
            if (placed.downstream() != null) {
                var shaft = (KineticBlockEntity) level.getBlockEntity(placed.downstream());
                ClientSmokeCheck.require(shaft != null && shaft.getSpeed() == gyro.getSpeed(), "passthrough " + placed.name());
            }
        }
        ClientSmokeCheck.checks.add("kinetics: " + ROW.size() + " placements at 256 RPM, inline passthrough on X, Y and Z");
    }

    private static void buildMiniWorkshop(ServerLevel level) {
        var connected = new BlockPos(24, Y + 2, 12);
        motor(level, connected.below(2), Direction.UP);
        level.setBlock(connected.below(), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
        level.setBlock(connected, GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState(), 3);
        level.setBlock(connected.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        level.setBlock(connected.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        var unconnected = connected.east(3);
        level.setBlock(unconnected.below(2), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(unconnected.below(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(unconnected, GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState(), 3);
    }

    private static void buildInlineWorkshop(ServerLevel level) {
        var horizontal=new BlockPos(32,Y+2,12);
        motor(level,horizontal.north(2),Direction.SOUTH);
        level.setBlock(horizontal.north(),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),3);
        var z=GyroscopeRegistry.INLINE_GYROSCOPE.get().defaultBlockState().setValue(InlineGyroscopeBlock.AXIS,Direction.Axis.Z);
        level.setBlock(horizontal,z,3);
        level.setBlock(horizontal.south(),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),3);
        level.setBlock(horizontal.east(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
        level.setBlock(horizontal.east(3),z,3);
        var vertical=horizontal.east(6);
        motor(level,vertical.below(2),Direction.UP);
        level.setBlock(vertical.below(),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Y),3);
        level.setBlock(vertical,GyroscopeRegistry.INLINE_GYROSCOPE.get().defaultBlockState().setValue(InlineGyroscopeBlock.AXIS,Direction.Axis.Y),3);
        level.setBlock(vertical.above(),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Y),3);
        level.setBlock(vertical.east(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
        level.setBlock(vertical.north(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
    }

    private static void buildSlabWorkshop(ServerLevel level) {
        var floor = SLAB_WORKSHOP;
        var ceiling = floor.east(3);
        var slab = GyroscopeRegistry.SLAB_GYROSCOPE.get().defaultBlockState();
        motor(level, floor.below(2), Direction.UP);
        level.setBlock(floor.below(), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
        level.setBlock(floor, slab, 3);
        level.setBlock(floor.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        motor(level, ceiling.above(2), Direction.DOWN);
        level.setBlock(ceiling.above(), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
        level.setBlock(ceiling, slab.setValue(GyroscopeBlock.FACING, Direction.UP), 3);
        level.setBlock(ceiling.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        level.setBlock(floor.east(6), slab, 3);
    }

    private static void buildControllerWorkshop(ServerLevel level) {
        var pos = SLAB_WORKSHOP.east(12);
        level.setBlock(pos.below(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(pos.west().below(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(pos.west(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(pos, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState()
                .setValue(GyroControllerBlock.FACING, Direction.NORTH), 3);
    }

    private static void buildM3Workshop(ServerLevel level) {
        // Electric (active + unpowered) and Passive suspended on industrial iron pillars so underside is also visible.
        var electricPos = new BlockPos(66, Y + 2, 12);
        var electricOffPos = electricPos.east(2);
        var passivePos = electricPos.east(5);
        level.setBlock(electricPos.west(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(electricPos, GyroscopeRegistry.ELECTRIC_GYROSCOPE.get().defaultBlockState(), 3);
        level.setBlock(electricPos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        if (level.getBlockEntity(electricPos) instanceof PoweredGyroBlockEntity electric) {
            electric.setEnergyStored(com.radaeli.createmoregyroscopes.GyroscopeConfig.electricBufferCapacity());
        }
        level.setBlock(electricOffPos, GyroscopeRegistry.ELECTRIC_GYROSCOPE.get().defaultBlockState(), 3);
        level.setBlock(passivePos, GyroscopeRegistry.PASSIVE_GYROSCOPE.get().defaultBlockState(), 3);
        level.setBlock(passivePos.east(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);

        // Mini Battery showcase: high charge (85%), low charge (15%), and wall-mounted (50%).
        var miniBase = new BlockPos(75, Y + 2, 12);
        level.setBlock(miniBase.below(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(miniBase, GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState(), 3);
        if (level.getBlockEntity(miniBase) instanceof PoweredGyroBlockEntity miniHigh) {
            miniHigh.setEnergyStored((int) (com.radaeli.createmoregyroscopes.GyroscopeConfig.miniBatteryCapacity() * 0.85));
        }

        var miniLowPos = miniBase.east(2);
        level.setBlock(miniLowPos.below(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        level.setBlock(miniLowPos, GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState(), 3);
        if (level.getBlockEntity(miniLowPos) instanceof PoweredGyroBlockEntity miniLow) {
            miniLow.setEnergyStored((int) (com.radaeli.createmoregyroscopes.GyroscopeConfig.miniBatteryCapacity() * 0.15));
        }

        var miniWallSupport = miniBase.east(4);
        level.setBlock(miniWallSupport, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(), 3);
        var miniWallPos = miniWallSupport.south();
        level.setBlock(miniWallPos, GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState()
                .setValue(MiniBatteryGyroscopeBlock.FACING, Direction.NORTH), 3);
        if (level.getBlockEntity(miniWallPos) instanceof PoweredGyroBlockEntity miniMid) {
            miniMid.setEnergyStored((int) (com.radaeli.createmoregyroscopes.GyroscopeConfig.miniBatteryCapacity() * 0.50));
        }
    }

    private static void checkM3Workshop(ServerLevel level) {
        var electricPos = new BlockPos(66, Y + 2, 12);
        var electricOffPos = electricPos.east(2);
        var passivePos = electricPos.east(5);
        var miniBase = new BlockPos(75, Y + 2, 12);

        var electricCap = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, electricPos, Direction.DOWN);
        ClientSmokeCheck.require(electricCap != null && electricCap.canReceive(), "electric FE capability exposed");
        var electricBe = (PoweredGyroBlockEntity) level.getBlockEntity(electricPos);
        ClientSmokeCheck.require(electricBe != null && electricBe.ledMode() == PoweredGyroBlockEntity.LedMode.ACTIVE
                && electricBe.getOwnSignalZ() == 15, "electric active LED and Z redstone signal");
        var electricOff = (PoweredGyroBlockEntity) level.getBlockEntity(electricOffPos);
        ClientSmokeCheck.require(electricOff != null && electricOff.ledMode() == PoweredGyroBlockEntity.LedMode.OFF,
                "unpowered electric LED is OFF");

        var passiveCap = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, passivePos, Direction.DOWN);
        ClientSmokeCheck.require(passiveCap == null, "passive gyro exposes no FE capability");
        var passiveBe = (PoweredGyroBlockEntity) level.getBlockEntity(passivePos);
        ClientSmokeCheck.require(passiveBe != null && passiveBe.isDampingOnly() && passiveBe.powerScale() == 1.0,
                "passive gyro active with zero energy");

        var miniCap = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, miniBase, Direction.DOWN);
        ClientSmokeCheck.require(miniCap != null && miniCap.getMaxEnergyStored() == 90_000,
                "mini battery exposes 90,000 FE capability");
        var miniBe = (PoweredGyroBlockEntity) level.getBlockEntity(miniBase);
        int expectedMini = (int) (com.radaeli.createmoregyroscopes.GyroscopeConfig.miniBatteryCapacity() * 0.85);
        ClientSmokeCheck.require(miniBe != null && miniBe.getEnergyStored() == expectedMini,
                "mini battery does not drain off-ship");

        ClientSmokeCheck.checks.add("m3 workshop: electric FE & LED, passive zero-energy, mini battery 6-segment gauge & screenshots");
    }

    /** A 3x3 platform with one gyroscope of each shape on its corners, powered or not. */
    private static ServerSubLevel ship(ServerLevel level, int originX, boolean power) {
        var origin = new BlockPos(originX, -40, 0);
        var blocks = new ArrayList<BlockPos>();
        var corners = new BlockPos[]{origin, origin.offset(2, 0, 0), origin.offset(0, 0, 2), origin.offset(2, 0, 2)};
        var gyros = List.of(
                GyroscopeRegistry.GYROSCOPE.get().defaultBlockState(),
                GyroscopeRegistry.SLAB_GYROSCOPE.get().defaultBlockState(),
                GyroscopeRegistry.INLINE_GYROSCOPE.get().defaultBlockState().setValue(InlineGyroscopeBlock.AXIS, Direction.Axis.Y),
                GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState());
        for (int dx = 0; dx < 3; dx++) {
            for (int dz = 0; dz < 3; dz++) {
                var pos = origin.offset(dx, 0, dz);
                level.setBlock(pos, AllBlocks.ANDESITE_CASING.getDefaultState(), 3);
                blocks.add(pos);
            }
        }
        for (int i = 0; i < corners.length; i++) {
            if (power) motor(level, corners[i], Direction.UP);
            level.setBlock(corners[i].above(), gyros.get(i), 3);
            blocks.add(corners[i].above());
        }
        if (power) {
            var ctrlPos = origin.offset(1, 1, 1);
            level.setBlock(ctrlPos, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState(), 3);
            blocks.add(ctrlPos);
        }
        var bounds = new BoundingBox3i(originX, -40, 0, originX + 2, -39, 2);
        return SubLevelAssemblyHelper.assembleBlocks(level, origin, blocks, bounds);
    }

    private static void buildShips(ServerLevel level) {
        powered = ship(level, 40, true);
        control = ship(level, 52, false);
    }

    private static void hold(ServerLevel level, ServerSubLevel ship, double x, double tiltAboutX) {
        var handle = RigidBodyHandle.of(ship);
        // Sable 2.0.5 teleport reads the quaternion with z and w swapped, observed in the pose it reports back.
        var wanted = new Quaterniond().rotationX(tiltAboutX);
        handle.teleport(new Vector3d(x, 220, 0), new Quaterniond(wanted.x, wanted.y, wanted.w, wanted.z));
        handle.addLinearAndAngularVelocity(handle.getLinearVelocity(new Vector3d()).negate(), handle.getAngularVelocity(new Vector3d()).negate());
    }

    private static double tiltDegrees(ServerSubLevel ship) {
        var up = ship.logicalPose().orientation().transform(new Vector3d(0, 1, 0));
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, up.y))));
    }

    private static void checkPhysics(ServerLevel level) {
        double stabilized = tiltDegrees(powered), unpowered = tiltDegrees(control);
        int found = 0;
        double units = 0;
        for (var actor : powered.getPlot().getBlockEntityActors()) {
            if (actor instanceof GyroscopeBlockEntity gyro) {
                found++;
                CompoundTag packet = gyro.writeClient(new CompoundTag(), level.registryAccess());
                units = packet.getDouble("InstalledUnits");
            }
        }
        String result = "physics: powered tilt %.2f deg, unpowered control %.2f deg after 4 s from 30 deg; %d gyroscopes, %.2f units"
                .formatted(stabilized, unpowered, found, units);
        ClientSmokeCheck.require(found == 4 && units == 2.5 && stabilized < 5 && unpowered > 20, result);
        ClientSmokeCheck.checks.add(result);
    }

    private SmokeWorld() {}
}
