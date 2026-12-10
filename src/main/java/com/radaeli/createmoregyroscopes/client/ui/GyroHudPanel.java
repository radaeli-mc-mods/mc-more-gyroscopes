package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.ruilib.ui.Bounds;
import com.radaeli.ruilib.ui.Divider;
import com.radaeli.ruilib.ui.InfoBox;
import com.radaeli.ruilib.ui.Insets;
import com.radaeli.ruilib.ui.InventoryGrid;
import com.radaeli.ruilib.ui.ItemSlot;
import com.radaeli.ruilib.ui.Radio;
import com.radaeli.ruilib.ui.Stepper;
import com.radaeli.ruilib.ui.UiComponent;
import com.radaeli.ruilib.ui.UiContext;
import com.radaeli.ruilib.ui.UiPaint;
import com.radaeli.ruilib.ui.UiPalette;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * Immediate-mode panel built on R-Ui Lib in the mod's own {@link GyroTheme} (visual guide §12): a graphite iron plate
 * in a riveted iron frame with a lit bevel, a 2 px accent strip in the state colour, a title plate carrying a brass
 * rotor that spins with the fleet, brass section titles over thin dividers, bevelled iron keys and a brass
 * scrollbar thumb. Labels sit muted on the left, values on the right; a value that just changed flashes amber.
 */
public final class GyroHudPanel {
    public static final int PAD = 10;
    public static final int ROW = 13;
    private static final int HEADER_HEIGHT = 22;
    /** Free pixels above and below a section divider (R-Ui Lib Divider spacing). */
    private static final int DIVIDER_SPACING = 4;
    private static final int SECTION_LEAD = DIVIDER_SPACING + 1 + DIVIDER_SPACING;
    private static final int SECTION_TITLE_PAD = 2;
    private static final int SECTION_HEIGHT = SECTION_LEAD + ROW + SECTION_TITLE_PAD;
    /** The rotor glyph of the title plate, and the recess it sits in. */
    static final int ROTOR = 9;
    private static final int ROTOR_WELL = ROTOR + 2;
    private static final int KEY_HEIGHT = 16;
    private static final int BUTTON_ROW_HEIGHT = 22;
    private static final int NOTE_LINE_HEIGHT = 10;
    /** A Redstone Link frequency slot (R-Ui Lib ItemSlot) and the row that holds a pair of them. */
    static final int LINK_SLOT = 20;
    private static final int LINK_ROW = LINK_SLOT + 4;
    private static final int LINK_SLOT_GAP = 3;
    private static final long HIGHLIGHT_MILLIS = 2000;

    public static UiPalette palette() {
        return GyroTheme.PALETTE;
    }

    private sealed interface Line permits Header, Highlight, Section, Row, Choice, StepperLine, Buttons, Note, LinkSlots, Inventory {}

    private record Header(String title, String meta) implements Line {}
    private record Highlight(String text, int color) implements Line {}
    private record Section(String title, String info) implements Line {}
    private record Row(String label, String value, int color, Runnable action) implements Line {}
    private record Choice(String label, String note, boolean selected, boolean enabled, Runnable action) implements Line {}
    private record StepperLine(String label, String value, Runnable minus, Runnable plus) implements Line {}
    private record Buttons(List<String> labels, List<Runnable> actions, int selectedIndex) implements Line {}
    private record Note(String text) implements Line {}
    /** A pair of Redstone Link frequency slots with the strength now received; {@code selected} is 0, 1 or -1. */
    private record LinkSlots(String label, ItemStack first, ItemStack second, int signal, int selected,
                             String emptyHint, Runnable openFirst, Runnable openSecond) implements Line {}
    /** An R-Ui Lib inventory grid; the screen keeps it alive between frames and forwards the mouse to it. */
    private record Inventory(InventoryGrid grid) implements Line {}

    /** A live R-Ui component inside the panel and the vertical band in which it may receive the mouse. */
    public record Widget(UiComponent component, int clipY0, int clipY1) {
        public boolean contains(double x, double y) {
            return y >= clipY0 && y < clipY1 && component.bounds().contains(x, y);
        }
    }

    public record Scroll(int x0, int y0, int x1, int y1, Runnable minus, Runnable plus) {
        boolean contains(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    public record Hit(int x0, int y0, int x1, int y1, Runnable action) {
        boolean contains(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    public record Scrollbar(int trackX, int trackY, int trackWidth, int trackHeight,
                            int thumbY, int thumbHeight, int maxScroll, int visibleHeight, int contentHeight) {
        public boolean active() {
            return maxScroll > 0;
        }

        public boolean containsTrack(double x, double y) {
            return active() && x >= trackX - 3 && x <= trackX + trackWidth + 2
                    && y >= trackY && y < trackY + trackHeight;
        }

        public boolean containsThumb(double x, double y) {
            return containsTrack(x, y) && y >= thumbY && y < thumbY + thumbHeight;
        }

        public int scrollForThumbTop(double desiredThumbY) {
            int travel = trackHeight - thumbHeight;
            if (maxScroll <= 0 || travel <= 0) return 0;
            double ratio = Math.clamp((desiredThumbY - trackY) / (double) travel, 0.0, 1.0);
            return (int) Math.round(ratio * maxScroll);
        }
    }

    private final List<Line> lines = new ArrayList<>();
    private final Map<Integer, String> tooltips = new HashMap<>();
    private final List<Scroll> scrolls = new ArrayList<>();
    private final List<Widget> widgets = new ArrayList<>();
    private final int width;
    private int accent;
    private double rotorSpin;
    private String hoveredTooltip;
    private ItemStack hoveredItem = ItemStack.EMPTY;
    private Scrollbar scrollbar;

    public GyroHudPanel(int width) {
        this.width = width;
        this.accent = palette().accent();
    }

    public GyroHudPanel accent(int color) {
        this.accent = color;
        return this;
    }

    /** How fast the title-plate rotor turns, 0 (stopped) to 1 (full speed). */
    public GyroHudPanel rotor(double spin) {
        this.rotorSpin = Double.isFinite(spin) ? Math.clamp(spin, 0.0, 1.0) : 0.0;
        return this;
    }

    public GyroHudPanel header(String title, String meta) {
        lines.add(new Header(title, meta));
        return this;
    }

    public GyroHudPanel highlight(String text, int color) {
        lines.add(new Highlight(text, color));
        return this;
    }

    public GyroHudPanel section(String title) {
        lines.add(new Section(title, null));
        return this;
    }

    public GyroHudPanel section(String title, String info) {
        lines.add(new Section(title, info));
        return this;
    }

    public GyroHudPanel row(String label, String value) {
        return row(label, value, palette().text(), null);
    }

    public GyroHudPanel row(String label, String value, int color, Runnable action) {
        lines.add(new Row(label, value, color, action));
        return this;
    }

    public GyroHudPanel choice(String label, String note, boolean selected, boolean enabled, Runnable action) {
        lines.add(new Choice(label, note, selected, enabled, action));
        return this;
    }

    public GyroHudPanel stepper(String label, String value, Runnable minus, Runnable plus) {
        lines.add(new StepperLine(label, value, minus, plus));
        return this;
    }

    public GyroHudPanel buttons(List<String> labels, List<Runnable> actions) {
        return buttons(labels, actions, -1);
    }

    public GyroHudPanel buttons(List<String> labels, List<Runnable> actions, int selectedIndex) {
        lines.add(new Buttons(List.copyOf(labels), List.copyOf(actions), selectedIndex));
        return this;
    }

    public GyroHudPanel note(String text) {
        lines.add(new Note(text));
        return this;
    }

    public GyroHudPanel linkSlots(String label, ItemStack first, ItemStack second, int signal, int selected,
                                  String emptyHint, Runnable openFirst, Runnable openSecond) {
        lines.add(new LinkSlots(label, first, second, signal, selected, emptyHint, openFirst, openSecond));
        return this;
    }

    public GyroHudPanel inventory(InventoryGrid grid) {
        lines.add(new Inventory(grid));
        return this;
    }

    public GyroHudPanel tooltip(String text) {
        if (!lines.isEmpty() && text != null && !text.isEmpty()) {
            tooltips.put(lines.size() - 1, text);
        }
        return this;
    }

    public int width() { return width; }
    public String hoveredTooltip() { return hoveredTooltip; }
    public ItemStack hoveredItem() { return hoveredItem; }
    public List<Widget> widgets() { return List.copyOf(widgets); }
    public List<Scroll> scrolls() { return List.copyOf(scrolls); }
    public Scrollbar scrollbar() { return scrollbar; }

    private int innerWidth() {
        return width - 2 * PAD - 2;
    }

    private static int tooltipRight(Line line, Font font, int left, int right, int inner) {
        return switch (line) {
            case StepperLine stepper -> Stepper.layout(font, GyroTheme.THEME, stepperBounds(left, right, 0),
                    Component.literal(stepper.label()), Component.literal(stepper.value())).labelRight();
            case Row row -> left + font.width(fit(font, row.label(), inner / 2)) + 2;
            default -> right + 2;
        };
    }

    private int lineHeight(Line line, Font font) {
        return switch (line) {
            case Header ignored -> HEADER_HEIGHT;
            case Section ignored -> SECTION_HEIGHT;
            case Buttons ignored -> BUTTON_ROW_HEIGHT;
            case Note note -> Math.max(1, font.split(Component.literal(note.text()), innerWidth()).size()) * NOTE_LINE_HEIGHT + 4;
            case LinkSlots ignored -> LINK_ROW;
            case Inventory inventory -> inventory.grid().measure(font, GyroTheme.THEME, innerWidth(), 400).height() + 6;
            default -> ROW;
        };
    }

    public int height(Font font) {
        int height = PAD;
        for (Line line : lines) {
            height += lineHeight(line, font);
        }
        return height + PAD - 2;
    }

    public static Scrollbar computeScrollbar(int x0, int y0, int width, int contentHeight, int maxHeight, int scrollOffset) {
        return computeScrollbar(x0, y0, width, contentHeight, maxHeight, scrollOffset, 0);
    }

    /** {@code pinnedHeight}: the top of the panel (title plate) that stays put; the track runs below it. */
    public static Scrollbar computeScrollbar(int x0, int y0, int width, int contentHeight, int maxHeight, int scrollOffset,
                                             int pinnedHeight) {
        int visibleHeight = Math.min(contentHeight, Math.max(1, maxHeight));
        int maxScroll = Math.max(0, contentHeight - visibleHeight);
        int clampedScroll = Math.clamp(scrollOffset, 0, maxScroll);
        int trackWidth = 2;
        int trackX = x0 + width - 7;
        int trackY = y0 + 6 + pinnedHeight;
        int trackHeight = Math.max(1, visibleHeight - 12 - pinnedHeight);
        int minThumb = Math.min(16, trackHeight);
        int thumbHeight = maxScroll == 0
                ? trackHeight
                : Math.clamp((int) Math.round((double) visibleHeight / contentHeight * trackHeight), minThumb, trackHeight);
        int travel = Math.max(0, trackHeight - thumbHeight);
        int thumbY = maxScroll == 0 || travel == 0
                ? trackY
                : trackY + (int) Math.round((double) clampedScroll / maxScroll * travel);
        return new Scrollbar(trackX, trackY, trackWidth, trackHeight, thumbY, thumbHeight,
                maxScroll, visibleHeight, contentHeight);
    }

    static List<Hit> clipHits(List<Hit> hits, int clipY0, int clipY1) {
        List<Hit> clipped = new ArrayList<>(hits.size());
        for (Hit hit : hits) {
            int y0 = Math.max(hit.y0(), clipY0);
            int y1 = Math.min(hit.y1(), clipY1);
            if (y0 < y1) {
                clipped.add(new Hit(hit.x0(), y0, hit.x1(), y1, hit.action()));
            }
        }
        return clipped;
    }

    static List<Scroll> clipScrolls(List<Scroll> scrolls, int clipY0, int clipY1) {
        List<Scroll> clipped = new ArrayList<>(scrolls.size());
        for (Scroll scroll : scrolls) {
            int y0 = Math.max(scroll.y0(), clipY0);
            int y1 = Math.min(scroll.y1(), clipY1);
            if (y0 < y1) {
                clipped.add(new Scroll(scroll.x0(), y0, scroll.x1(), y1, scroll.minus(), scroll.plus()));
            }
        }
        return clipped;
    }

    public List<Hit> draw(GuiGraphics g, Font font, int x0, int y0, double mouseX, double mouseY, Changes changes) {
        return draw(g, font, x0, y0, Integer.MAX_VALUE, 0, false, mouseX, mouseY, changes);
    }

    public List<Hit> draw(GuiGraphics g, Font font, int x0, int y0, int maxHeight, int scrollOffset,
                          boolean draggingScrollbar, double mouseX, double mouseY, Changes changes) {
        UiPalette palette = palette();
        int contentHeight = height(font);
        // The title plate and the status line under it stay pinned; only the lines after them scroll.
        int pinnedCount = 0;
        int pinnedHeight = 0;
        while (pinnedCount < lines.size() && (pinnedCount == 0 ? lines.get(0) instanceof Header
                : lines.get(pinnedCount) instanceof Highlight)) {
            pinnedHeight += lineHeight(lines.get(pinnedCount), font);
            pinnedCount++;
        }
        if (pinnedCount > 0) pinnedHeight += PAD;
        Scrollbar bar = computeScrollbar(x0, y0, width, contentHeight, maxHeight, scrollOffset, pinnedHeight);
        this.scrollbar = bar;
        int visibleHeight = bar.visibleHeight();
        int clampedScroll = Math.clamp(scrollOffset, 0, bar.maxScroll());

        frame(g, x0, y0, width, visibleHeight, accent);

        int clipX0 = x0 + 4;
        int clipY0 = pinnedCount > 0 ? y0 + pinnedHeight - 2 : y0 + 2;
        int clipX1 = x0 + width - 2;
        int clipY1 = y0 + visibleHeight - 2;
        boolean clipped = bar.active();
        boolean mouseInClip = !clipped || (mouseX >= clipX0 && mouseX < clipX1 && mouseY >= clipY0 && mouseY < clipY1);
        double contentMouseX = mouseInClip && !draggingScrollbar ? mouseX : -10000;
        double contentMouseY = mouseInClip && !draggingScrollbar ? mouseY : -10000;

        int left = x0 + PAD + 2;
        int right = x0 + width - PAD;
        int inner = right - left;
        int y = y0 + PAD;
        List<Hit> hits = new ArrayList<>();
        List<Hit> pinnedHits = new ArrayList<>();
        hoveredTooltip = null;
        hoveredItem = ItemStack.EMPTY;
        scrolls.clear();
        widgets.clear();
        Map<String, Integer> seenLabels = new HashMap<>();

        for (int lineIndex = 0; lineIndex < pinnedCount; lineIndex++) {
            Line line = lines.get(lineIndex);
            String tooltip = tooltips.get(lineIndex);
            int h = lineHeight(line, font);
            if (tooltip != null && !draggingScrollbar && mouseX >= left - 4 && mouseX < tooltipRight(line, font, left, right, inner)
                    && mouseY >= y - 1 && mouseY < y + h - 1) {
                hoveredTooltip = tooltip;
            }
            y = drawLine(line, g, font, left, right, y, mouseX, mouseY, changes, pinnedHits, seenLabels);
        }
        y -= clampedScroll;

        if (clipped) {
            g.enableScissor(clipX0, clipY0, clipX1, clipY1);
        }
        try {
            for (int lineIndex = pinnedCount; lineIndex < lines.size(); lineIndex++) {
                Line line = lines.get(lineIndex);
                String tooltip = tooltips.get(lineIndex);
                int h = lineHeight(line, font);
                // A section's tooltip belongs to its title, not to the divider space above it.
                int textTop = line instanceof Section ? y + SECTION_LEAD : y;
                if (tooltip != null && contentMouseX >= left - 4
                        && contentMouseX < tooltipRight(line, font, left, right, inner)
                        && contentMouseY >= textTop - 1 && contentMouseY < y + h - 1) {
                    hoveredTooltip = tooltip;
                }
                y = drawLine(line, g, font, left, right, y, contentMouseX, contentMouseY, changes, hits, seenLabels);
            }
        } finally {
            if (clipped) {
                g.disableScissor();
            }
        }

        List<Widget> bounded = new ArrayList<>(widgets.size());
        for (Widget widget : widgets) {
            bounded.add(clipped ? new Widget(widget.component(), clipY0, clipY1) : widget);
        }
        widgets.clear();
        widgets.addAll(bounded);

        if (clipped) {
            hits = clipHits(hits, clipY0, clipY1);
            List<Scroll> clippedScrolls = clipScrolls(scrolls, clipY0, clipY1);
            scrolls.clear();
            scrolls.addAll(clippedScrolls);

            int trackColor = GyroTheme.VOID;
            boolean hoverBar = draggingScrollbar || bar.containsTrack(mouseX, mouseY);
            int thumbColor = hoverBar ? GyroTheme.BRASS_BRIGHT : GyroTheme.BRASS;
            g.fill(bar.trackX(), bar.trackY(), bar.trackX() + bar.trackWidth(), bar.trackY() + bar.trackHeight(), trackColor);
            g.fill(bar.trackX(), bar.thumbY(), bar.trackX() + bar.trackWidth(), bar.thumbY() + bar.thumbHeight(), thumbColor);
        }
        pinnedHits.addAll(hits);
        return pinnedHits;
    }

    private int drawLine(Line line, GuiGraphics g, Font font, int left, int right, int y, double mouseX, double mouseY,
                         Changes changes, List<Hit> hits, Map<String, Integer> seenLabels) {
        UiPalette palette = palette();
        int inner = right - left;
        switch (line) {
            case Header header -> {
                // Title plate: a lighter strip of iron across the frame, closed by a brass rule, with the rotor
                // well before the title. The rotor turns with the fleet and takes the state colour on a fault.
                int plateTop = y - PAD + 2;
                int plateBottom = y + HEADER_HEIGHT - 7;
                g.fill(left - PAD + 2, plateTop, right + PAD - 2, plateBottom, GyroTheme.IRON_3);
                g.fill(left - PAD + 2, plateTop, right + PAD - 2, plateTop + 1, GyroTheme.IRON_6);
                g.fill(left - PAD + 2, plateBottom, right + PAD - 2, plateBottom + 1, GyroTheme.BRASS_SHADE);
                g.fill(left - PAD + 2, plateBottom + 1, right + PAD - 2, plateBottom + 2, GyroTheme.BRASS_DARK);
                int wellTop = (plateTop + plateBottom - ROTOR_WELL) / 2;
                rotorGlyph(g, left - 1, wellTop, accent, rotorSpin);
                int titleLeft = left + ROTOR_WELL + 3;
                int textY = (plateTop + plateBottom - 8) / 2 + 1;
                int metaWidth = font.width(header.meta());
                g.drawString(font, fit(font, header.title(), right - titleLeft - metaWidth - 6), titleLeft, textY,
                        palette.text(), true);
                g.drawString(font, header.meta(), right - metaWidth, textY, palette.mutedText(), false);
                y += HEADER_HEIGHT;
            }
            case Highlight highlight -> {
                g.drawString(font, fit(font, "» " + highlight.text(), inner), left, y + 2, highlight.color(), false);
                y += ROW;
            }
            case Section section -> {
                // R-Ui Lib's horizontal divider; its spacing holds the room above and below the rule.
                var rule = new Divider(Divider.Orientation.HORIZONTAL, 1, null, Insets.symmetric(0, DIVIDER_SPACING));
                rule.layout(font, GyroTheme.THEME, new Bounds(left, y, right - left, SECTION_LEAD));
                rule.render(new UiContext(g, font, GyroTheme.THEME, mouseX, mouseY, 0, 0, System.nanoTime()));
                y += SECTION_LEAD;
                boolean info = section.info() != null;
                String heading = fit(font, section.title().toUpperCase(java.util.Locale.ROOT),
                        info ? inner - InfoBox.SIZE - 4 : inner);
                g.drawString(font, heading, left, y + 1, GyroTheme.BRASS, false);
                if (info) {
                    var box = new InfoBox(Component.literal(section.info()));
                    box.layout(font, GyroTheme.THEME, new Bounds(left + font.width(heading) + 4, y - 1,
                            InfoBox.SIZE, InfoBox.SIZE));
                    box.render(new UiContext(g, font, GyroTheme.THEME, mouseX, mouseY, 0, 0, System.nanoTime()));
                    if (box.bounds().contains(mouseX, mouseY)) hoveredTooltip = section.info();
                }
                y += ROW + SECTION_TITLE_PAD;
            }
            case Row row -> {
                boolean hover = row.action() != null && mouseX >= left - 4 && mouseX < right + 2
                        && mouseY >= y && mouseY < y + ROW;
                if (hover) rowHover(g, left, right, y);
                int occurrence = seenLabels.merge(row.label(), 1, Integer::sum);
                float changed = changes == null ? 0 : changes.intensity(row.label() + "#" + occurrence, row.value());
                if (changed > 0) g.fill(left - 5, y + 2, left - 3, y + 10, withAlpha(palette.warning(), (int) (0xFF * changed)));
                String label = fit(font, row.label(), inner / 2);
                g.drawString(font, label, left, y + 2, palette.mutedText(), false);
                int valueLeft = left + font.width(label) + 6;
                String value = fit(font, row.value(), right - valueLeft);
                g.drawString(font, value, right - font.width(value), y + 2, lerp(row.color(), palette.warning(), changed), false);
                if (row.action() != null) hits.add(new Hit(left - 4, y, right + 2, y + ROW, row.action()));
                y += ROW;
            }
            case Choice choice -> {
                boolean hover = choice.enabled() && choice.action() != null && mouseX >= left - 4
                        && mouseX < right + 2 && mouseY >= y && mouseY < y + ROW;
                if (hover) rowHover(g, left, right, y);
                int color = !choice.enabled() ? palette.disabled() : choice.selected() ? palette.text() : palette.mutedText();
                UiPaint.radio(new UiContext(g, font, GyroTheme.THEME, mouseX, mouseY, g.guiWidth(), g.guiHeight()),
                        new Bounds(left, y + 2, Radio.INDICATOR, Radio.INDICATOR), choice.selected(), hover,
                        choice.enabled(), false);
                int labelLeft = left + Radio.INDICATOR + 4;
                String note = fit(font, choice.note(), (right - labelLeft) / 2);
                int noteWidth = font.width(note);
                g.drawString(font, fit(font, choice.label(), right - labelLeft - noteWidth - 6), labelLeft, y + 2, color, false);
                g.drawString(font, note, right - noteWidth, y + 2,
                        choice.enabled() ? palette.mutedText() : palette.disabled(), false);
                if (choice.enabled() && choice.action() != null) {
                    hits.add(new Hit(left - 4, y, right + 2, y + ROW, choice.action()));
                }
                y += ROW;
            }
            case StepperLine stepper -> {
                Bounds row = stepperBounds(left, right, y);
                var context = new UiContext(g, font, GyroTheme.THEME, (int) mouseX, (int) mouseY, g.guiWidth(), g.guiHeight());
                var layout = Stepper.layout(font, GyroTheme.THEME, row,
                        Component.literal(stepper.label()), Component.literal(stepper.value()));
                Stepper.paint(context, row, Component.literal(stepper.label()),
                        Component.literal(stepper.value()), true, 0);
                int slack = Stepper.ARROW_SLACK;
                hits.add(new Hit(layout.minus().x() - slack, y, layout.minus().right() + slack, y + ROW, stepper.minus()));
                hits.add(new Hit(layout.plus().x() - slack, y, layout.plus().right() + slack, y + ROW, stepper.plus()));
                scrolls.add(new Scroll(left - 4, y, right + 3, y + ROW, stepper.minus(), stepper.plus()));
                y += ROW;
            }
            case Buttons buttons -> {
                int by = y + 3;
                int gap = 4;
                int count = buttons.labels().size();
                int buttonWidth = (inner - gap * (count - 1)) / Math.max(1, count);
                for (int index = 0; index < count; index++) {
                    // The last key takes the pixels the integer division left over, so the row ends flush.
                    int bx = left + index * (buttonWidth + gap);
                    int bw = index == count - 1 ? right - bx : buttonWidth;
                    boolean selected = index == buttons.selectedIndex();
                    boolean hover = mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + KEY_HEIGHT;
                    key(g, font, bx, by, bw, KEY_HEIGHT, buttons.labels().get(index), hover, selected);
                    hits.add(new Hit(bx, by, bx + bw, by + KEY_HEIGHT, buttons.actions().get(index)));
                }
                y += BUTTON_ROW_HEIGHT;
            }
            case LinkSlots links -> {
                var context = new UiContext(g, font, GyroTheme.THEME, mouseX, mouseY, g.guiWidth(), g.guiHeight());
                int slotY = y + (LINK_ROW - LINK_SLOT) / 2;
                int secondX = right - LINK_SLOT;
                int firstX = secondX - LINK_SLOT_GAP - LINK_SLOT;
                String power = Integer.toString(links.signal());
                int powerWidth = font.width(power);
                int powerX = firstX - 6 - powerWidth;
                g.drawString(font, fit(font, links.label(), powerX - left - 6), left, y + (LINK_ROW - 8) / 2 + 1,
                        palette.mutedText(), false);
                g.drawString(font, power, powerX, y + (LINK_ROW - 8) / 2 + 1,
                        links.signal() > 0 ? GyroTheme.BRASS_BRIGHT : palette.disabled(), false);
                ItemStack[] stacks = {links.first(), links.second()};
                int[] xs = {firstX, secondX};
                Runnable[] actions = {links.openFirst(), links.openSecond()};
                for (int index = 0; index < 2; index++) {
                    var slot = new ItemSlot(stacks[index]);
                    slot.setPreferredSize(LINK_SLOT, LINK_SLOT);
                    slot.setDropTargetActive(links.selected() == index);
                    slot.layout(font, GyroTheme.THEME, new Bounds(xs[index], slotY, LINK_SLOT, LINK_SLOT));
                    slot.render(context);
                    if (slot.bounds().contains(mouseX, mouseY)) {
                        if (stacks[index].isEmpty()) {
                            hoveredTooltip = links.emptyHint();
                        } else {
                            hoveredItem = stacks[index];
                        }
                    }
                    hits.add(new Hit(xs[index], slotY, xs[index] + LINK_SLOT, slotY + LINK_SLOT, actions[index]));
                }
                y += LINK_ROW;
            }
            case Inventory inventory -> {
                var grid = inventory.grid();
                int gridHeight = grid.measure(font, GyroTheme.THEME, inner, 400).height();
                int gridWidth = Math.min(inner, grid.measure(font, GyroTheme.THEME, inner, 400).width());
                grid.layout(font, GyroTheme.THEME,
                        new Bounds(left + (inner - gridWidth) / 2, y + 3, gridWidth, gridHeight));
                grid.render(new UiContext(g, font, GyroTheme.THEME, mouseX, mouseY, g.guiWidth(), g.guiHeight()));
                ItemStack hovered = grid.itemTooltipAt(mouseX, mouseY);
                if (hovered != null && !hovered.isEmpty()) {
                    hoveredItem = hovered;
                }
                widgets.add(new Widget(grid, Integer.MIN_VALUE, Integer.MAX_VALUE));
                y += gridHeight + 6;
            }
            case Note note -> {
                List<FormattedCharSequence> wrapped = font.split(Component.literal(note.text()), inner);
                if (wrapped.isEmpty()) {
                    y += NOTE_LINE_HEIGHT + 4;
                } else {
                    int lineY = y + 2;
                    int color = GyroTheme.MUTED_DARK;
                    for (FormattedCharSequence seq : wrapped) {
                        g.drawString(font, seq, left, lineY, color, false);
                        lineY += NOTE_LINE_HEIGHT;
                    }
                    y += wrapped.size() * NOTE_LINE_HEIGHT + 4;
                }
            }
        }
        return y;
    }

    private static void rowHover(GuiGraphics g, int left, int right, int y) {
        g.fill(left - 4, y, right + 2, y + ROW, withAlpha(GyroTheme.IRON_5, 0x90));
        g.fill(left - 4, y, left - 3, y + ROW, GyroTheme.BRASS_SHADE);
    }

    /**
     * The panel body: a graphite iron plate in a riveted iron frame. The outer pixel is the dark edge; inside it a
     * bevel lit from the top left like the blocks (guide §7), then the 2 px accent strip down the left in the
     * state colour, and a rivet head in each corner, as on the armoured slab housing.
     */
    static void frame(GuiGraphics g, int x0, int y0, int width, int height, int accent) {
        int x1 = x0 + width, y1 = y0 + height;
        g.fill(x0, y0, x1, y1, GyroTheme.PALETTE.panel());
        g.renderOutline(x0, y0, width, height, GyroTheme.IRON_1);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, GyroTheme.IRON_9);          // lit top
        g.fill(x0 + 1, y0 + 2, x0 + 2, y1 - 1, GyroTheme.IRON_8);          // lit left
        g.fill(x0 + 2, y1 - 2, x1 - 1, y1 - 1, GyroTheme.IRON_2);          // shaded bottom
        g.fill(x1 - 2, y0 + 2, x1 - 1, y1 - 2, GyroTheme.IRON_3);          // shaded right
        g.fill(x0 + 2, y0 + 2, x0 + 4, y1 - 2, accent);
        rivet(g, x1 - 6, y0 + 3);
        rivet(g, x1 - 6, y1 - 6);
        rivet(g, x0 + 6, y1 - 6);
    }

    /** A 3 px rivet head: lit pixel top-left, lower body, dark seat bottom-right. */
    private static void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 2, y + 2, GyroTheme.RIVET_LOW);
        g.fill(x, y, x + 1, y + 1, GyroTheme.RIVET);
        g.fill(x + 1, y + 2, x + 3, y + 3, GyroTheme.IRON_1);
        g.fill(x + 2, y + 1, x + 3, y + 2, GyroTheme.IRON_1);
    }

    /**
     * An iron key: lit top edge, shaded bottom, iron outline that turns brass under the mouse. {@code lit} draws it
     * pressed in (the chosen option): recessed face, brass edge and a brass label.
     */
    static void key(GuiGraphics g, Font font, int x, int y, int width, int height, String text, boolean hover,
                    boolean lit) {
        g.fill(x, y, x + width, y + height, lit ? GyroTheme.IRON_2 : hover ? GyroTheme.IRON_5 : GyroTheme.IRON_4);
        g.fill(x + 1, y + 1, x + width - 1, y + 2, lit ? GyroTheme.VOID : GyroTheme.IRON_8);
        g.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, lit ? GyroTheme.IRON_5 : GyroTheme.IRON_2);
        g.renderOutline(x, y, width, height, lit ? GyroTheme.BRASS : hover ? GyroTheme.BRASS_LIGHT : GyroTheme.IRON_1);
        String label = fit(font, text, width - 6);
        g.drawString(font, label, x + (width - font.width(label)) / 2, y + (height - 8) / 2 + (lit ? 1 : 0),
                lit ? GyroTheme.BRASS_BRIGHT : hover ? GyroTheme.TEXT : GyroTheme.MUTED, false);
    }

    /** Chamfered 9 px rotor rim seen from above, the shape of the rotor on every gyro (guide §3). */
    private static final String[] ROTOR_RIM = {
            "..#####..",
            ".#.....#.",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            ".#.....#.",
            "..#####.."};
    private static final int[][] RIM_PIXELS = rimPixels();

    private static int[][] rimPixels() {
        List<int[]> pixels = new ArrayList<>();
        for (int row = 0; row < ROTOR; row++) {
            for (int col = 0; col < ROTOR; col++) {
                if (ROTOR_RIM[row].charAt(col) == '#') pixels.add(new int[] {col, row});
            }
        }
        // Order the rim clockwise so the balancing mark can travel around it.
        pixels.sort(java.util.Comparator.comparingDouble(p -> Math.atan2(p[1] - 4, p[0] - 4)));
        return pixels.toArray(int[][]::new);
    }

    /**
     * The title-plate rotor in its dark well: brass rim lit top-left, spokes, iron hub and a dark balancing mark
     * that runs around the rim at {@code spin} (0..1) of full speed, so the screen shows the gyro working.
     */
    static void rotorGlyph(GuiGraphics g, int x, int y, int accent, double spin) {
        g.fill(x, y, x + ROTOR_WELL, y + ROTOR_WELL, GyroTheme.VOID);
        g.fill(x, y + ROTOR_WELL - 1, x + ROTOR_WELL, y + ROTOR_WELL, GyroTheme.IRON_6);
        int ox = x + 1, oy = y + 1;
        int rim = GyroTheme.rotor(accent);
        int rimShade = lerp(rim, GyroTheme.BRASS_DARK, 0.45f);
        double turns = spin <= 0 ? 0 : (System.currentTimeMillis() % 100_000L) / 1000.0 * (0.4 + 1.6 * spin);
        int count = RIM_PIXELS.length;
        int mark = (int) Math.floor(turns * count) % count;
        for (int index = 0; index < count; index++) {
            int[] p = RIM_PIXELS[index];
            boolean lit = p[0] + p[1] < ROTOR;
            int color = lit ? rim : rimShade;
            int distance = Math.floorMod(index - mark, count);
            if (distance <= 1) color = GyroTheme.BRASS_DARK;
            g.fill(ox + p[0], oy + p[1], ox + p[0] + 1, oy + p[1] + 1, color);
        }
        // Spokes alternate between "+" and "x" every eighth of a turn, so the hub reads as turning too.
        boolean diagonal = ((int) Math.floor(turns * 8)) % 2 == 1;
        int spoke = lerp(rim, GyroTheme.BRASS_SHADE, 0.3f);
        for (int step = 2; step <= 3; step++) {
            if (diagonal) {
                if (step == 3) continue; // the diagonal at 3 px would sit on the chamfered rim
                dot(g, ox + 4 - step, oy + 4 - step, spoke);
                dot(g, ox + 4 + step, oy + 4 + step, spoke);
                dot(g, ox + 4 + step, oy + 4 - step, spoke);
                dot(g, ox + 4 - step, oy + 4 + step, spoke);
            } else {
                dot(g, ox + 4, oy + 4 - step, spoke);
                dot(g, ox + 4, oy + 4 + step, spoke);
                dot(g, ox + 4 - step, oy + 4, spoke);
                dot(g, ox + 4 + step, oy + 4, spoke);
            }
        }
        g.fill(ox + 3, oy + 3, ox + 6, oy + 6, GyroTheme.IRON_8);
        dot(g, ox + 3, oy + 3, GyroTheme.IRON_9);
        dot(g, ox + 4, oy + 4, GyroTheme.VOID);
    }

    private static void dot(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 1, y + 1, color);
    }

    private static Bounds stepperBounds(int left, int right, int y) {
        return new Bounds(left, y, right - left, ROW - 1);
    }

    public static boolean click(List<Hit> hits, double x, double y, int button) {
        if (button != 0) {
            return false;
        }
        for (Hit hit : hits) {
            if (hit.contains(x, y) && hit.action() != null) {
                hit.action().run();
                return true;
            }
        }
        return false;
    }

    static String fit(Font font, String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        String ellipsis = "…";
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width(ellipsis))) + ellipsis;
    }

    public static int withAlpha(int argb, int alpha) {
        return (alpha & 0xFF) << 24 | (argb & 0xFFFFFF);
    }

    static int lerp(int from, int to, float t) {
        if (t <= 0) return from;
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= Math.round(a + (b - a) * t) << shift;
        }
        return result;
    }

    public static final class Changes {
        private final Map<String, String> values = new HashMap<>();
        private final Map<String, Long> changedAt = new HashMap<>();

        float intensity(String key, String value) {
            long now = System.currentTimeMillis();
            String previous = values.put(key, value);
            if (previous != null && !previous.equals(value)) {
                changedAt.put(key, now);
            }
            Long at = changedAt.get(key);
            if (at == null) return 0;
            float remaining = 1 - (now - at) / (float) HIGHLIGHT_MILLIS;
            if (remaining <= 0) changedAt.remove(key);
            return Math.max(0, remaining);
        }
    }
}
