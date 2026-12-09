package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.ruilib.ui.Bounds;
import com.radaeli.ruilib.ui.Divider;
import com.radaeli.ruilib.ui.InfoBox;
import com.radaeli.ruilib.ui.Insets;
import com.radaeli.ruilib.ui.Radio;
import com.radaeli.ruilib.ui.Stepper;
import com.radaeli.ruilib.ui.UiContext;
import com.radaeli.ruilib.ui.UiPaint;
import com.radaeli.ruilib.ui.UiPalette;
import com.radaeli.ruilib.ui.UiTheme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Immediate-mode panel built on R-Ui Lib in the Aeronautics: Fly by Instruments screen language:
 * dark panel, 1 px outline, 2 px accent strip, generous breathing room around headings, and wrapped notes.
 */
public final class GyroHudPanel {
    public static final int PAD = 10;
    public static final int ROW = 13;
    private static final int HEADER_HEIGHT = 18;
    private static final int SECTION_HEIGHT = 16;
    private static final int SECTION_GAP = 10;
    private static final int BUTTON_ROW_HEIGHT = 22;
    private static final int NOTE_LINE_HEIGHT = 10;
    private static final long HIGHLIGHT_MILLIS = 2000;

    public static UiPalette palette() {
        return UiTheme.DARK.palette();
    }

    private sealed interface Line permits Header, Highlight, Section, Row, Choice, StepperLine, Buttons, Note {}

    private record Header(String title, String meta) implements Line {}
    private record Highlight(String text, int color) implements Line {}
    private record Section(String title, String info) implements Line {}
    private record Row(String label, String value, int color, Runnable action) implements Line {}
    private record Choice(String label, String note, boolean selected, boolean enabled, Runnable action) implements Line {}
    private record StepperLine(String label, String value, Runnable minus, Runnable plus) implements Line {}
    private record Buttons(List<String> labels, List<Runnable> actions, int selectedIndex) implements Line {}
    private record Note(String text) implements Line {}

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
    private final int width;
    private int accent;
    private String hoveredTooltip;
    private Scrollbar scrollbar;

    public GyroHudPanel(int width) {
        this.width = width;
        this.accent = palette().accent();
    }

    public GyroHudPanel accent(int color) {
        this.accent = color;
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

    public GyroHudPanel tooltip(String text) {
        if (!lines.isEmpty() && text != null && !text.isEmpty()) {
            tooltips.put(lines.size() - 1, text);
        }
        return this;
    }

    public int width() { return width; }
    public String hoveredTooltip() { return hoveredTooltip; }
    public List<Scroll> scrolls() { return List.copyOf(scrolls); }
    public Scrollbar scrollbar() { return scrollbar; }

    private int innerWidth() {
        return width - 2 * PAD - 2;
    }

    private static int tooltipRight(Line line, Font font, int left, int right, int inner) {
        return switch (line) {
            case StepperLine stepper -> Stepper.layout(font, UiTheme.DARK, stepperBounds(left, right, 0),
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
            default -> ROW;
        };
    }

    public int height(Font font) {
        int height = PAD;
        Line previous = null;
        for (Line line : lines) {
            if (line instanceof Section && previous != null) {
                height += SECTION_GAP;
            }
            height += lineHeight(line, font);
            previous = line;
        }
        return height + PAD - 2;
    }

    public static Scrollbar computeScrollbar(int x0, int y0, int width, int contentHeight, int maxHeight, int scrollOffset) {
        int visibleHeight = Math.min(contentHeight, Math.max(1, maxHeight));
        int maxScroll = Math.max(0, contentHeight - visibleHeight);
        int clampedScroll = Math.clamp(scrollOffset, 0, maxScroll);
        int trackWidth = 3;
        int trackX = x0 + width - 5;
        int trackY = y0 + 4;
        int trackHeight = Math.max(1, visibleHeight - 8);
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
        Scrollbar bar = computeScrollbar(x0, y0, width, contentHeight, maxHeight, scrollOffset);
        this.scrollbar = bar;
        int visibleHeight = bar.visibleHeight();
        int clampedScroll = Math.clamp(scrollOffset, 0, bar.maxScroll());

        g.fill(x0, y0, x0 + width, y0 + visibleHeight, withAlpha(palette.panel(), 0xE6));
        g.renderOutline(x0, y0, width, visibleHeight, withAlpha(palette.border(), 0xFF));
        g.fill(x0, y0, x0 + 2, y0 + visibleHeight, accent);

        int clipX0 = x0 + 2;
        int clipY0 = y0 + 1;
        int clipX1 = x0 + width - 1;
        int clipY1 = y0 + visibleHeight - 1;
        boolean clipped = bar.active();
        boolean mouseInClip = !clipped || (mouseX >= clipX0 && mouseX < clipX1 && mouseY >= clipY0 && mouseY < clipY1);
        double contentMouseX = mouseInClip && !draggingScrollbar ? mouseX : -10000;
        double contentMouseY = mouseInClip && !draggingScrollbar ? mouseY : -10000;

        int left = x0 + PAD + 2;
        int right = x0 + width - PAD;
        int inner = right - left;
        int y = y0 + PAD - clampedScroll;
        List<Hit> hits = new ArrayList<>();
        hoveredTooltip = null;
        scrolls.clear();
        Map<String, Integer> seenLabels = new HashMap<>();
        Line previous = null;

        if (clipped) {
            g.enableScissor(clipX0, clipY0, clipX1, clipY1);
        }
        try {
            for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
                Line line = lines.get(lineIndex);
                if (line instanceof Section && previous != null) {
                    y += SECTION_GAP;
                }
                String tooltip = tooltips.get(lineIndex);
                int h = lineHeight(line, font);
                if (tooltip != null && contentMouseX >= left - 4
                        && contentMouseX < tooltipRight(line, font, left, right, inner)
                        && contentMouseY >= y - 1 && contentMouseY < y + h - 1) {
                    hoveredTooltip = tooltip;
                }
                y = drawLine(line, g, font, left, right, y, contentMouseX, contentMouseY, changes, hits, seenLabels);
                previous = line;
            }
        } finally {
            if (clipped) {
                g.disableScissor();
            }
        }

        if (clipped) {
            hits = clipHits(hits, clipY0, clipY1);
            List<Scroll> clippedScrolls = clipScrolls(scrolls, clipY0, clipY1);
            scrolls.clear();
            scrolls.addAll(clippedScrolls);

            int trackColor = withAlpha(palette.border(), 0x70);
            boolean hoverBar = draggingScrollbar || bar.containsTrack(mouseX, mouseY);
            int thumbColor = hoverBar ? palette.accent() : withAlpha(palette.mutedText(), 0xCC);
            g.fill(bar.trackX(), bar.trackY(), bar.trackX() + bar.trackWidth(), bar.trackY() + bar.trackHeight(), trackColor);
            g.fill(bar.trackX(), bar.thumbY(), bar.trackX() + bar.trackWidth(), bar.thumbY() + bar.thumbHeight(), thumbColor);
        }
        return hits;
    }

    private int drawLine(Line line, GuiGraphics g, Font font, int left, int right, int y, double mouseX, double mouseY,
                         Changes changes, List<Hit> hits, Map<String, Integer> seenLabels) {
        UiPalette palette = palette();
        int inner = right - left;
        switch (line) {
            case Header header -> {
                int metaWidth = font.width(header.meta());
                g.drawString(font, fit(font, header.title(), inner - metaWidth - 6), left, y, palette.text(), false);
                g.drawString(font, header.meta(), right - metaWidth, y, palette.mutedText(), false);
                y += HEADER_HEIGHT;
            }
            case Highlight highlight -> {
                g.drawString(font, fit(font, "» " + highlight.text(), inner), left, y + 2, highlight.color(), false);
                y += ROW;
            }
            case Section section -> {
                var rule = new Divider(Divider.Orientation.HORIZONTAL, 1, null, Insets.ZERO);
                rule.layout(font, UiTheme.DARK, new Bounds(left, y - 5, right - left, 1));
                rule.render(new UiContext(g, font, UiTheme.DARK, mouseX, mouseY, 0, 0, System.nanoTime()));
                boolean info = section.info() != null;
                String heading = fit(font, section.title().toUpperCase(java.util.Locale.ROOT),
                        info ? inner - InfoBox.SIZE - 4 : inner);
                g.drawString(font, heading, left, y, palette.mutedText(), false);
                if (info) {
                    var box = new InfoBox(Component.literal(section.info()));
                    box.layout(font, UiTheme.DARK, new Bounds(left + font.width(heading) + 4, y - 1,
                            InfoBox.SIZE, InfoBox.SIZE));
                    box.render(new UiContext(g, font, UiTheme.DARK, mouseX, mouseY, 0, 0, System.nanoTime()));
                    if (box.bounds().contains(mouseX, mouseY)) hoveredTooltip = section.info();
                }
                y += SECTION_HEIGHT;
            }
            case Row row -> {
                boolean hover = row.action() != null && mouseX >= left - 4 && mouseX < right + 2
                        && mouseY >= y && mouseY < y + ROW;
                if (hover) g.fill(left - 4, y, right + 2, y + ROW, withAlpha(palette.buttonHover(), 0x80));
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
                if (hover) g.fill(left - 4, y, right + 2, y + ROW, withAlpha(palette.buttonHover(), 0x80));
                int color = !choice.enabled() ? palette.disabled() : choice.selected() ? palette.text() : palette.mutedText();
                UiPaint.radio(new UiContext(g, font, UiTheme.DARK, mouseX, mouseY, g.guiWidth(), g.guiHeight()),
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
                var context = new UiContext(g, font, UiTheme.DARK, (int) mouseX, (int) mouseY, g.guiWidth(), g.guiHeight());
                var layout = Stepper.layout(font, UiTheme.DARK, row,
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
                    int bx = left + index * (buttonWidth + gap);
                    boolean selected = index == buttons.selectedIndex();
                    boolean hover = mouseX >= bx && mouseX < bx + buttonWidth && mouseY >= by && mouseY < by + 16;
                    int bg = selected ? palette.buttonHover() : hover ? palette.buttonHover() : palette.button();
                    int border = selected ? palette.accent() : palette.border();
                    g.fill(bx, by, bx + buttonWidth, by + 16, bg);
                    g.renderOutline(bx, by, buttonWidth, 16, border);
                    String label = fit(font, buttons.labels().get(index), buttonWidth - 6);
                    g.drawString(font, label, bx + (buttonWidth - font.width(label)) / 2, by + 4,
                            selected ? palette.text() : palette.mutedText(), false);
                    hits.add(new Hit(bx, by, bx + buttonWidth, by + 16, buttons.actions().get(index)));
                }
                y += BUTTON_ROW_HEIGHT;
            }
            case Note note -> {
                List<FormattedCharSequence> wrapped = font.split(Component.literal(note.text()), inner);
                if (wrapped.isEmpty()) {
                    y += NOTE_LINE_HEIGHT + 4;
                } else {
                    int lineY = y + 2;
                    int color = withAlpha(palette.mutedText(), 0xD0);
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
