package com.hfstudio.guidenh.guide.internal.recipe;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import com.hfstudio.guidenh.guide.color.ColorUtils;
import com.hfstudio.guidenh.guide.document.LytRect;
import com.hfstudio.guidenh.guide.document.block.LytBlock;
import com.hfstudio.guidenh.guide.document.interaction.DocumentDragTarget;
import com.hfstudio.guidenh.guide.document.interaction.FluidContent;
import com.hfstudio.guidenh.guide.document.interaction.GuideTooltip;
import com.hfstudio.guidenh.guide.document.interaction.InteractiveElement;
import com.hfstudio.guidenh.guide.document.interaction.ItemTooltip;
import com.hfstudio.guidenh.guide.document.interaction.TextTooltip;
import com.hfstudio.guidenh.guide.internal.GuidebookText;
import com.hfstudio.guidenh.guide.internal.fluid.FluidStackSpec;
import com.hfstudio.guidenh.guide.internal.item.GuideDisplayItemStacks;
import com.hfstudio.guidenh.guide.internal.screen.GuideIconButton;
import com.hfstudio.guidenh.guide.layout.LayoutContext;
import com.hfstudio.guidenh.guide.render.RenderContext;
import com.hfstudio.guidenh.guide.render.VanillaRenderContext;
import com.hfstudio.guidenh.guide.scene.support.GuideDebugLog;
import com.hfstudio.guidenh.guide.ui.GuideUiHost;
import com.hfstudio.guidenh.integration.api.GuideNhIntegrationRegistry;
import com.hfstudio.guidenh.integration.api.RecipeSlot;
import com.hfstudio.guidenh.integration.nei.GuideScreenNeiBridge.EditorAccess;
import com.hfstudio.guidenh.integration.nei.NeiGuideNavigation;
import com.hfstudio.guidenh.integration.nei.NeiRecipeLookup;
import com.hfstudio.guidenh.integration.nei.NeiRecipePermutationController;
import com.hfstudio.guidenh.integration.neicustomdiagram.NeiCustomDiagramBridge;

import lombok.Getter;

public class LytNeiRecipeBox extends LytBlock implements InteractiveElement, DocumentDragTarget, FluidContent {

    public static final int FRAME_BORDER = 4;
    public static final int ICON_SIZE = 8;
    public static final int TITLE_PAD_TOP = 2;
    public static final int TITLE_PAD_BOTTOM = 2;
    public static final int TITLE_GAP_AFTER_ICON = 3;
    public static final int TITLE_GAP_BEFORE_ACTION = 3;
    public static final int BODY_MARGIN = 2;
    public static final int SLOT_SIZE = 16;
    public static final int DEFAULT_BODY_HEIGHT = 65;
    public static final int FALLBACK_BODY_WIDTH = 166;
    public static final int ACTION_BUTTON_SIZE = 12;
    private static final String GREGTECH_DEFAULT_NEI_HANDLER = "gregtech.nei.GTNEIDefaultHandler";
    private static final int GREGTECH_WINDOW_TOP_BLEED = 11;
    private static final int BODY_HORIZONTAL_BLEED = 2;
    private static final int TITLE_OFFSET = 1;
    private static final int NO_MOUSE = -1_000_000;
    private static final Set<String> WARNED_RECIPE_RENDER_FAILURES = Collections.synchronizedSet(new HashSet<>());

    @Getter
    private final Object handler;
    @Getter
    private final int recipeIndex;
    private final String handlerName;
    private final @Nullable ItemStack iconStack;
    /**
     * Raw {@code codechicken.nei.drawable.DrawableResource} (kept opaque via Object).
     */
    private final @Nullable Object iconImage;
    private final int iconImageW;
    private final int iconImageH;
    private final int bodyWidth;
    private final int bodyHeight;
    private final int bodyTopInset;
    private final int bodyYShift;
    private final int titleHeight;
    private final boolean recipeJumpEnabled;
    private final @Nullable GuideTooltip actionButtonTooltip;
    /**
     * Whether {@code handler.getOtherStacks(recipeIndex)} throws at call-time. When true,
     * {@code drawForeground}/{@code drawExtras} are skipped so that GTNH-NEI's safe-wrapper
     * never logs "Error in getOtherStacks" spam for broken third-party handlers.
     */
    private final boolean otherStacksBroken;
    private boolean actionButtonHovered;
    private @Nullable EmbeddedRecipeView.Factory viewFactory;
    private @Nullable EmbeddedRecipeView view;
    private LytRect bodyBounds = LytRect.empty();
    private int hoveredX = NO_MOUSE;
    private int hoveredY = NO_MOUSE;
    private long slotCacheRevision = Long.MIN_VALUE;
    private boolean slotCacheSkippedOthers;
    private List<RecipeSlot> cachedIngredients = List.of();
    private List<RecipeSlot> cachedOthers = List.of();
    private @Nullable RecipeSlot cachedResult;
    private boolean slotCacheResultAvailable;

    public LytNeiRecipeBox(Object handler, int recipeIndex) {
        this(handler, recipeIndex, true);
    }

    public LytNeiRecipeBox(Object handler, int recipeIndex, boolean recipeJumpEnabled) {
        this.handler = handler;
        this.recipeIndex = recipeIndex;
        this.recipeJumpEnabled = recipeJumpEnabled;
        GuideNhIntegrationRegistry registry = GuideNhIntegrationRegistry.global();
        this.handlerName = stripFormatting(registry.lookupRecipeHandlerName(handler));
        ItemStack stack = registry.lookupRecipeHandlerIcon(handler);
        this.iconStack = stack;
        // Prefer an ItemStack icon when present (classic behaviour); fall back to the
        // DrawableResource the handler may have registered via HandlerInfo.setImage / .setDisplayImage.
        Object img = stack == null ? registry.lookupRecipeHandlerImage(handler) : null;
        this.iconImage = img;
        this.iconImageW = img != null ? Math.max(1, registry.lookupRecipeDrawableWidth(img)) : 0;
        this.iconImageH = img != null ? Math.max(1, registry.lookupRecipeDrawableHeight(img)) : 0;

        this.otherStacksBroken = registry.recipeOtherStacksThrows(handler, recipeIndex);
        if (!otherStacksBroken && !NeiCustomDiagramBridge.isDiagramGroupHandler(handler)) {
            viewFactory = findViewFactory(registry, handler);
        }
        int handlerW = registry.lookupRecipeHandlerWidth(handler);
        if (viewFactory != null) {
            try {
                int recipeWidth = viewFactory.recipeWidth(handler, recipeIndex);
                if (recipeWidth > 0) handlerW = recipeWidth;
            } catch (RuntimeException | LinkageError e) {
                viewFactory = null;
                warnRecipeRenderFailure(e);
            }
        }
        int handlerH = registry.lookupRecipeHandlerHeight(handler);
        int recipeH = registry.lookupRecipeHeight(handler, recipeIndex);
        if (handlerW <= 0) handlerW = FALLBACK_BODY_WIDTH;
        if (handlerH <= 0) handlerH = DEFAULT_BODY_HEIGHT;

        this.bodyWidth = handlerW + BODY_HORIZONTAL_BLEED * 2;
        this.bodyYShift = Math.max(0, registry.lookupRecipeHandlerYShift(handler));
        this.bodyTopInset = resolveBodyTopInset(handler, bodyYShift);
        this.bodyHeight = NeiRecipeLayoutMetrics.resolveBodyHeight(handlerH, recipeH, DEFAULT_BODY_HEIGHT);

        int fh = Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT;
        this.titleHeight = Math.max(ICON_SIZE, fh) + TITLE_PAD_TOP + TITLE_PAD_BOTTOM;
        this.actionButtonTooltip = recipeJumpEnabled ? new TextTooltip(GuidebookText.OpenRecipeInNei.text()) : null;
    }

    private static @Nullable EmbeddedRecipeView.Factory findViewFactory(GuideNhIntegrationRegistry registry,
        Object handler) {
        EmbeddedRecipeView.Factory factory = null;
        for (var provider : registry.recipeHandlerRenderProviders()) {
            if (!provider.canRenderRecipeHandler(handler)) continue;
            // The layered renderer composes all matching providers.
            if (factory != null || !(provider instanceof EmbeddedRecipeView.Factory candidate)) return null;
            if (!candidate.supportsSlots(registry.recipeHandlerSlotProviders())) return null;
            factory = candidate;
        }
        return factory;
    }

    public static String stripFormatting(String s) {
        return s == null ? "" : EnumChatFormatting.getTextWithoutFormattingCodes(s);
    }

    @Override
    protected LytRect computeLayout(LayoutContext context, int x, int y, int availableWidth) {
        int titleWidth = iconSize() + (iconSize() > 0 ? TITLE_GAP_AFTER_ICON : 0) + titleTextWidth();
        if (recipeJumpEnabled) {
            titleWidth += TITLE_GAP_BEFORE_ACTION + ACTION_BUTTON_SIZE;
        }
        int innerW = Math.max(bodyWidth, titleWidth);
        int w = FRAME_BORDER + innerW + FRAME_BORDER;
        int h = FRAME_BORDER + titleHeight + BODY_MARGIN + bodyTopInset + bodyHeight + bodyYShift + FRAME_BORDER;
        bodyBounds = new LytRect(
            x + FRAME_BORDER,
            y + FRAME_BORDER + titleHeight + BODY_MARGIN + bodyTopInset,
            bodyWidth,
            bodyHeight + bodyYShift);
        return new LytRect(x, y, w, h);
    }

    @Override
    protected void onLayoutMoved(int deltaX, int deltaY) {
        bodyBounds = bodyBounds.move(deltaX, deltaY);
    }

    private int iconSize() {
        // HandlerInfo icons sometimes carry stackSize=0; accept any non-null stack.
        // Also reserve icon space when the handler only exposes a DrawableResource image.
        return (iconStack != null || iconImage != null) ? ICON_SIZE : 0;
    }

    private int titleTextWidth() {
        if (handlerName.isEmpty()) return 0;
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(handlerName);
    }

    @Override
    public void render(RenderContext context) {
        if (!context.intersectsViewport(bounds)) return;
        int x = bounds.x();
        int y = bounds.y();
        int w = bounds.width();
        int h = bounds.height();

        int fh = Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT;
        int innerLeft = x + FRAME_BORDER;
        int innerTop = y + FRAME_BORDER;
        int titleRowTop = innerTop + TITLE_PAD_TOP;
        int innerRight = x + w - FRAME_BORDER;
        int bodyX = bodyBounds.x();
        int contentX = bodyX + BODY_HORIZONTAL_BLEED;
        int bodyY = bodyBounds.y();

        context.restoreExternalRenderState();
        WindowNinePatch.drawWindow(x, y, w, h);

        try {
            renderRecipeBody(contentX, bodyY, context);
        } catch (Throwable t) {
            warnRecipeRenderFailure(t);
        } finally {
            context.restoreExternalRenderState();
        }
        if (view == null) {
            drawWindowChromeOverlay(context, x, y, w, h, bodyX, bodyY, bodyWidth, bodyHeight);
        }
        drawTitleRow(context, innerLeft, innerRight, titleRowTop, fh);
    }

    private void renderRecipeBody(int bodyX, int bodyY, RenderContext context) {
        NeiAnimationTicker.ensureUpdating(handler);
        if (viewFactory != null) {
            try {
                if (view == null) view = viewFactory.createView(handler, recipeIndex);
                context.pushLocalScissor(bodyBounds);
                try {
                    view.draw(bodyX, bodyY + bodyYShift, hoveredX, hoveredY, NeiAnimationTicker.currentTick());
                } finally {
                    context.popScissor();
                }
                return;
            } catch (RuntimeException | LinkageError e) {
                view = null;
                viewFactory = null;
                warnRecipeRenderFailure(e);
                context.restoreExternalRenderState();
            }
        }
        if (NeiCustomDiagramBridge.isDiagramGroupHandler(handler) && context instanceof VanillaRenderContext vrc) {
            LytRect bodyAbs = vrc.toScreenRect(new LytRect(bodyX, bodyY, bodyWidth, bodyHeight));
            NeiCustomDiagramBridge.renderEmbedded(
                handler,
                recipeIndex,
                bodyX,
                bodyY + bodyYShift,
                bodyAbs.x(),
                bodyAbs.y(),
                bodyAbs.width(),
                bodyAbs.height());
        } else {
            NeiRecipePermutationController.updateVisible(handler, recipeIndex, NeiAnimationTicker.currentTick());
            RecipeSlots slots = recipeSlots(GuideNhIntegrationRegistry.global());
            NeiHandlerRenderer.render(
                handler,
                recipeIndex,
                bodyX,
                bodyY + bodyYShift,
                bodyX,
                bodyY,
                bodyWidth,
                bodyHeight,
                -1,
                -1,
                otherStacksBroken,
                slots.ingredients,
                slots.others,
                slots.result,
                slotCacheResultAvailable);
        }
    }

    private RecipeSlots recipeSlots(GuideNhIntegrationRegistry registry) {
        long revision = NeiRecipePermutationController.revision(handler, recipeIndex);
        if (revision >= 0 && revision == slotCacheRevision && slotCacheSkippedOthers == otherStacksBroken) {
            return new RecipeSlots(cachedIngredients, cachedOthers, cachedResult);
        }
        List<RecipeSlot> ingredients = registry.readRecipeIngredientSlots(handler, recipeIndex);
        List<RecipeSlot> others = otherStacksBroken ? List.of() : registry.readRecipeOtherSlots(handler, recipeIndex);
        RecipeSlot result = registry.readRecipeResultSlot(handler, recipeIndex);
        long updatedRevision = NeiRecipePermutationController.revision(handler, recipeIndex);
        if (updatedRevision >= 0) {
            cachedIngredients = ingredients;
            cachedOthers = others;
            cachedResult = result;
            slotCacheResultAvailable = true;
            slotCacheRevision = updatedRevision;
            slotCacheSkippedOthers = otherStacksBroken;
        }
        return new RecipeSlots(ingredients, others, result);
    }

    private record RecipeSlots(List<RecipeSlot> ingredients, List<RecipeSlot> others, @Nullable RecipeSlot result) {}

    private void warnRecipeRenderFailure(Throwable t) {
        String key = handler.getClass()
            .getName() + ":"
            + recipeIndex
            + ":"
            + t.getClass()
                .getName();
        if (WARNED_RECIPE_RENDER_FAILURES.add(key)) {
            GuideDebugLog.warn(
                "[GuideNH] [LytNeiRecipeBox] Failed to render embedded recipe {}#{}",
                handler.getClass()
                    .getName(),
                recipeIndex,
                t);
        }
    }

    private void drawTitleRow(RenderContext context, int innerLeft, int innerRight, int titleRowTop, int fontHeight) {
        int titleContentHeight = Math.max(ICON_SIZE, fontHeight);
        int titleX = innerLeft + TITLE_OFFSET;
        int iconY = titleRowTop + (titleContentHeight - ICON_SIZE) / 2 + TITLE_OFFSET;
        if (iconStack != null) {
            drawScaledItem(context, iconStack, titleX, iconY, ICON_SIZE);
        } else if (iconImage != null) {
            drawScaledImage(iconImage, titleX, iconY, ICON_SIZE, iconImageW, iconImageH);
        }
        if (!handlerName.isEmpty()) {
            int textX = titleX + iconSize() + (iconSize() > 0 ? TITLE_GAP_AFTER_ICON : 0);
            int textY = titleRowTop + (Math.max(ICON_SIZE, fontHeight) - fontHeight) / 2 + TITLE_OFFSET;
            Minecraft.getMinecraft().fontRenderer.drawString(handlerName, textX, textY, ColorUtils.BLACK.getColor());
        }
        LytRect actionButtonBounds = getActionButtonBounds();
        if (recipeJumpEnabled && actionButtonBounds != null) {
            drawActionButton(actionButtonBounds);
        }
    }

    private void drawActionButton(LytRect buttonBounds) {
        GuideIconButton.drawIcon(
            Minecraft.getMinecraft(),
            GuideIconButton.Role.OPEN_NEI_RECIPE,
            buttonBounds.x(),
            buttonBounds.y(),
            buttonBounds.width(),
            buttonBounds.height(),
            GuideIconButton.resolveIconColor(true, actionButtonHovered, false));
    }

    private void drawWindowChromeOverlay(RenderContext context, int windowX, int windowY, int windowW, int windowH,
        int bodyX, int bodyY, int bodyW, int bodyH) {
        int topHeight = Math.max(0, bodyY - windowY);
        int bottomY = bodyY + bodyH;
        int bottomHeight = Math.max(0, windowY + windowH - bottomY);
        int leftWidth = Math.max(0, bodyX - windowX);
        int rightX = bodyX + bodyW;
        int rightWidth = Math.max(0, windowX + windowW - rightX);

        drawWindowOverlayStrip(
            context,
            windowX,
            windowY,
            windowW,
            windowH,
            new LytRect(windowX, windowY, windowW, topHeight));
        drawWindowOverlayStrip(
            context,
            windowX,
            windowY,
            windowW,
            windowH,
            new LytRect(windowX, bottomY, windowW, bottomHeight));
        drawWindowOverlayStrip(
            context,
            windowX,
            windowY,
            windowW,
            windowH,
            new LytRect(windowX, bodyY, leftWidth, bodyH));
        drawWindowOverlayStrip(
            context,
            windowX,
            windowY,
            windowW,
            windowH,
            new LytRect(rightX, bodyY, rightWidth, bodyH));
    }

    private void drawWindowOverlayStrip(RenderContext context, int windowX, int windowY, int windowW, int windowH,
        LytRect strip) {
        if (strip.width() <= 0 || strip.height() <= 0) {
            return;
        }
        context.pushLocalScissor(strip);
        try {
            WindowNinePatch.drawWindow(windowX, windowY, windowW, windowH);
        } finally {
            context.popScissor();
        }
    }

    public static void drawScaledItem(RenderContext context, ItemStack stack, int x, int y, int size) {
        float scale = size / 16f;
        try {
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(x, y, 0f);
                GL11.glScalef(scale, scale, 1f);
                NeiHandlerRenderer.drawItemIcon(stack, 0, 0);
            } finally {
                GL11.glPopMatrix();
            }
        } catch (Throwable t) {
            GuideDisplayItemStacks.warnRenderFailure("LytNeiRecipeBox", stack, t);
            context.restoreExternalRenderState();
        }
    }

    /**
     * Draw an opaque recipe handler image scaled to a square of {@code size} pixels, preserving
     * aspect ratio and centering the shorter axis within the icon box.
     */
    public static void drawScaledImage(Object image, int x, int y, int size, int nativeW, int nativeH) {
        if (nativeW <= 0 || nativeH <= 0) return;
        float scale = Math.min(size / (float) nativeW, size / (float) nativeH);
        int drawW = Math.round(nativeW * scale);
        int drawH = Math.round(nativeH * scale);
        int offX = (size - drawW) / 2;
        int offY = (size - drawH) / 2;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x + offX, y + offY, 0f);
            GL11.glScalef(scale, scale, 1f);
            ColorUtils.applyGlColor(ColorUtils.WHITE.getColor());
            GuideNhIntegrationRegistry.global()
                .drawRecipeDrawable(image, 0, 0);
        } finally {
            GL11.glPopMatrix();
            // DrawableResource.draw leaves the color/texture state reasonable, but make sure no
            // leftover tint poisons later blits in the same frame.
            ColorUtils.applyGlColor(ColorUtils.WHITE.getColor());
        }
    }

    @Override
    public Optional<GuideTooltip> getTooltip(float mx, float my) {
        GuideNhIntegrationRegistry registry = GuideNhIntegrationRegistry.global();
        actionButtonHovered = isActionButtonHit(mx, my);
        if (!registry.isRecipeIntegrationAvailable()) return Optional.empty();
        int px = (int) mx;
        int py = (int) my;
        if (actionButtonHovered) {
            hoveredX = hoveredY = NO_MOUSE;
            return Optional.ofNullable(actionButtonTooltip);
        }

        int bodyX = bodyBounds.x() + BODY_HORIZONTAL_BLEED;
        int bodyY = bodyBounds.y() + bodyYShift;

        if (viewFactory != null && !bodyBounds.contains(px, py)) {
            hoveredX = hoveredY = NO_MOUSE;
            return Optional.empty();
        }
        if (viewFactory != null) {
            hoveredX = px - bodyX;
            hoveredY = py - bodyY;
            return view == null ? Optional.empty() : Optional.ofNullable(view.tooltipAt(hoveredX, hoveredY));
        }

        GuideTooltip customDiagramTooltip = NeiCustomDiagramBridge
            .getEmbeddedTooltip(handler, recipeIndex, px - bodyX, py - bodyY);
        if (customDiagramTooltip != null) {
            return Optional.of(customDiagramTooltip);
        }

        RecipeSlots slots = recipeSlots(registry);
        RecipeSlot fluidHit = fluidSlotAt(slots, bodyX, bodyY, px, py);
        if (fluidHit != null) {
            var positionedHit = NeiRecipeLookup.findPositionedStackHit(handler, recipeIndex, px - bodyX, py - bodyY);
            List<String> extra = positionedHit == null ? List.of()
                : NeiRecipeLookup.positionedTooltip(handler, positionedHit.positionedStack, positionedHit.ingredient);
            return Optional.ofNullable(FluidRecipeRenderer.tooltip(fluidHit, handler, recipeIndex, extra));
        }
        ItemStack hit = findSlotHit(slots.ingredients, bodyX, bodyY, px, py);
        if (hit == null) {
            hit = findSlotHit(slots.others, bodyX, bodyY, px, py);
        }
        if (hit == null) {
            RecipeSlot result = slots.result;
            if (result != null) {
                ItemStack shown = pickVisibleStack(result);
                if (shown != null && isOver(bodyX + result.x(), bodyY + result.y(), SLOT_SIZE, SLOT_SIZE, px, py)) {
                    hit = shown;
                }
            }
        }
        if (hit == null) return Optional.empty();
        NeiRecipeLookup.PositionedStackHit positionedStackHit = NeiRecipeLookup
            .findPositionedStackHit(handler, recipeIndex, px - bodyX, py - bodyY);
        Object positionedStack = positionedStackHit == null ? null : positionedStackHit.positionedStack;
        boolean input = positionedStackHit != null && positionedStackHit.ingredient;
        List<ItemStack> permutations = input && NeiRecipeLookup.showCycledIngredientsTooltip()
            ? NeiRecipeLookup.filteredPermutations(positionedStack)
            : List.of();
        if (permutations.size() <= 1) permutations = List.of();
        return Optional.of(
            new NeiItemTooltip(
                hit,
                handler,
                recipeIndex,
                NeiRecipeLookup.positionedTooltip(handler, positionedStack, input),
                permutations,
                NeiRecipeLookup.acceptsLabel(positionedStack)));
    }

    public @Nullable ItemStack getQueryStackAt(int x, int y) {
        try {
            if (viewFactory != null) {
                if (view == null || !bodyBounds.contains(x, y)) return null;
                return view
                    .getStackMouseOver(x - bodyBounds.x() - BODY_HORIZONTAL_BLEED, y - bodyBounds.y() - bodyYShift);
            }
            GuideTooltip tooltip = getTooltip(x, y).orElse(null);
            if (tooltip instanceof ItemTooltip item) return item.getStack();
            return tooltip instanceof NeiFluidTooltip fluid ? fluid.getDisplayStack() : null;
        } catch (RuntimeException | LinkageError e) {
            warnRecipeRenderFailure(e);
            return null;
        }
    }

    public boolean handleHotkeyAt(int x, int y) {
        return view != null && bodyBounds.contains(x, y)
            && view.handleHotkey(x - bodyBounds.x() - BODY_HORIZONTAL_BLEED, y - bodyBounds.y() - bodyYShift);
    }

    @Override
    public boolean scroll(int documentX, int documentY, int wheelDelta) {
        int bodyX = bodyBounds.x() + BODY_HORIZONTAL_BLEED;
        int bodyY = bodyBounds.y() + bodyYShift;
        if (!bodyBounds.contains(documentX, documentY) || wheelDelta == 0) return false;
        if (viewFactory != null) return view != null && view.scroll(documentX - bodyX, documentY - bodyY, wheelDelta);
        return NeiRecipeLookup
            .scrollPermutation(handler, recipeIndex, documentX - bodyX, documentY - bodyY, wheelDelta);
    }

    @Override
    public void onMouseLeave() {
        actionButtonHovered = false;
        hoveredX = hoveredY = NO_MOUSE;
    }

    @Override
    public boolean mouseClicked(GuideUiHost screen, int x, int y, int button, boolean doubleClick) {
        if (button != 0 || !recipeJumpEnabled || !isActionButtonHit(x, y)) {
            return false;
        }
        if (Minecraft.getMinecraft().thePlayer == null) return true;
        EditorAccess editorAccess = screen instanceof EditorAccess access ? access : null;
        return NeiGuideNavigation
            .openExactCraftingRecipe(editorAccess, handler, recipeIndex, resolveDisplayedResultStack());
    }

    public static @Nullable ItemStack findSlotHit(List<RecipeSlot> slots, int originX, int originY, int px, int py) {
        for (RecipeSlot s : slots) {
            if (!isOver(originX + s.x(), originY + s.y(), SLOT_SIZE, SLOT_SIZE, px, py)) continue;
            ItemStack shown = pickVisibleStack(s);
            if (shown != null) return shown;
        }
        return null;
    }

    @Override
    public @Nullable FluidStackSpec getFluidSpec() {
        return null;
    }

    @Override
    public @Nullable FluidStackSpec getFluidSpecAt(int x, int y) {
        int bodyX = bodyBounds.x() + BODY_HORIZONTAL_BLEED;
        int bodyY = bodyBounds.y() + bodyYShift;
        if (!bodyBounds.contains(x, y)) return null;
        if (viewFactory != null) return view == null ? null : view.fluidAt(x - bodyX, y - bodyY);
        var hit = fluidSlotAt(recipeSlots(GuideNhIntegrationRegistry.global()), bodyX, bodyY, x, y);
        return hit == null ? null : hit.currentFluid();
    }

    private static @Nullable RecipeSlot fluidSlotAt(RecipeSlots slots, int originX, int originY, int x, int y) {
        for (var slot : slots.ingredients) {
            if (isFluidHit(slot, originX, originY, x, y)) return slot;
        }
        for (var slot : slots.others) {
            if (isFluidHit(slot, originX, originY, x, y)) return slot;
        }
        return isFluidHit(slots.result, originX, originY, x, y) ? slots.result : null;
    }

    private static boolean isFluidHit(@Nullable RecipeSlot slot, int originX, int originY, int x, int y) {
        return slot != null && slot.currentFluid() != null
            && isOver(originX + slot.x(), originY + slot.y(), SLOT_SIZE, SLOT_SIZE, x, y);
    }

    public static @Nullable ItemStack pickVisibleStack(RecipeSlot s) {
        return NeiHandlerRenderer.pickVisibleStack(s);
    }

    public static boolean isOver(int x, int y, int w, int h, int px, int py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private boolean isActionButtonHit(float x, float y) {
        LytRect actionButtonBounds = getActionButtonBounds();
        if (actionButtonBounds == null) {
            return false;
        }
        return actionButtonBounds.contains((int) x, (int) y);
    }

    private @Nullable LytRect getActionButtonBounds() {
        if (!recipeJumpEnabled || bounds == null) {
            return null;
        }
        int titleContentHeight = titleHeight - TITLE_PAD_TOP - TITLE_PAD_BOTTOM;
        int buttonX = bounds.x() + bounds.width() - FRAME_BORDER - ACTION_BUTTON_SIZE;
        int buttonY = bounds.y() + FRAME_BORDER + TITLE_PAD_TOP + (titleContentHeight - ACTION_BUTTON_SIZE) / 2;
        return new LytRect(buttonX, buttonY, ACTION_BUTTON_SIZE, ACTION_BUTTON_SIZE);
    }

    private @Nullable ItemStack resolveDisplayedResultStack() {
        RecipeSlot result = GuideNhIntegrationRegistry.global()
            .readRecipeResultSlot(handler, recipeIndex);
        ItemStack stack = pickVisibleStack(result);
        return stack != null ? stack.copy() : null;
    }

    private static int resolveBodyTopInset(Object handler, int bodyYShift) {
        if (!NeiRecipeLookup.isHandlerType(handler, GREGTECH_DEFAULT_NEI_HANDLER)) return 0;
        return Math.max(0, GREGTECH_WINDOW_TOP_BLEED - Math.max(bodyYShift, 0));
    }
}
