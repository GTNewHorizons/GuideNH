package com.hfstudio.guidenh.guide.internal.welcome;

import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.google.common.base.Splitter;
import com.hfstudio.guidenh.ClientProxy;
import com.hfstudio.guidenh.GuideNH;
import com.hfstudio.guidenh.config.ModConfig;
import com.hfstudio.guidenh.guide.Guide;
import com.hfstudio.guidenh.guide.GuidePage;
import com.hfstudio.guidenh.guide.PageAnchor;
import com.hfstudio.guidenh.guide.PageCollection;
import com.hfstudio.guidenh.guide.color.ColorUtils;
import com.hfstudio.guidenh.guide.compiler.PageCompiler;
import com.hfstudio.guidenh.guide.compiler.ParsedGuidePage;
import com.hfstudio.guidenh.guide.document.LytRect;
import com.hfstudio.guidenh.guide.document.block.LytDocument;
import com.hfstudio.guidenh.guide.document.block.LytNode;
import com.hfstudio.guidenh.guide.document.flow.LytFlowContent;
import com.hfstudio.guidenh.guide.document.interaction.ContentTooltip;
import com.hfstudio.guidenh.guide.document.interaction.DocumentInteractionSnapshot;
import com.hfstudio.guidenh.guide.document.interaction.GuideTooltip;
import com.hfstudio.guidenh.guide.document.interaction.InteractiveElement;
import com.hfstudio.guidenh.guide.document.interaction.ItemTooltip;
import com.hfstudio.guidenh.guide.document.interaction.TextTooltip;
import com.hfstudio.guidenh.guide.internal.GuideRegistry;
import com.hfstudio.guidenh.guide.internal.GuideScreen;
import com.hfstudio.guidenh.guide.internal.GuidebookText;
import com.hfstudio.guidenh.guide.internal.MutableGuide;
import com.hfstudio.guidenh.guide.internal.host.LytHost;
import com.hfstudio.guidenh.guide.internal.input.GuideKeyBindingSupport;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage.LanguageScope;
import com.hfstudio.guidenh.guide.internal.recipe.NeiItemTooltip;
import com.hfstudio.guidenh.guide.internal.screen.GuideIconButton;
import com.hfstudio.guidenh.guide.internal.screen.GuideLanguageScreen;
import com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen;
import com.hfstudio.guidenh.guide.internal.screen.GuideMenuScreen.Button;
import com.hfstudio.guidenh.guide.internal.screen.GuideSettingsPanel;
import com.hfstudio.guidenh.guide.internal.tooltip.GuideItemTooltipLines;
import com.hfstudio.guidenh.guide.internal.tooltip.GuideItemTooltipRenderSupport;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;
import com.hfstudio.guidenh.guide.internal.welcome.GuideWelcomeContent.LoadedContent;
import com.hfstudio.guidenh.guide.layout.LayoutContext;
import com.hfstudio.guidenh.guide.layout.MinecraftFontMetrics;
import com.hfstudio.guidenh.guide.render.VanillaRenderContext;
import com.hfstudio.guidenh.guide.scene.LytGuidebookScene;
import com.hfstudio.guidenh.guide.scene.support.GuideDebugLog;
import com.hfstudio.guidenh.guide.ui.GuideUiHost;

public class GuideWelcomeScreen extends GuiScreen implements GuideUiHost, GuiYesNoCallback {

    private static final ResourceLocation PAGE_ID = new ResourceLocation(GuideNH.MODID, "welcome_popup");
    private static final int PANEL_MAX_WIDTH = 520;
    private static final int PANEL_MAX_HEIGHT = 344;
    private static final int PANEL_PADDING = 16;
    private static final int HEADER_HEIGHT = 28;
    private static final int FOOTER_HEIGHT = 25;
    private static final int WELCOME_TAB = 2, SAVE = 3, SETTINGS_TAB = 4, NEXT = 5;
    private static final int SCROLL_STEP = 36;
    private static final float SCROLL_SHARPNESS = 28F;
    private static final float SCROLL_SNAP_EPSILON = 0.01F;
    private static final int SCROLLBAR_WIDTH = 5;
    private static final int CLOSE_TOP_MARGIN = 3;
    private static final int EXTERNAL_LINK_CONFIRM_ID = 0;
    private static final Splitter TOOLTIP_LINES = Splitter.on('\n');

    private final GuiScreen parent;
    private final boolean firstOpen;
    private final GuideSettingsPanel settings = new GuideSettingsPanel();
    private LoadedContent introduction;
    private boolean showingWelcome;
    private String welcomeTitle;
    private String language = GuideLanguage.getOverride();
    private boolean rightToLeft;
    private final VanillaRenderContext renderContext = new VanillaRenderContext(LytRect.empty(), 0);
    private final VanillaRenderContext contentTooltipRenderContext = new VanillaRenderContext(LytRect.empty(), 0);
    private final MinecraftFontMetrics fontMetrics = new MinecraftFontMetrics();

    @Nullable
    private Guide pageCollection;
    @Nullable
    private GuidePage page;
    @Nullable
    private LytDocument document;
    @Nullable
    private GuideIconButton closeButton;
    private float scrollY;
    private float targetScrollY;
    private long lastScrollUpdateNanos;
    private boolean draggingScrollbar;
    private int scrollbarGrabOffsetY;
    private boolean hostStateSaved;
    @Nullable
    private LytDocument parentDocument;
    @Nullable
    private PageCollection parentPageCollection;
    @Nullable
    private String parentPageId;
    @Nullable
    private URI pendingExternalUri;
    private boolean temporaryScreenChangeExpected;

    public GuideWelcomeScreen(GuiScreen parent, LoadedContent content) {
        this(parent, content, ModConfig.ui.welcomePopupEnabled);
    }

    protected GuideWelcomeScreen(GuiScreen parent, LoadedContent content, boolean firstOpen) {
        this.parent = parent;
        this.introduction = content;
        this.firstOpen = firstOpen;
        this.showingWelcome = firstOpen;
    }

    @Override
    public void initGui() {
        draggingScrollbar = false;
        rightToLeft = GuideMenuScreen.isRightToLeft(mc.getLanguageManager(), language);
        try (var ignored = draftLanguage()) {
            if (page == null) loadIntroduction();
            if (!hostStateSaved || showingWelcome) layoutDocument(documentWidth());
            if (!hostStateSaved) mountDocument();
            if (showingWelcome) {
                targetScrollY = clampScroll(targetScrollY);
                scrollY = clampScroll(scrollY);
            }
            rebuildButtons();
        }
        lastScrollUpdateNanos = 0;
    }

    private LanguageScope draftLanguage() {
        return language.equals(GuideLanguage.getOverride()) ? null
            : GuideLanguage.useLanguage(language.isEmpty() ? LangUtil.getMinecraftLanguage() : language);
    }

    private void rebuildButtons() {
        buttonList.clear();
        int left = panelX() + 10;
        int right = panelX() + panelWidth() - 9;
        closeButton = new GuideIconButton(
            0,
            right - GuideIconButton.WIDTH,
            panelY() + CLOSE_TOP_MARGIN,
            GuideIconButton.Role.CLOSE);
        buttonList.add(closeButton);
        int tabWidth = (closeButton.xPosition - left - 10) / 2;
        int tabTop = panelY() + 3;
        buttonList.add(
            new Button(
                WELCOME_TAB,
                left,
                tabTop,
                tabWidth,
                18,
                GuideLanguage.text("guidenh.welcome.tab"),
                showingWelcome));
        buttonList.add(
            new Button(
                SETTINGS_TAB,
                left + tabWidth + 4,
                tabTop,
                tabWidth,
                18,
                GuideLanguage.text("guidenh.welcome.settings_tab"),
                !showingWelcome));
        int footer = panelY() + panelHeight() - FOOTER_HEIGHT;
        int saveWidth = Math.min(112, panelWidth() / 2);
        if (showingWelcome) {
            buttonList.add(
                new Button(
                    NEXT,
                    right - saveWidth,
                    footer + 3,
                    saveWidth,
                    18,
                    GuideLanguage.text("guidenh.welcome.next"),
                    true));
            return;
        }
        String saveLabel = GuideLanguage.text(firstOpen ? "guidenh.welcome.start_reading" : "guidenh.welcome.save");
        buttonList.add(new Button(SAVE, right - saveWidth, footer + 3, saveWidth, 18, saveLabel, true));
        int top = panelY() + HEADER_HEIGHT;
        settings.layout(
            buttonList,
            new LytRect(left, top, right - left, Math.max(1, footer - top - 4)),
            width,
            GuideLanguageScreen.languageName(mc.getLanguageManager(), language));
        if (!(parent instanceof GuideScreen)) {
            for (GuiButton button : buttonList) if (button.id == GuideSettingsPanel.LANGUAGE) button.enabled = false;
        }
    }

    private void showWelcome(boolean welcome) {
        if (showingWelcome == welcome) return;
        if (showingWelcome) document.setHoveredElement(null);
        settings.cancelBinding();
        showingWelcome = welcome;
        initGui();
    }

    private void loadIntroduction() {
        pageCollection = resolvePageCollection();
        page = compilePage(introduction);
        page.prepareForDisplay();
        document = page.document();
        var heading = page.titleHeading();
        welcomeTitle = heading != null ? heading.getTextContent() : GuideLanguage.text("guidenh.welcome.title");
    }

    private void chooseLanguage() {
        if (!(parent instanceof GuideScreen book)) return;
        restoreHostState();
        temporaryScreenChangeExpected = true;
        mc.displayGuiScreen(new GuideLanguageScreen(book, language, GuidebookText.GuideLanguageDone, selected -> {
            if (!language.equals(selected)) {
                if (page != null) page.releaseRuntimeScenes();
                page = null;
                document = null;
                scrollY = targetScrollY = 0;
                language = selected;
                try (var ignored = draftLanguage()) {
                    introduction = GuideWelcomeContent.load();
                }
            }
            mc.displayGuiScreen(this);
        }, () -> mc.displayGuiScreen(this)));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (settings.listeningForKey()) {
            settings.bindKey(switch (keyCode) {
                case Keyboard.KEY_ESCAPE, Keyboard.KEY_BACK, Keyboard.KEY_DELETE -> Keyboard.KEY_NONE;
                default -> keyCode;
            });
            return;
        }
        if (keyCode == Keyboard.KEY_SPACE || keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            if (showingWelcome) showWelcome(false);
            else closeToParent(true);
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int x = Mouse.getEventX() * width / mc.displayWidth;
        int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        int delta = -Integer.signum(wheel) * SCROLL_STEP;
        if (showingWelcome) {
            if (y >= documentTop() && y < documentBottom() && x >= panelX() && x < panelX() + panelWidth()) {
                setTargetScroll(targetScrollY + delta);
            }
        } else settings.scrollAt(x, y, delta);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        tickScenes();
        if (!showingWelcome) return;
        layoutDocument(documentWidth());
        targetScrollY = clampScroll(targetScrollY);
        scrollY = clampScroll(scrollY);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (showingWelcome) {
            if (mouseButton == 0 && startScrollbarDrag(mouseX, mouseY)) return;
            if (handleDocumentClick(mouseX, mouseY, mouseButton)) return;
        } else {
            if (mouseButton == 0 && settings.grabScrollbar(mouseX, mouseY)) return;
            if (settings.listeningForKey()) {
                boolean headerButton = mouseButton == 0 && buttonList.stream()
                    .anyMatch(
                        button -> (button == closeButton || button.id == WELCOME_TAB || button.id == SETTINGS_TAB)
                            && button.mousePressed(mc, mouseX, mouseY));
                if (!headerButton) {
                    settings.bindKey(GuideKeyBindingSupport.mouseButtonKeyCode(mouseButton));
                    return;
                }
                settings.cancelBinding();
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (clickedMouseButton == 0) settings.dragScrollbar(mouseY);
        if (draggingScrollbar && clickedMouseButton == 0) {
            updateScrollFromMouseY(mouseY);
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int state) {
        if (state == 0) {
            settings.dragScrollbar(mouseY);
            settings.releaseScrollbar();
            if (draggingScrollbar) {
                updateScrollFromMouseY(mouseY);
                draggingScrollbar = false;
                return;
            }
        }
        super.mouseMovedOrUp(mouseX, mouseY, state);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case 0 -> close();
            case WELCOME_TAB -> showWelcome(true);
            case SETTINGS_TAB, NEXT -> showWelcome(false);
            case SAVE -> closeToParent(true);
            case GuideSettingsPanel.LANGUAGE -> chooseLanguage();
            default -> settings.change(button);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (showingWelcome) updateVisualScroll();
        if (parent != null) {
            parent.drawScreen(-1, -1, partialTicks);
        } else {
            drawDefaultBackground();
        }

        drawRect(0, 0, width, height, ColorUtils.ARGB_88000000.getColor());

        int panelW = panelWidth();
        int panelH = panelHeight();
        int panelX = (width - panelW) / 2;
        int panelY = (height - panelH) / 2;
        int panelRight = panelX + panelW;
        int panelBottom = panelY + panelH;

        drawRect(panelX, panelY, panelRight, panelBottom, ColorUtils.DIALOG.getColor());
        drawRect(panelX, panelY, panelRight, panelY + 1, ColorUtils.ARGB_FF586170.getColor());
        drawRect(panelX, panelBottom - 1, panelRight, panelBottom, ColorUtils.ARGB_FF586170.getColor());
        drawRect(panelX, panelY, panelX + 1, panelBottom, ColorUtils.ARGB_FF586170.getColor());
        drawRect(panelRight - 1, panelY, panelRight, panelBottom, ColorUtils.ARGB_FF586170.getColor());

        boolean oldBidi = fontRendererObj.getBidiFlag();
        fontRendererObj.setBidiFlag(rightToLeft);
        try (var ignored = draftLanguage()) {
            drawRect(panelX + 1, panelY + 24, panelRight - 1, panelY + 25, 0xFF303945);
            if (showingWelcome) {
                fontRendererObj.drawString(
                    fontRendererObj.trimStringToWidth(welcomeTitle, documentWidth()),
                    documentX(),
                    panelY + HEADER_HEIGHT,
                    ColorUtils.TEXT.getColor());
                document.setHoveredElement(pickDocument(mouseX, mouseY));
                renderDocument(new LytRect(documentX(), documentTop(), documentWidth(), documentHeight()), 1f, scrollY);
                if (maxScrollY() > 0) drawScrollbar();
            } else {
                var preview = settings.draw(fontRendererObj, welcomeTitle, this::layoutDocument);
                renderDocument(preview.bounds(), preview.zoom(), preview.scrollY());
            }
            drawRect(
                panelX + 1,
                panelBottom - FOOTER_HEIGHT,
                panelRight - 1,
                panelBottom - FOOTER_HEIGHT + 1,
                0xFF303945);
            super.drawScreen(mouseX, mouseY, partialTicks);
            drawHoverTooltip(mouseX, mouseY);
        } finally {
            fontRendererObj.setBidiFlag(oldBidi);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void navigateTo(PageAnchor anchor) {
        if (parent instanceof GuideUiHost host) {
            closeToParent(true);
            host.navigateTo(anchor);
        }
    }

    @Override
    public void navigateTo(ResourceLocation guideId, PageAnchor anchor) {
        if (parent instanceof GuideUiHost host) {
            closeToParent(true);
            host.navigateTo(guideId, anchor);
        }
    }

    @Override
    public void close() {
        closeToParent(false);
    }

    @Override
    public void openExternalUrl(URI uri) {
        if (ModConfig.ui.confirmExternalLinks) {
            pendingExternalUri = uri;
            temporaryScreenChangeExpected = true;
            mc.displayGuiScreen(createExternalLinkConfirmScreen(uri));
            return;
        }

        browseExternalUrl(uri);
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        if (id != EXTERNAL_LINK_CONFIRM_ID) {
            return;
        }

        URI uri = pendingExternalUri;
        pendingExternalUri = null;
        if (result && uri != null) {
            browseExternalUrl(uri);
        }
        temporaryScreenChangeExpected = false;
        mc.displayGuiScreen(this);
    }

    @Override
    public boolean copyCodeBlock(String text) {
        return parent instanceof GuideUiHost host && host.copyCodeBlock(text);
    }

    private void closeToParent(boolean applySettings) {
        restoreHostState();
        if (applySettings) {
            settings.apply(mc);
            if (parent instanceof GuideScreen book) {
                book.applyGuideLanguage(language);
                book.refreshReadingLayout();
            }
            ModConfig.ui.welcomePopupEnabled = false;
            ModConfig.save();
        }
        if (document != null) {
            document.setHoveredElement(null);
        }
        mc.displayGuiScreen(parent);
    }

    private int layoutDocument(int textWidth) {
        if (document.getAvailableWidth() != textWidth) {
            document.updateLayout(new LayoutContext(fontMetrics), textWidth);
        }
        return document.getContentHeight();
    }

    private void mountDocument() {
        if (document == null || pageCollection == null) {
            return;
        }
        LytHost host = ClientProxy.getLytHost();
        saveHostState(host);
        host.setCurrentPageId(PAGE_ID.toString());
        host.setCurrentPageCollection(pageCollection);
        host.mountDocument(document);
    }

    private void saveHostState(LytHost host) {
        if (hostStateSaved) {
            return;
        }
        parentDocument = host.getDocument();
        parentPageCollection = host.getCurrentPageCollection();
        parentPageId = host.getCurrentPageId();
        hostStateSaved = true;
    }

    private void restoreHostState() {
        if (!hostStateSaved) {
            return;
        }
        LytHost host = ClientProxy.getLytHost();
        host.setCurrentPageId(parentPageId);
        host.setCurrentPageCollection(parentPageCollection);
        host.mountDocument(parentDocument);
        hostStateSaved = false;
    }

    private void tickScenes() {
        if (page == null) {
            return;
        }
        registerRuntimeScenes(page);
        for (LytGuidebookScene scene : page.scenes()) {
            scene.ponderTick();
        }
    }

    private static void registerRuntimeScenes(GuidePage page) {
        page.refreshMaterializedScenes();
    }

    @Override
    public void onGuiClosed() {
        if (temporaryScreenChangeExpected) {
            temporaryScreenChangeExpected = false;
            return;
        }
        restoreHostState();
        if (page != null) {
            page.releaseRuntimeScenes();
        }
        page = null;
        document = null;
        pageCollection = null;
        super.onGuiClosed();
    }

    private GuidePage compilePage(LoadedContent loadedContent) {
        try {
            ParsedGuidePage parsed = PageCompiler
                .parse(loadedContent.sourcePack(), loadedContent.language(), PAGE_ID, loadedContent.source());
            return PageCompiler.compile(pageCollection, pageCollection.getExtensions(), parsed);
        } catch (Throwable t) {
            GuideDebugLog.error("[GuideNH] Failed to compile welcome popup content", t);
            return PageCompiler.buildErrorGuidePage(
                pageCollection,
                pageCollection.getExtensions(),
                loadedContent.sourcePack(),
                PAGE_ID,
                loadedContent.source(),
                "WELCOME POPUP ERROR",
                t.toString());
        }
    }

    private static Guide resolvePageCollection() {
        MutableGuide defaultGuide = GuideRegistry.getById(new ResourceLocation(GuideNH.MODID, "guidenh"));
        if (defaultGuide != null) {
            return defaultGuide;
        }

        Collection<MutableGuide> guides = GuideRegistry.getAll();
        for (MutableGuide guide : guides) {
            if (GuideNH.MODID.equals(guide.getDefaultNamespace())) {
                return guide;
            }
        }
        return guides.isEmpty() ? Guide.builder(PAGE_ID)
            .register(false)
            .watchDevelopmentSources(false)
            .build()
            : guides.iterator()
                .next();
    }

    private void renderDocument(LytRect bounds, float zoom, float scroll) {
        if (bounds.isEmpty()) return;
        int docWidth = Math.max(1, (int) (bounds.width() / zoom));
        layoutDocument(docWidth);
        renderContext
            .setViewport(new LytRect(0, Math.round(scroll), docWidth, (int) Math.ceil(bounds.height() / zoom)));
        renderContext.setScreenHeight(height);
        renderContext.setDocumentOrigin(bounds.x(), bounds.y());
        renderContext.setPreciseScrollOffsetY(scroll);
        renderContext.setZoom(zoom);
        renderContext.pushScissor(bounds);
        GL11.glPushMatrix();
        GL11.glTranslatef(bounds.x(), bounds.y(), 0f);
        GL11.glScalef(zoom, zoom, 1f);
        GL11.glTranslatef(0f, -scroll, 0f);
        try {
            document.render(renderContext);
        } catch (Throwable t) {
            GuideDebugLog.error("[GuideNH] Error rendering welcome popup", t);
        } finally {
            GL11.glPopMatrix();
            renderContext.restoreExternalRenderState();
            renderContext.popScissor();
        }
    }

    private boolean handleDocumentClick(int mouseX, int mouseY, int button) {
        if (document == null || !isInsideDocument(mouseX, mouseY)) {
            return false;
        }
        DocumentInteractionSnapshot hit = pickDocument(mouseX, mouseY);
        if (hit == null) {
            return false;
        }
        int docX = mouseX - documentX();
        int docY = mouseY - documentTop() + Math.round(scrollY);
        for (LytFlowContent content : hit.interactiveFlowTargets()) {
            if (content instanceof InteractiveElement interactive
                && interactive.mouseClicked(this, docX, docY, button, false)) {
                return true;
            }
        }
        for (LytNode current = hit.node(); current != null; current = current.getParent()) {
            if (current instanceof InteractiveElement interactive
                && interactive.mouseClicked(this, docX, docY, button, false)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private DocumentInteractionSnapshot pickDocument(int mouseX, int mouseY) {
        if (document == null || !isInsideDocument(mouseX, mouseY) || !document.hasLayout()) {
            return null;
        }
        int docX = mouseX - documentX();
        int docY = mouseY - documentTop() + Math.round(scrollY);
        return document.pick(docX, docY);
    }

    private boolean isInsideDocument(int mouseX, int mouseY) {
        return mouseX >= documentX() && mouseX < documentX() + documentWidth()
            && mouseY >= documentTop()
            && mouseY < documentBottom();
    }

    private int panelWidth() {
        return Math.min(width - 8, PANEL_MAX_WIDTH);
    }

    private int panelHeight() {
        return Math.min(height - 8, PANEL_MAX_HEIGHT);
    }

    private int panelX() {
        return (width - panelWidth()) / 2;
    }

    private int panelY() {
        return (height - panelHeight()) / 2;
    }

    private int documentX() {
        return panelX() + PANEL_PADDING;
    }

    private int documentTop() {
        return panelY() + HEADER_HEIGHT + fontRendererObj.FONT_HEIGHT + 4;
    }

    private int documentBottom() {
        return panelY() + panelHeight() - FOOTER_HEIGHT - 4;
    }

    private int documentWidth() {
        return panelWidth() - PANEL_PADDING * 2 - 10;
    }

    private int documentHeight() {
        return Math.max(1, documentBottom() - documentTop());
    }

    private float maxScrollY() {
        return Math.max(0, contentHeight() - documentHeight());
    }

    private int contentHeight() {
        return document != null ? document.getContentHeight() : 0;
    }

    private float clampScroll(float scroll) {
        return Math.max(0, Math.min(maxScrollY(), scroll));
    }

    private void setTargetScroll(float scroll) {
        targetScrollY = clampScroll(scroll);
    }

    private void updateVisualScroll() {
        long now = System.nanoTime();
        if (lastScrollUpdateNanos == 0) {
            lastScrollUpdateNanos = now;
            return;
        }
        float deltaSeconds = Math.min(0.05F, (now - lastScrollUpdateNanos) / 1_000_000_000F);
        lastScrollUpdateNanos = now;
        float delta = targetScrollY - scrollY;
        if (Math.abs(delta) <= SCROLL_SNAP_EPSILON) {
            scrollY = targetScrollY;
            return;
        }
        float blend = 1F - (float) Math.exp(-SCROLL_SHARPNESS * deltaSeconds);
        scrollY += delta * blend;
    }

    private void drawScrollbar() {
        LytRect track = scrollbarTrackRect();
        LytRect thumb = scrollbarThumbRect(track);
        drawRect(track.x(), track.y(), track.right(), track.bottom(), ColorUtils.ARGB_33262D38.getColor());
        int color = draggingScrollbar ? ColorUtils.WHITE.getColor() : ColorUtils.ARGB_99B8C0CC.getColor();
        drawRect(thumb.x(), thumb.y(), thumb.right(), thumb.bottom(), color);
    }

    private LytRect scrollbarTrackRect() {
        int top = documentTop();
        int height = Math.max(1, documentBottom() - top);
        return new LytRect(panelX() + panelWidth() - 8, top, SCROLLBAR_WIDTH, height);
    }

    private LytRect scrollbarThumbRect(LytRect track) {
        int thumbHeight = Math
            .clamp(track.height() * documentHeight() / contentHeight(), Math.min(14, track.height()), track.height());
        int thumbY = track.y() + Math.round((track.height() - thumbHeight) * scrollY / Math.max(1F, maxScrollY()));
        return new LytRect(track.x(), thumbY, track.width(), thumbHeight);
    }

    private boolean startScrollbarDrag(int mouseX, int mouseY) {
        if (maxScrollY() <= 0) {
            return false;
        }
        LytRect track = scrollbarTrackRect();
        if (!track.contains(mouseX, mouseY)) {
            return false;
        }
        LytRect thumb = scrollbarThumbRect(track);
        if (thumb.contains(mouseX, mouseY)) {
            scrollbarGrabOffsetY = mouseY - thumb.y();
        } else {
            scrollbarGrabOffsetY = thumb.height() / 2;
            updateScrollFromMouseY(mouseY);
        }
        draggingScrollbar = true;
        return true;
    }

    private void updateScrollFromMouseY(int mouseY) {
        LytRect track = scrollbarTrackRect();
        LytRect thumb = scrollbarThumbRect(track);
        int scrollRange = Math.max(1, track.height() - thumb.height());
        int relativeY = Math.clamp(mouseY - scrollbarGrabOffsetY - track.y(), 0, scrollRange);
        setTargetScroll(relativeY * maxScrollY() / scrollRange);
        scrollY = targetScrollY;
    }

    private void drawHoverTooltip(int mouseX, int mouseY) {
        if (closeButton != null && closeButton.mousePressed(mc, mouseX, mouseY)) {
            drawHoveringText(
                List.of(GuideLanguage.text("guidenh.welcome.close_hint")),
                mouseX,
                mouseY,
                fontRendererObj);
            return;
        }

        if (!showingWelcome) return;
        GuideTooltip tooltip = findDocumentTooltip(mouseX, mouseY);
        if (tooltip instanceof ItemTooltip itemTooltip) {
            drawItemTooltip(itemTooltip, mouseX, mouseY);
        } else if (tooltip instanceof TextTooltip textTooltip) {
            String text = textTooltip.getText()
                .replace("\\n", "\n");
            drawHoveringText(List.of(text), mouseX, mouseY, fontRendererObj);
        } else if (tooltip instanceof ContentTooltip contentTooltip) {
            drawContentTooltip(contentTooltip, mouseX, mouseY);
        }
    }

    private List<String> fitTooltipLines(List<String> lines, FontRenderer font) {
        int maxWidth = Math.max(1, width - 12);
        int maxLines = Math.max(1, (height - 12) / 10);
        // A wrapped row may consume a trailing space without drawing it.
        int rowBudget = maxWidth + font.getCharWidth(' ') + 1;
        List<String> fitted = new ArrayList<>();
        for (String entry : lines) {
            for (String line : TOOLTIP_LINES.split(entry)) {
                int remaining = maxLines - fitted.size();
                if (remaining == 0) {
                    fitted.set(maxLines - 1, "…");
                    return fitted;
                }
                String prefix = font.trimStringToWidth(line, (remaining + 1) * rowBudget);
                List<String> wrapped = font.getStringWidth(prefix) > maxWidth
                    ? font.listFormattedStringToWidth(prefix, maxWidth)
                    : List.of(prefix);
                if (wrapped.size() > remaining || prefix.length() < line.length()) {
                    fitted.addAll(wrapped.subList(0, Math.min(remaining - 1, wrapped.size())));
                    fitted.add("…");
                    return fitted;
                }
                fitted.addAll(wrapped);
            }
        }
        return fitted;
    }

    private LytRect tooltipBounds(List<String> lines, FontRenderer font, int mouseX, int mouseY) {
        int w = 0;
        for (String line : lines) w = Math.max(w, font.getStringWidth(line));
        int h = lines.size() > 1 ? lines.size() * 10 : 8;
        int x = mouseX + 12;
        if (x + w + 5 > width) x = mouseX - 12 - w;
        return new LytRect(
            Math.clamp(x, 5, Math.max(5, width - w - 5)),
            Math.clamp(mouseY - 12, 5, Math.max(5, height - h - 6)),
            w,
            h);
    }

    @Override
    protected void drawHoveringText(List<String> lines, int mouseX, int mouseY, FontRenderer font) {
        var fitted = fitTooltipLines(lines, font);
        var bounds = tooltipBounds(fitted, font, mouseX, mouseY);
        super.drawHoveringText(fitted, bounds.x() - 12, bounds.y() + 12, font);
    }

    @Nullable
    private GuideTooltip findDocumentTooltip(int mouseX, int mouseY) {
        DocumentInteractionSnapshot hit = pickDocument(mouseX, mouseY);
        if (hit == null) {
            return null;
        }
        int docX = mouseX - documentX();
        int docY = mouseY - documentTop() + Math.round(scrollY);
        for (LytFlowContent content : hit.interactiveFlowTargets()) {
            Optional<GuideTooltip> tooltip = GuideScreen.tryGetTooltip(content, docX, docY);
            if (tooltip.isPresent()) {
                return tooltip.get();
            }
        }
        for (LytNode current = hit.node(); current != null; current = current.getParent()) {
            Optional<GuideTooltip> tooltip = GuideScreen.tryGetTooltip(current, docX, docY);
            if (tooltip.isPresent()) {
                return tooltip.get();
            }
        }
        return null;
    }

    private void drawItemTooltip(ItemTooltip tooltip, int mouseX, int mouseY) {
        ItemStack stack = tooltip.getStack();
        if (stack == null) {
            return;
        }
        if (tooltip instanceof NeiItemTooltip neiTooltip && neiTooltip.getPermutations()
            .size() > 1) {
            drawNeiItemTooltip(neiTooltip, mouseX, mouseY);
            return;
        }
        List<String> lines = GuideItemTooltipLines.build(tooltip, mc);
        FontRenderer font = GuideItemTooltipRenderSupport.resolveFont(stack, fontRendererObj);
        drawHoveringText(lines, mouseX, mouseY, font);
    }

    private void drawNeiItemTooltip(NeiItemTooltip tooltip, int mouseX, int mouseY) {
        FontRenderer font = GuideItemTooltipRenderSupport.resolveFont(tooltip.getStack(), fontRendererObj);
        List<String> lines = fitTooltipLines(GuideItemTooltipLines.build(tooltip, mc), font);
        List<ItemStack> permutations = tooltip.getPermutations();
        int columns = Math.min(Math.min(11, permutations.size()), (width - 16) / 18);
        int maxRows = Math.max(0, ((height - 12) / 10 - lines.size()) / 2);
        int visibleCount = Math.min(Math.min(permutations.size(), 44), columns * maxRows);
        if (visibleCount <= 0) {
            drawHoveringText(lines, mouseX, mouseY, font);
            return;
        }
        int labelLines = lines.size();
        int rows = Math.ceilDiv(visibleCount, columns);
        String spacer = tooltipSpacer(font, columns * 18);
        for (int row = 0; row < rows; row++) {
            lines.add(spacer);
            lines.add(spacer);
        }
        var bounds = tooltipBounds(lines, font, mouseX, mouseY);
        int textX = bounds.x();
        int firstItemY = bounds.y() + labelLines * 10;
        super.drawHoveringText(lines, textX - 12, bounds.y() + 12, font);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        zLevel = 300F;
        itemRender.zLevel = 300F;
        try {
            int activeIndex = tooltip.getActivePermutationIndex();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            for (int index = 0; index < visibleCount; index++) {
                if (index == activeIndex) {
                    int x = textX + (index % columns) * 18;
                    int y = firstItemY + (index / columns) * 20;
                    drawRect(x, y, x + 18, y + 18, 0x66555555);
                }
            }
            GL11.glColor4f(1F, 1F, 1F, 1F);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            RenderHelper.enableGUIStandardItemLighting();
            zLevel = 400F;
            itemRender.zLevel = 400F;
            for (int index = 0; index < visibleCount; index++) {
                ItemStack candidate = permutations.get(index);
                if (candidate == null) continue;
                itemRender.renderItemAndEffectIntoGUI(
                    mc.fontRenderer,
                    mc.getTextureManager(),
                    candidate,
                    textX + (index % columns) * 18 + 1,
                    firstItemY + (index / columns) * 20 + 1);
            }
        } finally {
            itemRender.zLevel = 0F;
            zLevel = 0F;
            RenderHelper.disableStandardItemLighting();
            GL11.glPopAttrib();
        }
        for (int index = 0; index < visibleCount; index++) {
            int iconX = textX + (index % columns) * 18 + 1;
            int iconY = firstItemY + (index / columns) * 20 + 1;
            if (mouseX >= iconX && mouseX < iconX + 16 && mouseY >= iconY && mouseY < iconY + 16) {
                drawHoveringText(
                    GuideItemTooltipLines.build(
                        new NeiItemTooltip(permutations.get(index), tooltip.getHandler(), tooltip.getRecipeIndex()),
                        mc),
                    mouseX,
                    mouseY,
                    font);
                break;
            }
        }
    }

    private static String tooltipSpacer(FontRenderer font, int width) {
        int spaceWidth = Math.max(1, font.getCharWidth(' '));
        int count = Math.max(1, (width + spaceWidth - 1) / spaceWidth);
        StringBuilder value = new StringBuilder(count);
        value.append(" ".repeat(count));
        return value.toString();
    }

    private void drawContentTooltip(ContentTooltip tooltip, int mouseX, int mouseY) {
        int padding = 4;
        int left = padding + 1;
        int top = padding + 1;
        int right = width - left;
        int bottom = height - top;
        LytRect box = tooltip.layout(Math.max(1, (right - left) * 4 / 5));
        LytRect contentBounds = tooltip.getContentBounds();
        float scale = Math.min(
            1f,
            Math.min(
                (right - left) / (float) Math.max(1, box.width()),
                (bottom - top) / (float) Math.max(1, box.height())));
        int tooltipWidth = (int) Math.ceil(box.width() * scale);
        int tooltipHeight = (int) Math.ceil(box.height() * scale);
        int x = mouseX + 12;
        int y = mouseY - 12;
        if (x + tooltipWidth + padding > right) {
            x = mouseX - tooltipWidth - 12;
        }
        x = Math.clamp(x, left, Math.max(left, right - tooltipWidth));
        y = Math.clamp(y, top, Math.max(top, bottom - tooltipHeight));

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        zLevel = 300F;
        itemRender.zLevel = 300F;
        int background = ColorUtils.ARGB_F0100010.getColor();
        int borderTop = ColorUtils.ARGB_505000FF.getColor();
        int borderBottom = ColorUtils.ARGB_5028007F.getColor();
        drawGradientRect(
            x - padding,
            y - padding,
            x + tooltipWidth + padding,
            y + tooltipHeight + padding,
            background,
            background);
        drawGradientRect(x - padding, y - padding - 1, x + tooltipWidth + padding, y - padding, background, background);
        drawGradientRect(
            x - padding,
            y + tooltipHeight + padding,
            x + tooltipWidth + padding,
            y + tooltipHeight + padding + 1,
            background,
            background);
        drawGradientRect(
            x - padding - 1,
            y - padding,
            x - padding,
            y + tooltipHeight + padding,
            background,
            background);
        drawGradientRect(
            x + tooltipWidth + padding,
            y - padding,
            x + tooltipWidth + padding + 1,
            y + tooltipHeight + padding,
            background,
            background);
        drawGradientRect(x - padding, y - padding, x + tooltipWidth + padding, y - padding + 1, borderTop, borderTop);
        drawGradientRect(
            x - padding,
            y + tooltipHeight + padding - 1,
            x + tooltipWidth + padding,
            y + tooltipHeight + padding,
            borderBottom,
            borderBottom);
        drawGradientRect(
            x - padding,
            y - padding + 1,
            x - padding + 1,
            y + tooltipHeight + padding - 1,
            borderTop,
            borderBottom);
        drawGradientRect(
            x + tooltipWidth + padding - 1,
            y - padding + 1,
            x + tooltipWidth + padding,
            y + tooltipHeight + padding - 1,
            borderTop,
            borderBottom);

        contentTooltipRenderContext
            .setViewport(new LytRect(contentBounds.x(), contentBounds.y(), box.width(), box.height()));
        contentTooltipRenderContext.setScreenHeight(height);
        int contentX = x - Math.round(contentBounds.x() * scale);
        int contentY = y - Math.round(contentBounds.y() * scale);
        contentTooltipRenderContext.setDocumentOrigin(contentX, contentY);
        contentTooltipRenderContext.setScrollOffsetY(0);
        contentTooltipRenderContext.setZoom(scale);
        GL11.glPushMatrix();
        GL11.glTranslatef(contentX, contentY, 300F);
        GL11.glScalef(scale, scale, 1F);
        try {
            tooltip.getContent()
                .render(contentTooltipRenderContext);
        } catch (Throwable ignored) {
            // Keep preview hover robust even if rich tooltip content fails.
        } finally {
            GL11.glPopMatrix();
            contentTooltipRenderContext.restoreExternalRenderState();
            zLevel = 0F;
            itemRender.zLevel = 0F;
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
    }

    private GuiConfirmOpenLink createExternalLinkConfirmScreen(URI uri) {
        return new GuiConfirmOpenLink(this, uri.toString(), EXTERNAL_LINK_CONFIRM_ID, false) {

            @Override
            protected void keyTyped(char typedChar, int keyCode) {
                if (keyCode == Keyboard.KEY_ESCAPE) {
                    GuideWelcomeScreen.this.confirmClicked(false, EXTERNAL_LINK_CONFIRM_ID);
                    return;
                }
                super.keyTyped(typedChar, keyCode);
            }
        };
    }

    private void browseExternalUrl(URI uri) {
        try {
            Desktop.getDesktop()
                .browse(uri);
        } catch (Exception e) {
            GuideDebugLog.warnAlways("[GuideNH] Failed to open external welcome link {}", uri, e);
        }
    }

}
