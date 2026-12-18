package com.hfstudio.guidenh.integration.nei;

import java.util.List;

import com.hfstudio.guidenh.guide.internal.recipe.EmbeddedRecipeView;
import com.hfstudio.guidenh.integration.api.RecipeHandlerRenderProvider;
import com.hfstudio.guidenh.integration.api.RecipeHandlerSlotProvider;

import codechicken.nei.recipe.IRecipeHandler;
import codechicken.nei.recipe.RecipeHandlerRef;

public class NeiRecipeHandlerRenderProvider implements RecipeHandlerRenderProvider, EmbeddedRecipeView.Factory {

    @Override
    public boolean supportsSlots(List<RecipeHandlerSlotProvider> providers) {
        return providers.size() == 1 && providers.getFirst()
            .getClass() == NeiRecipeHandlerSlotProvider.class;
    }

    @Override
    public EmbeddedRecipeView createView(Object handler, int recipeIndex) {
        return new NeiEmbeddedRecipeView(RecipeHandlerRef.of((IRecipeHandler) handler, recipeIndex));
    }

    @Override
    public int recipeWidth(Object handler, int recipeIndex) {
        return ((IRecipeHandler) handler).getRecipeWidth(recipeIndex);
    }

    @Override
    public boolean canRenderRecipeHandler(Object handler) {
        return handler instanceof IRecipeHandler;
    }

    @Override
    public void renderRecipeHandler(Object handler, int recipeIndex, boolean skipForeground) {
        renderRecipeHandlerBackground(handler, recipeIndex, skipForeground);
        renderRecipeHandlerForeground(handler, recipeIndex, skipForeground);
    }

    @Override
    public void renderRecipeHandlerBackground(Object handler, int recipeIndex, boolean skipForeground) {
        NeiRecipeLookup.callDrawBackground(handler, recipeIndex);
    }

    @Override
    public void renderRecipeHandlerForeground(Object handler, int recipeIndex, boolean skipForeground) {
        NeiDirectCalls.drawRecipeBadges(handler, recipeIndex, skipForeground);
        if (!skipForeground) {
            NeiRecipeLookup.callDrawForeground(handler, recipeIndex);
        }
    }
}
