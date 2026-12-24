package io.github.initdv.lectura;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;

/**
 * Proposition de mise à jour : une carte glisse depuis le bas, propose la version, télécharge avec une
 * progression animée, puis ouvre l’installateur système. Vérification automatique une fois par jour,
 * ou à la demande depuis le menu Application.
 */
final class UpdatePrompt {
    /** Délai minimum entre deux vérifications automatiques réussies (évite les appels répétés). */
    private static final long QUIET = 5L * 60 * 1000;
    private final MainActivity a;
    private final Ui u;
    private FrameLayout card;
    private String shownVersion = "";
    private boolean busy;

    UpdatePrompt(MainActivity a) {
        this.a = a;
        this.u = a.ui;
    }

    /** Vérifie la version publiée à chaque lancement (automatique) ou à la demande. Sans case à cocher. */
    void check(boolean manual) {
        if (busy) return;
        if (!a.online()) {
            if (manual) a.note(a.t("app.maj.pasReseau"), "warn");
            return;
        }
        long now = System.currentTimeMillis();
        if (!manual && now - a.db.settings.optLong("dernierVerifMaj") < QUIET) return;
        busy = true;
        new Thread(() -> {
            Updater.Release release = null;
            boolean failed = false;
            try {
                release = Updater.latest(Updater.installedCode(a), a.db.settings.optBoolean("majPrerelease", false));
            } catch (IOException e) {
                failed = true;
            }
            Updater.Release found = release;
            boolean error = failed;
            a.handler.post(() -> {
                busy = false;
                if (!error) a.db.set("dernierVerifMaj", now);
                if (error) {
                    if (manual) a.note(a.t("app.maj.erreur"), "warn");
                } else if (found != null) {
                    show(found);
                } else if (manual) {
                    a.note(a.t("app.maj.aJour"), "ok");
                }
            });
        }, "lectura-maj").start();
    }

    private void show(Updater.Release r) {
        if (card != null && shownVersion.equals(r.version)) return;
        hide(false);
        shownVersion = r.version;
        FrameLayout layer = new FrameLayout(a);
        LinearLayout box = u.col();
        box.setBackground(u.shape(u.surface, u.radiusLg, u.accent, 1));
        u.pad(box, 16, 14, 16, 14);
        box.setElevation(u.f(14));

        LinearLayout head = u.row();
        View icon = new View(a);
        icon.setBackground(u.iconDrawable("download", 26, u.accentText));
        head.addView(icon, u.lp(30, 30));
        u.gap(head, 10);
        TextView title = u.heading(a.t("app.maj.titre", "v", r.version), 2);
        title.setMaxLines(2);
        u.grow(head, title);
        box.addView(head);

        TextView size = u.small(a.t("app.maj.taille", "taille", Refs.size(r.size)));
        u.add(box, size, 4);

        String notes = UpdateChoice.visibleNotes(r.notes).replaceAll("[#*`]", "").trim();
        if (!notes.isEmpty()) {
            TextView body = u.small(notes.length() > 260 ? notes.substring(0, 260) + "…" : notes);
            body.setMaxLines(5);
            u.add(box, body, 8);
        }

        ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(u.accent));
        bar.setVisibility(View.INVISIBLE);
        u.add(box, bar, 10);
        TextView status = u.small(" ");
        status.setVisibility(View.INVISIBLE);
        u.add(box, status, 6);

        LinearLayout buttons = u.row();
        buttons.setGravity(Gravity.END);
        TextView later = u.button(a.t("app.maj.plusTard"), null, false, true, () -> hide(true));
        later.setMinimumHeight(u.d(44));
        TextView go = u.button(a.t("app.maj.maintenant"), "download", true, false, () -> { });
        go.setMinimumHeight(u.d(44));
        buttons.addView(later, u.lp(Ui.WRAP, 44));
        u.gap(buttons, 8);
        buttons.addView(go, u.lp(Ui.WRAP, 44));
        u.add(box, buttons, 12);

        FrameLayout.LayoutParams lp = u.fp(Ui.MATCH, Ui.WRAP, Gravity.BOTTOM);
        lp.leftMargin = lp.rightMargin = u.d(12);
        lp.bottomMargin = u.d(12);
        layer.addView(box, lp);
        a.root.addView(layer, u.fp(Ui.MATCH, Ui.MATCH, Gravity.TOP));
        card = layer;

        // Entrée : la carte glisse depuis le bas avec un léger rebond. Sans animation, elle apparaît d’un coup.
        if (!a.reduced()) {
            box.setTranslationY(u.f(240));
            box.animate().translationY(0).setDuration(420).setInterpolator(new OvershootInterpolator(0.9f)).start();
            layer.setAlpha(0f);
            layer.animate().alpha(1f).setDuration(220).start();
        }
        later.setContentDescription(a.t("app.maj.plusTard"));
        final FrameLayout shown = layer;

        go.setOnClickListener(v -> {
            if (busy) return;
            if (go.getTag() != null) {
                install(r, (File) go.getTag());
                return;
            }
            busy = true;
            go.setEnabled(false);
            later.setEnabled(false);
            bar.setVisibility(View.VISIBLE);
            status.setVisibility(View.VISIBLE);
            status.setText(a.t("app.maj.telechargement", "n", 0) + " · 0 / " + Refs.size(r.size));
            ObjectAnimator bob = ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y, 0f, -u.f(6), 0f);
            bob.setDuration(700);
            bob.setRepeatCount(ValueAnimator.INFINITE);
            if (!a.reduced()) bob.start();
            new Thread(() -> {
                try {
                    File apk = Updater.download(a, r, (done, total) -> a.handler.post(() -> {
                        int percent = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
                        bar.setProgress(percent * 10);
                        status.setText(a.t("app.maj.telechargement", "n", percent) + " · " + Refs.size(done) + " / " + Refs.size(total > 0 ? total : r.size));
                    }));
                    a.handler.post(() -> {
                        busy = false;
                        bob.cancel();
                        icon.setTranslationY(0);
                        if (card != shown) return; // La carte a été fermée pendant le téléchargement.
                        status.setText(a.t("app.maj.pret"));
                        go.setTag(apk);
                        go.setText(a.t("app.maj.installer"));
                        go.setEnabled(true);
                        later.setEnabled(true);
                        pulse(go);
                    });
                } catch (IOException e) {
                    a.handler.post(() -> {
                        busy = false;
                        bob.cancel();
                        icon.setTranslationY(0);
                        status.setText(a.t("app.maj.echec"));
                        go.setEnabled(true);
                        later.setEnabled(true);
                    });
                }
            }, "lectura-update").start();
        });
    }

    private void install(Updater.Release r, File apk) {
        if (!a.getPackageManager().canRequestPackageInstalls()) {
            a.note(a.t("app.maj.autoriser"), "warn", 6000);
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    android.net.Uri.parse("package:" + a.getPackageName())));
            } catch (Exception ignored) {
                // Le réglage n’existe pas sur cet appareil : la note suffit.
            }
            return;
        }
        try {
            a.startActivity(Updater.installIntent(a, apk, r));
            a.usage.event("mise-a-jour", "etat", "installeur");
        } catch (RuntimeException e) {
            a.note(a.t("app.maj.echec"), "error");
        }
    }

    private void pulse(View v) {
        if (a.reduced()) return;
        v.animate().scaleX(1.06f).scaleY(1.06f).setDuration(160).setInterpolator(new DecelerateInterpolator())
            .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(200).start()).start();
    }

    /** Retire la carte, en la faisant descendre si demandé. */
    void hide(boolean animated) {
        final FrameLayout gone = card;
        card = null;
        if (gone == null) return;
        if (animated && !a.reduced()) {
            gone.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                if (gone.getParent() instanceof FrameLayout) ((FrameLayout) gone.getParent()).removeView(gone);
            }).start();
        } else if (gone.getParent() instanceof FrameLayout) {
            ((FrameLayout) gone.getParent()).removeView(gone);
        }
    }
}
