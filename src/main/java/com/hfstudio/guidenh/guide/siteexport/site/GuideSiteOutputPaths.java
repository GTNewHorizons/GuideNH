package com.hfstudio.guidenh.guide.siteexport.site;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.jetbrains.annotations.Nullable;

import com.hfstudio.guidenh.guide.internal.resource.GuideLocalPathPolicy;

public class GuideSiteOutputPaths {

    private static final DateTimeFormatter DEFAULT_FOLDER_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private GuideSiteOutputPaths() {}

    public static Path resolveRequestedOrDefault(@Nullable String rawOutDir, Path workingRoot, LocalDateTime now)
        throws IOException {
        Path exportRoot = workingRoot.resolve(Paths.get("config", "guidenh", "site-export"))
            .toAbsolutePath()
            .normalize();
        if (rawOutDir != null && !rawOutDir.trim()
            .isEmpty()) {
            return new GuideLocalPathPolicy(exportRoot).resolveForWrite(Paths.get(rawOutDir.trim()));
        }

        return exportRoot.resolve(DEFAULT_FOLDER_FORMAT.format(now));
    }
}
