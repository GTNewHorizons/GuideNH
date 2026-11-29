package com.hfstudio.guidenh.mixins.late.compat.nei;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import codechicken.nei.RecipeSearchField;
import codechicken.nei.RestartableTask;

@Mixin(targets = "codechicken.nei.recipe.RecipeSearchBar", remap = false)
public interface AccessorCaptureNeiSearchBar {

    @Accessor("field")
    RecipeSearchField guidenh$getCaptureSearch();

    @Accessor("updateFilter")
    RestartableTask guidenh$getCaptureFilterTask();

    @Invoker("toggleField")
    void guidenh$toggleCaptureSearch();
}
