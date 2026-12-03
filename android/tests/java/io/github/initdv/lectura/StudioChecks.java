package io.github.initdv.lectura;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;
import android.widget.HorizontalScrollView;
import java.io.File;
import org.json.JSONObject;
import static io.github.initdv.lectura.DeviceChecks.require;

/** Landscape studio smoke test and the three requested visual proofs. */
final class StudioChecks implements DeviceChecks.FeatureCheck {
    @Override public String run(DeviceChecks d,Context ctx)throws Exception{
        MainActivity a=d.openResumed(ctx);
        File proofs=DeviceChecks.proofDirectory(ctx);
        Project previous=a.project;
        String oldFormat=a.db.settings.optString("formatVideo","9:16");
        String oldQuality=a.db.settings.optString(MediaExport.Quality.KEY,"720p");
        JSONObject oldClassic=a.db.settings.optJSONObject(SceneLayout.PREFERENCE);
        JSONObject oldAtlasFrame=a.db.settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
        boolean oldAtlas=a.db.settings.optBoolean("modeAtlas"),oldTutorial=a.db.settings.optBoolean("tutorielVu");
        String oldForced=a.forced;
        int oldOrientation=a.getRequestedOrientation();
        try{
            d.main(()->{
                if(a.modal!=null)a.dismiss();
                a.db.set("tutorielVu",true);
                a.db.set("modeAtlas",false);
                a.db.set("formatVideo","9:16");
                a.db.set(MediaExport.Quality.KEY,"720p");
                a.db.set(SceneLayout.PREFERENCE,new JSONObject());
                a.db.set(SceneLayout.ATLAS_PREFERENCE,new JSONObject());
                a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            });
            d.waitFor("Fenêtre paysage 1200×675",()->a.root.getWidth()==1200&&a.root.getHeight()==675
                &&a.getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE,10000);
            d.waitFor("Premier rendu sans tutoriel",()->a.firstFrame&&a.hasWindowFocus(),10000);
            d.main(()->{
                if(a.modal!=null)a.dismiss();
                Project p=new Project(a.db.settings);
                p.title="Studio Lectura";p.character="aicha";p.speed=1;p.motion="normal";p.emotions=true;
                p.text="Bonjour ! Je m’appelle Aïcha. Aujourd’hui, nous écrivons ensemble une histoire.\nQuelle sera la prochaine étape ?";
                a.forced="";a.open(p);
                a.stage.aicha.reduced=false;
            });
            d.waitFor("Studio paysage avec personnage original",()->a.scene!=null&&a.stage!=null&&a.stage.aicha!=null
                &&a.scene.formatButton!=null&&a.scene.scroll.getWidth()>0&&FramingChecks.onScreen(a.stage),10000);
            d.waitFor("Mesure du workspace paysage",()->a.scene!=null&&a.scene.workspace!=null
                &&a.scene.workspace.getHeight()>0&&a.scene.landscapeControls!=null&&a.scene.landscapeControls.getHeight()>0,5000);
            d.main(()->a.root.requestApplyInsets());Thread.sleep(250);

            d.main(()->{
                require(a.scene.launch.getParent()==a.scene.toolbar,"Lire intégré à la barre supérieure du studio");
                require(a.scene.formatButton.getHeight()/a.ui.density>=48&&a.scene.launch.getHeight()/a.ui.density>=48,
                    "Cibles tactiles du format et de Lire d’au moins 48 dp");
                require(a.scene.root.getHeight()==a.content.getHeight(),"Le studio remplit toute la hauteur sûre disponible");
                WindowInsets insets=a.root.getRootWindowInsets();
                Insets bars=insets==null?Insets.NONE:insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                Insets keyboard=insets==null?Insets.NONE:insets.getInsets(WindowInsets.Type.ime());
                float density=a.ui.density;
                String space="workspace="+a.scene.workspace.getHeight()+"px/"+(a.scene.workspace.getHeight()/density)+"dp, racine="+a.root.getWidth()+"×"+a.root.getHeight()+", contenu="+a.content.getWidth()+"×"+a.content.getHeight()+", padding="+a.root.getPaddingTop()+"/"+a.root.getPaddingBottom()+", barres="+bars.top+"/"+bars.bottom+", IME="+(insets!=null&&insets.isVisible(WindowInsets.Type.ime()))+":"+keyboard.bottom+", toolbar="+a.scene.toolbar.getHeight()+", timeline="+a.scene.timelineNotice.getHeight()+", dock="+a.scene.dock.getHeight()+", densité="+density;
                require(a.scene.workspace.getHeight()>=a.ui.d(400),"L’aperçu paysage exploite la hauteur disponible ("+space+")");
                int[] rootOrigin=new int[2],dockOrigin=new int[2],panelOrigin=new int[2],sceneOrigin=new int[2];
                a.root.getLocationOnScreen(rootOrigin);a.scene.dock.getLocationOnScreen(dockOrigin);
                a.scene.panel.getLocationOnScreen(panelOrigin);a.scene.root.getLocationOnScreen(sceneOrigin);
                int dockBottom=dockOrigin[1]-rootOrigin[1]+a.scene.dock.getHeight();
                int panelBottom=panelOrigin[1]-sceneOrigin[1]+a.scene.panel.getHeight();
                int panelLimit=a.scene.root.getHeight()-bars.bottom-a.scene.landscapeControls.getHeight();
                require(dockBottom<=a.root.getHeight()-bars.bottom&&panelBottom<=panelLimit,
                    "Commandes du studio au-dessus des barres système (dock="+dockBottom+", panneau="+panelBottom+", limite panneau="+panelLimit+", bas sûr="+(a.root.getHeight()-bars.bottom)+")");
                require(a.scene.landscapeScenes!=null&&!a.scene.landscapeScenes.isEnabled(),"Aperçu Scènes visible mais désactivé");
                CharSequence timeline=a.scene.timelineNotice.getContentDescription();
                String timelineLabel=a.t("android.studio.timelineSoon");
                String soon=a.t("android.studio.soon").toLowerCase(java.util.Locale.ROOT);
                require(!a.scene.timelineNotice.isEnabled()&&timeline!=null&&timeline.toString().equals(timelineLabel)
                    &&timeline.toString().toLowerCase(java.util.Locale.ROOT).contains(soon),
                    "Chronologie future annoncée bientôt et désactivée");
                require(DeviceChecks.named(a.content,a.t("android.studio.decor")+" · "+a.t("android.studio.soon"))!=null,
                    "Décor explicitement désactivé dans le rail");
                View replies=DeviceChecks.named(a.scene.panel,a.t("android.studio.replySoon"));
                require(replies!=null&&!replies.isEnabled(),"Réplique future désactivée");
                View undo=DeviceChecks.named(a.scene.toolbar,a.t("android.studio.undo")+" · "+a.t("android.studio.soon"));
                View redo=DeviceChecks.named(a.scene.toolbar,a.t("android.studio.redo")+" · "+a.t("android.studio.soon"));
                require(undo!=null&&!undo.isEnabled()&&redo!=null&&!redo.isEnabled(),"Annuler et rétablir annoncés bientôt, sans fausse action");
                require(a.scene.formatButton.getText().toString().equals("9:16"),"Le format d’export est distinct de l’orientation paysage");
                checkDimensions("16:9",1280,720,3840,2160);
                checkDimensions("9:16",720,1280,2160,3840);
                checkDimensions("1:1",720,720,2160,2160);
                require(!new MediaExport.Recording(720,720,proofs,null).uhd()
                    &&new MediaExport.Recording(2160,2160,proofs,null).uhd(),"La qualité carrée HD/UHD est classée par la surface réelle");
            });

            // Perso opens the existing seven-character catalogue, not a substitute picker.
            d.click(a,a.t("android.studio.person"));
            d.main(()->require(a.route.equals("personnages")&&a.refs.characters().size()==7,"Catalogue original des sept personnages"));
            d.click(a,a.t("nav.retour"));
            d.waitFor("Retour au studio",()->a.scene!=null&&a.stage!=null&&a.stage.aicha!=null
                &&a.scene.formatButton!=null&&FramingChecks.onScreen(a.stage),8000);

            // Exercise all three real choices. Square remains selected through a phone rotation.
            selectRatio(d,a,"16:9");
            selectRatio(d,a,"1:1");
            d.main(()->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            d.waitFor("Rotation portrait",()->a.root.getWidth()<a.root.getHeight()
                &&a.getResources().getConfiguration().orientation==Configuration.ORIENTATION_PORTRAIT,10000);
            d.main(()->require(a.db.settings.optString("formatVideo").equals("1:1"),
                "La rotation du téléphone ne modifie pas le format carré choisi pour l’export"));
            d.main(()->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            d.waitFor("Retour paysage",()->a.root.getWidth()==1200&&a.root.getHeight()==675&&a.scene!=null
                &&a.scene.formatButton!=null&&FramingChecks.onScreen(a.stage),10000);
            selectRatio(d,a,"9:16");

            d.main(()->a.launch(true));
            d.waitFor("Aperçu silencieux prêt",()->a.reading!=null&&a.reading.playing&&a.reading.time()>700,10000);
            d.main(()->{
                a.reading.pause();a.playState();a.scene.update();
                android.text.Spanned text=a.scene.edit.getText();
                require(text.getSpans(0,text.length(),android.text.style.BackgroundColorSpan.class).length>0,
                    "Le surlignage suit une vraie phrase du plan de lecture");
            });
            d.screenRoot(a,proofs,"studio-edition",1200,675);

            d.click(a,a.t("android.studio.settings"));
            d.main(()->{
                require(a.scene.settingsTray.getVisibility()==View.VISIBLE,"Panneau Réglages ouvert dans le studio");
                require(DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.emotion"))!=null
                    &&DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.gesture"))!=null
                    &&DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.voice"))!=null
                    &&DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.holoCard"))!=null
                    &&DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.cameraCard"))!=null
                    &&DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.subtitles"))!=null,
                    "Les six cartes de réglages sont présentes");
                require(DeviceChecks.named(a.scene.settingsTray,a.t("android.studio.intensity"))!=null,
                    "Le geste expose l’intensité de mouvement réelle");
                HorizontalScrollView cards=DeviceChecks.named(a.scene.settingsTray,"",HorizontalScrollView.class);
                require(cards!=null&&cards.getChildCount()==1,"Réglages contenus dans un rail horizontal défilable");
            });
            d.main(()->require(a.scene.emotionButton.performClick(),"Sélecteur d’émotion actif"));
            d.click(a,a.t("expr.surpris"));
            d.main(()->require(a.forced.equals("surpris"),"Émotion réellement appliquée au personnage"));
            d.click(a,a.t("reglages.mouvements.vif"));
            d.main(()->require(a.project.motion.equals("vif"),"Geste relié au gain de mouvement réel"));
            d.main(()->{
                require(a.scene.holoButton.performClick()&&a.stage.atlasMode,"Le contrôle HOLO active le vrai Atlas");
                require(a.scene.holoButton.performClick()&&!a.stage.atlasMode,"Le contrôle HOLO désactive le vrai Atlas");
            });
            d.main(()->require(a.scene.voiceCardButton.performClick(),"Sélecteur de voix actif"));
            d.waitFor("Sélecteur de voix réel",()->a.modal!=null,5000);
            d.main(()->require(DeviceChecks.named(a.modal,a.t("android.voice.auto"))!=null,"Choix vocal réel disponible"));
            d.click(a,a.t("android.voice.auto"));
            d.main(()->require(a.project.engine.equals("auto"),"Le choix Automatique modifie bien le moteur vocal du projet"));
            d.click(a,a.t("android.studio.framing"));
            d.main(()->require(a.framingPanel!=null,"Carte Caméra ouvre le panneau de cadrage réel"));
            d.main(a::dismiss);
            d.main(()->a.scene.update());
            d.screenRoot(a,proofs,"studio-reglages",1200,675);

            d.click(a,a.t("commun.fermer"));
            d.click(a,a.t("android.studio.plus"));
            d.main(()->require(DeviceChecks.named(a.modal,a.t("android.studio.plus"))!=null,
                "Le bouton Plus ouvre le menu existant avec son titre"));
            d.screenRoot(a,proofs,"studio-plus",1200,675);
            d.main(a::dismiss);
            WindowInsets finalInsets=a.root.getRootWindowInsets();
            Insets finalBars=finalInsets==null?Insets.NONE:finalInsets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            return "1200×675 : édition, lecture et phrase active ; formats export 9:16/1:1/16:9 conservés à la rotation ; réglages réels voix/émotion/geste/Atlas/cadrage ; commandes futures désactivées ; racine "+a.root.getWidth()+"×"+a.root.getHeight()+"px, contenu "+a.content.getHeight()+"px, aperçu "+a.scene.workspace.getHeight()+"px ("+(a.scene.workspace.getHeight()/a.ui.density)+" dp), commandes au-dessus des "+finalBars.bottom+"px d’inset bas ; captures studio-edition, studio-reglages et studio-plus";
        }finally{
            d.main(()->{
                if(a.modal!=null)a.dismiss();
                a.db.set("formatVideo",oldFormat);a.db.set(MediaExport.Quality.KEY,oldQuality);
                a.db.set("modeAtlas",oldAtlas);a.db.set("tutorielVu",oldTutorial);
                restoreJson(a,SceneLayout.PREFERENCE,oldClassic);
                restoreJson(a,SceneLayout.ATLAS_PREFERENCE,oldAtlasFrame);
                a.setRequestedOrientation(oldOrientation);
                if(!a.isFinishing()){
                    a.open(previous);a.forced=oldForced;if(a.stage!=null)a.stage.refresh();a.draft();a.finish();
                }
            });
        }
    }

    private static void selectRatio(DeviceChecks d,MainActivity a,String ratio)throws Exception{
        String label;
        if(ratio.equals("1:1"))label=a.t("android.studio.formatSquare");
        else if(a.db.locale().equals("en"))label=ratio.equals("16:9")?"Landscape 16:9 (YouTube)":"Portrait 9:16 (TikTok)";
        else label=ratio.equals("16:9")?"Paysage 16:9 (YouTube)":"Vertical 9:16 (TikTok)";
        d.main(()->require(a.scene!=null&&a.scene.formatButton!=null&&a.scene.formatButton.performClick(),
            "Sélecteur de format " + ratio + " disponible"));
        d.click(a,label);
        d.main(()->require(a.db.settings.optString("formatVideo").equals(ratio),"Format d’export enregistré : "+ratio));
    }

    private static void checkDimensions(String ratio,int hdW,int hdH,int uhdW,int uhdH){
        require(MediaExport.Quality.HD.width(ratio)==hdW&&MediaExport.Quality.HD.height(ratio)==hdH
            &&MediaExport.Quality.UHD.width(ratio)==uhdW&&MediaExport.Quality.UHD.height(ratio)==uhdH,
            "Dimensions HD/UHD du format "+ratio);
    }

    private static void restoreJson(MainActivity a,String key,JSONObject value){
        if(value==null){a.db.settings.remove(key);a.db.saveSettings();}else a.db.set(key,value);
    }
}
