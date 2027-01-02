package io.github.initdv.lectura;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Affiche un hologramme de l’Atlas (SVG) dans une WebView sans JavaScript, sans réseau, sans fichiers.
 * Le SVG est intégré comme image data: ; la politique de contenu (CSP) interdit tout le reste.
 * La zone est inerte : pas de liens, pas de menu contextuel, pas de sélection.
 */
final class HoloView extends WebView {
    /** Interrupteur prévu par le producteur : coupe toutes les animations du SVG. */
    static final String MOTION_OFF = "atlas-motion-off";
    private static final Pattern ROOT = Pattern.compile("<svg\\b([^>]*)>");
    private static final Pattern CLASS = Pattern.compile("\\sclass=\"([^\"]*)\"");

    /** Réglage au doigt : glisser déplace, pincer agrandit ou réduit. Reçoit des deltas en pixels. */
    interface Placement {
        void drag(float dx, float dy);
        void scale(float factor);
        void release();
    }

    private Placement placement;
    private final ScaleGestureDetector scaleDetector;
    private float lastX, lastY;
    private boolean dragging;

    HoloView(Context context) {
        this(context, null);
    }

    HoloView(Context context, Placement placement) {
        super(context);
        this.placement = placement;
        this.scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                if (HoloView.this.placement != null) HoloView.this.placement.scale(d.getScaleFactor());
                return true;
            }
        });
        WebSettings s = getSettings();
        s.setJavaScriptEnabled(false);
        s.setBlockNetworkLoads(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setDomStorageEnabled(false);
        s.setDatabaseEnabled(false);
        s.setGeolocationEnabled(false);
        s.setSupportMultipleWindows(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setSaveFormData(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        setBackgroundColor(Color.TRANSPARENT);
        setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true; // Aucune navigation : la zone ne mène nulle part.
            }
            @Override public void onPageFinished(WebView view, String url) { pageFinished(); }
        });
        setLongClickable(false);
        setHapticFeedbackEnabled(false);
        setOnLongClickListener(v -> true);
        setOnCreateContextMenuListener(null);
        setClickable(false);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setVerticalScrollBarEnabled(false);
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(View.OVER_SCROLL_NEVER);
    }

    /** Affiche le SVG ; {@code reduce} pose la classe qui arrête les animations. */
    /** Export : les animations suivent le temps de la source, pas l’horloge du chargement (voir {@link #seekSource}). */
    void sourceClock() { sourceClock = true; }
    private boolean sourceClock;
    /** Peint la page dans une image jetée (préparation, pas de dessin à l’export). */
    private void warm() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        draw(new Canvas(b));
        b.recycle();
    }
    private int seeks, sansAnimation;

    /** Export : place les animations à {@code ms} (temps de la source, depuis le début de la fenêtre). */
    void seekSource(double ms) {
        if (!sourceClock || !pageReady) return;
        evaluateJavascript("lecturaTo(" + (Math.round(ms * 10) / 10.0) + ")", result -> {
            seeks++;
            if ("-1".equals(result)) sansAnimation++;
        });
    }
    /** Nombre de placements appliqués et nombre sans animation (preuve). */
    String seekReport() { return seeks + " placements, " + sansAnimation + " sans animation"; }

    /** Export : SVG dans la page (et non dans une image), pour que ses animations soient pilotées par la vidéo. */
    static String inlineDocument(byte[] svg, boolean reduce) {
        String text = new String(svg, StandardCharsets.UTF_8).replaceFirst("^\\s*<\\?xml[^>]*>", "").replaceFirst("<!DOCTYPE[^>]*>", "");
        if (reduce) text = withRootClass(text, MOTION_OFF);
        return "<!doctype html><html><head><meta charset=\"utf-8\">"
            + "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'\">"
            + "<style>html,body{margin:0;height:100%;overflow:hidden;background:transparent}"
            + "svg{display:block;width:100%;height:100%}</style>"
            + "</head><body>" + text + "<script>" + LECTURA_CLOCK + "</script></body></html>";
    }
    /** Animations SVG et CSS arrêtées, puis placées à un temps donné (ms). Renvoie le temps appliqué, ou -1 sans animation. */
    private static final String LECTURA_CLOCK =
        "function lecturaPause(){var s=document.querySelector('svg');if(s&&s.pauseAnimations){s.pauseAnimations();s.setCurrentTime(0);}"
        + "if(document.getAnimations){document.getAnimations().forEach(function(a){a.pause();a.currentTime=0;});}}"
        + "function lecturaTo(ms){var s=document.querySelector('svg');if(s&&s.pauseAnimations){s.pauseAnimations();s.setCurrentTime(ms/1000);}"
        + "var t=-1;if(document.getAnimations){document.getAnimations().forEach(function(a){a.pause();a.currentTime=ms;if(t<0)t=a.currentTime;});}return t;}";

    void show(byte[] svg, boolean reduce) {
        pageReady = false;
        shownAtNs = System.nanoTime();
        loadDataWithBaseURL(null, sourceClock ? inlineDocument(svg, reduce) : document(svg, reduce), "text/html", "UTF-8", null);
    }

    /** Fin du chargement de la page demandée : elle peut être dessinée (export). Ne dépend pas de l’affichage à l’écran. */
    private void pageFinished() {
        readyAtNs = System.nanoTime();
        pageReady = true;
        if (sourceClock) {
            evaluateJavascript("lecturaPause()", null);
            // La WebView ne peint la page qu’à la demande : on la peint avant la fenêtre, hors de l’image de l’export.
            warm();
            postDelayed(this::warm, 150);
        }
        readyDelays.add((readyAtNs - shownAtNs) / 1_000_000);
        if (readyDelays.size() > 24) readyDelays.remove(0);
    }

    private volatile boolean pageReady;
    private long shownAtNs = -1, readyAtNs = -1;
    private final java.util.List<Long> readyDelays = new java.util.ArrayList<>();

    /** La dernière page demandée est-elle chargée ? */
    boolean pageReady() { return pageReady; }
    /** Délais de chargement mesurés (ms), les plus récents en dernier (diagnostic). */
    String readyReport() { return readyDelays.isEmpty() ? "aucun" : readyDelays.toString(); }

    /** Vide la zone et libère la page. */
    void clear() {
        stopLoading();
        loadUrl("about:blank");
    }

    /** Document HTML minimal : une seule image data:, mise à l’échelle sans déformation. */
    static String document(byte[] svg, boolean reduce) {
        String text = new String(svg, StandardCharsets.UTF_8);
        if (reduce) text = withRootClass(text, MOTION_OFF);
        String uri = "data:image/svg+xml;base64," + Base64.encodeToString(text.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        return "<!doctype html><html><head><meta charset=\"utf-8\">"
            + "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; img-src data:; style-src 'unsafe-inline'\">"
            + "<style>html,body{margin:0;height:100%;overflow:hidden;background:transparent}"
            + "img{display:block;width:100%;height:100%;object-fit:contain;border:0}</style>"
            + "</head><body><img alt=\"\" src=\"" + uri + "\"></body></html>";
    }

    /** Ajoute {@code cls} à la racine {@code <svg>} sans toucher au reste du document. */
    static String withRootClass(String svg, String cls) {
        Matcher root = ROOT.matcher(svg);
        if (!root.find()) throw new IllegalArgumentException("SVG sans racine");
        String attributes = root.group(1);
        Matcher existing = CLASS.matcher(attributes);
        if (existing.find()) attributes = existing.replaceFirst(" class=\"$1 " + cls + "\"");
        else attributes = attributes + " class=\"" + cls + "\"";
        return svg.substring(0, root.start()) + "<svg" + attributes + ">" + svg.substring(root.end());
    }

    /** Le geste ne sert qu’au réglage de l’hologramme : rien n’atteint la page ni la scène. */
    @Override public boolean onTouchEvent(MotionEvent e) {
        scaleDetector.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = e.getRawX();
                lastY = e.getRawY();
                dragging = true;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                dragging = false;
                break;
            case MotionEvent.ACTION_POINTER_UP: {
                int remaining = e.getActionIndex() == 0 ? 1 : 0;
                lastX = e.getRawX(remaining);
                lastY = e.getRawY(remaining);
                dragging = true;
                break;
            }
            case MotionEvent.ACTION_MOVE:
                if (dragging && !scaleDetector.isInProgress() && e.getPointerCount() == 1 && placement != null) {
                    placement.drag(e.getRawX() - lastX, e.getRawY() - lastY);
                }
                lastX = e.getRawX();
                lastY = e.getRawY();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                if (placement != null) placement.release();
                break;
            default:
                break;
        }
        return true;
    }
}
