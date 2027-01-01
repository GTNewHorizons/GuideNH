package com.hfstudio.guidenh.guide.internal.recipe;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import com.hfstudio.guidenh.guide.document.interaction.GuideTooltip;
import com.hfstudio.guidenh.guide.internal.fluid.FluidStackSpec;
import com.hfstudio.guidenh.integration.api.RecipeHandlerSlotProvider;

public interface EmbeddedRecipeView {

    public interface Factory {

        boolean supportsSlots(List<RecipeHandlerSlotProvider> providers);

        EmbeddedRecipeView createView(Object handler, int recipeIndex);

        int recipeWidth(Object handler, int recipeIndex);
    }

    void draw(int originX, int originY, int mouseX, int mouseY, long tick);

    @Nullable
    GuideTooltip tooltipAt(int x, int y);

    @Nullable
    FluidStackSpec fluidAt(int x, int y);

    @Nullable
    ItemStack getStackMouseOver(int x, int y);

    boolean handleHotkey(int x, int y);

    boolean scroll(int x, int y, int delta);
}
