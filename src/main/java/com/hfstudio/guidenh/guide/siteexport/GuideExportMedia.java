package com.hfstudio.guidenh.guide.siteexport;

import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.Set;

public enum GuideExportMedia {

    IMAGE(Set.of(".png", ".jpg", ".jpeg", ".gif", ".webp")),
    SOUND(Set.of(".ogg"));

    private final Set<String> extensions;

    private GuideExportMedia(Set<String> extensions) {
        this.extensions = extensions;
    }

    public String extension(String path) {
        int dot = path.lastIndexOf('.');
        if (dot < 0) return "";
        String suffix = path.substring(dot)
            .toLowerCase(Locale.ROOT);
        return extensions.contains(suffix) ? suffix : "";
    }

    public static boolean matches(String extension, byte[] bytes) {
        if (bytes == null || bytes.length < 12) return false;
        ByteBuffer header = ByteBuffer.wrap(bytes);
        return switch (extension) {
            case ".png" -> header.getLong(0) == 0x89504E470D0A1A0AL;
            case ".jpg", ".jpeg" -> header.getInt(0) >>> 8 == 0xFFD8FF;
            case ".gif" -> startsWith(bytes, 0, "GIF87a") || startsWith(bytes, 0, "GIF89a");
            case ".webp" -> startsWith(bytes, 0, "RIFF") && startsWith(bytes, 8, "WEBP");
            case ".ogg" -> startsWith(bytes, 0, "OggS") && bytes[4] == 0;
            default -> false;
        };
    }

    private static boolean startsWith(byte[] bytes, int offset, String signature) {
        for (int i = 0; i < signature.length(); i++) {
            if (bytes[offset + i] != signature.charAt(i)) return false;
        }
        return true;
    }
}
