package io.github.initdv.lectura;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;

/** Hôte de test : une zone magenta de 480 × 250 px avec un HoloView centré, pour la sonde WebView. */
public final class HoloProbeActivity extends Activity {
    static final int WIDTH = 480, HEIGHT = 250;
    HoloView holo;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.MAGENTA);
        holo = new HoloView(this);
        root.addView(holo, new FrameLayout.LayoutParams(WIDTH, HEIGHT, Gravity.CENTER));
        setContentView(root);
    }
}
