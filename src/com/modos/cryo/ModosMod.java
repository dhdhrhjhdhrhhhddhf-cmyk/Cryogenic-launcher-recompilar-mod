package com.modos.cryo;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import com.russoviller.cryogenic.cmod.api.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Lado do launcher: a tela "Modos" com as engrenagens e o botão de aplicar. */
public final class ModosMod implements CryoMod {
    private CryoModApi api;
    private CryoModScreen screen;
    private CryoModUi ui;

    @Override
    public void onEnable(CryoModApi api) {
        this.api = api;
        api.addButton(new CryoModButton(
                "modos",
                "Modos",
                "Desempenho, economia de bateria e resfriar",
                null,
                s -> {
                    screen = s;
                    ui = s.getUi();
                    showModes();
                }));
    }

    @Override
    public void onDisable() { }

    // ---------- dados ----------

    private Map<String, String> cfg() { return Store.read(api.getPreferences(), "cfg"); }

    private void saveCfg(Map<String, String> m) { Store.write(api.getPreferences(), "cfg", m); }

    private String mode() {
        String m = cfg().get("mode");
        return m == null ? Spec.PERF : m;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    // ---------- telas ----------

    private void showModes() {
        final String cur = mode();
        Activity act = screen.getActivity();
        LinearLayout page = ui.column();
        page.addView(ui.title("Modos"));
        page.addView(ui.caption("Escolha como o jogo deve rodar. Toque em ⚙ Configurar para ligar ou desligar as opções de cada modo."));
        for (final String m : new String[]{Spec.PERF, Spec.ECO, Spec.COOL}) {
            boolean sel = m.equals(cur);
            page.addView(ui.divider());
            page.addView(ui.title(Spec.name(m) + (sel ? "  (ativo)" : "")));
            page.addView(ui.caption(Spec.desc(m)));
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            View pick = sel
                    ? ui.button("Escolhido", v -> { })
                    : ui.secondaryButton("Escolher", v -> choose(m));
            View gear = ui.secondaryButton("⚙ Configurar", v -> showConfig(m));
            row.addView(pick, weight());
            row.addView(gear, weight());
            page.addView(row);
        }
        page.addView(ui.divider());
        page.addView(ui.button("Aplicar modo na próxima partida", v -> apply()));
        page.addView(ui.secondaryButton("Voltar ao normal agora", v -> restoreNow()));
        page.addView(ui.caption("As opções valem só durante a partida. Ao sair do jogo, tudo volta ao normal."));
        screen.setContent(ui.scroll(page));
    }

    private void showConfig(final String mode) {
        Activity act = screen.getActivity();
        Map<String, String> c = cfg();
        LinearLayout page = ui.column();
        page.addView(ui.secondaryButton("Voltar", v -> showModes()));
        page.addView(ui.title("Configurar: " + Spec.name(mode)));
        for (final Spec.Opt o : Spec.opts(mode)) {
            page.addView(ui.divider());
            if (o.kind == Spec.TOGGLE) {
                LinearLayout row = new LinearLayout(act);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(ui.text(o.label), weight());
                Switch sw = new Switch(act);
                sw.setChecked(Spec.on(c, o));
                sw.setOnCheckedChangeListener((b, on) -> {
                    try {
                        Map<String, String> cc = cfg();
                        cc.put("o_" + o.id, on ? "1" : "0");
                        saveCfg(cc);
                    } catch (Exception e) {
                        api.log("Erro ao salvar opção: " + e);
                    }
                });
                row.addView(sw);
                page.addView(row);
            } else if (o.kind == Spec.FPS) {
                int cur = Spec.fps(c, o);
                page.addView(ui.text(o.label));
                LinearLayout seg = new LinearLayout(act);
                seg.setOrientation(LinearLayout.HORIZONTAL);
                for (final int n : new int[]{30, 45, 60}) {
                    View b = n == cur
                            ? ui.button(String.valueOf(n), v -> { })
                            : ui.secondaryButton(String.valueOf(n), v -> {
                                Map<String, String> cc = cfg();
                                cc.put("f_" + o.id, String.valueOf(n));
                                saveCfg(cc);
                                showConfig(mode);
                            });
                    seg.addView(b, weight());
                }
                page.addView(seg);
            } else {
                page.addView(ui.text(o.label));
                page.addView(ui.caption(o.note));
            }
        }
        page.addView(ui.divider());
        page.addView(ui.caption("Estas opções valem só durante a partida. Ao sair do jogo, tudo volta ao normal."));
        screen.setContent(ui.scroll(page));
    }

    // ---------- ações ----------

    private void choose(String m) {
        Map<String, String> c = cfg();
        c.put("mode", m);
        saveCfg(c);
        showModes();
    }

    private void apply() {
        api.runInBackground(() -> {
            try {
                File gd = api.getGameDirectory();
                if (gd == null) {
                    api.toast("Não achei a pasta do jogo.");
                    return;
                }
                Map<String, String> old = Store.read(api.getPreferences(), "backup");
                if (!old.isEmpty()) OptionsFile.restore(old);
                Map<String, String> c = cfg();
                String mode = c.get("mode") == null ? Spec.PERF : c.get("mode");
                Map<String, String> backup = new HashMap<String, String>();
                OptionsFile.apply(gd, Spec.edits(c, mode), backup);
                Store.write(api.getPreferences(), "backup", backup);
                c.put("applied", "1");
                saveCfg(c);
                api.toast("Modo " + Spec.name(mode) + " pronto para a próxima partida.");
            } catch (Exception e) {
                api.log("Erro ao aplicar: " + e);
                api.toast("Erro ao aplicar o modo: " + e.getMessage());
            }
        });
    }

    private void restoreNow() {
        api.runInBackground(() -> {
            try {
                Map<String, String> old = Store.read(api.getPreferences(), "backup");
                if (!old.isEmpty()) OptionsFile.restore(old);
                Store.write(api.getPreferences(), "backup", new HashMap<String, String>());
                Map<String, String> c = cfg();
                c.remove("applied");
                saveCfg(c);
                api.toast("Tudo voltou ao normal.");
            } catch (Exception e) {
                api.log("Erro ao restaurar: " + e);
                api.toast("Erro ao restaurar: " + e.getMessage());
            }
        });
    }
}
