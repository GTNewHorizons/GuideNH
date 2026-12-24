package com.hfstudio.structurelibexport;

import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class StructureLibExportManifestWriter {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    public Path write(Path outputDirectory, StructureLibExportManifest manifest) throws Exception {
        return writeObject(outputDirectory, manifest);
    }

    public Path write(Path outputDirectory, GameSceneExportManifest manifest) throws Exception {
        return writeObject(outputDirectory, manifest);
    }

    private Path writeObject(Path outputDirectory, Object manifest) throws Exception {
        Files.createDirectories(outputDirectory);
        Path target = outputDirectory.resolve("manifest.json");
        try (Writer writer = Files.newBufferedWriter(
            target,
            StandardCharsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE,
            LinkOption.NOFOLLOW_LINKS)) {
            GSON.toJson(manifest, writer);
        }
        return target;
    }
}
