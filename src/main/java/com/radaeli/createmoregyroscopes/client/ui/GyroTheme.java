package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.ruilib.ui.Insets;
import com.radaeli.ruilib.ui.UiMotion;
import com.radaeli.ruilib.ui.UiPalette;
import com.radaeli.ruilib.ui.UiRadii;
import com.radaeli.ruilib.ui.UiTheme;
import com.radaeli.ruilib.ui.UiTokens;
import com.radaeli.ruilib.ui.UiTypography;

/**
 * The mod's own R-Ui Lib theme (visual guide §12): an industrial iron plate in a riveted iron frame, built from the
 * same ramps as the blocks (guide §4). Iron is everything that holds still; brass only marks what turns or guides
 * the turn — the selection, the section titles and the rotor in the title plate. Corners are square, like every
 * edge in the Create style. Status colours keep their function only: green when the fleet holds, light brass for
 * caution, redstone for a fault.
 */
public final class GyroTheme {
    private GyroTheme() {}

    // --- Material ramps (guide §4) ---------------------------------------------------------------
    /** Industrial iron, dark to light (keys 1–9 of the block palette). */
    public static final int IRON_1 = 0xFF2B2B2E, IRON_2 = 0xFF353438, IRON_3 = 0xFF3F3E42, IRON_4 = 0xFF444444,
            IRON_5 = 0xFF494848, IRON_6 = 0xFF4F4F4F, IRON_7 = 0xFF595858, IRON_8 = 0xFF676161, IRON_9 = 0xFF757171;
    /** Recess: the inside of holes and grooves (key 0). */
    public static final int VOID = 0xFF222227;
    /** Rivet heads: lit (top/left) and lower. */
    public static final int RIVET = 0xFF989797, RIVET_LOW = 0xFF8D8B8B;
    /** Brass, dark to light (keys b–h). */
    public static final int BRASS_DARK = 0xFF724731, BRASS_SHADE = 0xFF9E6947, BRASS_MID = 0xFFBF8E55,
            BRASS = 0xFFCEA05A, BRASS_LIGHT = 0xFFE4B763, BRASS_BRIGHT = 0xFFF7CB6C, BRASS_GLINT = 0xFFFFEB8C;

    /** Text: a cool off-white that reads on iron, and a muted rivet grey for labels. */
    public static final int TEXT = 0xFFEAE7E2, MUTED = 0xFFA8A4A0, MUTED_DARK = 0xFF7E7A77;
    /** Function colours. */
    public static final int GREEN = 0xFF8CC084, REDSTONE = 0xFFE5534B;

    public static final UiPalette PALETTE = new UiPalette(
            0x00000000,             // screen: none, the vanilla backdrop already dims the world
            0xF4262629,             // panel: graphite iron, almost opaque
            IRON_3,                 // card
            IRON_7,                 // border
            IRON_4,                 // divider
            TEXT,                   // text
            MUTED,                  // muted text
            BRASS,                  // accent: what turns
            IRON_3,                 // button
            IRON_5,                 // button hover
            IRON_2,                 // button pressed
            MUTED_DARK,             // disabled
            BRASS_BRIGHT,           // focus
            0x99000000,             // overlay
            GREEN,                  // success
            BRASS_BRIGHT,           // warning
            REDSTONE);              // error

    public static final UiTheme THEME = new UiTheme(PALETTE,
            new UiTokens(Insets.all(8), Insets.all(6), 4, 8, 16, Insets.symmetric(10, 5), 64, 20,
                    UiTypography.DEFAULT, new UiRadii(0, 0, 0, 0), UiMotion.DEFAULT));

    /** Rotor colour of the title plate for an accent: brass for the plain accent and "holding", else the state. */
    public static int rotor(int accent) {
        return accent == PALETTE.accent() || accent == PALETTE.success() ? BRASS_LIGHT : accent;
    }
}
