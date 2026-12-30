package io.github.initdv.lectura;

import android.content.Context;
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
    void show(byte[] svg, boolean reduce) {
        pageReady = false;
        shownAtNs = System.nanoTime();
        loadDataWithBaseURL(null, document(svg, reduce), "text/html", "UTF-8", null);
        awaitPage();
    }

    /**
     * Pose le signal « page dessinée » : la prochaine image réellement affichée rend la page prête. Sert au chargement
     * comme au redimensionnement (la vue refait son rendu). L’export n’utilise l’hologramme qu’une fois prêt.
     */
    void awaitPage() {
        final long seq = ++loads;
        pageReady = false;
        postVisualStateCallback(seq, new VisualStateCallback() {
            @Override public void onComplete(long requestId) {
                if (requestId != loads) return;
                readyAtNs = System.nanoTime();
                pageReady = true;
                readyDelays.add((readyAtNs - shownAtNs) / 1_000_000);
                if (onReady != null) onReady.run();
            }
        });
    }

    private long loads;
    private volatile boolean pageReady;
    private long shownAtNs = -1, readyAtNs = -1;
    private Runnable onReady;
    private final java.util.List<Long> readyDelays = new java.util.ArrayList<>();

    /** La dernière page demandée est-elle dessinée ? */
    boolean pageReady() { return pageReady; }
    /** Déclenché quand la page demandée est dessinée (reprise de l’export). */
    void onPageReady(Runnable r) { onReady = r; }
    /** Délais mesurés de chaque chargement, en ms, du plus ancien au plus récent (diagnostic). */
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
