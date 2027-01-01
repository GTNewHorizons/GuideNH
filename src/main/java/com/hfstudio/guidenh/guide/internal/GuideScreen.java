package com.hfstudio.guidenh.guide.internal;

import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.hfstudio.guidenh.ClientProxy;
import com.hfstudio.guidenh.client.capture.api.CaptureNavigationOwner;
import com.hfstudio.guidenh.client.capture.api.CaptureNavigationState;
import com.hfstudio.guidenh.client.command.GuideNhClientBridgeController;
import com.hfstudio.guidenh.client.gui.StandaloneContainerScreen;
import com.hfstudio.guidenh.client.hotkey.GuidePageHistoryHotkey;
import com.hfstudio.guidenh.client.hotkey.OpenGuideHotkey;
import com.hfstudio.guidenh.config.GuideLanguageConfig;
import com.hfstudio.guidenh.config.ModConfig;
import com.hfstudio.guidenh.guide.Guide;
import com.hfstudio.guidenh.guide.GuideAnchor;
import com.hfstudio.guidenh.guide.GuidePage;
import com.hfstudio.guidenh.guide.GuidePageIcon;
import com.hfstudio.guidenh.guide.PageAnchor;
import com.hfstudio.guidenh.guide.color.ColorUtils;
import com.hfstudio.guidenh.guide.compiler.AnchorIndexer;
import com.hfstudio.guidenh.guide.compiler.Frontmatter;
import com.hfstudio.guidenh.guide.compiler.FrontmatterPageMeta;
import com.hfstudio.guidenh.guide.compiler.PageCompiler;
import com.hfstudio.guidenh.guide.compiler.ParsedGuidePage;
import com.hfstudio.guidenh.guide.document.DefaultStyles;
import com.hfstudio.guidenh.guide.document.LytRect;
import com.hfstudio.guidenh.guide.document.block.LytBindingIcon;
import com.hfstudio.guidenh.guide.document.block.LytDocument;
import com.hfstudio.guidenh.guide.document.block.LytHeading;
import com.hfstudio.guidenh.guide.document.block.LytItemImage;
import com.hfstudio.guidenh.guide.document.block.LytNode;
import com.hfstudio.guidenh.guide.document.block.LytParagraph;
import com.hfstudio.guidenh.guide.document.block.LytSlot;
import com.hfstudio.guidenh.guide.document.block.LytVisitor;
import com.hfstudio.guidenh.guide.document.flow.LytBindingLink;
import com.hfstudio.guidenh.guide.document.flow.LytFlowAnchor;
import com.hfstudio.guidenh.guide.document.flow.LytFlowContent;
import com.hfstudio.guidenh.guide.document.flow.LytFlowInlineBlock;
import com.hfstudio.guidenh.guide.document.flow.LytFlowLink;
import com.hfstudio.guidenh.guide.document.flow.LytFlowText;
import com.hfstudio.guidenh.guide.document.interaction.ContentTooltip;
import com.hfstudio.guidenh.guide.document.interaction.DocumentDragTarget;
import com.hfstudio.guidenh.guide.document.interaction.DocumentInteractionSnapshot;
import com.hfstudio.guidenh.guide.document.interaction.FluidContent;
import com.hfstudio.guidenh.guide.document.interaction.GuideTooltip;
import com.hfstudio.guidenh.guide.document.interaction.InteractiveElement;
import com.hfstudio.guidenh.guide.document.interaction.ItemTooltip;
import com.hfstudio.guidenh.guide.document.interaction.TextTooltip;
import com.hfstudio.guidenh.guide.editor.GuideEditorActionContribution;
import com.hfstudio.guidenh.guide.indices.CategoryIndex;
import com.hfstudio.guidenh.guide.indices.PageIndex;
import com.hfstudio.guidenh.guide.internal.compile.CompileWorker;
import com.hfstudio.guidenh.guide.internal.datadriven.DataDrivenGuideLoader;
import com.hfstudio.guidenh.guide.internal.datadriven.GuidePageResourceSelector;
import com.hfstudio.guidenh.guide.internal.debug.DebugComponent;
import com.hfstudio.guidenh.guide.internal.debug.DebugComponent.ComponentEntry;
import com.hfstudio.guidenh.guide.internal.debug.DebugComponent.DocumentGeometry;
import com.hfstudio.guidenh.guide.internal.debug.GuideDebugOverlay;
import com.hfstudio.guidenh.guide.internal.debug.ScreenDebugComponents;
import com.hfstudio.guidenh.guide.internal.editor.autocomplete.AutocompleteCommit;
import com.hfstudio.guidenh.guide.internal.editor.autocomplete.GuideEditorAutocompleteController;
import com.hfstudio.guidenh.guide.internal.editor.gui.EditorTextInsertion;
import com.hfstudio.guidenh.guide.internal.editor.gui.SceneEditorMultilineTextArea;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideEditorScrollMap;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorAction;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorActionRegistry;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorConflictPrompt;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorContextMenu;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorFileStore;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorLayoutMode;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorMerge;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorNewPagePrompt;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorSourceState;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorState;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorTextActions;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorUndoHistory;
import com.hfstudio.guidenh.guide.internal.editor.guide.GuideScreenEditorUnsavedPrompt;
import com.hfstudio.guidenh.guide.internal.editor.reference.GuideEditorReferenceScreen;
import com.hfstudio.guidenh.guide.internal.fluid.FluidGuideTargetResolver;
import com.hfstudio.guidenh.guide.internal.fluid.FluidStackSpec;
import com.hfstudio.guidenh.guide.internal.fluid.FluidStacks;
import com.hfstudio.guidenh.guide.internal.fluid.GuideContentTargetResolver;
import com.hfstudio.guidenh.guide.internal.home.GuideScreenHomeHistory;
import com.hfstudio.guidenh.guide.internal.home.HomePageController;
import com.hfstudio.guidenh.guide.internal.home.HomePageDataBuilder;
import com.hfstudio.guidenh.guide.internal.home.HomePageLayout;
import com.hfstudio.guidenh.guide.internal.host.LytHost;
import com.hfstudio.guidenh.guide.internal.host.NavigationState;
import com.hfstudio.guidenh.guide.internal.input.GuideKeyBindingSupport;
import com.hfstudio.guidenh.guide.internal.item.RegionWandExporter;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;
import com.hfstudio.guidenh.guide.internal.markdown.CodeBlockClipboardService;
import com.hfstudio.guidenh.guide.internal.recipe.LytNeiRecipeBox;
import com.hfstudio.guidenh.guide.internal.recipe.NeiItemTooltip;
import com.hfstudio.guidenh.guide.internal.screen.GuideIconButton;
import com.hfstudio.guidenh.guide.internal.screen.GuideNavBar;
import com.hfstudio.guidenh.guide.internal.screen.GuideNavBar.ContextTarget;
import com.hfstudio.guidenh.guide.internal.screen.GuideNavBar.ExpansionChange;
import com.hfstudio.guidenh.guide.internal.screen.GuideNavBarState;
import com.hfstudio.guidenh.guide.internal.screen.GuideNavProjection;
import com.hfstudio.guidenh.guide.internal.screen.GuideSettingsScreen;
import com.hfstudio.guidenh.guide.internal.search.GuideFluidLinksPage;
import com.hfstudio.guidenh.guide.internal.search.GuideItemLinksPage;
import com.hfstudio.guidenh.guide.internal.search.GuideSearchPage;
import com.hfstudio.guidenh.guide.internal.search.GuideSearchResultDocumentBuilder;
import com.hfstudio.guidenh.guide.internal.search.GuideSearchSnippetFormatter;
import com.hfstudio.guidenh.guide.internal.search.GuideTargetSelection;
import com.hfstudio.guidenh.guide.internal.structure.GuideStructureData;
import com.hfstudio.guidenh.guide.internal.tooltip.GuideItemTooltipLines;
import com.hfstudio.guidenh.guide.internal.tooltip.GuideItemTooltipRenderSupport;
import com.hfstudio.guidenh.guide.internal.util.DisplayScale;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;
import com.hfstudio.guidenh.guide.layout.LayoutContext;
import com.hfstudio.guidenh.guide.layout.MinecraftFontMetrics;
import com.hfstudio.guidenh.guide.mediawiki.MediaWikiExternalLinkSupport;
import com.hfstudio.guidenh.guide.mediawiki.MediaWikiPageIds;
import com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialCatalog;
import com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialGeneratedBlock;
import com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialPageIds;
import com.hfstudio.guidenh.guide.mediawiki.template.MediaWikiTemplateDefinition;
import com.hfstudio.guidenh.guide.mediawiki.template.MediaWikiTemplateRepository;
import com.hfstudio.guidenh.guide.navigation.NavigationNode;
import com.hfstudio.guidenh.guide.navigation.NavigationTree;
import com.hfstudio.guidenh.guide.render.GuideFontCompat;
import com.hfstudio.guidenh.guide.render.VanillaRenderContext;
import com.hfstudio.guidenh.guide.scene.LytGuidebookScene;
import com.hfstudio.guidenh.guide.scene.annotation.DiamondAnnotation;
import com.hfstudio.guidenh.guide.scene.support.GuideBlockDisplayResolver;
import com.hfstudio.guidenh.guide.scene.support.GuideDebugLog;
import com.hfstudio.guidenh.guide.scene.support.GuideEntityDisplayResolver;
import com.hfstudio.guidenh.guide.sound.GuideSoundPlayback;
import com.hfstudio.guidenh.guide.style.TextStyle;
import com.hfstudio.guidenh.guide.syntax.GuideSyntaxModel;
import com.hfstudio.guidenh.guide.syntax.InsertTemplate;
import com.hfstudio.guidenh.guide.syntax.SyntaxEnvironment;
import com.hfstudio.guidenh.guide.syntax.SyntaxReplacement;
import com.hfstudio.guidenh.guide.ui.GuideUiHost;
import com.hfstudio.guidenh.integration.nei.GuideScreenNeiBridge;
import com.hfstudio.guidenh.libs.unist.UnistPoint;

import codechicken.nei.guihook.IGuiHotkeyListener;
import cpw.mods.fml.common.Optional.Interface;

@Interface(modid = "NotEnoughItems", iface = "codechicken.nei.guihook.IGuiHotkeyListener")
public class GuideScreen extends GuiContainer
    implements GuideUiHost, GuiYesNoCallback, GuideScreenNeiBridge.EditorAccess, DebugComponent,
    StandaloneContainerScreen, CaptureNavigationOwner, IGuiHotkeyListener {

    public static final int PANEL_MARGIN = 20;
    public static final int PANEL_PADDING = 8;

    public static final int BG_COLOR = ColorUtils.ARGB_E0101010.getColor();
    public static final int BG_BORDER = ColorUtils.PANEL_BORDER.getColor();

    public static final ResourceLocation BG_TEXTURE = new ResourceLocation(
        "guidenh",
        "textures/gui/sprites/background.png");
    public static final ResourceLocation HOME_LOGO_SOURCE = new ResourceLocation("guidenh", "home_logo");
    public static final String HOME_LOGO_RESOURCE_PATH = "/assets/logo.png";

    public static float BACKGROUND_ALPHA = 0.7f;
    public static int BACKGROUND_DIM_COLOR = ColorUtils.ARGB_34101018.getColor();

    @Nullable
    private static ResourceLocation homeLogoTexture;
    private static int homeLogoWidth = -1;
    private static int homeLogoHeight = -1;

    @Nullable
    private Guide guide;
    @Nullable
    private final Guide localGuide;
    private final NavigationState navigationState;
    private GuideScreenRoute currentRoute;
    private PageAnchor currentAnchor;
    @Nullable
    private GuideScreenViewState pendingRestoreViewState;
    @Nullable
    private final GuiScreen parentScreen;
    @Nullable
    private GuidePage currentPage;
    @Nullable
    private LytDocument document;
    private boolean pageLoadInProgress;
    private boolean temporaryNavigation;
    private int pageLoadRequestId;
    private int pendingPageLoadRequestId;

    // Page history is managed by NavigationState (survives screen close/reopen).

    private int scrollY;
    private float visualScrollY;
    private boolean pendingAnchorScroll;
    private float currentZoom = 1.0f;
    private float currentVisualScale = 1.0f;
    private int lastLayoutWidth = -1;
    private int lastLayoutVisualScalePermille = -1;
    private long lastPageWheelScrollAtMillis;
    private int lastPanelX = Integer.MIN_VALUE;
    private int lastPanelY = Integer.MIN_VALUE;
    private int lastPanelW = Integer.MIN_VALUE;
    private int lastPanelH = Integer.MIN_VALUE;

    private int panelX, panelY, panelW, panelH;
    private int contentX, contentY, contentW, contentH;
    private int previousNeiLayoutXSize;
    private int previousNeiLayoutGuiLeft;
    private int activeNeiLayoutWidth;
    private int neiLayoutDepth;
    private int neiLayoutVersion;
    private boolean neiLayoutActive;

    @Nullable
    private LytGuidebookScene activeScene;
    @Nullable
    private DocumentDragTarget activeDocumentDragTarget;

    private boolean draggingScrollbar = false;
    private int scrollbarGrabOffsetY = 0;
    private boolean draggingDocument = false;
    private int dragLastMouseY = 0;

    private GuideIconButton btnSearch, btnHomePage, btnBack, btnForward, btnFullWidth, btnSettings, btnClose;
    private GuideIconButton btnGuideEditorReference;
    private GuideIconButton btnGuideEditorToggle, btnGuideEditorAutosave, btnGuideEditorSave, btnGuideEditorLayoutSplit,
        btnGuideEditorLayoutEditorOnly, btnGuideEditorLayoutPreviewOnly, btnGuideEditorAdvancedToggle;
    public static final int TOOLBAR_H = 16;
    public static final int TOOLBAR_GAP = 3;
    private static final int GUIDE_EDITOR_TOOLBAR_H = 16;
    private static final int GUIDE_EDITOR_MIN_SPLIT_PANE_W = 15;
    private static final int SCROLLBAR_W = SceneEditorMultilineTextArea.SCROLLBAR_SIZE;
    private static final int SCROLLBAR_OUTLINE_LABEL_MAX_WIDTH = 132;
    private static final int SCROLLBAR_OUTLINE_LABEL_PADDING_X = 5;
    private static final int SCROLLBAR_OUTLINE_LABEL_PADDING_Y = 4;
    private static final int SCROLLBAR_OUTLINE_LABEL_GAP = 6;
    private static final int GUIDE_EDITOR_DIVIDER_HOVER_DELAY_MILLIS = 1000;
    private static final int AUTOCOMPLETE_CURSOR_GAP_Y = 2;
    private static final long GUIDE_EDITOR_SAFETY_AUTOSAVE_INTERVAL_MILLIS = 5L * 60L * 1000L;
    private static final long GUIDE_EDITOR_NAVIGATION_REFRESH_DELAY_MILLIS = 1500L;
    private static final int NON_FULL_WIDTH_DEFAULT_PERCENT = 90;
    private static final int NON_FULL_WIDTH_NEI_DEFAULT_PERCENT = 75;
    private static final int NON_FULL_WIDTH_MIN_SIZE = 100;
    private static final float NARROW_READING_DISABLED_RATIO = 0.0f;
    private static final String[] LOADING_DOT_SUFFIXES = { "", ".", "..", "..." };

    /**
     * Minimal document shown while waiting for background compilation.
     */
    private static final LytDocument LOADING_DOCUMENT = buildLoadingDocument();

    private static LytDocument buildLoadingDocument() {
        LytDocument doc = new LytDocument();
        LytParagraph para = new LytParagraph();
        para.setStyle(
            TextStyle.builder()
                .color(ColorUtils.MC_GRAY)
                .build());
        para.appendText("Loading...");
        doc.append(para);
        return doc;
    }

    private boolean fullWidth;

    private final GuideNavBar navBar = new GuideNavBar();
    private final GuideBookmarkState bookmarkState;
    private final GuideScreenHomeHistory homeHistory = GuideScreenHomeHistory.shared();
    private final HomePageDataBuilder homePageDataBuilder = new HomePageDataBuilder();
    private final HomePageController homePageController = new HomePageController();
    private final MinecraftFontMetrics layoutFontMetrics = new MinecraftFontMetrics();
    private final CodeBlockClipboardService codeBlockClipboardService = new CodeBlockClipboardService();
    private final GuideDebugOverlay debugOverlay = new GuideDebugOverlay();
    private final ScreenDebugComponents screenDebugComponents = new ScreenDebugComponents();
    private final GuideScreenScrollbarOutline scrollbarOutline = new GuideScreenScrollbarOutline();
    private final GuideScreenEditorFileStore guideEditorFileStore = GuideScreenEditorFileStore.createDefault();
    private final Map<Integer, GuideIconButton> guideEditorActionButtons = new LinkedHashMap<>();

    private final VanillaRenderContext reusableRenderCtx = new VanillaRenderContext(LytRect.empty(), 0);
    private final VanillaRenderContext reusableContentTooltipCtx = new VanillaRenderContext(LytRect.empty(), 0);
    // Reuse rect records on hot render paths when geometry has not changed.
    @Nullable
    private LytRect cachedViewportRect;
    @Nullable
    private LytRect cachedScissorRect;
    @Nullable
    private LytRect cachedContentTooltipViewport;
    @Nullable
    private DocumentInteractionState cachedInteractionState;
    @Nullable
    private DocumentInteractionState cachedGuideEditorPreviewInteractionState;
    @Nullable
    private LytGuidebookScene hoveredScene;

    @Nullable
    private GuiTextField searchField;
    @Nullable
    private GuiTextField specialSearchField;
    @Nullable
    private LytRect specialSearchFieldBounds;
    @Nullable
    private LytDocument searchDocument;
    @Nullable
    private String cachedSearchQuery;
    private long cachedSearchIndexRevision = -1L;
    private long searchDocumentRebuildAfterNanos;

    // Tracks the item stack whose tooltip was rendered last frame, for the G-key disambiguation hotkey.
    @Nullable
    private ItemStack hoveredItemStack;
    // Tick counter for the in-guide G-key hold-to-open-item-links feature.
    private GuideTargetSelection resourceTargetSelection;
    // The item stack captured at the start of a G-key hold gesture; cleared when the key is released.
    @Nullable
    private String currentPageTitle = "";
    private LytParagraph pageTitle;
    @Nullable
    private LytRect cachedTitleViewport;
    private int cachedTitleLayoutWidth = -1;
    @Nullable
    private LytDocument layoutDocument;
    private String cachedBottomBarText;
    @Nullable
    private GuidePage cachedBottomBarPage;
    private int cachedBottomBarWidth;
    @Nullable
    private String cachedTooltipText;
    private int cachedTooltipWrapWidth;
    @Nullable
    private List<String> cachedTooltipLines;
    @Nullable
    private LytRect cachedPreviewViewport;
    @Nullable
    private LytRect cachedPreviewScissor;
    @Nullable
    private SceneEditorMultilineTextArea guideEditorTextArea;
    @Nullable
    private GuideScreenEditorContextMenu guideEditorContextMenu;
    @Nullable
    private GuideScreenContextMenu homePageContextMenu;
    @Nullable
    private GuideScreenContextMenu navBarContextMenu;
    @Nullable
    private ContextTarget navBarContextTarget;
    @Nullable
    private ParsedGuidePage guideEditorDraftPage;
    @Nullable
    private GuidePage guideEditorPreviewPage;
    @Nullable
    private String guideEditorDraftSource;
    @Nullable
    private String guideEditorSavedSource;
    private boolean guideEditorExternalFileCheckEnabled;
    private boolean guideEditorDirty;
    private boolean guideEditorPreviewDirty = true;
    private long guideEditorNextSaveAtMillis;
    private long guideEditorNextSafetySaveAtMillis;
    private long guideEditorNextPreviewCompileAtMillis;
    private long guideEditorNextExternalCheckAtMillis;
    private long guideEditorNextNavigationRefreshAtMillis;
    private boolean guideEditorNavigationRefreshPending;
    private boolean guideEditorDraggingDivider;
    private int guideEditorDividerGrabOffset;
    private boolean guideEditorDraggingPreviewScrollbar;
    private boolean guideEditorTextSelectionDrag;
    private int guideEditorPreviewScrollbarGrabOffset;
    private int guideEditorPreviewScrollY;
    @Nullable
    private GuideEditorScrollMap guideEditorScrollMap;
    private int guideEditorPreviewVisualScalePermille = -1;
    private long guideEditorDividerHoverStartedAtMillis;
    private int guideEditorActionToolbarBottom;
    private int guideEditorEditorTop;
    private boolean guideEditorCloseConfirmed;
    private boolean guideEditorSkipNextInitDraftReload;
    private boolean guideEditorSuppressUndoRecording;
    private boolean guideEditorSuppressReloadFromEditorApply;
    private boolean guideEditorSuppressTextFocusUntilGuideHotkeyRelease;
    private GuideScreenEditorLayoutMode guideEditorLayoutMode = GuideScreenEditorLayoutMode.SPLIT;
    private boolean guideEditorAdvancedToolbarVisible;
    private int guideEditorDividerPercent = GuideScreenEditorState.getDividerPercent();
    private final GuideScreenEditorUndoHistory guideEditorUndoHistory = new GuideScreenEditorUndoHistory(100);
    private final GuideEditorAutocompleteController autocompleteController = new GuideEditorAutocompleteController();
    @Nullable
    private GuideSyntaxModel autocompleteModel;

    public static final int SEARCH_FIELD_H = 12;
    public static final int SEARCH_FIELD_GAP = 6;
    public static final int SEARCH_MAX_QUERY_LENGTH = 128;
    public static final int SEARCH_RESULT_ICON_AND_GAP = 22;
    public static final int SEARCH_RESULT_TITLE_GAP = 8;
    public static final int SEARCH_PATH_MAX_CHARS = 20;
    private static final long SEARCH_QUERY_DEBOUNCE_NANOS = 75_000_000L;
    public static final String ASCII_ELLIPSIS = "...";
    public static final int SEARCH_TOOLBAR_FIELD_Y_OFFSET = 5;
    private static final int SPECIAL_SEARCH_BACKGROUND_PADDING_X = 4;
    private static final int SPECIAL_SEARCH_BACKGROUND_PADDING_Y = 3;
    private static final int SPECIAL_SEARCH_TOP_MARGIN = 0;
    private static final int SPECIAL_SEARCH_DIVIDER_GAP = 6;
    private static final int SPECIAL_SEARCH_DIVIDER_HEIGHT = 1;
    private static final int SPECIAL_SEARCH_WIDTH_PERCENT = 40;
    private static final int EXTERNAL_LINK_CONFIRM_ID = 1;
    private static final long SCENE_REGISTRATION_BUDGET_NANOS = 1_000_000L;

    @Nullable
    private URI pendingExternalUri;

    private final Set<String> registeredSceneLabels = new LinkedHashSet<>();
    private final Deque<PendingSceneRegistration> pendingSceneRegistrations = new ArrayDeque<>();
    private final Set<String> queuedSceneRegistrationLabels = new LinkedHashSet<>();
    private int lastMouseX;
    private int lastMouseY;
    private int guideMouseEventButton = -1;
    private long guideLastMouseEvent;
    private int guideTouchValue;
    private boolean temporaryScreenChangeExpected;
    private long captureNavigationDepartedAt;
    private long lastVisualUpdateNanos;

    public static class SceneButtonHit {

        final LytGuidebookScene scene;
        final GuideIconButton.Role role;

        private SceneButtonHit(LytGuidebookScene scene, GuideIconButton.Role role) {
            this.scene = scene;
            this.role = role;
        }
    }

    private static class PendingSceneRegistration {

        private final GuidePage page;
        private final int sceneIndex;
        private final String label;

        private PendingSceneRegistration(GuidePage page, int sceneIndex, String label) {
            this.page = page;
            this.sceneIndex = sceneIndex;
            this.label = label;
        }
    }

    private static class GuideScreenNoopContainer extends Container {

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    public static class DocumentInteractionState {

        final LytDocument document;
        final int mouseX;
        final int mouseY;
        final int contentX;
        final int contentY;
        final int contentW;
        final int contentH;
        final int scrollY;
        final int tooltipX;
        final int tooltipY;
        final int tooltipW;
        final int tooltipH;
        final int docX;
        final int docY;
        @Nullable
        final DocumentInteractionSnapshot hit;
        @Nullable
        final LytGuidebookScene scene;
        @Nullable
        final SceneButtonHit sceneButtonHit;

        private DocumentInteractionState(LytDocument document, int mouseX, int mouseY, int contentX, int contentY,
            int contentW, int contentH, int scrollY, int tooltipX, int tooltipY, int tooltipW, int tooltipH, int docX,
            int docY, @Nullable DocumentInteractionSnapshot hit, @Nullable LytGuidebookScene scene,
            @Nullable SceneButtonHit sceneButtonHit) {
            this.document = document;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            this.contentX = contentX;
            this.contentY = contentY;
            this.contentW = contentW;
            this.contentH = contentH;
            this.scrollY = scrollY;
            this.tooltipX = tooltipX;
            this.tooltipY = tooltipY;
            this.tooltipW = tooltipW;
            this.tooltipH = tooltipH;
            this.docX = docX;
            this.docY = docY;
            this.hit = hit;
            this.scene = scene;
            this.sceneButtonHit = sceneButtonHit;
        }

        private boolean matches(LytDocument document, int mouseX, int mouseY, int contentX, int contentY, int contentW,
            int contentH, int scrollY) {
            return this.document == document && this.mouseX == mouseX
                && this.mouseY == mouseY
                && this.contentX == contentX
                && this.contentY == contentY
                && this.contentW == contentW
                && this.contentH == contentH
                && this.scrollY == scrollY;
        }
    }

    private Iterable<LytFlowContent> flowTargets(@Nullable DocumentInteractionSnapshot hit) {
        return hit != null ? hit.flowPath()
            .targets() : List.of();
    }

    private Iterable<LytFlowContent> interactiveFlowTargets(@Nullable DocumentInteractionSnapshot hit) {
        return hit != null ? hit.interactiveFlowTargets() : List.of();
    }

    private GuideScreen(GuideScreenRoute route, @Nullable GuideScreenViewState restoreViewState,
        @Nullable GuiScreen parentScreen) {
        this(route, restoreViewState, parentScreen, null);
    }

    protected GuideScreen(Guide localGuide, PageAnchor initialAnchor, GuiScreen parentScreen) {
        this(GuideScreenRoute.content(localGuide.getId(), initialAnchor), null, parentScreen, localGuide);
    }

    private GuideScreen(GuideScreenRoute route, @Nullable GuideScreenViewState restoreViewState,
        @Nullable GuiScreen parentScreen, @Nullable Guide localGuide) {
        super(new GuideScreenNoopContainer());
        this.localGuide = localGuide;
        this.navigationState = localGuide == null ? ClientProxy.getLytHost()
            .getNavigation()
            : new NavigationState(
                id -> localGuide.getId()
                    .equals(id) ? localGuide : null);
        this.bookmarkState = localGuide == null ? GuideBookmarkState.getSharedInstance() : new GuideBookmarkState();
        this.currentRoute = route;
        this.pendingRestoreViewState = restoreViewState;
        this.parentScreen = parentScreen;
        applyRoute(route);
        pageTitle = new LytParagraph();
        pageTitle.setStyle(DefaultStyles.HEADING1);
        try {
            this.fullWidth = ModConfig.ui.fullWidth;
        } catch (Throwable ignored) {
            this.fullWidth = false;
        }
        try {
            navBar.setPinned(localGuide != null || ModConfig.ui.guideNavigationPinned);
        } catch (Throwable ignored) {
            navBar.setPinned(false);
        }
        navBar.activateGuide(
            route.guideId(),
            navigationState.recallNavigationState(route.guideId()),
            null,
            bookmarkState,
            route.isContent() && currentAnchor != null ? currentAnchor.pageId() : null,
            null);
        // The editor may already be enabled when the screen opens, so the template section is populated here
        // as well as when the toggle changes.
        refreshNavigationTemplateRows();
        navBar.setOnExpansionChanged((changes, allCollapsed) -> {
            ResourceLocation currentGuideId = guide != null ? guide.getId() : null;
            updateSavedExpansionStates(changes, currentGuideId);
            if (allCollapsed || changes.stream()
                .anyMatch(change -> !Objects.equals(currentGuideId, change.guideId()))) {
                rememberNavigationState();
            }
        });
    }

    public static void open(ResourceLocation guideId, @Nullable PageAnchor anchor) {
        open(contentState(guideId, anchor), false);
    }

    public static void openFromGuideHotkey(ResourceLocation guideId, @Nullable PageAnchor anchor) {
        open(contentState(guideId, anchor), true);
    }

    public static void openFromHomeHotkey() {
        GuideScreenViewState remembered = ClientProxy.getLytHost()
            .getNavigation()
            .getMostRecentPageHistory();
        open(remembered != null ? remembered : GuideScreenViewState.home(), false);
    }

    public static void openHomePage() {
        open(GuideScreenViewState.home(), false);
    }

    public static void openFromGuideHotkey(GuideTargetSelection selection) {
        if (selection.size() == 0) return;
        var first = selection.targets()
            .getFirst();
        PageAnchor anchor = selection.size() == 1 ? first.page() : new PageAnchor(GuideTargetSelection.PAGE_ID, null);
        open(contentState(first.guideId(), anchor), true, selection);
    }

    private static void open(GuideScreenViewState initialState, boolean openedFromGuideHotkey) {
        open(initialState, openedFromGuideHotkey, null);
    }

    private static void open(GuideScreenViewState initialState, boolean openedFromGuideHotkey,
        @Nullable GuideTargetSelection selection) {
        if (initialState == null || initialState.route() == null) {
            initialState = GuideScreenViewState.home();
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof GuideScreen currentGuideScreen) {
            currentGuideScreen.rememberNavigationState();
        }
        closeActiveContainerBeforeOpening(mc);
        GuiScreen parent = captureParentScreen(mc.currentScreen);
        var screen = new GuideScreen(initialState.route(), initialState, parent);
        screen.resourceTargetSelection = selection;
        screen.guideEditorSuppressTextFocusUntilGuideHotkeyRelease = openedFromGuideHotkey
            && OpenGuideHotkey.isKeyHeld();
        GuideSoundPlayback.stopAll();
        mc.displayGuiScreen(screen);
        if (ModConfig.ui.welcomePopupEnabled) screen.openSettings(true);
    }

    private static void closeActiveContainerBeforeOpening(Minecraft minecraft) {
        if (minecraft.thePlayer == null || minecraft.thePlayer.openContainer == null
            || minecraft.thePlayer.openContainer == minecraft.thePlayer.inventoryContainer) {
            return;
        }
        minecraft.thePlayer.closeScreen();
    }

    private void openSettings(boolean firstOpen) {
        prepareForTemporaryScreenChange();
        mc.displayGuiScreen(new GuideSettingsScreen(this, firstOpen));
    }

    private static GuideScreenViewState contentState(ResourceLocation guideId, @Nullable PageAnchor anchor) {
        GuideScreenRoute route = contentRoute(guideId, anchor);
        return route != null ? GuideScreenViewState.of(route, 0) : GuideScreenViewState.home();
    }

    @Nullable
    private static GuideScreenRoute contentRoute(ResourceLocation guideId, @Nullable PageAnchor anchor) {
        MutableGuide guide = GuideRegistry.getById(guideId);
        if (guide == null) {
            GuideDebugLog.warn("GuideScreen.open: no guide registered with id {}", guideId);
            return null;
        }
        if (anchor == null) {
            GuideScreenViewState remembered = ClientProxy.getLytHost()
                .getNavigation()
                .getMostRecentPageHistory();
            if (remembered != null && remembered.route() != null) {
                return remembered.route();
            }
            return GuideScreenRoute.home();
        }
        return GuideScreenRoute.content(guideId, anchor);
    }

    @Nullable
    private static GuiScreen captureParentScreen(@Nullable GuiScreen currentScreen) {
        if (currentScreen instanceof GuideScreen guideScreen) {
            return guideScreen.parentScreen;
        }
        if (currentScreen instanceof GuiContainer) {
            return null;
        }
        return currentScreen;
    }

    @Nullable
    public static GuideScreen current() {
        var screen = Minecraft.getMinecraft().currentScreen;
        return screen instanceof GuideScreen gs ? gs : null;
    }

    public static boolean toggleEditorModeFromCommand() {
        GuideScreen screen = current();
        if (screen != null) {
            return screen.toggleGuideEditorEnabled();
        }
        boolean enabled = !GuideScreenEditorState.isEnabled();
        GuideScreenEditorState.setEnabled(enabled);
        return enabled;
    }

    @Nullable
    public ResourceLocation getCurrentPageId() {
        return currentAnchor != null ? currentAnchor.pageId() : null;
    }

    public boolean isShowingGuide(ResourceLocation guideId) {
        return guide != null && guide.getId()
            .equals(guideId);
    }

    public List<Guide> captureGuides(boolean all) {
        if (all && localGuide == null) return new ArrayList<>(GuideRegistry.getAll());
        return guide == null ? List.of() : List.of(guide);
    }

    public boolean canPreviewNavigation() {
        return !isGuideEditorActive() || guideEditorDraftPage != null && guideEditorDraftSource != null;
    }

    public NavigationPreview beginNavigationPreview() {
        return new NavigationPreview();
    }

    @Override
    public CaptureNavigationState preserveCaptureNavigation() {
        return new CaptureNavigationLease();
    }

    public class CaptureNavigationLease implements CaptureNavigationState {

        @Override
        public void depart() {
            if (captureNavigationDepartedAt != 0) return;
            updateGuideEditorTextFromArea();
            captureNavigationDepartedAt = System.currentTimeMillis();
            prepareForTemporaryScreenChange();
        }

        @Override
        public void returning() {
            if (captureNavigationDepartedAt == 0) return;
            guideEditorSkipNextInitDraftReload = true;
            long delay = Math.max(0, System.currentTimeMillis() - captureNavigationDepartedAt);
            if (guideEditorNextSaveAtMillis > 0) guideEditorNextSaveAtMillis += delay;
            if (guideEditorNextSafetySaveAtMillis > 0) guideEditorNextSafetySaveAtMillis += delay;
            if (guideEditorNextExternalCheckAtMillis > 0) guideEditorNextExternalCheckAtMillis += delay;
            if (guideEditorNextNavigationRefreshAtMillis > 0) guideEditorNextNavigationRefreshAtMillis += delay;
            captureNavigationDepartedAt = 0;
        }

        @Override
        public void close() {
            cancelTemporaryScreenChange();
            if (mc.currentScreen == GuideScreen.this) returning();
        }
    }

    public class NavigationPreview implements AutoCloseable {

        private final GuideScreenViewState original = captureCurrentViewState();
        private final boolean previous = temporaryNavigation;
        private final GuideScreen view;
        private final boolean detached;
        private final CaptureNavigationState navigation = preserveCaptureNavigation();
        private boolean returned;
        private boolean closed;

        public NavigationPreview() {
            detached = isGuideEditorActive();
            if (detached) {
                if (!canPreviewNavigation()) throw new IllegalStateException("The editor draft is not ready");
                updateGuideEditorTextFromArea();
                ParsedGuidePage draft = PageCompiler.parse(
                    guideEditorDraftPage.getSourcePack(),
                    guideEditorDraftPage.getLanguage(),
                    currentAnchor.pageId(),
                    guideEditorDraftSource);
                view = new GuideScreen(buildGuideEditorPreviewGuide(draft), currentAnchor, GuideScreen.this);
                view.temporaryNavigation = true;
                navigation.depart();
                mc.displayGuiScreen(view);
                if (mc.currentScreen != view) {
                    navigation.close();
                    throw new IllegalStateException("The temporary guide view could not open");
                }
            } else {
                view = GuideScreen.this;
                temporaryNavigation = true;
            }
        }

        public GuideScreen screen() {
            return view;
        }

        public void show(ResourceLocation guideId, ResourceLocation page, int offset) {
            GuideScreenRoute route = GuideScreenRoute.content(guideId, PageAnchor.page(page));
            if (route.equals(view.currentRoute)) {
                view.scrollY = Math.min(offset, view.getMaxScroll());
                view.snapVisualScrollToTarget();
            } else view.restoreViewState(GuideScreenViewState.of(route, offset));
        }

        public boolean ready(ResourceLocation page, int offset) {
            LytDocument active = view.getActiveDocument();
            return !view.pageLoadInProgress && Objects.equals(view.getCurrentPageId(), page)
                && active != null
                && view.layoutDocument == active
                && view.scrollY == Math.min(offset, view.getMaxScroll());
        }

        public int maximumScroll() {
            return view.getMaxScroll();
        }

        public int scrollStep() {
            return Math.max(1, view.getDocumentViewportHeight());
        }

        public float zoom() {
            return view.currentZoom;
        }

        public LytRect viewport() {
            return new LytRect(view.contentX, view.getDocumentViewportY(), view.contentW, view.contentH);
        }

        public void restore() {
            if (returned) return;
            if (detached) {
                // Keep draft text, selection, undo history and preview worlds on the original editor instance.
                if (mc.currentScreen != GuideScreen.this) {
                    navigation.returning();
                    mc.displayGuiScreen(GuideScreen.this);
                }
                if (mc.currentScreen != GuideScreen.this)
                    throw new IllegalStateException("The original guide editor could not reopen");
            } else restoreViewState(original);
            returned = true;
        }

        public boolean restored() {
            if (detached) return returned && mc.currentScreen == GuideScreen.this
                && !pageLoadInProgress
                && original.route()
                    .equals(currentRoute);
            if (pageLoadInProgress || !original.route()
                .equals(currentRoute)) return false;
            if (!currentRoute.isContent()) return true;
            LytDocument active = getActiveDocument();
            return active != null && layoutDocument == active
                && scrollY == Math.min(original.scrollY(), getMaxScroll());
        }

        @Override
        public void close() {
            if (closed) return;
            if (detached && !returned) restore();
            navigation.close();
            temporaryNavigation = previous;
            closed = true;
        }
    }

    public void reloadPage() {
        if (guideEditorSuppressReloadFromEditorApply) {
            return;
        }
        MutableGuide activeGuide = getCurrentGuide();
        if (activeGuide == null) {
            return;
        }
        var reloadedGuide = GuideRegistry.getById(activeGuide.getId());
        if (reloadedGuide != null) {
            guide = reloadedGuide;
        }
        syncGuideEditorStateFromConfig();
        clearInteractionState();
        document = null;
        lastLayoutWidth = -1;
        invalidateScrollbarOutline();
        if (currentAnchor != null) {
            ClientProxy.getLytHost()
                .invalidatePage(
                    currentAnchor.pageId()
                        .toString());
        }
        loadCurrentPage();
        updateToolbarButtonState();
    }

    @Override
    public void initGui() {
        GuideScreenNeiBridge.ensureManagerInitialized(this);
        Keyboard.enableRepeatEvents(true);
        syncGuideEditorStateFromConfig();
        if (document == null) {
            loadCurrentPage();
        } else if (currentPage != null && ClientProxy.getLytHost()
            .getDocument() != document) {
                LytHost host = ClientProxy.getLytHost();
                host.setCurrentPageId(
                    currentAnchor.pageId()
                        .toString());
                host.setCurrentPageCollection(guide);
                host.mountDocument(document);
            }
        recomputePanelBounds();
        rebuildToolbar();
        ensureGuideEditorTextArea();
        if (guideEditorSkipNextInitDraftReload) {
            guideEditorSkipNextInitDraftReload = false;
        } else {
            refreshGuideEditorDraft(true);
        }
        ensureLayout();
        scrollToCurrentAnchor();
        finalizePendingViewState();
        clampScroll();
        expandNavigationParentsToCurrentPage();
    }

    private void applyRoute(GuideScreenRoute route) {
        currentRoute = route != null ? route : GuideScreenRoute.home();
        if (currentRoute.isContent()) {
            guide = localGuide != null && localGuide.getId()
                .equals(currentRoute.guideId()) ? localGuide : GuideRegistry.getById(currentRoute.guideId());
            currentAnchor = currentRoute.anchor();
            pendingAnchorScroll = currentAnchor != null && currentAnchor.anchor() != null
                && !MediaWikiPageIds.isSpecialPage(currentAnchor.pageId());
            if (guide == null || currentAnchor == null) {
                currentRoute = GuideScreenRoute.home();
                guide = null;
                currentAnchor = null;
                pendingAnchorScroll = false;
            }
        } else {
            guide = null;
            currentAnchor = currentRoute.isHomeSearch() ? currentRoute.anchor() : null;
            pendingAnchorScroll = false;
        }
    }

    private GuideScreenViewState captureCurrentViewState() {
        return GuideScreenViewState.of(currentRoute, scrollY);
    }

    private void restoreViewState(GuideScreenViewState state) {
        restoreViewState(state, true);
    }

    private void restoreViewState(GuideScreenViewState state, boolean restoreScroll) {
        GuideScreenViewState nextState = state != null ? state : GuideScreenViewState.home();
        applyRoute(nextState.route());
        recordHomeHistoryIfEligible();
        pendingRestoreViewState = restoreScroll ? nextState : null;
        GuideSoundPlayback.stopAll();
        clearInteractionState();
        document = null;
        layoutDocument = null;
        lastLayoutWidth = -1;
        invalidateScrollbarOutline();
        scrollY = 0;
        snapVisualScrollToTarget();
        loadCurrentPage();
        ensureLayout();
        scrollToCurrentAnchor();
        clampScroll();
        rebuildToolbar();
        if (isGuideEditorActive()) {
            refreshGuideEditorDraft(true);
        }
    }

    private void expandNavigationParentsToCurrentPage() {
        if (!hasContentRoute()) {
            return;
        }
        ResourceLocation currentGuideId = currentRoute != null && currentRoute.isContent() ? currentRoute.guideId()
            : guide != null ? guide.getId() : null;
        navBar.expandParentsTo(resolveNavigationTree(), currentGuideId, currentAnchor.pageId(), bookmarkState);
    }

    private void applyPendingRestoreScroll() {
        if (pendingRestoreViewState == null || !pendingRestoreViewState.route()
            .equals(currentRoute)) {
            return;
        }
        scrollY = pendingRestoreViewState.scrollY();
        pendingRestoreViewState = null;
        clampScroll();
        snapVisualScrollToTarget();
    }

    private void finalizePendingViewState() {
        if (pendingRestoreViewState == null) {
            return;
        }
        recordHomeHistoryIfEligible();
    }

    private void rememberCurrentContentStateIfEligible() {
        navigationState.rememberContentState(captureCurrentViewState());
    }

    private void rememberNavigationState() {
        navigationState.rememberNavBarState(guide != null ? guide.getId() : null, navBar.captureState());
    }

    private void updateSavedExpansionStates(List<ExpansionChange> changes, @Nullable ResourceLocation currentGuideId) {
        Map<ResourceLocation, GuideNavBarState> savedStates = new LinkedHashMap<>();
        Map<ResourceLocation, LinkedHashSet<NavigationNode.Key>> expandedNodeKeysByGuide = new LinkedHashMap<>();
        for (ExpansionChange change : changes) {
            ResourceLocation guideId = change.guideId() != null ? change.guideId() : currentGuideId;
            if (guideId == null && currentGuideId == null) {
                continue;
            }
            GuideNavBarState saved = savedStates
                .computeIfAbsent(guideId, ignored -> navigationState.recallNavigationState(guideId));
            LinkedHashSet<NavigationNode.Key> expandedNodeKeys = expandedNodeKeysByGuide.computeIfAbsent(
                guideId,
                ignored -> new LinkedHashSet<>(saved.expandedNodeKeys() != null ? saved.expandedNodeKeys() : Set.of()));
            NavigationNode.Key key = new NavigationNode.Key(guideId, change.pageId());
            if (change.expanded()) {
                expandedNodeKeys.add(key);
            } else {
                expandedNodeKeys.remove(key);
            }
        }
        for (Map.Entry<ResourceLocation, GuideNavBarState> entry : savedStates.entrySet()) {
            GuideNavBarState saved = entry.getValue();
            navigationState.rememberNavBarState(
                entry.getKey(),
                GuideNavBarState.createExpandedNodes(
                    saved.bookmarkGroupExpanded(),
                    expandedNodeKeysByGuide.get(entry.getKey()),
                    saved.scrollY()));
        }
    }

    private boolean isNavigationNewPageButtonVisible() {
        return localGuide == null && GuideScreenEditorState.isEnabled();
    }

    private void toggleNavigationPinned() {
        boolean pinned = !navBar.isPinned();
        navBar.setPinned(pinned);
        try {
            ModConfig.ui.guideNavigationPinned = pinned;
            ModConfig.save();
        } catch (Throwable ignored) {
            // Pinning still works for the current screen if persistence is unavailable.
        }
        recomputePanelBounds();
        rebuildToolbar();
        layoutDocument = null;
        lastLayoutWidth = -1;
        invalidateScrollbarOutline();
        ensureLayout();
        clampScroll();
    }

    private boolean isHomeRoute() {
        return currentRoute != null && (currentRoute.isHome() || currentRoute.isHomeSearch());
    }

    private boolean isExactHomeRoute() {
        return currentRoute != null && currentRoute.isHome();
    }

    private boolean hasContentRoute() {
        return currentRoute != null && currentRoute.isContent() && guide != null && currentAnchor != null;
    }

    @Nullable
    private MutableGuide getCurrentGuide() {
        return guide instanceof MutableGuide mutableGuide ? mutableGuide : null;
    }

    protected GuideNavBar getNavBar() {
        return navBar;
    }

    private NavigationTree resolveNavigationTree() {
        return localGuide != null ? localGuide.getNavigationTree() : GuideRegistry.getMergedNavigationTree();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
    }

    @Override
    public void updateStandaloneScreen() {
        if (mc != null) tickScreen();
    }

    private void tickScreen() {
        completePendingContentPageLoadIfNeeded();
        navBar.tickSearchField();
        processPendingSceneRegistrations();
        GuideScreenNeiBridge.tick(this);
        updateGuideEditorHotkeyFocusSuppression();
        tickCurrentPageScenes();
        tickGuideEditorPreviewScenes();
        updateGuideEditorNavigationRefresh();
        updateGuideEditorAutosave();
        updateGuideEditorAutocomplete();
    }

    private void updateGuideEditorHotkeyFocusSuppression() {
        if (!guideEditorSuppressTextFocusUntilGuideHotkeyRelease) {
            return;
        }
        if (OpenGuideHotkey.isKeyHeld()) {
            if (guideEditorTextArea != null) {
                guideEditorTextArea.setFocused(false);
            }
            return;
        }
        guideEditorSuppressTextFocusUntilGuideHotkeyRelease = false;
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
        cancelTemporaryScreenChange();
        mc.displayGuiScreen(this);
    }

    private void recomputePanelBounds() {
        int neiReservedSideWidth = GuideScreenNeiBridge.reservedSidePixels(this);
        int horizontalMargin = resolvePanelHorizontalMargin(neiReservedSideWidth);
        int verticalMargin = fullWidth ? 0 : PANEL_MARGIN;
        int bottomMargin = fullWidth ? 0 : Math.max(PANEL_MARGIN, GuideScreenNeiBridge.reservedBottomPixels(this));
        int availableW = Math.max(100, this.width - horizontalMargin * 2);
        int availableH = Math.max(100, this.height - verticalMargin - bottomMargin);
        panelW = resolveNonFullWidthWindowSize(
            ModConfig.ui.nonFullWidthWindowWidthPercent,
            resolveDefaultNonFullWidthWindowWidthPercent(neiReservedSideWidth),
            this.width,
            availableW);
        panelH = resolveNonFullWidthWindowSize(ModConfig.ui.nonFullWidthWindowHeightPercent, this.height, availableH);
        panelX = fullWidth ? 0 : horizontalMargin + Math.max(0, (availableW - panelW) / 2);
        panelY = fullWidth ? 0 : verticalMargin + Math.max(0, (availableH - panelH) / 2);
        applyNeiContainerBounds();
        navBar.setOpenWidth(resolveNavigationOpenWidth());
        int navReservedWidth = getNavigationReservedWidth();
        int baseContentX = panelX + PANEL_PADDING + navReservedWidth;
        contentY = panelY + TOOLBAR_H + 2;
        int baseContentW = Math.max(20, panelW - PANEL_PADDING * 2 - navReservedWidth);
        int visualReferenceContentW = Math.max(20, panelW - PANEL_PADDING * 2 - GuideNavBar.WIDTH_CLOSED);
        int narrowReadingInset = resolveNarrowReadingInset(baseContentW);
        contentX = baseContentX + narrowReadingInset;
        contentW = Math.max(20, baseContentW - narrowReadingInset * 2);
        currentVisualScale = resolveVisualScale(visualReferenceContentW, contentW);
        contentH = Math.max(20, panelH - TOOLBAR_H - PANEL_PADDING - 2);
        if (hasBottomBar()) {
            contentH = Math.max(20, contentH - TOOLBAR_H);
        }
    }

    private int resolveNavigationOpenWidth() {
        int requestedWidth = Math
            .max(GuideNavBar.MIN_DYNAMIC_OPEN_WIDTH, this.width * GuideNavBar.OPEN_WIDTH_SCREEN_PERCENT / 100);
        int maxWidth = Math.max(GuideNavBar.WIDTH_CLOSED, panelW - PANEL_PADDING * 2 - 40);
        int automaticWidth = Math.min(requestedWidth, maxWidth);
        int configuredWidth = ModConfig.ui.guideNavigationWidth;
        return configuredWidth > 0
            ? Math.clamp(configuredWidth, Math.min(GuideNavBar.MIN_DYNAMIC_OPEN_WIDTH, maxWidth), maxWidth)
            : automaticWidth;
    }

    private int getNavigationReservedWidth() {
        return navBar.isPinned() ? navBar.getOpenWidth() : GuideNavBar.WIDTH_CLOSED;
    }

    private boolean handleNavigationResize(int mouseX, int button) {
        int previousWidth = navBar.getOpenWidth();
        int maxWidth = Math.max(GuideNavBar.WIDTH_CLOSED, panelW - PANEL_PADDING * 2 - 40);
        if (!navBar.dragResize(mouseX, button, GuideNavBar.MIN_DYNAMIC_OPEN_WIDTH, maxWidth)) {
            return false;
        }
        if (navBar.getOpenWidth() != previousWidth) {
            ModConfig.ui.guideNavigationWidth = navBar.getOpenWidth();
        }
        return true;
    }

    private int resolveDefaultNonFullWidthWindowWidthPercent(int neiReservedSideWidth) {
        return neiReservedSideWidth > 0 ? NON_FULL_WIDTH_NEI_DEFAULT_PERCENT : NON_FULL_WIDTH_DEFAULT_PERCENT;
    }

    private int resolveNonFullWidthWindowSize(int configuredPercent, int defaultPercent, int screenSize,
        int availableSize) {
        if (fullWidth) {
            return availableSize;
        }
        int percent = Math.min(100, configuredPercent > 0 ? configuredPercent : defaultPercent);
        int configuredSize = Math.max(NON_FULL_WIDTH_MIN_SIZE, screenSize * percent / 100);
        return Math.min(availableSize, configuredSize);
    }

    private int resolveNonFullWidthWindowSize(int configuredPercent, int screenSize, int availableSize) {
        return resolveNonFullWidthWindowSize(configuredPercent, 100, screenSize, availableSize);
    }

    private int resolvePanelHorizontalMargin(int neiReservedSideWidth) {
        if (fullWidth) {
            return 0;
        }
        return PANEL_MARGIN;
    }

    private int resolveNarrowReadingInset(int baseContentWidth) {
        if (!isNarrowReadingModeActive()) {
            return 0;
        }
        return computeNarrowReadingInset(baseContentWidth, ModConfig.ui.fullWidthNarrowReadingMarginRatio);
    }

    private boolean isNarrowReadingModeActive() {
        return fullWidth && !isHomeRoute()
            && !isSearchPage()
            && !isResourceLinksPage()
            && !isGuideEditorActive()
            && ModConfig.ui.fullWidthNarrowReadingMarginRatio > NARROW_READING_DISABLED_RATIO;
    }

    private static int computeNarrowReadingInset(int contentWidth, float sideMarginRatio) {
        if (contentWidth <= 20 || sideMarginRatio <= NARROW_READING_DISABLED_RATIO) {
            return 0;
        }
        float clampedRatio = Math.clamp(sideMarginRatio, NARROW_READING_DISABLED_RATIO, 0.45f);
        int requestedInset = Math.round(contentWidth * clampedRatio);
        int maxInset = Math.max(0, (contentWidth - 20) / 2);
        return Math.min(requestedInset, maxInset);
    }

    private void applyNeiContainerBounds() {
        this.xSize = panelW;
        this.ySize = panelH;
        this.guiLeft = panelX;
        this.guiTop = panelY;
        neiLayoutVersion = computeNeiLayoutVersion();
    }

    private int computeNeiLayoutVersion() {
        int result = this.width;
        result = 31 * result + this.height;
        result = 31 * result + panelX;
        result = 31 * result + panelY;
        result = 31 * result + panelW;
        result = 31 * result + panelH;
        result = 31 * result + GuideScreenNeiBridge.layoutStateVersion(this);
        return result;
    }

    private boolean consumePanelBoundsChanged() {
        boolean changed = panelX != lastPanelX || panelY != lastPanelY || panelW != lastPanelW || panelH != lastPanelH;
        lastPanelX = panelX;
        lastPanelY = panelY;
        lastPanelW = panelW;
        lastPanelH = panelH;
        return changed;
    }

    private boolean hasBottomBar() {
        // Reserve footer space while the page compiles to avoid a viewport resize when it mounts.
        return hasContentRoute() && !isSearchPage() && !isResourceLinksPage() && !isGuideEditorActive();
    }

    private boolean isGuideEditorActive() {
        return localGuide == null && GuideScreenEditorState.isEnabled() && hasEditableContentRoute();
    }

    private boolean hasEditableContentRoute() {
        // Generated and built-in synthetic pages have no editable source file.
        return localGuide == null && hasContentRoute() && !isSearchPage() && !isResourceLinksPage() && !isSpecialPage();
    }

    private void syncGuideEditorStateFromConfig() {
        guideEditorLayoutMode = GuideScreenEditorState.getLayoutMode();
        guideEditorAdvancedToolbarVisible = GuideScreenEditorState.isAdvancedToolbarVisible();
        guideEditorDividerPercent = GuideScreenEditorState.getDividerPercent();
    }

    private void setGuideEditorLayoutMode(GuideScreenEditorLayoutMode mode) {
        GuideScreenEditorState.setLayoutMode(mode);
        guideEditorLayoutMode = mode;
        if (mode == GuideScreenEditorLayoutMode.PREVIEW_ONLY) {
            if (guideEditorTextArea != null) {
                guideEditorTextArea.setFocused(false);
            }
            autocompleteController.close();
        }
        guideEditorPreviewDirty = true;
    }

    private boolean toggleGuideEditorEnabled() {
        if (!GuideScreenEditorState.isEnabled()) {
            GuideScreenEditorState.setEnabled(true);
            syncGuideEditorStateFromConfig();
            refreshGuideEditorDraft(true);
            rebuildToolbar();
            refreshNavigationTemplateRows();
            ensureLayout();
            clampScroll();
            return true;
        }
        if (!isGuideEditorActive()) {
            disableGuideEditor();
            return false;
        }
        confirmGuideEditorDirtyBefore(this::disableGuideEditor);
        return GuideScreenEditorState.isEnabled();
    }

    private void disableGuideEditor() {
        GuideScreenEditorState.setEnabled(false);
        autocompleteController.close();
        if (guideEditorTextArea != null) {
            guideEditorTextArea.setFocused(false);
        }
        reloadPage();
        rebuildToolbar();
        refreshNavigationTemplateRows();
        ensureLayout();
        clampScroll();
    }

    /**
     * Shows the editable template section while the guide editor is active.
     */
    private void refreshNavigationTemplateRows() {
        List<GuideNavProjection.DisplayRow> rows = localGuide == null && GuideScreenEditorState.isEnabled()
            ? buildNavigationTemplateRows()
            : List.of();
        navBar.setTemplateRows(rows, resolveNavigationTree(), bookmarkState);
    }

    private List<GuideNavProjection.DisplayRow> buildNavigationTemplateRows() {
        List<GuideNavProjection.DisplayRow> rows = new ArrayList<>();
        for (MediaWikiTemplateDefinition template : MediaWikiTemplateRepository.all()) {
            rows.add(
                new GuideNavProjection.DisplayRow(
                    GuideNavProjection.RowKind.TEMPLATE_PAGE,
                    1,
                    template.name()
                        .value(),
                    null,
                    template.guideId(),
                    template.pageId(),
                    false,
                    true));
        }
        return rows;
    }

    private void toggleGuideEditorAdvancedButtons() {
        guideEditorAdvancedToolbarVisible = !guideEditorAdvancedToolbarVisible;
        GuideScreenEditorState.setAdvancedToolbarVisible(guideEditorAdvancedToolbarVisible);
        rebuildToolbar();
    }

    private void toggleGuideEditorAutosave() {
        boolean enabled = !GuideScreenEditorState.isAutosaveEnabled();
        GuideScreenEditorState.setAutosaveEnabled(enabled);
        scheduleGuideEditorSaveAfterEdit();
        updateToolbarButtonState();
    }

    private void createGuideEditorPage() {
        createGuideEditorPage(GuideScreenEditorState.getNewPagePath());
    }

    private void createGuideEditorPage(String initialPath) {
        MutableGuide activeGuide = resolveGuideEditorTargetGuide();
        if (activeGuide == null || !GuideScreenEditorState.isEnabled()) {
            return;
        }
        ParsedGuidePage currentParsedPage = resolveGuideEditorTemplatePage(activeGuide);
        if (currentParsedPage == null) {
            return;
        }
        createGuideEditorPage(activeGuide, currentParsedPage, initialPath, isHomeRoute());
    }

    private void createGuideEditorPage(MutableGuide activeGuide, ParsedGuidePage currentParsedPage, String initialPath,
        boolean omitParent) {
        if (activeGuide == null || currentParsedPage == null || !GuideScreenEditorState.isEnabled()) {
            return;
        }

        prepareForTemporaryScreenChange();
        mc.displayGuiScreen(
            new GuideScreenEditorNewPagePrompt(this, initialPath, new GuideScreenEditorNewPagePrompt.Callback() {

                @Override
                public void create(String path) {
                    cancelTemporaryScreenChange();
                    mc.displayGuiScreen(GuideScreen.this);
                    createGuideEditorPageAtPath(activeGuide, currentParsedPage, path, omitParent);
                }

                @Override
                public void cancel() {
                    cancelTemporaryScreenChange();
                }
            }));
    }

    @Nullable
    private ParsedGuidePage resolveGuideEditorTemplatePage(MutableGuide activeGuide) {
        if (!isHomeRoute() && currentAnchor != null
            && guide != null
            && guide.getId()
                .equals(activeGuide.getId())) {
            ParsedGuidePage currentParsedPage = activeGuide.getParsedPage(currentAnchor.pageId());
            if (currentParsedPage != null) {
                return currentParsedPage;
            }
        }
        for (ParsedGuidePage page : activeGuide.getPages()) {
            var navigation = page.getFrontmatter()
                .navigationEntry();
            if (navigation != null && navigation.parent() == null) {
                return page;
            }
        }
        return activeGuide.getPages()
            .stream()
            .findFirst()
            .orElse(null);
    }

    @Nullable
    private MutableGuide resolveGuideEditorTargetGuide() {
        if (guide != null) {
            return getCurrentGuide();
        }
        GuideScreenViewState remembered = navigationState.getMostRecentPageHistory();
        if (remembered != null && remembered.route() != null) {
            ResourceLocation rememberedGuideId = remembered.route()
                .guideId();
            if (rememberedGuideId != null) {
                MutableGuide rememberedGuide = GuideRegistry.getById(rememberedGuideId);
                if (rememberedGuide != null) {
                    return rememberedGuide;
                }
            }
        }
        List<MutableGuide> guides = new ArrayList<>(GuideRegistry.getAll());
        guides.sort(
            Comparator.comparing(
                left -> left.getId()
                    .toString()));
        return guides.isEmpty() ? null : guides.getFirst();
    }

    private void createGuideEditorPageAtPath(MutableGuide activeGuide, ParsedGuidePage currentParsedPage,
        String requestedPath, boolean omitParent) {
        if (activeGuide == null || !GuideScreenEditorState.isEnabled()) {
            return;
        }

        String language = currentParsedPage.getLanguage();
        String titleText = resolveGuideEditorNewPageTitle();
        ResourceLocation parentId = omitParent ? null : resolveGuideEditorNewPageParent(activeGuide, currentParsedPage);
        String pageText = buildGuideEditorNewPageText(titleText, parentId);
        Path sourceRoot = guideEditorFileStore
            .findWritablePageResourcePackRoot(activeGuide, currentParsedPage.getId(), language);
        if (sourceRoot == null) {
            GuideDebugLog.warn("Failed to create guide editor page because current page has no writable resource pack");
            return;
        }

        try {
            String normalizedPath = normalizeGuideEditorNewPagePath(requestedPath);
            GuideScreenEditorState.setNewPagePath(normalizedPath);
            ResourceLocation newPageId = resolveGuideEditorNewPageId(activeGuide, language, sourceRoot, normalizedPath);
            guideEditorFileStore.savePageInRoot(sourceRoot, activeGuide, newPageId, language, pageText);
            ParsedGuidePage parsedNewPage = PageCompiler
                .parse(currentParsedPage.getSourcePack(), language, newPageId, pageText);
            applyGuideEditorPageWithoutReload(activeGuide, parsedNewPage);
            activeGuide.rebuildEditorNavigationStateWithoutValidation();
            navigateTo(activeGuide.getId(), PageAnchor.page(newPageId));
            refreshGuideEditorDraft(true);
            rebuildToolbar();
        } catch (Throwable t) {
            GuideDebugLog.warnAlways("Failed to create guide editor page from path {}", requestedPath, t);
        }
    }

    private ResourceLocation resolveGuideEditorNewPageId(MutableGuide activeGuide, String language, Path sourceRoot,
        String normalizedPath) {
        String candidate = normalizedPath;
        int index = 2;
        ResourceLocation candidateId = new ResourceLocation(activeGuide.getDefaultNamespace(), candidate);
        while (guideEditorFileStore.hasPageInRoot(sourceRoot, activeGuide, candidateId, language)) {
            candidate = addWindowsStyleCopySuffix(normalizedPath, index++);
            candidateId = new ResourceLocation(activeGuide.getDefaultNamespace(), candidate);
        }
        return candidateId;
    }

    private String normalizeGuideEditorNewPagePath(String requestedPath) {
        String path = requestedPath != null ? requestedPath.trim()
            .replace('\\', '/') : "";
        if (path.isEmpty()) {
            return "NewGuide.md";
        }
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        while (path.contains("//")) {
            path = path.replace("//", "/");
        }
        if (path.contains(":") || path.equals("..") || path.startsWith("../") || path.contains("/../")) {
            throw new IllegalArgumentException("Invalid guide page path: " + requestedPath);
        }
        if (path.endsWith("/")) {
            return path + "NewGuide.md";
        }
        int slash = path.lastIndexOf('/');
        String lastSegment = slash >= 0 ? path.substring(slash + 1) : path;
        if (!lastSegment.contains(".")) {
            return path + "/NewGuide.md";
        }
        if (!path.endsWith(".md")) {
            return path + ".md";
        }
        return path;
    }

    private String addWindowsStyleCopySuffix(String path, int index) {
        int slash = path.lastIndexOf('/');
        String folder = slash >= 0 ? path.substring(0, slash + 1) : "";
        String fileName = slash >= 0 ? path.substring(slash + 1) : path;
        String baseName = fileName;
        String extension = "";
        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            baseName = fileName.substring(0, dot);
            extension = fileName.substring(dot);
        }
        return folder + baseName + " (" + index + ")" + extension;
    }

    private ResourceLocation resolveGuideEditorNewPageParent(MutableGuide activeGuide,
        ParsedGuidePage currentParsedPage) {
        if (currentParsedPage.getFrontmatter() != null && currentParsedPage.getFrontmatter()
            .navigationEntry() != null
            && currentParsedPage.getFrontmatter()
                .navigationEntry()
                .parent() != null) {
            return currentParsedPage.getFrontmatter()
                .navigationEntry()
                .parent();
        }
        return null;
    }

    private String resolveGuideEditorNewPageTitle() {
        String language = LangUtil.getCurrentLanguage();
        if (language != null && language.toLowerCase()
            .startsWith("zh")) {
            return "新指南";
        }
        return "New Guide";
    }

    private String buildGuideEditorNewPageText(String titleText, ResourceLocation parentId) {
        String dateText = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        StringBuilder builder = new StringBuilder();
        builder.append("---\n");
        builder.append("navigation:\n");
        builder.append("  title: ")
            .append(titleText)
            .append('\n');
        if (parentId != null) {
            builder.append("  parent: ")
                .append(parentId)
                .append('\n');
        }
        builder.append("author: ")
            .append(GuideScreenEditorState.getDefaultAuthor())
            .append('\n');
        builder.append("date: ")
            .append(dateText)
            .append('\n');
        builder.append("---\n\n");
        return builder.toString();
    }

    private void ensureGuideEditorTextArea() {
        if (guideEditorTextArea == null) {
            guideEditorTextArea = new SceneEditorMultilineTextArea(fontRendererObj);
            guideEditorTextArea.setDoubleClickHandler(this::applyGuideEditorDoubleClickSelection);
        }
        guideEditorTextArea.setWrapEnabled(GuideScreenEditorState.isWrapEnabled());
    }

    private void applyGuideEditorDoubleClickSelection(int cursorIndex) {
        if (guideEditorTextArea == null) {
            return;
        }
        String text = guideEditorTextArea.getText();
        GuideEditorAutocompleteController.SelectionRange range = autocompleteController
            .resolveDoubleClickSelection(text, cursorIndex);
        if (range == null) {
            return;
        }
        guideEditorTextArea.applyEdit(text, range.start(), range.end());
    }

    private void refreshGuideEditorDraft(boolean forceReload) {
        if (!isGuideEditorActive()) {
            return;
        }
        ParsedGuidePage parsedPage = guide.getParsedPage(currentAnchor.pageId());
        if (parsedPage == null) {
            guideEditorDraftSource = null;
            guideEditorDraftPage = null;
            releaseGuideEditorPreviewRuntime();
            guideEditorPreviewPage = null;
            guideEditorScrollMap = null;
            guideEditorExternalFileCheckEnabled = false;
            return;
        }

        boolean samePage = guideEditorDraftPage != null
            && Objects.equals(guideEditorDraftPage.getId(), parsedPage.getId());
        boolean preserveDirtyDraft = samePage && guideEditorDirty && guideEditorDraftSource != null;
        String previousSavedSource = guideEditorSavedSource;
        long previousNextSaveAtMillis = guideEditorNextSaveAtMillis;
        long previousNextSafetySaveAtMillis = guideEditorNextSafetySaveAtMillis;
        String text = preserveDirtyDraft ? guideEditorDraftSource : (forceReload ? null : guideEditorDraftSource);
        if (text == null) {
            text = guideEditorFileStore
                .readPageText(getCurrentGuide(), currentAnchor.pageId(), parsedPage.getLanguage());
            if (text == null) {
                text = parsedPage.getSource();
            }
        }
        text = GuideScreenEditorSourceState.normalizeEditorText(text);

        boolean preserveHistory = guideEditorTextArea != null && Objects.equals(guideEditorTextArea.getText(), text)
            && Objects.equals(guideEditorDraftSource, text);
        guideEditorDraftPage = parsedPage;
        guideEditorDraftSource = text;
        guideEditorSavedSource = preserveDirtyDraft ? previousSavedSource : text;
        guideEditorExternalFileCheckEnabled = guideEditorFileStore
            .hasWritablePage(getCurrentGuide(), currentAnchor.pageId(), parsedPage.getLanguage());
        guideEditorDirty = preserveDirtyDraft && GuideScreenEditorSourceState.isDirty(text, guideEditorSavedSource);
        guideEditorPreviewDirty = true;
        guideEditorNextSaveAtMillis = preserveDirtyDraft ? previousNextSaveAtMillis : 0L;
        guideEditorNextSafetySaveAtMillis = preserveDirtyDraft ? previousNextSafetySaveAtMillis : 0L;
        guideEditorNextPreviewCompileAtMillis = 0L;
        guideEditorNextExternalCheckAtMillis = 0L;
        guideEditorNavigationRefreshPending = false;
        guideEditorNextNavigationRefreshAtMillis = 0L;
        if (guideEditorTextArea != null && !preserveHistory) {
            guideEditorSuppressUndoRecording = true;
            try {
                if (samePage) {
                    guideEditorTextArea.applyEditPreservingViewport(text, 0, 0);
                } else {
                    guideEditorTextArea.applyEdit(text, 0, 0);
                }
            } finally {
                guideEditorSuppressUndoRecording = false;
            }
            guideEditorTextArea.setFocused(!guideEditorSuppressTextFocusUntilGuideHotkeyRelease);
        }
        if (!preserveHistory && !preserveDirtyDraft) {
            guideEditorUndoHistory.reset(text, 0, 0);
        }
        cachedGuideEditorPreviewInteractionState = null;
        syncGuideEditorPreviewScrollFromEditor();
    }

    private void updateGuideEditorTextFromArea() {
        if (guideEditorTextArea == null || guideEditorSuppressUndoRecording) {
            return;
        }
        String text = guideEditorTextArea.getText();
        if (Objects.equals(text, guideEditorDraftSource)) {
            return;
        }
        guideEditorDraftSource = text;
        guideEditorDirty = GuideScreenEditorSourceState.isDirty(text, guideEditorSavedSource);
        guideEditorPreviewDirty = true;
        guideEditorUndoHistory
            .push(text, guideEditorTextArea.getSelectionStart(), guideEditorTextArea.getSelectionEnd());
        long now = System.currentTimeMillis();
        scheduleGuideEditorSaveAfterEdit(now);
        guideEditorNextPreviewCompileAtMillis = now + 100L;
    }

    private void pushGuideEditorCurrentHistoryState() {
        if (guideEditorTextArea == null) {
            return;
        }
        pushGuideEditorHistoryState(
            guideEditorTextArea.getText(),
            guideEditorTextArea.getSelectionStart(),
            guideEditorTextArea.getSelectionEnd());
    }

    private void pushGuideEditorHistoryState(String text, int selectionStart, int selectionEnd) {
        guideEditorUndoHistory.push(text, selectionStart, selectionEnd);
    }

    private void markGuideEditorTextChanged() {
        if (guideEditorTextArea == null) {
            return;
        }
        guideEditorDraftSource = guideEditorTextArea.getText();
        guideEditorDirty = GuideScreenEditorSourceState.isDirty(guideEditorDraftSource, guideEditorSavedSource);
        guideEditorPreviewDirty = true;
        long now = System.currentTimeMillis();
        scheduleGuideEditorSaveAfterEdit(now);
        guideEditorNextPreviewCompileAtMillis = now + 100L;
        syncGuideEditorPreviewScrollFromEditor();
    }

    private void scheduleGuideEditorSaveAfterEdit() {
        scheduleGuideEditorSaveAfterEdit(System.currentTimeMillis());
    }

    private void scheduleGuideEditorSaveAfterEdit(long now) {
        guideEditorNextSaveAtMillis = GuideScreenEditorState.isAutosaveEnabled()
            ? now + GuideScreenEditorState.getAutosaveDelayMillis()
            : 0L;
        guideEditorNextSafetySaveAtMillis = now + GUIDE_EDITOR_SAFETY_AUTOSAVE_INTERVAL_MILLIS;
    }

    private void runGuideEditorTextMutation(Runnable mutation) {
        if (guideEditorTextArea == null || mutation == null) {
            return;
        }
        String before = guideEditorTextArea.getText();
        int beforeSelectionStart = guideEditorTextArea.getSelectionStart();
        int beforeSelectionEnd = guideEditorTextArea.getSelectionEnd();
        mutation.run();
        if (Objects.equals(before, guideEditorTextArea.getText())) {
            return;
        }
        pushGuideEditorHistoryState(before, beforeSelectionStart, beforeSelectionEnd);
        markGuideEditorTextChanged();
        autocompleteController.markEdit();
        pushGuideEditorCurrentHistoryState();
    }

    private void updateGuideEditorAutosave() {
        if (!isGuideEditorActive()) {
            return;
        }
        pollGuideEditorExternalChanges();
        if (!guideEditorDirty && !guideEditorPreviewDirty) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean saveDue = guideEditorNextSaveAtMillis > 0L && now >= guideEditorNextSaveAtMillis;
        boolean safetySaveDue = guideEditorNextSafetySaveAtMillis > 0L && now >= guideEditorNextSafetySaveAtMillis;
        if (guideEditorDirty && (saveDue || safetySaveDue)) {
            saveGuideEditorDraft();
            return;
        }
        if (now >= guideEditorNextPreviewCompileAtMillis && guideEditorPreviewDirty) {
            rebuildGuideEditorPreview();
        }
    }

    private void rebuildGuideEditorPreview() {
        if (!isGuideEditorActive() || guideEditorDraftSource == null || guideEditorDraftPage == null) {
            return;
        }
        try {
            ParsedGuidePage parsedDraft = PageCompiler.parse(
                guideEditorDraftPage.getSourcePack(),
                guideEditorDraftPage.getLanguage(),
                currentAnchor.pageId(),
                guideEditorDraftSource);
            updateGuideEditorSyntaxWarning(parsedDraft);
            GuidePage compiledPreview = PageCompiler.compileTemplateEditorPreview(
                buildGuideEditorPreviewGuide(parsedDraft),
                guide.getExtensions(),
                parsedDraft);
            if (guideEditorPreviewPage != null && guideEditorPreviewPage != compiledPreview) {
                guideEditorPreviewPage.releaseRuntimeScenes();
            }
            guideEditorPreviewPage = compiledPreview;
            int previewWidth = getGuideEditorPreviewLayoutWidth();
            if (guideEditorPreviewPage != null && guideEditorPreviewPage.document() != null) {
                ClientProxy.getLytHost()
                    .dispatchToSubtree(guideEditorPreviewPage.document());
                guideEditorPreviewPage.document()
                    .updateLayout(
                        createLayoutContext(previewWidth, getVisualReferenceContentWidth()),
                        Math.max(1, previewWidth));
                guideEditorPreviewPage.prepareForDisplay();
                guideEditorPreviewVisualScalePermille = visualScalePermille(
                    resolveVisualScale(getVisualReferenceContentWidth(), previewWidth));
            }
            guideEditorPreviewDirty = false;
            syncGuideEditorPreviewScrollFromEditor();
            ClientProxy.getLytHost()
                .invalidatePage(
                    currentAnchor.pageId()
                        .toString());
            if (canApplyGuideEditorParsedPage(parsedDraft)) {
                guideEditorDraftPage = parsedDraft;
            }
            cachedGuideEditorPreviewInteractionState = null;
        } catch (Throwable t) {
            GuideDebugLog.warn("Failed to compile guide editor preview for {}", currentAnchor.pageId(), t);
        }
    }

    private Guide buildGuideEditorPreviewGuide(ParsedGuidePage parsedDraft) {
        Map<ResourceLocation, ParsedGuidePage> scopedPages = new LinkedHashMap<>();
        for (ParsedGuidePage page : guide.getPages()) {
            if (page != null && !MediaWikiPageIds.isSyntheticPage(page.getId())) {
                scopedPages.put(page.getId(), page);
            }
        }
        scopedPages.put(parsedDraft.getId(), parsedDraft);

        List<ParsedGuidePage> indexedPages = new ArrayList<>(scopedPages.values());
        indexedPages.removeIf(
            page -> !NavigationTree.areModRequirementsMet(
                page.getFrontmatter()
                    .navigationEntry()));

        CategoryIndex categoryIndex = new CategoryIndex();
        categoryIndex.rebuild(indexedPages);

        Map<Class<?>, PageIndex> indexOverrides = Map.of(CategoryIndex.class, categoryIndex);
        return GuideScopedView.create(guide, scopedPages, indexOverrides);
    }

    private void updateGuideEditorSyntaxWarning(ParsedGuidePage parsedDraft) {
        if (guideEditorTextArea == null) {
            return;
        }
        if (!parsedDraft.hasParseFailure() || guideEditorDraftSource == null) {
            guideEditorTextArea.clearSyntaxWarning();
            return;
        }

        int startIndex = resolveGuideEditorOffset(guideEditorDraftSource, parsedDraft.getParseFailureFrom());
        int endIndex = resolveGuideEditorOffset(guideEditorDraftSource, parsedDraft.getParseFailureTo());
        if (startIndex < 0) {
            guideEditorTextArea.clearSyntaxWarning();
            return;
        }

        int safeStart = clampGuideEditorOffset(startIndex, guideEditorDraftSource.length());
        int safeEnd = clampGuideEditorOffset(endIndex, guideEditorDraftSource.length());
        if (safeEnd <= safeStart) {
            if (safeStart < guideEditorDraftSource.length()) {
                safeEnd = safeStart + 1;
            } else if (safeStart > 0) {
                safeStart--;
                safeEnd = safeStart + 1;
            } else {
                guideEditorTextArea.clearSyntaxWarning();
                return;
            }
        }

        guideEditorTextArea.setSyntaxWarning(safeStart, safeEnd);
    }

    private int resolveGuideEditorOffset(String text, @Nullable UnistPoint point) {
        if (text == null || text.isEmpty() || point == null) {
            return -1;
        }
        int targetLine = Math.max(1, point.line());
        int targetColumn = Math.max(1, point.column());
        int line = 1;
        int column = 1;
        for (int i = 0; i < text.length(); i++) {
            if (line == targetLine && column == targetColumn) {
                return i;
            }
            char current = text.charAt(i);
            if (current == '\r') {
                if (i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                line++;
                column = 1;
                continue;
            }
            if (current == '\n') {
                line++;
                column = 1;
                continue;
            }
            column++;
        }
        return text.length();
    }

    private int clampGuideEditorOffset(int index, int length) {
        if (index < 0) {
            return 0;
        }
        return Math.min(index, length);
    }

    private boolean saveGuideEditorDraft() {
        if (!isGuideEditorActive() || guideEditorDraftSource == null || guideEditorDraftPage == null) {
            return false;
        }
        updateGuideEditorTextFromArea();
        guideEditorDraftSource = GuideScreenEditorSourceState.normalizeEditorText(guideEditorDraftSource);
        long startedAt = System.nanoTime();
        try {
            String language = guideEditorDraftPage.getLanguage();
            String sourcePack = guideEditorDraftPage.getSourcePack();
            long parseStartedAt = System.nanoTime();
            ParsedGuidePage parsedDraft = resolveCurrentGuideEditorParsedDraftForSave(sourcePack, language);
            long parseNs = System.nanoTime() - parseStartedAt;
            if (!canApplyGuideEditorParsedPage(parsedDraft)) {
                updateGuideEditorSyntaxWarning(parsedDraft);
                return false;
            }
            long stageStartedAt = System.nanoTime();
            guideEditorFileStore.savePage(
                getCurrentGuide(),
                currentAnchor.pageId(),
                language,
                guideEditorDraftSource,
                currentAnchor.pageId());
            long saveFileNs = System.nanoTime() - stageStartedAt;
            CompileWorker worker = ClientProxy.getWorker();
            if (worker != null) {
                worker.invalidate(currentAnchor.pageId());
            }
            guideEditorSavedSource = guideEditorDraftSource;
            guideEditorDirty = false;
            guideEditorExternalFileCheckEnabled = guideEditorFileStore
                .hasWritablePage(getCurrentGuide(), currentAnchor.pageId(), language);
            guideEditorNextSaveAtMillis = 0L;
            guideEditorNextSafetySaveAtMillis = 0L;
            guideEditorNextPreviewCompileAtMillis = 0L;
            guideEditorNextExternalCheckAtMillis = System.currentTimeMillis() + 250L;
            long stagePageApplyNs = 0L;
            if (canApplyGuideEditorParsedPage(parsedDraft)) {
                stageStartedAt = System.nanoTime();
                guideEditorDraftPage = parsedDraft;
                applyGuideEditorPageWithoutReload(getCurrentGuide(), parsedDraft, false);
                stagePageApplyNs = System.nanoTime() - stageStartedAt;
                scheduleGuideEditorNavigationRefresh();
            }
            updateToolbarButtonState();
            if (ModConfig.debug.enableDebugMode) {
                GuideDebugLog.info(
                    "[GuideNH] [GuideScreen] Saved guide editor draft for {} in {} ms (write: {} ms, parse: {} ms, stage: {} ms, reusedParsed={})",
                    currentAnchor.pageId(),
                    (System.nanoTime() - startedAt) / 1_000_000L,
                    saveFileNs / 1_000_000L,
                    parseNs / 1_000_000L,
                    stagePageApplyNs / 1_000_000L,
                    reusedGuideEditorParsedDraft(sourcePack, language));
            }
            return true;
        } catch (Throwable t) {
            GuideDebugLog.warnAlways("Failed to autosave guide editor page {}", currentAnchor.pageId(), t);
            return false;
        }
    }

    private ParsedGuidePage resolveCurrentGuideEditorParsedDraftForSave(String sourcePack, String language) {
        if (reusedGuideEditorParsedDraft(sourcePack, language)) {
            return guideEditorDraftPage;
        }
        return PageCompiler.parse(sourcePack, language, currentAnchor.pageId(), guideEditorDraftSource);
    }

    private boolean reusedGuideEditorParsedDraft(String sourcePack, String language) {
        return guideEditorDraftPage != null && guideEditorDraftSource != null
            && currentAnchor != null
            && currentAnchor.pageId() != null
            && Objects.equals(guideEditorDraftPage.getSourcePack(), sourcePack)
            && Objects.equals(guideEditorDraftPage.getLanguage(), language)
            && Objects.equals(guideEditorDraftPage.getId(), currentAnchor.pageId())
            && Objects.equals(guideEditorDraftPage.getSource(), guideEditorDraftSource);
    }

    private void pollGuideEditorExternalChanges() {
        if (!isGuideEditorActive() || guideEditorDraftPage == null || !guideEditorExternalFileCheckEnabled) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < guideEditorNextExternalCheckAtMillis) {
            return;
        }
        guideEditorNextExternalCheckAtMillis = now + 250L;
        if (guideEditorDraftSource == null) {
            return;
        }

        String externalSource = guideEditorFileStore
            .readPageText(getCurrentGuide(), currentAnchor.pageId(), guideEditorDraftPage.getLanguage());
        if (externalSource == null) {
            guideEditorExternalFileCheckEnabled = false;
            return;
        }
        externalSource = GuideScreenEditorSourceState.normalizeEditorText(externalSource);
        if (Objects.equals(externalSource, guideEditorDraftSource)
            || Objects.equals(externalSource, guideEditorSavedSource)) {
            return;
        }
        if (!guideEditorDirty) {
            applyGuideEditorExternalSource(externalSource);
            return;
        }

        GuideScreenEditorMerge.Result merge = GuideScreenEditorMerge
            .merge(guideEditorSavedSource, guideEditorDraftSource, externalSource);
        if (merge.getKind() == GuideScreenEditorMerge.Result.Kind.CONFLICT) {
            openGuideEditorConflictPrompt(externalSource);
            return;
        }
        if (merge.getKind() == GuideScreenEditorMerge.Result.Kind.EXTERNAL_WINS) {
            applyGuideEditorExternalSource(merge.getText());
            return;
        }
        if (merge.getKind() == GuideScreenEditorMerge.Result.Kind.MERGED) {
            // The external file becomes the new merge base; the merged text remains a local,
            // unsaved draft so the next external poll cannot discard it.
            applyGuideEditorExternalSource(merge.getText(), externalSource, true);
        }
    }

    private void applyGuideEditorExternalSource(String source) {
        applyGuideEditorExternalSource(source, source, false);
    }

    private void applyGuideEditorExternalSource(String source, String savedSource, boolean dirty) {
        if (guideEditorTextArea == null) {
            return;
        }
        String safeSource = GuideScreenEditorSourceState.normalizeEditorText(source);
        String safeSavedSource = GuideScreenEditorSourceState.normalizeEditorText(savedSource);
        int selectionStart = Math.min(guideEditorTextArea.getSelectionStart(), safeSource.length());
        int selectionEnd = Math.min(guideEditorTextArea.getSelectionEnd(), safeSource.length());
        guideEditorSuppressUndoRecording = true;
        try {
            guideEditorTextArea.applyEditPreservingViewport(safeSource, selectionStart, selectionEnd);
        } finally {
            guideEditorSuppressUndoRecording = false;
        }
        guideEditorDraftSource = safeSource;
        guideEditorSavedSource = safeSavedSource;
        guideEditorExternalFileCheckEnabled = guideEditorFileStore
            .hasWritablePage(getCurrentGuide(), currentAnchor.pageId(), guideEditorDraftPage.getLanguage());
        guideEditorDirty = dirty || GuideScreenEditorSourceState.isDirty(safeSource, safeSavedSource);
        guideEditorPreviewDirty = true;
        long now = System.currentTimeMillis();
        if (guideEditorDirty) {
            scheduleGuideEditorSaveAfterEdit(now);
        } else {
            guideEditorNextSaveAtMillis = 0L;
            guideEditorNextSafetySaveAtMillis = 0L;
        }
        guideEditorNextPreviewCompileAtMillis = 0L;
        guideEditorNextExternalCheckAtMillis = now + 250L;
        guideEditorUndoHistory.reset(safeSource, selectionStart, selectionEnd);
        refreshGuideEditorPreviewState();
        syncGuideEditorPreviewScrollFromEditor();
    }

    private void refreshGuideEditorPreviewState() {
        if (guideEditorDraftSource == null || guideEditorDraftPage == null) {
            return;
        }
        try {
            ParsedGuidePage parsedDraft = PageCompiler.parse(
                guideEditorDraftPage.getSourcePack(),
                guideEditorDraftPage.getLanguage(),
                currentAnchor.pageId(),
                guideEditorDraftSource);
            if (canApplyGuideEditorParsedPage(parsedDraft)) {
                guideEditorDraftPage = parsedDraft;
                applyGuideEditorPageWithoutReload(getCurrentGuide(), parsedDraft);
                scheduleGuideEditorNavigationRefresh();
            }
        } catch (Throwable t) {
            GuideDebugLog.warn("Failed to refresh guide editor draft state for {}", currentAnchor.pageId(), t);
        }
    }

    private void openGuideEditorConflictPrompt(final String externalSource) {
        prepareForTemporaryScreenChange();
        mc.displayGuiScreen(
            new GuideScreenEditorConflictPrompt(
                this,
                GuidebookText.GuideEditorConflictTitle.text(),
                GuidebookText.GuideEditorConflictMessage.text(),
                new GuideScreenEditorConflictPrompt.Callback() {

                    @Override
                    public void keepExternal() {
                        applyGuideEditorExternalSource(externalSource);
                        cancelTemporaryScreenChange();
                    }

                    @Override
                    public void keepLocal() {
                        saveGuideEditorDraft();
                        cancelTemporaryScreenChange();
                    }
                }));
    }

    private boolean confirmGuideEditorDirtyBefore(final Runnable action) {
        if (!guideEditorDirty || !isGuideEditorActive()) {
            action.run();
            return true;
        }
        prepareForTemporaryScreenChange();
        mc.displayGuiScreen(new GuideScreenEditorUnsavedPrompt(this, new GuideScreenEditorUnsavedPrompt.Callback() {

            @Override
            public void save() {
                if (saveGuideEditorDraft()) {
                    cancelTemporaryScreenChange();
                    mc.displayGuiScreen(GuideScreen.this);
                    action.run();
                } else {
                    guideEditorSkipNextInitDraftReload = true;
                    cancelTemporaryScreenChange();
                    mc.displayGuiScreen(GuideScreen.this);
                }
            }

            @Override
            public void discard() {
                guideEditorDirty = false;
                guideEditorNextSaveAtMillis = 0L;
                guideEditorNextSafetySaveAtMillis = 0L;
                cancelTemporaryScreenChange();
                mc.displayGuiScreen(GuideScreen.this);
                action.run();
            }

            @Override
            public void cancel() {
                guideEditorSkipNextInitDraftReload = true;
                cancelTemporaryScreenChange();
            }
        }));
        return false;
    }

    private boolean canApplyGuideEditorParsedPage(ParsedGuidePage parsedPage) {
        return parsedPage != null && !parsedPage.hasParseFailure() && hasValidGuideEditorFrontmatter(parsedPage);
    }

    private boolean hasValidGuideEditorFrontmatter(ParsedGuidePage parsedPage) {
        String yamlText = PageCompiler.extractFrontmatterText(parsedPage.getSource());
        if (yamlText == null) {
            return true;
        }
        try {
            Frontmatter.parse(parsedPage.getId(), yamlText);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void scheduleGuideEditorNavigationRefresh() {
        guideEditorNavigationRefreshPending = true;
        guideEditorNextNavigationRefreshAtMillis = System.currentTimeMillis()
            + GUIDE_EDITOR_NAVIGATION_REFRESH_DELAY_MILLIS;
    }

    private void updateGuideEditorNavigationRefresh() {
        if (!guideEditorNavigationRefreshPending
            || System.currentTimeMillis() < guideEditorNextNavigationRefreshAtMillis) {
            return;
        }
        guideEditorNavigationRefreshPending = false;
        try {
            getCurrentGuide().rebuildEditorNavigationStateWithoutValidation();
            // The template repository is rebuilt as part of the same pass, so the section is refreshed here
            // rather than only when the editor is toggled.
            refreshNavigationTemplateRows();
            GuideME.getSearch()
                .index(guide);
        } catch (Throwable t) {
            GuideDebugLog.warn("Guide editor navigation refresh failed", t);
        }
    }

    private void applyGuideEditorPageWithoutReload(MutableGuide targetGuide, ParsedGuidePage parsedPage) {
        applyGuideEditorPageWithoutReload(targetGuide, parsedPage, true);
    }

    private void applyGuideEditorPageWithoutReload(MutableGuide targetGuide, ParsedGuidePage parsedPage,
        boolean rebuildNavigationState) {
        if (targetGuide == null || parsedPage == null) {
            return;
        }
        guideEditorSuppressReloadFromEditorApply = true;
        try {
            if (rebuildNavigationState) {
                targetGuide.applyEditorPage(parsedPage);
            } else {
                targetGuide.stageEditorPage(parsedPage);
            }
        } finally {
            guideEditorSuppressReloadFromEditorApply = false;
        }
    }

    /**
     * First contributed action id, above the built-in 2000 + ordinal range.
     */
    private static final int CONTRIBUTED_EDITOR_ACTION_ID_BASE = 8000;

    /**
     * Applies contributed text through the editor mutation path to preserve undo, dirty state, and completion.
     */
    private void runContributedGuideEditorAction(int index) {
        List<GuideEditorActionContribution> actions = GuideScreenEditorActionRegistry.contributedActions(guide);
        if (index < 0 || index >= actions.size() || guideEditorTextArea == null) {
            return;
        }
        GuideEditorActionContribution action = actions.get(index);
        runGuideEditorTextMutation(() -> {
            guideEditorTextArea.setFocused(true);
            String source = guideEditorTextArea.getText();
            int start = Math.clamp(guideEditorTextArea.getSelectionStart(), 0, source.length());
            int end = Math.clamp(guideEditorTextArea.getSelectionEnd(), start, source.length());
            String selected = source.substring(start, end);
            String insertText = action.insertText();
            String written;
            int caretOffset;
            if (insertText != null) {
                written = insertText;
                caretOffset = insertText.length();
            } else {
                String prefix = action.wrapPrefix();
                String suffix = action.wrapSuffix();
                written = prefix + selected + suffix;
                caretOffset = selected.isEmpty() ? prefix.length() : written.length();
            }
            String edited = source.substring(0, start) + written + source.substring(end);
            int caretIndex = start + caretOffset;
            guideEditorTextArea.applyEditPreservingViewport(edited, caretIndex, caretIndex);
        });
        syncGuideEditorPreviewScrollFromEditor();
    }

    private void handleGuideEditorActionButton(int actionId) {
        if (guideEditorTextArea == null || actionId < 0 || actionId >= GuideScreenEditorAction.values().length) {
            return;
        }
        performGuideEditorAction(GuideScreenEditorAction.values()[actionId]);
    }

    private void performGuideEditorAction(GuideScreenEditorAction action) {
        if (guideEditorTextArea == null || action == null) {
            return;
        }
        switch (action) {
            case UNDO: {
                ensureGuideEditorCurrentStateInUndoHistory();
                if (!guideEditorUndoHistory.canUndo()) {
                    return;
                }
                applyGuideEditorHistoryEntry(guideEditorUndoHistory.undo());
                return;
            }
            case REDO: {
                if (!guideEditorUndoHistory.canRedo()) {
                    return;
                }
                applyGuideEditorHistoryEntry(guideEditorUndoHistory.redo());
                return;
            }
            case CUT:
                runGuideEditorTextMutation(() -> guideEditorTextArea.cutSelection());
                return;
            case COPY:
                guideEditorTextArea.copySelection();
                return;
            case PASTE:
                runGuideEditorTextMutation(() -> guideEditorTextArea.pasteClipboard());
                return;
            case SELECT_ALL:
                guideEditorTextArea.selectAll();
                return;
            case TOGGLE_WRAP:
                GuideScreenEditorState.setWrapEnabled(!GuideScreenEditorState.isWrapEnabled());
                guideEditorTextArea.setWrapEnabled(GuideScreenEditorState.isWrapEnabled());
                syncGuideEditorPreviewScrollFromEditor();
                return;
            default:
                GuideScreenEditorTextActions.Result result = GuideScreenEditorTextActions.apply(
                    action,
                    guideEditorTextArea.getText(),
                    guideEditorTextArea.getSelectionStart(),
                    guideEditorTextArea.getSelectionEnd());
                runGuideEditorTextMutation(
                    () -> guideEditorTextArea
                        .applyEdit(result.getText(), result.getSelectionStart(), result.getSelectionEnd()));
        }
    }

    private void applyGuideEditorHistoryEntry(GuideScreenEditorUndoHistory.Entry entry) {
        if (entry == null || guideEditorTextArea == null) {
            return;
        }
        autocompleteController.close();
        guideEditorSuppressUndoRecording = true;
        try {
            guideEditorTextArea
                .applyEditPreservingViewport(entry.getText(), entry.getSelectionStart(), entry.getSelectionEnd());
        } finally {
            guideEditorSuppressUndoRecording = false;
        }
        guideEditorDraftSource = GuideScreenEditorSourceState.normalizeEditorText(entry.getText());
        guideEditorDirty = GuideScreenEditorSourceState.isDirty(guideEditorDraftSource, guideEditorSavedSource);
        guideEditorPreviewDirty = true;
        long now = System.currentTimeMillis();
        if (guideEditorDirty) {
            scheduleGuideEditorSaveAfterEdit(now);
        } else {
            guideEditorNextSaveAtMillis = 0L;
            guideEditorNextSafetySaveAtMillis = 0L;
        }
        guideEditorNextPreviewCompileAtMillis = now + 100L;
        syncGuideEditorPreviewScrollFromEditor();
    }

    private void ensureGuideEditorCurrentStateInUndoHistory() {
        if (guideEditorTextArea == null) {
            return;
        }
        GuideScreenEditorUndoHistory.Entry currentEntry = guideEditorUndoHistory.current();
        if (!Objects.equals(currentEntry.getText(), guideEditorTextArea.getText())) {
            pushGuideEditorCurrentHistoryState();
        }
    }

    private void openGuideEditorContextMenu(int mouseX, int mouseY) {
        if (!isGuideEditorActive()) {
            return;
        }
        closeHomePageContextMenu();
        closeNavBarContextMenu();
        guideEditorContextMenu = new GuideScreenEditorContextMenu(buildGuideEditorContextMenuEntries());
        guideEditorContextMenu.open(mouseX, mouseY, width, height, fontRendererObj);
    }

    private void closeGuideEditorContextMenu() {
        if (guideEditorContextMenu != null) {
            guideEditorContextMenu.close();
        }
    }

    private List<GuideScreenEditorContextMenu.Entry> buildGuideEditorContextMenuEntries() {
        return GuideScreenEditorActionRegistry
            .contextMenuEntries(buildGuideEditorTemplateEntries(), buildGuideEditorContributedEntries());
    }

    /**
     * Builds context-menu entries for contributed editor actions.
     */
    private List<GuideScreenEditorContextMenu.Entry> buildGuideEditorContributedEntries() {
        List<GuideEditorActionContribution> actions = GuideScreenEditorActionRegistry.contributedActions(guide);
        if (actions.isEmpty()) {
            return List.of();
        }
        List<GuideScreenEditorContextMenu.Entry> entries = new ArrayList<>(actions.size());
        for (int i = 0; i < actions.size(); i++) {
            int index = i;
            GuideEditorActionContribution action = actions.get(i);
            entries.add(
                GuideScreenEditorContextMenu.Entry
                    .runnable(action.label(), () -> runContributedGuideEditorAction(index)));
        }
        return entries;
    }

    private List<GuideScreenEditorContextMenu.Entry> buildGuideEditorTemplateEntries() {
        Map<String, InsertTemplate> templates = resolveGuideSyntaxModel().insertTemplates();
        if (templates.isEmpty()) {
            return List.of();
        }
        List<GuideScreenEditorContextMenu.Entry> entries = new ArrayList<>(templates.size());
        for (InsertTemplate template : templates.values()) {
            entries.add(
                GuideScreenEditorContextMenu.Entry
                    .runnable(template.tagName(), () -> insertGuideEditorTemplate(template)));
        }
        entries.sort(Comparator.comparing(GuideScreenEditorContextMenu.Entry::getLabel, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private void insertGuideEditorTemplate(InsertTemplate template) {
        if (guideEditorTextArea == null) {
            return;
        }
        String text = template.text();
        int caret = Math.clamp(template.caretOffset(), 0, text.length());
        runGuideEditorTextMutation(() -> {
            guideEditorTextArea.setFocused(true);
            String source = guideEditorTextArea.getText();
            int start = Math.clamp(guideEditorTextArea.getSelectionStart(), 0, source.length());
            int end = Math.clamp(guideEditorTextArea.getSelectionEnd(), start, source.length());
            var insertion = EditorTextInsertion.prepare(source, start, new SyntaxReplacement(text, caret, caret));
            String edited = source.substring(0, start) + insertion.text() + source.substring(end);
            int caretIndex = start + insertion.caretOffset();
            guideEditorTextArea.applyEditPreservingViewport(edited, caretIndex, caretIndex);
        });
        syncGuideEditorPreviewScrollFromEditor();
    }

    private int getGuideEditorPreviewLayoutWidth() {
        return Math.max(1, getGuideEditorPreviewPaneWidth() - SceneEditorMultilineTextArea.PADDING * 2);
    }

    private void rebuildToolbar() {
        this.buttonList.clear();
        int btnY = panelY;
        int leftX = panelX + PANEL_PADDING;
        int leftSecondaryX = leftX + GuideIconButton.WIDTH + TOOLBAR_GAP;
        int rightToolbarLeft = getRightToolbarButtonsLeft();
        btnSearch = reuseToolbarButton(
            btnSearch,
            4,
            isSearchPage() ? leftX : getRightToolbarButtonX(0),
            btnY,
            GuideIconButton.Role.SEARCH);
        btnHomePage = reuseToolbarButton(
            btnHomePage,
            5,
            isSearchPage() ? leftSecondaryX : getRightToolbarButtonX(1),
            btnY,
            GuideIconButton.Role.HOMEPAGE);
        btnBack = reuseToolbarButton(
            btnBack,
            3,
            getRightToolbarButtonX(isSearchPage() ? 0 : 2),
            btnY,
            GuideIconButton.Role.BACK);
        btnForward = reuseToolbarButton(
            btnForward,
            2,
            getRightToolbarButtonX(isSearchPage() ? 1 : 3),
            btnY,
            GuideIconButton.Role.FORWARD);
        btnFullWidth = reuseToolbarButton(
            btnFullWidth,
            1,
            getRightToolbarButtonX(isSearchPage() ? 2 : 4),
            btnY,
            fullWidth ? GuideIconButton.Role.CLOSE_FULL_WIDTH_VIEW : GuideIconButton.Role.OPEN_FULL_WIDTH_VIEW);
        if (localGuide == null) {
            btnSettings = reuseToolbarButton(
                btnSettings,
                6,
                getRightToolbarButtonX(getRightToolbarButtonCount() - 2),
                btnY,
                GuideIconButton.Role.SETTINGS);
        }
        btnClose = reuseToolbarButton(
            btnClose,
            0,
            getRightToolbarButtonX(getRightToolbarButtonCount() - 1),
            btnY,
            GuideIconButton.Role.CLOSE);
        rebuildModeToolbarButtons(rightToolbarLeft - TOOLBAR_GAP, btnY);
        this.buttonList.add(btnSearch);
        this.buttonList.add(btnHomePage);
        this.buttonList.add(btnBack);
        this.buttonList.add(btnForward);
        this.buttonList.add(btnFullWidth);
        if (btnSettings != null) this.buttonList.add(btnSettings);
        this.buttonList.add(btnClose);
        updateToolbarButtonState();
    }

    private GuideIconButton reuseToolbarButton(@Nullable GuideIconButton button, int id, int x, int y,
        GuideIconButton.Role role) {
        if (button == null) {
            return new GuideIconButton(id, x, y, role);
        }
        button.id = id;
        button.xPosition = x;
        button.yPosition = y;
        button.setRole(role);
        button.visible = true;
        return button;
    }

    protected void rebuildModeToolbarButtons(int rightX, int btnY) {
        if (!GuideScreenEditorState.isEnabled()) {
            clearGuideEditorActionButtons();
            return;
        }

        btnGuideEditorReference = reuseEditorModeButton(
            btnGuideEditorReference,
            108,
            rightX - GuideIconButton.WIDTH,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_REFERENCE);
        buttonList.add(btnGuideEditorReference);
        rightX -= GuideIconButton.WIDTH + TOOLBAR_GAP;

        if (isHomeRoute()) {
            clearGuideEditorActionButtons();
            int x = rightX - GuideIconButton.WIDTH;
            btnGuideEditorToggle = reuseEditorModeButton(
                btnGuideEditorToggle,
                100,
                x,
                btnY,
                GuideIconButton.Role.GUIDE_EDITOR_TOGGLE);
            buttonList.add(btnGuideEditorToggle);
            return;
        }

        int x = rightX - GuideIconButton.WIDTH;
        btnGuideEditorAdvancedToggle = reuseEditorModeButton(
            btnGuideEditorAdvancedToggle,
            105,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_ADVANCED_TOGGLE);
        buttonList.add(btnGuideEditorAdvancedToggle);
        x -= GuideIconButton.WIDTH + TOOLBAR_GAP;
        btnGuideEditorLayoutPreviewOnly = reuseEditorModeButton(
            btnGuideEditorLayoutPreviewOnly,
            104,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_LAYOUT_PREVIEW_ONLY);
        buttonList.add(btnGuideEditorLayoutPreviewOnly);
        x -= GuideIconButton.WIDTH + TOOLBAR_GAP;
        btnGuideEditorLayoutEditorOnly = reuseEditorModeButton(
            btnGuideEditorLayoutEditorOnly,
            103,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_LAYOUT_EDITOR_ONLY);
        buttonList.add(btnGuideEditorLayoutEditorOnly);
        x -= GuideIconButton.WIDTH + TOOLBAR_GAP;
        btnGuideEditorLayoutSplit = reuseEditorModeButton(
            btnGuideEditorLayoutSplit,
            102,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_LAYOUT_SPLIT);
        buttonList.add(btnGuideEditorLayoutSplit);
        x -= GuideIconButton.WIDTH + TOOLBAR_GAP;
        btnGuideEditorAutosave = reuseEditorModeButton(
            btnGuideEditorAutosave,
            106,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_AUTOSAVE);
        buttonList.add(btnGuideEditorAutosave);
        x -= GuideIconButton.WIDTH + TOOLBAR_GAP;
        btnGuideEditorSave = reuseEditorModeButton(
            btnGuideEditorSave,
            107,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_SAVE);
        buttonList.add(btnGuideEditorSave);
        x -= GuideIconButton.WIDTH + TOOLBAR_GAP;
        btnGuideEditorToggle = reuseEditorModeButton(
            btnGuideEditorToggle,
            100,
            x,
            btnY,
            GuideIconButton.Role.GUIDE_EDITOR_TOGGLE);
        buttonList.add(btnGuideEditorToggle);
        rebuildGuideEditorActionButtons();
    }

    private GuideIconButton reuseEditorModeButton(@Nullable GuideIconButton button, int id, int x, int y,
        GuideIconButton.Role role) {
        if (button == null) {
            return new GuideIconButton(id, x, y, role);
        }
        button.id = id;
        button.xPosition = x;
        button.yPosition = y;
        button.setRole(role);
        button.visible = true;
        return button;
    }

    private void clearGuideEditorActionButtons() {
        guideEditorActionButtons.clear();
    }

    private void rebuildGuideEditorActionButtons() {
        if (!isGuideEditorActive()) {
            guideEditorActionButtons.clear();
            return;
        }

        for (GuideScreenEditorAction action : getGuideEditorActionOrder()) {
            int id = 2000 + action.ordinal();
            GuideIconButton button = guideEditorActionButtons.get(id);
            if (button == null) {
                button = new GuideIconButton(id, 0, 0, action.toRole());
                guideEditorActionButtons.put(id, button);
            } else {
                button.setRole(action.toRole());
                button.visible = true;
            }
            buttonList.add(button);
        }

        List<GuideEditorActionContribution> contributed = GuideScreenEditorActionRegistry.contributedActions(guide);
        for (int i = 0; i < contributed.size(); i++) {
            GuideEditorActionContribution action = contributed.get(i);
            int id = CONTRIBUTED_EDITOR_ACTION_ID_BASE + i;
            GuideIconButton button = guideEditorActionButtons.get(id);
            if (button == null) {
                button = new GuideIconButton(id, 0, 0, action.icon(), action.label());
                guideEditorActionButtons.put(id, button);
            } else {
                button.visible = true;
            }
            buttonList.add(button);
        }
    }

    private List<GuideScreenEditorAction> getGuideEditorActionOrder() {
        return GuideScreenEditorActionRegistry.toolbarActions(guideEditorAdvancedToolbarVisible);
    }

    @Override
    protected void actionPerformed(GuiButton btn) {
        if (btn == btnClose) {
            close();
        } else if (btn == btnSettings) {
            confirmGuideEditorDirtyBefore(() -> openSettings(false));
        } else if (btn == btnBack) {
            navigateBackInHistory();
        } else if (btn == btnForward) {
            navigateForwardInHistory();
        } else if (btn == btnFullWidth) {
            fullWidth = !fullWidth;
            try {
                ModConfig.ui.fullWidth = fullWidth;
                ModConfig.save();
            } catch (Throwable ignored) {
                // Saving the preference is optional for toggling the UI.
            }
            recomputePanelBounds();
            rebuildToolbar();
            layoutDocument = null;
            lastLayoutWidth = -1;
            ensureLayout();
            clampScroll();
        } else if (btn == btnSearch) {
            if (isSearchPage()) {} else if (currentRoute != null && currentRoute.isHome()) {
                restoreViewState(GuideScreenViewState.of(GuideScreenRoute.homeSearch(""), 0));
                focusSearchField();
            } else {
                navigateTo(GuideSearchPage.anchorForQuery(""));
                focusSearchField();
            }
        } else if (btn == btnHomePage) {
            if (currentRoute != null && currentRoute.isHome()) {
                return;
            }
            confirmGuideEditorDirtyBefore(() -> {
                rememberCurrentContentStateIfEligible();
                rememberNavigationState();
                restoreViewState(GuideScreenViewState.home());
                navBar.activateGuide(
                    null,
                    GuideNavBarState.defaultState(),
                    resolveNavigationTree(),
                    bookmarkState,
                    null,
                    null);
            });
        } else if (btn == btnGuideEditorToggle) {
            toggleGuideEditorEnabled();
        } else if (btn == btnGuideEditorReference) {
            Guide referenceGuide = guide != null ? guide
                : GuideRegistry.getAll()
                    .stream()
                    .findFirst()
                    .orElse(null);
            if (referenceGuide != null) {
                GuideEditorReferenceScreen reference = new GuideEditorReferenceScreen(
                    this,
                    referenceGuide,
                    LangUtil.getCurrentLanguage());
                guideEditorSkipNextInitDraftReload = true;
                prepareForTemporaryScreenChange();
                mc.displayGuiScreen(reference);
            }
        } else if (btn == btnGuideEditorAutosave) {
            toggleGuideEditorAutosave();
        } else if (btn == btnGuideEditorSave) {
            saveGuideEditorDraft();
        } else if (btn == btnGuideEditorLayoutSplit) {
            setGuideEditorLayoutMode(GuideScreenEditorLayoutMode.SPLIT);
        } else if (btn == btnGuideEditorLayoutEditorOnly) {
            setGuideEditorLayoutMode(GuideScreenEditorLayoutMode.EDITOR_ONLY);
        } else if (btn == btnGuideEditorLayoutPreviewOnly) {
            setGuideEditorLayoutMode(GuideScreenEditorLayoutMode.PREVIEW_ONLY);
        } else if (btn == btnGuideEditorAdvancedToggle) {
            toggleGuideEditorAdvancedButtons();
        } else if (btn != null && btn.id >= CONTRIBUTED_EDITOR_ACTION_ID_BASE) {
            runContributedGuideEditorAction(btn.id - CONTRIBUTED_EDITOR_ACTION_ID_BASE);
        } else if (btn != null && btn.id >= 2000) {
            handleGuideEditorActionButton(btn.id - 2000);
        }
    }

    public void applyGuideLanguage(String language) {
        if (!language.equals(GuideLanguage.getOverride())) {
            GuideScreenViewState state = captureCurrentViewState();
            GuideLanguageConfig.language = language;
            GuideLightweightReloadService.reloadGuides(mc.getResourceManager());
            GuideLanguageConfig.save();
            applyRoute(state.route());
            refreshNavigationTemplateRows();
            pendingRestoreViewState = state;
            homePageContextMenu = null;
            document = null;
            loadCurrentPage();
            rebuildToolbar();
        }
    }

    public void applyGuideSettings(GuideSettingsScreen.Settings settings, boolean showWelcome) {
        ModConfig.ui.contentZoom = settings.zoom();
        ModConfig.ui.fullWidthNarrowReadingMarginRatio = settings.margin();
        ModConfig.ui.guideNavigationPinned = settings.pinned();
        ModConfig.ui.guideNavigationWidth = settings.navigationWidth();
        ModConfig.save();
        refreshReadingLayout();
        mc.displayGuiScreen(this);
        if (showWelcome) openSettings(false);
    }

    public void refreshReadingLayout() {
        fullWidth = ModConfig.ui.fullWidth;
        navBar.setPinned(ModConfig.ui.guideNavigationPinned);
        currentZoom = resolveCurrentZoom();
        layoutDocument = null;
        lastLayoutWidth = -1;
        invalidateScrollbarOutline();
    }

    public void navigateBackFromHotkey() {
        navigateBackInHistory();
    }

    public void navigateForwardFromHotkey() {
        navigateForwardInHistory();
    }

    private void navigateBackInHistory() {
        NavigationState nav = navigationState;
        if (!nav.canGoBack()) {
            return;
        }
        confirmGuideEditorDirtyBefore(() -> {
            rememberCurrentContentStateIfEligible();
            rememberNavigationState();
            var prev = nav.navigateBack();
            if (prev != null) {
                ResourceLocation prevGuideId = prev.route() != null ? prev.route()
                    .guideId() : null;
                ResourceLocation oldGuideId = guide != null ? guide.getId() : null;
                boolean guideChanged = !Objects.equals(oldGuideId, prevGuideId);
                Set<NavigationNode.Key> carryOver = guideChanged ? navBar.getExpandedNodeKeysSnapshot() : null;
                restoreViewState(prev);
                if (guideChanged) {
                    navBar.activateGuide(
                        prevGuideId,
                        navigationState.recallNavigationState(prevGuideId),
                        resolveNavigationTree(),
                        bookmarkState,
                        prev.route()
                            .isContent()
                            && prev.route()
                                .anchor() != null ? prev.route()
                                    .anchor()
                                    .pageId() : null,
                        carryOver);
                }
            }
        });
    }

    private void navigateForwardInHistory() {
        NavigationState nav = navigationState;
        if (!nav.canGoForward()) {
            return;
        }
        confirmGuideEditorDirtyBefore(() -> {
            rememberCurrentContentStateIfEligible();
            rememberNavigationState();
            var next = nav.navigateForward();
            if (next != null) {
                ResourceLocation nextGuideId = next.route() != null ? next.route()
                    .guideId() : null;
                ResourceLocation oldGuideId = guide != null ? guide.getId() : null;
                boolean guideChanged = !Objects.equals(oldGuideId, nextGuideId);
                Set<NavigationNode.Key> carryOver = guideChanged ? navBar.getExpandedNodeKeysSnapshot() : null;
                restoreViewState(next);
                if (guideChanged) {
                    navBar.activateGuide(
                        nextGuideId,
                        navigationState.recallNavigationState(nextGuideId),
                        resolveNavigationTree(),
                        bookmarkState,
                        next.route()
                            .isContent()
                            && next.route()
                                .anchor() != null ? next.route()
                                    .anchor()
                                    .pageId() : null,
                        carryOver);
                }
            }
        });
    }

    /**
     * Releases preview worlds before replacing the page reference or document tree.
     */
    private void releaseCurrentPageRuntime() {
        if (currentPage != null) {
            currentPage.releaseRuntimeScenes();
        }
    }

    private void releaseGuideEditorPreviewRuntime() {
        if (guideEditorPreviewPage != null && guideEditorPreviewPage != currentPage) {
            guideEditorPreviewPage.releaseRuntimeScenes();
        }
    }

    private void loadCurrentPage() {
        clearInteractionState();
        releaseCurrentPageRuntime();
        closeTransientContextMenus();
        resetPendingSceneRegistrations();
        layoutDocument = null;
        lastLayoutWidth = -1;
        cachedBottomBarText = null;
        cachedBottomBarPage = null;
        cancelPendingPageLoad();
        if (currentRoute != null && currentRoute.isHome()) {
            currentPage = null;
            document = null;
            searchDocument = null;
            searchField = null;
            specialSearchField = null;
        } else if (isSearchPage()) {
            currentPage = null;
            document = null;
            specialSearchField = null;
            rebuildSearchDocumentIfNeeded(true);
        } else if (isResourceLinksPage()) {
            currentPage = null;
            searchField = null;
            specialSearchField = null;
            document = buildResourceLinksDocument();
        } else {
            searchField = null;
            currentPage = null;
            document = null;
            schedulePendingContentPageLoad();
        }
        if (document != null && isSpecialPageWithSearchField()) {
            applySpecialPageSearchQuery(queryFromCurrentAnchor());
        }
        syncSearchFieldToCurrentRoute();
        refreshCurrentPageTitle();
        if (isGuideEditorActive()) {
            refreshGuideEditorDraft(true);
        }
        updateToolbarButtonState();
    }

    private void queuePageSceneRegistrations(GuidePage page) {
        var scenes = page.scenes();
        for (int i = 0; i < scenes.size(); i++) {
            var scene = scenes.get(i);
            var level = scene.getLevel();
            if (level.isEmpty()) {
                continue;
            }
            String label = buildSceneRegistrationLabel(page, i);
            if (registeredSceneLabels.contains(label) || !queuedSceneRegistrationLabels.add(label)) {
                continue;
            }
            pendingSceneRegistrations.offerLast(new PendingSceneRegistration(page, i, label));
        }
    }

    private String buildSceneRegistrationLabel(GuidePage page, int sceneIndex) {
        if (hasContentRoute()) {
            return guide.getId() + "|" + page.sourcePack() + "|" + page.id() + "#" + sceneIndex;
        }
        return "scene|" + page.sourcePack() + "|" + page.id() + "#" + sceneIndex;
    }

    private void processPendingSceneRegistrations() {
        if (pendingSceneRegistrations.isEmpty()) {
            return;
        }
        long deadline = System.nanoTime() + SCENE_REGISTRATION_BUDGET_NANOS;
        GuideNhClientBridgeController bridgeController = GuideNhClientBridgeController.getInstance();
        while (!pendingSceneRegistrations.isEmpty() && System.nanoTime() < deadline) {
            PendingSceneRegistration registration = pendingSceneRegistrations.pollFirst();
            if (registration == null) {
                return;
            }
            queuedSceneRegistrationLabels.remove(registration.label);
            if (registration.page != currentPage || bridgeController.hasRememberedScene(registration.label)) {
                registeredSceneLabels.add(registration.label);
                continue;
            }
            var scenes = registration.page.scenes();
            if (registration.sceneIndex < 0 || registration.sceneIndex >= scenes.size()) {
                continue;
            }
            LytGuidebookScene scene = scenes.get(registration.sceneIndex);
            var level = scene.getLevel();
            if (level.isEmpty()) {
                registeredSceneLabels.add(registration.label);
                continue;
            }
            int[] bounds = level.getBounds();
            int sizeX = bounds[3] - bounds[0] + 1;
            int sizeY = bounds[4] - bounds[1] + 1;
            int sizeZ = bounds[5] - bounds[2] + 1;
            GuideStructureData structureData = RegionWandExporter
                .exportRegionAsStructureData(level, bounds[0], bounds[1], bounds[2], sizeX, sizeY, sizeZ);
            registeredSceneLabels.add(registration.label);
            if (structureData != null) {
                bridgeController.rememberScene(registration.label, structureData);
            }
        }
    }

    private void resetPendingSceneRegistrations() {
        pendingSceneRegistrations.clear();
        queuedSceneRegistrationLabels.clear();
    }

    private void tickCurrentPageScenes() {
        if (currentPage == null) {
            return;
        }
        if (!pendingSceneRegistrations.isEmpty()) {
            return;
        }
        // Scenes created by MaterializeTask appear after page compilation. GuidePage only scans
        // when the document content revision has changed.
        registerRuntimeScenes(currentPage);
        for (LytGuidebookScene scene : currentPage.scenes()) {
            // Refresh missing scene ranges after BlockRenderer6343 completes its background scan.
            scene.refreshStructureLibControlMetadata();
            scene.ponderTick();
        }
    }

    private void schedulePendingContentPageLoad() {
        if (!hasContentRoute()) {
            return;
        }
        pageLoadInProgress = true;
        pendingPageLoadRequestId = ++pageLoadRequestId;
    }

    private void cancelPendingPageLoad() {
        pendingPageLoadRequestId = ++pageLoadRequestId;
        pageLoadInProgress = false;
    }

    private void completePendingContentPageLoadIfNeeded() {
        if (!pageLoadInProgress || !hasContentRoute()) {
            return;
        }
        int requestId = pendingPageLoadRequestId;
        String pageIdStr = currentAnchor.pageId()
            .toString();
        ResourceLocation pageId = currentAnchor.pageId();

        CompileWorker worker = localGuide == null ? ClientProxy.getWorker() : null;
        GuidePage loadedPage = null;
        if (worker != null) {
            loadedPage = worker.getCompiledPage(pageId);
        }

        if (loadedPage == null && guide != null) {
            loadedPage = guide instanceof MutableGuide mutableGuide ? mutableGuide.getCachedCompiledPage(pageId)
                : guide.getPage(pageId);
        }

        if (loadedPage != null) {
            loadedPage.prepareForDisplay();
            LytHost lytHost = ClientProxy.getLytHost();
            if (!pageLoadInProgress || requestId != pendingPageLoadRequestId) return;
            currentPage = loadedPage;
            document = loadedPage.document();
            invalidateScrollbarOutline();
            lytHost.setCurrentPageId(pageIdStr);
            lytHost.setCurrentPageCollection(guide);
            lytHost.mountDocument(document);
            if (document != null && isSpecialPageWithSearchField()) {
                applySpecialPageSearchQuery(queryFromCurrentAnchor());
            }
            ensureLayout();
            scrollToCurrentAnchor();
            applyPendingRestoreScroll();
            syncSearchFieldToCurrentRoute();
            queuePageSceneRegistrations(loadedPage);
            pageLoadInProgress = false;
            rememberCurrentContentStateIfEligible();
            expandNavigationParentsToCurrentPage();
            refreshCurrentPageTitle();
            updateToolbarButtonState();
            // Mount the active page before scheduling its editor preview; mounting clears the shared materialization
            // queue.
            if (isGuideEditorActive() && guideEditorPreviewDirty) {
                rebuildGuideEditorPreview();
            }
            return;
        }

        if (worker != null) {
            worker.prioritize(pageId);
        }
        if (!pageLoadInProgress || requestId != pendingPageLoadRequestId) return;
        LytHost lytHost = ClientProxy.getLytHost();
        lytHost.setCurrentPageId(pageIdStr);
        lytHost.setCurrentPageCollection(guide);
        lytHost.mountDocument(LOADING_DOCUMENT);
        // pageLoadInProgress stays true — retry next tick
    }

    /**
     * Register scenes created at MOUNT time into GuidePage.scenes() for tick dispatch.
     */
    private static void registerRuntimeScenes(GuidePage page) {
        int found = page.refreshMaterializedScenes();
        if (found > 0) {
            GuideDebugLog.info(
                "[PonderDebug] registerRuntimeScenes: registered {} new scenes, total={}",
                found,
                page.scenes()
                    .size());
        }
    }

    private void tickGuideEditorPreviewScenes() {
        if (!isGuideEditorActive() || guideEditorPreviewPage == null) {
            return;
        }
        registerRuntimeScenes(guideEditorPreviewPage);
        for (LytGuidebookScene scene : guideEditorPreviewPage.scenes()) {
            scene.ponderTick();
        }
    }

    private float resolveCurrentZoom() {
        float global = Math.max(0.1f, ModConfig.ui.contentZoom);
        float perPage = currentPage != null && currentPage.pageMeta() != null ? currentPage.pageMeta()
            .zoom() : 1.0f;
        return global * (perPage > 0f ? perPage : 1.0f);
    }

    private static float resolveVisualScale(int referenceWidth, int actualWidth) {
        if (referenceWidth <= 0 || actualWidth >= referenceWidth) {
            return 1.0f;
        }
        return Math.clamp(actualWidth / (float) referenceWidth, 0.35f, 1.0f);
    }

    private int getVisualReferenceContentWidth() {
        return Math.max(20, panelW - PANEL_PADDING * 2 - GuideNavBar.WIDTH_CLOSED);
    }

    private int visualScalePermille(float visualScale) {
        return Math.round(Math.clamp(visualScale, 0.1f, 1.0f) * 1000.0f);
    }

    private LayoutContext createLayoutContext(int actualWidth, int referenceWidth) {
        return new LayoutContext(layoutFontMetrics).withVisualScale(resolveVisualScale(referenceWidth, actualWidth));
    }

    private void ensureLayout() {
        var activeDocument = getActiveDocument();
        if (activeDocument == null) return;
        int layoutWidth = Math.max(1, Math.round(contentW / currentZoom));
        int layoutVisualScalePermille = visualScalePermille(currentVisualScale);
        if (!activeDocument.hasLayout() || layoutDocument != activeDocument
            || lastLayoutWidth != layoutWidth
            || lastLayoutVisualScalePermille != layoutVisualScalePermille) {
            clearInteractionState();
            activeDocument.updateLayout(createLayoutContext(contentW, getVisualReferenceContentWidth()), layoutWidth);
            layoutDocument = activeDocument;
            lastLayoutWidth = layoutWidth;
            lastLayoutVisualScalePermille = layoutVisualScalePermille;
            invalidateScrollbarOutline();
        }
    }

    private void scrollToCurrentAnchor() {
        if (isHomeRoute()) return;
        if (!pendingAnchorScroll) return;
        if (currentAnchor == null || currentAnchor.anchor() == null) return;
        if (document == null) return;
        var target = new AnchorIndexer(document).get(currentAnchor.anchor());
        if (target == null) return;
        pendingAnchorScroll = false;
        var blockNode = target.blockNode();
        var flowContent = target.flowContent();
        if (flowContent instanceof LytFlowAnchor flowAnchor) {
            var layoutY = flowAnchor.getLayoutY();
            if (layoutY.isPresent()) {
                scrollY = layoutY.getAsInt();
                snapVisualScrollToTarget();
                return;
            }
        }
        LytRect bounds = blockNode.getBounds();
        if (bounds != null) {
            scrollY = bounds.y();
            snapVisualScrollToTarget();
        }
    }

    private void refreshCurrentPageTitle() {
        pageTitle.clearContent();
        cachedTitleLayoutWidth = -1;

        if (isExactHomeRoute()) {
            currentPageTitle = GuidebookText.HomePage.text();
            pageTitle.appendText(currentPageTitle);
            return;
        }

        if (currentAnchor == null) {
            currentPageTitle = "";
            return;
        }

        if (isHomeRoute()) {
            currentPageTitle = "";
            return;
        }

        if (isSearchPage()) {
            currentPageTitle = GuidebookText.Search.text();
            return;
        }

        if (isResourceLinksPage()) {
            currentPageTitle = GuidebookText.ResourceLinksTitle.text(resourceLinksTitle());
            pageTitle.appendText(currentPageTitle);
            return;
        }

        LytHeading extracted = currentPage != null ? currentPage.titleHeading() : null;

        if (extracted != null) {
            for (var flowContent : extracted.getContent()) {
                pageTitle.append(flowContent);
            }
            currentPageTitle = extracted.getTextContent();
        } else {
            String resolvedTitle = null;
            try {
                var node = resolveNavigationTree().getNodeById(currentAnchor.pageId());
                if (node != null) {
                    resolvedTitle = node.title();
                }
            } catch (Throwable ignored) {}

            if (resolvedTitle == null || resolvedTitle.isEmpty()) {
                resolvedTitle = currentAnchor.pageId()
                    .toString();
            }
            currentPageTitle = resolvedTitle;
            pageTitle.appendText(resolvedTitle);
        }
    }

    private int getContentHeight() {
        var activeDocument = getActiveDocument();
        if (activeDocument == null) {
            return 0;
        }
        if (isCenteredSearchStateDocument(activeDocument)) {
            return activeDocument.getContentHeight();
        }
        return activeDocument.getContentHeight() + getDocumentRenderOffsetY(activeDocument);
    }

    private int getDocumentViewportY() {
        return contentY;
    }

    private int getDocumentViewportHeight() {
        // Return in layout units: divide screen pixels by zoom.
        return currentZoom == 1.0f ? contentH : Math.max(1, Math.round(contentH / currentZoom));
    }

    private int getMaxScroll() {
        return Math.max(0, getContentHeight() - getDocumentViewportHeight());
    }

    private void clampScroll() {
        int max = getMaxScroll();
        if (scrollY < 0) scrollY = 0;
        if (scrollY > max) scrollY = max;
        if (Math.abs(visualScrollY - scrollY) > Math.max(96f, getDocumentViewportHeight() * 2f)) {
            visualScrollY = scrollY;
        }
        ClientProxy.getLytHost()
            .getViewport()
            .updateContent(contentW, contentH);
        ClientProxy.getLytHost()
            .getViewport()
            .scrollTo(scrollY);
    }

    private void snapVisualScrollToTarget() {
        visualScrollY = scrollY;
    }

    private void updateVisualState() {
        long now = System.nanoTime();
        if (lastVisualUpdateNanos == 0L) {
            lastVisualUpdateNanos = now;
            visualScrollY = scrollY;
            return;
        }
        float deltaSeconds = Math.min(0.05f, (now - lastVisualUpdateNanos) / 1_000_000_000f);
        lastVisualUpdateNanos = now;
        visualScrollY = smoothApproach(visualScrollY, scrollY, deltaSeconds, 28f);
        if (Math.abs(visualScrollY - scrollY) < 0.01f) {
            visualScrollY = scrollY;
        }
    }

    private static float smoothApproach(float current, float target, float deltaSeconds, float sharpness) {
        if (deltaSeconds <= 0f) {
            return current;
        }
        float blend = 1f - (float) Math.exp(-sharpness * deltaSeconds);
        return current + (target - current) * blend;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        hoveredItemStack = null;
        updateVisualState();
        drawTiledBackground();
        int previousContentX = contentX;
        int previousContentW = contentW;
        pollNavigationWidthDrag(mouseX);
        recomputePanelBounds();
        boolean panelBoundsChanged = consumePanelBoundsChanged();
        if (panelBoundsChanged || previousContentX != contentX || previousContentW != contentW) {
            rebuildToolbar();
            layoutDocument = null;
            lastLayoutWidth = -1;
            invalidateScrollbarOutline();
        }
        ensureSearchFields();
        if (navBar.isSearchFocused()) {
            unfocusOtherTextInputs();
        }
        rebuildSearchDocumentIfNeeded(false);
        currentZoom = resolveCurrentZoom();
        ensureLayout();
        clampScroll();
        pollContinuousMouseDrag(mouseX, mouseY);
        updateScrollbarOutlineHover(mouseX, mouseY);

        int navX = panelX;
        int navY = panelY + TOOLBAR_H + 1;
        int bottomBarH = hasBottomBar() ? TOOLBAR_H : 0;
        int navH = Math.max(20, panelH - TOOLBAR_H - 1 - bottomBarH);
        navBar.setBounds(navX, navY, navH);
        NavigationTree navTree = resolveNavigationTree();
        navBar.update(mouseX, mouseY, navTree, bookmarkState, guideEditorTextSelectionDrag);
        screenDebugComponents.beginFrame();
        if (screenDebugComponents.isEnabled()) {
            screenDebugComponents.add("GuideScreen", new LytRect(panelX, panelY, panelW, panelH), null, -1, null);
        }
        int contentMouseX = mouseX;
        int contentMouseY = mouseY;
        if (navBar.isOpen() && navBar.contains(mouseX, mouseY)) {
            contentMouseX = Integer.MIN_VALUE;
            contentMouseY = Integer.MIN_VALUE;
        }

        drawRect(panelX, panelY, panelX + panelW, panelY + panelH, BG_COLOR);
        drawBorder(panelX, panelY, panelW, panelH, BG_BORDER);

        drawRect(
            panelX,
            panelY + TOOLBAR_H,
            panelX + panelW,
            panelY + TOOLBAR_H + 1,
            ColorUtils.ARGB_FF2A2A2A.getColor());

        pollActiveSceneDrag();

        if (isGuideEditorActive()) {
            drawGuideEditorScreen(contentMouseX, contentMouseY);
        } else {
            var activeDocument = getActiveDocument();
            if (isExactHomeRoute()) {
                drawHomeContent(contentMouseX, contentMouseY);
            } else if (pageLoadInProgress) {
                drawLoadingMessage();
            } else if (activeDocument != null) {
                if (isCenteredSearchStateDocument(activeDocument)) {
                    drawCenteredSearchStateMessage(activeDocument);
                } else {
                    renderDocument(contentMouseX, contentMouseY);
                }
            } else {
                drawPageMissingMessage();
            }

            if (getMaxScroll() > 0) {
                drawScrollbar();
            }

            drawBottomBar();
        }

        // Recompute tooltip picking after layout publishes the current scene viewport.
        if (!isHomeRoute() && !isGuideEditorActive()) {
            updateSceneHover(contentMouseX, contentMouseY);
        }

        if (specialSearchField != null) {
            drawSpecialSearchField();
        }
        drawRect(panelX, panelY, panelX + panelW, panelY + TOOLBAR_H, BG_COLOR);
        drawRect(
            panelX,
            panelY + TOOLBAR_H,
            panelX + panelW,
            panelY + TOOLBAR_H + 1,
            ColorUtils.ARGB_FF2A2A2A.getColor());
        drawPageTitle();
        if (searchField != null) {
            drawSearchField();
        }

        drawGuideButtons(contentMouseX, contentMouseY);
        navBar.render(
            mc,
            guide != null ? guide.getId() : null,
            currentAnchor != null ? currentAnchor.pageId() : null,
            mouseX,
            mouseY,
            guide,
            bookmarkState,
            isNavigationNewPageButtonVisible());
        screenDebugComponents.include(navBar);
        if (isGuideEditorActive()) {
            drawGuideEditorContextMenu(mouseX, mouseY);
            GuideScreenNeiBridge.drawNativeNei(this, mouseX, mouseY);
        }
        drawHomePageContextMenu(mouseX, mouseY);
        drawNavBarContextMenu(mouseX, mouseY);

        if (isGuideEditorActive()) {
            GuideScreenNeiBridge.drawNativeNeiTooltip(this, mouseX, mouseY);
        }
        drawButtonTooltip(mouseX, mouseY);
        debugOverlay.onFrameStart();
        renderDebugOverlay(mouseX, mouseY);
    }

    private void renderDebugOverlay(int mouseX, int mouseY) {
        if (!ModConfig.debug.guiDebugMode) {
            return;
        }
        if (isGuideEditorActive()) {
            LytDocument previewDocument = guideEditorLayoutMode != GuideScreenEditorLayoutMode.EDITOR_ONLY
                && guideEditorPreviewPage != null ? guideEditorPreviewPage.document() : null;
            debugOverlay.render(
                width,
                height,
                mouseX,
                mouseY,
                getGuideEditorPreviewX(),
                getGuideEditorContentTop(),
                getGuideEditorPreviewPaneWidth(),
                getGuideEditorPreviewPaneHeight(),
                guideEditorPreviewScrollY,
                1.0f,
                previewDocument,
                getScreenDebugComponents(),
                fontRendererObj);
            return;
        }
        var activeDocument = getActiveDocument();
        debugOverlay.render(
            width,
            height,
            mouseX,
            mouseY,
            contentX,
            activeDocument != null ? getDocumentRenderY(activeDocument) : getDocumentViewportY(),
            Math.round(visualScrollY),
            currentZoom,
            activeDocument,
            getScreenDebugComponents(),
            new LytRect(contentX, getDocumentViewportY(), contentW, contentH),
            fontRendererObj);
    }

    @Override
    public List<ComponentEntry> getDebugComponents() {
        return getScreenDebugComponents();
    }

    @Override
    public List<DocumentGeometry> getDebugDocuments() {
        if (isGuideEditorActive()) {
            if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.EDITOR_ONLY || guideEditorPreviewPage == null)
                return List.of();
            LytRect viewport = new LytRect(
                getGuideEditorPreviewX(),
                getGuideEditorContentTop(),
                getGuideEditorPreviewPaneWidth(),
                getGuideEditorPreviewPaneHeight());
            return List.of(
                new DocumentGeometry(
                    guideEditorPreviewPage.document(),
                    viewport,
                    viewport,
                    guideEditorPreviewScrollY,
                    1));
        }
        LytDocument document = getActiveDocument();
        if (document == null) return List.of();
        LytRect viewport = new LytRect(contentX, getDocumentRenderY(document), contentW, contentH);
        LytRect clip = new LytRect(contentX, getDocumentViewportY(), contentW, contentH);
        return List.of(new DocumentGeometry(document, viewport, clip, visualScrollY, currentZoom));
    }

    private List<ComponentEntry> getScreenDebugComponents() {
        var root = screenDebugComponents.getRoot();
        var toolbar = screenDebugComponents.add(
            "TopToolbar",
            new LytRect(panelX, panelY, panelW, TOOLBAR_H),
            null,
            ScreenDebugComponents.CHROME_LAYER,
            root);
        for (Object buttonObject : buttonList) {
            if (buttonObject instanceof GuiButton button && button.visible) {
                String name = button instanceof GuideIconButton iconButton && iconButton.getRole() != null
                    ? "Button:" + iconButton.getRole()
                        .name()
                    : "Button:" + button.id;
                screenDebugComponents.add(
                    name,
                    new LytRect(button.xPosition, button.yPosition, button.width, button.height),
                    "Enabled: " + button.enabled + " | " + button.displayString,
                    ScreenDebugComponents.CHROME_LAYER,
                    button.yPosition < panelY + TOOLBAR_H ? toolbar : root);
            }
        }
        if (isGuideEditorActive()) {
            for (var entry : getGuideEditorDebugComponents()) {
                screenDebugComponents
                    .add(entry.getName(), entry.getBounds(), entry.getExtraInfo(), entry.getPriority(), root);
            }
        }
        return screenDebugComponents.getDebugComponents();
    }

    private List<ComponentEntry> getGuideEditorDebugComponents() {
        List<ComponentEntry> components = new ArrayList<>(buttonList.size() + 4);
        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.PREVIEW_ONLY && guideEditorTextArea != null) {
            components.add(
                new DebugComponent.SimpleComponentEntry(
                    "MarkdownEditor",
                    guideEditorTextArea.getBounds(),
                    null,
                    ScreenDebugComponents.CONTENT_LAYER));
        }
        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.EDITOR_ONLY) {
            int previewX = getGuideEditorPreviewX();
            int previewY = getGuideEditorContentTop();
            int previewWidth = getGuideEditorPreviewPaneWidth();
            int previewHeight = getGuideEditorPreviewPaneHeight();
            if (previewWidth > 0 && previewHeight > 0) {
                components.add(
                    new DebugComponent.SimpleComponentEntry(
                        "PreviewPane",
                        new LytRect(previewX, previewY, previewWidth, previewHeight),
                        null,
                        -1));
            }
        }
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.SPLIT) {
            components.add(
                new DebugComponent.SimpleComponentEntry(
                    "SplitDivider",
                    new LytRect(
                        getGuideEditorDividerX(),
                        getGuideEditorContentTop(),
                        1,
                        getGuideEditorPreviewPaneHeight()),
                    null,
                    ScreenDebugComponents.CONTENT_LAYER + 1));
            components.add(
                new DebugComponent.SimpleComponentEntry(
                    "SplitDividerHitArea",
                    new LytRect(
                        getGuideEditorDividerX() - 2,
                        getGuideEditorContentTop(),
                        5,
                        getGuideEditorPreviewPaneHeight()),
                    null,
                    ScreenDebugComponents.CONTENT_LAYER + 1));
        }
        return components;
    }

    private void drawGuideButtons(int mouseX, int mouseY) {
        for (Object buttonObject : buttonList) {
            if (buttonObject instanceof GuiButton button) {
                button.drawButton(mc, mouseX, mouseY);
            }
        }
    }

    private void drawBottomBar() {
        if (!hasBottomBar()) return;

        int barY = panelY + panelH - TOOLBAR_H;
        drawRect(panelX, barY, panelX + panelW, panelY + panelH, BG_COLOR);
        drawRect(panelX, barY, panelX + panelW, barY + 1, ColorUtils.ARGB_FF2A2A2A.getColor());
        if (screenDebugComponents.isEnabled()) {
            screenDebugComponents.add(
                "BottomBar",
                new LytRect(panelX, barY, panelW, TOOLBAR_H),
                null,
                ScreenDebugComponents.CHROME_LAYER,
                screenDebugComponents.getRoot());
        }

        if (currentPage == null) {
            return;
        }
        @Nullable
        FrontmatterPageMeta meta = currentPage.pageMeta();

        FontRenderer fr = mc.fontRenderer;
        if (cachedBottomBarText == null || cachedBottomBarPage != currentPage || cachedBottomBarWidth != this.width) {
            cachedBottomBarText = buildBottomBarText(meta);
            cachedBottomBarPage = currentPage;
            cachedBottomBarWidth = this.width;
        }
        String text = cachedBottomBarText;
        if (text.isEmpty()) return;

        int textRightX = panelX + panelW - 6 - 2;
        int textW = fr.getStringWidth(text);
        int textX = textRightX - textW;
        int textY = barY + (TOOLBAR_H - fr.FONT_HEIGHT) / 2 + 1;
        fr.drawString(text, textX, textY, ColorUtils.ARGB_FFAAAAAA.getColor(), false);
        if (screenDebugComponents.isEnabled()) {
            var metadata = screenDebugComponents.add(
                "PageMetadata",
                new LytRect(textX, textY, textW, fr.FONT_HEIGHT),
                text,
                ScreenDebugComponents.CHROME_LAYER,
                screenDebugComponents.getRoot());
            int offset = 0;
            int partIndex = 0;
            while (offset < text.length()) {
                int end = text.indexOf("§r§7", offset);
                end = end < 0 ? text.length() : end + 4;
                String part = text.substring(offset, end);
                int partX = textX + fr.getStringWidth(text.substring(0, offset));
                screenDebugComponents.add(
                    partIndex == 0 ? "PageSource" : "MetadataDetail",
                    new LytRect(partX, textY, fr.getStringWidth(part), fr.FONT_HEIGHT),
                    part,
                    ScreenDebugComponents.CHROME_LAYER,
                    metadata);
                offset = end;
                partIndex++;
            }
        }
    }

    private void drawHomeContent(int mouseX, int mouseY) {
        ResourceLocation logoTexture = getHomeLogoTexture();
        if (logoTexture == null || homeLogoWidth <= 0 || homeLogoHeight <= 0) {
            return;
        }
        var sections = homePageDataBuilder.build(bookmarkState, homeHistory);
        var layout = HomePageLayout.compute(contentX, contentY, contentW, contentH, homeLogoWidth, homeLogoHeight);
        homePageController.render(mc, sections, layout, logoTexture, homeLogoWidth, homeLogoHeight, mouseX, mouseY);
        screenDebugComponents.include(homePageController);
    }

    @Nullable
    private static ResourceLocation getHomeLogoTexture() {
        if (homeLogoTexture != null) {
            return homeLogoTexture;
        }

        try (InputStream inputStream = GuideScreen.class.getResourceAsStream(HOME_LOGO_RESOURCE_PATH)) {
            if (inputStream == null) {
                GuideDebugLog.warn("GuideScreen home logo resource not found at {}", HOME_LOGO_RESOURCE_PATH);
                return null;
            }
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                GuideDebugLog.warn("GuideScreen home logo failed to decode at {}", HOME_LOGO_RESOURCE_PATH);
                return null;
            }
            homeLogoWidth = image.getWidth();
            homeLogoHeight = image.getHeight();
            homeLogoTexture = Minecraft.getMinecraft()
                .getTextureManager()
                .getDynamicTextureLocation(HOME_LOGO_SOURCE.getResourcePath(), new DynamicTexture(image));
            return homeLogoTexture;
        } catch (Exception e) {
            GuideDebugLog.warn("GuideScreen failed to load home logo from {}", HOME_LOGO_RESOURCE_PATH, e);
            return null;
        }
    }

    private void pollActiveSceneDrag() {
        if (activeScene != null) {
            activeScene.pollDrag();
        }
    }

    private void pollContinuousMouseDrag(int mouseX, int mouseY) {
        if (guideMouseEventButton < 0 || guideLastMouseEvent <= 0L) {
            return;
        }
        if (guideMouseEventButton <= 2 && !Mouse.isButtonDown(guideMouseEventButton)) {
            autocompleteController.handleMouseReleased(guideMouseEventButton);
            return;
        }
        long heldTime = Minecraft.getSystemTime() - guideLastMouseEvent;
        mouseClickMove(mouseX, mouseY, guideMouseEventButton, heldTime);
    }

    private void pollNavigationWidthDrag(int mouseX) {
        if (guideMouseEventButton == 0 && guideLastMouseEvent > 0L && Mouse.isButtonDown(0)) {
            handleNavigationResize(mouseX, 0);
        }
    }

    private void drawGuideEditorScreen(int mouseX, int mouseY) {
        ensureGuideEditorTextArea();
        updateGuideEditorTextFromArea();

        int toolbarY = panelY + TOOLBAR_H + 1;
        int toolbarBottom = layoutGuideEditorActionButtons(contentX, toolbarY, contentW);
        int editorTop = Math.max(toolbarBottom + 2, toolbarY + GUIDE_EDITOR_TOOLBAR_H + 2);
        guideEditorActionToolbarBottom = toolbarBottom;
        guideEditorEditorTop = editorTop;
        int editorBottom = panelY + panelH - PANEL_PADDING;
        int editorHeight = Math.max(20, editorBottom - editorTop);
        int editorAreaWidth = Math.max(20, contentW);

        int leftPaneWidth = resolveGuideEditorLeftPaneWidth(editorAreaWidth);
        int splitGap = guideEditorLayoutMode == GuideScreenEditorLayoutMode.SPLIT ? 1 : 0;
        int previewPaneX = contentX + leftPaneWidth + splitGap;
        int previewPaneWidth = Math.max(0, editorAreaWidth - leftPaneWidth - splitGap);
        updateGuideEditorPreviewHover(mouseX, mouseY);

        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.PREVIEW_ONLY && guideEditorTextArea != null) {
            guideEditorTextArea.setBounds(contentX, editorTop, Math.max(1, leftPaneWidth), editorHeight);
            guideEditorTextArea.draw(false);
        }

        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.SPLIT) {
            int dividerX = contentX + leftPaneWidth;
            drawRect(dividerX, editorTop, dividerX + 1, editorTop + editorHeight, resolveGuideEditorDividerColor());
        }

        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.EDITOR_ONLY && guideEditorPreviewPage != null) {
            renderGuideEditorPreview(previewPaneX, editorTop, previewPaneWidth, editorHeight);
        }

        drawGuideEditorAutocomplete(mouseX, mouseY);
    }

    private void drawGuideEditorAutocomplete(int mouseX, int mouseY) {
        if (!autocompleteController.isOpen()) {
            return;
        }
        if (!isAutocompleteAnchorVisible()) {
            autocompleteController.close();
            return;
        }
        autocompleteController.draw(mouseX, mouseY, fontRendererObj);
        screenDebugComponents.include(autocompleteController);
    }

    private boolean isAutocompleteAnchorVisible() {
        if (guideEditorTextArea == null) {
            return false;
        }
        int anchorY = getAutocompleteAnchorY();
        return guideEditorTextArea.isCursorVisibleInViewport() && anchorY >= guideEditorEditorTop
            && anchorY <= getGuideEditorContentBottom();
    }

    private int getAutocompleteAnchorX() {
        return contentX + (guideEditorTextArea != null ? guideEditorTextArea.getCursorPixelX() : 0);
    }

    private int getAutocompleteAnchorY() {
        return getGuideEditorContentTop() + (guideEditorTextArea != null ? guideEditorTextArea.getCursorPixelY() : 0)
            + (guideEditorTextArea != null ? guideEditorTextArea.getLineHeightPixels()
                : GuideFontCompat.getLineHeight(fontRendererObj) + 2)
            + AUTOCOMPLETE_CURSOR_GAP_Y;
    }

    /**
     * Feeds the completion session with the editor text and the guide data its providers resolve
     * against. Runs every tick so page references, anchors, and image paths stay current.
     */
    private void updateGuideEditorAutocomplete() {
        if (!isGuideEditorActive() || guideEditorTextArea == null) {
            autocompleteController.close();
            return;
        }
        resolveGuideSyntaxModel();
        autocompleteController.update(
            guideEditorTextArea.getText(),
            guideEditorTextArea.getCursorIndex(),
            getAutocompleteAnchorX(),
            getAutocompleteAnchorY(),
            width,
            height,
            fontRendererObj,
            syntaxEnvironment());
    }

    /**
     * The syntax model of the loaded guide. Building a model is cached per extension collection, so this
     * only does work when the guide changes.
     */
    @Nullable
    private SyntaxEnvironment syntaxEnvironment;

    private SyntaxEnvironment syntaxEnvironment() {
        if (syntaxEnvironment == null) {
            syntaxEnvironment = new GuideEditorSyntaxEnvironment();
        }
        return syntaxEnvironment;
    }

    private final class GuideEditorSyntaxEnvironment implements SyntaxEnvironment {

        @Nullable
        private Object cachedGuide;
        private long cachedPagePathsRevision = Long.MIN_VALUE;
        private List<String> cachedPagePaths = List.of();

        @Override
        @Nullable
        public Guide guide() {
            return GuideScreen.this.guide;
        }

        @Override
        public List<String> pagePaths() {
            MutableGuide current = getCurrentGuide();
            // Invalidate by navigation revision: language changes can replace every id without changing the page
            // count.
            long revision = GuideRegistry.getNavigationRevision();
            if (cachedGuide == current && cachedPagePathsRevision == revision) {
                return cachedPagePaths;
            }
            cachedGuide = current;
            cachedPagePathsRevision = revision;
            int pageCount = current != null ? current.getPages()
                .size() : 0;
            List<String> paths = new ArrayList<>(pageCount);
            if (current != null) {
                for (ParsedGuidePage page : current.getPages()) {
                    paths.add(
                        page.getId()
                            .toString());
                }
            }
            cachedPagePaths = paths;
            return paths;
        }

        @Override
        public String documentText() {
            return guideEditorTextArea != null ? guideEditorTextArea.getText() : "";
        }
    }

    /**
     * Resolves the editor syntax model each tick. The cache tracks extension identity and registration
     * revision to pick up new contributions.
     */
    private GuideSyntaxModel resolveGuideSyntaxModel() {
        GuideSyntaxModel model = GuideSyntaxModel.of(guide != null ? guide.getExtensions() : null);
        if (model != autocompleteModel) {
            autocompleteModel = model;
            autocompleteController.setModel(model);
        }
        return model;
    }

    private void applyGuideEditorAutocompleteCommit() {
        AutocompleteCommit commit = autocompleteController.takePendingCommit();
        if (commit == null || guideEditorTextArea == null) {
            return;
        }
        runGuideEditorTextMutation(
            () -> guideEditorTextArea
                .applyEdit(commit.getText(), commit.getSelectionStart(), commit.getSelectionEnd()));
        autocompleteController.dismissPopup();
    }

    private int resolveGuideEditorDividerColor() {
        if (guideEditorDraggingDivider) {
            return ColorUtils.ARGB_FF5EA8FF.getColor();
        }
        if (guideEditorDividerHoverStartedAtMillis <= 0L) {
            return ColorUtils.ARGB_FF4A4A4A.getColor();
        }
        long elapsed = System.currentTimeMillis() - guideEditorDividerHoverStartedAtMillis;
        return elapsed >= GUIDE_EDITOR_DIVIDER_HOVER_DELAY_MILLIS ? ColorUtils.ARGB_FF5EA8FF.getColor()
            : ColorUtils.ARGB_FF4A4A4A.getColor();
    }

    private void updateGuideEditorPreviewHover(int mouseX, int mouseY) {
        if (!isGuideEditorActive()) {
            return;
        }
        updateGuideEditorDividerHover(mouseX, mouseY);
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.EDITOR_ONLY) {
            clearGuideEditorPreviewHover();
            return;
        }
        if (!isInsideGuideEditorPreview(mouseX, mouseY)) {
            clearGuideEditorPreviewHover();
            return;
        }
        var interaction = getGuideEditorPreviewInteractionState(mouseX, mouseY);
        LytDocument previewDocument = guideEditorPreviewPage != null ? guideEditorPreviewPage.document() : null;
        if (previewDocument != null) {
            previewDocument.setHoveredElement(interaction != null ? interaction.hit : null);
        }
        LytGuidebookScene scene = interaction != null ? interaction.scene : null;
        updateHoveredScene(scene, mouseX, mouseY);
    }

    private void updateGuideEditorDividerHover(int mouseX, int mouseY) {
        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.SPLIT) {
            guideEditorDividerHoverStartedAtMillis = 0L;
            return;
        }
        int dividerX = getGuideEditorDividerX();
        boolean hovering = Math.abs(mouseX - dividerX) <= 2 && mouseY >= getGuideEditorContentTop()
            && mouseY < getGuideEditorContentBottom();
        if (!hovering) {
            guideEditorDividerHoverStartedAtMillis = 0L;
        } else if (guideEditorDividerHoverStartedAtMillis <= 0L) {
            guideEditorDividerHoverStartedAtMillis = System.currentTimeMillis();
        }
    }

    private void clearGuideEditorPreviewHover() {
        if (guideEditorPreviewPage != null && guideEditorPreviewPage.document() != null) {
            guideEditorPreviewPage.document()
                .setHoveredElement(null);
        }
        if (hoveredScene != null && isGuideEditorActive()) {
            clearHoveredScene();
        }
    }

    private void drawGuideEditorContextMenu(int mouseX, int mouseY) {
        if (guideEditorContextMenu == null || !guideEditorContextMenu.isOpen()) {
            return;
        }
        guideEditorContextMenu.setViewport(this.width, this.height, fontRendererObj);
        guideEditorContextMenu.update(mouseX, mouseY, this.width, this.height, fontRendererObj);
        guideEditorContextMenu.draw(fontRendererObj, mouseX, mouseY);
        screenDebugComponents.include(guideEditorContextMenu);
    }

    private void drawHomePageContextMenu(int mouseX, int mouseY) {
        if (homePageContextMenu == null || !homePageContextMenu.isOpen()) {
            return;
        }
        homePageContextMenu.setViewport(this.width, this.height, fontRendererObj);
        homePageContextMenu.update(mouseX, mouseY, this.width, this.height, fontRendererObj);
        homePageContextMenu.draw(fontRendererObj, mouseX, mouseY);
        screenDebugComponents.include(homePageContextMenu);
    }

    private void drawNavBarContextMenu(int mouseX, int mouseY) {
        if (navBarContextMenu == null || !navBarContextMenu.isOpen()) {
            return;
        }
        navBarContextMenu.setViewport(this.width, this.height, fontRendererObj);
        navBarContextMenu.update(mouseX, mouseY, this.width, this.height, fontRendererObj);
        navBarContextMenu.draw(fontRendererObj, mouseX, mouseY);
        screenDebugComponents.include(navBarContextMenu);
    }

    private int layoutGuideEditorActionButtons(int startX, int startY, int availableWidth) {
        int x = startX;
        int y = startY;
        int rowHeight = GuideIconButton.HEIGHT + 2;
        int maxX = startX + Math.max(GuideIconButton.WIDTH, availableWidth);
        List<GuideScreenEditorAction> actions = getGuideEditorActionOrder();
        for (GuideScreenEditorAction action : actions) {
            int buttonId = 2000 + action.ordinal();
            GuideIconButton button = guideEditorActionButtons.get(buttonId);
            if (button == null) {
                continue;
            }
            if (x + GuideIconButton.WIDTH > maxX && x > startX) {
                x = startX;
                y += rowHeight;
            }
            button.xPosition = x;
            button.yPosition = y;
            button.visible = true;
            button.enabled = true;
            x += GuideIconButton.WIDTH + TOOLBAR_GAP;
        }

        List<GuideEditorActionContribution> contributed = GuideScreenEditorActionRegistry.contributedActions(guide);
        for (int i = 0; i < contributed.size(); i++) {
            GuideIconButton button = guideEditorActionButtons.get(CONTRIBUTED_EDITOR_ACTION_ID_BASE + i);
            if (button == null) {
                continue;
            }
            if (x + GuideIconButton.WIDTH > maxX && x > startX) {
                x = startX;
                y += rowHeight;
            }
            button.xPosition = x;
            button.yPosition = y;
            button.visible = true;
            button.enabled = true;
            x += GuideIconButton.WIDTH + TOOLBAR_GAP;
        }
        return y + rowHeight;
    }

    private int resolveGuideEditorLeftPaneWidth(int editorAreaWidth) {
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.PREVIEW_ONLY) {
            return 0;
        }
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.EDITOR_ONLY) {
            return editorAreaWidth;
        }
        int divider = guideEditorDividerPercent;
        int leftPaneWidth = Math.round(editorAreaWidth * (divider / 100.0f));
        int maxLeft = Math.max(GUIDE_EDITOR_MIN_SPLIT_PANE_W, editorAreaWidth - GUIDE_EDITOR_MIN_SPLIT_PANE_W - 1);
        return Math.clamp(leftPaneWidth, GUIDE_EDITOR_MIN_SPLIT_PANE_W, maxLeft);
    }

    private void renderGuideEditorPreview(int x, int y, int width, int height) {
        if (guideEditorPreviewPage == null) {
            return;
        }
        LytDocument previewDocument = guideEditorPreviewPage.document();
        if (previewDocument == null) {
            return;
        }
        int renderWidth = Math.max(1, width);
        int layoutWidth = Math.max(1, renderWidth - SCROLLBAR_W - 1);
        int previewVisualScalePermille = visualScalePermille(
            resolveVisualScale(getVisualReferenceContentWidth(), layoutWidth));
        if (!previewDocument.hasLayout() || previewDocument.getAvailableWidth() != layoutWidth
            || guideEditorPreviewVisualScalePermille != previewVisualScalePermille) {
            previewDocument
                .updateLayout(createLayoutContext(layoutWidth, getVisualReferenceContentWidth()), layoutWidth);
            guideEditorPreviewVisualScalePermille = previewVisualScalePermille;
        }
        if (guideEditorScrollMap == null
            || !guideEditorScrollMap.matches(previewDocument, guideEditorTextArea, getGuideEditorPreviewPaneHeight())) {
            syncGuideEditorPreviewScrollFromEditor();
        }
        int renderHeight = Math.max(1, height);
        int maxScroll = Math.max(0, previewDocument.getContentHeight() - renderHeight);
        if (guideEditorPreviewScrollY > maxScroll) {
            guideEditorPreviewScrollY = maxScroll;
        }
        cachedPreviewViewport = cachedRect(
            cachedPreviewViewport,
            0,
            guideEditorPreviewScrollY,
            layoutWidth,
            renderHeight);
        cachedPreviewScissor = cachedRect(cachedPreviewScissor, x, y, renderWidth, renderHeight);
        reusableRenderCtx.setViewport(cachedPreviewViewport);
        reusableRenderCtx.setScreenHeight(this.height);
        reusableRenderCtx.setDocumentOrigin(x, y);
        reusableRenderCtx.setScrollOffsetY(guideEditorPreviewScrollY);
        reusableRenderCtx.setZoom(1.0f);
        reusableRenderCtx.pushScissor(cachedPreviewScissor);
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0f);
        GL11.glTranslatef(0f, -(float) guideEditorPreviewScrollY, 0f);
        try {
            previewDocument.render(reusableRenderCtx);
        } catch (Throwable t) {
            GuideDebugLog.warn("Failed to render guide editor preview", t);
        } finally {
            GL11.glPopMatrix();
            reusableRenderCtx.restoreExternalRenderState();
            reusableRenderCtx.popScissor();
            reusableRenderCtx.restoreExternalRenderState();
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            ColorUtils.applyGlColor(ColorUtils.WHITE.getColor());
        }
        drawGuideEditorPreviewScrollbar(
            x + renderWidth - SCROLLBAR_W,
            y,
            renderHeight,
            previewDocument.getContentHeight());
    }

    private void drawGuideEditorPreviewScrollbar(int barX, int barY, int barH, int contentH) {
        if (barH <= 0 || contentH <= barH) {
            return;
        }
        int barW = SCROLLBAR_W;
        drawRect(barX, barY, barX + barW, barY + barH, ColorUtils.SCROLLBAR_TRACK.getColor());
        int thumbH = Math.max(16, (int) ((long) barH * barH / contentH));
        int maxScroll = Math.max(0, contentH - barH);
        int thumbY = maxScroll > 0 ? barY + (int) ((long) (barH - thumbH) * guideEditorPreviewScrollY / maxScroll)
            : barY;
        drawRect(barX, thumbY, barX + barW, thumbY + thumbH, ColorUtils.SCROLLBAR_THUMB.getColor());
        if (screenDebugComponents.isEnabled()) {
            var track = screenDebugComponents.add(
                "PreviewScrollbarTrack",
                new LytRect(barX, barY, barW, barH),
                null,
                ScreenDebugComponents.CONTENT_LAYER + 1,
                screenDebugComponents.getRoot());
            screenDebugComponents.add(
                "PreviewScrollbarThumb",
                new LytRect(barX, thumbY, barW, thumbH),
                null,
                ScreenDebugComponents.CONTENT_LAYER + 1,
                track);
        }
    }

    private boolean handleGuideEditorKey(char typedChar, int keyCode) {
        if (!isGuideEditorActive() || guideEditorTextArea == null) {
            return false;
        }
        if (guideEditorSuppressTextFocusUntilGuideHotkeyRelease) {
            if (keyCode == OpenGuideHotkey.OPEN_GUIDE_KEY.getKeyCode() || OpenGuideHotkey.isKeyHeld()) {
                guideEditorTextArea.setFocused(false);
                return true;
            }
            guideEditorSuppressTextFocusUntilGuideHotkeyRelease = false;
        }
        if (handleGuideEditorAutocompleteKey(typedChar, keyCode)) {
            return true;
        }
        if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                closeGuideEditorContextMenu();
            }
            return true;
        }
        if (keyCode == Keyboard.KEY_ESCAPE && guideEditorTextArea.isFocused()) {
            guideEditorTextArea.setFocused(false);
            return true;
        }
        if ((keyCode == Keyboard.KEY_Z && GuiScreen.isShiftKeyDown())
            && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            performGuideEditorAction(GuideScreenEditorAction.REDO);
            return true;
        }
        if (keyCode == Keyboard.KEY_Y
            && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            performGuideEditorAction(GuideScreenEditorAction.REDO);
            return true;
        }
        if (keyCode == Keyboard.KEY_Z
            && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            performGuideEditorAction(GuideScreenEditorAction.UNDO);
            return true;
        }
        if (keyCode == Keyboard.KEY_S
            && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            saveGuideEditorDraft();
            return true;
        }
        if (!guideEditorTextArea.isFocused()) {
            return false;
        }
        final boolean[] handled = new boolean[1];
        runGuideEditorTextMutation(() -> handled[0] = guideEditorTextArea.keyTyped(typedChar, keyCode));
        if (handled[0]) {
            syncGuideEditorPreviewScrollFromEditor();
            return true;
        }
        return false;
    }

    /**
     * Routes a key stroke through the completion popup while it is open. Accepting a candidate edits
     * the text through {@link #runGuideEditorTextMutation} so undo history stays consistent.
     */
    private boolean handleGuideEditorAutocompleteKey(char typedChar, int keyCode) {
        GuideEditorAutocompleteController.KeyResult result = autocompleteController
            .handleKey(guideEditorTextArea.getText(), typedChar, keyCode);
        switch (result) {
            case IGNORED:
                return false;
            case COMMIT:
                applyGuideEditorAutocompleteCommit();
                return true;
            case FORWARD_TO_EDITOR:
                runGuideEditorTextMutation(() -> guideEditorTextArea.keyTyped(typedChar, keyCode));
                syncGuideEditorPreviewScrollFromEditor();
                return true;
            default:
                return true;
        }
    }

    private boolean handleGuideEditorMouseClicked(int mouseX, int mouseY, int button) {
        if (!isGuideEditorActive()) {
            return false;
        }
        if (GuideScreenNeiBridge.isDraggingItem()) {
            return false;
        }
        if (guideEditorTextArea != null
            && autocompleteController.handleMouseClick(guideEditorTextArea.getText(), mouseX, mouseY, button)) {
            applyGuideEditorAutocompleteCommit();
            return true;
        }
        if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
            if (button == 1 && tryOpenGuideEditorTextContextMenu(mouseX, mouseY)) {
                return true;
            }
            return guideEditorContextMenu
                .mouseClicked(mouseX, mouseY, button, this::performGuideEditorAction, fontRendererObj, width, height);
        }
        if (!isInsideGuideEditorContent(mouseX, mouseY)) {
            if (guideEditorTextArea != null && !guideEditorTextArea.contains(mouseX, mouseY)
                && !isInsideGuideEditorToolbar(mouseX, mouseY)) {
                guideEditorTextArea.setFocused(false);
            }
            return false;
        }

        if (button == 1 && tryOpenGuideEditorTextContextMenu(mouseX, mouseY)) {
            return true;
        }

        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.SPLIT && button == 0) {
            int dividerX = getGuideEditorDividerX();
            if (Math.abs(mouseX - dividerX) <= 2) {
                guideEditorDraggingDivider = true;
                guideEditorDividerGrabOffset = mouseX - dividerX;
                return true;
            }
        }

        if (button == 0 && isInsideGuideEditorPreviewScrollbar(mouseX, mouseY)) {
            if (guideEditorTextArea != null) {
                guideEditorTextArea.setFocused(false);
            }
            guideEditorDraggingPreviewScrollbar = true;
            int barY = getGuideEditorContentTop();
            int barH = Math.max(1, getGuideEditorPreviewPaneHeight());
            int contentH = guideEditorPreviewPage.document()
                .getContentHeight();
            int thumbH = Math.max(16, (int) ((long) barH * barH / Math.max(1, contentH)));
            int maxScroll = Math.max(0, contentH - barH);
            int thumbY = maxScroll > 0 ? barY + (int) ((long) (barH - thumbH) * guideEditorPreviewScrollY / maxScroll)
                : barY;
            guideEditorPreviewScrollbarGrabOffset = mouseY - thumbY;
            updateGuideEditorPreviewScrollFromMouse(mouseY);
            syncGuideEditorEditorScrollFromPreview();
            return true;
        }

        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.PREVIEW_ONLY) {
            handleGuideEditorPreviewClick(mouseX, mouseY, button);
            return true;
        }

        if (guideEditorTextArea != null && guideEditorTextArea.contains(mouseX, mouseY)) {
            guideEditorTextArea.setFocused(true);
            boolean handled = guideEditorTextArea.mouseClicked(mouseX, mouseY, button);
            guideEditorTextSelectionDrag = button == 0 && handled;
            updateGuideEditorTextFromArea();
            syncGuideEditorPreviewScrollFromEditor();
            return handled;
        }

        if (isInsideGuideEditorPreview(mouseX, mouseY)) {
            handleGuideEditorPreviewClick(mouseX, mouseY, button);
            return true;
        }

        return true;
    }

    private boolean handleGuideEditorPreviewClick(int mouseX, int mouseY, int button) {
        if (guideEditorTextArea != null) {
            guideEditorTextArea.setFocused(false);
        }
        var interaction = getGuideEditorPreviewInteractionState(mouseX, mouseY);
        if (interaction == null || interaction.document == null || interaction.hit == null) {
            return true;
        }
        if (button == 0) {
            var sceneButtonHit = interaction.sceneButtonHit;
            if (sceneButtonHit != null) {
                sceneButtonHit.scene.activateSceneButton(sceneButtonHit.role);
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                return true;
            }
        }
        boolean handled = activateDocumentInteraction(interaction, button);
        if (handled) {
            if (!consumeCustomClickSound(interaction.hit)) {
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("guidenh:guide_click"), 1.0F));
            }
        }
        return true;
    }

    private boolean isInsideGuideEditorToolbar(int mouseX, int mouseY) {
        if (!isGuideEditorActive()) {
            return false;
        }
        if (mouseX < panelX || mouseX >= panelX + panelW) {
            return false;
        }
        int topToolbarBottom = panelY + TOOLBAR_H + 1;
        int editorToolbarBottom = guideEditorActionToolbarBottom > 0 ? guideEditorActionToolbarBottom
            : topToolbarBottom + GUIDE_EDITOR_TOOLBAR_H + 2;
        return mouseY >= panelY && mouseY <= editorToolbarBottom;
    }

    private boolean handleGuideEditorMouseDragged(int mouseX, int mouseY, int button) {
        if (!isGuideEditorActive()) {
            return false;
        }
        if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
            if (guideEditorContextMenu.mouseDragged(mouseX, mouseY, button, this.width, this.height, fontRendererObj)) {
                return true;
            }
            return true;
        }
        if (guideEditorDraggingDivider) {
            updateGuideEditorDividerFromMouse(mouseX);
            return true;
        }
        if (activeDocumentDragTarget != null) {
            int[] docPoint = screenToActiveDocumentPoint(mouseX, mouseY);
            activeDocumentDragTarget.dragTo(docPoint[0], docPoint[1]);
            return true;
        }
        if (activeScene != null) {
            activeScene.drag(mouseX, mouseY);
            return true;
        }
        if (guideEditorDraggingPreviewScrollbar) {
            updateGuideEditorPreviewScrollFromMouse(mouseY);
            syncGuideEditorEditorScrollFromPreview();
            return true;
        }
        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.PREVIEW_ONLY && guideEditorTextArea != null
            && guideEditorTextArea.mouseDragged(mouseX, mouseY, button)) {
            updateGuideEditorTextFromArea();
            syncGuideEditorPreviewScrollFromEditor();
            return true;
        }
        return false;
    }

    private boolean handleGuideEditorMouseReleased(int mouseX, int mouseY, int state) {
        if (!isGuideEditorActive()) {
            return false;
        }
        if (GuideScreenNeiBridge.isDraggingItem()) {
            return false;
        }
        if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
            guideEditorContextMenu.mouseReleased(state);
            return true;
        }
        if (guideEditorDraggingDivider && state != -1) {
            guideEditorDraggingDivider = false;
            GuideScreenEditorState.setDividerPercent(guideEditorDividerPercent);
            return true;
        }
        if (guideEditorDraggingPreviewScrollbar && state != -1) {
            guideEditorDraggingPreviewScrollbar = false;
            return true;
        }
        if (activeDocumentDragTarget != null && state != -1) {
            activeDocumentDragTarget.endDrag();
            activeDocumentDragTarget = null;
            return true;
        }
        if (activeScene != null && state != -1) {
            activeScene.endDrag();
            activeScene = null;
            return true;
        }
        if (guideEditorTextArea != null) {
            guideEditorTextArea.mouseReleased(state);
        }
        if (state == 0) {
            guideEditorTextSelectionDrag = false;
        }
        return false;
    }

    public boolean handleGuideEditorWheel(int mouseX, int mouseY, int dwheel) {
        if (!isGuideEditorActive()) {
            return false;
        }
        if (autocompleteController.handleWheel(mouseX, mouseY, dwheel)) {
            return true;
        }
        if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
            guideEditorContextMenu.scrollWheel(mouseX, mouseY, dwheel, this.width, this.height, fontRendererObj);
            return true;
        }
        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.PREVIEW_ONLY && guideEditorTextArea != null
            && guideEditorTextArea.contains(mouseX, mouseY)) {
            guideEditorTextArea.scrollWheel(dwheel);
            autocompleteController.close();
            updateGuideEditorTextFromArea();
            syncGuideEditorPreviewScrollFromEditor();
            return true;
        }
        if (isInsideGuideEditorPreview(mouseX, mouseY)) {
            if (handleGuideEditorPreviewSceneWheel(mouseX, mouseY, dwheel)) {
                return true;
            }
            scrollGuideEditorPreview(dwheel);
            syncGuideEditorEditorScrollFromPreview();
            return true;
        }
        return false;
    }

    public boolean handleGuideEditorPreviewSceneWheel(int mouseX, int mouseY, int dwheel) {
        DocumentInteractionState interaction = getGuideEditorPreviewInteractionState(mouseX, mouseY);
        LytGuidebookScene scene = interaction != null ? interaction.scene : null;
        if (scene == null || !scene.isInteractive()
            || !(scene.containsBottomControlSlider(mouseX, mouseY) || ModConfig.ui.sceneWheelZoom)) {
            return false;
        }
        scene.scroll(mouseX, mouseY, dwheel);
        return true;
    }

    public void updateGuideEditorDividerFromMouse(int mouseX) {
        if (guideEditorLayoutMode != GuideScreenEditorLayoutMode.SPLIT) {
            return;
        }
        int editorWidth = Math.max(1, contentW);
        int dividerX = mouseX - contentX - guideEditorDividerGrabOffset;
        int minLeft = GUIDE_EDITOR_MIN_SPLIT_PANE_W;
        int maxLeft = Math.max(minLeft, editorWidth - GUIDE_EDITOR_MIN_SPLIT_PANE_W - 1);
        int leftWidth = Math.clamp(dividerX, minLeft, maxLeft);
        guideEditorDividerPercent = Math.round(leftWidth * 100.0f / editorWidth);
    }

    private void scrollGuideEditorPreview(int dwheel) {
        if (guideEditorPreviewPage == null || guideEditorPreviewPage.document() == null) {
            return;
        }
        int pageHeight = guideEditorPreviewPage.document()
            .getContentHeight();
        int viewportHeight = Math.max(1, getGuideEditorPreviewPaneHeight());
        int maxScroll = Math.max(0, pageHeight - viewportHeight);
        int step = GuiScreen.isShiftKeyDown() ? 60 : 20;
        guideEditorPreviewScrollY -= Integer.signum(dwheel) * step;
        if (guideEditorPreviewScrollY < 0) {
            guideEditorPreviewScrollY = 0;
        }
        if (guideEditorPreviewScrollY > maxScroll) {
            guideEditorPreviewScrollY = maxScroll;
        }
    }

    @Nullable
    private DocumentInteractionState getGuideEditorPreviewInteractionState(int mouseX, int mouseY) {
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.EDITOR_ONLY || guideEditorPreviewPage == null
            || guideEditorPreviewPage.document() == null
            || !isInsideGuideEditorPreview(mouseX, mouseY)) {
            cachedGuideEditorPreviewInteractionState = null;
            return null;
        }
        LytDocument previewDocument = guideEditorPreviewPage.document();
        if (!previewDocument.hasLayout()) {
            cachedGuideEditorPreviewInteractionState = null;
            return null;
        }
        int previewX = getGuideEditorPreviewX();
        int previewY = getGuideEditorContentTop();
        int previewW = getGuideEditorPreviewPaneWidth();
        int previewH = getGuideEditorPreviewPaneHeight();
        DocumentInteractionState interaction = cachedGuideEditorPreviewInteractionState;
        if (interaction != null && interaction.matches(
            previewDocument,
            mouseX,
            mouseY,
            previewX,
            previewY,
            previewW,
            previewH,
            guideEditorPreviewScrollY)) {
            return interaction;
        }

        int docX = mouseX - previewX;
        int docY = mouseY - previewY + guideEditorPreviewScrollY;
        var hit = previewDocument.pick(docX, docY);
        var scene = hit != null ? findSceneAncestor(hit.node()) : null;
        SceneButtonHit sceneButtonHit = null;
        if (scene != null) {
            var role = scene.sceneButtonAt(mouseX, mouseY);
            if (role != null) {
                sceneButtonHit = new SceneButtonHit(scene, role);
            }
        } else {
            sceneButtonHit = findSceneButtonHit(previewDocument, mouseX, mouseY);
            if (sceneButtonHit != null) {
                scene = sceneButtonHit.scene;
            }
        }
        if (scene != null && !scene.containsSceneInteractiveTarget(mouseX, mouseY)) {
            scene = null;
        }
        interaction = new DocumentInteractionState(
            previewDocument,
            mouseX,
            mouseY,
            previewX,
            previewY,
            previewW,
            previewH,
            guideEditorPreviewScrollY,
            previewX,
            previewY,
            previewW,
            previewH,
            docX,
            docY,
            hit,
            scene,
            sceneButtonHit);
        cachedGuideEditorPreviewInteractionState = interaction;
        return interaction;
    }

    private void syncGuideEditorPreviewScrollFromEditor() {
        if (guideEditorTextArea == null || guideEditorPreviewPage == null
            || guideEditorPreviewPage.document() == null
            || guideEditorPreviewDirty) {
            return;
        }
        guideEditorPreviewScrollY = guideEditorScrollMap().toPreview(guideEditorTextArea.getVerticalScrollPixels());
    }

    private void syncGuideEditorEditorScrollFromPreview() {
        if (guideEditorTextArea == null || guideEditorPreviewPage == null
            || guideEditorPreviewPage.document() == null
            || guideEditorPreviewDirty) {
            return;
        }
        if (guideEditorPreviewPage.document()
            .getContentHeight() <= getGuideEditorPreviewPaneHeight()) return;
        guideEditorTextArea.setVerticalScrollPixels(guideEditorScrollMap().toEditor(guideEditorPreviewScrollY));
    }

    private GuideEditorScrollMap guideEditorScrollMap() {
        var document = guideEditorPreviewPage.document();
        int viewportHeight = Math.max(1, getGuideEditorPreviewPaneHeight());
        if (guideEditorScrollMap == null
            || !guideEditorScrollMap.matches(document, guideEditorTextArea, viewportHeight)) {
            guideEditorScrollMap = GuideEditorScrollMap.create(document, guideEditorTextArea, viewportHeight);
        }
        return guideEditorScrollMap;
    }

    private boolean isInsideGuideEditorPreviewScrollbar(int mouseX, int mouseY) {
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.EDITOR_ONLY || guideEditorPreviewPage == null
            || guideEditorPreviewPage.document() == null) {
            return false;
        }
        int previewX = getGuideEditorPreviewX();
        int previewY = getGuideEditorContentTop();
        int previewW = getGuideEditorPreviewPaneWidth();
        int previewH = getGuideEditorPreviewPaneHeight();
        if (previewW <= 0 || previewH <= 0) {
            return false;
        }
        int contentH = guideEditorPreviewPage.document()
            .getContentHeight();
        if (contentH <= previewH) {
            return false;
        }
        int barX = previewX + previewW - SCROLLBAR_W;
        return mouseX >= barX && mouseX < barX + SCROLLBAR_W && mouseY >= previewY && mouseY < previewY + previewH;
    }

    private void updateGuideEditorPreviewScrollFromMouse(int mouseY) {
        if (guideEditorPreviewPage == null || guideEditorPreviewPage.document() == null) {
            return;
        }
        int pageHeight = guideEditorPreviewPage.document()
            .getContentHeight();
        int viewportHeight = Math.max(1, getGuideEditorPreviewPaneHeight());
        int maxScroll = Math.max(0, pageHeight - viewportHeight);
        if (maxScroll <= 0) {
            guideEditorPreviewScrollY = 0;
            return;
        }
        int barY = getGuideEditorContentTop();
        int barH = viewportHeight;
        int thumbH = Math.max(16, (int) ((long) barH * barH / Math.max(1, pageHeight)));
        int track = Math.max(1, barH - thumbH);
        int targetThumbY = mouseY - guideEditorPreviewScrollbarGrabOffset;
        int rel = targetThumbY - barY;
        if (rel < 0) {
            rel = 0;
        }
        if (rel > track) {
            rel = track;
        }
        guideEditorPreviewScrollY = (int) ((long) rel * maxScroll / track);
    }

    private boolean isInsideGuideEditorContent(int mouseX, int mouseY) {
        return mouseX >= contentX && mouseX < contentX + contentW
            && mouseY >= getGuideEditorContentTop()
            && mouseY < getGuideEditorContentBottom();
    }

    private boolean isInsideGuideEditorPreview(int mouseX, int mouseY) {
        if (guideEditorLayoutMode == GuideScreenEditorLayoutMode.EDITOR_ONLY) {
            return false;
        }
        int previewX = getGuideEditorPreviewX();
        int previewY = getGuideEditorContentTop();
        int previewW = getGuideEditorPreviewPaneWidth();
        int previewH = getGuideEditorPreviewPaneHeight();
        return mouseX >= previewX && mouseX < previewX + previewW && mouseY >= previewY && mouseY < previewY + previewH;
    }

    private int getGuideEditorContentTop() {
        return guideEditorEditorTop > 0 ? guideEditorEditorTop : panelY + TOOLBAR_H + 1 + GUIDE_EDITOR_TOOLBAR_H + 2;
    }

    private int getGuideEditorContentBottom() {
        return panelY + panelH - PANEL_PADDING;
    }

    private int getGuideEditorPreviewX() {
        int editorAreaWidth = Math.max(20, contentW);
        int leftPaneWidth = resolveGuideEditorLeftPaneWidth(editorAreaWidth);
        return contentX + leftPaneWidth + (guideEditorLayoutMode == GuideScreenEditorLayoutMode.SPLIT ? 1 : 0);
    }

    private int getGuideEditorPreviewPaneWidth() {
        int editorAreaWidth = Math.max(20, contentW);
        int leftPaneWidth = resolveGuideEditorLeftPaneWidth(editorAreaWidth);
        return Math.max(
            0,
            editorAreaWidth - leftPaneWidth - (guideEditorLayoutMode == GuideScreenEditorLayoutMode.SPLIT ? 1 : 0));
    }

    private int getGuideEditorPreviewPaneHeight() {
        return Math.max(20, getGuideEditorContentBottom() - getGuideEditorContentTop());
    }

    private int getGuideEditorDividerX() {
        int editorAreaWidth = Math.max(20, contentW);
        int leftPaneWidth = resolveGuideEditorLeftPaneWidth(editorAreaWidth);
        return contentX + leftPaneWidth;
    }

    @Override
    public boolean isEditorActive() {
        return isGuideEditorActive() && guideEditorLayoutMode != GuideScreenEditorLayoutMode.PREVIEW_ONLY
            && guideEditorTextArea != null;
    }

    @Override
    public boolean isFullWidth() {
        return fullWidth;
    }

    @Override
    public GuiContainer container() {
        return this;
    }

    @Override
    public int containerLeft() {
        return guiLeft;
    }

    @Override
    public int containerTop() {
        return guiTop;
    }

    @Override
    public int neiLayoutWidth() {
        int reservedSideWidth = GuideScreenNeiBridge.reservedSidePixels(this);
        if (reservedSideWidth <= 0) {
            return panelW;
        }
        int actualSideWidth = Math.clamp(this.width - panelX - panelW, 0, panelX);
        if (actualSideWidth >= reservedSideWidth) {
            return panelW;
        }
        return Math.max(NON_FULL_WIDTH_MIN_SIZE, this.width - reservedSideWidth * 2);
    }

    @Override
    public int neiLayoutLeft() {
        int layoutWidth = neiLayoutActive ? activeNeiLayoutWidth : neiLayoutWidth();
        return Math.max(0, (this.width - layoutWidth) / 2);
    }

    @Override
    public int neiLayoutVersion() {
        return neiLayoutVersion;
    }

    @Override
    public void beginNeiLayout() {
        if (neiLayoutActive) {
            neiLayoutDepth++;
            return;
        }
        previousNeiLayoutXSize = this.xSize;
        previousNeiLayoutGuiLeft = this.guiLeft;
        activeNeiLayoutWidth = neiLayoutWidth();
        neiLayoutDepth = 1;
        neiLayoutActive = true;
        this.xSize = activeNeiLayoutWidth;
        this.guiLeft = neiLayoutLeft();
    }

    @Override
    public void endNeiLayout() {
        if (!neiLayoutActive) {
            return;
        }
        neiLayoutDepth--;
        if (neiLayoutDepth > 0) {
            return;
        }
        this.xSize = previousNeiLayoutXSize;
        this.guiLeft = previousNeiLayoutGuiLeft;
        activeNeiLayoutWidth = 0;
        neiLayoutDepth = 0;
        neiLayoutActive = false;
    }

    @Override
    public @Nullable SceneEditorMultilineTextArea textArea() {
        return guideEditorTextArea;
    }

    @Override
    public boolean canDropIntoEditor(int mouseX, int mouseY) {
        return isEditorActive() && guideEditorTextArea != null && guideEditorTextArea.contains(mouseX, mouseY);
    }

    @Override
    public boolean canInsertRichTagAtMouse(int mouseX, int mouseY) {
        return canDropIntoEditor(mouseX, mouseY) && guideEditorTextArea.isRichTagInsertionSafeAtMouse(mouseX, mouseY);
    }

    @Override
    public void insertAtMouse(String text, int mouseX, int mouseY) {
        if (!canDropIntoEditor(mouseX, mouseY)) {
            return;
        }
        runGuideEditorTextMutation(() -> {
            guideEditorTextArea.setFocused(true);
            guideEditorTextArea.insertAtMouse(text, mouseX, mouseY);
        });
        syncGuideEditorPreviewScrollFromEditor();
    }

    @Override
    public void insertAtSelection(String text) {
        if (!isEditorActive() || guideEditorTextArea == null) {
            return;
        }
        runGuideEditorTextMutation(() -> {
            guideEditorTextArea.setFocused(true);
            guideEditorTextArea.insertAtSelection(text);
        });
        syncGuideEditorPreviewScrollFromEditor();
    }

    @Override
    public void returnToEditorScreen() {
        mc.displayGuiScreen(this);
    }

    @Override
    public void prepareForTemporaryScreenChange() {
        temporaryScreenChangeExpected = true;
    }

    @Override
    public void cancelTemporaryScreenChange() {
        temporaryScreenChangeExpected = false;
    }

    private String buildBottomBarText(@Nullable FrontmatterPageMeta meta) {
        return GuidePageMetadataFormatter.format(
            mc.fontRenderer,
            (int) (this.width * 0.8),
            currentPage.sourcePack(),
            currentPage.sourceResourcePack(),
            meta);
    }

    private void drawPageTitle() {
        if (currentAnchor == null && !isExactHomeRoute() || isSearchPage()) return;
        if (pageTitle.isEmpty()) return;

        int reservedRight = (16 + TOOLBAR_GAP) * 5 + PANEL_PADDING + 4;
        int availableW = Math.max(20, panelW - PANEL_PADDING - reservedRight);
        int titleX = panelX + PANEL_PADDING;

        // Single-pass layout: position is applied via GL translate, not layout coordinates.
        // Re-layout only when available width changes; avoids LayoutContext allocation each frame.
        if (availableW != cachedTitleLayoutWidth) {
            var layoutCtx = new LayoutContext(layoutFontMetrics);
            pageTitle.layout(layoutCtx, 0, 0, availableW);
            cachedTitleLayoutWidth = availableW;
        }
        int titleH = pageTitle.getBounds()
            .height();
        int titleY = Math.max(0, (TOOLBAR_H - titleH) / 2) + panelY + 2;
        if (screenDebugComponents.isEnabled()) {
            LytRect clip = new LytRect(panelX, panelY, availableW + PANEL_PADDING, TOOLBAR_H);
            var title = screenDebugComponents.addClipped(
                "PageTitle",
                pageTitle.getBounds()
                    .move(titleX, titleY),
                clip,
                pageTitle.getTextContent(),
                ScreenDebugComponents.CHROME_LAYER,
                screenDebugComponents.getRoot());
            for (var entry : pageTitle.getAllFlowContent()) {
                screenDebugComponents.addClipped(
                    "Title:" + entry.content()
                        .getClass()
                        .getSimpleName(),
                    entry.bounds()
                        .move(titleX, titleY),
                    clip,
                    null,
                    ScreenDebugComponents.CHROME_LAYER,
                    title);
            }
        }

        var ctx = reusableContentTooltipCtx;
        cachedTitleViewport = cachedRect(cachedTitleViewport, 0, 0, availableW, Math.max(titleH, TOOLBAR_H));
        ctx.setViewport(cachedTitleViewport);
        ctx.setScreenHeight(this.height);
        ctx.setDocumentOrigin(titleX, titleY);
        ctx.setScrollOffsetY(0);
        GL11.glPushMatrix();
        GL11.glTranslatef(titleX, titleY, 0f);
        try {
            pageTitle.render(ctx);
        } finally {
            GL11.glPopMatrix();
            ctx.restoreExternalRenderState();
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            ColorUtils.applyGlColor(ColorUtils.WHITE.getColor());
        }
    }

    private void drawButtonTooltip(int mouseX, int mouseY) {
        if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
            String menuTooltip = guideEditorContextMenu.getHoveredTooltip();
            if (menuTooltip != null) {
                drawTooltipText(menuTooltip, mouseX, mouseY);
            }
            return;
        }
        if (homePageContextMenu != null && homePageContextMenu.isOpen()) {
            String menuTooltip = homePageContextMenu.getHoveredTooltip();
            if (menuTooltip != null) {
                drawTooltipText(menuTooltip, mouseX, mouseY);
            }
            return;
        }
        if (navBarContextMenu != null && navBarContextMenu.isOpen()) {
            String menuTooltip = navBarContextMenu.getHoveredTooltip();
            if (menuTooltip != null) {
                drawTooltipText(menuTooltip, mouseX, mouseY);
            }
            return;
        }
        if (navBar.isOpen() && navBar.contains(mouseX, mouseY)) {
            String navTooltip = navBar.getTooltip(mouseX, mouseY, isNavigationNewPageButtonVisible());
            if (navTooltip != null) {
                drawTooltipText(navTooltip, mouseX, mouseY);
            }
            return;
        }
        for (var b : this.buttonList) {
            if (b instanceof GuideIconButton icon && icon.visible
                && mouseX >= icon.xPosition
                && mouseY >= icon.yPosition
                && mouseX < icon.xPosition + icon.width
                && mouseY < icon.yPosition + icon.height) {
                drawTooltipText(icon.getTooltip(), mouseX, mouseY);
                return;
            }
        }
        var interaction = getActiveInteractionState(mouseX, mouseY);
        var sceneButtonHit = interaction != null ? interaction.sceneButtonHit : null;
        if (sceneButtonHit != null) {
            drawTooltipText(sceneButtonHit.role.tooltip(), mouseX, mouseY, interaction);
            return;
        }
        if (interaction != null) {
            drawDocumentHoverTooltip(interaction, mouseX, mouseY);
        }
    }

    private void drawDocumentHoverTooltip(DocumentInteractionState interaction, int mouseX, int mouseY) {
        var hit = interaction.hit;
        if (hit == null) return;

        var scene = interaction.scene;
        if (scene != null) {
            GuideTooltip blockStatsTooltip = scene.createBlockStatsTooltip(mouseX, mouseY);
            if (blockStatsTooltip != null) {
                renderGuideTooltip(blockStatsTooltip, mouseX, mouseY, interaction);
                return;
            }
            // Hovered annotations suppress underlying block tooltips even when the annotation has no tooltip content.
            boolean anyAnnotationHovered = false;
            for (var a : scene.getAnnotations()) {
                if (a.isHovered()) {
                    anyAnnotationHovered = true;
                    if (a.getTooltip() != null) {
                        renderGuideTooltip(a.getTooltip(), mouseX, mouseY, interaction);
                        return;
                    }
                }
            }
            if (anyAnnotationHovered) {
                return;
            }
            var hoveredHatch = scene.getHoveredStructureLibHatch();
            if (hoveredHatch != null) {
                GuideTooltip tooltip = resolveSceneBlockTooltip(
                    scene,
                    hoveredHatch[0],
                    hoveredHatch[1],
                    hoveredHatch[2]);
                if (tooltip != null) {
                    renderGuideTooltip(tooltip, mouseX, mouseY, interaction);
                    if (ModConfig.debug.enableDebugMode) {
                        drawDebugBlockCoordTooltip(hoveredHatch, mouseX, mouseY, interaction);
                    }
                    return;
                }
            }
            var hb = scene.getHoveredBlock();
            var hoveredEntity = scene.getHoveredEntity();
            if (hoveredEntity != null) {
                String name = GuideEntityDisplayResolver.resolveDisplayName(hoveredEntity);
                if (name != null) {
                    drawTooltipText(name, mouseX, mouseY, interaction);
                    return;
                }
            }
            if (hb != null) {
                GuideTooltip tooltip = resolveSceneBlockTooltip(scene, hb[0], hb[1], hb[2]);
                if (tooltip != null) {
                    renderGuideTooltip(tooltip, mouseX, mouseY, interaction);
                    if (ModConfig.debug.enableDebugMode) {
                        drawDebugBlockCoordTooltip(hb, mouseX, mouseY, interaction);
                    }
                    return;
                }
                if (ModConfig.debug.enableDebugMode) {
                    drawDebugBlockCoordTooltip(hb, mouseX, mouseY, interaction);
                }
            }
        }

        for (var fc : interactiveFlowTargets(hit)) {
            var tip = tryGetTooltip(fc, interaction.docX, interaction.docY);
            if (tip.isPresent()) {
                renderGuideTooltip(tip.get(), mouseX, mouseY, interaction);
                return;
            }
        }
        if (hit.node() != null) {
            for (LytNode current = hit.node(); current != null; current = current.getParent()) {
                var tip = tryGetTooltip(current, interaction.docX, interaction.docY);
                if (tip.isPresent()) {
                    renderGuideTooltip(tip.get(), mouseX, mouseY, interaction);
                    return;
                }
            }
        }
    }

    public static Optional<GuideTooltip> tryGetTooltip(Object obj, int x, int y) {
        try {
            if (obj instanceof InteractiveElement ie) {
                var t = ie.getTooltip(x, y);
                if (t.isPresent()) return t;
            }
            if (obj instanceof LytSlot slot) {
                return slot.getTooltip(x, y);
            }
        } catch (Throwable ignored) {}
        return Optional.empty();
    }

    private void renderGuideTooltip(GuideTooltip tooltip, int mouseX, int mouseY,
        @Nullable DocumentInteractionState interaction) {
        if (tooltip instanceof ItemTooltip it) {
            hoveredItemStack = it.getStack();
            renderItemTooltip(it, mouseX, mouseY, interaction);
            return;
        }
        if (tooltip instanceof TextTooltip tt) {
            drawTooltipText(tt.getText(), mouseX, mouseY, interaction);
            return;
        }
        if (tooltip instanceof ContentTooltip ct) {
            drawContentTooltip(ct, mouseX, mouseY, interaction);
        }
    }

    public @Nullable ItemStack getHoveredNeiQueryStack() {
        return getHoveredNeiQueryStack(lastMouseX, lastMouseY);
    }

    public @Nullable ItemStack getHoveredNeiQueryStack(int mouseX, int mouseY) {
        DocumentInteractionState interaction = getActiveInteractionState(mouseX, mouseY);
        if (interaction == null || interaction.hit == null) {
            return null;
        }
        return resolveGuideItemStack(interaction);
    }

    @Override
    public boolean onHotkeyPressed() {
        var interaction = getActiveInteractionState(lastMouseX, lastMouseY);
        if (interaction == null || interaction.hit == null) return false;
        for (var target : flowTargets(interaction.hit)) {
            var box = LytFlowInlineBlock.unwrapPlaceholder(target, LytNeiRecipeBox.class);
            if (box != null) return box.handleHotkeyAt(interaction.docX, interaction.docY);
        }
        for (var node = interaction.hit.node(); node != null; node = node.getParent()) {
            if (node instanceof LytNeiRecipeBox box) return box.handleHotkeyAt(interaction.docX, interaction.docY);
        }
        return false;
    }

    public void updateGuideHotkeyHover() {
        OpenGuideHotkey.updateBindingHover(null);
        if (isFocusedTextInputReadyForCommittedCharacter()) {
            OpenGuideHotkey.resetResourceHover();
            return;
        }
        DocumentInteractionState interaction = getActiveInteractionState(lastMouseX, lastMouseY);
        if (interaction == null || interaction.hit == null) {
            OpenGuideHotkey.resetResourceHover();
            return;
        }
        for (var target : flowTargets(interaction.hit)) {
            if (target instanceof LytBindingLink binding) {
                OpenGuideHotkey.resetResourceHover();
                OpenGuideHotkey.updateBindingHover(
                    binding.getBindingSpec()
                        .key());
                return;
            }
            if (target instanceof LytFlowInlineBlock wrapper && wrapper.getBlock() instanceof LytBindingIcon binding) {
                OpenGuideHotkey.resetResourceHover();
                OpenGuideHotkey.updateBindingHover(
                    binding.getBindingSpec()
                        .key());
                return;
            }
            FluidContent content = fluidContent(target);
            FluidStackSpec fluid = content == null ? null : content.getFluidSpecAt(interaction.docX, interaction.docY);
            if (fluid != null) {
                OpenGuideHotkey.updateResource(null, fluid, target);
                return;
            }
        }
        for (LytNode node = interaction.hit.node(); node != null; node = node.getParent()) {
            if (node instanceof LytBindingIcon binding) {
                OpenGuideHotkey.resetResourceHover();
                OpenGuideHotkey.updateBindingHover(
                    binding.getBindingSpec()
                        .key());
                return;
            }
            FluidContent content = fluidContent(node);
            FluidStackSpec fluid = content == null ? null : content.getFluidSpecAt(interaction.docX, interaction.docY);
            if (fluid != null) {
                OpenGuideHotkey.updateResource(null, fluid, node);
                return;
            }
        }
        OpenGuideHotkey.updateResource(resolveGuideItemStack(interaction), null, interaction.hit.node());
    }

    private static @Nullable FluidContent fluidContent(Object target) {
        if (target instanceof FluidContent content) return content;
        if (target instanceof LytFlowInlineBlock inline && inline.getBlock() instanceof FluidContent content)
            return content;
        return null;
    }

    private @Nullable ItemStack resolveGuideItemStack(DocumentInteractionState interaction) {
        for (var flowContent : flowTargets(interaction.hit)) {
            ItemStack stack = resolveGuideItemStack(flowContent, interaction.docX, interaction.docY);
            if (stack != null) {
                return stack;
            }
        }
        for (LytNode current = interaction.hit.node(); current != null; current = current.getParent()) {
            ItemStack stack = resolveGuideItemStack(current, interaction.docX, interaction.docY);
            if (stack != null) {
                return stack;
            }
        }
        return null;
    }

    private @Nullable ItemStack resolveGuideItemStack(Object target, int docX, int docY) {
        if (target instanceof LytItemImage itemImage) {
            return itemImage.getStack();
        }
        var recipe = LytFlowInlineBlock.unwrapPlaceholder(target, LytNeiRecipeBox.class);
        if (recipe != null) return recipe.getQueryStackAt(docX, docY);
        Optional<GuideTooltip> tooltip = tryGetTooltip(target, docX, docY);
        if (tooltip.isPresent() && tooltip.get() instanceof ItemTooltip itemTooltip) {
            return itemTooltip.getStack();
        }
        return null;
    }

    private void renderItemTooltip(ItemTooltip tooltip, int mouseX, int mouseY,
        @Nullable DocumentInteractionState interaction) {
        ItemStack stack = tooltip.getStack();
        if (stack == null) {
            return;
        }

        if (tooltip instanceof NeiItemTooltip neiTooltip && neiTooltip.getPermutations()
            .size() > 1) {
            renderNeiItemTooltip(neiTooltip, mouseX, mouseY, interaction);
            return;
        }

        List<String> lines = GuideItemTooltipLines.build(tooltip, mc);
        FontRenderer font = GuideItemTooltipRenderSupport.resolveFont(stack, mc.fontRenderer);
        drawHoveringTextAtAdjustedPosition(lines, mouseX, mouseY, font, resolveTooltipBounds(interaction));
    }

    private void renderNeiItemTooltip(NeiItemTooltip tooltip, int mouseX, int mouseY,
        @Nullable DocumentInteractionState interaction) {
        ItemStack stack = tooltip.getStack();
        FontRenderer font = GuideItemTooltipRenderSupport.resolveFont(stack, mc.fontRenderer);
        LytRect bounds = resolveTooltipBounds(interaction);
        List<String> lines = new ArrayList<>(wrapTooltipLines(GuideItemTooltipLines.build(tooltip, mc), font, bounds));
        List<ItemStack> permutations = tooltip.getPermutations();
        int maxColumns = Math.min(11, Math.max(1, (bounds.width() - 8) / 18));
        int maxRows = 4;
        int visibleCount = Math.min(permutations.size(), maxColumns * maxRows);
        int columns = Math.min(maxColumns, visibleCount);
        int rows = Math.max(1, (visibleCount + columns - 1) / columns);
        String spacer = tooltipSpacer(font, columns * 18);
        int labelLine = Math.max(0, lines.size() - 1);
        for (int row = 0; row < rows; row++) {
            lines.add(spacer);
            lines.add(spacer);
        }

        TooltipLayout layout = computeHoveringTextLayout(lines, mouseX, mouseY, font, bounds);
        drawHoveringText(lines, layout.mouseAnchorX(), layout.mouseAnchorY(), font);

        int firstItemY = layout.top() + (labelLine + 1) * 10 + 2;
        if (screenDebugComponents.isEnabled()) {
            var tooltipEntry = collectTooltipDebugComponents(lines, font, layout);
            for (int index = 0; index < visibleCount; index++) {
                if (permutations.get(index) != null) {
                    screenDebugComponents.add(
                        "TooltipItemPermutation",
                        new LytRect(
                            layout.textX() + (index % columns) * 18 + 1,
                            firstItemY + (index / columns) * 20 + 1,
                            16,
                            16),
                        "Index: " + index,
                        ScreenDebugComponents.TOOLTIP_LAYER,
                        tooltipEntry);
                }
            }
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        this.zLevel = 300.0F;
        itemRender.zLevel = 300.0F;
        try {
            int activeIndex = tooltip.getActivePermutationIndex();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            for (int index = 0; index < visibleCount; index++) {
                if (index == activeIndex) {
                    int x = layout.textX() + (index % columns) * 18;
                    int y = firstItemY + (index / columns) * 20;
                    drawRect(x, y, x + 18, y + 18, 0x66555555);
                }
            }
            GL11.glColor4f(1F, 1F, 1F, 1F);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            RenderHelper.enableGUIStandardItemLighting();
            this.zLevel = 400.0F;
            itemRender.zLevel = 400.0F;
            for (int index = 0; index < visibleCount; index++) {
                ItemStack candidate = permutations.get(index);
                if (candidate == null) continue;
                int x = layout.textX() + (index % columns) * 18 + 1;
                int y = firstItemY + (index / columns) * 20 + 1;
                itemRender.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), candidate, x, y);
            }
            if (visibleCount < permutations.size()) {
                String hidden = "+" + (permutations.size() - visibleCount);
                int x = layout.textX() + columns * 18 - font.getStringWidth(hidden) - 2;
                int y = firstItemY + (rows - 1) * 20 + 3;
                font.drawStringWithShadow(EnumChatFormatting.GRAY + hidden, x, y, 0xFFFFFF);
            }
        } finally {
            itemRender.zLevel = 0.0F;
            this.zLevel = 0.0F;
            RenderHelper.disableStandardItemLighting();
            GL11.glPopAttrib();
        }

        for (int index = 0; index < visibleCount; index++) {
            int x = layout.textX() + (index % columns) * 18 + 1;
            int y = firstItemY + (index / columns) * 20 + 1;
            if (isOver(x, y, 16, 16, mouseX, mouseY)) {
                List<String> candidateLines = GuideItemTooltipLines.build(
                    new NeiItemTooltip(permutations.get(index), tooltip.getHandler(), tooltip.getRecipeIndex()),
                    mc);
                drawHoveringTextAtAdjustedPosition(candidateLines, mouseX, mouseY, font, bounds);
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

    private static boolean isOver(int x, int y, int width, int height, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Nullable
    private GuideTooltip resolveSceneBlockTooltip(LytGuidebookScene scene, int x, int y, int z) {
        String name = blockDisplayName(scene, x, y, z);
        if (name == null) {
            return null;
        }

        boolean shiftDown = isShiftDown();
        GuideTooltip structureLibTooltip = null;
        if (shiftDown) {
            structureLibTooltip = scene.createStructureLibTooltipForHoveredBlock(name, true);
            if (structureLibTooltip != null) {
                return structureLibTooltip;
            }
        }

        ItemStack stack = blockDisplayStack(scene, x, y, z);
        if (stack != null && stack.stackSize > 0) {
            return new ItemTooltip(stack);
        }

        // Most blocks use their item tooltip. Build the rich StructureLib tree only when it is displayed.
        if (!shiftDown) {
            structureLibTooltip = scene.createStructureLibTooltipForHoveredBlock(name, false);
        }
        return structureLibTooltip != null ? structureLibTooltip : new TextTooltip(name);
    }

    private void drawContentTooltip(ContentTooltip ct, int mouseX, int mouseY,
        @Nullable DocumentInteractionState interaction) {
        int pad = 4;
        LytRect bounds = resolveTooltipBounds(interaction);
        int maxW = Math.max(80, (bounds.width() * 4) / 5);
        var box = ct.layout(maxW);
        LytRect contentBounds = ct.getContentBounds();
        int w = box.width();
        int h = box.height();
        int x = mouseX + 12;
        int y = mouseY - 12;
        if (x + w + pad > bounds.right()) x = mouseX - w - 12;
        if (x - pad < bounds.x()) x = bounds.x() + pad;
        if (y + h + pad > bounds.bottom()) y = bounds.bottom() - h - pad;
        if (y - pad < bounds.y()) y = bounds.y() + pad;

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        this.zLevel = 300.0F;
        itemRender.zLevel = 300.0F;
        int ctBgColor = ColorUtils.ARGB_F0100010.getColor();
        int ctBorderTop = ColorUtils.ARGB_505000FF.getColor();
        int ctBorderBottom = ColorUtils.ARGB_5028007F.getColor();
        drawGradientRect(x - pad, y - pad, x + w + pad, y + h + pad, ctBgColor, ctBgColor);
        drawGradientRect(x - pad, y - pad - 1, x + w + pad, y - pad, ctBgColor, ctBgColor);
        drawGradientRect(x - pad, y + h + pad, x + w + pad, y + h + pad + 1, ctBgColor, ctBgColor);
        drawGradientRect(x - pad - 1, y - pad, x - pad, y + h + pad, ctBgColor, ctBgColor);
        drawGradientRect(x + w + pad, y - pad, x + w + pad + 1, y + h + pad, ctBgColor, ctBgColor);
        drawGradientRect(x - pad, y - pad, x + w + pad, y - pad + 1, ctBorderTop, ctBorderTop);
        drawGradientRect(x - pad, y + h + pad - 1, x + w + pad, y + h + pad, ctBorderBottom, ctBorderBottom);
        drawGradientRect(x - pad, y - pad + 1, x - pad + 1, y + h + pad - 1, ctBorderTop, ctBorderBottom);
        drawGradientRect(x + w + pad - 1, y - pad + 1, x + w + pad, y + h + pad - 1, ctBorderTop, ctBorderBottom);
        if (screenDebugComponents.isEnabled()) {
            screenDebugComponents.add(
                "ContentTooltip",
                new LytRect(x - pad - 1, y - pad - 1, w + pad * 2 + 2, h + pad * 2 + 2),
                null,
                ScreenDebugComponents.TOOLTIP_LAYER,
                screenDebugComponents.getRoot());
        }

        var ctx = reusableContentTooltipCtx;
        cachedContentTooltipViewport = cachedRect(
            cachedContentTooltipViewport,
            contentBounds.x(),
            contentBounds.y(),
            w,
            h);
        ctx.setViewport(cachedContentTooltipViewport);
        ctx.setScreenHeight(this.height);
        int contentX = x - contentBounds.x();
        int contentY = y - contentBounds.y();
        ctx.setDocumentOrigin(contentX, contentY);
        ctx.setScrollOffsetY(0);
        GL11.glPushMatrix();
        GL11.glTranslatef(contentX, contentY, 300f);
        try {
            ct.getContent()
                .render(ctx);
        } catch (Throwable t) {
            GuideDebugLog.warn("Error rendering ContentTooltip", t);
        } finally {
            GL11.glPopMatrix();
            ctx.restoreExternalRenderState();
            this.zLevel = 0.0F;
            itemRender.zLevel = 0.0F;
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
    }

    /**
     * Renders a small coordinate tooltip above the block tooltip when debug mode is active.
     * Uses magnetic snapping: if there is not enough space above the cursor, the tooltip
     * moves to below the cursor area instead.
     */
    private void drawDebugBlockCoordTooltip(int[] pos, int mouseX, int mouseY,
        @Nullable DocumentInteractionState interaction) {
        LytRect bounds = resolveTooltipBounds(interaction);
        String coordText = "§6" + pos[0] + ", " + pos[1] + ", " + pos[2];
        // Position coordinate diagnostics from the current cursor and viewport, independently of the block's
        // content-tooltip type.
        drawHoveringTextAtAdjustedPosition(List.of(coordText), mouseX, mouseY - 18, mc.fontRenderer, bounds);
    }

    private void drawTooltipText(String text, int mouseX, int mouseY) {
        drawTooltipText(text, mouseX, mouseY, null);
    }

    private void drawTooltipText(String text, int mouseX, int mouseY, @Nullable DocumentInteractionState interaction) {
        FontRenderer fr = mc.fontRenderer;
        String norm = (text.indexOf('\\') >= 0) ? text.replace("\\n", "\n") : text;
        LytRect bounds = resolveTooltipBounds(interaction);
        int hardMaxWidth = Math.max(40, bounds.width() - 24);
        int preferredWrapWidth = Math.max(80, bounds.width() / 2);
        int wrapWidth = Math.min(hardMaxWidth, preferredWrapWidth);
        if (norm.equals(cachedTooltipText) && wrapWidth == cachedTooltipWrapWidth) {
            drawHoveringTextAtAdjustedPosition(cachedTooltipLines, mouseX, mouseY, fr, bounds);
            return;
        }
        List<String> lines = new ArrayList<>();
        for (String rawLine : norm.split("\n", -1)) {
            if (rawLine.isEmpty()) {
                lines.add("");
                continue;
            }
            if (fr.getStringWidth(rawLine) <= wrapWidth) {
                lines.add(rawLine);
                continue;
            }
            lines.addAll(fr.listFormattedStringToWidth(rawLine, wrapWidth));
        }
        cachedTooltipText = norm;
        cachedTooltipWrapWidth = wrapWidth;
        cachedTooltipLines = lines;
        drawHoveringTextAtAdjustedPosition(lines, mouseX, mouseY, fr, bounds);
    }

    private void drawHoveringTextAtAdjustedPosition(List<String> lines, int mouseX, int mouseY, FontRenderer font) {
        drawHoveringTextAtAdjustedPosition(lines, mouseX, mouseY, font, resolveTooltipBounds(null));
    }

    private void drawHoveringTextAtAdjustedPosition(List<String> lines, int mouseX, int mouseY, FontRenderer font,
        LytRect bounds) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        lines = wrapTooltipLines(lines, font, bounds);
        TooltipLayout layout = computeHoveringTextLayout(lines, mouseX, mouseY, font, bounds);
        drawHoveringText(lines, layout.mouseAnchorX(), layout.mouseAnchorY(), font);
        if (screenDebugComponents.isEnabled()) {
            collectTooltipDebugComponents(lines, font, layout);
        }
    }

    @Nullable
    private ComponentEntry collectTooltipDebugComponents(List<String> lines, FontRenderer font, TooltipLayout layout) {
        var tooltip = screenDebugComponents.add(
            "Tooltip",
            new LytRect(layout.boxLeft(), layout.boxTop(), layout.width() + 6, layout.height() + 8),
            null,
            ScreenDebugComponents.TOOLTIP_LAYER,
            screenDebugComponents.getRoot());
        int textY = layout.top();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            screenDebugComponents.add(
                "TooltipText",
                new LytRect(layout.textX(), textY, font.getStringWidth(line), font.FONT_HEIGHT),
                line,
                ScreenDebugComponents.TOOLTIP_LAYER,
                tooltip);
            textY += index == 0 && lines.size() > 1 ? 12 : 10;
        }
        return tooltip;
    }

    private void drawTooltipTextAnchored(List<String> lines, FontRenderer font, TooltipLayout anchorLayout,
        LytRect bounds) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        lines = wrapTooltipLines(lines, font, bounds);

        int tooltipWidth = 0;
        for (String line : lines) {
            tooltipWidth = Math.max(tooltipWidth, font.getStringWidth(line));
        }

        int tooltipHeight = computeTooltipHeight(lines.size());
        int margin = 4;
        int gap = 0;
        int boxWidth = tooltipWidth + 6;
        int boxHeight = tooltipHeight + 8;
        int boxLeft = anchorLayout.placedRightOfCursor() ? anchorLayout.boxLeft() : anchorLayout.boxRight() - boxWidth;
        int boxTop = anchorLayout.boxTop() - gap - boxHeight;
        if (boxTop < bounds.y() + margin) {
            boxTop = anchorLayout.boxBottom() + gap;
        }
        int maxBoxLeft = Math.max(bounds.x() + margin, bounds.right() - margin - boxWidth);
        boxLeft = Math.max(bounds.x() + margin, Math.min(boxLeft, maxBoxLeft));
        int maxBoxTop = Math.max(bounds.y() + margin, bounds.bottom() - margin - boxHeight);
        boxTop = Math.max(bounds.y() + margin, Math.min(boxTop, maxBoxTop));

        int textX = boxLeft + 3;
        int textY = boxTop + 4;
        drawHoveringText(lines, textX - 12, textY + 12, font);
        if (screenDebugComponents.isEnabled()) {
            collectTooltipDebugComponents(
                lines,
                font,
                new TooltipLayout(textX - 12, textY + 12, textX, textY, tooltipWidth, tooltipHeight, false));
        }
    }

    private List<String> wrapTooltipLines(List<String> lines, FontRenderer font, LytRect bounds) {
        int maxWidth = Math.max(1, bounds.width() - 8);
        List<String> wrapped = null;
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (font.getStringWidth(line) > maxWidth) {
                if (wrapped == null) wrapped = new ArrayList<>(lines.subList(0, index));
                wrapped.addAll(font.listFormattedStringToWidth(line, maxWidth));
            } else if (wrapped != null) {
                wrapped.add(line);
            }
        }
        return wrapped != null ? wrapped : lines;
    }

    private TooltipLayout computeHoveringTextLayout(List<String> lines, int mouseX, int mouseY, FontRenderer font,
        LytRect bounds) {
        int tooltipWidth = 0;
        for (String line : lines) {
            tooltipWidth = Math.max(tooltipWidth, font.getStringWidth(line));
        }
        int tooltipHeight = computeTooltipHeight(lines.size());
        int margin = 4;

        int adjustedX = mouseX;
        boolean placedRightOfCursor = true;
        int textX = adjustedX + 12;
        if (textX + tooltipWidth + margin > bounds.right()) {
            adjustedX = mouseX - tooltipWidth - 24;
            textX = adjustedX + 12;
            placedRightOfCursor = false;
        }
        if (textX < bounds.x() + margin) {
            adjustedX = bounds.x() + margin - 12;
            textX = adjustedX + 12;
            placedRightOfCursor = textX >= mouseX;
        }

        int adjustedY = mouseY;
        int textY = adjustedY - 12;
        int tooltipBottom = textY + tooltipHeight + 8;
        if (tooltipBottom > bounds.bottom()) {
            adjustedY = bounds.bottom() - tooltipHeight - 8 + 12;
            textY = adjustedY - 12;
        }
        if (adjustedY - 16 < bounds.y() + margin) {
            adjustedY = bounds.y() + 20;
            textY = adjustedY - 12;
        }

        return new TooltipLayout(adjustedX, adjustedY, textX, textY, tooltipWidth, tooltipHeight, placedRightOfCursor);
    }

    private int computeTooltipHeight(int lineCount) {
        return lineCount == 1 ? 8 : 10 + (lineCount - 1) * 10;
    }

    private record TooltipLayout(int mouseAnchorX, int mouseAnchorY, int textX, int top, int width, int height,
        boolean placedRightOfCursor) {

        private int boxLeft() {
            return textX - 3;
        }

        private int boxRight() {
            return textX + width + 3;
        }

        private int boxTop() {
            return top - 4;
        }

        private int boxBottom() {
            return top + height + 4;
        }
    }

    private LytRect resolveTooltipBounds(@Nullable DocumentInteractionState interaction) {
        if (interaction == null) {
            return new LytRect(0, 0, this.width, this.height);
        }
        return new LytRect(interaction.tooltipX, interaction.tooltipY, interaction.tooltipW, interaction.tooltipH);
    }

    private void renderDocument(int mouseX, int mouseY) {
        var activeDocument = getActiveDocument();
        int documentY = getDocumentViewportY();
        int documentH = getDocumentViewportHeight();
        if (activeDocument == null || documentH <= 0) {
            return;
        }
        var interaction = getDocumentInteractionState(mouseX, mouseY);
        activeDocument.setHoveredElement(interaction != null ? interaction.hit : null);
        var ctx = reusableRenderCtx;
        int documentRenderOffsetY = getDocumentRenderOffsetY(activeDocument);
        int renderedScrollY = Math.round(visualScrollY);
        int viewportTopInDocument = Math.max(0, renderedScrollY - documentRenderOffsetY);
        cachedViewportRect = cachedRect(cachedViewportRect, 0, viewportTopInDocument, contentW, documentH);
        cachedScissorRect = cachedRect(cachedScissorRect, contentX, documentY, contentW, documentH);
        ctx.setViewport(cachedViewportRect);
        ctx.setScreenHeight(this.height);
        int documentRenderY = getDocumentViewportY() + documentRenderOffsetY;
        ctx.setDocumentOrigin(contentX, documentRenderY);
        ctx.setScrollOffsetY(renderedScrollY);
        ctx.setPreciseScrollOffsetY(visualScrollY);
        ctx.setZoom(currentZoom);
        ctx.pushScissor(cachedScissorRect);
        GL11.glPushMatrix();
        GL11.glTranslatef(contentX, documentRenderY, 0f);
        if (currentZoom != 1.0f) {
            GL11.glScalef(currentZoom, currentZoom, 1f);
        }
        GL11.glTranslatef(0f, -visualScrollY, 0f);
        try {
            activeDocument.render(ctx);
        } catch (Throwable t) {
            GuideDebugLog.error("Error rendering guide document {}", currentAnchor.pageId(), t);
        } finally {
            GL11.glPopMatrix();
            ctx.restoreExternalRenderState();
            ctx.popScissor();
        }
    }

    @Nullable
    private DocumentInteractionState getActiveInteractionState(int mouseX, int mouseY) {
        if (isGuideEditorActive()) {
            return isInsideGuideEditorPreview(mouseX, mouseY) ? getGuideEditorPreviewInteractionState(mouseX, mouseY)
                : null;
        }
        return getDocumentInteractionState(mouseX, mouseY);
    }

    private void drawSearchField() {
        if (searchField == null) {
            return;
        }

        searchField.drawTextBox();
        if (screenDebugComponents.isEnabled()) {
            screenDebugComponents.add(
                "SearchField",
                new LytRect(searchField.xPosition, searchField.yPosition, searchField.width, searchField.height),
                searchField.getText(),
                ScreenDebugComponents.CHROME_LAYER,
                screenDebugComponents.getRoot());
        }
        if (shouldDrawSearchPlaceholder()) {
            drawString(
                fontRendererObj,
                GuidebookText.SearchPlaceholder.text(),
                searchField.xPosition,
                searchField.yPosition,
                ColorUtils.ARGB_FF666666.getColor());
        }
    }

    private void drawSpecialSearchField() {
        if (specialSearchField == null || specialSearchFieldBounds == null || specialSearchFieldBounds.isEmpty()) {
            return;
        }

        int backgroundLeft = specialSearchFieldBounds.x();
        int backgroundTop = specialSearchFieldBounds.y();
        int backgroundRight = specialSearchFieldBounds.right();
        int backgroundBottom = specialSearchFieldBounds.bottom() - SPECIAL_SEARCH_DIVIDER_GAP
            - SPECIAL_SEARCH_DIVIDER_HEIGHT;
        drawRect(backgroundLeft, backgroundTop, backgroundRight, backgroundBottom, ColorUtils.ARGB_CC0F0F12.getColor());
        drawRect(backgroundLeft, backgroundTop, backgroundRight, backgroundTop + 1, ColorUtils.PANEL_BORDER.getColor());
        drawRect(
            backgroundLeft,
            backgroundBottom - 1,
            backgroundRight,
            backgroundBottom,
            ColorUtils.PANEL_BORDER.getColor());
        drawRect(
            backgroundLeft,
            backgroundTop,
            backgroundLeft + 1,
            backgroundBottom,
            ColorUtils.PANEL_BORDER.getColor());
        drawRect(
            backgroundRight - 1,
            backgroundTop,
            backgroundRight,
            backgroundBottom,
            ColorUtils.PANEL_BORDER.getColor());
        pushGuiScissor(
            backgroundLeft + 1,
            backgroundTop + 1,
            Math.max(0, backgroundRight - backgroundLeft - 2),
            Math.max(0, backgroundBottom - backgroundTop - 2));
        int originalY = specialSearchField.yPosition;
        specialSearchField.yPosition = originalY + 2;
        specialSearchField.drawTextBox();
        specialSearchField.yPosition = originalY;
        popGuiScissor();
        if (screenDebugComponents.isEnabled()) {
            var background = screenDebugComponents.add(
                "SpecialSearchPanel",
                specialSearchFieldBounds,
                null,
                ScreenDebugComponents.CONTENT_LAYER,
                screenDebugComponents.getRoot());
            screenDebugComponents.addClipped(
                "SpecialSearchField",
                new LytRect(
                    specialSearchField.xPosition,
                    originalY + 2,
                    specialSearchField.width,
                    specialSearchField.height),
                new LytRect(
                    backgroundLeft + 1,
                    backgroundTop + 1,
                    backgroundRight - backgroundLeft - 2,
                    backgroundBottom - backgroundTop - 2),
                specialSearchField.getText(),
                ScreenDebugComponents.CONTENT_LAYER,
                background);
        }
        if (shouldDrawSpecialSearchPlaceholder()) {
            drawString(
                fontRendererObj,
                GuidebookText.SearchPlaceholder.text(),
                specialSearchField.xPosition + 2,
                specialSearchField.yPosition + 2,
                ColorUtils.ARGB_FF666666.getColor());
        }
        int dividerY = specialSearchFieldBounds.bottom() - SPECIAL_SEARCH_DIVIDER_HEIGHT;
        drawRect(
            contentX,
            dividerY,
            contentX + contentW,
            dividerY + SPECIAL_SEARCH_DIVIDER_HEIGHT,
            ColorUtils.ARGB_665A5A5A.getColor());
    }

    private boolean shouldDrawSearchPlaceholder() {
        return searchField != null && searchField.getText()
            .isEmpty() && !searchField.isFocused();
    }

    private boolean shouldDrawSpecialSearchPlaceholder() {
        return specialSearchField != null && specialSearchField.getText()
            .isEmpty() && !specialSearchField.isFocused();
    }

    private boolean isCenteredSearchStateDocument(@Nullable LytDocument activeDocument) {
        return (isSearchPage() || isResourceLinksPage())
            && GuideSearchResultDocumentBuilder.isCenteredStateDocument(activeDocument);
    }

    private void drawCenteredSearchStateMessage(LytDocument activeDocument) {
        String message = activeDocument.getTextContent()
            .trim();
        if (message.isEmpty()) {
            return;
        }

        int areaX = contentX;
        int areaY = getDocumentViewportY();
        int areaW = Math.max(20, contentW);
        int areaH = getDocumentViewportHeight();
        int textW = fontRendererObj.getStringWidth(message);
        int textX = areaX + Math.max(0, (areaW - textW) / 2);
        int textY = areaY + Math.max(0, (areaH - fontRendererObj.FONT_HEIGHT) / 2);
        fontRendererObj.drawString(message, textX, textY, ColorUtils.BODY_TEXT.resolve(), false);
        collectDebugText("SearchStateMessage", message, textX, textY, textW);
    }

    public static LytRect cachedRect(@Nullable LytRect current, int x, int y, int w, int h) {
        if (current != null && current.x() == x && current.y() == y && current.width() == w && current.height() == h) {
            return current;
        }
        return new LytRect(x, y, w, h);
    }

    private void drawPageMissingMessage() {
        if (isHomeRoute() || mc == null) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        String msg = GuidebookText.PageNotFound.text(currentAnchor.pageId());
        int tw = fr.getStringWidth(msg);
        fr.drawStringWithShadow(
            msg,
            panelX + (panelW - tw) / 2,
            panelY + panelH / 2 - fr.FONT_HEIGHT / 2,
            ColorUtils.ARGB_FFFF5555.getColor());
        collectDebugText(
            "PageMissingMessage",
            msg,
            panelX + (panelW - tw) / 2,
            panelY + panelH / 2 - fr.FONT_HEIGHT / 2,
            tw);
    }

    private void drawLoadingMessage() {
        if (mc == null) return;
        FontRenderer fr = mc.fontRenderer;
        String message = buildAnimatedLoadingLabel(GuidebookText.SceneLoading.text());
        int tw = fr.getStringWidth(message);
        int documentY = getDocumentViewportY();
        int documentH = Math.max(0, getDocumentViewportHeight());
        fr.drawStringWithShadow(
            message,
            contentX + (contentW - tw) / 2,
            documentY + documentH / 2 - fr.FONT_HEIGHT / 2,
            ColorUtils.ARGB_FFCCCCCC.getColor());
        collectDebugText(
            "LoadingMessage",
            message,
            contentX + (contentW - tw) / 2,
            documentY + documentH / 2 - fr.FONT_HEIGHT / 2,
            tw);
    }

    private void collectDebugText(String name, String text, int x, int y, int textWidth) {
        if (screenDebugComponents.isEnabled()) {
            screenDebugComponents.add(
                name,
                new LytRect(x, y, textWidth, fontRendererObj.FONT_HEIGHT),
                text,
                ScreenDebugComponents.CONTENT_LAYER,
                screenDebugComponents.getRoot());
        }
    }

    private String buildAnimatedLoadingLabel(String baseText) {
        long tick = mc.theWorld != null ? mc.theWorld.getTotalWorldTime() : Minecraft.getSystemTime() / 100L;
        int suffixIndex = (int) (Math.abs(tick / 8L) % LOADING_DOT_SUFFIXES.length);
        return baseText + LOADING_DOT_SUFFIXES[suffixIndex];
    }

    private void updateToolbarButtonState() {
        if (btnBack != null) {
            btnBack.enabled = navigationState.canGoBack();
        }
        if (btnForward != null) {
            btnForward.enabled = navigationState.canGoForward();
        }
        if (btnSearch != null) {
            btnSearch.enabled = canSearchCurrentView();
            btnSearch.visible = true;
        }
        if (btnGuideEditorAutosave != null) {
            btnGuideEditorAutosave.setActive(GuideScreenEditorState.isAutosaveEnabled());
        }
        if (btnGuideEditorSave != null) {
            btnGuideEditorSave.enabled = isGuideEditorActive() && guideEditorDirty;
        }
    }

    private boolean canSearchCurrentView() {
        return isHomeRoute() || guide != null && (isSearchPage() || isResourceLinksPage()
            || currentAnchor == null
            || !(guide instanceof MutableGuide mutableGuide)
            || !mutableGuide.isPageFailed(currentAnchor.pageId()));
    }

    private void drawTiledBackground() {
        drawRect(0, 0, this.width, this.height, BACKGROUND_DIM_COLOR);
        if (mc == null || mc.getTextureManager() == null) {
            GuideDebugLog.warn("[GuideNH] drawTiledBackground: mc or textureManager is null, skipping");
            return;
        }
        mc.getTextureManager()
            .bindTexture(BG_TEXTURE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        ColorUtils.applyWhite(Math.clamp(BACKGROUND_ALPHA, 0f, 1f));
        final float tile = 16f;
        float uMax = this.width / tile;
        float vMax = this.height / tile;
        var tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.addVertexWithUV(0, this.height, 0, 0, vMax);
        tess.addVertexWithUV(this.width, this.height, 0, uMax, vMax);
        tess.addVertexWithUV(this.width, 0, 0, uMax, 0);
        tess.addVertexWithUV(0, 0, 0, 0, 0);
        tess.draw();
        ColorUtils.applyGlColor(ColorUtils.WHITE.getColor());
    }

    private void drawBorder(int x, int y, int w, int h, int color) {
        drawRect(x, y, x + w, y + 1, color);
        drawRect(x, y + h - 1, x + w, y + h, color);
        drawRect(x, y, x + 1, y + h, color);
        drawRect(x + w - 1, y, x + w, y + h, color);
    }

    private void drawScrollbar() {
        var bounds = scrollbarBounds();
        drawRect(
            bounds.x(),
            bounds.y(),
            bounds.x() + bounds.width(),
            bounds.y() + bounds.height(),
            ColorUtils.ARGB_40FFFFFF.getColor());
        var renderState = scrollbarOutline.update(
            currentPage,
            getActiveDocument(),
            bounds,
            currentZoom,
            Math.round(visualScrollY),
            lastMouseX,
            lastMouseY,
            System.currentTimeMillis(),
            mc.fontRenderer,
            SCROLLBAR_OUTLINE_LABEL_MAX_WIDTH,
            SCROLLBAR_OUTLINE_LABEL_GAP,
            panelX,
            panelX + panelW);
        drawScrollbarOutlineMarkers(renderState);

        int thumbH = Math
            .max(16, (int) ((long) bounds.height() * bounds.viewportHeight() / Math.max(1, bounds.contentHeight())));
        int thumbY = bounds.maxScroll() > 0
            ? bounds.y() + (int) ((long) (bounds.height() - thumbH) * Math.round(visualScrollY) / bounds.maxScroll())
            : bounds.y();
        int thumbColor = draggingScrollbar ? ColorUtils.WHITE.getColor() : ColorUtils.ARGB_FFCCCCCC.getColor();
        drawRect(bounds.x(), thumbY, bounds.x() + bounds.width(), thumbY + thumbH, thumbColor);
        if (screenDebugComponents.isEnabled()) {
            var track = screenDebugComponents.add(
                "DocumentScrollbarTrack",
                new LytRect(bounds.x(), bounds.y(), bounds.width(), bounds.height()),
                null,
                ScreenDebugComponents.CONTENT_LAYER,
                screenDebugComponents.getRoot());
            screenDebugComponents.add(
                "DocumentScrollbarThumb",
                new LytRect(bounds.x(), thumbY, bounds.width(), thumbH),
                null,
                ScreenDebugComponents.CONTENT_LAYER + 1,
                track);
        }
        drawScrollbarOutlineLabel(renderState, mc.fontRenderer);
    }

    private int[] scrollbarThumbRect() {
        var bounds = scrollbarBounds();
        int thumbH = Math
            .max(16, (int) ((long) bounds.height() * bounds.viewportHeight() / Math.max(1, bounds.contentHeight())));
        int thumbY = bounds.maxScroll() > 0
            ? bounds.y() + (int) ((long) (bounds.height() - thumbH) * Math.round(visualScrollY) / bounds.maxScroll())
            : bounds.y();
        return new int[] { bounds.x(), thumbY, bounds.width(), thumbH, bounds.y(), bounds.height() };
    }

    private void updateScrollFromMouseY(int mouseY) {
        var r = scrollbarThumbRect();
        int barY = r[4];
        int barH = r[5];
        int thumbH = r[3];
        int maxScroll = getMaxScroll();
        if (maxScroll <= 0) return;
        int targetThumbY = mouseY - scrollbarGrabOffsetY;
        int track = Math.max(1, barH - thumbH);
        int rel = targetThumbY - barY;
        if (rel < 0) rel = 0;
        if (rel > track) rel = track;
        scrollY = (int) ((long) rel * maxScroll / track);
        clampScroll();
    }

    @Override
    public void handleMouseInput() {
        if (Mouse.getEventButton() >= 0 && !isFocusedTextInputReadyForCommittedCharacter()
            && GuideScreenNeiBridge.handleMouseHotkey(this)) return;
        handleGuideMouseInput();
        int dwheel = Mouse.getEventDWheel();
        if (dwheel != 0) {
            long now = System.currentTimeMillis();
            int mouseX = Mouse.getEventX() * this.width / mc.displayWidth;
            int mouseY = this.height - Mouse.getEventY() * this.height / mc.displayHeight - 1;
            if (navBarContextMenu != null && navBarContextMenu.isOpen()) {
                navBarContextMenu.scrollWheel(mouseX, mouseY, dwheel, this.width, this.height, fontRendererObj);
                return;
            }
            if (navBar.isOpen() && navBar.contains(mouseX, mouseY)) {
                navBar.scroll(dwheel);
                return;
            }
            if (handleGuideEditorWheel(mouseX, mouseY, dwheel)) {
                return;
            }
            if (GuideScreenNeiBridge.mouseScrolled(this, mouseX, mouseY, dwheel)) {
                return;
            }
            if (isExactHomeRoute()) {
                var sections = homePageDataBuilder.build(bookmarkState, homeHistory);
                var layout = HomePageLayout
                    .compute(contentX, contentY, contentW, contentH, homeLogoWidth, homeLogoHeight);
                if (homePageController.mouseWheel(sections, layout, mouseX, mouseY, dwheel)) {
                    return;
                }
            }
            LytGuidebookScene scene = isHomeRoute() ? null : sceneAt(mouseX, mouseY);
            boolean sceneWheelBlocked = isSceneWheelInteractionBlocked(now);
            if (scene != null && scene.isInteractive()
                && !sceneWheelBlocked
                && (scene.containsBottomControlSlider(mouseX, mouseY) || ModConfig.ui.sceneWheelZoom)) {
                scene.scroll(mouseX, mouseY, dwheel);
                return;
            }

            var interaction = getActiveInteractionState(mouseX, mouseY);
            if (interaction != null && !isCodeBlockWheelInteractionBlocked()) {
                var hit = interaction.hit;
                if (hit != null) {
                    for (LytNode current = hit.node(); current != null; current = current.getParent()) {
                        if (current instanceof DocumentDragTarget dragTarget
                            && dragTarget.scroll(interaction.docX, interaction.docY, dwheel)) {
                            return;
                        }
                    }
                }
            }

            int step = GuiScreen.isShiftKeyDown() ? 60 : 20;
            scrollY -= Integer.signum(dwheel) * step;
            clampScroll();
            lastPageWheelScrollAtMillis = now;
        }
    }

    private void handleGuideMouseInput() {
        int mouseX = Mouse.getEventX() * this.width / mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / mc.displayHeight - 1;
        int button = Mouse.getEventButton();

        if (Mouse.getEventButtonState()) {
            if (button != -1 && handlePageHistoryHotkey(GuideKeyBindingSupport.mouseButtonKeyCode(button))) {
                return;
            }
            if (mc.gameSettings.touchscreen && guideTouchValue++ > 0) {
                return;
            }
            guideMouseEventButton = button;
            guideLastMouseEvent = Minecraft.getSystemTime();
            mouseClicked(mouseX, mouseY, guideMouseEventButton);
            return;
        }
        if (button != -1) {
            if (mc.gameSettings.touchscreen && --guideTouchValue > 0) {
                return;
            }
            guideMouseEventButton = -1;
            mouseMovedOrUp(mouseX, mouseY, button);
            return;
        }
        if (guideMouseEventButton != -1 && guideLastMouseEvent > 0L) {
            long heldTime = Minecraft.getSystemTime() - guideLastMouseEvent;
            mouseClickMove(mouseX, mouseY, guideMouseEventButton, heldTime);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {}

    @Override
    public void handleKeyboardInput() {
        if (mc == null) return;
        int keyCode = Keyboard.getEventKey();
        if (Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent() && handlePageHistoryHotkey(keyCode)) {
            return;
        }
        if (Keyboard.getEventKeyState() || isCommittedCharacterEventForFocusedTextInput()) {
            keyTyped(Keyboard.getEventCharacter(), keyCode);
        }
        mc.func_152348_aa();
    }

    private boolean handlePageHistoryHotkey(int keyCode) {
        if (isFocusedTextInputReadyForCommittedCharacter()) {
            return false;
        }
        if (GuideKeyBindingSupport.matchesKeyCode(GuidePageHistoryHotkey.GUIDE_PAGE_BACK_KEY, keyCode)) {
            navigateBackFromHotkey();
            return true;
        }
        if (GuideKeyBindingSupport.matchesKeyCode(GuidePageHistoryHotkey.GUIDE_PAGE_FORWARD_KEY, keyCode)) {
            navigateForwardFromHotkey();
            return true;
        }
        return false;
    }

    private boolean isCommittedCharacterEventForFocusedTextInput() {
        return isFocusedTextInputReadyForCommittedCharacter() && Keyboard.getEventKey() == 0
            && Character.isDefined(Keyboard.getEventCharacter());
    }

    private boolean isFocusedTextInputReadyForCommittedCharacter() {
        return navBar.isSearchFocused()
            || isGuideEditorActive() && guideEditorTextArea != null && guideEditorTextArea.isFocused()
            || searchField != null && searchField.isFocused()
            || specialSearchField != null && specialSearchField.isFocused();
    }

    private void unfocusOtherTextInputs() {
        if (searchField != null) {
            searchField.setFocused(false);
        }
        if (specialSearchField != null) {
            specialSearchField.setFocused(false);
        }
        if (guideEditorTextArea != null) {
            guideEditorTextArea.setFocused(false);
        }
        autocompleteController.dismissPopup();
    }

    private boolean isSceneWheelInteractionBlocked(long now) {
        int delayMillis = resolveSceneWheelInteractionDelayMillis();
        return delayMillis > 0 && now - lastPageWheelScrollAtMillis < delayMillis;
    }

    public static int resolveSceneWheelInteractionDelayMillis() {
        try {
            return Math.max(0, ModConfig.ui.sceneWheelInteractionDelayMillis);
        } catch (Throwable ignored) {
            return 750;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (debugOverlay.handleMouseClick(mouseX, mouseY, button)) {
            return;
        }
        if (handleNavBarContextMenuClick(mouseX, mouseY, button)) {
            return;
        }
        if (navBar.handleControlClick(mc, mouseX, mouseY, button, isNavigationNewPageButtonVisible(), bookmarkState)) {
            if (navBar.isSearchFocused()) {
                unfocusOtherTextInputs();
            }
            return;
        }
        if (handleHomePageToolbarRightClick(mouseX, mouseY, button)) {
            return;
        }
        if (handleGuideEditorToolbarRightClick(mouseX, mouseY, button)) {
            return;
        }
        if (handleHomePageContextMenuClick(mouseX, mouseY, button)) {
            return;
        }
        if (button == 1 && navBar.contains(mouseX, mouseY)) {
            ContextTarget contextTarget = navBar.getContextTarget(mouseX, mouseY);
            openNavBarContextMenu(mouseX, mouseY, contextTarget);
            return;
        }
        if (GuideScreenNeiBridge.mouseClicked(this, mouseX, mouseY, button)) {
            return;
        }
        if (button == 0 && navBar.contains(mouseX, mouseY)) {
            var result = navBar.mouseClicked(
                mouseX,
                mouseY,
                guide != null ? guide.getId() : null,
                currentAnchor != null ? currentAnchor.pageId() : null,
                bookmarkState,
                isNavigationNewPageButtonVisible(),
                Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
            if (result != null && result.pinToggle()) {
                toggleNavigationPinned();
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                return;
            }
            if (result != null && result.shouldCreateNewPage()) {
                createGuideEditorPage();
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                return;
            }
            if (result != null && result.bookmarkTogglePageId() != null) {
                navigationState.toggleBookmark(result.bookmarkTogglePageId());
                bookmarkState.toggle(result.bookmarkTogglePageId());
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                return;
            }
            if (result != null && result.navigationTarget() != null
                && result.navigationTarget()
                    .pageId() != null) {
                var target = result.navigationTarget();
                if (target.guideId() != null) {
                    navigateTo(target.guideId(), PageAnchor.page(target.pageId()));
                } else {
                    navigateTo(PageAnchor.page(target.pageId()));
                }
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
            }
            return;
        }
        if (searchField != null) {
            boolean insideField = isInsideSearchField(mouseX, mouseY);
            if (button == 0) {
                searchField.mouseClicked(mouseX, mouseY, button);
            }
            if (insideField) {
                if (button == 1) {
                    searchField.setFocused(true);
                    searchField.setText("");
                    if (isSearchPage()) {
                        updateSearchQuery("");
                    } else if (isSpecialPageWithSearchField()) {
                        updateSpecialPageQuery("");
                    }
                }
                return;
            }
        }
        if (specialSearchField != null) {
            boolean insideField = isInsideSpecialSearchField(mouseX, mouseY);
            if (button == 0) {
                specialSearchField.mouseClicked(mouseX, mouseY, button);
            }
            if (insideField) {
                if (button == 1) {
                    specialSearchField.setFocused(true);
                    specialSearchField.setText("");
                    updateSpecialPageQuery("");
                }
                return;
            }
        }
        if (button == 0 && isExactHomeRoute()) {
            var sections = homePageDataBuilder.build(bookmarkState, homeHistory);
            var layout = HomePageLayout.compute(contentX, contentY, contentW, contentH, homeLogoWidth, homeLogoHeight);
            if (homePageController.mousePressed(sections, layout, mouseX, mouseY)) {
                return;
            }
        }
        if (handleGuideEditorMouseClicked(mouseX, mouseY, button)) {
            return;
        }
        if (button == 0 && getMaxScroll() > 0) {
            var r = scrollbarThumbRect();
            int tx = r[0], ty = r[1], tw = r[2], th = r[3], barY = r[4], barH = r[5];
            if (mouseX >= tx && mouseX < tx + tw && mouseY >= barY && mouseY < barY + barH) {
                if (mouseY >= ty && mouseY < ty + th) {
                    scrollbarGrabOffsetY = mouseY - ty;
                } else {
                    scrollbarGrabOffsetY = th / 2;
                    updateScrollFromMouseY(mouseY);
                }
                draggingScrollbar = true;
                return;
            }
            Integer markerTarget = scrollbarOutline.findJumpTarget(mouseX, mouseY);
            if (markerTarget != null) {
                scrollY = markerTarget;
                clampScroll();
                snapVisualScrollToTarget();
                return;
            }
        }
        var activeDocument = getActiveDocument();
        if (activeDocument != null && isInsideDocument(mouseX, mouseY)) {
            var interaction = getDocumentInteractionState(mouseX, mouseY);
            if (button == 0) {
                var sceneButtonHit = interaction != null ? interaction.sceneButtonHit : null;
                if (sceneButtonHit != null) {
                    sceneButtonHit.scene.activateSceneButton(sceneButtonHit.role);
                    mc.getSoundHandler()
                        .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                    return;
                }
            }
            int docX = interaction != null ? interaction.docX : mouseX - contentX;
            int docY = interaction != null ? interaction.docY : mouseY - getDocumentViewportY() + scrollY;
            var hit = interaction != null ? interaction.hit : activeDocument.pick(docX, docY);
            if (hit != null) {
                boolean handled = false;
                for (var fc : interactiveFlowTargets(hit)) {
                    if (fc instanceof InteractiveElement ie) {
                        handled = ie.mouseClicked(this, docX, docY, button, false);
                        if (handled) {
                            break;
                        }
                    }
                }
                if (!handled) {
                    for (LytNode current = hit.node(); current != null && !handled; current = current.getParent()) {
                        if (current instanceof InteractiveElement ie) {
                            handled = ie.mouseClicked(this, docX, docY, button, false);
                        }
                    }
                }
                if (handled) {
                    if (!consumeCustomClickSound(hit)) {
                        mc.getSoundHandler()
                            .playSound(
                                PositionedSoundRecord.func_147674_a(new ResourceLocation("guidenh:guide_click"), 1.0F));
                    }
                    return;
                }
                if (startDocumentInteractionDrag(interaction, hit, docX, docY, mouseX, mouseY, button)) {
                    return;
                }
            }
            if (button == 0 && getMaxScroll() > 0) {
                draggingDocument = true;
                dragLastMouseY = mouseY;
                return;
            }
        }
        handleGuideButtonClick(mouseX, mouseY, button);
    }

    private void handleGuideButtonClick(int mouseX, int mouseY, int button) {
        if (button != 0) {
            return;
        }
        for (Object buttonObject : buttonList) {
            if (buttonObject instanceof GuiButton guiButton && guiButton.mousePressed(mc, mouseX, mouseY)) {
                guiButton.func_146113_a(mc.getSoundHandler());
                actionPerformed(guiButton);
                return;
            }
        }
    }

    private boolean handleGuideEditorToolbarRightClick(int mouseX, int mouseY, int button) {
        if (!isGuideEditorActive() || button != 1 || !isInsideGuideEditorToolbar(mouseX, mouseY)) {
            return false;
        }
        closeGuideEditorContextMenu();
        if (guideEditorTextArea != null) {
            guideEditorTextArea.setFocused(true);
        }
        openGuideEditorContextMenu(mouseX, mouseY);
        return true;
    }

    private boolean handleHomePageToolbarRightClick(int mouseX, int mouseY, int button) {
        if (button != 1 || btnHomePage == null
            || !btnHomePage.visible
            || !btnHomePage.mousePressed(mc, mouseX, mouseY)) {
            return false;
        }
        closeGuideEditorContextMenu();
        closeHomePageContextMenu();
        openHomePageContextMenu(mouseX, mouseY);
        return true;
    }

    private void openHomePageContextMenu(int mouseX, int mouseY) {
        closeGuideEditorContextMenu();
        closeNavBarContextMenu();
        if (homePageContextMenu == null) {
            List<GuideScreenContextMenu.Entry> entries = new ArrayList<>();
            entries.add(
                GuideScreenContextMenu.Entry.action(
                    GuidebookText.HomePageSpecialPages.text(),
                    GuideScreenContextMenu.ContextMenuAction.OPEN_SPECIAL_PAGES));
            homePageContextMenu = new GuideScreenContextMenu(entries);
        }
        homePageContextMenu.open(mouseX, mouseY, width, height, fontRendererObj);
    }

    private void openNavBarContextMenu(int mouseX, int mouseY, @Nullable ContextTarget contextTarget) {
        closeHomePageContextMenu();
        closeGuideEditorContextMenu();
        closeNavBarContextMenu();
        navBarContextTarget = contextTarget;
        List<GuideScreenContextMenu.Entry> entries = buildNavBarContextMenuEntries(contextTarget);
        if (entries.isEmpty()) {
            navBarContextTarget = null;
            navBar.setContextMenuOpen(false);
            return;
        }
        navBarContextMenu = new GuideScreenContextMenu(entries);
        navBarContextMenu.open(mouseX, mouseY, width, height, fontRendererObj);
        navBar.setContextMenuOpen(true);
    }

    private void closeHomePageContextMenu() {
        if (homePageContextMenu != null) {
            homePageContextMenu.close();
        }
    }

    private void closeNavBarContextMenu() {
        if (navBarContextMenu != null) {
            navBarContextMenu.close();
        }
        navBarContextTarget = null;
        navBar.setContextMenuOpen(false);
    }

    private void closeTransientContextMenus() {
        closeGuideEditorContextMenu();
        closeHomePageContextMenu();
        closeNavBarContextMenu();
    }

    private void performHomePageContextMenuAction(GuideScreenContextMenu.ContextMenuAction action) {
        if (action == GuideScreenContextMenu.ContextMenuAction.OPEN_SPECIAL_PAGES) {
            openSpecialPagesFromContextMenu();
        }
    }

    private void performNavBarContextMenuAction(GuideScreenContextMenu.ContextMenuAction action) {
        ContextTarget contextTarget = navBarContextTarget;
        closeNavBarContextMenu();
        if (action == GuideScreenContextMenu.ContextMenuAction.EXPAND_ALL) {
            navBar.expandAll(resolveNavigationTree(), bookmarkState);
            return;
        }
        if (action == GuideScreenContextMenu.ContextMenuAction.COLLAPSE_ALL) {
            navBar.collapseAll(resolveNavigationTree(), bookmarkState);
            return;
        }
        if (action == GuideScreenContextMenu.ContextMenuAction.OPEN_SPECIAL_PAGES) {
            openSpecialPagesFromContextMenu(contextTarget);
            return;
        }
        if (action == GuideScreenContextMenu.ContextMenuAction.CREATE_NEW_PAGE) {
            openGuideEditorNewPageFromContextTarget(contextTarget);
            return;
        }
        if (action == GuideScreenContextMenu.ContextMenuAction.OPEN_CONTAINING_FOLDER) {
            openContainingFolderFromContextTarget(contextTarget);
        }
    }

    private void openSpecialPagesFromContextMenu() {
        openSpecialPagesFromContextMenu(null);
    }

    private void openSpecialPagesFromContextMenu(@Nullable ContextTarget contextTarget) {
        MutableGuide activeGuide = resolveGuideForContextTarget(contextTarget);
        if (activeGuide == null) {
            return;
        }
        navigateTo(
            activeGuide.getId(),
            PageAnchor.page(
                MediaWikiPageIds
                    .specialPageId(activeGuide.getDefaultNamespace(), MediaWikiSpecialPageIds.SPECIAL_PAGES)));
    }

    private List<GuideScreenContextMenu.Entry> buildNavBarContextMenuEntries(@Nullable ContextTarget contextTarget) {
        List<GuideScreenContextMenu.Entry> entries = new ArrayList<>();
        entries.add(
            GuideScreenContextMenu.Entry
                .action(GuidebookText.NavBarExpandAll.text(), GuideScreenContextMenu.ContextMenuAction.EXPAND_ALL));
        entries.add(
            GuideScreenContextMenu.Entry
                .action(GuidebookText.NavBarCollapseAll.text(), GuideScreenContextMenu.ContextMenuAction.COLLAPSE_ALL));
        if (contextTarget == null) {
            return entries;
        }
        entries.add(
            GuideScreenContextMenu.Entry.action(
                GuidebookText.NavBarSpecialPages.text(),
                GuideScreenContextMenu.ContextMenuAction.OPEN_SPECIAL_PAGES));
        if (GuideScreenEditorState.isEnabled()) {
            entries.add(
                GuideScreenContextMenu.Entry.action(
                    GuidebookText.GuideEditorNewPage.text(),
                    GuideScreenContextMenu.ContextMenuAction.CREATE_NEW_PAGE));
        }
        if (resolveContextSourceFile(contextTarget) != null) {
            entries.add(
                GuideScreenContextMenu.Entry.action(
                    GuidebookText.GuideEditorOpenContainingFolder.text(),
                    GuideScreenContextMenu.ContextMenuAction.OPEN_CONTAINING_FOLDER));
        }
        return entries;
    }

    private boolean handleHomePageContextMenuClick(int mouseX, int mouseY, int button) {
        if (homePageContextMenu == null || !homePageContextMenu.isOpen()) {
            return false;
        }
        if (button == 1 && tryOpenGuideEditorTextContextMenu(mouseX, mouseY)) {
            return true;
        }
        if (button == 1 && navBar.contains(mouseX, mouseY)) {
            ContextTarget contextTarget = navBar.getContextTarget(mouseX, mouseY);
            openNavBarContextMenu(mouseX, mouseY, contextTarget);
            return true;
        }
        boolean handled = homePageContextMenu.mouseClicked(
            mouseX,
            mouseY,
            button,
            this::performHomePageContextMenuAction,
            fontRendererObj,
            width,
            height);
        if (!homePageContextMenu.isOpen()) {
            closeHomePageContextMenu();
        }
        return handled;
    }

    private boolean handleNavBarContextMenuClick(int mouseX, int mouseY, int button) {
        if (navBarContextMenu == null || !navBarContextMenu.isOpen()) {
            return false;
        }
        if (button == 1 && handleHomePageToolbarRightClick(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 1 && handleGuideEditorToolbarRightClick(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 1 && tryOpenGuideEditorTextContextMenu(mouseX, mouseY)) {
            return true;
        }
        if (button == 1 && navBar.contains(mouseX, mouseY)) {
            ContextTarget contextTarget = navBar.getContextTarget(mouseX, mouseY);
            openNavBarContextMenu(mouseX, mouseY, contextTarget);
            return true;
        }
        boolean handled = navBarContextMenu
            .mouseClicked(mouseX, mouseY, button, this::performNavBarContextMenuAction, fontRendererObj, width, height);
        if (!navBarContextMenu.isOpen()) {
            closeNavBarContextMenu();
        }
        return handled;
    }

    private boolean tryOpenGuideEditorTextContextMenu(int mouseX, int mouseY) {
        if (!isGuideEditorActive() || guideEditorTextArea == null || GuideScreenNeiBridge.isDraggingItem()) {
            return false;
        }
        if (!isInsideGuideEditorContent(mouseX, mouseY) || !guideEditorTextArea.contains(mouseX, mouseY)) {
            return false;
        }
        guideEditorTextArea.setFocused(true);
        openGuideEditorContextMenu(mouseX, mouseY);
        return true;
    }

    private void openGuideEditorNewPageFromContextTarget(@Nullable ContextTarget contextTarget) {
        MutableGuide targetGuide = resolveGuideForContextTarget(contextTarget);
        ParsedGuidePage templatePage = resolveTemplatePageForContextTarget(targetGuide, contextTarget);
        if (targetGuide == null || templatePage == null) {
            createGuideEditorPage();
            return;
        }
        boolean omitParent = false;
        String overridePath = resolveGuideEditorNewPageDirectorySeed(contextTarget);
        if (overridePath == null) {
            createGuideEditorPage(targetGuide, templatePage, GuideScreenEditorState.getNewPagePath(), omitParent);
            return;
        }
        createGuideEditorPage(targetGuide, templatePage, overridePath, omitParent);
    }

    private void openContainingFolderFromContextTarget(@Nullable ContextTarget contextTarget) {
        Path openTarget = resolveContextOpenTarget(contextTarget);
        if (openTarget == null) {
            return;
        }
        openPathTarget(openTarget);
    }

    @Nullable
    private String resolveGuideEditorNewPageDirectorySeed(@Nullable ContextTarget contextTarget) {
        Path sourceFile = resolveContextSourceFile(contextTarget);
        if (sourceFile == null) {
            return null;
        }
        if (sourceFile.getParent() == null) {
            return null;
        }
        String relative = resolveGuideRelativePageDirectory(contextTarget);
        if (relative == null || relative.isEmpty()) {
            return null;
        }
        return relative.endsWith("/") ? relative + "NewGuide.md" : relative + "/NewGuide.md";
    }

    @Nullable
    private String resolveGuideRelativePageDirectory(@Nullable ContextTarget contextTarget) {
        if (contextTarget == null || contextTarget.guideId() == null || contextTarget.pageId() == null) {
            return null;
        }
        String pagePath = contextTarget.pageId()
            .getResourcePath()
            .replace('\\', '/');
        int slash = pagePath.lastIndexOf('/');
        if (slash < 0) {
            return "";
        }
        return pagePath.substring(0, slash);
    }

    @Nullable
    private Path resolveContextSourceFile(@Nullable ContextTarget contextTarget) {
        if (contextTarget == null || contextTarget.guideId() == null || contextTarget.pageId() == null) {
            return null;
        }
        MutableGuide targetGuide = GuideRegistry.getById(contextTarget.guideId());
        if (targetGuide == null) {
            return null;
        }
        ParsedGuidePage parsedPage = targetGuide.getParsedPage(contextTarget.pageId());
        if (parsedPage == null) {
            return null;
        }
        String language = parsedPage.getLanguage();
        Path writablePath = guideEditorFileStore.resolvePagePath(targetGuide, contextTarget.pageId(), language);
        if (Files.isRegularFile(writablePath)) {
            return writablePath;
        }
        Path resolvedPackFile = resolveContextResourcePackFile(targetGuide, contextTarget.pageId(), language);
        if (resolvedPackFile != null && Files.isRegularFile(resolvedPackFile)) {
            return resolvedPackFile;
        }
        return targetGuide.getDevelopmentSourcePath(contextTarget.pageId());
    }

    @Nullable
    private Path resolveContextOpenTarget(@Nullable ContextTarget contextTarget) {
        if (contextTarget == null || contextTarget.guideId() == null || contextTarget.pageId() == null) {
            return null;
        }
        MutableGuide targetGuide = GuideRegistry.getById(contextTarget.guideId());
        if (targetGuide == null) {
            return null;
        }
        ParsedGuidePage parsedPage = targetGuide.getParsedPage(contextTarget.pageId());
        if (parsedPage == null) {
            return null;
        }
        String language = parsedPage.getLanguage();
        Path writablePath = guideEditorFileStore.resolvePagePath(targetGuide, contextTarget.pageId(), language);
        if (Files.isRegularFile(writablePath)) {
            Path parent = writablePath.getParent();
            return parent != null && Files.isDirectory(parent) ? parent : null;
        }

        Path developmentSourcePath = targetGuide.getDevelopmentSourcePath(contextTarget.pageId());
        if (developmentSourcePath != null) {
            Path parent = developmentSourcePath.getParent();
            return parent != null && Files.isDirectory(parent) ? parent : null;
        }

        Path resourcePackPath = resolveContextResourcePackPath(targetGuide, contextTarget.pageId(), language);
        if (resourcePackPath == null) {
            return null;
        }
        if (Files.isDirectory(resourcePackPath)) {
            return resourcePackPath;
        }
        return Files.exists(resourcePackPath) ? resourcePackPath : null;
    }

    @Nullable
    private Path resolveContextResourcePackFile(MutableGuide targetGuide, ResourceLocation pageId, String language) {
        Path resourcePackPath = resolveContextResourcePackPath(targetGuide, pageId, language);
        if (resourcePackPath == null || Files.isDirectory(resourcePackPath)) {
            return null;
        }
        return resourcePackPath;
    }

    @Nullable
    private Path resolveContextResourcePackPath(MutableGuide targetGuide, ResourceLocation pageId, String language) {
        GuidePageResourceSelector.SelectedPack selected = resolveContextSelectedResource(targetGuide, pageId, language);
        if (selected == null) {
            return null;
        }
        var resourcePackFile = DataDrivenGuideLoader.getResourcePackFile(selected.pack());
        if (resourcePackFile == null) {
            return null;
        }
        Path packPath = resourcePackFile.toPath()
            .toAbsolutePath()
            .normalize();
        if (!Files.isDirectory(packPath)) {
            return packPath;
        }
        return packPath.resolve("assets")
            .resolve(
                selected.sourceId()
                    .getResourceDomain())
            .resolve(
                selected.sourceId()
                    .getResourcePath())
            .toAbsolutePath()
            .normalize();
    }

    @Nullable
    private IResourcePack resolveContextResourcePack(MutableGuide targetGuide, ResourceLocation pageId,
        String language) {
        GuidePageResourceSelector.SelectedPack selected = resolveContextSelectedResource(targetGuide, pageId, language);
        return selected != null ? selected.pack() : null;
    }

    private ResourceLocation resolveGuidePageSourceId(MutableGuide targetGuide, ResourceLocation pageId,
        String language) {
        String normalizedLanguage = LangUtil
            .normalizeLanguage(language != null ? language : targetGuide.getDefaultLanguage());
        return new ResourceLocation(
            targetGuide.getDefaultNamespace(),
            targetGuide.getContentRootFolder() + "/_" + normalizedLanguage + "/" + pageId.getResourcePath());
    }

    @Nullable
    private GuidePageResourceSelector.SelectedPack resolveContextSelectedResource(MutableGuide targetGuide,
        ResourceLocation pageId, String language) {
        ResourceLocation localizedSourceId = resolveGuidePageSourceId(targetGuide, pageId, language);
        ResourceLocation defaultSourceId = language != null && !language.equals(targetGuide.getDefaultLanguage())
            ? resolveGuidePageSourceId(targetGuide, pageId, targetGuide.getDefaultLanguage())
            : null;
        ResourceLocation rawSourceId = new ResourceLocation(
            targetGuide.getDefaultNamespace(),
            targetGuide.getContentRootFolder() + "/" + pageId.getResourcePath());
        return GuidePageResourceSelector.selectFirstPresent(
            DataDrivenGuideLoader.getActiveResourcePacks(),
            localizedSourceId,
            defaultSourceId,
            rawSourceId);
    }

    @Nullable
    private MutableGuide resolveGuideForContextTarget(@Nullable ContextTarget contextTarget) {
        if (contextTarget != null && contextTarget.guideId() != null) {
            MutableGuide targetGuide = GuideRegistry.getById(contextTarget.guideId());
            if (targetGuide != null) {
                return targetGuide;
            }
        }
        MutableGuide activeGuide = getCurrentGuide();
        if (activeGuide == null && currentRoute != null && currentRoute.guideId() != null) {
            activeGuide = GuideRegistry.getById(currentRoute.guideId());
        }
        if (activeGuide == null) {
            for (MutableGuide candidate : GuideRegistry.getAll()) {
                activeGuide = candidate;
                break;
            }
        }
        return activeGuide;
    }

    @Nullable
    private ParsedGuidePage resolveTemplatePageForContextTarget(@Nullable MutableGuide targetGuide,
        @Nullable ContextTarget contextTarget) {
        if (targetGuide == null) {
            return null;
        }
        if (contextTarget != null && contextTarget.pageId() != null) {
            ParsedGuidePage contextPage = targetGuide.getParsedPage(contextTarget.pageId());
            if (contextPage != null) {
                return contextPage;
            }
        }
        return resolveGuideEditorTemplatePage(targetGuide);
    }

    private void openDirectory(Path directory) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop()
                .isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop()
                    .open(directory.toFile());
                return;
            }
        } catch (Exception e) {
            GuideDebugLog.warnAlways("Failed to open guide directory {}", directory, e);
        }
        tryOpenDirectoryWithCommand(directory);
    }

    private void openPathTarget(Path pathTarget) {
        if (Files.isDirectory(pathTarget)) {
            openDirectory(pathTarget);
            return;
        }
        revealFileTarget(pathTarget);
    }

    private void revealFileTarget(Path fileTarget) {
        if (!Files.exists(fileTarget)) {
            return;
        }
        String osName = System.getProperty("os.name", "")
            .toLowerCase(Locale.ROOT);
        List<String> command = null;
        String targetPath = fileTarget.toAbsolutePath()
            .toString();
        if (osName.contains("win")) {
            command = new ArrayList<>();
            command.add("explorer");
            command.add("/select," + targetPath);
        } else if (osName.contains("mac")) {
            command = new ArrayList<>();
            command.add("open");
            command.add("-R");
            command.add(targetPath);
        }
        if (command != null) {
            try {
                new ProcessBuilder(command).start();
                return;
            } catch (Exception e) {
                GuideDebugLog.warnAlways("Failed to reveal guide file {}", fileTarget, e);
            }
        }
        Path parent = fileTarget.getParent();
        if (parent != null && Files.isDirectory(parent)) {
            openDirectory(parent);
            return;
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop()
                .isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop()
                    .open(fileTarget.toFile());
            }
        } catch (Exception e) {
            GuideDebugLog.warnAlways("Failed to open guide file {}", fileTarget, e);
        }
    }

    private void tryOpenDirectoryWithCommand(Path directory) {
        String osName = System.getProperty("os.name", "")
            .toLowerCase(Locale.ROOT);
        List<String> command = null;
        String directoryPath = directory.toAbsolutePath()
            .toString();
        if (osName.contains("win")) {
            command = new ArrayList<>();
            command.add("explorer");
            command.add(directoryPath);
        } else if (osName.contains("mac")) {
            command = new ArrayList<>();
            command.add("open");
            command.add(directoryPath);
        } else if (osName.contains("nux") || osName.contains("nix") || osName.contains("aix")) {
            command = new ArrayList<>();
            command.add("xdg-open");
            command.add(directoryPath);
        }
        if (command == null) {
            return;
        }
        try {
            new ProcessBuilder(command).start();
        } catch (Exception e) {
            GuideDebugLog.warnAlways("Failed to open guide directory {}", directory, e);
        }
    }

    private boolean consumeCustomClickSound(DocumentInteractionSnapshot hit) {
        for (var fc : interactiveFlowTargets(hit)) {
            if (fc instanceof LytFlowLink link && link.consumePlayedCustomClickSound()) {
                return true;
            }
        }
        return false;
    }

    private boolean activateDocumentInteraction(DocumentInteractionState interaction, int button) {
        var hit = interaction.hit;
        if (hit == null) {
            return false;
        }
        boolean handled = false;
        for (var fc : interactiveFlowTargets(hit)) {
            if (fc instanceof InteractiveElement ie) {
                handled = ie.mouseClicked(this, interaction.docX, interaction.docY, button, false);
                if (handled) {
                    break;
                }
            }
        }
        if (!handled) {
            for (LytNode current = hit.node(); current != null && !handled; current = current.getParent()) {
                if (current instanceof InteractiveElement ie) {
                    handled = ie.mouseClicked(this, interaction.docX, interaction.docY, button, false);
                }
            }
        }
        if (handled) {
            return true;
        }
        return startDocumentInteractionDrag(
            interaction,
            hit,
            interaction.docX,
            interaction.docY,
            interaction.mouseX,
            interaction.mouseY,
            button);
    }

    private boolean startDocumentInteractionDrag(DocumentInteractionState interaction, DocumentInteractionSnapshot hit,
        int docX, int docY, int mouseX, int mouseY, int button) {
        if (button != 0 && button != 1) {
            return false;
        }
        LytGuidebookScene scene = interaction != null ? interaction.scene : findSceneAncestor(hit.node());
        if (tryStartSceneDragInteraction(interaction, scene, mouseX, mouseY, button)) {
            return true;
        }
        for (LytNode current = hit.node(); current != null; current = current.getParent()) {
            if (current instanceof DocumentDragTarget dragTarget && dragTarget.beginDrag(docX, docY, button)) {
                activeDocumentDragTarget = dragTarget;
                return true;
            }
        }
        if (scene == null) {
            return false;
        }
        activeScene = scene;
        scene.startDrag(mouseX, mouseY, button);
        return true;
    }

    private boolean tryStartSceneDragInteraction(@Nullable DocumentInteractionState interaction,
        @Nullable LytGuidebookScene scene, int mouseX, int mouseY, int button) {
        if (scene == null || !scene.isInteractive() || !scene.containsSceneInteractiveTarget(mouseX, mouseY)) {
            return false;
        }
        if (button == 0) {
            var sceneButtonHit = interaction != null ? interaction.sceneButtonHit : null;
            if (sceneButtonHit != null && sceneButtonHit.scene == scene) {
                scene.activateSceneButton(sceneButtonHit.role);
                mc.getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                return true;
            }
        }
        activeScene = scene;
        scene.startDrag(mouseX, mouseY, button);
        return true;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (autocompleteController.handleMouseDragged(mouseX, mouseY, clickedMouseButton)) {
            return;
        }
        if (handleNavigationResize(mouseX, clickedMouseButton)) {
            return;
        }
        if (navBar.dragScrollbar(mouseY, clickedMouseButton)) {
            return;
        }
        if (GuideScreenNeiBridge.mouseDragged(this, mouseX, mouseY, clickedMouseButton, timeSinceLastClick)) {
            return;
        }
        if (navBarContextMenu != null && navBarContextMenu.isOpen()) {
            if (navBarContextMenu
                .mouseDragged(mouseX, mouseY, clickedMouseButton, this.width, this.height, fontRendererObj)) {
                return;
            }
            return;
        }
        if (homePageContextMenu != null && homePageContextMenu.isOpen()) {
            if (homePageContextMenu
                .mouseDragged(mouseX, mouseY, clickedMouseButton, this.width, this.height, fontRendererObj)) {
                return;
            }
            return;
        }
        if (isExactHomeRoute() && homePageController.mouseDragged(mouseX, mouseY)) {
            return;
        }
        if (handleGuideEditorMouseDragged(mouseX, mouseY, clickedMouseButton)) {
            return;
        }
        if (draggingScrollbar) {
            updateScrollFromMouseY(mouseY);
            return;
        }
        if (activeDocumentDragTarget != null) {
            int[] docPoint = screenToDocumentPoint(mouseX, mouseY);
            activeDocumentDragTarget.dragTo(docPoint[0], docPoint[1]);
            return;
        }
        if (activeScene != null) {
            activeScene.drag(mouseX, mouseY);
            return;
        }
        if (draggingDocument) {
            int deltaY = mouseY - dragLastMouseY;
            dragLastMouseY = mouseY;
            scrollY -= deltaY;
            clampScroll();
            return;
        }
        if (mc.thePlayer != null) super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int state) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (autocompleteController.handleMouseReleased(state)) {
            return;
        }
        if (state == 0) {
            handleNavigationResize(mouseX, state);
        }
        if (navBar.releaseResize(state)) {
            ModConfig.save();
            return;
        }
        if (navBar.releaseScrollbar(state)) {
            return;
        }
        if (state != -1 && GuideScreenNeiBridge.handleItemDrop(this, mouseX, mouseY)) {
            return;
        }
        if (state != -1 && GuideScreenNeiBridge.mouseReleased(this, mouseX, mouseY, state)) {
            return;
        }
        if (navBarContextMenu != null && navBarContextMenu.isOpen()) {
            navBarContextMenu.mouseReleased(state);
            return;
        }
        if (homePageContextMenu != null && homePageContextMenu.isOpen()) {
            homePageContextMenu.mouseReleased(state);
            return;
        }
        if (handleGuideEditorMouseReleased(mouseX, mouseY, state)) {
            return;
        }
        if (isExactHomeRoute() && state == 0) {
            var sections = homePageDataBuilder.build(bookmarkState, homeHistory);
            var layout = HomePageLayout.compute(contentX, contentY, contentW, contentH, homeLogoWidth, homeLogoHeight);
            var target = homePageController.mouseReleased(sections, layout, mouseX, mouseY);
            if (target != null) {
                navigateTo(target.guideId(), target.anchor());
            }
            return;
        }
        if (draggingScrollbar && state != -1) {
            draggingScrollbar = false;
            return;
        }
        if (activeDocumentDragTarget != null && state != -1) {
            activeDocumentDragTarget.endDrag();
            activeDocumentDragTarget = null;
            return;
        }
        if (activeScene != null && state != -1) {
            activeScene.endDrag();
            activeScene = null;
            return;
        }
        if (draggingDocument && state != -1) {
            draggingDocument = false;
        }
    }

    @Nullable
    private LytGuidebookScene sceneAt(int mouseX, int mouseY) {
        var interaction = getActiveInteractionState(mouseX, mouseY);
        return interaction != null ? interaction.scene : null;
    }

    public static SceneButtonHit findSceneButtonHit(LytNode node, int mouseX, int mouseY) {
        if (node instanceof LytGuidebookScene scene && scene.isInteractive()) {
            var role = scene.sceneButtonAt(mouseX, mouseY);
            if (role != null) {
                return new SceneButtonHit(scene, role);
            }
            role = scene.ponderButtonAt(mouseX, mouseY);
            if (role != null) {
                return new SceneButtonHit(scene, role);
            }
        }
        var children = node.getChildren();
        if (children != null) {
            for (var c : children) {
                var r = findSceneButtonHit(c, mouseX, mouseY);
                if (r != null) return r;
            }
        }
        return null;
    }

    @Nullable
    public static LytGuidebookScene findSceneAncestor(@Nullable LytNode node) {
        var cur = node;
        while (cur != null) {
            if (cur instanceof LytGuidebookScene scene) return scene;
            cur = cur.getParent();
        }
        return null;
    }

    private void updateSceneHover(int mouseX, int mouseY) {
        var interaction = getDocumentInteractionState(mouseX, mouseY);
        LytGuidebookScene scene = interaction != null ? interaction.scene : null;
        // updateHoveredScene clears a previous scene on transitions. Clearing every frame would also
        // invalidate the scene's camera/world-aware ray-pick cache while the cursor is stationary.
        updateHoveredScene(scene, mouseX, mouseY);
    }

    private void updateHoveredScene(@Nullable LytGuidebookScene scene, int mouseX, int mouseY) {
        if (hoveredScene != scene) {
            clearHoveredScene();
        }
        if (scene != null) {
            hoveredScene = scene;
            scene.updateSoundHover(mouseX, mouseY);
            if (scene.containsBottomControlSlider(mouseX, mouseY)) {
                scene.clearAnnotationHover();
                scene.setHoveredStructureLibHatch(null);
                scene.setHoveredBlock(null);
                scene.setHoveredEntity(null);
                return;
            }
            var ann = scene.updateAnnotationHover(mouseX, mouseY);
            if (ann != null) {
                scene.setHoveredStructureLibHatch(null);
                scene.setHoveredBlock(null);
                scene.setHoveredEntity(null);
                return;
            }
            scene.setHoveredStructureLibHatch(scene.pickStructureLibHatch(mouseX, mouseY));
            scene.updateHoveredSceneTarget(mouseX, mouseY);
        }
    }

    private void clearHoveredScene() {
        if (hoveredScene != null) {
            hoveredScene.setHoveredStructureLibHatch(null);
            hoveredScene.setHoveredBlock(null);
            hoveredScene.setHoveredEntity(null);
            hoveredScene.clearAnnotationHover();
            hoveredScene = null;
        }
    }

    @Nullable
    private DocumentInteractionState getDocumentInteractionState(int mouseX, int mouseY) {
        var activeDocument = getActiveDocument();
        if (activeDocument == null || !isInsideDocument(mouseX, mouseY)) {
            return null;
        }
        if (!activeDocument.hasLayout()) {
            cachedInteractionState = null;
            return null;
        }
        var interaction = cachedInteractionState;
        if (interaction != null && interaction.matches(
            activeDocument,
            mouseX,
            mouseY,
            contentX,
            getDocumentRenderY(activeDocument),
            contentW,
            getDocumentViewportHeight(),
            Math.round(visualScrollY))) {
            return interaction;
        }
        int docX = Math.round((mouseX - contentX) / currentZoom);
        int docY = Math.round((mouseY - getDocumentRenderY(activeDocument)) / currentZoom) + Math.round(visualScrollY);
        var hit = activeDocument.pick(docX, docY);
        var scene = hit != null ? findSceneAncestor(hit.node()) : null;
        SceneButtonHit sceneButtonHit = null;
        if (scene != null) {
            var role = scene.sceneButtonAt(mouseX, mouseY);
            if (role != null) {
                sceneButtonHit = new SceneButtonHit(scene, role);
            }
        } else {
            sceneButtonHit = findSceneButtonHit(activeDocument, mouseX, mouseY);
            if (sceneButtonHit != null) {
                scene = sceneButtonHit.scene;
            }
        }
        if (scene != null && !scene.containsSceneInteractiveTarget(mouseX, mouseY)) {
            scene = null;
        }
        interaction = new DocumentInteractionState(
            activeDocument,
            mouseX,
            mouseY,
            contentX,
            getDocumentRenderY(activeDocument),
            contentW,
            getDocumentViewportHeight(),
            Math.round(visualScrollY),
            contentX,
            getDocumentViewportY(),
            contentW,
            getDocumentViewportHeight(),
            docX,
            docY,
            hit,
            scene,
            sceneButtonHit);
        cachedInteractionState = interaction;
        return interaction;
    }

    @Nullable
    private SceneButtonHit getSceneButtonHit(int mouseX, int mouseY) {
        var interaction = getActiveInteractionState(mouseX, mouseY);
        return interaction != null ? interaction.sceneButtonHit : null;
    }

    private void clearInteractionState() {
        clearHoveredScene();
        if (activeDocumentDragTarget != null) {
            activeDocumentDragTarget.endDrag();
            activeDocumentDragTarget = null;
        }
        draggingDocument = false;
        guideEditorDraggingDivider = false;
        guideEditorDraggingPreviewScrollbar = false;
        guideEditorPreviewScrollbarGrabOffset = 0;
        guideEditorDividerHoverStartedAtMillis = 0L;
        if (document != null) {
            document.setHoveredElement(null);
        }
        if (guideEditorPreviewPage != null && guideEditorPreviewPage.document() != null) {
            guideEditorPreviewPage.document()
                .setHoveredElement(null);
        }
        if (searchDocument != null && searchDocument != document) {
            searchDocument.setHoveredElement(null);
        }
        cachedInteractionState = null;
        cachedGuideEditorPreviewInteractionState = null;
    }

    private int[] screenToDocumentPoint(int mouseX, int mouseY) {
        var activeDocument = getActiveDocument();
        if (activeDocument == null) {
            return new int[] { Math.round((mouseX - contentX) / currentZoom),
                Math.round((mouseY - getDocumentViewportY()) / currentZoom) + Math.round(visualScrollY) };
        }
        return new int[] { Math.round((mouseX - contentX) / currentZoom),
            Math.round((mouseY - getDocumentRenderY(activeDocument)) / currentZoom) + Math.round(visualScrollY) };
    }

    private int[] screenToActiveDocumentPoint(int mouseX, int mouseY) {
        if (isGuideEditorActive() && isInsideGuideEditorPreview(mouseX, mouseY)) {
            return new int[] { mouseX - getGuideEditorPreviewX(),
                mouseY - getGuideEditorContentTop() + guideEditorPreviewScrollY };
        }
        return screenToDocumentPoint(mouseX, mouseY);
    }

    @Nullable
    public static String blockDisplayName(LytGuidebookScene scene, int x, int y, int z) {
        try {
            var hoveredHit = scene.getHoveredBlockHitResult();
            if (hoveredHit != null && hoveredHit.blockX == x && hoveredHit.blockY == y && hoveredHit.blockZ == z) {
                return GuideBlockDisplayResolver.resolveDisplayName(scene.getLevel(), x, y, z, hoveredHit);
            }
            return GuideBlockDisplayResolver.resolveDisplayName(scene.getLevel(), x, y, z);
        } catch (Throwable t) {
            return null;
        }
    }

    @Nullable
    public static ItemStack blockDisplayStack(LytGuidebookScene scene, int x, int y, int z) {
        try {
            var hoveredHit = scene.getHoveredBlockHitResult();
            if (hoveredHit != null && hoveredHit.blockX == x && hoveredHit.blockY == y && hoveredHit.blockZ == z) {
                return GuideBlockDisplayResolver.resolveDisplayStack(scene.getLevel(), x, y, z, hoveredHit);
            }
            return GuideBlockDisplayResolver.resolveDisplayStack(scene.getLevel(), x, y, z);
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean isShiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (handleDebugHudToggleKey(keyCode)) return;
        if (navBar.handleSearchKey(typedChar, keyCode, bookmarkState)) return;
        if (!isFocusedTextInputReadyForCommittedCharacter() && GuideScreenNeiBridge.keyTyped(this, typedChar, keyCode))
            return;
        if (handleSearchFieldKey(typedChar, keyCode)) return;
        if (handleSpecialSearchFieldKey(typedChar, keyCode)) return;
        if (handleGuideEditorKey(typedChar, keyCode)) return;
        if (!isFocusedTextInputReadyForCommittedCharacter()
            && GuideScreenNeiBridge.keyTypedForHoveredGuideItem(this, typedChar, keyCode)) return;
        if (keyCode == Keyboard.KEY_BACK) {
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (navBarContextMenu != null && navBarContextMenu.isOpen()) {
                closeNavBarContextMenu();
                return;
            }
            if (homePageContextMenu != null && homePageContextMenu.isOpen()) {
                closeHomePageContextMenu();
                return;
            }
            if (guideEditorContextMenu != null && guideEditorContextMenu.isOpen()) {
                closeGuideEditorContextMenu();
                return;
            }
            close();
            return;
        }
        if (keyCode == Keyboard.KEY_HOME) {
            scrollY = 0;
            snapVisualScrollToTarget();
            return;
        }
        if (keyCode == Keyboard.KEY_END) {
            scrollY = getMaxScroll();
            return;
        }
        if (keyCode == Keyboard.KEY_PRIOR) { // PageUp
            scrollY -= Math.max(1, getDocumentViewportHeight() - 20);
            clampScroll();
            return;
        }
        if (keyCode == Keyboard.KEY_NEXT) { // PageDown
            scrollY += Math.max(1, getDocumentViewportHeight() - 20);
            clampScroll();
            return;
        }
        if (mc.thePlayer == null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                mc.displayGuiScreen(null);
            }
            return;
        }
        if (mc.thePlayer != null) super.keyTyped(typedChar, keyCode);
    }

    private boolean handleDebugHudToggleKey(int keyCode) {
        if (debugOverlay.handleKeyPress((char) 0, keyCode)) {
            return true;
        }
        if (keyCode != Keyboard.KEY_F3 || !ModConfig.debug.enableDebugMode || mc == null || mc.gameSettings == null) {
            return false;
        }
        mc.gameSettings.showDebugInfo = !mc.gameSettings.showDebugInfo;
        return true;
    }

    private boolean isInsideDocument(int mouseX, int mouseY) {
        if (isInsideSpecialSearchField(mouseX, mouseY)) {
            return false;
        }
        int documentY = getDocumentViewportY();
        int documentH = getDocumentViewportHeight();
        return mouseX >= contentX && mouseX < contentX + contentW
            && mouseY >= documentY
            && mouseY < documentY + documentH;
    }

    @Override
    public void navigateTo(PageAnchor anchor) {
        if (tryOpenDirectSpecialPage(anchor)) {
            return;
        }
        if (anchor == null || anchor.equals(currentAnchor) && hasContentRoute()) return;
        ResourceLocation guideId = currentRoute != null && currentRoute.isContent() ? currentRoute.guideId() : null;
        if (guideId == null) {
            return;
        }
        confirmGuideEditorDirtyBefore(() -> {
            suppressGuideEditorTextFocusUntilGuideHotkeyRelease();
            rememberCurrentContentStateIfEligible();
            restoreViewState(GuideScreenViewState.of(GuideScreenRoute.content(guideId, anchor), 0), false);
        });
    }

    @Override
    public void navigateTo(ResourceLocation guideId, PageAnchor anchor) {
        if (guideId == null || guide != null && guideId.equals(guide.getId())) {
            navigateTo(anchor);
            return;
        }
        if (anchor == null) {
            return;
        }
        if (tryOpenDirectSpecialPage(anchor)) {
            return;
        }
        confirmGuideEditorDirtyBefore(() -> {
            suppressGuideEditorTextFocusUntilGuideHotkeyRelease();
            rememberCurrentContentStateIfEligible();
            rememberNavigationState();
            Set<NavigationNode.Key> carryOver = navBar.getExpandedNodeKeysSnapshot();
            restoreViewState(GuideScreenViewState.of(GuideScreenRoute.content(guideId, anchor), 0), false);
            navBar.activateGuide(
                guideId,
                navigationState.recallNavigationState(guideId),
                resolveNavigationTree(),
                bookmarkState,
                anchor.pageId(),
                carryOver);
        });
    }

    private boolean tryOpenDirectSpecialPage(@Nullable PageAnchor anchor) {
        if (anchor == null || anchor.pageId() == null || !MediaWikiPageIds.isSpecialPage(anchor.pageId())) {
            return false;
        }
        String specialName = MediaWikiPageIds.specialPageName(anchor.pageId());
        if (!MediaWikiSpecialPageIds.DOWNLOAD_GUIDENH_EXTENSION.equalsIgnoreCase(specialName)) {
            return false;
        }
        var definition = MediaWikiSpecialCatalog.findByName(specialName);
        if (definition == null || definition.externalUrl() == null
            || definition.externalUrl()
                .trim()
                .isEmpty()) {
            return false;
        }
        openExternalUrl(MediaWikiExternalLinkSupport.resolveExternalUri(definition.externalUrl()));
        return true;
    }

    @Override
    public void close() {
        if (!guideEditorCloseConfirmed && guideEditorDirty && isGuideEditorActive()) {
            confirmGuideEditorDirtyBefore(() -> {
                guideEditorCloseConfirmed = true;
                close();
            });
            return;
        }
        guideEditorCloseConfirmed = true;
        rememberCurrentContentStateIfEligible();
        GuideSoundPlayback.stopAll();
        mc.displayGuiScreen(parentScreen);
        if (mc.currentScreen == null) {
            mc.setIngameFocus();
        }
    }

    @Override
    public void onGuiClosed() {
        autocompleteController.handleMouseReleased(0);
        OpenGuideHotkey.resetResourceHover();
        if (navBar.releaseResize(0)) {
            ModConfig.save();
        }
        navBar.releaseScrollbar(0);
        GuideSoundPlayback.stopAll();
        if (guideEditorCloseConfirmed && GuideScreenEditorState.isAutosaveEnabled() && guideEditorDirty) {
            saveGuideEditorDraft();
        }
        Keyboard.enableRepeatEvents(false);
        if (temporaryScreenChangeExpected) {
            temporaryScreenChangeExpected = false;
            return;
        }
        rememberNavigationState();
        releaseCurrentPageRuntime();
        releaseGuideEditorPreviewRuntime();
        document = null;
        layoutDocument = null;
        currentPage = null;
        activeScene = null;
        activeDocumentDragTarget = null;
        hoveredScene = null;
        searchDocument = null;
        cachedInteractionState = null;
        cachedViewportRect = null;
        cachedScissorRect = null;
        cachedContentTooltipViewport = null;
        cachedTitleViewport = null;
        cachedBottomBarText = null;
        cachedBottomBarPage = null;
        registeredSceneLabels.clear();
        resetPendingSceneRegistrations();
        guideEditorPreviewPage = null;
        guideEditorScrollMap = null;
        guideEditorDraftPage = null;
        guideEditorDraftSource = null;
        guideEditorSavedSource = null;
        guideEditorExternalFileCheckEnabled = false;
        closeTransientContextMenus();
        homePageContextMenu = null;
        navBarContextMenu = null;
        navBarContextTarget = null;
        guideEditorTextArea = null;
        guideEditorContextMenu = null;
        cachedGuideEditorPreviewInteractionState = null;
    }

    @Override
    public void openExternalUrl(URI uri) {
        if (ModConfig.ui.confirmExternalLinks) {
            pendingExternalUri = uri;
            prepareForTemporaryScreenChange();
            mc.displayGuiScreen(createExternalLinkConfirmScreen(uri));
            return;
        }

        browseExternalUrl(uri);
    }

    @Override
    public boolean copyCodeBlock(String text) {
        try {
            codeBlockClipboardService.copy(text);
            return true;
        } catch (Exception e) {
            GuideDebugLog.error("Failed to copy code block", e);
            return false;
        }
    }

    @Override
    public boolean isCodeBlockWheelInteractionBlocked() {
        return isSceneWheelInteractionBlocked(System.currentTimeMillis());
    }

    private void browseExternalUrl(URI uri) {
        try {
            Desktop.getDesktop()
                .browse(uri);
        } catch (Exception e) {
            GuideDebugLog.warnAlways("Failed to open external guide link {}", uri, e);
        }
    }

    private GuiConfirmOpenLink createExternalLinkConfirmScreen(URI uri) {
        return new GuiConfirmOpenLink(this, uri.toString(), EXTERNAL_LINK_CONFIRM_ID, false) {

            @Override
            protected void keyTyped(char typedChar, int keyCode) {
                if (keyCode == Keyboard.KEY_ESCAPE) {
                    GuideScreen.this.confirmClicked(false, EXTERNAL_LINK_CONFIRM_ID);
                    return;
                }
                super.keyTyped(typedChar, keyCode);
            }
        };
    }

    private boolean isSearchPage() {
        return GuideSearchPage.isSearchAnchor(currentAnchor);
    }

    private boolean isSpecialPage() {
        return currentAnchor != null && currentAnchor.pageId() != null
            && MediaWikiPageIds.isSpecialPage(currentAnchor.pageId());
    }

    private boolean isSpecialPageWithSearchField() {
        if (!isSpecialPage()) {
            return false;
        }
        String specialName = MediaWikiPageIds.specialPageName(currentAnchor.pageId());
        if (specialName == null) {
            return false;
        }
        return !MediaWikiSpecialPageIds.DOWNLOAD_GUIDENH_EXTENSION.equalsIgnoreCase(specialName);
    }

    private boolean isResourceLinksPage() {
        return GuideItemLinksPage.isItemLinksAnchor(currentAnchor)
            || GuideFluidLinksPage.isFluidLinksAnchor(currentAnchor)
            || currentAnchor != null && GuideTargetSelection.PAGE_ID.equals(currentAnchor.pageId());
    }

    private void ensureSearchFields() {
        ensureSearchField();
        ensureSpecialSearchField();
    }

    private void ensureSearchField() {
        if (!isSearchPage()) {
            searchField = null;
            return;
        }
        int fieldX = getSearchToolbarFieldX();
        int fieldY = panelY + SEARCH_TOOLBAR_FIELD_Y_OFFSET;
        int fieldW = getSearchToolbarFieldWidth(fieldX);
        boolean focused = searchField != null && searchField.isFocused();
        String currentText = searchField != null ? searchField.getText()
            : GuideSearchPage.queryFromAnchor(currentAnchor);
        if (searchField == null || searchField.xPosition != fieldX
            || searchField.yPosition != fieldY
            || searchField.width != fieldW) {
            searchField = new GuiTextField(this.fontRendererObj, fieldX, fieldY, fieldW, SEARCH_FIELD_H);
            searchField.setMaxStringLength(SEARCH_MAX_QUERY_LENGTH);
            searchField.setEnableBackgroundDrawing(false);
            searchField.setText(currentText);
            searchField.setFocused(focused || currentText.isEmpty());
        }

        String query = GuideSearchPage.queryFromAnchor(currentAnchor);
        if (!Objects.equals(searchField.getText(), query)) {
            searchField.setText(query);
        }
    }

    private void ensureSpecialSearchField() {
        if (!isSpecialPageWithSearchField()) {
            specialSearchField = null;
            specialSearchFieldBounds = null;
            return;
        }
        int fieldW = getSpecialSearchFieldWidth();
        int fieldX = contentX + Math.max(0, (contentW - fieldW) / 2);
        int fieldY = getDocumentViewportY() + SPECIAL_SEARCH_TOP_MARGIN + SPECIAL_SEARCH_BACKGROUND_PADDING_Y - scrollY;
        int backgroundTop = fieldY - SPECIAL_SEARCH_BACKGROUND_PADDING_Y;
        int backgroundHeight = SEARCH_FIELD_H + SPECIAL_SEARCH_BACKGROUND_PADDING_Y * 2
            + SPECIAL_SEARCH_DIVIDER_GAP
            + SPECIAL_SEARCH_DIVIDER_HEIGHT;
        boolean focused = specialSearchField != null && specialSearchField.isFocused();
        String currentText = specialSearchField != null ? specialSearchField.getText() : queryFromCurrentAnchor();
        if (specialSearchField == null || specialSearchField.xPosition != fieldX
            || specialSearchField.yPosition != fieldY
            || specialSearchField.width != fieldW) {
            specialSearchField = new GuiTextField(this.fontRendererObj, fieldX, fieldY, fieldW, SEARCH_FIELD_H);
            specialSearchField.setMaxStringLength(SEARCH_MAX_QUERY_LENGTH);
            specialSearchField.setEnableBackgroundDrawing(false);
            specialSearchField.setText(currentText);
            specialSearchField.setFocused(focused || currentText.isEmpty());
        }
        specialSearchFieldBounds = clampToDocumentViewport(
            new LytRect(
                fieldX - SPECIAL_SEARCH_BACKGROUND_PADDING_X,
                backgroundTop,
                fieldW + SPECIAL_SEARCH_BACKGROUND_PADDING_X * 2,
                backgroundHeight));

        String query = queryFromCurrentAnchor();
        if (!Objects.equals(specialSearchField.getText(), query)) {
            specialSearchField.setText(query);
        }
    }

    private void syncSearchFieldsToCurrentRoute() {
        syncSearchFieldToCurrentRoute();
        syncSpecialSearchFieldToCurrentRoute();
    }

    private void syncSearchFieldToCurrentRoute() {
        if (!isSearchPage()) {
            searchField = null;
            return;
        }
        ensureSearchField();
        if (searchField == null) {
            return;
        }
        String query = GuideSearchPage.queryFromAnchor(currentAnchor);
        if (!Objects.equals(searchField.getText(), query)) {
            searchField.setText(query);
        }
    }

    private void syncSpecialSearchFieldToCurrentRoute() {
        if (!isSpecialPageWithSearchField()) {
            specialSearchField = null;
            specialSearchFieldBounds = null;
            return;
        }
        ensureSpecialSearchField();
        if (specialSearchField == null) {
            return;
        }
        String query = queryFromCurrentAnchor();
        if (!Objects.equals(specialSearchField.getText(), query)) {
            specialSearchField.setText(query);
        }
    }

    private int getSpecialSearchFieldWidth() {
        int preferredWidth = Math.max(140, Math.round(contentW * (SPECIAL_SEARCH_WIDTH_PERCENT / 100.0f)));
        int maxWidth = Math.max(140, contentW - PANEL_PADDING * 2 - SPECIAL_SEARCH_BACKGROUND_PADDING_X * 2);
        return Math.min(preferredWidth, maxWidth);
    }

    private int getSearchButtonX() {
        return getRightToolbarButtonsLeft();
    }

    private int getSearchToolbarIconX() {
        return panelX + PANEL_PADDING;
    }

    private int getSearchToolbarFieldX() {
        return getSearchToolbarIconX() + (GuideIconButton.WIDTH + TOOLBAR_GAP) * 2;
    }

    private int getSearchToolbarFieldWidth(int fieldX) {
        int fieldRight = getSearchButtonX() - TOOLBAR_GAP;
        if (isGuideEditorActive()) {
            fieldRight = Math.min(fieldRight, getGuideEditorModeButtonsLeft() - TOOLBAR_GAP);
        }
        return Math.max(20, fieldRight - fieldX);
    }

    private int getGuideEditorModeButtonsLeft() {
        return getRightToolbarButtonsLeft() - TOOLBAR_GAP - getModeToolbarWidth();
    }

    protected int getModeToolbarWidth() {
        if (localGuide != null || !GuideScreenEditorState.isEnabled()) {
            return 0;
        }
        if (isHomeRoute()) {
            return getToolbarButtonsWidth(2);
        }
        return getToolbarButtonsWidth(8);
    }

    private int getRightToolbarButtonsLeft() {
        return panelX + panelW - PANEL_PADDING - getToolbarButtonsWidth(getRightToolbarButtonCount());
    }

    private int getRightToolbarButtonCount() {
        int buttons = isSearchPage() ? 4 : 6;
        return localGuide == null ? buttons + 1 : buttons;
    }

    private int getRightToolbarButtonX(int index) {
        return getRightToolbarButtonsLeft() + index * getToolbarButtonStep();
    }

    private int getToolbarButtonsWidth(int buttonCount) {
        if (buttonCount <= 0) {
            return 0;
        }
        return GuideIconButton.WIDTH * buttonCount + TOOLBAR_GAP * (buttonCount - 1);
    }

    private int getToolbarButtonStep() {
        return GuideIconButton.WIDTH + TOOLBAR_GAP;
    }

    private void focusSearchField() {
        ensureSearchFields();
        if (searchField != null) {
            searchField.setFocused(true);
        }
    }

    @Nullable
    private LytDocument getActiveDocument() {
        return isSearchPage() ? searchDocument : document;
    }

    private String queryFromCurrentAnchor() {
        if (isSearchPage()) {
            return GuideSearchPage.queryFromAnchor(currentAnchor);
        }
        if (isSpecialPage()) {
            return currentAnchor != null && currentAnchor.anchor() != null ? currentAnchor.anchor() : "";
        }
        return "";
    }

    private void rebuildSearchDocumentIfNeeded(boolean force) {
        if (!isSearchPage()) {
            return;
        }

        String query = GuideSearchPage.queryFromAnchor(currentAnchor);
        if (!force && System.nanoTime() < searchDocumentRebuildAfterNanos) {
            return;
        }
        long searchIndexRevision = GuideME.getSearch()
            .getIndexRevision();
        if (!force && searchDocument != null
            && Objects.equals(cachedSearchQuery, query)
            && cachedSearchIndexRevision == searchIndexRevision) {
            return;
        }

        clearInteractionState();
        cachedSearchQuery = query;
        searchDocument = buildSearchDocument(query);
        cachedSearchIndexRevision = searchIndexRevision;
        searchDocumentRebuildAfterNanos = 0L;
        layoutDocument = null;
        lastLayoutWidth = -1;
    }

    public void openResourceTargets(GuideTargetSelection selection) {
        if (selection.size() == 0) return;
        var first = selection.targets()
            .getFirst();
        if (selection.size() == 1) {
            navigateTo(first.guideId(), first.page());
            return;
        }
        confirmGuideEditorDirtyBefore(() -> {
            suppressGuideEditorTextFocusUntilGuideHotkeyRelease();
            rememberCurrentContentStateIfEligible();
            resourceTargetSelection = selection;
            restoreViewState(
                GuideScreenViewState.of(
                    GuideScreenRoute.content(first.guideId(), new PageAnchor(GuideTargetSelection.PAGE_ID, null)),
                    0));
        });
    }

    private void suppressGuideEditorTextFocusUntilGuideHotkeyRelease() {
        if (!OpenGuideHotkey.isKeyHeld()) {
            return;
        }
        guideEditorSuppressTextFocusUntilGuideHotkeyRelease = true;
        if (guideEditorTextArea != null) {
            guideEditorTextArea.setFocused(false);
        }
    }

    private String resourceLinksTitle() {
        if (GuideFluidLinksPage.isFluidLinksAnchor(currentAnchor)) {
            try {
                return FluidStacks.displayName(FluidStacks.resolve(new FluidStackSpec(currentAnchor.anchor())));
            } catch (IllegalArgumentException exception) {
                return currentAnchor.anchor();
            }
        }
        if (GuideItemLinksPage.isItemLinksAnchor(currentAnchor)) {
            ItemStack stack = GuideItemLinksPage.stackFromAnchor(currentAnchor);
            return stack == null ? currentAnchor.anchor() : stack.getDisplayName();
        }
        return resourceTargetSelection == null ? "" : resourceTargetSelection.title();
    }

    private LytDocument buildResourceLinksDocument() {
        if (GuideFluidLinksPage.isFluidLinksAnchor(currentAnchor)) {
            return buildTargetListDocument(
                FluidGuideTargetResolver.findAll(currentAnchor.anchor(), GuideRegistry.getAll()));
        }
        if (GuideItemLinksPage.isItemLinksAnchor(currentAnchor)) {
            return buildTargetListDocument(
                GuideContentTargetResolver.findItemTargets(GuideItemLinksPage.stackFromAnchor(currentAnchor)));
        }
        LytDocument document = new LytDocument();
        if (resourceTargetSelection == null || resourceTargetSelection.size() == 0) {
            document
                .append(GuideSearchResultDocumentBuilder.buildCenteredMessage(GuidebookText.ResourceLinksEmpty.text()));
            return document;
        }
        if (!resourceTargetSelection.fluidTargets()
            .isEmpty()) {
            if (!resourceTargetSelection.itemTargets()
                .isEmpty()) document.append(LytParagraph.of(GuidebookText.FluidPages.text()));
            new ArrayList<>(buildTargetListDocument(resourceTargetSelection.fluidTargets()).getBlocks())
                .forEach(document::append);
        }
        if (!resourceTargetSelection.itemTargets()
            .isEmpty()) {
            if (!resourceTargetSelection.fluidTargets()
                .isEmpty()) document.append(LytParagraph.of(GuidebookText.ContainerPages.text()));
            new ArrayList<>(buildTargetListDocument(resourceTargetSelection.itemTargets()).getBlocks())
                .forEach(document::append);
        }
        return document;
    }

    private LytDocument buildTargetListDocument(List<GuideAnchor> targets) {
        if (targets.isEmpty()) {
            var document = new LytDocument();
            document
                .append(GuideSearchResultDocumentBuilder.buildCenteredMessage(GuidebookText.ResourceLinksEmpty.text()));
            return document;
        }
        var navTree = resolveNavigationTree();
        var results = new ArrayList<GuideSearchResultDocumentBuilder.SearchPageResult>(targets.size());
        for (var target : targets) {
            var anchor = target.page();
            NavigationNode node = navTree.getNodeById(anchor.pageId());
            String title = node != null && !node.title()
                .isEmpty() ? node.title()
                    : anchor.pageId()
                        .toString();
            GuidePageIcon icon = node != null ? node.icon() : null;
            int textColumnWidth = getSearchTextColumnWidth(icon != null);
            int pathWidth = getSearchPathWidth(textColumnWidth);
            results.add(
                new GuideSearchResultDocumentBuilder.SearchPageResult(
                    target.guideId(),
                    anchor,
                    icon,
                    clipRightForWidth(title, getSearchTitleWidth(textColumnWidth, pathWidth)),
                    clipSearchPath(resolveSearchResultPath(anchor.pageId()), pathWidth),
                    new LytFlowText()));
        }
        results.sort((a, b) -> {
            NavigationNode na = navTree.getNodeById(
                a.anchor()
                    .pageId());
            NavigationNode nb = navTree.getNodeById(
                b.anchor()
                    .pageId());
            int posA = na != null ? na.position() : Integer.MAX_VALUE;
            int posB = nb != null ? nb.position() : Integer.MAX_VALUE;
            if (posA != posB) return Integer.compare(posA, posB);
            return a.title()
                .compareToIgnoreCase(b.title());
        });
        var doc = new LytDocument();
        for (var result : results) {
            doc.append(GuideSearchResultDocumentBuilder.buildResultRow(result));
        }
        return doc;
    }

    private LytDocument buildSearchDocument(String query) {
        var results = new ArrayList<GuideSearchResultDocumentBuilder.SearchPageResult>();
        String normalizedQuery = GuideSearchPage.normalizeQuery(query);
        try {
            for (var result : GuideME.getSearch()
                .searchGuide(normalizedQuery, null)) {
                GuidePageIcon icon = resolveSearchResultIcon(result.pageId());
                int textColumnWidth = getSearchTextColumnWidth(icon != null);
                int pathWidth = getSearchPathWidth(textColumnWidth);
                String rawTitle = result.pageTitle()
                    .isEmpty()
                        ? result.pageId()
                            .toString()
                        : result.pageTitle();
                String title = clipRightForWidth(rawTitle, getSearchTitleWidth(textColumnWidth, pathWidth));
                results.add(
                    new GuideSearchResultDocumentBuilder.SearchPageResult(
                        result.guideId(),
                        PageAnchor.page(result.pageId()),
                        icon,
                        title,
                        clipSearchPath(resolveSearchResultPath(result.pageId()), pathWidth),
                        clipSnippetForWidth(result.text(), getSearchSnippetLineWidth(textColumnWidth))));
            }
        } catch (Throwable t) {
            GuideDebugLog.warn("Search failed", t);
        }

        return GuideSearchResultDocumentBuilder
            .buildDocument(query, results, GuidebookText.SearchNoQuery.text(), GuidebookText.SearchNoResults.text());
    }

    @Nullable
    private GuidePageIcon resolveSearchResultIcon(ResourceLocation pageId) {
        var node = resolveNavigationTree().getNodeById(pageId);
        return node != null ? node.icon() : null;
    }

    private String resolveSearchResultPath(ResourceLocation pageId) {
        var path = resolveNavigationTree().getPathTo(pageId);
        if (path.size() > 1) {
            var breadcrumb = new StringBuilder();
            for (int i = 0; i < path.size() - 1; i++) {
                var node = path.get(i);
                if (node.title() == null || node.title()
                    .isEmpty()) {
                    continue;
                }
                if (!breadcrumb.isEmpty()) {
                    breadcrumb.append(" / ");
                }
                breadcrumb.append(node.title());
            }
            if (!breadcrumb.isEmpty()) {
                return breadcrumb.toString();
            }
        }

        String resourcePath = pageId.getResourcePath();
        int slashIndex = resourcePath.lastIndexOf('/');
        return slashIndex > 0 ? resourcePath.substring(0, slashIndex) : "";
    }

    private int getSearchTextColumnWidth(boolean hasIcon) {
        return Math.max(80, contentW - (hasIcon ? SEARCH_RESULT_ICON_AND_GAP : 0));
    }

    private int getSearchPathWidth(int textColumnWidth) {
        return Math.max(192, textColumnWidth / 3);
    }

    private int getSearchTitleWidth(int textColumnWidth, int pathWidth) {
        return Math.max(60, textColumnWidth - pathWidth - SEARCH_RESULT_TITLE_GAP);
    }

    private int getSearchSnippetLineWidth(int textColumnWidth) {
        return textColumnWidth;
    }

    private String clipSearchPath(String value, int pathWidth) {
        return clipRightForWidth(clipRightForChars(value, SEARCH_PATH_MAX_CHARS), pathWidth);
    }

    private String clipRightForWidth(String value, int maxWidth) {
        if (value == null || value.isEmpty() || maxWidth <= 0 || fontRendererObj.getStringWidth(value) <= maxWidth) {
            return value;
        }

        String unclippedValue = value.endsWith(ASCII_ELLIPSIS) && value.length() > ASCII_ELLIPSIS.length()
            ? value.substring(0, value.length() - ASCII_ELLIPSIS.length())
            : value;
        int ellipsisWidth = fontRendererObj.getStringWidth(ASCII_ELLIPSIS);
        if (ellipsisWidth >= maxWidth) {
            return fontRendererObj.trimStringToWidth(ASCII_ELLIPSIS, maxWidth);
        }

        String head = fontRendererObj.trimStringToWidth(unclippedValue, maxWidth - ellipsisWidth);
        return head + ASCII_ELLIPSIS;
    }

    private String clipRightForChars(String value, int maxChars) {
        if (value == null || value.isEmpty() || maxChars <= 0 || value.length() <= maxChars) {
            return value;
        }

        if (maxChars <= ASCII_ELLIPSIS.length()) {
            return ASCII_ELLIPSIS.substring(0, maxChars);
        }

        return value.substring(0, maxChars - ASCII_ELLIPSIS.length()) + ASCII_ELLIPSIS;
    }

    private LytFlowContent clipSnippetForWidth(LytFlowContent snippet, int lineWidth) {
        if (lineWidth <= 0) {
            return GuideSearchSnippetFormatter.clipToVisibleChars(snippet, 0);
        }

        var plain = new StringBuilder();
        snippet.visit(new LytVisitor() {

            @Override
            public void text(String text) {
                plain.append(text);
            }
        });

        String plainText = plain.toString();
        if (plainText.isEmpty()) {
            return snippet;
        }

        String firstLine = fontRendererObj.trimStringToWidth(plainText, lineWidth);
        if (firstLine.length() >= plainText.length()) {
            return snippet;
        }

        String secondLine = fontRendererObj.trimStringToWidth(plainText.substring(firstLine.length()), lineWidth);
        return GuideSearchSnippetFormatter
            .clipToVisibleCharsWithEllipsis(snippet, firstLine.length() + secondLine.length());
    }

    private int getDocumentRenderY(LytDocument activeDocument) {
        return getDocumentViewportY() + getDocumentRenderOffsetY(activeDocument);
    }

    private int getDocumentRenderOffsetY(LytDocument activeDocument) {
        int searchInset = getDocumentSearchInset();
        if (!GuideSearchResultDocumentBuilder.isCenteredStateDocument(activeDocument)) {
            return searchInset;
        }
        // Use layout-unit viewport height so centering is correct under any zoom level.
        return searchInset
            + Math.max(0, (getDocumentViewportHeight() - searchInset - activeDocument.getContentHeight()) / 2);
    }

    private int getDocumentSearchInset() {
        if (isSpecialPageWithSearchField()) {
            return SPECIAL_SEARCH_TOP_MARGIN + SEARCH_FIELD_H
                + SPECIAL_SEARCH_BACKGROUND_PADDING_Y * 2
                + SPECIAL_SEARCH_DIVIDER_GAP
                + SPECIAL_SEARCH_DIVIDER_HEIGHT
                + 6;
        }
        return 0;
    }

    private boolean handleSearchFieldKey(char typedChar, int keyCode) {
        if (!isSearchPage() || searchField == null || keyCode == Keyboard.KEY_ESCAPE) {
            return false;
        }

        boolean focused = searchField.isFocused();
        if (!focused && !isSearchTypingKey(typedChar, keyCode)) {
            return false;
        }

        if (!focused) {
            searchField.setFocused(true);
        }

        String before = searchField.getText();
        searchField.textboxKeyTyped(typedChar, keyCode);
        String after = searchField.getText();
        if (!Objects.equals(before, after)) {
            if (isSearchPage()) {
                updateSearchQuery(after);
            } else if (isSpecialPageWithSearchField()) {
                updateSpecialPageQuery(after);
            }
        }

        return !focused || shouldConsumeFocusedSearchKey(typedChar, keyCode, before, after);
    }

    private boolean handleSpecialSearchFieldKey(char typedChar, int keyCode) {
        if (!isSpecialPageWithSearchField() || specialSearchField == null || keyCode == Keyboard.KEY_ESCAPE) {
            return false;
        }

        boolean focused = specialSearchField.isFocused();
        if (!focused && !isSearchTypingKey(typedChar, keyCode)) {
            return false;
        }

        if (!focused) {
            specialSearchField.setFocused(true);
        }

        String before = specialSearchField.getText();
        specialSearchField.textboxKeyTyped(typedChar, keyCode);
        String after = specialSearchField.getText();
        if (!Objects.equals(before, after)) {
            updateSpecialPageQuery(after);
        }

        return !focused || shouldConsumeFocusedSearchKey(typedChar, keyCode, before, after);
    }

    private void updateSearchQuery(String query) {
        var nextAnchor = GuideSearchPage.anchorForQuery(query);
        if (nextAnchor.equals(currentAnchor)) {
            rebuildSearchDocumentIfNeeded(false);
            syncSearchFieldsToCurrentRoute();
            return;
        }

        clearInteractionState();
        releaseCurrentPageRuntime();
        applyRoute(
            hasContentRoute() ? GuideScreenRoute.content(guide.getId(), nextAnchor)
                : GuideScreenRoute.homeSearch(query));
        currentPage = null;
        document = null;
        refreshCurrentPageTitle();
        searchDocumentRebuildAfterNanos = query.isEmpty() ? 0L : System.nanoTime() + SEARCH_QUERY_DEBOUNCE_NANOS;
        rebuildSearchDocumentIfNeeded(false);
        scrollY = 0;
        snapVisualScrollToTarget();
        invalidateScrollbarOutline();
        rebuildToolbar();
        syncSearchFieldsToCurrentRoute();
    }

    private void updateSpecialPageQuery(String query) {
        if (!isSpecialPage() || currentAnchor == null || guide == null) {
            return;
        }
        PageAnchor nextAnchor = query == null || query.isEmpty() ? PageAnchor.page(currentAnchor.pageId())
            : new PageAnchor(currentAnchor.pageId(), query);
        if (nextAnchor.equals(currentAnchor)) {
            applySpecialPageSearchQuery(query);
            syncSearchFieldsToCurrentRoute();
            return;
        }

        currentAnchor = nextAnchor;
        currentRoute = GuideScreenRoute.content(guide.getId(), nextAnchor);
        pendingAnchorScroll = false;
        applySpecialPageSearchQuery(query);
        scrollY = 0;
        snapVisualScrollToTarget();
        syncSearchFieldsToCurrentRoute();
    }

    private void applySpecialPageSearchQuery(String query) {
        if (document == null) {
            return;
        }
        updateSpecialSearchBlocks(document, query != null ? query : "");
        clearInteractionState();
        layoutDocument = null;
        lastLayoutWidth = -1;
        invalidateScrollbarOutline();
        clampScroll();
    }

    private void updateSpecialSearchBlocks(LytNode root, String query) {
        if (root == null) {
            return;
        }
        if (root instanceof MediaWikiSpecialGeneratedBlock specialBlock) {
            specialBlock.setSearchQuery(query);
        }
        for (LytNode child : root.getChildren()) {
            updateSpecialSearchBlocks(child, query);
        }
    }

    private GuideScreenScrollbarOutline.ScrollbarBounds scrollbarBounds() {
        return new GuideScreenScrollbarOutline.ScrollbarBounds(
            panelX + panelW - SCROLLBAR_W,
            getDocumentViewportY(),
            SCROLLBAR_W,
            getDocumentViewportHeight(),
            getContentHeight(),
            getDocumentViewportHeight(),
            getMaxScroll());
    }

    private void updateScrollbarOutlineHover(int mouseX, int mouseY) {
        if (getMaxScroll() <= 0 || isGuideEditorActive() || isHomeRoute()) {
            scrollbarOutline.clearHover();
            return;
        }
        scrollbarOutline.update(
            currentPage,
            getActiveDocument(),
            scrollbarBounds(),
            currentZoom,
            scrollY,
            mouseX,
            mouseY,
            System.currentTimeMillis(),
            null,
            SCROLLBAR_OUTLINE_LABEL_MAX_WIDTH,
            SCROLLBAR_OUTLINE_LABEL_GAP,
            panelX,
            panelX + panelW);
    }

    private void drawScrollbarOutlineMarkers(GuideScreenScrollbarOutline.RenderState renderState) {
        for (int index = 0; index < renderState.entries()
            .size(); index++) {
            var entry = renderState.entries()
                .get(index);
            int color = index == renderState.activeIndex() ? withAlpha(lighten(entry.colorArgb(), 12), 220)
                : withAlpha(entry.colorArgb(), 140);
            drawRect(
                entry.markerX(),
                entry.markerY(),
                entry.markerX() + entry.markerWidth(),
                entry.markerY() + entry.markerHeight(),
                color);
            if (screenDebugComponents.isEnabled()) {
                screenDebugComponents.add(
                    "ScrollbarHeadingMarker",
                    new LytRect(entry.markerX(), entry.markerY(), entry.markerWidth(), entry.markerHeight()),
                    null,
                    ScreenDebugComponents.CONTENT_LAYER + 1,
                    screenDebugComponents.getRoot());
            }
        }
    }

    private void drawScrollbarOutlineLabel(GuideScreenScrollbarOutline.RenderState renderState,
        FontRenderer fontRenderer) {
        var label = renderState.labelLayout();
        if (label == null || label.lines()
            .isEmpty()) {
            return;
        }
        int bubbleWidth = label.width() + SCROLLBAR_OUTLINE_LABEL_PADDING_X * 2;
        int bubbleHeight = label.height() + SCROLLBAR_OUTLINE_LABEL_PADDING_Y * 2;
        int background = ColorUtils.argb(label.alpha(), 16, 16, 16);
        int border = ColorUtils.argb(label.alpha(), 216, 216, 216);
        drawRect(label.x(), label.y(), label.x() + bubbleWidth, label.y() + bubbleHeight, background);
        drawBorder(label.x(), label.y(), bubbleWidth, bubbleHeight, border);
        if (screenDebugComponents.isEnabled()) {
            screenDebugComponents.add(
                "ScrollbarHeadingLabel",
                new LytRect(label.x(), label.y(), bubbleWidth, bubbleHeight),
                String.join(" ", label.lines()),
                ScreenDebugComponents.CONTENT_LAYER + 2,
                screenDebugComponents.getRoot());
        }
        int textY = label.y() + SCROLLBAR_OUTLINE_LABEL_PADDING_Y;
        for (String line : label.lines()) {
            fontRenderer.drawStringWithShadow(
                line,
                label.x() + SCROLLBAR_OUTLINE_LABEL_PADDING_X,
                textY,
                ColorUtils.RGB_WHITE.getColor());
            textY += fontRenderer.FONT_HEIGHT;
        }
    }

    private int withAlpha(int argb, int alpha) {
        int clampedAlpha = Math.max(0, Math.min(255, alpha));
        return (argb & 0x00FFFFFF) | (clampedAlpha << 24);
    }

    private int lighten(int argb, int percent) {
        return DiamondAnnotation.lighten(argb, percent);
    }

    private void invalidateScrollbarOutline() {
        scrollbarOutline.invalidateLayout();
    }

    private void recordHomeHistoryIfEligible() {
        if (temporaryNavigation) return;
        if (localGuide != null || currentRoute == null
            || !currentRoute.isContent()
            || currentAnchor == null
            || currentAnchor.pageId() == null
            || !NavigationState.isSupportedContentAnchor(currentAnchor)
            || guide == null
            || !guide.pageExists(currentAnchor.pageId())) {
            return;
        }
        navigationState.recordHomeHistory(guide.getId(), currentAnchor.pageId());
        homeHistory.record(guide.getId(), currentAnchor.pageId());
    }

    private boolean isInsideSearchField(int mouseX, int mouseY) {
        return searchField != null && mouseX >= searchField.xPosition
            && mouseX < searchField.xPosition + searchField.width
            && mouseY >= searchField.yPosition
            && mouseY < searchField.yPosition + SEARCH_FIELD_H;
    }

    private boolean isInsideSpecialSearchField(int mouseX, int mouseY) {
        return specialSearchFieldBounds != null && specialSearchFieldBounds.contains(mouseX, mouseY);
    }

    private LytRect clampToDocumentViewport(LytRect bounds) {
        if (bounds == null) {
            return LytRect.empty();
        }
        LytRect viewport = new LytRect(contentX, getDocumentViewportY(), contentW, getDocumentViewportHeight());
        if (!bounds.intersects(viewport)) {
            return LytRect.empty();
        }
        int left = Math.max(bounds.x(), viewport.x());
        int top = Math.max(bounds.y(), viewport.y());
        int right = Math.min(bounds.right(), viewport.right());
        int bottom = Math.min(bounds.bottom(), viewport.bottom());
        if (right <= left || bottom <= top) {
            return LytRect.empty();
        }
        return new LytRect(left, top, right - left, bottom - top);
    }

    private void pushGuiScissor(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int scaleFactor = DisplayScale.scaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(
            x * scaleFactor,
            mc.displayHeight - (y + height) * scaleFactor,
            width * scaleFactor,
            height * scaleFactor);
    }

    private void popGuiScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public static boolean shouldConsumeFocusedSearchKey(char typedChar, int keyCode, String before, String after) {
        return !Objects.equals(before, after) || isSearchEditingKey(typedChar, keyCode)
            || isCtrlKeyCombo(keyCode, Keyboard.KEY_A)
            || isCtrlKeyCombo(keyCode, Keyboard.KEY_C)
            || isCtrlKeyCombo(keyCode, Keyboard.KEY_V)
            || isCtrlKeyCombo(keyCode, Keyboard.KEY_X);
    }

    public static boolean isSearchEditingKey(char typedChar, int keyCode) {
        return typedChar >= 32 || keyCode == Keyboard.KEY_BACK
            || keyCode == Keyboard.KEY_DELETE
            || keyCode == Keyboard.KEY_LEFT
            || keyCode == Keyboard.KEY_RIGHT
            || keyCode == Keyboard.KEY_HOME
            || keyCode == Keyboard.KEY_END
            || keyCode == Keyboard.KEY_RETURN
            || keyCode == Keyboard.KEY_NUMPADENTER
            || keyCode == Keyboard.KEY_SPACE;
    }

    public static boolean isSearchTypingKey(char typedChar, int keyCode) {
        return typedChar >= 32 || isCtrlKeyCombo(keyCode, Keyboard.KEY_V);
    }

    public static boolean isCtrlKeyCombo(int keyCode, int expectedKeyCode) {
        return keyCode == expectedKeyCode
            && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
    }
}
