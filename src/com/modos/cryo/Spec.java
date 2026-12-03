package com.modos.cryo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Define os modos, as opções de cada um e o efeito de cada opção. */
final class Spec {
    private Spec() {}

    static final String PERF = "perf", ECO = "eco", COOL = "cool";
    static final int TOGGLE = 0, FPS = 1, UNAVAILABLE = 2;

    static final class Opt {
        final String id, label, note;
        final int kind;
        final boolean def;
        Opt(String id, String label, int kind, boolean def, String note) {
            this.id = id; this.label = label; this.kind = kind; this.def = def; this.note = note;
        }
    }

    private static final String SHIZUKU = "Precisa de Shizuku ou root. Ainda não incluído nesta versão.";
    private static final String PERMISSAO = "Precisa de permissão extra do sistema. Ainda não incluído nesta versão.";

    static String name(String m) {
        if (ECO.equals(m)) return "Economia de bateria";
        if (COOL.equals(m)) return "Resfriar o celular";
        return "Desempenho";
    }

    static String desc(String m) {
        if (ECO.equals(m)) return "Menos consumo para jogar por mais tempo.";
        if (COOL.equals(m)) return "Alivia o aparelho quando ele começar a esquentar.";
        return "Máximo de FPS e mais distância de renderização.";
    }

    static List<Opt> opts(String m) {
        List<Opt> l = new ArrayList<Opt>();
        if (ECO.equals(m)) {
            l.add(new Opt("e_fps", "Limite de FPS", FPS, true, null));
            l.add(new Opt("e_dim", "Reduzir o brilho da tela", TOGGLE, true, null));
            l.add(new Opt("e_saver", "Ativar a economia de bateria do celular", UNAVAILABLE, false, PERMISSAO));
            l.add(new Opt("e_dark", "Ativar o modo escuro", UNAVAILABLE, false, PERMISSAO));
        } else if (COOL.equals(m)) {
            l.add(new Opt("c_fps", "Limite de FPS", FPS, true, null));
            l.add(new Opt("c_dim", "Brilho da tela no mínimo", TOGGLE, true, null));
            l.add(new Opt("c_shadow", "Desligar sombras", TOGGLE, true, null));
            l.add(new Opt("c_dist", "Distância de renderização 4", TOGGLE, true, null));
            l.add(new Opt("c_bg", "Fechar apps em segundo plano", UNAVAILABLE, false, SHIZUKU));
        } else {
            l.add(new Opt("p_fps", "FPS sem limite", TOGGLE, true, null));
            l.add(new Opt("p_dist", "Distância de renderização 12", TOGGLE, true, null));
            l.add(new Opt("p_ram", "Liberar RAM e fechar apps em segundo plano", UNAVAILABLE, false, SHIZUKU));
            l.add(new Opt("p_cache", "Limpar o cache de todos os apps", UNAVAILABLE, false, SHIZUKU));
            l.add(new Opt("p_freeze", "Congelar apps aleatórios (poupando conversa e sistema)", UNAVAILABLE, false, SHIZUKU));
        }
        return l;
    }

    static boolean on(Map<String, String> cfg, Opt o) {
        String v = cfg.get("o_" + o.id);
        return v == null ? o.def : "1".equals(v);
    }

    static int fps(Map<String, String> cfg, Opt o) {
        String v = cfg.get("f_" + o.id);
        if (v == null) return 60;
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return 60; }
    }

    private static Opt find(String mode, String id) {
        for (Opt o : opts(mode)) if (o.id.equals(id)) return o;
        return null;
    }

    /** Linhas do options.txt do Minecraft que o modo altera. */
    static Map<String, String> edits(Map<String, String> cfg, String mode) {
        Map<String, String> e = new LinkedHashMap<String, String>();
        if (ECO.equals(mode)) {
            e.put("maxFps", String.valueOf(fps(cfg, find(mode, "e_fps"))));
        } else if (COOL.equals(mode)) {
            e.put("maxFps", String.valueOf(fps(cfg, find(mode, "c_fps"))));
            if (on(cfg, find(mode, "c_shadow"))) e.put("entityShadows", "false");
            if (on(cfg, find(mode, "c_dist"))) e.put("renderDistance", "4");
        } else {
            if (on(cfg, find(mode, "p_fps"))) e.put("maxFps", "260");
            if (on(cfg, find(mode, "p_dist"))) e.put("renderDistance", "12");
        }
        return e;
    }

    /** Brilho da janela do jogo (0 a 1), ou -1 para não mexer. */
    static float brightness(Map<String, String> cfg, String mode) {
        if (ECO.equals(mode) && on(cfg, find(mode, "e_dim"))) return 0.3f;
        if (COOL.equals(mode) && on(cfg, find(mode, "c_dim"))) return 0.01f;
        return -1f;
    }
}
