package com.hfstudio.structurelibexport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import net.minecraft.command.CommandException;

import com.hfstudio.guidenh.guide.internal.resource.GuideLocalPathPolicy;

/** Resolves the paths accepted by the structure export commands and their config files. */
public class StructureExportPaths {

    private StructureExportPaths() {}

    /** Resolves an output directory, relative to the game directory, that must stay inside {@code screenshots}. */
    public static Path resolveOutputDirectory(String rawPath) throws CommandException {
        return resolveInside(Paths.get("screenshots"), rawPath);
    }

    /** Finds a config file in the game directory or in {@code config/guidenh/structure_exports}. */
    public static Path resolveConfig(String rawPath) throws CommandException {
        Path gameDirectory = Paths.get("");
        Path requested = resolveInside(gameDirectory, rawPath);
        if (Files.isRegularFile(requested)) {
            return requested;
        }
        Path configRelative = resolveInside(gameDirectory, "config/guidenh/structure_exports/" + rawPath.trim());
        if (Files.isRegularFile(configRelative)) {
            return configRelative;
        }
        throw new CommandException("Structure export config not found: %s", rawPath);
    }

    private static Path resolveInside(Path root, String rawPath) throws CommandException {
        try {
            return new GuideLocalPathPolicy(root).resolveForWrite(
                Paths.get(rawPath.trim())
                    .toAbsolutePath());
        } catch (IOException | IllegalArgumentException e) {
            throw new CommandException("Invalid structure export path: %s", e.getMessage());
        }
    }
}
