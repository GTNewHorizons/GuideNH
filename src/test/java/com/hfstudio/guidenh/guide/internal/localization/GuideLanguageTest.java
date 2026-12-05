package com.hfstudio.guidenh.guide.internal.localization;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import net.minecraft.util.ResourceLocation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.hfstudio.guidenh.config.GuideLanguageConfig;
import com.hfstudio.guidenh.guide.internal.DirectoryResourcePack;
import com.hfstudio.guidenh.guide.internal.GuideLightweightReloadService;
import com.hfstudio.guidenh.guide.internal.datadriven.DataDrivenGuideLoader;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;

class GuideLanguageTest {

    @TempDir
    Path temp;

    @AfterEach
    void resetLanguage() {
        GuideLanguageConfig.language = "";
        DataDrivenGuideLoader.scanAndBuildAll("guidenh", List.of());
        GuideLanguageIndex.clear();
    }

    @Test
    void translatesInterfaceUsingPackOrderAndEnglishFallback() throws IOException {
        var base = pack("base", "assets/guidenh/lang/en_US.lang", "guidenh.title=Guide\nguidenh.close=Close\n");
        write(base.getRoot(), "assets/guidenh/lang/zh_CN.lang", "guidenh.title=指南\n");
        var overlay = pack("overlay", "guidenh/lang/zh_cn.lang", "guidenh.title=手册\n");
        DataDrivenGuideLoader.scanAndBuildAll("guidenh", List.of(base, overlay));

        GuideLanguageConfig.language = "zh_CN";
        assertEquals("zh_cn", LangUtil.getCurrentLanguage());
        assertEquals("手册", GuideLanguage.text("guidenh.title"));
        assertEquals("Close", GuideLanguage.text("guidenh.close"));
        assertEquals(Set.of("en_us", "zh_cn"), GuideLanguageIndex.getAvailableLanguages(Set.of("guidenh")));
    }

    @Test
    void scopedExportLanguageTakesPrecedenceOverTheGuidePreference() throws IOException {
        var pack = pack("site", "assets/guidenh/lang/en_US.lang", "guidenh.control=Layer\n");
        write(pack.getRoot(), "assets/guidenh/lang/zh_CN.lang", "guidenh.control=层\n");
        DataDrivenGuideLoader.scanAndBuildAll("guidenh", List.of(pack));
        GuideLanguageConfig.language = "zh_CN";

        try (var ignored = GuideLanguage.useLanguage("en_US")) {
            assertEquals("en_us", LangUtil.getCurrentLanguage());
            assertEquals("Layer", GuideLanguage.text("guidenh.control"));
            assertEquals("Layer", GuideLanguage.format("guidenh.control"));
        }

        assertEquals("zh_cn", LangUtil.getCurrentLanguage());
        assertEquals("层", GuideLanguage.text("guidenh.control"));
    }

    @Test
    void includesLanguagesWithPageKeysFromOtherDomains() throws IOException {
        var pack = pack(
            "translations",
            "assets/translationpack/lang/ru_RU.lang",
            "guidenh.page.example.guidenh.index=# Перевод\n");
        write(pack.getRoot(), "assets/translationpack/lang/de_DE.lang", "unrelated.title=Titel\n");
        DataDrivenGuideLoader.scanAndBuildAll("guidenh", List.of(pack));

        assertEquals(Set.of("ru_ru"), GuideLanguageIndex.getAvailableLanguages(Set.of("example")));
        assertEquals("# Перевод", GuideLanguageIndex.getPageValue("ru_ru", "guidenh.page.example.guidenh.index"));
    }

    @Test
    void loadsTranslatedMarkdownAndFallsBackToTheGuidesDefaultLanguage() throws IOException {
        var base = pack("base", "assets/example/guidenh/_en_us/index.md", "# Default page");
        write(base.getRoot(), "assets/example/guidenh/_en_us/other.md", "# Default only");
        write(base.getRoot(), "assets/example/guidenh/shared.md", "# Shared page");
        write(base.getRoot(), "assets/example/guidenh/_en_us/localized.md", "# Base");
        var overlay = pack("overlay", "example/guidenh/_ru_ru/index.md", "# Перевод");
        write(overlay.getRoot(), "example/guidenh/_zh_cn/shared.md", "# 专用页面");
        write(overlay.getRoot(), "example/lang/ru_RU.lang", "guidenh.page.example.guidenh.localized=# Второй перевод");
        var scan = DataDrivenGuideLoader.scanAndBuildAll("guidenh", List.of(base, overlay));
        var guideId = new ResourceLocation("example", "guidenh");
        GuideLanguageConfig.language = "ru_ru";

        var pages = GuideLightweightReloadService.loadPages(
            null,
            guideId,
            "guidenh",
            "en_us",
            LangUtil.getCurrentLanguage(),
            scan.pagePaths(),
            List.of(base, overlay));

        assertEquals(
            "# Перевод",
            pages.get(new ResourceLocation("example", "index.md"))
                .getSource());
        assertEquals(
            "# Default only",
            pages.get(new ResourceLocation("example", "other.md"))
                .getSource());
        assertEquals(
            "# Shared page",
            pages.get(new ResourceLocation("example", "shared.md"))
                .getSource());
        assertEquals(
            "# Второй перевод",
            pages.get(new ResourceLocation("example", "localized.md"))
                .getSource());
    }

    private DirectoryResourcePack pack(String name, String path, String contents) throws IOException {
        Path root = temp.resolve(name);
        write(root, path, contents);
        return new DirectoryResourcePack(name, root);
    }

    private static void write(Path root, String path, String contents) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, contents);
    }
}
