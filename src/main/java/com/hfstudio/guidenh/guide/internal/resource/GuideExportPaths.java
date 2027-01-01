package com.hfstudio.guidenh.guide.internal.resource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

public class GuideExportPaths {

    private static final Pattern DEVICE_NAME = Pattern
        .compile("(?i)(?:con|prn|aux|nul|com[1-9¹²³]|lpt[1-9¹²³]|conin\\$|conout\\$) *(?:\\..*)?");

    private GuideExportPaths() {}

    public static Path relative(String name) {
        String portable = name.replace('\\', '/');
        for (String part : portable.split("/", -1)) {
            if (part.isBlank() || part.endsWith(".")
                || part.endsWith(" ")
                || part.indexOf(':') >= 0
                || DEVICE_NAME.matcher(part)
                    .matches()) {
                throw new IllegalArgumentException("Expected a relative export path with ordinary file names");
            }
        }
        return Path.of(portable);
    }

    public static Path resolve(Path root, String name) throws IOException {
        return GuideLocalPathPolicy.forExport(root)
            .resolveForWrite(relative(name));
    }

    public static void prepareDirectory(Path directory) throws IOException {
        var policy = GuideLocalPathPolicy.forExport(directory);
        createEmptyDirectory(policy.resolveForWrite(policy.getRootDirectory()));
    }

    public static void prepareDirectory(Path root, String name) throws IOException {
        createEmptyDirectory(resolve(root, name));
    }

    private static void createEmptyDirectory(Path output) throws IOException {
        Files.createDirectories(output);
        try (var entries = Files.newDirectoryStream(output)) {
            if (entries.iterator()
                .hasNext()) {
                throw new IOException("Choose a new or empty export directory: " + output);
            }
        }
    }
}
