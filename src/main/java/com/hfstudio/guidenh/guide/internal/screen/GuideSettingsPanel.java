package com.hfstudio.guidenh.guide.internal.screen;

import static com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.ACCENT;
import static com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.BORDER;
import static com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.DIVIDER;
import static com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.MUTED;
import static com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.TEXT;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;

import com.hfstudio.guidenh.client.hotkey.OpenGuideHomeHotkey;
import com.hfstudio.guidenh.client.hotkey.OpenGuideHotkey;
import com.hfstudio.guidenh.config.ModConfig;
import com.hfstudio.guidenh.guide.document.LytRect;
import com.hfstudio.guidenh.guide.internal.GuidebookText;
import com.hfstudio.guidenh.guide.internal.editor.gui.SceneEditorVerticalScrollbar;
import com.hfstudio.guidenh.guide.internal.editor.gui.SceneEditorVerticalScrollbar.Thumb;
import com.hfstudio.guidenh.guide.internal.input.GuideKeyBindingSupport;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;
import com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.Button;
import com.hfstudio.guidenh.guide.internal.ui.GuideSliderRenderer;
import com.hfstudio.guidenh.guide.internal.util.SmoothFloatState;
import com.hfstudio.guidenh.guide.render.VanillaRenderContext;

public class GuideSettingsPanel extends Gui {

    public static final int LANGUAGE = 10;
    private static final int FULL = 11, NARROW = 12, PIN = 13, SCENE = 14, HOME_KEY = 15, ITEM_KEY = 16, SLIDER = 17;
    private static final int CONTENT_HEIGHT = 254;
    private static final int MIN_NAV_WIDTH = GuideNavBar.MIN_DYNAMIC_OPEN_WIDTH;

    private final List<Option> options = new ArrayList<>();
    private final Scrollbar optionsScroll = new Scrollbar();
    private final Scrollbar previewScroll = new Scrollbar();
    private final VanillaRenderContext clip = new VanillaRenderContext(LytRect.empty(), 0);
    private LytRect viewport = LytRect.empty(), preview = LytRect.empty();
    private int scroll, screenWidth;
    private float zoom = ModConfig.ui.contentZoom;
    private float margin = ModConfig.ui.fullWidthNarrowReadingMarginRatio;
    private boolean narrow = margin > 0;
    private boolean fullWidth = ModConfig.ui.fullWidth;
    private boolean pinned = ModConfig.ui.guideNavigationPinned;
    private boolean sceneZoom = ModConfig.ui.sceneWheelZoom;
    private int navWidth = ModConfig.ui.guideNavigationWidth;
    private int homeKey = OpenGuideHomeHotkey.getHotkey()
        .getKeyCode();
    private int itemKey = OpenGuideHotkey.getHotkey()
        .getKeyCode();
    private int editingKey;
    private Slider marginSlider;

    public GuideSettingsPanel() {
        if (!narrow) margin = 0.15f;
    }

    public void layout(List<GuiButton> buttons, LytRect area, int screenWidth, String languageName) {
        this.screenWidth = screenWidth;
        int split = area.width() / 2;
        viewport = new LytRect(area.x(), area.y(), split - 5, area.height());
        preview = new LytRect(area.x() + split + 7, area.y(), area.width() - split - 7, area.height());
        releaseScrollbar();
        optionsScroll.layout(viewport, CONTENT_HEIGHT);
        scroll = optionsScroll.visual.rounded();
        cancelBinding();
        options.clear();
        options.add(new Option(LANGUAGE, 0, 18, GuidebookText.GuideSettingsLanguageValue.text(languageName)));
        options.add(new Toggle(FULL, 34, text("full_width"), () -> fullWidth));
        options.add(new Slider(62, 50, 300, Math.round(zoom * 100), value -> zoom = value / 100f));
        options.add(new Toggle(NARROW, 75, GuidebookText.GuideSettingsNarrow.text(), () -> narrow));
        marginSlider = new Slider(102, 1, 45, Math.round(margin * 100), value -> margin = value / 100f);
        marginSlider.enabled = narrow;
        options.add(marginSlider);
        options.add(new Toggle(PIN, 128, GuidebookText.GuideSettingsPinNavigation.text(), () -> pinned));
        int maxWidth = Math.max(MIN_NAV_WIDTH, screenWidth - 60);
        int current = navWidth == 0 ? 0 : Math.max(1, navWidth - MIN_NAV_WIDTH + 1);
        options.add(
            new Slider(
                156,
                0,
                maxWidth - MIN_NAV_WIDTH + 1,
                current,
                value -> navWidth = value == 0 ? 0 : MIN_NAV_WIDTH + value - 1));
        options.add(new Toggle(SCENE, 182, text("wheel_zoom"), () -> sceneZoom));
        options.add(new KeyButton(HOME_KEY, 214, text("press_in_game")));
        options.add(new KeyButton(ITEM_KEY, 234, text("hold_on_item")));
        buttons.addAll(options);
    }

    public void change(GuiButton button) {
        switch (button.id) {
            case FULL -> fullWidth = !fullWidth;
            case NARROW -> {
                narrow = !narrow;
                marginSlider.enabled = narrow;
            }
            case PIN -> pinned = !pinned;
            case SCENE -> sceneZoom = !sceneZoom;
            case HOME_KEY, ITEM_KEY -> {
                optionsScroll.stop();
                editingKey = button.id;
            }
            case SLIDER -> {
                if (button instanceof Slider slider) slider.dragging = true;
            }
            default -> {}
        }
    }

    public boolean listeningForKey() {
        return editingKey != 0;
    }

    public void bindKey(int code) {
        if (editingKey == HOME_KEY) homeKey = code;
        if (editingKey == ITEM_KEY) itemKey = code;
        editingKey = 0;
    }

    public void cancelBinding() {
        editingKey = 0;
    }

    public void apply(Minecraft mc) {
        ModConfig.ui.contentZoom = zoom;
        ModConfig.ui.fullWidthNarrowReadingMarginRatio = narrow ? margin : 0;
        ModConfig.ui.fullWidth = fullWidth;
        ModConfig.ui.guideNavigationPinned = pinned;
        ModConfig.ui.guideNavigationWidth = navWidth;
        ModConfig.ui.sceneWheelZoom = sceneZoom;
        var home = OpenGuideHomeHotkey.getHotkey();
        var item = OpenGuideHotkey.getHotkey();
        if (home.getKeyCode() != homeKey || item.getKeyCode() != itemKey) {
            home.setKeyCode(homeKey);
            item.setKeyCode(itemKey);
            KeyBinding.resetKeyBindingArrayAndHash();
            mc.gameSettings.saveOptions();
        }
    }

    public record Preview(LytRect bounds, float zoom, float scrollY) {}

    public Preview draw(FontRenderer font, String pageTitle, IntUnaryOperator measureDocumentHeight) {
        optionsScroll.update();
        positionOptions();
        int top = viewport.y() - scroll;
        clip.pushScissor(viewport);
        try {
            section(font, GuidebookText.GuideSettingsReading.text(), top + 21);
            value(font, GuidebookText.GuideSettingsZoom.text(), Math.round(zoom * 100) + "%", top + 51);
            value(
                font,
                GuidebookText.GuideSettingsMargins.text(),
                narrow ? Math.round(margin * 100) + "%" : "—",
                top + 91);
            section(font, GuidebookText.GuideSettingsNavigation.text(), top + 115);
            value(
                font,
                GuidebookText.GuideSettingsNavigationWidth.text(),
                navWidth == 0 ? GuidebookText.GuideSettingsAuto.text() : Integer.toString(navWidth),
                top + 145);
            section(font, text("scene_wheel"), top + 169);
            section(font, text("shortcuts"), top + 201);
        } finally {
            clip.popScissor();
        }
        optionsScroll.draw();
        drawRect(preview.x() - 6, viewport.y(), preview.x() - 5, viewport.bottom(), DIVIDER);
        clip.pushScissor(preview);
        try {
            return drawPreviewFrame(font, pageTitle, measureDocumentHeight);
        } finally {
            clip.popScissor();
        }
    }

    private int rowWidth() {
        return viewport.width() - 8;
    }

    private void section(FontRenderer font, String title, int top) {
        font.drawString(title, viewport.x(), top, MUTED);
        drawRect(viewport.x(), top + 10, viewport.x() + rowWidth(), top + 11, DIVIDER);
    }

    private void value(FontRenderer font, String title, String value, int top) {
        int x = viewport.x() + rowWidth() - font.getStringWidth(value);
        font.drawString(font.trimStringToWidth(title, x - viewport.x() - 4), viewport.x(), top, TEXT);
        font.drawString(value, x, top, ACCENT);
    }

    private static String text(String key) {
        return GuideLanguage.text("guidenh.welcome." + key);
    }

    public void scrollAt(int x, int y, int delta) {
        if (viewport.contains(x, y)) {
            if (optionsScroll.scrollBy(delta)) cancelBinding();
        } else if (preview.contains(x, y)) {
            previewScroll.scrollBy(delta);
        }
    }

    private void positionOptions() {
        int next = optionsScroll.visual.rounded();
        if (next == scroll) return;
        for (Option option : options) option.yPosition += scroll - next;
        scroll = next;
    }

    public boolean grabScrollbar(int x, int y) {
        if (!optionsScroll.grab(x, y) && !previewScroll.grab(x, y)) return false;
        cancelBinding();
        positionOptions();
        return true;
    }

    public void dragScrollbar(int y) {
        optionsScroll.drag(y);
        previewScroll.drag(y);
        positionOptions();
    }

    public void releaseScrollbar() {
        optionsScroll.grabOffset = -1;
        previewScroll.grabOffset = -1;
    }

    private Preview drawPreviewFrame(FontRenderer fontRendererObj, String title,
        IntUnaryOperator measureDocumentHeight) {
        int left = preview.x();
        int top = preview.y() + 2;
        int w = preview.width();
        int h = Math.max(1, preview.height() - 16);
        fontRendererObj.drawString(GuidebookText.GuideSettingsPreview.text(), left, top, MUTED);
        int frameTop = top + 13;
        int insetX = fullWidth ? 0 : Math.min(8, w / 12);
        left += insetX;
        w -= 2 * insetX;
        int right = left + w;
        int bottom = frameTop + h;
        drawRect(left, frameTop, right, bottom, BORDER);
        drawRect(left + 1, frameTop + 1, right - 1, bottom - 1, 0xFF14181D);
        drawRect(left + 1, frameTop + 1, right - 1, frameTop + 16, 0xFF101317);
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(title, w - 12), left + 6, frameTop + 5, TEXT);
        int navMax = Math.max(1, w * 2 / 3);
        int navigation = pinned
            ? Math.clamp(navWidth == 0 ? w / 4 : (long) navWidth * w / screenWidth, Math.min(18, navMax), navMax)
            : 5;
        int contentLeft = left + 1 + navigation;
        drawRect(left + 1, frameTop + 16, contentLeft, bottom - 1, 0xFF222C38);
        if (pinned) {
            drawRect(left + 3, frameTop + 21, contentLeft - 2, frameTop + 35, 0xFF294156);
            fontRendererObj
                .drawString(fontRendererObj.trimStringToWidth(title, navigation - 8), left + 5, frameTop + 24, ACCENT);
        }
        var body = new LytRect(contentLeft, frameTop + 19, Math.max(0, right - contentLeft - 2), Math.max(0, h - 22));
        int available = body.width() - Scrollbar.GUTTER;
        int inset = fullWidth && narrow
            ? Math.clamp(Math.round(available * margin), 5, Math.max(5, (available - 24) / 2))
            : 5;
        var bounds = body.shrink(inset, 0, inset + Scrollbar.GUTTER, 0);
        int documentHeight = bounds.isEmpty() ? 0
            : measureDocumentHeight.applyAsInt(Math.max(1, (int) (bounds.width() / zoom)));
        previewScroll.layout(body, (int) Math.ceil(documentHeight * zoom));
        previewScroll.update();
        previewScroll.draw();
        return new Preview(bounds, zoom, previewScroll.visual.value() / zoom);
    }

    private static class Scrollbar {

        private static final int GUTTER = 7;
        private final SmoothFloatState visual = new SmoothFloatState();
        private LytRect area = LytRect.empty();
        private int contentHeight, target;
        private int grabOffset = -1;
        private int lastDragY;

        private void layout(LytRect area, int contentHeight) {
            this.area = area;
            this.contentHeight = contentHeight;
            int max = maxScroll();
            target = Math.min(target, max);
            if (visual.value() > max) visual.snapTo(max);
            if (max == 0) grabOffset = -1;
        }

        private int maxScroll() {
            return area.isEmpty() ? 0 : Math.max(0, contentHeight - area.height());
        }

        private boolean scrollBy(int delta) {
            if (grabOffset >= 0) return false;
            int next = Math.clamp((long) target + delta, 0, maxScroll());
            if (target == next) return false;
            target = next;
            return true;
        }

        private void stop() {
            target = visual.rounded();
            visual.snapTo(target);
        }

        private void update() {
            visual.updateTowards(target, 28f, 0.05f, 0.01f, Float.POSITIVE_INFINITY);
        }

        private Thumb thumb() {
            return SceneEditorVerticalScrollbar
                .computeThumb(area.y(), area.height(), contentHeight, area.height(), visual.rounded());
        }

        private void draw() {
            if (maxScroll() == 0) return;
            var thumb = thumb();
            drawRect(area.right() - GUTTER + 2, area.y(), area.right(), area.bottom(), DIVIDER);
            drawRect(
                area.right() - GUTTER + 2,
                thumb.start(),
                area.right(),
                thumb.end(),
                0xFF000000 | (grabOffset >= 0 ? ACCENT : MUTED));
        }

        private boolean grab(int x, int y) {
            if (maxScroll() == 0 || !area.contains(x, y) || x < area.right() - GUTTER) return false;
            stop();
            var thumb = thumb();
            if (y >= thumb.start() && y < thumb.end()) {
                grabOffset = y - thumb.start();
            } else {
                grabOffset = thumb.size() / 2;
                moveThumb(y);
            }
            lastDragY = y;
            return true;
        }

        private void drag(int y) {
            if (grabOffset < 0 || lastDragY == y) return;
            lastDragY = y;
            moveThumb(y);
        }

        private void moveThumb(int y) {
            target = SceneEditorVerticalScrollbar
                .offsetFromDrag(y, grabOffset, area.y(), area.height(), contentHeight, area.height());
            visual.snapTo(target);
        }
    }

    private class Option extends Button {

        private Option(int id, int row, int height, String label) {
            super(id, viewport.x(), viewport.y() + row - scroll, rowWidth(), height, label, false);
        }

        @Override
        public boolean mousePressed(Minecraft mc, int x, int y) {
            return viewport.contains(x, y) && super.mousePressed(mc, x, y);
        }

        @Override
        public void drawButton(Minecraft mc, int x, int y) {
            if (yPosition >= viewport.bottom() || yPosition + height <= viewport.y()) return;
            boolean partial = yPosition < viewport.y() || yPosition + height > viewport.bottom();
            if (partial) clip.pushScissor(viewport);
            try {
                drawControl(mc, x, y);
            } finally {
                if (partial) clip.popScissor();
            }
        }

        protected void drawControl(Minecraft mc, int x, int y) {
            super.drawButton(mc, x, y);
        }
    }

    private class Toggle extends Option {

        private final BooleanSupplier selected;

        private Toggle(int id, int row, String label, BooleanSupplier selected) {
            super(id, row, 16, label);
            this.selected = selected;
        }

        @Override
        protected void drawControl(Minecraft mc, int x, int y) {
            int left = xPosition + width - 12;
            int top = yPosition + (height - 12) / 2;
            boolean checked = selected.getAsBoolean();
            drawRect(left, top, left + 12, top + 12, BORDER);
            drawRect(left + 1, top + 1, left + 11, top + 11, checked ? 0xFF649CC0 : 0xFF222A34);
            if (checked) {
                drawRect(left + 4, top + 6, left + 6, top + 8, 0xFFFFFFFF);
                drawRect(left + 6, top + 4, left + 8, top + 6, 0xFFFFFFFF);
            }
            var font = mc.fontRenderer;
            font.drawString(font.trimStringToWidth(displayString, width - 16), xPosition, centeredTextY(font), TEXT);
        }
    }

    private class KeyButton extends Option {

        private KeyButton(int id, int row, String label) {
            super(id, row, 18, label);
        }

        @Override
        protected void drawControl(Minecraft mc, int x, int y) {
            int key = id == HOME_KEY ? homeKey : itemKey;
            String name = editingKey == id ? text("press_key")
                : key == Keyboard.KEY_NONE ? text("unbound") : GuideKeyBindingSupport.describeKeyCode(key);
            var font = mc.fontRenderer;
            int keyWidth = Math.min(width / 2, Math.max(30, font.getStringWidth(name) + 8));
            int left = xPosition + width - keyWidth;
            font.drawString(
                font.trimStringToWidth(displayString, width - keyWidth - 3),
                xPosition,
                centeredTextY(font),
                TEXT);
            drawRect(left, yPosition, left + keyWidth, yPosition + height, editingKey == id ? ACCENT : BORDER);
            drawRect(left + 1, yPosition + 1, left + keyWidth - 1, yPosition + height - 1, 0xFF222A34);
            drawCenteredString(
                font,
                font.trimStringToWidth(name, keyWidth - 4),
                left + keyWidth / 2,
                centeredTextY(font),
                TEXT);
        }
    }

    private class Slider extends Option {

        private final int minimum, maximum;
        private final IntConsumer onChange;
        private int value;
        private boolean dragging;

        private Slider(int row, int minimum, int maximum, int value, IntConsumer onChange) {
            super(SLIDER, row, 10, "");
            this.minimum = minimum;
            this.maximum = maximum;
            this.value = Math.clamp(value, minimum, maximum);
            this.onChange = onChange;
        }

        @Override
        protected void drawControl(Minecraft mc, int mouseX, int mouseY) {
            if (dragging && enabled) updateValue(mouseX);
            if (!enabled) {
                drawRect(xPosition, yPosition + 3, xPosition + width, yPosition + 7, DIVIDER);
                return;
            }
            var geometry = GuideSliderRenderer
                .layout(xPosition, yPosition + 3, width, (value - minimum) / (float) (maximum - minimum));
            GuideSliderRenderer.render(Slider::drawRect, geometry, dragging);
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            if (dragging) updateValue(mouseX);
            dragging = false;
        }

        private void updateValue(int mouseX) {
            value = minimum
                + Math.round((maximum - minimum) * GuideSliderRenderer.fractionFromMouse(mouseX, xPosition, width - 1));
            onChange.accept(value);
        }
    }
}
