package com.hfstudio.guidenh.guide.internal.screen;

import java.util.function.IntConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.hfstudio.guidenh.config.ModConfig;
import com.hfstudio.guidenh.guide.internal.GuideScreen;
import com.hfstudio.guidenh.guide.internal.GuidebookText;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;
import com.hfstudio.guidenh.guide.internal.ui.GuideSliderRenderer;

public class GuideSettingsScreen extends GuideMenuScreen {

    private static final int LANGUAGE = 0;
    private static final int NARROW = 1;
    private static final int PINNED = 2;
    private static final int WELCOME = 3;
    private static final int DONE = 4;
    private static final int CLOSE = 5;
    private static final int SLIDER = 6;
    private static final int MIN_NAV_WIDTH = GuideNavBar.MIN_DYNAMIC_OPEN_WIDTH;

    private float zoom = ModConfig.ui.contentZoom;
    private float margin = ModConfig.ui.fullWidthNarrowReadingMarginRatio;
    private int navWidth = Math.max(0, ModConfig.ui.guideNavigationWidth);
    private boolean narrow = margin > 0;
    private boolean pinned = ModConfig.ui.guideNavigationPinned;

    private int x, y, panelW, panelH, controlsW;
    private Slider marginSlider;
    private Toggle narrowToggle, pinnedToggle;

    public record Settings(float zoom, float margin, boolean pinned, int navigationWidth) {}

    public GuideSettingsScreen(GuideScreen book) {
        super(book);
        if (!narrow) margin = 0.15f;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        panelW = Math.min(524, width - 16);
        panelH = 218;
        x = (width - panelW) / 2;
        y = (height - panelH) / 2;
        controlsW = panelW * 48 / 100;
        int left = x + 10;
        int w = controlsW - 20;
        String languageName = GuideLanguageScreen.languageName(mc.getLanguageManager(), GuideLanguage.getOverride());
        buttonList.add(
            new Button(LANGUAGE, left, y + 31, w, 20, GuidebookText.GuideSettingsLanguageValue.text(languageName)));
        buttonList.add(new Button(CLOSE, x + panelW - 25, y + 4, 17, 16, "×"));
        buttonList.add(new Slider(left, y + 79, w, 50, 300, Math.round(zoom * 100), value -> zoom = value / 100f));
        narrowToggle = new Toggle(NARROW, left, y + 92, w, GuidebookText.GuideSettingsNarrow.text(), narrow);
        buttonList.add(narrowToggle);
        marginSlider = new Slider(
            left,
            y + 125,
            w,
            1,
            45,
            Math.max(1, Math.round(margin * 100)),
            value -> margin = value / 100f);
        marginSlider.enabled = narrow;
        buttonList.add(marginSlider);
        pinnedToggle = new Toggle(PINNED, left, y + 151, w, GuidebookText.GuideSettingsPinNavigation.text(), pinned);
        buttonList.add(pinnedToggle);
        int maximum = Math.max(navWidth, Math.max(MIN_NAV_WIDTH, width - 60));
        int current = navWidth == 0 ? 0 : Math.max(1, navWidth - MIN_NAV_WIDTH + 1);
        buttonList.add(
            new Slider(
                left,
                y + 182,
                w,
                0,
                maximum - MIN_NAV_WIDTH + 1,
                current,
                value -> navWidth = value == 0 ? 0 : MIN_NAV_WIDTH + value - 1));
        buttonList.add(new Button(WELCOME, left, y + 196, w, 16, GuidebookText.GuideSettingsWelcome.text()));
        Button done = new Button(DONE, x + panelW - 78, y + 196, 68, 16, GuidebookText.GuideLanguageDone.text());
        done.active = true;
        buttonList.add(done);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case LANGUAGE -> mc.displayGuiScreen(
                new GuideLanguageScreen(
                    book,
                    GuideLanguage.getOverride(),
                    GuidebookText.GuideLanguageDone,
                    selected -> {
                        book.applyGuideLanguage(selected);
                        mc.displayGuiScreen(this);
                    },
                    () -> mc.displayGuiScreen(this)));
            case NARROW -> {
                narrow = !narrow;
                narrowToggle.checked = narrow;
                marginSlider.enabled = narrow;
            }
            case PINNED -> {
                pinned = !pinned;
                pinnedToggle.checked = pinned;
            }
            case DONE, WELCOME -> book
                .applyGuideSettings(new Settings(zoom, narrow ? margin : 0f, pinned, navWidth), button.id == WELCOME);
            case CLOSE -> mc.displayGuiScreen(book);
            default -> {}
        }
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(book);
    }

    @Override
    protected void drawMenu() {
        drawPanel(x, y, panelW, panelH, GuidebookText.GuideSettingsTitle.text());
        int split = x + controlsW;
        drawRect(split, y + 25, split + 1, y + 192, DIVIDER);
        drawRect(x + 1, y + 192, x + panelW - 1, y + 193, DIVIDER);
        drawSection(GuidebookText.GuideSettingsReading.text(), y + 55);
        drawValue(GuidebookText.GuideSettingsZoom.text(), Math.round(zoom * 100) + "%", y + 68);
        drawValue(GuidebookText.GuideSettingsMargins.text(), narrow ? Math.round(margin * 100) + "%" : "—", y + 114);
        drawSection(GuidebookText.GuideSettingsNavigation.text(), y + 139);
        drawValue(
            GuidebookText.GuideSettingsNavigationWidth.text(),
            navWidth == 0 ? GuidebookText.GuideSettingsAuto.text() : Integer.toString(navWidth),
            y + 172);
        drawPreview(split + 9, y + 33, panelW - controlsW - 19, 140);
    }

    private void drawSection(String label, int top) {
        fontRendererObj.drawString(label, x + 10, top, MUTED);
        drawRect(x + 10, top + 10, x + controlsW - 10, top + 11, DIVIDER);
    }

    private void drawValue(String label, String value, int top) {
        int right = x + controlsW - 10;
        int labelWidth = controlsW - 24 - fontRendererObj.getStringWidth(value);
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(label, labelWidth), x + 10, top, TEXT);
        drawRight(value, right, top, ACCENT);
    }

    private void drawPreview(int left, int top, int w, int h) {
        fontRendererObj.drawString(GuidebookText.GuideSettingsPreview.text(), left, top, MUTED);
        int frameTop = top + 13;
        int right = left + w;
        int bottom = frameTop + h;
        drawRect(left, frameTop, right, bottom, BORDER);
        drawRect(left + 1, frameTop + 1, right - 1, bottom - 1, 0xFF14181D);
        drawRect(left + 1, frameTop + 1, right - 1, frameTop + 16, 0xFF101317);
        String title = GuidebookText.GuideSettingsPreviewTitle.text();
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(title, w - 12), left + 6, frameTop + 5, TEXT);
        int navigation = pinned ? Math.clamp(navWidth == 0 ? w / 4 : navWidth * w / 500, 18, w * 2 / 3) : 5;
        int contentLeft = left + 1 + navigation;
        drawRect(left + 1, frameTop + 16, contentLeft, bottom - 1, 0xFF222C38);
        if (pinned) {
            drawRect(left + 3, frameTop + 21, contentLeft - 2, frameTop + 35, 0xFF294156);
            fontRendererObj
                .drawString(fontRendererObj.trimStringToWidth(title, navigation - 8), left + 5, frameTop + 24, ACCENT);
        }
        int available = right - contentLeft - 2;
        int inset = narrow ? Math.clamp(Math.round(available * margin), 5, Math.max(5, (available - 24) / 2)) : 5;
        int textWidth = available - inset * 2;
        if (textWidth < 10) return;
        float scale = Math.clamp(zoom, 0.5f, 3f);
        int lineWidth = Math.max(1, (int) (textWidth / scale));
        int lineY = 0;
        int maxY = (int) ((bottom - frameTop - 28) / scale);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(contentLeft + inset, frameTop + 23, 0);
            GL11.glScalef(scale, scale, 1);
            String remaining = GuidebookText.GuideSettingsPreviewBody.text()
                .strip();
            while (!remaining.isEmpty() && lineY + fontRendererObj.FONT_HEIGHT <= maxY) {
                String line = fontRendererObj.trimStringToWidth(remaining, lineWidth);
                if (line.isEmpty()) {
                    remaining = remaining.substring(Character.charCount(remaining.codePointAt(0)))
                        .stripLeading();
                    continue;
                }
                if (line.length() < remaining.length() && !Character.isWhitespace(remaining.charAt(line.length()))) {
                    int space = line.lastIndexOf(' ');
                    if (space > 0) line = line.substring(0, space);
                }
                fontRendererObj.drawString(line, 0, lineY, TEXT);
                lineY += fontRendererObj.FONT_HEIGHT + 3;
                remaining = remaining.substring(line.length())
                    .stripLeading();
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static final class Toggle extends GuiButton {

        private boolean checked;

        Toggle(int id, int x, int y, int width, String label, boolean checked) {
            super(id, x, y, width, 16, label);
            this.checked = checked;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            int right = xPosition + width;
            drawRect(right - 11, yPosition + 2, right, yPosition + 13, BORDER);
            drawRect(right - 10, yPosition + 3, right - 1, yPosition + 12, checked ? 0xFF649CC0 : 0xFF222A34);
            if (checked) {
                drawRect(right - 8, yPosition + 7, right - 6, yPosition + 10, 0xFFEDF1F6);
                drawRect(right - 6, yPosition + 5, right - 4, yPosition + 9, 0xFFEDF1F6);
            }
            var font = mc.fontRenderer;
            font.drawString(font.trimStringToWidth(displayString, width - 16), xPosition, yPosition + 4, TEXT);
        }
    }

    private static final class Slider extends GuiButton {

        private final int minimum, maximum;
        private final IntConsumer onChange;
        private int value;
        private boolean dragging;

        Slider(int x, int y, int width, int minimum, int maximum, int value, IntConsumer onChange) {
            super(SLIDER, x, y, width, 10, "");
            this.minimum = minimum;
            this.maximum = maximum;
            this.value = value;
            this.onChange = onChange;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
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
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (!super.mousePressed(mc, mouseX, mouseY)) return false;
            dragging = true;
            updateValue(mouseX);
            return true;
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            dragging = false;
        }

        private void updateValue(int mouseX) {
            value = minimum
                + Math.round((maximum - minimum) * GuideSliderRenderer.fractionFromMouse(mouseX, xPosition, width - 1));
            onChange.accept(value);
        }
    }
}
