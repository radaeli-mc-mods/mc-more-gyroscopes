package com.radaeli.createmoregyroscopes.client.ui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

/** Base immediate-mode screen rebuilding one centered {@link GyroHudPanel} each frame. */
abstract class GyroHudScreen extends Screen {
    private static final int MARGIN = 6;
    private static final int SCROLL_STEP = 18;

    private final GyroHudPanel.Changes changes = new GyroHudPanel.Changes();
    private List<GyroHudPanel.Hit> hits = List.of();
    private List<GyroHudPanel.Scroll> scrolls = List.of();
    private List<GyroHudPanel.Widget> widgets = List.of();
    private GyroHudPanel.Scrollbar scrollbar;
    private int scrollOffset;
    private int maxScroll;
    private boolean draggingScrollbar;
    private double dragGrabOffset;

    protected GyroHudScreen(Component title) {
        super(title);
    }

    protected abstract GyroHudPanel build();

    protected final void resetScroll() {
        scrollOffset = 0;
        draggingScrollbar = false;
    }

    private void scrollBy(int delta) {
        scrollOffset = Math.clamp(scrollOffset + delta, 0, maxScroll);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        GyroHudPanel panel = build();
        int maxPanelHeight = Math.max(40, height - 2 * MARGIN);
        int contentHeight = panel.height(font);
        int visibleHeight = Math.min(contentHeight, maxPanelHeight);
        maxScroll = Math.max(0, contentHeight - visibleHeight);
        scrollOffset = Math.clamp(scrollOffset, 0, maxScroll);
        if (maxScroll == 0) {
            draggingScrollbar = false;
        }
        int x = (width - panel.width()) / 2;
        int y = Math.max(MARGIN, (height - visibleHeight) / 2);
        hits = panel.draw(graphics, font, x, y, maxPanelHeight, scrollOffset, draggingScrollbar, mouseX, mouseY, changes);
        scrollbar = panel.scrollbar();
        scrolls = panel.scrolls();
        widgets = panel.widgets();
        String tooltip = panel.hoveredTooltip();
        if (tooltip != null) {
            graphics.renderTooltip(font, font.split(Component.literal(tooltip), 200), mouseX, mouseY);
        } else if (!panel.hoveredItem().isEmpty()) {
            graphics.renderTooltip(font, panel.hoveredItem(), mouseX, mouseY);
        }
    }

    /** The component widgets of the last frame; the client smoke test clicks through them. */
    java.util.List<GyroHudPanel.Widget> panelWidgets() { return widgets; }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && scrollbar != null && scrollbar.containsTrack(mouseX, mouseY)) {
            if (scrollbar.containsThumb(mouseX, mouseY)) {
                dragGrabOffset = mouseY - scrollbar.thumbY();
            } else {
                dragGrabOffset = scrollbar.thumbHeight() / 2.0;
                scrollOffset = scrollbar.scrollForThumbTop(mouseY - dragGrabOffset);
            }
            draggingScrollbar = true;
            return true;
        }
        for (GyroHudPanel.Widget widget : widgets) {
            if (widget.contains(mouseX, mouseY) && widget.component().mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (GyroHudPanel.click(hits, mouseX, mouseY, button)) {
            playClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar && button == 0 && scrollbar != null && scrollbar.active()) {
            scrollOffset = scrollbar.scrollForThumbTop(mouseY - dragGrabOffset);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScrollbar && button == 0) {
            draggingScrollbar = false;
            return true;
        }
        for (GyroHudPanel.Widget widget : widgets) {
            if (widget.contains(mouseX, mouseY) && widget.component().mouseReleased(mouseX, mouseY, button)) {
                return true;
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            for (GyroHudPanel.Scroll scroll : scrolls) {
                if (!scroll.contains(mouseX, mouseY)) continue;
                (scrollY > 0 ? scroll.plus() : scroll.minus()).run();
                return true;
            }
            if (maxScroll > 0) {
                scrollBy((int) Math.round(-scrollY * SCROLL_STEP));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (maxScroll > 0) {
            int pageStep = scrollbar != null ? Math.max(SCROLL_STEP, scrollbar.visibleHeight() - 24) : SCROLL_STEP * 4;
            switch (keyCode) {
                case GLFW.GLFW_KEY_UP -> { scrollBy(-SCROLL_STEP); return true; }
                case GLFW.GLFW_KEY_DOWN -> { scrollBy(SCROLL_STEP); return true; }
                case GLFW.GLFW_KEY_PAGE_UP -> { scrollBy(-pageStep); return true; }
                case GLFW.GLFW_KEY_PAGE_DOWN -> { scrollBy(pageStep); return true; }
                case GLFW.GLFW_KEY_HOME -> { scrollOffset = 0; return true; }
                case GLFW.GLFW_KEY_END -> { scrollOffset = maxScroll; return true; }
                default -> {}
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    protected static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
