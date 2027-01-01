package com.hfstudio.structurelibexport;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Locale;

import net.minecraft.command.CommandException;

import org.jetbrains.annotations.Nullable;

import com.hfstudio.guidenh.guide.internal.resource.GuideExportPaths;
import com.hfstudio.guidenh.guide.internal.resource.GuideLocalPathPolicy;

public class StructureExportPaths {

    private static final int MAX_CONFIG_BYTES = 1024 * 1024;

    private StructureExportPaths() {}

    public static Path parseOutput(String value) {
        try {
            return GuideExportPaths.relative(value);
        } catch (IllegalArgumentException e) {
            throw new CommandException("Expected a relative screenshot directory.");
        }
    }

    public static Path prepareOutput(Path root, @Nullable Path requested) throws IOException {
        String name = requested == null ? StructureExportTimestamp.OUTPUT_FORMAT.format(LocalDateTime.now())
            : requested.toString();
        Path directory = GuideExportPaths.resolve(root, name);
        GuideExportPaths.prepareDirectory(directory);
        return directory;
    }

    public static String readConfig(String name) throws IOException {
        var policy = GuideLocalPathPolicy.forExport(Path.of("config", "guidenh", "structure_exports"));
        Path relative = GuideExportPaths.relative(name);
        if (!name.toLowerCase(Locale.ROOT)
            .endsWith(".json")) {
            throw new IOException("Expected a JSON export config");
        }
        Path path = policy.resolveExisting(relative);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Expected a regular export config file");
        }
        try (var input = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            byte[] data = input.readNBytes(MAX_CONFIG_BYTES + 1);
            if (data.length > MAX_CONFIG_BYTES) {
                throw new IOException("Export config exceeds " + MAX_CONFIG_BYTES + " bytes");
            }
            return StandardCharsets.UTF_8.newDecoder()
                .decode(ByteBuffer.wrap(data))
                .toString();
        }
    }
}
