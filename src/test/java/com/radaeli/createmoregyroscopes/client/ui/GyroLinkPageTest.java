package com.radaeli.createmoregyroscopes.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.radaeli.createmoregyroscopes.gyroscope.GyroLinkChannel;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload;
import com.radaeli.createmoregyroscopes.network.GyroControllerScreenPayload.LinkView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GyroLinkPageTest {
    @BeforeAll
    static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    private static LinkView view(GyroLinkChannel channel, double step, ItemStack... frequencies) {
        List<ItemStack> slots = new ArrayList<>(List.of(frequencies));
        while (slots.size() < 4) {
            slots.add(ItemStack.EMPTY);
        }
        return new LinkView(channel.id(), slots, step, 0, 0, 0.0);
    }

    private static GyroControllerScreenPayload payload(List<LinkView> links) {
        return new GyroControllerScreenPayload(BlockPos.ZERO, true, true, 100, 100, 1, 1, 0, 0, 0,
                80, 60, 12.0, -7.5, "hold", 200.0, 1.0, 0.9, 2.0, 1.0, 45, links);
    }

    @Test
    void linkedCountCountsIncreaseAndDecreaseLinksWithAtLeastOneFrequency() {
        assertEquals(0, GyroLinkPage.linkedCount(List.of()));
        assertEquals(0, GyroLinkPage.linkedCount(List.of(view(GyroLinkChannel.TARGET_X, 1.0))));

        var half = view(GyroLinkChannel.TARGET_X, 1.0, new ItemStack(Items.LEVER));
        assertEquals(1, GyroLinkPage.linkedCount(List.of(half)));

        var both = view(GyroLinkChannel.TARGET_Z, 1.0, ItemStack.EMPTY, new ItemStack(Items.LEVER),
                new ItemStack(Items.TORCH), ItemStack.EMPTY);
        assertEquals(2, GyroLinkPage.linkedCount(List.of(both)));
        assertEquals(3, GyroLinkPage.linkedCount(List.of(half, both)));
        assertEquals(GyroLinkChannel.values().length * 2, GyroLinkPage.totalLinks());
    }

    @Test
    void viewLookupFindsTheChannelById() {
        var heading = view(GyroLinkChannel.HEADING, 6.0);
        var views = List.of(view(GyroLinkChannel.TARGET_X, 1.0), heading);
        assertEquals(heading, GyroLinkPage.view(views, GyroLinkChannel.HEADING).orElseThrow());
        assertTrue(GyroLinkPage.view(views, GyroLinkChannel.AUTHORITY).isEmpty());
    }

    @Test
    void baseValueReadsTheStoredSettingOfEachChannel() {
        var p = payload(List.of());
        assertEquals(12.0, GyroLinkPage.baseValue(p, GyroLinkChannel.TARGET_X), 1e-12);
        assertEquals(-7.5, GyroLinkPage.baseValue(p, GyroLinkChannel.TARGET_Z), 1e-12);
        assertEquals(80, GyroLinkPage.baseValue(p, GyroLinkChannel.STIFFNESS_X), 1e-12);
        assertEquals(60, GyroLinkPage.baseValue(p, GyroLinkChannel.STIFFNESS_Z), 1e-12);
        assertEquals(200.0, GyroLinkPage.baseValue(p, GyroLinkChannel.HEADING), 1e-12);
        assertEquals(45, GyroLinkPage.baseValue(p, GyroLinkChannel.AUTHORITY), 1e-12);
    }

    @Test
    void steppingMovesOneGridIncrementTwoWithShiftAndStopsAtTheBounds() {
        assertEquals(2.5, GyroLinkPage.nextStep(GyroLinkChannel.TARGET_X, 2.0, 1, false), 1e-12);
        assertEquals(1.5, GyroLinkPage.nextStep(GyroLinkChannel.TARGET_X, 2.0, -1, false), 1e-12);
        assertEquals(3.0, GyroLinkPage.nextStep(GyroLinkChannel.TARGET_X, 2.0, 1, true), 1e-12);
        assertEquals(3.0, GyroLinkPage.nextStep(GyroLinkChannel.TARGET_X, 3.0, 1, false), 1e-12);
        assertEquals(0.5, GyroLinkPage.nextStep(GyroLinkChannel.TARGET_X, 0.5, -1, true), 1e-12);
        assertEquals(7.0, GyroLinkPage.nextStep(GyroLinkChannel.STIFFNESS_X, 6.0, 1, true), 1e-12);
        assertEquals(8.0, GyroLinkPage.nextStep(GyroLinkChannel.HEADING, 6.0, 1, true), 1e-12);
    }

    @Test
    void previewForTheDesignExampleReadsStepTwoAsThirtyDegrees() {
        assertEquals("±30.0°", GyroLinkPage.previewSwing(GyroLinkChannel.TARGET_X, 2.0));
        assertEquals("-30.0° … +30.0°", GyroLinkPage.previewReach(GyroLinkChannel.TARGET_X, 0.0, 2.0));
        // The preview follows the stepper: the next step changes both lines.
        double next = GyroLinkPage.nextStep(GyroLinkChannel.TARGET_X, 2.0, 1, false);
        assertEquals("±37.5°", GyroLinkPage.previewSwing(GyroLinkChannel.TARGET_X, next));
        assertEquals("-37.5° … +37.5°", GyroLinkPage.previewReach(GyroLinkChannel.TARGET_X, 0.0, next));
        // Bounded by the setting's own limits from a tilted base.
        assertEquals("-17.5° … +45.0°", GyroLinkPage.previewReach(GyroLinkChannel.TARGET_X, 20.0, next));
    }

    @Test
    void pickerGridIndicesMapToPlayerInventoryIndices() {
        // The grid lists main rows (display 0..26) then the hotbar (27..35); Inventory has hotbar 0..8, main 9..35.
        assertEquals(9, GyroLinkPage.inventoryIndex(0));
        assertEquals(35, GyroLinkPage.inventoryIndex(26));
        assertEquals(0, GyroLinkPage.inventoryIndex(27));
        assertEquals(8, GyroLinkPage.inventoryIndex(35));
    }

    @Test
    void theMainPageShowsTheAppliedValueNextToTheStoredOneOnlyWhileALinkMovesIt() {
        // The payload's stored target X is 12.0.
        var rest = new LinkView(GyroLinkChannel.TARGET_X.id(), List.of(ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY), 2.0, 0, 0, 12.0);
        assertEquals("+12.0°", GyroLinkPage.shownValue(payload(List.of(rest)), GyroLinkChannel.TARGET_X, "+12.0°"));

        var driven = new LinkView(GyroLinkChannel.TARGET_X.id(), rest.frequencies(), 2.0, 5, 0, 22.0);
        var moved = payload(List.of(driven));
        String shown = GyroLinkPage.shownValue(moved, GyroLinkChannel.TARGET_X, "+12.0°");
        assertTrue(shown.startsWith("+12.0° → "), shown);
        assertTrue(shown.contains("22.0"), shown);
        // Channels without a moving link are untouched.
        assertEquals("80%", GyroLinkPage.shownValue(moved, GyroLinkChannel.STIFFNESS_X, "80%"));
    }
}
