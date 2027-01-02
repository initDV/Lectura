package io.github.initdv.lectura;

import android.content.Context;

/**
 * Texte collé, sur le moteur Android réel (org.json compris) : les lettres Unicode stylées
 * (gras Facebook) deviennent des lettres normales ; une commande Unix est épelée par le G2P.
 */
final class TexteCollesChecks implements DeviceChecks.FeatureCheck {
    @Override public String run(DeviceChecks d,Context ctx)throws Exception{
        // 𝐠𝐫𝐚𝐬 (U+1D420, U+1D42B, U+1D41A, U+1D42C)
        String gras=Script.letters("\uD835\uDC20\uD835\uDC2B\uD835\uDC1A\uD835\uDC2C");
        DeviceChecks.require("gras".equals(gras),"Lettres grasses non normalisées : « "+gras+" »");
        String garde="« Élève » 🎉 • point";
        DeviceChecks.require(garde.equals(Script.letters(garde)),"Accents, guillemets, emoji ou puce modifiés : « "+Script.letters(garde)+" »");
        String epele=new Refs(ctx).phonetics().phrase("lscpu").replaceAll("[ˈ\\-\\s]","");
        DeviceChecks.require("ɛlɛssepey".equals(epele),"lscpu mal épelé : « "+epele+" » au lieu de « èl ès cé pé u »");
        return "lettres grasses normalisées, accents et emojis intacts, lscpu épelé « èl ès cé pé u »";
    }
}
