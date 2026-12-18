package com.hfstudio.guidenh.integration.nei;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import com.hfstudio.guidenh.guide.document.interaction.GuideTooltip;
import com.hfstudio.guidenh.guide.internal.fluid.FluidStackResolver;
import com.hfstudio.guidenh.guide.internal.fluid.FluidStackSpec;
import com.hfstudio.guidenh.guide.internal.recipe.EmbeddedRecipeView;
import com.hfstudio.guidenh.guide.internal.recipe.NeiFluidTooltip;
import com.hfstudio.guidenh.guide.internal.recipe.NeiItemTooltip;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.guihook.GuiContainerManager;
import codechicken.nei.recipe.GuiRecipeButton;
import codechicken.nei.recipe.RecipeHandlerRef;
import codechicken.nei.recipe.widget.RecipeWidget;

public class NeiEmbeddedRecipeView extends RecipeWidget implements EmbeddedRecipeView {

    private long lastUpdateTick = Long.MIN_VALUE;

    public NeiEmbeddedRecipeView(RecipeHandlerRef ref) {
        super(ref);
        showAsWidget(true);
        // The document supplies the shifted handler origin for both drawing and hit testing.
        y = -getHandlerInfo().getYShift();
    }

    @Override
    public List<GuiRecipeButton> getRecipeButtons() {
        return List.of();
    }

    @Override
    public void draw(int originX, int originY, int mouseX, int mouseY, long tick) {
        if (lastUpdateTick != tick) {
            update();
            lastUpdateTick = tick;
        }
        int attributeDepth = GL11.glGetInteger(GL11.GL_ATTRIB_STACK_DEPTH);
        int matrixDepth = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH);
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_SCISSOR_BIT | GL11.GL_VIEWPORT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(originX, originY, 0);
            super.draw(mouseX, mouseY);
        } catch (RuntimeException | LinkageError e) {
            // A handler or slot can throw between NEI's pushes and pops.
            GuiContainerManager.disableMatrixStackLogging();
            for (int depth = GL11.glGetInteger(GL11.GL_ATTRIB_STACK_DEPTH); depth > attributeDepth + 1; depth--) {
                GL11.glPopAttrib();
            }
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            for (int depth = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH); depth > matrixDepth + 1; depth--) {
                GL11.glPopMatrix();
            }
            throw e;
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    @Override
    public @Nullable GuideTooltip tooltipAt(int x, int y) {
        PositionedStack slot = getPositionedStackMouseOver(x, y);
        if (slot == null || slot.item == null) return null;
        boolean cycling = getCyclingStacks().contains(slot);
        List<String> extra = NeiRecipeLookup.positionedTooltip(handler, slot, cycling);
        var fluid = FluidStackResolver.getDisplayedFluid(slot.item);
        if (fluid != null) {
            return new NeiFluidTooltip(
                FluidStackSpec.fromStack(fluid, true),
                fluid,
                slot.item,
                handler,
                getRecipeIndex(),
                extra);
        }
        List<ItemStack> candidates = cycling && NeiRecipeLookup.showCycledIngredientsTooltip()
            ? group.getPermutations(group.getSlotKey(slot))
            : List.of();
        return new NeiItemTooltip(
            slot.item,
            handler,
            getRecipeIndex(),
            extra,
            candidates.size() > 1 ? candidates : List.of(),
            NeiRecipeLookup.acceptsLabel(slot));
    }

    @Override
    public @Nullable FluidStackSpec fluidAt(int x, int y) {
        var fluid = FluidStackResolver.getDisplayedFluid(getStackMouseOver(x, y));
        return fluid == null ? null : FluidStackSpec.fromStack(fluid, true);
    }

    @Override
    public boolean handleHotkey(int localX, int localY) {
        // NEI reads the screen pointer inside onHotkeyPressed. Align it to the document hit.
        var mouse = GuiDraw.getMousePosition();
        int previousX = x;
        int previousY = y;
        x = mouse.x - localX;
        y = mouse.y - localY - getHandlerInfo().getYShift();
        try {
            return onHotkeyPressed();
        } finally {
            x = previousX;
            y = previousY;
        }
    }

    @Override
    public boolean scroll(int x, int y, int delta) {
        return onMouseWheel(delta, x, y);
    }
}
