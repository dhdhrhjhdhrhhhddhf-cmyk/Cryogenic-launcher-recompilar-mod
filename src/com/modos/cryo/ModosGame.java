package com.modos.cryo;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import com.russoviller.cryogenic.cmod.api.*;
import java.util.HashMap;
import java.util.Map;

/** Lado do jogo: ajusta o brilho só durante a partida e restaura tudo ao sair. */
public final class ModosGame implements CryoGameMod {

    @Override
    public void onGameStart(final CryoGameApi api) {
        try {
            CryoModPrefs p = api.getPreferences();
            Holder.prefs = p;
            Map<String, String> c = Store.read(p, "cfg");
            if (!"1".equals(c.get("applied"))) return;
            String mode = c.get("mode") == null ? Spec.PERF : c.get("mode");
            final float b = Spec.brightness(c, mode);
            if (b <= 0f) return;
            // Um item invisível só para pegar a janela do jogo.
            final TextView probe = api.getUi().chip("", true, null);
            probe.setAlpha(0f);
            probe.setClickable(false);
            api.addOverlayView(probe, Gravity.TOP | Gravity.START, 0, 0);
            api.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Activity a = findActivity(probe.getContext());
                        if (a == null) {
                            api.log("Modos: não consegui ajustar o brilho.");
                            return;
                        }
                        Window w = a.getWindow();
                        WindowManager.LayoutParams lp = w.getAttributes();
                        lp.screenBrightness = b; // vale só para esta janela e volta ao normal quando o jogo fecha
                        w.setAttributes(lp);
                    } catch (Throwable t) {
                        api.log("Modos: erro no brilho: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            api.log("Modos: erro ao iniciar: " + t);
        }
    }

    @Override
    public void onGameExit(int exitCode) {
        // O restante (options.txt) é restaurado aqui, no fim da partida.
        // As preferências só são acessíveis pela API recebida em onGameStart, por isso guardamos a referência.
        Holder.restore();
    }

    private static Activity findActivity(Context c) {
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    /** Guarda as preferências para usar em onGameExit. */
    static final class Holder {
        static CryoModPrefs prefs;

        static void restore() {
            try {
                if (prefs == null) return;
                Map<String, String> old = Store.read(prefs, "backup");
                if (!old.isEmpty()) OptionsFile.restore(old);
                Store.write(prefs, "backup", new HashMap<String, String>());
                Map<String, String> c = Store.read(prefs, "cfg");
                c.remove("applied");
                Store.write(prefs, "cfg", c);
            } catch (Throwable ignored) { }
        }
    }
}
