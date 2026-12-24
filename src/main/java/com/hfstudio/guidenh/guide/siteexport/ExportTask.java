package com.hfstudio.guidenh.guide.siteexport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hfstudio.guidenh.guide.Guide;
import com.hfstudio.guidenh.guide.compiler.ParsedGuidePage;
import com.hfstudio.guidenh.guide.internal.resource.GuideExportPaths;
import com.hfstudio.guidenh.guide.internal.resource.GuideResourceAccess;
import com.hfstudio.guidenh.guide.scene.support.GuideDebugLog;

public class ExportTask {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting()
        .disableHtmlEscaping()
        .serializeNulls()
        .create();

    private final Guide guide;
    private final Path outDir;
    private final Collector collector = new Collector();

    public ExportTask(Guide guide, Path outDir) {
        this.guide = guide;
        this.outDir = outDir;
    }

    public Result run() throws IOException {
        GuideExportPaths.prepareDirectory(outDir);
        Path pagesDir = outDir.resolve("pages");
        Files.createDirectories(pagesDir);

        List<String> pageIds = new ArrayList<>();
        int ok = 0;
        int failed = 0;

        for (ParsedGuidePage page : guide.getPages()) {
            try {
                ResourceLocation id = page.getId();
                Path rel = GuideExportPaths
                    .resolve(pagesDir, id.getResourceDomain() + "/" + id.getResourcePath() + ".json");
                PageJsonWriter.write(page, rel);
                pageIds.add(
                    page.getId()
                        .toString());
                ok++;
            } catch (Throwable t) {
                GuideDebugLog.warnAlways("[GuideNH] [ExportTask] Failed to export page {}", page.getId(), t);
                failed++;
            }
        }

        int assetsCopied = 0;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && mc.getResourceManager() != null) {
            Path assetsDir = outDir.resolve("assets");
            for (ResourceLocation id : collector.textures) {
                try {
                    String extension = GuideExportMedia.IMAGE.extension(id.getResourcePath());
                    if (extension.isEmpty()) continue;
                    Path dest = GuideExportPaths
                        .resolve(assetsDir, id.getResourceDomain() + "/" + id.getResourcePath());
                    byte[] bytes = GuideResourceAccess.readBytes(mc.getResourceManager(), id);
                    if (!GuideExportMedia.matches(extension, bytes)) continue;
                    Files.createDirectories(dest.getParent());
                    Files.write(dest, bytes, StandardOpenOption.CREATE_NEW);
                    assetsCopied++;
                } catch (IOException | IllegalArgumentException e) {
                    GuideDebugLog.warnAlways("[GuideNH] [ExportTask] Skipping unavailable asset {}", id, e);
                }
            }
        }

        // index.json
        Map<String, Object> index = new LinkedHashMap<>();
        index.put(
            "guideId",
            guide.getId()
                .toString());
        index.put("pages", pageIds);
        index.put("assetsCopied", assetsCopied);
        Files.writeString(outDir.resolve("index.json"), GSON.toJson(index), StandardOpenOption.CREATE_NEW);

        return new Result(ok, failed, assetsCopied, outDir);
    }

    public ResourceExporter getExporter() {
        return collector;
    }

    public record Result(int pagesExported, int pagesFailed, int assetsCopied, Path outDir) {}

    public class Collector implements ResourceExporter {

        private final Set<ResourceLocation> textures = new HashSet<>();
        private final Set<Item> items = new HashSet<>();

        @Override
        public Path getOutDir() {
            return outDir;
        }

        @Override
        public void referenceTexture(ResourceLocation textureId) {
            if (textureId != null) textures.add(textureId);
        }

        @Override
        public void referenceItem(Item item) {
            if (item != null) items.add(item);
        }
    }
}
