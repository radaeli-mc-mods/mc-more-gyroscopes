package com.radaeli.createmoregyroscopes.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.GyroControllerBlockEntity;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel;
import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkConfig.Direction;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload.LinkView;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GyroControllerLinkNetworkTest {
    private static final BlockPos POS = new BlockPos(1, 64, 1);

    @BeforeAll
    static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    private static GyroControllerBlockEntity controller() {
        return new GyroControllerBlockEntity(POS, GyroscopeRegistry.GYRO_CONTROLLER.get().defaultBlockState());
    }

    private static GyroControllerActionPayload action(String name, int intValue, double doubleValue, String text) {
        return new GyroControllerActionPayload(POS, name, intValue, doubleValue, text);
    }

    /** A player whose inventory holds {@code stack} at {@code index} and nothing elsewhere. */
    private static ServerPlayer playerWith(int index, ItemStack stack) {
        var inventory = mock(Inventory.class);
        when(inventory.getContainerSize()).thenReturn(36);
        when(inventory.getItem(org.mockito.ArgumentMatchers.anyInt())).thenReturn(ItemStack.EMPTY);
        when(inventory.getItem(index)).thenReturn(stack);
        var player = mock(ServerPlayer.class);
        when(player.getInventory()).thenReturn(inventory);
        return player;
    }

    @Test
    void linkSlotCopiesTheItemFromTheServerSideInventoryNotFromTheClient() {
        var controller = controller();
        var player = playerWith(7, new ItemStack(Items.REDSTONE_TORCH, 12));

        assertTrue(GyroscopeNetwork.applyLinkSlot(controller, player, action("link_slot", 7, 0, "target_x:1")));

        var channel = controller.links().channel(GyroLinkChannel.TARGET_X);
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.REDSTONE_TORCH), channel.frequency(1)));
        assertEquals(1, channel.frequency(1).getCount());
        assertTrue(channel.frequency(0).isEmpty());
        assertTrue(channel.isConfigured(Direction.INCREASE));
    }

    @Test
    void aNegativeInventoryIndexEmptiesTheSlot() {
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.HEADING, 2, new ItemStack(Items.LEVER));

        assertTrue(GyroscopeNetwork.applyLinkSlot(controller, playerWith(0, ItemStack.EMPTY),
                action("link_slot", -1, 0, "heading:2")));

        assertTrue(controller.links().channel(GyroLinkChannel.HEADING).frequency(2).isEmpty());
    }

    @Test
    void malformedOrOutOfRangeRequestsChangeNothing() {
        var controller = controller();
        var player = playerWith(3, new ItemStack(Items.LEVER));
        String[] bad = {"", "target_x", "target_x:", "target_x:x", "nope:0", "target_x:4", "target_x:-1", ":1"};
        for (String text : bad) {
            assertFalse(GyroscopeNetwork.applyLinkSlot(controller, player, action("link_slot", 3, 0, text)), text);
        }
        // An index past the inventory, and an empty inventory slot, are refused too.
        assertFalse(GyroscopeNetwork.applyLinkSlot(controller, player, action("link_slot", 36, 0, "target_x:0")));
        assertFalse(GyroscopeNetwork.applyLinkSlot(controller, player, action("link_slot", 4, 0, "target_x:0")));
        assertEquals(0, controller.links().configuredLinkCount());
    }

    @Test
    void screenViewsListEveryChannelWithWiringStepSignalsAndTheEffectiveValue() {
        var controller = controller();
        controller.setTarget(6.0, 0.0);
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 0, new ItemStack(Items.REDSTONE_TORCH));
        controller.setLinkFrequency(GyroLinkChannel.TARGET_X, 3, new ItemStack(Items.LEVER));
        controller.setLinkStep(GyroLinkChannel.TARGET_X, 2.0);

        List<LinkView> views = GyroscopeNetwork.linkViews(controller);

        assertEquals(GyroLinkChannel.values().length, views.size());
        for (int i = 0; i < views.size(); i++) {
            assertEquals(GyroLinkChannel.values()[i].id(), views.get(i).channel());
            assertEquals(4, views.get(i).frequencies().size());
        }
        LinkView x = views.getFirst();
        assertEquals(2.0, x.step(), 1e-12);
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.REDSTONE_TORCH), x.frequencies().get(0)));
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.LEVER), x.frequencies().get(3)));
        assertEquals(6.0, x.effective(), 1e-12);
        assertEquals(0, x.increase());
        assertEquals(0, x.decrease());
    }

    @Test
    void linkViewsSurviveTheNetworkCodecWithTheirItems() {
        var registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        var controller = controller();
        controller.setLinkFrequency(GyroLinkChannel.STIFFNESS_Z, 1, new ItemStack(Items.REPEATER));
        controller.setLinkStep(GyroLinkChannel.STIFFNESS_Z, 3.0);
        var payload = new GyroControllerScreenPayload(POS, true, true, 80, 90, 1.5, 2, 1.0, -2.0, 33.0,
                100, 75, 4.0, -4.0, "hold", 120.0, 1.0, 0.9, 2.0, 1.0, 100, GyroscopeNetwork.linkViews(controller));

        GyroControllerScreenPayload.STREAM_CODEC.encode(buf, payload);
        GyroControllerScreenPayload decoded = GyroControllerScreenPayload.STREAM_CODEC.decode(buf);

        assertEquals(payload.position(), decoded.position());
        assertEquals(payload.yawMode(), decoded.yawMode());
        assertEquals(payload.authorityLimitPercent(), decoded.authorityLimitPercent());
        assertEquals(payload.links().size(), decoded.links().size());
        LinkView z = decoded.links().get(GyroLinkChannel.STIFFNESS_Z.ordinal());
        assertEquals(GyroLinkChannel.STIFFNESS_Z.id(), z.channel());
        assertEquals(3.0, z.step(), 1e-12);
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.REPEATER), z.frequencies().get(1)));
        assertTrue(z.frequencies().get(0).isEmpty());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void aPayloadWithoutLinksIsStillValid() {
        var payload = new GyroControllerScreenPayload(POS, false, false, 0, 0, 0, 0, 0, 0, 0,
                100, 100, 0, 0, null, 0, 1, 1, 1, 1, 100, null);
        assertTrue(payload.links().isEmpty());
        assertEquals("damp", payload.yawMode());
    }
}
