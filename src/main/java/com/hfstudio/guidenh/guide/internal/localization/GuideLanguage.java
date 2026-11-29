package com.hfstudio.guidenh.guide.internal.localization;

import java.util.HashSet;
import java.util.IllegalFormatException;
import java.util.Set;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.Nullable;

import com.hfstudio.guidenh.GuideNH;
import com.hfstudio.guidenh.config.GuideLanguageConfig;
import com.hfstudio.guidenh.guide.internal.GuideRegistry;
import com.hfstudio.guidenh.guide.internal.datadriven.DataDrivenGuideLoader;
import com.hfstudio.guidenh.guide.internal.util.LangUtil;

public final class GuideLanguage {

    private static Set<String> availableLanguages = Set.of(LangUtil.ENGLISH_LANGUAGE);

    private GuideLanguage() {}

    public static String getOverride() {
        String configured = GuideLanguageConfig.language;
        return LangUtil.isLanguageCode(configured) ? LangUtil.normalizeLanguage(configured) : "";
    }

    public static Set<String> getAvailableLanguages() {
        return availableLanguages;
    }

    public static void updateAvailableLanguages(DataDrivenGuideLoader.ScanResult scan) {
        var languages = new HashSet<String>();
        var domains = new HashSet<String>();
        domains.add(GuideNH.MODID);
        for (var guide : GuideRegistry.getAll()) {
            domains.add(
                guide.getId()
                    .getResourceDomain());
            domains.add(guide.getDefaultNamespace());
        }
        for (var discovered : scan.discoveredLanguages()
            .values()) {
            languages.addAll(discovered);
        }
        languages.addAll(GuideLanguageIndex.getAvailableLanguages(domains));
        languages.add(LangUtil.ENGLISH_LANGUAGE);
        availableLanguages = Set.copyOf(languages);
    }

    public static String text(String key) {
        String language = getOverride();
        String translated = language.isEmpty() ? null : lookup(language, key);
        return translated != null ? translated : StatCollector.translateToLocal(key);
    }

    public static String format(String key, Object... args) {
        String translated = formatOverride(key, args);
        return translated != null ? translated : StatCollector.translateToLocalFormatted(key, args);
    }

    public static String formatClient(String key, Object... args) {
        String translated = formatOverride(key, args);
        return translated != null ? translated : I18n.format(key, args);
    }

    private static @Nullable String formatOverride(String key, Object[] args) {
        String language = getOverride();
        if (language.isEmpty()) return null;
        String translated = formatPattern(GuideLanguageIndex.getValue(language, key), args);
        if (translated == null && !LangUtil.ENGLISH_LANGUAGE.equals(language)) {
            translated = formatPattern(GuideLanguageIndex.getValue(LangUtil.ENGLISH_LANGUAGE, key), args);
        }
        return translated;
    }

    private static @Nullable String lookup(String language, String key) {
        String translated = GuideLanguageIndex.getValue(language, key);
        if (translated == null && !LangUtil.ENGLISH_LANGUAGE.equals(language)) {
            translated = GuideLanguageIndex.getValue(LangUtil.ENGLISH_LANGUAGE, key);
        }
        return translated;
    }

    private static @Nullable String formatPattern(@Nullable String pattern, Object[] args) {
        if (pattern == null) return null;
        try {
            return String.format(pattern, args);
        } catch (IllegalFormatException ignored) {
            return null;
        }
    }
}
