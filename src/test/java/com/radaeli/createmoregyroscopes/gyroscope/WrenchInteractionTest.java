package com.radaeli.createmoregyroscopes.gyroscope;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.network.GyroscopeNetwork;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.util.RandomSource;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

/** Drives the real server-side right-click dispatch with a mocked world. */
class WrenchInteractionTest {
    private static final BlockPos POS = BlockPos.ZERO;

    private MockedStatic<GyroscopeNetwork> network;

    @BeforeAll static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @BeforeEach void interceptScreens() { network = mockStatic(GyroscopeNetwork.class); }

    @AfterEach void release() { network.close(); }

    static Stream<Block> allBlocks() {
        return GyroscopeRegistry.allTabItems().stream().map(item -> ((net.minecraft.world.item.BlockItem) item.get()).getBlock());
    }

    private static final class Rig {
        final ServerLevel level = mock(ServerLevel.class);
        final ServerPlayer player = mock(ServerPlayer.class);
        final Inventory inventory = mock(Inventory.class);
        final ReloadableServerRegistries.Holder registries = mock(ReloadableServerRegistries.Holder.class);
        final AtomicReference<BlockState> state = new AtomicReference<>();
        final BlockEntity entity;

        Rig(BlockState initial) {
            state.set(initial);
            entity = ((EntityBlock) initial.getBlock()).newBlockEntity(POS, initial);
            entity.setLevel(level);
            when(level.getBlockState(any())).thenAnswer(call ->
                    POS.equals(call.getArgument(0)) ? state.get() : Blocks.AIR.defaultBlockState());
            when(level.getBlockEntity(POS)).thenReturn(entity);
            when(level.setBlock(any(), any(), org.mockito.ArgumentMatchers.anyInt())).thenAnswer(call -> {
                state.set(call.getArgument(1));
                return true;
            });
            when(level.enabledFeatures()).thenReturn(FeatureFlags.DEFAULT_FLAGS);
            // Create's right-click listeners look up manual application recipes.
            when(level.getRecipeManager()).thenReturn(mock(RecipeManager.class));
            when(level.getRandom()).thenReturn(RandomSource.create(1));
            when(player.level()).thenReturn(level);
            when(player.serverLevel()).thenReturn(level);
            when(player.mayBuild()).thenReturn(true);
            var server = mock(MinecraftServer.class);
            when(level.getServer()).thenReturn(server);
            when(server.reloadableRegistries()).thenReturn(registries);
            when(level.tickRateManager()).thenReturn(mock(TickRateManager.class));
            level.capturedBlockSnapshots = new ArrayList<>();
            when(inventory.getItem(org.mockito.ArgumentMatchers.anyInt())).thenReturn(ItemStack.EMPTY);
            when(player.getAbilities()).thenReturn(new Abilities());
            when(player.position()).thenReturn(Vec3.ZERO);
            when(player.getInventory()).thenReturn(inventory);
            when(player.getCooldowns()).thenReturn(new ItemCooldowns());
        }

        InteractionResult rightClick(ItemStack held, boolean sneaking, Direction face) {
            hold(held, ItemStack.EMPTY, sneaking);
            return useWith(InteractionHand.MAIN_HAND, face);
        }

        void hold(ItemStack main, ItemStack off, boolean sneaking) {
            when(player.getMainHandItem()).thenReturn(main);
            when(player.getOffhandItem()).thenReturn(off);
            when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(main);
            when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(off);
            when(player.isShiftKeyDown()).thenReturn(sneaking);
            when(player.isSecondaryUseActive()).thenReturn(sneaking);
        }

        InteractionResult useWith(InteractionHand hand, Direction face) {
            var hit = new BlockHitResult(Vec3.atCenterOf(POS), face, POS, false);
            return new ServerPlayerGameMode(player).useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        }

        /** Like the client: the off hand only gets a turn when the main hand passes. */
        InteractionResult rightClickWithOffHand(ItemStack off, boolean sneaking, Direction face) {
            hold(ItemStack.EMPTY, off, sneaking);
            assertEquals(InteractionResult.PASS, useWith(InteractionHand.MAIN_HAND, face));
            return useWith(InteractionHand.OFF_HAND, face);
        }
    }

    private void assertNoScreen() { network.verifyNoInteractions(); }

    /** Serves the shipped loot table, so drops and copied components are the real ones. */
    private static void serveLootTable(Rig rig) {
        var path = "/data/create_more_gyroscopes/loot_table/blocks/"
                + BuiltInRegistries.BLOCK.getKey(rig.state.get().getBlock()).getPath() + ".json";
        var ops = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE);
        var json = JsonParser.parseReader(new InputStreamReader(
                WrenchInteractionTest.class.getResourceAsStream(path), StandardCharsets.UTF_8));
        LootTable shipped = LootTable.DIRECT_CODEC.parse(ops, json).getOrThrow();
        LootTable table = mock(LootTable.class);
        when(table.getRandomItems(any(LootParams.class))).thenAnswer(call -> {
            var drops = new it.unimi.dsi.fastutil.objects.ObjectArrayList<ItemStack>();
            var context = new LootContext.Builder((LootParams) call.getArgument(0)).create(java.util.Optional.empty());
            shipped.getRandomItemsRaw(context, drops::add);
            return drops;
        });
        when(rig.registries.getLootTable(any())).thenReturn(table);
    }

    private static List<ItemStack> collected(Rig rig) {
        var stacks = new ArrayList<ItemStack>();
        mockingDetails(rig.inventory).getInvocations().stream()
                .filter(call -> call.getMethod().getName().equals("placeItemBackInInventory"))
                .forEach(call -> stacks.add(call.getArgument(0)));
        return stacks;
    }

    @Test void coversEveryRegisteredBlock() {
        assertEquals(8, allBlocks().count());
        assertEquals(GyroscopeRegistry.BLOCKS.getEntries().size(), allBlocks().count());
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void everyBlockIsWrenchable(Block block) {
        assertInstanceOf(IWrenchable.class, block);
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void sneakWrenchPicksTheBlockUpWithoutOpeningTheScreen(Block block) {
        var rig = new Rig(block.defaultBlockState());
        serveLootTable(rig);

        var result = rig.rightClick(AllItems.WRENCH.asStack(), true, Direction.UP);

        assertEquals(InteractionResult.SUCCESS, result);
        assertNoScreen();
        verify(rig.level).destroyBlock(POS, false);
        assertEquals(List.of(block.asItem()), collected(rig).stream().map(ItemStack::getItem).toList());
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void creativeSneakWrenchRemovesWithoutGivingAnItem(Block block) {
        var rig = new Rig(block.defaultBlockState());
        when(rig.player.isCreative()).thenReturn(true);

        rig.rightClick(AllItems.WRENCH.asStack(), true, Direction.UP);

        assertNoScreen();
        verify(rig.level).destroyBlock(POS, false);
        assertTrue(collected(rig).isEmpty());
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void plainWrenchUseOnAnyFaceRotatesSafelyWithoutOpeningTheScreen(Block block) {
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            for (Direction face : Direction.values()) {
                var rig = new Rig(state);
                var result = assertDoesNotThrow(() -> rig.rightClick(AllItems.WRENCH.asStack(), false, face),
                        state + " " + face);

                assertEquals(InteractionResult.SUCCESS, result, state + " " + face);
                assertSame(block, rig.state.get().getBlock());
                verify(rig.level, never()).destroyBlock(any(), anyBoolean());
            }
        }
        assertNoScreen();
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void emptyHandStillOpensTheScreen(Block block) {
        var rig = new Rig(block.defaultBlockState());

        assertTrue(rig.rightClick(ItemStack.EMPTY, false, Direction.UP).consumesAction());

        verifyOneScreen(block, rig);
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void otherItemsKeepVanillaBehaviour(Block block) {
        var plain = new Rig(block.defaultBlockState());
        plain.rightClick(new ItemStack(Items.STICK), false, Direction.UP);
        verifyOneScreen(block, plain);

        network.clearInvocations();
        new Rig(block.defaultBlockState()).rightClick(new ItemStack(Items.STICK), true, Direction.UP);
        assertNoScreen();
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void offHandSneakWrenchPicksTheBlockUp(Block block) {
        var rig = new Rig(block.defaultBlockState());
        serveLootTable(rig);

        var result = rig.rightClickWithOffHand(AllItems.WRENCH.asStack(), true, Direction.UP);

        assertEquals(InteractionResult.SUCCESS, result);
        assertNoScreen();
        verify(rig.level).destroyBlock(POS, false);
        assertEquals(List.of(block.asItem()), collected(rig).stream().map(ItemStack::getItem).toList());
    }

    @ParameterizedTest @MethodSource("allBlocks")
    void offHandPlainWrenchRunsWithoutOpeningTheScreen(Block block) {
        var rig = new Rig(block.defaultBlockState());

        var result = rig.rightClickWithOffHand(AllItems.WRENCH.asStack(), false, Direction.NORTH);

        assertEquals(InteractionResult.SUCCESS, result);
        assertEquals(rotated(block.defaultBlockState(), Direction.NORTH), rig.state.get());
        assertNoScreen();
        verify(rig.level, never()).destroyBlock(any(), anyBoolean());
    }

    /** Tags are not bound in unit tests, so membership is stubbed on a non-Create item. */
    @ParameterizedTest @MethodSource("allBlocks")
    void taggedWrenchFromAnotherModSkipsTheScreen(Block block) {
        ItemStack tagged = spy(new ItemStack(Items.STICK));
        doReturn(true).when(tagged).is(Tags.Items.TOOLS_WRENCH);
        assertFalse(AllItems.WRENCH.isIn(tagged));
        var rig = new Rig(block.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(POS), Direction.NORTH, POS, false);

        rig.hold(tagged, ItemStack.EMPTY, false);
        assertEquals(ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                rig.state.get().useItemOn(tagged, rig.level, rig.player, InteractionHand.MAIN_HAND, hit));
        rig.hold(ItemStack.EMPTY, tagged, false);
        assertEquals(ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                rig.state.get().useItemOn(ItemStack.EMPTY, rig.level, rig.player, InteractionHand.MAIN_HAND, hit));
        rig.rightClick(tagged, false, Direction.NORTH);

        assertNoScreen();
    }

    static Stream<Arguments> rotations() {
        var mini = GyroscopeRegistry.MINI_GYROSCOPE.get().defaultBlockState();
        var battery = GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState();
        var inline = GyroscopeRegistry.INLINE_GYROSCOPE.get().defaultBlockState();
        var controller = GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState();
        return Stream.of(
                Arguments.of(mini.setValue(MiniGyroscopeBlock.FACING, Direction.DOWN), Direction.NORTH,
                        mini.setValue(MiniGyroscopeBlock.FACING, Direction.WEST)),
                Arguments.of(battery.setValue(MiniBatteryGyroscopeBlock.FACING, Direction.DOWN), Direction.NORTH,
                        battery.setValue(MiniBatteryGyroscopeBlock.FACING, Direction.WEST)),
                Arguments.of(inline.setValue(InlineGyroscopeBlock.AXIS, Direction.Axis.X), Direction.UP,
                        inline.setValue(InlineGyroscopeBlock.AXIS, Direction.Axis.Z)),
                Arguments.of(controller.setValue(GyroControllerBlock.FACING, Direction.NORTH), Direction.UP,
                        controller.setValue(GyroControllerBlock.FACING, Direction.EAST)));
    }

    @ParameterizedTest @MethodSource("rotations")
    void plainWrenchRotatesTheBlock(BlockState before, Direction face, BlockState after) {
        var rig = new Rig(before);

        assertEquals(InteractionResult.SUCCESS, rig.rightClick(AllItems.WRENCH.asStack(), false, face));

        assertEquals(after, rig.state.get());
        assertNoScreen();
    }

    @Test void upDownGyroscopesStayPutOnEveryFace() {
        for (Block block : List.of(GyroscopeRegistry.GYROSCOPE.get(), GyroscopeRegistry.SLAB_GYROSCOPE.get(),
                GyroscopeRegistry.ELECTRIC_GYROSCOPE.get(), GyroscopeRegistry.PASSIVE_GYROSCOPE.get())) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                for (Direction face : Direction.values()) {
                    var rig = new Rig(state);
                    rig.rightClick(AllItems.WRENCH.asStack(), false, face);
                    assertEquals(state, rig.state.get(), state + " " + face);
                }
            }
        }
    }

    private static BlockState rotated(BlockState state, Direction face) {
        return ((IWrenchable) state.getBlock()).getRotatedBlockState(state, face);
    }

    private void verifyOneScreen(Block block, Rig rig) {
        if (block == GyroscopeRegistry.GYRO_CONTROLLER.get()) {
            network.verify(() -> GyroscopeNetwork.openController(rig.player, POS, (GyroControllerBlockEntity) rig.entity));
        } else {
            network.verify(() -> GyroscopeNetwork.openGyro(rig.player, POS, (GyroEntity) rig.entity));
        }
        network.verifyNoMoreInteractions();
    }

    @Test void wrenchedMiniBatteryKeepsItsCharge() {
        var rig = new Rig(GyroscopeRegistry.MINI_BATTERY_GYROSCOPE.get().defaultBlockState());
        serveLootTable(rig);
        ((PoweredGyroBlockEntity) rig.entity).energyStorage(Direction.DOWN).receiveEnergy(500, false);
        int stored = ((PoweredGyroBlockEntity) rig.entity).getEnergyStored();
        assertTrue(stored > 0);

        rig.rightClick(AllItems.WRENCH.asStack(), true, Direction.UP);

        assertEquals(1, collected(rig).size());
        assertEquals(stored, MiniBatteryGyroscopeItem.storedEnergy(collected(rig).get(0)));
    }
}
