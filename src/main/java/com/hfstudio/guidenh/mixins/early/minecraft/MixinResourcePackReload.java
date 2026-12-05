package com.hfstudio.guidenh.mixins.early.minecraft;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.resources.FileResourcePack;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.hfstudio.guidenh.guide.internal.datadriven.DataDrivenGuideLoader;

import cpw.mods.fml.common.FMLLog;

@Mixin(SimpleReloadableResourceManager.class)
public abstract class MixinResourcePackReload implements DataDrivenGuideLoader.OrderedResourcePacks {

    @Unique
    private final List<IResourcePack> guidenh$orderedResourcePacks = Collections.synchronizedList(new ArrayList<>());

    @Override
    public List<IResourcePack> guidenh$getOrderedResourcePacks() {
        return List.copyOf(guidenh$orderedResourcePacks);
    }

    @Inject(method = "clearResources", at = @At("RETURN"))
    private void guidenh$clearOrderedResourcePacks(CallbackInfo ci) {
        guidenh$orderedResourcePacks.clear();
    }

    @Inject(method = "reloadResourcePack", at = @At("RETURN"))
    private void guidenh$recordResourcePack(IResourcePack pack, CallbackInfo ci) {
        guidenh$orderedResourcePacks.add(pack);
    }

    @Inject(method = "reloadResources", at = @At("HEAD"))
    private void guidenh$closeResourcePackArchives(List<IResourcePack> packs, CallbackInfo ci) {
        for (IResourcePack pack : packs) {
            if (pack instanceof FileResourcePack archive) {
                try {
                    archive.close();
                } catch (IOException exception) {
                    FMLLog.getLogger()
                        .warn("Failed to close resource pack archive {}", pack.getPackName(), exception);
                }
            }
        }
    }
}
