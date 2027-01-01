package com.hfstudio.guidenh.guide.internal.localization;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.jetbrains.annotations.Nullable;

import com.hfstudio.guidenh.guide.internal.resource.GuideExportPaths;

public class GuidePageLangDumpOutputPaths {

    private static final DateTimeFormatter DEFAULT_FOLDER_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private GuidePageLangDumpOutputPaths() {}

    public static Path resolveRequestedOrDefault(@Nullable String rawOutDir, Path workingRoot, LocalDateTime now)
        throws IOException {
        String folder = rawOutDir == null || rawOutDir.isBlank() ? DEFAULT_FOLDER_FORMAT.format(now) : rawOutDir.trim();
        return GuideExportPaths.resolve(workingRoot.resolve("config/guidenh/page-lang-dump"), folder);
    }
}
