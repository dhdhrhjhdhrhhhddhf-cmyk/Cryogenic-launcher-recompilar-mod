package com.modos.cryo;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Altera o options.txt do Minecraft e guarda como estava antes, para restaurar depois. */
final class OptionsFile {
    private OptionsFile() {}

    static final String NONE = "~none~";

    static void apply(File gameDir, Map<String, String> edits, Map<String, String> backup) throws IOException {
        File f = new File(gameDir, "options.txt");
        List<String> lines = read(f);
        backup.put("path", f.getAbsolutePath());
        for (Map.Entry<String, String> e : edits.entrySet()) {
            String key = e.getKey();
            int i = find(lines, key);
            if (i >= 0) {
                backup.put("k:" + key, lines.get(i).substring(key.length() + 1));
                lines.set(i, key + ":" + e.getValue());
            } else {
                backup.put("k:" + key, NONE);
                lines.add(key + ":" + e.getValue());
            }
        }
        Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
    }

    static void restore(Map<String, String> backup) throws IOException {
        String path = backup.get("path");
        if (path == null) return;
        File f = new File(path);
        if (!f.exists()) return;
        List<String> lines = read(f);
        for (Map.Entry<String, String> e : backup.entrySet()) {
            if (!e.getKey().startsWith("k:")) continue;
            String key = e.getKey().substring(2);
            String orig = e.getValue();
            int i = find(lines, key);
            if (NONE.equals(orig)) {
                if (i >= 0) lines.remove(i);
            } else if (i >= 0) {
                lines.set(i, key + ":" + orig);
            } else {
                lines.add(key + ":" + orig);
            }
        }
        Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
    }

    private static List<String> read(File f) throws IOException {
        if (!f.exists()) return new ArrayList<String>();
        return new ArrayList<String>(Files.readAllLines(f.toPath(), StandardCharsets.UTF_8));
    }

    private static int find(List<String> lines, String key) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(key + ":")) return i;
        }
        return -1;
    }
}
