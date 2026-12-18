package io.github.initdv.lectura;

/**
 * Placement d’un hologramme dans la zone libre de l’Atlas : mise à l’échelle sans déformation (viewBox 480 × 300),
 * centrage par défaut, puis décalages et taille réglés par l’utilisateur. Fonction pure, testée sur la JVM.
 */
final class HoloPlacement {
    static final double WIDTH = 480, HEIGHT = 300;
    static final double SIZE_MIN = 50, SIZE_MAX = 200, SIZE_DEFAULT = 100;
    static final double OFFSET_MAX = 50;
    /** Marge intérieure : l’hologramme à 100 % occupe la zone sans la toucher. */
    static final double FIT = 0.96;

    private HoloPlacement() {}

    static double clampSize(double taille) { return Math.max(SIZE_MIN, Math.min(SIZE_MAX, taille)); }

    static double clampOffset(double pourcent) { return Math.max(-OFFSET_MAX, Math.min(OFFSET_MAX, pourcent)); }

    /**
     * Rectangle {x, y, w, h} de l’hologramme dans la zone (l, t, r, b).
     * taille en pourcentage (50 à 200) ; x et y : décalage en pourcentage de la largeur et de la hauteur de la zone.
     * Le centre reste dans la zone tant que l’hologramme y tient ; sinon il est centré.
     */
    static float[] rect(float l, float t, float r, float b, double taille, double x, double y) {
        double zw = r - l, zh = b - t;
        double fit = Math.min(zw / WIDTH, zh / HEIGHT) * FIT;
        double scale = Math.max(0, fit) * clampSize(taille) / SIZE_DEFAULT;
        double w = WIDTH * scale, h = HEIGHT * scale;
        double cx = l + zw / 2 + clampOffset(x) / 100 * zw;
        double cy = t + zh / 2 + clampOffset(y) / 100 * zh;
        cx = w <= zw ? Math.max(l + w / 2, Math.min(r - w / 2, cx)) : l + zw / 2;
        cy = h <= zh ? Math.max(t + h / 2, Math.min(b - h / 2, cy)) : t + zh / 2;
        return new float[] {(float) (cx - w / 2), (float) (cy - h / 2), (float) w, (float) h};
    }
}
