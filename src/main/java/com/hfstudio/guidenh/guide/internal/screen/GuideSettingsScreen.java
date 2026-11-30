package com.hfstudio.guidenh.guide.internal.screen;

import com.hfstudio.guidenh.guide.internal.GuideScreen;
import com.hfstudio.guidenh.guide.internal.welcome.GuideWelcomeContent;
import com.hfstudio.guidenh.guide.internal.welcome.GuideWelcomeScreen;

public class GuideSettingsScreen extends GuideWelcomeScreen {

    public record Settings(float zoom, float margin, boolean pinned, int navigationWidth) {}

    public GuideSettingsScreen(GuideScreen book) {
        this(book, false);
    }

    public GuideSettingsScreen(GuideScreen book, boolean firstOpen) {
        super(book, GuideWelcomeContent.load(), firstOpen);
    }
}
