package com.radaeli.createmoregyroscopes.gyroscope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GyroLinkChannelTest {
    @BeforeAll
    static void loadCreateServerConfig() {
        net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @Test
    void idsAreUniqueAndRoundTripThroughParse() {
        Set<String> seen = new HashSet<>();
        for (GyroLinkChannel channel : GyroLinkChannel.values()) {
            assertTrue(seen.add(channel.id()), channel.id());
            assertEquals(channel, GyroLinkChannel.parse(channel.id()).orElseThrow());
            assertEquals(channel, GyroLinkChannel.parse("  " + channel.id().toUpperCase() + " ").orElseThrow());
        }
        assertTrue(GyroLinkChannel.parse("nope").isEmpty());
        assertTrue(GyroLinkChannel.parse(null).isEmpty());
    }

    @Test
    void stepSnapsToTheChannelGridAndStaysInsideItsBounds() {
        assertEquals(1.0, GyroLinkChannel.TARGET_X.clampStep(1.2), 1e-12);
        assertEquals(1.5, GyroLinkChannel.TARGET_X.clampStep(1.3), 1e-12);
        assertEquals(0.5, GyroLinkChannel.TARGET_X.clampStep(-4.0), 1e-12);
        assertEquals(3.0, GyroLinkChannel.TARGET_X.clampStep(99.0), 1e-12);
        assertEquals(5.0, GyroLinkChannel.STIFFNESS_X.clampStep(Double.NaN), 1e-12);
        assertEquals(1.0, GyroLinkChannel.AUTHORITY.clampStep(0.0), 1e-12);
        assertEquals(24.0, GyroLinkChannel.HEADING.clampStep(500.0), 1e-12);
        for (GyroLinkChannel channel : GyroLinkChannel.values()) {
            assertEquals(channel.defaultStep(), channel.clampStep(channel.defaultStep()), 1e-12, channel.id());
        }
    }

    @Test
    void stepTwoGivesThirtyDegreesOfSwingAsInTheDesign() {
        assertEquals(30.0, GyroLinkChannel.TARGET_X.maxSwing(2.0), 1e-12);
        assertEquals("±30.0°", GyroLinkChannel.TARGET_X.formatSwing(2.0));
        assertEquals("±15.0°", GyroLinkChannel.TARGET_Z.formatSwing(1.0));
        assertEquals("±75%", GyroLinkChannel.STIFFNESS_X.formatSwing(5.0));
    }

    @Test
    void resolveAddsSignedPowerTimesStepAndClampsToTheSettingsOwnLimits() {
        // Target angles: base + net * step, inside +-45 degrees.
        assertEquals(10.0, GyroLinkChannel.TARGET_X.resolve(4.0, 3, 2.0), 1e-12);
        assertEquals(-2.0, GyroLinkChannel.TARGET_X.resolve(4.0, -3, 2.0), 1e-12);
        assertEquals(45.0, GyroLinkChannel.TARGET_X.resolve(40.0, 15, 2.0), 1e-12);
        assertEquals(-45.0, GyroLinkChannel.TARGET_X.resolve(-40.0, -15, 2.0), 1e-12);
        // Percent channels stay in 0..100.
        assertEquals(100.0, GyroLinkChannel.STIFFNESS_Z.resolve(90.0, 15, 5.0), 1e-12);
        assertEquals(0.0, GyroLinkChannel.AUTHORITY.resolve(20.0, -15, 5.0), 1e-12);
        assertEquals(55.0, GyroLinkChannel.AUTHORITY.resolve(50.0, 1, 5.0), 1e-12);
        // Heading wraps instead of clamping.
        assertEquals(10.0, GyroLinkChannel.HEADING.resolve(350.0, 2, 10.0), 1e-12);
        assertEquals(350.0, GyroLinkChannel.HEADING.resolve(10.0, -2, 10.0), 1e-12);
        // No signal changes nothing; the step in use is the clamped one.
        assertEquals(12.0, GyroLinkChannel.TARGET_Z.resolve(12.0, 0, 3.0), 1e-12);
        assertEquals(1.5 * 4 + 1.0, GyroLinkChannel.TARGET_Z.resolve(1.0, 4, 1.6), 1e-12);
    }

    @Test
    void reachPreviewShowsTheBoundedWindowAroundTheBase() {
        assertEquals("-30.0° … +30.0°", GyroLinkChannel.TARGET_X.formatReach(0.0, 2.0));
        assertEquals("-40.0° … +45.0°", GyroLinkChannel.TARGET_X.formatReach(5.0, 3.0));
        assertEquals("-45.0° … +45.0°", GyroLinkChannel.TARGET_Z.formatReach(0.0, 3.0));
        assertEquals("25% … 100%", GyroLinkChannel.STIFFNESS_X.formatReach(100.0, 5.0));
        assertEquals("0% … 100%", GyroLinkChannel.AUTHORITY.formatReach(50.0, 7.0));
    }

    @Test
    void headingPreviewWrapsAndReportsAFullCircleWhenTheSwingCoversIt() {
        assertEquals("345° … 015°", GyroLinkChannel.HEADING.formatReach(0.0, 1.0));
        assertEquals("095° … 125°", GyroLinkChannel.HEADING.formatReach(110.0, 1.0));
        assertFalse(GyroLinkChannel.HEADING.isFullCircle(11.0));
        assertTrue(GyroLinkChannel.HEADING.isFullCircle(12.0));
        assertEquals("0° … 360°", GyroLinkChannel.HEADING.formatReach(77.0, 12.0));
        assertFalse(GyroLinkChannel.TARGET_X.isFullCircle(3.0));
    }

    @Test
    void valuesAndStepsFormatWithoutLocaleSurprises() {
        assertEquals("+12.5°", GyroLinkChannel.TARGET_X.formatValue(12.5));
        assertEquals("-3.0°", GyroLinkChannel.TARGET_Z.formatValue(-3.0));
        assertEquals("80%", GyroLinkChannel.STIFFNESS_X.formatValue(80.0));
        assertEquals("007°", GyroLinkChannel.HEADING.formatValue(7.0));
        assertEquals("007°", GyroLinkChannel.HEADING.formatValue(367.0));
        assertEquals("2.0°", GyroLinkChannel.TARGET_X.formatStep(2.0));
        assertEquals("5%", GyroLinkChannel.STIFFNESS_Z.formatStep(5.0));
    }

    @Test
    void readAndWriteTouchTheMatchingProfileField() {
        GyroProfile profile = new GyroProfile();
        GyroLinkChannel.TARGET_X.write(profile, 7.5);
        GyroLinkChannel.TARGET_Z.write(profile, -3.5);
        GyroLinkChannel.STIFFNESS_X.write(profile, 40.4);
        GyroLinkChannel.STIFFNESS_Z.write(profile, 60.6);
        GyroLinkChannel.HEADING.write(profile, 370.0);
        GyroLinkChannel.AUTHORITY.write(profile, 80.0);
        assertEquals(7.5, GyroLinkChannel.TARGET_X.read(profile), 1e-12);
        assertEquals(-3.5, GyroLinkChannel.TARGET_Z.read(profile), 1e-12);
        assertEquals(40, GyroLinkChannel.STIFFNESS_X.read(profile), 1e-12);
        assertEquals(61, GyroLinkChannel.STIFFNESS_Z.read(profile), 1e-12);
        assertEquals(10.0, GyroLinkChannel.HEADING.read(profile), 1e-12);
        assertEquals(80, GyroLinkChannel.AUTHORITY.read(profile), 1e-12);
    }
}
