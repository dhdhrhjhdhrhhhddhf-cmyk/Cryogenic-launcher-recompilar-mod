package com.modos.cryo;

import com.russoviller.cryogenic.cmod.api.CryoModPrefs;
import java.util.LinkedHashMap;
import java.util.Map;

/** Guarda mapas chave=valor como texto nas preferências do mod (compartilhadas com o jogo). */
final class Store {
    private Store() {}

    static Map<String, String> read(CryoModPrefs p, String key) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        String s = p.getString(key, "");
        if (s == null || s.isEmpty()) return m;
        for (String line : s.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) m.put(line.substring(0, i), line.substring(i + 1));
        }
        return m;
    }

    static void write(CryoModPrefs p, String key, Map<String, String> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : m.entrySet()) {
            sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        }
        p.putString(key, sb.toString());
    }
}
