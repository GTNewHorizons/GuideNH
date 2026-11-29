package com.hfstudio.guidenh.config;

import com.gtnewhorizon.gtnhlib.config.Config;
import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;
import com.hfstudio.guidenh.GuideNH;

@Config(modid = GuideNH.MODID, filename = "guidenh-client", configSubDirectory = "guidenh")
@Config.ExcludeFromAutoGui
public final class GuideLanguageConfig {

    @Config.DefaultString("")
    public static volatile String language = "";

    private GuideLanguageConfig() {}

    public static void register() {
        try {
            ConfigurationManager.registerConfig(GuideLanguageConfig.class);
        } catch (ConfigException e) {
            throw new IllegalStateException("Failed to register the GuideNH client config", e);
        }
    }

    public static void save() {
        ConfigurationManager.save(GuideLanguageConfig.class);
    }
}
