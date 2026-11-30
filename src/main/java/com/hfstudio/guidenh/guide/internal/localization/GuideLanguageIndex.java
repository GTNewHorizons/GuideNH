package com.hfstudio.guidenh.guide.internal.localization;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;

import com.hfstudio.guidenh.guide.internal.datadriven.DataDrivenGuideLoader;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;

/**
 * Shared language index for normal runtime strings and large localized guide pages.
 * <p/>
 * Each matching .lang file is scanned once per language. Normal strings are retained in the
 * runtime snapshot, while page translations retain only their source locations and are read on
 * demand to keep large page bodies out of the index.
 */
public class GuideLanguageIndex {

    private static final String PAGE_LANG_KEY_PREFIX = "guidenh.page.";
    // Matches the numeric format placeholders normalized by StringTranslate.parseLangFile.
    private static final Pattern NUMERIC_LANG_VARIABLE = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");
    private static final Object LOCK = new Object();

    private static volatile Map<String, IndexedLanguage> indexedLanguages = Map.of();

    private GuideLanguageIndex() {}

    private record PageSource(IResourcePack pack, String path) {}

    private record IndexedLanguage(Map<String, String> plainTranslations, Map<String, List<PageSource>> pageSources) {}

    public static void clear() {
        synchronized (LOCK) {
            indexedLanguages = Map.of();
        }
    }

    public static void indexLanguage(@Nullable String language) {
        if (language == null) return;
        getOrBuild(LangUtil.normalizeLanguage(language));
    }

    public static Set<String> getAvailableLanguages(Set<String> domains) {
        var languages = new HashSet<String>();
        var otherSources = new HashMap<String, List<PageSource>>();
        for (IResourcePack pack : DataDrivenGuideLoader.getLastActiveResourcePacks()) {
            for (String path : DataDrivenGuideLoader.getLangFilePaths(pack)) {
                ResourceLocation location = getLangResourceLocation(path);
                if (location == null) continue;
                String name = location.getResourcePath();
                String code = name.substring(name.lastIndexOf('/') + 1, name.length() - ".lang".length());
                if (!LangUtil.isLanguageCode(code)) continue;
                String language = LangUtil.normalizeLanguage(code);
                if (domains.contains(location.getResourceDomain())) {
                    languages.add(language);
                } else {
                    otherSources.computeIfAbsent(language, ignored -> new ArrayList<>())
                        .add(new PageSource(pack, path));
                }
            }
        }
        for (var entry : otherSources.entrySet()) {
            if (!languages.contains(entry.getKey()) && entry.getValue()
                .stream()
                .anyMatch(GuideLanguageIndex::hasPageKeys)) {
                languages.add(entry.getKey());
            }
        }
        return languages;
    }

    private static boolean hasPageKeys(PageSource source) {
        ResourceLocation location = getLangResourceLocation(source.path());
        if (location == null || !resourceExists(source.pack(), location)) return false;
        try (var input = source.pack()
            .getInputStream(location); var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            var entries = new LangEntryReader(reader);
            while (entries.next()) {
                if (isPageLangKey(entries.key())) return true;
            }
        } catch (IOException | RuntimeException ignored) {}
        return false;
    }

    public static @Nullable String getValue(String language, String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }

        String normalized = LangUtil.normalizeLanguage(language);
        return getOrBuild(normalized).plainTranslations()
            .get(key);
    }

    public static @Nullable String getPageValue(String language, String key) {
        if (!isPageLangKey(key)) {
            return null;
        }

        String normalized = LangUtil.normalizeLanguage(language);
        return loadPageValue(getOrBuild(normalized), key);
    }

    public static boolean isPageLangKey(@Nullable String key) {
        return key != null && key.startsWith(PAGE_LANG_KEY_PREFIX);
    }

    private static IndexedLanguage getOrBuild(String language) {
        IndexedLanguage data = indexedLanguages.get(language);
        if (data != null) return data;

        synchronized (LOCK) {
            data = indexedLanguages.get(language);
            if (data != null) return data;

            data = buildIndex(language);
            Map<String, IndexedLanguage> updated = new HashMap<>(indexedLanguages);
            updated.put(language, data);
            indexedLanguages = updated;
            return data;
        }
    }

    private static IndexedLanguage buildIndex(String language) {
        Map<String, String> plainTranslations = new LinkedHashMap<>();
        Map<String, List<PageSource>> pageSources = new LinkedHashMap<>();

        for (IResourcePack pack : DataDrivenGuideLoader.getLastActiveResourcePacks()) {
            for (String path : DataDrivenGuideLoader.getLangFilePaths(pack)) {
                int fileNameStart = path.lastIndexOf('/') + 1;
                if (fileNameStart <= 0 || !isMatchingLangFile(path.substring(fileNameStart), language)) {
                    continue;
                }

                indexLangFile(pack, path, plainTranslations, pageSources);
            }
        }

        return new IndexedLanguage(plainTranslations, pageSources);
    }

    private static @Nullable String loadPageValue(IndexedLanguage data, String key) {
        List<PageSource> matchingSources = data.pageSources()
            .get(key);
        if (matchingSources == null) {
            return null;
        }

        String result = null;
        for (PageSource source : matchingSources) {
            String value = readLangValue(source.pack(), source.path(), key);
            if (value != null) {
                // Sources are collected in effective pack order; later values override earlier ones.
                result = value;
            }
        }
        return result;
    }

    private static void indexLangFile(IResourcePack resourcePack, String entryPath,
        Map<String, String> plainTranslations, Map<String, List<PageSource>> pageSources) {

        ResourceLocation location = getLangResourceLocation(entryPath);
        if (location == null || !resourceExists(resourcePack, location)) {
            return;
        }

        try (var input = resourcePack.getInputStream(location);
            var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {

            var entries = new LangEntryReader(reader);
            PageSource pageSource = null;

            while (entries.next()) {
                String key = entries.key();

                if (isPageLangKey(key)) {
                    if (pageSource == null) {
                        pageSource = new PageSource(resourcePack, entryPath);
                    }

                    List<PageSource> sources = pageSources.computeIfAbsent(key, k -> new ArrayList<>());
                    // A key can theoretically occur more than once in one file
                    if (sources.isEmpty() || sources.getLast() != pageSource) {
                        sources.add(pageSource);
                    }
                    continue;
                }

                plainTranslations.put(key, normalizeTranslation(entries.readValue()));
            }
        } catch (IOException | RuntimeException ignored) {}
    }

    private static @Nullable String readLangValue(IResourcePack resourcePack, String entryPath, String key) {
        ResourceLocation location = getLangResourceLocation(entryPath);
        if (location == null || !resourceExists(resourcePack, location)) {
            return null;
        }

        try (var input = resourcePack.getInputStream(location);
            var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            var entries = new LangEntryReader(reader);

            while (entries.next()) {
                if (key.equals(entries.key())) {
                    return normalizeTranslation(entries.readValue());
                }
            }
        } catch (IOException | RuntimeException ignored) {}

        return null;
    }

    private static String normalizeTranslation(String value) {
        if (value.indexOf('%') >= 0) {
            return NUMERIC_LANG_VARIABLE.matcher(value)
                .replaceAll("%$1s");
        }
        return value;
    }

    private static @Nullable ResourceLocation getLangResourceLocation(@Nullable String entryPath) {
        if (entryPath == null || !entryPath.endsWith(".lang")) return null;
        if (entryPath.startsWith("assets/")) entryPath = entryPath.substring("assets/".length());

        int firstSlash = entryPath.indexOf('/');
        if (firstSlash <= 0) return null;

        return new ResourceLocation(entryPath.substring(0, firstSlash), entryPath.substring(firstSlash + 1));
    }

    private static boolean resourceExists(IResourcePack resourcePack, ResourceLocation location) {
        try {
            return resourcePack.resourceExists(location);
        } catch (RuntimeException ignored) {
            // Third-party resource packs occasionally implement a missing resource as a runtime failure.
            return false;
        }
    }

    private static boolean isMatchingLangFile(String fileName, String language) {
        if (!fileName.endsWith(".lang")) {
            return false;
        }
        return LangUtil.normalizeLanguage(fileName.substring(0, fileName.length() - 5))
            .equals(language);
    }
}
