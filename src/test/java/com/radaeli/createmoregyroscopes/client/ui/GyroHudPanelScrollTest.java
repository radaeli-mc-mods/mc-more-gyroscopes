package com.radaeli.createmoregyroscopes.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GyroHudPanelScrollTest {
    @Test
    void scrollbarInactiveWhenContentFits() {
        var bar = GyroHudPanel.computeScrollbar(10, 20, 256, 180, 240, 0);

        assertFalse(bar.active());
        assertEquals(0, bar.maxScroll());
        assertEquals(180, bar.visibleHeight());
        assertEquals(bar.trackY(), bar.thumbY());
        assertEquals(bar.trackHeight(), bar.thumbHeight());
    }

    @Test
    void scrollbarTracksOverflowAndThumbPosition() {
        var top = GyroHudPanel.computeScrollbar(10, 6, 256, 320, 200, 0);
        assertTrue(top.active());
        assertEquals(120, top.maxScroll());
        assertEquals(200, top.visibleHeight());
        assertEquals(top.trackY(), top.thumbY());
        assertTrue(top.thumbHeight() >= 16 && top.thumbHeight() < top.trackHeight());

        var bottom = GyroHudPanel.computeScrollbar(10, 6, 256, 320, 200, 120);
        assertEquals(bottom.trackY() + bottom.trackHeight() - bottom.thumbHeight(), bottom.thumbY());

        var clamped = GyroHudPanel.computeScrollbar(10, 6, 256, 320, 200, 999);
        assertEquals(bottom.thumbY(), clamped.thumbY());
    }

    @Test
    void scrollForThumbTopClampsAndMapsEndpoints() {
        var bar = GyroHudPanel.computeScrollbar(10, 6, 256, 320, 200, 0);
        int maxThumbY = bar.trackY() + bar.trackHeight() - bar.thumbHeight();

        assertEquals(0, bar.scrollForThumbTop(bar.trackY() - 50));
        assertEquals(0, bar.scrollForThumbTop(bar.trackY()));
        assertEquals(bar.maxScroll(), bar.scrollForThumbTop(maxThumbY));
        assertEquals(bar.maxScroll(), bar.scrollForThumbTop(maxThumbY + 50));
        assertEquals(bar.maxScroll() / 2, bar.scrollForThumbTop((bar.trackY() + maxThumbY) / 2.0), 1);
    }

    @Test
    void clipHitsDropsOffscreenAndClampsPartial() {
        Runnable noop = () -> {};
        List<GyroHudPanel.Hit> hits = List.of(
                new GyroHudPanel.Hit(10, 0, 100, 10, noop),     // completely above clip
                new GyroHudPanel.Hit(10, 10, 100, 30, noop),    // partially above clip
                new GyroHudPanel.Hit(10, 40, 100, 60, noop),    // fully inside
                new GyroHudPanel.Hit(10, 90, 100, 115, noop),   // partially below clip
                new GyroHudPanel.Hit(10, 110, 100, 130, noop)   // completely below clip
        );

        List<GyroHudPanel.Hit> clipped = GyroHudPanel.clipHits(hits, 20, 100);

        assertEquals(3, clipped.size());
        assertEquals(20, clipped.get(0).y0());
        assertEquals(30, clipped.get(0).y1());
        assertEquals(40, clipped.get(1).y0());
        assertEquals(60, clipped.get(1).y1());
        assertEquals(90, clipped.get(2).y0());
        assertEquals(100, clipped.get(2).y1());
    }
}
