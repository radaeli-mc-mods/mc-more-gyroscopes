package com.radaeli.createmoregyroscopes.client.ui;

import com.radaeli.ruilib.ui.Bounds;
import com.radaeli.ruilib.ui.UiComponent;
import com.radaeli.ruilib.ui.UiContext;
import com.radaeli.ruilib.ui.UiScreen;
import com.radaeli.ruilib.ui.UiSize;
import com.radaeli.ruilib.ui.UiTheme;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * Base immediate-mode screen rebuilding one centered {@link GyroHudPanel} each frame. It is an R-Ui Lib
 * {@link UiScreen}, so the live components of the panel (frequency slots, inventory) get the library's own
 * pick up and drop, keyboard focus and JEI ghost drag.
 */
abstract class GyroHudScreen extends UiScreen {
    private static final int MARGIN = 6;
    private static final int SCROLL_STEP = 18;

    private final GyroHudPanel.Changes changes = new GyroHudPanel.Changes();
    private List<GyroHudPanel.Hit> hits = List.of();
    private List<GyroHudPanel.Scroll> scrolls = List.of();
    private List<GyroHudPanel.Widget> widgets = List.of();
    private GyroHudPanel.Scrollbar scrollbar;
    private Bounds panelBounds = Bounds.EMPTY;
    private String hoveredTooltip;
    private ItemStack hoveredItem = ItemStack.EMPTY;
    private int scrollOffset;
    private int maxScroll;
    private boolean draggingScrollbar;
    private double dragGrabOffset;

    protected GyroHudScreen(Component title) {
        this(title, new PanelRoot());
    }

    private GyroHudScreen(Component title, PanelRoot root) {
        super(title, root, GyroTheme.THEME);
        root.screen = this;
    }

    protected abstract GyroHudPanel build();

    /** Where the panel was drawn in the last frame. */
    protected final Bounds panelBounds() {
        return panelBounds;
    }

    protected final void resetScroll() {
        scrollOffset = 0;
        draggingScrollbar = false;
    }

    private void scrollBy(int delta) {
        scrollOffset = Math.clamp(scrollOffset + delta, 0, maxScroll);
    }

    private void drawPanel(GuiGraphics graphics, double mouseX, double mouseY) {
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
        panelBounds = new Bounds(x, y, panel.width(), visibleHeight);
        hits = panel.draw(graphics, font, x, y, maxPanelHeight, scrollOffset, draggingScrollbar, mouseX, mouseY, changes);
        scrollbar = panel.scrollbar();
        scrolls = panel.scrolls();
        widgets = panel.widgets();
        hoveredTooltip = panel.hoveredTooltip();
        hoveredItem = panel.hoveredItem();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hoveredTooltip != null) {
            graphics.renderTooltip(font, font.split(Component.literal(hoveredTooltip), 200), mouseX, mouseY);
        } else if (!hoveredItem.isEmpty()) {
            graphics.renderTooltip(font, hoveredItem, mouseX, mouseY);
        }
    }

    /** The component widgets of the last frame; the client smoke test drives them. */
    List<GyroHudPanel.Widget> panelWidgets() { return widgets; }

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

    /**
     * The whole screen as one R-Ui component: it draws the panel, takes the clicks on its painted rows and exposes
     * the panel's live components to the toolkit.
     */
    private static final class PanelRoot extends UiComponent {
        private GyroHudScreen screen;

        @Override
        protected UiSize measureIntrinsic(Font font, UiTheme theme, int maxWidth, int maxHeight) {
            return new UiSize(maxWidth, maxHeight);
        }

        @Override
        public void render(UiContext context) {
            screen.drawPanel(context.graphics(), context.mouseX(), context.mouseY());
        }

        @Override
        public UiComponent hitTest(double mouseX, double mouseY) {
            for (GyroHudPanel.Widget widget : screen.widgets) {
                if (widget.contains(mouseX, mouseY)) {
                    UiComponent hit = widget.component().hitTest(mouseX, mouseY);
                    if (hit != null) {
                        return hit;
                    }
                }
            }
            return super.hitTest(mouseX, mouseY);
        }

        @Override
        public void visitComponents(Consumer<UiComponent> visitor) {
            visitor.accept(this);
            screen.widgets.forEach(widget -> widget.component().visitComponents(visitor));
        }

        @Override
        public void visitFocusable(Consumer<UiComponent> visitor) {
            screen.widgets.forEach(widget -> widget.component().visitFocusable(visitor));
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            GyroHudPanel.Scrollbar bar = screen.scrollbar;
            if (button == 0 && bar != null && bar.containsTrack(mouseX, mouseY)) {
                if (bar.containsThumb(mouseX, mouseY)) {
                    screen.dragGrabOffset = mouseY - bar.thumbY();
                } else {
                    screen.dragGrabOffset = bar.thumbHeight() / 2.0;
                    screen.scrollOffset = bar.scrollForThumbTop(mouseY - screen.dragGrabOffset);
                }
                screen.draggingScrollbar = true;
                return true;
            }
            if (GyroHudPanel.click(screen.hits, mouseX, mouseY, button)) {
                playClick();
                return true;
            }
            return false;
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
            GyroHudPanel.Scrollbar bar = screen.scrollbar;
            if (screen.draggingScrollbar && button == 0 && bar != null && bar.active()) {
                screen.scrollOffset = bar.scrollForThumbTop(mouseY - screen.dragGrabOffset);
                return true;
            }
            return false;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (button == 0) {
                screen.draggingScrollbar = false;
            }
            return true;
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (scrollY == 0) {
                return false;
            }
            for (GyroHudPanel.Scroll scroll : screen.scrolls) {
                if (!scroll.contains(mouseX, mouseY)) continue;
                (scrollY > 0 ? scroll.plus() : scroll.minus()).run();
                return true;
            }
            if (screen.maxScroll > 0) {
                screen.scrollBy((int) Math.round(-scrollY * SCROLL_STEP));
                return true;
            }
            return false;
        }
    }
}
