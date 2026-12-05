package com.hfstudio.guidenh.guide.internal.data;

import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;

public interface LocalizationEnum {

    String getTranslationKey();

    default String text() {
        return GuideLanguage.text(getTranslationKey());
    }

    default String text(Object... args) {
        return GuideLanguage.format(getTranslationKey(), args);
    }

    default String withSuffix(String suffix) {
        return text() + suffix;
    }
}
