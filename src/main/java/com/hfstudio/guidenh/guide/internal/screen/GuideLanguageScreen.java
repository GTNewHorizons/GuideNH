package com.hfstudio.guidenh.guide.internal.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;

import org.lwjgl.input.Keyboard;

import com.hfstudio.guidenh.guide.internal.GuideScreen;
import com.hfstudio.guidenh.guide.internal.GuidebookText;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;

public class GuideLanguageScreen extends GuideMenuScreen {

    private static final int FOLLOW = -1;
    private static final int DONE = -2;
    private static final int PREVIOUS = -3;
    private static final int NEXT = -4;
    private static final int ROW = 23;

    private final Consumer<String> onApply;
    private final Runnable onCancel;
    private final GuidebookText doneLabel;
    private final List<Choice> choices = new ArrayList<>();
    private String selected;
    private int page;
    private int x, y, panelW, panelH;

    private record Choice(String code, String name, boolean bidirectional) {}

    public GuideLanguageScreen(GuideScreen book, String selected, GuidebookText doneLabel, Consumer<String> onApply,
        Runnable onCancel) {
        super(book);
        this.selected = selected;
        this.doneLabel = doneLabel;
        this.onApply = onApply;
        this.onCancel = onCancel;
    }

    @Override
    public void initGui() {
        choices.clear();
        var available = new HashSet<>(GuideLanguage.getAvailableLanguages());
        if (!selected.isEmpty()) available.add(selected);
        LanguageManager manager = mc.getLanguageManager();
        for (Language language : manager.getLanguages()) {
            String code = LangUtil.normalizeLanguage(language.getLanguageCode());
            if (available.remove(code)) choices.add(new Choice(code, language.toString(), language.isBidirectional()));
        }
        for (String code : available) choices.add(new Choice(code, code, false));
        choices.sort(
            Comparator.comparing(Choice::name)
                .thenComparing(Choice::code));
        buildButtons();
    }

    private void buildButtons() {
        buttonList.clear();
        panelW = Math.min(354, width - 16);
        int columns = panelW >= 278 ? 3 : 2;
        int allRows = (choices.size() + columns - 1) / columns;
        int rows = Math.min(allRows, Math.max(1, (height - 94) / ROW));
        int pageSize = columns * rows;
        int lastPage = Math.max(0, (choices.size() - 1) / pageSize);
        page = Math.clamp(page, 0, lastPage);
        panelH = 82 + rows * ROW;
        x = (width - panelW) / 2;
        y = (height - panelH) / 2;
        Button follow = new Button(
            FOLLOW,
            x + 10,
            y + 31,
            panelW - 20,
            19,
            GuidebookText.GuideLanguageMinecraft.text());
        follow.active = selected.isEmpty();
        buttonList.add(follow);
        int gap = 4;
        int cellW = (panelW - 20 - (columns - 1) * gap) / columns;
        for (int slot = 0; slot < pageSize; slot++) {
            int index = page * pageSize + slot;
            if (index >= choices.size()) break;
            Choice choice = choices.get(index);
            Button button = new Button(
                index,
                x + 10 + (slot % columns) * (cellW + gap),
                y + 54 + (slot / columns) * ROW,
                cellW,
                19,
                choice.name());
            button.active = selected.equals(choice.code());
            button.rightToLeft = choice.bidirectional();
            buttonList.add(button);
        }
        int footerY = y + panelH - 24;
        if (lastPage > 0) {
            Button back = new Button(PREVIOUS, x + 10, footerY, 22, 17, "<");
            back.enabled = page > 0;
            Button next = new Button(NEXT, x + 36, footerY, 22, 17, ">");
            next.enabled = page < lastPage;
            buttonList.add(back);
            buttonList.add(next);
        }
        Button done = new Button(DONE, x + panelW - 82, footerY, 72, 17, doneLabel.text());
        done.active = true;
        buttonList.add(done);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == DONE) {
            onApply.accept(selected);
            return;
        }
        switch (button.id) {
            case FOLLOW -> selected = "";
            case PREVIOUS -> page--;
            case NEXT -> page++;
            default -> selected = choices.get(button.id)
                .code();
        }
        buildButtons();
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) onCancel.run();
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) onApply.accept(selected);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawBackdrop(partialTicks);
        drawPanel(x, y, panelW, panelH, GuidebookText.GuideLanguage.text());
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    static String languageName(LanguageManager manager, String code) {
        if (code.isEmpty()) return GuidebookText.GuideLanguageMinecraft.text();
        for (Language language : manager.getLanguages()) {
            if (code.equals(LangUtil.normalizeLanguage(language.getLanguageCode()))) return language.toString();
        }
        return code;
    }
}
