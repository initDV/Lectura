package io.github.initdv.lectura;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Contrôle JVM des animations CSS de l’Atlas, sur le vrai SVG CPU-013 (aucun Android). */
public final class HoloMotionCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.01; }

    public static void main(String[] args) throws Exception {
        String svg = new String(Files.readAllBytes(Paths.get(args[0])), "UTF-8");
        Matcher m = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL).matcher(svg);
        StringBuilder css = new StringBuilder();
        while (m.find()) css.append(m.group(1));
        HoloMotion motion = HoloMotion.parse(css.toString());

        check(motion.animates("atlas-motion"), "classe atlas-motion animée (flow)");
        check(motion.animates("atlas-motion bit"), "classe bit animée");
        check(motion.animates("atlas-motion result"), "classe result animée");
        check(motion.animates("atlas-motion parallax"), "classe parallax animée");
        check(!motion.animates("texte"), "élément sans atlas-motion : non animé");

        // flow (2 s, linear) : opacité 0,32 à 0 ; 1 à 50 % ; 0,42 à 100 % ; tirets de -32 à la fin.
        HoloMotion.Values f0 = motion.at("atlas-motion", 0);
        check(f0 != null && near(f0.opacity, 0.32) && near(f0.dashoffset, 0), "flow à 0 ms : opacité 0,32, décalage 0");
        HoloMotion.Values f1 = motion.at("atlas-motion", 1000);
        check(f1 != null && near(f1.opacity, 1), "flow à 1000 ms (50 %) : opacité 1");
        HoloMotion.Values f2 = motion.at("atlas-motion", 2000);
        check(f2 != null && near(f2.opacity, 0.32) && near(f2.dashoffset, 0), "flow à 2000 ms : reprise en boucle (0,32)");
        HoloMotion.Values fq = motion.at("atlas-motion", 500);
        check(fq != null && near(fq.opacity, 0.66) && near(fq.dashoffset, -8), "flow à 500 ms : opacité 0,66, décalage -8 (linéaire)");
        HoloMotion.Values fe = motion.at("atlas-motion", 1500);
        check(fe != null && near(fe.dashoffset, -24), "flow à 1500 ms : décalage -24 (linéaire)");

        // bit (2,1 s, ease-in-out) : x = 0 à 0 %, 82 à 82 %, 100 à 100 % ; opacité 0 à 0 %, 1 entre 12 % et 82 %.
        HoloMotion.Values b0 = motion.at("atlas-motion bit", 0);
        check(b0 != null && near(b0.tx, 0) && near(b0.opacity, 0), "bit à 0 : x 0, opacité 0");
        HoloMotion.Values b1 = motion.at("atlas-motion bit", 2100 * 0.82);
        check(b1 != null && near(b1.tx, 82), "bit à 82 % : x 82");
        HoloMotion.Values b2 = motion.at("atlas-motion bit", 2100 * 0.999);
        check(b2 != null && b2.tx > 99 && b2.opacity < 0.1, "bit en fin de cycle : x proche de 100, presque invisible");
        HoloMotion.Values bl = motion.at("atlas-motion bit", 2100 * 0.5);
        check(bl != null && bl.tx > 40 && bl.tx < 70, "bit à 50 % : x intermédiaire (ease-in-out)");
        check(near(HoloMotion.ease(new double[] {0.42, 0, 0.58, 1}, 0.5), 0.5), "ease-in-out : symétrique au milieu");

        // result (2,5 s) : opacité 0,16 jusqu’à 65 %, puis 1 à partir de 82 %.
        HoloMotion.Values r0 = motion.at("atlas-motion result", 0);
        check(r0 != null && near(r0.opacity, 0.16), "result à 0 : opacité 0,16");
        HoloMotion.Values r1 = motion.at("atlas-motion result", 2500 * 0.9);
        check(r1 != null && near(r1.opacity, 1), "result à 90 % : opacité 1");

        // parallax (8 s) : translation verticale, -1,5 au milieu.
        HoloMotion.Values p1 = motion.at("atlas-motion parallax", 4000);
        check(p1 != null && near(p1.ty, -1.5), "parallax à 50 % : translateY -1,5");

        check(motion.at("atlas-motion", 123) != null, "échantillonnage hors boucle sans erreur");
        System.out.println(failures == 0 ? "RESULTAT : animations conformes." : "RESULTAT : " + failures + " contrôle(s) en échec.");
        System.exit(failures == 0 ? 0 : 1);
    }
}
