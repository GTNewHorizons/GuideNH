package com.hfstudio.guidenh.guide.internal.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.LanguageManager;

import com.hfstudio.guidenh.guide.internal.GuideScreen;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;

public abstract class GuideMenuScreen extends GuiScreen {

    protected static final int TEXT = 0xEDF1F6;
    protected static final int MUTED = 0xAEBACA;
    protected static final int ACCENT = 0x9AC6E7;
    protected static final int BORDER = 0xFF586576;
    protected static final int DIVIDER = 0xFF303945;
    protected final GuideScreen book;
    private boolean rightToLeft;

    protected GuideMenuScreen(GuideScreen book) {
        this.book = book;
    }

    @Override
    public void initGui() {
        rightToLeft = isRightToLeft(mc.getLanguageManager(), GuideLanguage.getOverride());
    }

    public static boolean isRightToLeft(LanguageManager manager, String code) {
        if (code.isEmpty()) return manager.getCurrentLanguage()
            .isBidirectional();
        return manager.getLanguages()
            .stream()
            .anyMatch(
                language -> code.equals(LangUtil.normalizeLanguage(language.getLanguageCode()))
                    && language.isBidirectional());
    }

    @Override
    public final void drawScreen(int mouseX, int mouseY, float partialTicks) {
        book.drawScreen(-1, -1, partialTicks);
        drawRect(0, 0, width, height, 0xAA070B10);
        boolean oldBidi = fontRendererObj.getBidiFlag();
        fontRendererObj.setBidiFlag(rightToLeft);
        try {
            drawMenu();
            super.drawScreen(mouseX, mouseY, partialTicks);
        } finally {
            fontRendererObj.setBidiFlag(oldBidi);
        }
    }

    protected abstract void drawMenu();

    protected void drawPanel(int x, int y, int w, int h, String title) {
        drawRect(x, y, x + w, y + h, BORDER);
        drawRect(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF171B21);
        drawRect(x + 1, y + 24, x + w - 1, y + 25, DIVIDER);
        fontRendererObj.drawString(title, x + 10, y + 9, TEXT);
    }

    protected void drawRight(String text, int x, int y, int color) {
        fontRendererObj.drawString(text, x - fontRendererObj.getStringWidth(text), y, color);
    }

    public static class Button extends GuiButton {

        protected boolean active;
        protected Boolean rightToLeft;

        protected Button(int id, int x, int y, int width, int height, String text) {
            this(id, x, y, width, height, text, false);
        }

        public Button(int id, int x, int y, int width, int height, String text, boolean active) {
            super(id, x, y, width, height, text);
            this.active = active;
        }

        protected int centeredTextY(FontRenderer font) {
            return yPosition + (height - font.FONT_HEIGHT + 2) / 2;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            boolean hovered = mouseX >= xPosition && mouseX < xPosition + width
                && mouseY >= yPosition
                && mouseY < yPosition + height;
            int fill = active ? 0xFF294156 : hovered && enabled ? 0xFF303E4C : 0xFF222A34;
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, active ? 0xFF6E9BBA : BORDER);
            drawRect(xPosition + 1, yPosition + 1, xPosition + width - 1, yPosition + height - 1, fill);
            var font = mc.fontRenderer;
            boolean oldBidi = font.getBidiFlag();
            try {
                if (rightToLeft != null) font.setBidiFlag(rightToLeft);
                drawCenteredString(
                    font,
                    font.trimStringToWidth(displayString, width - 8),
                    xPosition + width / 2,
                    centeredTextY(font),
                    enabled ? TEXT : MUTED);
            } finally {
                font.setBidiFlag(oldBidi);
            }
        }
    }
}
