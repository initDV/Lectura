package io.github.initdv.lectura;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Picture;
import android.media.MediaMetadataRetriever;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import org.json.JSONObject;
import static io.github.initdv.lectura.DeviceChecks.require;

/** Landscape studio layout, interaction, insets and five screenshot proofs. */
final class StudioChecks implements DeviceChecks.FeatureCheck {
    @Override public String run(DeviceChecks d,Context ctx)throws Exception{
        MainActivity a=d.openResumed(ctx);
        File proofs=DeviceChecks.proofDirectory(ctx);
        Project previous=a.project;
        String oldFormat=a.db.settings.optString("formatVideo","9:16");
        String oldQuality=a.db.settings.optString(MediaExport.Quality.KEY,"720p");
        boolean hadCharacter=a.db.settings.has("personnageId");
        String oldCharacter=a.db.settings.optString("personnageId","robot_lectura");
        boolean hadSpeechSpeed=a.db.settings.has("vitesseVoix");double oldSpeechSpeed=a.db.settings.optDouble("vitesseVoix",1);
        boolean oldSolid=a.db.settings.optBoolean("fondUni");
        int oldLighting=a.db.settings.optInt("lumiereScene",100);
        double oldVolume=a.db.settings.optDouble("volume",1);
        boolean hadProgressive=a.db.settings.has(ProgressivePlayback.SETTING),oldProgressive=a.progressiveEnabled();
        JSONObject oldClassic=a.db.settings.optJSONObject(SceneLayout.PREFERENCE);
        JSONObject oldAtlasFrame=a.db.settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
        boolean oldAtlas=a.db.settings.optBoolean("modeAtlas"),oldTutorial=a.db.settings.optBoolean("tutorielVu");
        String oldForced=a.forced;
        int oldOrientation=a.getRequestedOrientation();
        try{
            d.main(()->{
                if(a.modal!=null)a.dismiss();
                a.db.set("tutorielVu",true);a.db.set("modeAtlas",false);a.db.set("formatVideo","9:16");
                a.db.set(MediaExport.Quality.KEY,"720p");a.db.set("fondUni",false);a.db.set("lumiereScene",100);a.db.set("volume",1);
                a.db.set(SceneLayout.PREFERENCE,new JSONObject());a.db.set(SceneLayout.ATLAS_PREFERENCE,new JSONObject());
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
                a.forced="";a.open(p);if(a.stage.aicha!=null)a.stage.aicha.reduced=false;
            });
            d.waitFor("Studio paysage à trois colonnes",()->a.scene!=null&&a.stage!=null&&a.stage.aicha!=null
                &&a.scene.formatButton!=null&&a.scene.rail!=null&&a.scene.landscapePanel!=null&&a.scene.timelineBar!=null
                &&a.scene.scroll.getWidth()>0&&FramingChecks.onScreen(a.stage),10000);
            d.waitFor("Panneau Projet, scène et barre de lecture mesurés",()->a.scene.workspace.getHeight()>0
                &&a.scene.rail.getHeight()>0&&a.scene.landscapePanel.getHeight()>0&&a.scene.timelineBar.getHeight()>0,5000);
            d.main(()->a.root.requestApplyInsets());Thread.sleep(250);
            d.main(()->a.scene.studioTabs[5].performClick());Thread.sleep(250);
            d.main(()->{
                WindowInsets insets=a.root.getRootWindowInsets();
                Insets bars=insets==null?Insets.NONE:insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                Insets keyboard=insets==null?Insets.NONE:insets.getInsets(WindowInsets.Type.ime());
                float density=a.ui.density;
                require(a.scene.rail.getParent()==a.scene.landscapeMain&&a.scene.scroll.getParent()==a.scene.landscapeMain
                    &&a.scene.landscapePanel.getParent()==a.scene.landscapeMain&&a.scene.landscapeMain.getChildCount()==3,
                    "Trois colonnes natives : icônes, panneau et scène");
                require(a.scene.toolbar==null,"Aucune barre supérieure dans le studio paysage");
                require(a.scene.workspace.getChildCount()==2&&a.scene.timelineBar.getParent()==a.scene.workspace
                    &&a.scene.timelineBar.getHeight()/density<=60&&a.scene.timelineBar.getWidth()==a.scene.workspace.getWidth(),
                    "Chronologie basse pleine largeur, sous les trois colonnes");
                require(a.scene.dock.getParent()==null,"Pas de seconde barre sous la scène en paysage");
                require(a.scene.rail.getWidth()/density>=50&&a.scene.rail.getWidth()/density<=62,
                    "Colonne d’icônes étroite, proche de 56 dp : "+a.scene.rail.getWidth()/density);
                require(a.scene.landscapePanel.getWidth()/density>=259&&a.scene.landscapePanel.getWidth()/density<=341,
                    "Panneau de contrôles entre 260 et 340 dp (40 % de l’écran) : "+a.scene.landscapePanel.getWidth()/density);
                require(a.scene.stage.getWidth()==a.scene.scroll.getWidth()&&a.scene.stage.getHeight()==a.scene.scroll.getHeight(),
                    "La scène remplit le viewport sans bandes ou rognage vertical");
                require(a.scene.rail.getHeight()==a.scene.landscapeMain.getHeight()&&a.scene.landscapePanel.getHeight()==a.scene.landscapeMain.getHeight(),
                    "La colonne d’icônes et le panneau bordent la scène jusqu’à la chronologie");
                require(a.scene.workspace.getHeight()/density>=400,"Hauteur utile du studio paysage suffisante : "+a.scene.workspace.getHeight()/density);
                int[] rootAt=new int[2],railAt=new int[2],stageAt=new int[2],panelAt=new int[2],timelineAt=new int[2],workspaceAt=new int[2];
                a.root.getLocationOnScreen(rootAt);a.scene.rail.getLocationOnScreen(railAt);a.scene.stage.getLocationOnScreen(stageAt);
                a.scene.landscapePanel.getLocationOnScreen(panelAt);a.scene.timelineBar.getLocationOnScreen(timelineAt);a.scene.workspace.getLocationOnScreen(workspaceAt);
                int railBottom=railAt[1]-rootAt[1]+a.scene.rail.getHeight();
                int inspectorBottom=panelAt[1]-rootAt[1]+a.scene.landscapePanel.getHeight();
                int timelineBottom=timelineAt[1]-rootAt[1]+a.scene.timelineBar.getHeight();
                int safeBottom=a.root.getHeight()-bars.bottom;
                String space="racine="+a.root.getWidth()+"×"+a.root.getHeight()+", workspace="+a.scene.workspace.getWidth()+"×"+a.scene.workspace.getHeight()
                    +" ("+(a.scene.workspace.getHeight()/density)+" dp), icônes="+a.scene.rail.getWidth()+"×"+a.scene.rail.getHeight()
                    +", contrôles="+a.scene.landscapePanel.getWidth()+"×"+a.scene.landscapePanel.getHeight()
                    +", scène="+a.scene.stage.getWidth()+"×"+a.scene.stage.getHeight()+", barres système="+bars.left+"/"+bars.top+"/"+bars.right+"/"+bars.bottom
                    +", clavier="+(insets!=null&&insets.isVisible(WindowInsets.Type.ime()))+":"+keyboard.bottom;
                require(a.root.getPaddingTop()==0&&a.root.getPaddingLeft()==bars.left&&a.root.getPaddingRight()==bars.right,
                    "Scène au bord supérieur, encoches latérales respectées par les insets ("+space+")");
                boolean panelOnLeft=a.scene.panelLeftButton.isSelected();
                require(panelOnLeft?railAt[0]<panelAt[0]&&panelAt[0]<stageAt[0]:railAt[0]<stageAt[0]&&stageAt[0]<panelAt[0]
                    &&timelineAt[0]==workspaceAt[0],
                    "Icônes à gauche, panneau de son côté, scène au centre, chronologie bord à bord (panneau à droite par défaut)");
                require(railAt[1]-rootAt[1]==0&&stageAt[1]-rootAt[1]==0&&panelAt[1]-rootAt[1]==0,
                    "La scène commence en haut sans barre ni marge");
                require(railBottom<=safeBottom+2&&inspectorBottom<=safeBottom+2&&timelineBottom<=safeBottom+2,
                    "Icônes, panneau et chronologie au-dessus des barres système ("+space+")");
                require(a.scene.formatButton.getHeight()/density>=44&&a.scene.projectExportButton.getHeight()/density>=48
                    &&a.scene.launch.getHeight()/density>=48&&a.scene.timelineStop.getHeight()/density>=48
                    &&a.scene.skipBackButton.getHeight()/density>=48&&a.scene.skipForwardButton.getHeight()/density>=48,
                    "Formats, export et commandes de chronologie accessibles");
                require(a.scene.projectTitle instanceof EditText&&a.scene.projectTitle.getContentDescription().equals(a.t("editeur.titreProjet"))
                    &&a.scene.projectExportButton.getContentDescription().equals(a.t("android.studio.export"))
                    &&a.scene.durationLabel.getContentDescription().toString().startsWith(a.t("android.studio.duration")),
                    "Titre, durée estimée et export visibles dans Projet et la chronologie");
                // Projet ne défile pas : tout le contenu tient dans le panneau, sans scrollbar.
                require(!(a.scene.studioPages[5] instanceof ScrollView),"Projet sans défilement");
                android.widget.LinearLayout projetBody=(android.widget.LinearLayout)a.scene.studioPages[5];int projetBottom=0;
                for(int c=0;c<projetBody.getChildCount();c++)projetBottom=Math.max(projetBottom,projetBody.getChildAt(c).getBottom());
                require(projetBottom<=a.scene.panelContent.getHeight(),"Projet tient dans le panneau sans défilement : "+projetBottom+" / "+a.scene.panelContent.getHeight());
                require(a.scene.projectText.getMinLines()>=5&&a.scene.projectText.getMaxLines()>=5,"Zone de texte de Projet : au moins 5 lignes");
                for(TextView option:a.scene.formatOptions){
                    android.graphics.Rect visible=new android.graphics.Rect();boolean shown=option!=null&&option.getGlobalVisibleRect(visible);
                    require(option!=null&&FramingChecks.onScreen(option)&&option.getHeight()/density>=44,
                        "Format d’export sélectionnable et visible : "+(option==null?"absent":option.getText()+" shown="+shown+" visible="+visible+" h="+option.getHeight())
                        +" | chaîne : "+chainDump(option,a.scene.landscapePanel)+" | page : "+childrenDump(a.scene.studioPages[5]));
                }
                require(DeviceChecks.named(a.scene.rail,a.t("android.studio.settings"))!=null&&DeviceChecks.named(a.scene.rail,a.t("android.studio.project"))!=null,
                    "Icônes Projet et Plus accessibles dans la colonne étroite");
                require(a.scene.launch.getParent()==a.scene.timelineBar&&a.scene.timelineStop.getParent()==a.scene.timelineBar
                    &&a.scene.skipBackButton.getParent()==a.scene.timelineBar&&a.scene.skipForwardButton.getParent()==a.scene.timelineBar
                    &&a.scene.timelineSeek.getParent()==a.scene.timelineBar&&a.scene.projectExportButton.getParent()==a.scene.timelineBar
                    &&a.scene.mute.getParent()==a.scene.timelineBar,
                    "Lecture, arrêt, libellés de saut, recherche et export compact dans la chronologie");
                require(a.scene.studioTabs[8]==null,"Un seul onglet Hologrammes : l’onglet Cerveau a disparu de la colonne");
                for(TextView tab:a.scene.studioTabs)if(tab!=null)require(FramingChecks.onScreen(tab)&&tab.getHeight()/density>=42,
                    "Icône visible dans la colonne : "+tab.getContentDescription());
                require(a.scene.formatButton.getText().toString().equals("9:16"),"Le format choisi reste indépendant de l’orientation paysage");
                String originalTitle=a.project.title;((EditText)a.scene.projectTitle).setText("Titre natif");
                require(a.project.title.equals("Titre natif"),"Titre éditable directement dans Projet");((EditText)a.scene.projectTitle).setText(originalTitle);
                String originalText=a.project.text,originalDuration=a.scene.durationLabel.getText().toString();
                a.scene.edit.setText("Court.");String shorter=a.scene.durationLabel.getText().toString();
                require(!shorter.equals(originalDuration),"La durée estimée suit les modifications du texte");a.scene.edit.setText(originalText);
                checkDimensions("16:9",1280,720,3840,2160);
                checkDimensions("9:16",720,1280,2160,3840);
                checkDimensions("1:1",720,720,2160,2160);
                require(!new MediaExport.Recording(720,720,proofs,null).uhd()
                    &&new MediaExport.Recording(2160,2160,proofs,null).uhd(),"Qualité carrée HD/UHD classée selon la surface réelle");
            });

            // Each icon replaces the side panel with its own page; every page scrolls vertically.
            d.main(()->{
                for(int i=0;i<a.scene.studioTabs.length-1;i++){
                    if(a.scene.studioTabs[i]==null)continue;
                    require(a.scene.studioTabs[i].performClick()&&a.scene.studioTabs[i].isSelected(),"Icône active : "+i);
                    require((i==5?!(a.scene.studioPages[i] instanceof ScrollView):a.scene.studioPages[i] instanceof ScrollView)&&a.scene.panelContent.getChildAt(0)==a.scene.studioPages[i],
                        "L’icône "+i+" remplace le panneau"+(i==5?" sans défiler":" et défile"));
                }
                require(a.scene.studioTabs[a.scene.studioTabs.length-1].performClick()&&a.modal!=null&&DeviceChecks.named(a.modal,a.t("app.titre"))!=null,"Appli ouvre le menu Application");
                a.dismiss();
                require(a.scene.studioTabs[0].performClick()&&a.scene.panelContent.getChildAt(0)==a.scene.studioPages[0]&&a.scene.edit.getParent()==a.scene.textBody,
                    "Retour à l’éditeur Texte dans le panneau");
                require(a.scene.studioTabs[1].performClick(),"Onglet Perso actif");
                ScrollView person=(ScrollView)a.scene.studioPages[1];person.scrollTo(0,0);
                require(DeviceChecks.named(a.scene.landscapePanel,a.t("expr.surpris"))!=null,
                    "Émotions illustrées par de petits visages");
                person.fullScroll(View.FOCUS_DOWN);
            });
            Stage[] originalStage={null};String aichaName=a.refs.character("aicha").optString("nom");
            d.main(()->{
                a.scene.studioTabs[1].performClick();((ScrollView)a.scene.studioPages[1]).scrollTo(0,0);originalStage[0]=a.stage;
                require(a.scene.characterButton!=null&&a.scene.characterButton.performClick(),"Choix du personnage accessible dans Perso");
                require(DeviceChecks.named(a.modal,a.refs.character("robot_lectura").optString("nom"))!=null,
                    "La liste des personnages disponibles s’ouvre");
            });
            d.click(a,a.refs.character("robot_lectura").optString("nom"));
            d.waitFor("Robot sélectionné depuis le studio paysage",()->a.project.character.equals("robot_lectura")
                &&a.stage!=originalStage[0]&&a.scene!=null&&a.scene.studioTabs[1].isSelected()
                &&a.scene.workspace.getWidth()>0&&a.scene.studioPages[1].getHeight()>0,10000);
            d.main(()->require(a.scene.characterButton.getText().toString().equals(a.refs.character("robot_lectura").optString("nom")),
                "Le personnage sélectionné est confirmé dans l’onglet Perso"));
            d.main(()->require(a.scene.characterButton.performClick(),"Retour au sélecteur de personnage"));
            d.click(a,aichaName);
            d.waitFor("Aïcha rétablie pour les contrôles du personnage",()->a.project.character.equals("aicha")
                &&a.stage!=null&&a.stage.aicha!=null&&a.scene.studioTabs[1].isSelected()
                &&a.scene.workspace.getWidth()>0&&a.scene.studioPages[1].getHeight()>0,10000);
            d.main(()->((ScrollView)a.scene.studioPages[1]).fullScroll(View.FOCUS_DOWN));
            d.main(()->{
                ScrollView person=(ScrollView)a.scene.studioPages[1];
                // Émotion automatique et gestes ne sont plus dans Perso : ils restent sur l’écran Personnages.
                require(DeviceChecks.named(a.scene.landscapePanel,a.t("reglages.mouvements.vif"))==null&&DeviceChecks.named(a.scene.landscapePanel,a.t("persos.emotions.auto"))==null,"Gestes et émotions automatiques retirés de Perso");
                View perSentence=DeviceChecks.named(a.scene.landscapePanel,a.t("editeur.expressions"));
                require(perSentence!=null&&perSentence.isClickable(),"Expressions par phrase accessibles depuis Perso");
                View all=DeviceChecks.named(a.scene.landscapePanel,a.t("android.studio.allEmotions"));
                person.fullScroll(View.FOCUS_UP);require(all!=null&&all.performClick(),"Liste complète d’émotions accessible");
            });
            d.click(a,a.t("expr.pensif"));
            d.main(()->require(a.forced.equals("pensif"),"Sélection d’une expression avancée réelle"));
            d.main(()->{
                ScrollView person=(ScrollView)a.scene.studioPages[1];person.fullScroll(View.FOCUS_UP);
                View emotion=DeviceChecks.named(a.scene.landscapePanel,a.t("expr.surpris"));
                require(emotion!=null&&emotion.performClick()&&a.forced.equals("surpris"),"Visage Surpris appliqué directement");
            });
            d.main(()->{
                ScrollView person=(ScrollView)a.scene.studioPages[1];person.fullScroll(View.FOCUS_DOWN);
                require(DeviceChecks.named(a.scene.landscapePanel,a.t("scene.voix.choisir"))==null,"Le choix de voix n’est plus dans Perso");
                a.chooseVoice();
            });
            d.waitFor("Sélecteur de voix réel",()->a.modal!=null,5000);
            d.main(()->require(DeviceChecks.named(a.modal,a.t("android.voice.auto"))!=null,"Choix vocal Automatique visible"));
            d.click(a,a.t("android.voice.auto"));
            d.main(()->require(a.project.engine.equals("auto"),"Le choix Automatique modifie réellement le moteur vocal"));
            d.main(()->{
                require(a.project.motion.equals("normal"),"Geste initial de la scène");
            });
            dClickMotion(d,a,a.t("reglages.mouvements.vif"));
            d.main(()->require(a.project.motion.equals("vif"),"Le geste est appliqué au personnage"));

            // The Camera, Decor, Sound and HOLO tabs expose live settings, not placeholder columns.
            d.main(()->require(a.scene.studioTabs[2].performClick(),"Caméra disponible"));
            ScrollView camera=(ScrollView)a.scene.studioPages[2];
            d.waitFor("Contenu de Caméra disposé",()->a.scene!=null&&a.scene.studioTabs[2].isSelected()
                &&camera.getHeight()>0&&camera.getChildCount()==1&&camera.getChildAt(0).getHeight()>0,5000);
            d.main(()->camera.fullScroll(View.FOCUS_DOWN));
            d.waitFor("Commande de zoom de Caméra accessible en défilant",()->a.scene.zoomOutButton.getHeight()>=a.ui.d(48)
                &&FramingChecks.onScreen(a.scene.zoomOutButton),5000);
            d.main(()->{
                require(a.scene.presentationButton.getMinimumHeight()>=a.ui.d(48),"Mode de présentation accessible dans Caméra");
                boolean startPresent=a.db.settings.optBoolean("modePresentation");
                require(a.scene.startPresentationSwitch!=null,"Mode présentation au démarrage présent dans Caméra");
                a.scene.startPresentationSwitch.performClick();  // CompoundButton renvoie false sans écouteur de clic : on lit l’état réel.
                require(a.db.settings.optBoolean("modePresentation")!=startPresent&&a.scene.startPresentationSwitch.isChecked()!=startPresent,
                    "Mode présentation au démarrage réglable dans Caméra");
                a.scene.startPresentationSwitch.performClick();
                require(a.db.settings.optBoolean("modePresentation")==startPresent,"Mode présentation au démarrage restauré");
                int before=Refs.object(a.db.settings,SceneLayout.PREFERENCE).optInt("zoom",100);
                require(a.scene.zoomOutButton.getHeight()>=a.ui.d(48)&&FramingChecks.onScreen(a.scene.zoomOutButton)
                    &&a.scene.zoomOutButton.performClick(),"Commande de zoom compacte dans Caméra");
                int after=Refs.object(a.db.settings,SceneLayout.PREFERENCE).optInt("zoom",100);
                require(after==Math.max(SceneLayout.Control.ZOOM.min,before-5),"Zoom appliqué au cadrage");
                require(a.scene.zoomInButton.performClick(),"Zoom restaurable");
                require(a.scene.studioTabs[3].performClick(),"Décor disponible");
                Switch solid=DeviceChecks.named(a.scene.landscapePanel,a.t("scene.fondUni"),Switch.class);
                require(solid!=null&&solid.isEnabled(),"Fond uni réel disponible dans Décor");
                solid.performClick();require(a.db.settings.optBoolean("fondUni"),"Interrupteur de décor fonctionnel");solid.performClick();
                require(a.scene.studioTabs[5].performClick(),"Projet disponible pour volume et vitesse");
            });
            d.main(()->{
                require(a.scene.projectVolumeSeek!=null&&a.scene.projectVolumeSeek.isEnabled(),"Volume réglable dans Projet");
                require(a.scene.projectSpeedSeek!=null&&a.scene.projectSpeedSeek.isEnabled()
                    &&a.scene.projectSpeedSeek.getProgress()==Math.round(a.project.speed*100),"Vitesse de lecture dans la barre de Projet");
                float speedBefore=a.project.speed;
                android.os.Bundle up=new android.os.Bundle();up.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,Math.round(Math.min(200,(speedBefore+.25f)*100)));
                require(a.scene.projectSpeedSeek.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),up)&&Math.abs(a.project.speed-Math.min(2,speedBefore+.25f))<.001,
                    "Vitesse de lecture réglable par la barre de Projet");
                android.os.Bundle down=new android.os.Bundle();down.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,Math.round(speedBefore*100));
                require(a.scene.projectSpeedSeek.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),down)&&Math.abs(a.project.speed-speedBefore)<.001,"Vitesse restaurée");
                boolean mutedBefore=a.muted;a.scene.mute.performClick();require(a.muted!=mutedBefore,"Commande de silence accessible dans la barre de lecture");
                a.scene.mute.performClick();require(a.muted==mutedBefore,"Son réactivable");
                require(a.scene.mute.getParent()==a.scene.timelineBar,"Muet placé dans la barre de lecture");
                require(a.scene.studioTabs[4].performClick()&&DeviceChecks.named(a.scene.studioPages[4],a.t("holo.afficher"))!=null,
                    "Onglet Hologrammes unique et accessible");
                // Une case n’a pas de OnClickListener : toggle() déclenche le même changement que le doigt.
                android.widget.CheckBox afficher=(android.widget.CheckBox)DeviceChecks.named(a.scene.studioPages[4],a.t("holo.afficher"));
                afficher.toggle();require(a.stage.atlasMode,"Affichage des hologrammes activé depuis son onglet");
                afficher=(android.widget.CheckBox)DeviceChecks.named(a.scene.studioPages[4],a.t("holo.afficher"));
                afficher.toggle();require(!a.stage.atlasMode,"Affichage des hologrammes désactivé depuis son onglet");
            });
            d.main(()->require(a.scene.studioTabs[6].performClick(),"Retour à Plus pour les réglages vocaux"));
            ScrollView more=(ScrollView)a.scene.studioPages[6];
            d.waitFor("Onglet Plus prêt pour les réglages vocaux",()->a.scene!=null&&more.getParent()==a.scene.panelContent
                &&more.getHeight()>0&&more.getChildCount()==1&&more.getChildAt(0).getHeight()>0,5000);
            d.main(()->{
                TextView voiceSettings=a.scene.soundSettingsButton;
                require(more.getParent()==a.scene.panelContent&&voiceSettings!=null
                    &&voiceSettings.getText().toString().equals(a.t("scene.voixSection"))&&voiceSettings.performClick(),
                    "Réglages vocaux complets accessibles depuis Plus");
            });
            d.waitFor("Réglages vocaux complets",()->a.route.equals("reglages")&&a.screens!=null,5000);
            d.main(()->{
                require(DeviceChecks.named(a.content,a.t("android.voice.progressive"),Switch.class)!=null
                    &&DeviceChecks.named(a.content,a.t("voix.hauteur"),SeekBar.class)!=null
                    &&DeviceChecks.named(a.content,a.t("voix.hd.stockage"))!=null
                    &&DeviceChecks.named(a.content,a.t("voix.vitesse"),SeekBar.class)==null
                    &&DeviceChecks.named(a.content,a.t("voix.volume"),SeekBar.class)==null,
                    "Voix : lecture progressive, hauteur et stockage présents ; vitesse et volume dans Projet");
            });
            d.main(()->a.go("scene"));
            d.waitFor("Retour au studio après les préférences",()->a.scene!=null&&a.scene.formatButton!=null
                &&a.getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE,10000);
            d.main(()->require(a.scene.studioTabs[2].performClick(),"Retour à Caméra"));
            d.click(a,a.t("scene.reglages"));
            d.main(()->require(a.framingPanel!=null,"Cadrage réel ouvert depuis Caméra"));d.main(a::dismiss);
            d.main(()->require(a.scene.studioTabs[6].performClick(),"Plus disponible"));
            d.main(()->{
                View settings=DeviceChecks.named(a.scene.landscapePanel,a.t("android.studio.generalSettings"));
                require(settings!=null&&settings.performClick(),"Réglages généraux accessibles depuis Plus");
                for(String key:new String[]{"nav.personnages","scene.voixSection","app.titre"})
                    require(DeviceChecks.named(a.modal,a.t(key))!=null,"Rubrique de réglages accessible : "+a.t(key));
            });d.main(a::dismiss);
            d.main(()->{
                require(a.scene.studioTabs[6].performClick(),"Retour à Plus");
                require(DeviceChecks.named(a.scene.landscapePanel,a.t("android.voice.progressive"))==null,"Lecture progressive n’est plus répétée dans Plus");
                require(DeviceChecks.named(a.scene.landscapePanel,a.t("android.studio.soonTitle"))==null
                    &&DeviceChecks.named(a.scene.landscapePanel,a.t("android.studio.scenesSoon"))==null,
                    "Entrées « Bientôt » retirées de Plus");
                require(a.scene.panelRightButton.isSelected()&&!a.scene.panelLeftButton.isSelected(),"Panneau à droite par défaut");
            });
            d.main(()->require(a.scene.panelLeftButton.performClick(),"Panneau déplacé à gauche"));
            d.waitFor("Icônes à gauche après réglage du côté",()->{
                int[] stageAt=new int[2],railAt=new int[2],panelAt=new int[2];
                a.scene.stage.getLocationOnScreen(stageAt);a.scene.rail.getLocationOnScreen(railAt);a.scene.landscapePanel.getLocationOnScreen(panelAt);
                return a.db.settings.optString("panneauCote").equals("gauche")&&panelAt[0]<stageAt[0];
            },5000);
            d.main(()->require(a.scene.panelRightButton.performClick(),"Panneau remis à droite"));
            d.waitFor("Scène à gauche, icônes à droite après retour au côté par défaut",()->{
                int[] stageAt=new int[2],railAt=new int[2],panelAt=new int[2];
                a.scene.stage.getLocationOnScreen(stageAt);a.scene.rail.getLocationOnScreen(railAt);a.scene.landscapePanel.getLocationOnScreen(panelAt);
                return a.db.settings.optString("panneauCote").equals("droite")&&stageAt[0]<panelAt[0];
            },5000);

            // Real display-cutout insets pad the landscape grid without moving the icon column off the left.
            d.main(()->{
                WindowInsets insets=a.root.getRootWindowInsets();
                Insets safe=insets==null?Insets.NONE:insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                int[] rootAt=new int[2],railAt=new int[2],stageAt=new int[2],panelAt=new int[2];
                a.root.getLocationOnScreen(rootAt);a.scene.rail.getLocationOnScreen(railAt);a.scene.stage.getLocationOnScreen(stageAt);
                a.scene.landscapePanel.getLocationOnScreen(panelAt);
                require(a.root.getPaddingLeft()==safe.left&&a.root.getPaddingRight()==safe.right&&a.root.getPaddingTop()==0,
                    "Insets sûrs latéraux sans marge supérieure");
                require(railAt[0]>=rootAt[0]+safe.left
                    &&panelAt[0]+a.scene.landscapePanel.getWidth()<=rootAt[0]+a.root.getWidth()-safe.right,
                    "Les colonnes restent à l’intérieur des découpes de l’écran");
                require(a.scene.panelLeftButton.isSelected()?railAt[0]<panelAt[0]&&panelAt[0]<stageAt[0]:railAt[0]<stageAt[0]&&stageAt[0]<panelAt[0],"Icônes à gauche, panneau fixe de son côté, scène au centre");
            });

            // All export ratios remain independent of portrait/landscape phone rotation.
            selectRatio(d,a,"16:9");selectRatio(d,a,"1:1");
            d.main(()->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            d.waitFor("Rotation portrait",()->a.root.getWidth()<a.root.getHeight()
                &&a.getResources().getConfiguration().orientation==Configuration.ORIENTATION_PORTRAIT,10000);
            d.main(()->require(a.scene.toolbar!=null&&a.scene.panel.getParent()!=null&&a.scene.rail.getParent()==null,
                "Écran portrait historique conservé comme chemin de repli"));
            d.main(()->require(a.db.settings.optString("formatVideo").equals("1:1"),
                "La rotation en portrait conserve le format carré choisi pour l’export"));
            d.main(()->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            d.waitFor("Retour au studio paysage",()->a.root.getWidth()==1200&&a.root.getHeight()==675
                &&a.scene!=null&&a.scene.formatButton!=null&&a.scene.rail!=null&&FramingChecks.onScreen(a.stage),10000);
            d.main(()->require(a.db.settings.optString("formatVideo").equals("1:1"),
                "Format carré conservé après rotation et panneau Projet toujours disponible"));
            selectRatio(d,a,"9:16");

            // The silent-preview notice belongs to the lower scene edge and fades without a toast.
            d.main(()->{a.scene.studioTabs[0].performClick();a.launch(true);});
            d.waitFor("Aperçu silencieux et notification dans la scène",()->a.reading!=null&&a.reading.playing
                &&a.reading.silent&&a.reading.time()>700&&a.scene.previewNotice.getVisibility()==View.VISIBLE,12000);
            d.main(()->{
                Rect notice=new Rect();int[] stageAt=new int[2],noticeAt=new int[2];
                a.stage.getLocationOnScreen(stageAt);a.scene.previewNotice.getLocationOnScreen(noticeAt);
                int gap=stageAt[1]+a.stage.getHeight()-(noticeAt[1]+a.scene.previewNotice.getHeight());
                require(a.scene.previewNotice.getText().toString().equals(a.t("scene.apercuActif"))
                    &&gap>=a.ui.d(50)&&gap<=a.ui.d(100),"Aperçu sans son posé au bas de la scène, juste au-dessus de la chronologie");
                require(DeviceChecks.named(a.toasts,a.t("scene.apercuActif"))==null,"Pas de doublon en notification supérieure");
                a.reading.pause();a.playState();a.scene.update();
                android.text.Spanned text=a.scene.edit.getText();
                require(text.getSpans(0,text.length(),android.text.style.BackgroundColorSpan.class).length>0,
                    "Le surlignage suit une vraie phrase du plan de lecture");
            });
            d.waitFor("Notification de scène masquée automatiquement",()->a.scene.previewNotice.getVisibility()==View.GONE,6000);

            // Une capture par icône ouverte, puis le menu Autres actions depuis Plus.
            d.main(()->{
                a.db.set("formatVideo","9:16");a.db.set("modeAtlas",false);a.setAtlas(false);a.forced="";a.scene.update();
                a.scene.layout();
            });
            // emulator.sh attend ces noms exacts (android-studio-*.png) ; les autres icônes ont leur propre nom.
            String[] iconNames={"texte","perso","camera","decor","holo","projet","plus"};
            String[] proofNames={"studio-projet-texte","studio-perso","studio-icone-camera","studio-icone-decor","studio-icone-holo","studio-icone-projet","studio-icone-plus"};
            for(int tab=0;tab<iconNames.length;tab++){
                int index=tab;
                d.main(()->{
                    require(a.scene.studioTabs[index].performClick(),"Icône ouverte : "+iconNames[index]);
                    if(a.scene.studioPages[index] instanceof ScrollView)((ScrollView)a.scene.studioPages[index]).scrollTo(0,0);
                });
                Thread.sleep(250);
                d.screenRoot(a,proofs,proofNames[tab],1200,675);
            }
            d.main(()->{
                require(a.scene.studioTabs[5].performClick()&&a.scene.formatOptions[0].performClick()&&a.db.settings.optString("formatVideo").equals("16:9"),
                    "Capture du choix de format dans Projet");
            });
            Thread.sleep(250);
            d.screenRoot(a,proofs,"studio-projet-format",1200,675);
            d.main(()->{
                require(a.scene.studioTabs[6].performClick()&&DeviceChecks.named(a.scene.landscapePanel,a.t("android.studio.moreActions"))!=null
                    &&DeviceChecks.named(a.scene.landscapePanel,a.t("android.studio.moreActions")).performClick(),"Capture du menu Autres actions depuis Plus");
            });
            // Autres actions = raccourcis du menu ⋮ (Projets, Atlas) ; l’export vidéo est dans la page Export.
            d.waitFor("Menu Autres actions ouvert",()->DeviceChecks.named(a.modal,a.t("nav.projets"))!=null,5000);
            d.main(()->require(DeviceChecks.named(a.modal,a.t("android.studio.export"))==null,"Export vidéo retiré du menu Autres actions"));
            d.screenRoot(a,proofs,"studio-plus-export",1200,675);d.main(a::dismiss);

            String formats=exportFormats(d,a,proofs);
            WindowInsets finalInsets=a.root.getRootWindowInsets();
            Insets finalBars=finalInsets==null?Insets.NONE:finalInsets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            return formats+" ; 1200×675 : colonne d’icônes, panneau et scène bord à bord jusqu’à la timeline, côté du panneau réglable ; titre éditable, durée recalculée, formats 9:16/1:1/16:9 et export testés ; onglets visibles et interactions Lectura conservés ; insets latéraux, rotations, lecture et menu Plus/export vérifiés ; cinq captures du studio ; inset bas final "+finalBars.bottom+" px";
        }finally{
            d.main(()->{
                if(a.modal!=null)a.dismiss();
                a.db.set("formatVideo",oldFormat);a.db.set(MediaExport.Quality.KEY,oldQuality);
                a.db.set("modeAtlas",oldAtlas);a.db.set("tutorielVu",oldTutorial);a.db.set("fondUni",oldSolid);
                a.db.set("lumiereScene",oldLighting);a.db.set("volume",oldVolume);
                restoreValue(a,ProgressivePlayback.SETTING,hadProgressive,oldProgressive);
                restoreValue(a,"personnageId",hadCharacter,oldCharacter);restoreValue(a,"vitesseVoix",hadSpeechSpeed,oldSpeechSpeed);
                restoreJson(a,SceneLayout.PREFERENCE,oldClassic);restoreJson(a,SceneLayout.ATLAS_PREFERENCE,oldAtlasFrame);
                a.setRequestedOrientation(oldOrientation);
                if(!a.isFinishing()){
                    a.open(previous);a.forced=oldForced;if(a.stage!=null)a.stage.refresh();a.draft();a.finish();
                }
            });
        }
    }

    /** Même texte, même instant, trois formats : aperçu au cadre exact, vraies vidéos et images extraites. */
    private static String exportFormats(DeviceChecks d,MainActivity a,File proofs)throws Exception{
        String[][] cases={{"9:16","720","1280","vertical"},{"1:1","720","720","carre"},{"16:9","1280","720","paysage"}};
        StringBuilder out=new StringBuilder();
        d.main(()->a.reading.seek(1050));
        for(String[] c:cases){
            String ratio=c[0],tag=c[3];int w=Integer.parseInt(c[1]),h=Integer.parseInt(c[2]);float expected=w/(float)h;
            d.main(()->{a.db.set("formatVideo",ratio);a.stage.formatChanged();});
            d.waitFor("Cadre "+ratio+" affiché",()->{float[] f=a.stage.outputFrame();return f[2]>0&&Math.abs(f[2]/f[3]-expected)<.005f;},8000);
            d.main(()->{
                float[] f=a.stage.outputFrame();
                require(Math.abs(f[2]/f[3]-expected)<.005f,"Aperçu au ratio de sortie "+ratio+" : "+f[2]+"×"+f[3]);
                require(Math.abs((f[0]+f[2]/2)-a.stage.getWidth()/2f)<=1&&Math.abs((f[1]+f[3]/2)-a.stage.getHeight()/2f)<=1,"Cadre centré dans la scène pour "+ratio);
            });
            d.screenRoot(a,proofs,"apercu-"+tag,1200,675);
            MediaExport.Recording r=new MediaExport.Recording(w,h,proofs,null);
            File[] movie={null};Exception[] failure={null};
            Thread encoder=new Thread(()->{try{movie[0]=r.run("mp4",()->{});}catch(Exception e){failure[0]=e;}},"export-"+tag);
            encoder.start();
            int frames=45;
            for(int i=0;i<frames;i++){
                long us=i*1_000_000L/MediaExport.FPS;double ms=i*1000.0/MediaExport.FPS;
                boolean[] sent={false};
                for(int tries=0;!sent[0]&&tries<2000&&failure[0]==null;tries++){
                    d.main(()->{Picture p=r.buffer();if(p!=null){a.stage.recordVideoFrame(p,w,h,ms);r.offer(p,us);sent[0]=true;}});
                    if(!sent[0])Thread.sleep(5);
                }
                require(sent[0]&&failure[0]==null,"Export "+ratio+" : image "+i+" non acceptée"+(failure[0]==null?"":" ("+failure[0].getMessage()+")"));
            }
            d.main(()->r.end(frames*1_000_000L/MediaExport.FPS));
            encoder.join(60000);
            require(failure[0]==null&&movie[0]!=null,"Export "+ratio+" : "+(failure[0]==null?"délai dépassé":failure[0].getMessage()));
            MediaMetadataRetriever metadata=new MediaMetadataRetriever();
            Bitmap image;
            try{metadata.setDataSource(movie[0].getPath());image=metadata.getFrameAtTime(500_000,MediaMetadataRetriever.OPTION_CLOSEST);}
            finally{metadata.release();}
            require(image!=null,"Image extraite de la vidéo "+ratio);
            try(FileOutputStream fos=new FileOutputStream(new File(proofs,"export-"+tag+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,fos);}
            int iw=image.getWidth(),ih=image.getHeight();
            require(iw==w&&ih==h,"Dimensions de la vidéo "+ratio+" : "+iw+"×"+ih);
            int[] px=new int[iw*ih];image.getPixels(px,0,iw,0,0,iw,ih);
            int background=px[(ih-1)*iw+iw-1];int left=iw,top=ih,right=-1,bottom=-1;
            for(int y=0;y<ih;y++)for(int x=0;x<iw;x++)if(colorDistance(px[y*iw+x],background)>40){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y);}
            require(right>=0,"Image vide pour "+ratio);
            float bw=(right-left+1)/(float)iw,bh=(bottom-top+1)/(float)ih;
            if(ratio.equals("9:16"))require(bw>=.9f&&bh>=.7f&&bottom/(float)ih<=.82f,"9:16 : contenu en hauteur, texte dans la zone sûre basse");
            else require(bw>=.9f&&bh>=.9f,ratio+" : cadre rempli sans bande");
            out.append(String.format(Locale.ROOT,"%s %d×%d : contenu %.0f %% × %.0f %%, bas du contenu à %.0f %% ; ",ratio,iw,ih,bw*100,bh*100,bottom*100f/ih));
            image.recycle();
        }
        return "Export des trois formats avec le même texte : "+out;
    }
    private static int colorDistance(int a,int b){return Math.abs(((a>>16)&255)-((b>>16)&255))+Math.abs(((a>>8)&255)-((b>>8)&255))+Math.abs((a&255)-(b&255));}

    private static void selectRatio(DeviceChecks d,MainActivity a,String ratio)throws Exception{
        int index=ratio.equals("16:9")?0:ratio.equals("9:16")?1:2;
        d.main(()->a.scene.studioTabs[5].performClick());
        d.main(()->{
            require(a.scene!=null&&a.scene.formatOptions[index]!=null&&a.scene.formatOptions[index].performClick(),
                "Format de projet sélectionnable : "+ratio);
            require(a.db.settings.optString("formatVideo").equals(ratio)&&a.scene.formatOptions[index].isSelected()
                &&a.scene.formatButton==a.scene.formatOptions[index],"Format d’export enregistré et sélectionné : "+ratio);
        });
    }

    private static void dClickMotion(DeviceChecks d,MainActivity a,String label)throws Exception{
        d.main(()->a.go("personnages")); // Les gestes sont sur l’écran Personnages, plus dans Perso.
        d.waitFor("Geste courant affiché sur Personnages",()->DeviceChecks.named(a.content,a.t("reglages.mouvements.normal"))!=null,5000);
        d.click(a,a.t("reglages.mouvements.normal")); // Ouvre la liste des gestes.
        d.click(a,label);
        d.main(()->a.go("scene"));
    }

    private static boolean fullyVisible(View view){
        if(view==null)return false;Rect bounds=new Rect();
        return view.getGlobalVisibleRect(bounds)&&bounds.width()==view.getWidth()&&bounds.height()==view.getHeight();
    }

    private static int countSoon(View view,String label){
        if(view==null||view.getVisibility()!=View.VISIBLE)return 0;int count=0;
        if(view instanceof TextView){String text=((TextView)view).getText().toString().toLowerCase(java.util.Locale.ROOT);
            String needle=label.toLowerCase(java.util.Locale.ROOT);int from=0;
            while((from=text.indexOf(needle,from))>=0){count++;from+=needle.length();}}
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)count+=countSoon(group.getChildAt(i),label);}
        return count;
    }

    private static void checkDimensions(String ratio,int hdW,int hdH,int uhdW,int uhdH){
        require(MediaExport.Quality.HD.width(ratio)==hdW&&MediaExport.Quality.HD.height(ratio)==hdH
            &&MediaExport.Quality.UHD.width(ratio)==uhdW&&MediaExport.Quality.UHD.height(ratio)==uhdH,
            "Dimensions HD/UHD du format "+ratio);
    }

    private static void restoreJson(MainActivity a,String key,JSONObject value){
        if(value==null){a.db.settings.remove(key);a.db.saveSettings();}else a.db.set(key,value);
    }

    private static void restoreValue(MainActivity a,String key,boolean present,Object value){
        if(present)a.db.set(key,value);else{a.db.settings.remove(key);a.db.saveSettings();}
    }
    /** Diagnostic : taille et position écran de chaque ancêtre, jusqu’au panneau. */
    static String chainDump(View v,View stop){
        StringBuilder b=new StringBuilder();
        for(View c=v;c!=null;c=c.getParent() instanceof View?(View)c.getParent():null){
            int[] at=new int[2];c.getLocationOnScreen(at);
            b.append(c.getClass().getSimpleName()).append(' ').append(c.getWidth()).append('x').append(c.getHeight())
             .append('@').append(at[0]).append(',').append(at[1]).append(c.getVisibility()==View.VISIBLE?"":"(caché)").append(" > ");
            if(c==stop)break;
        }
        return b.toString();
    }
    /** Diagnostic : enfants directs d’une page, avec leur largeur et leur hauteur. */
    static String childrenDump(View page){
        if(!(page instanceof android.view.ViewGroup))return "aucun";
        android.view.ViewGroup g=(android.view.ViewGroup)page;StringBuilder b=new StringBuilder(g.getClass().getSimpleName()+" "+g.getWidth()+"x"+g.getHeight()+" [");
        for(int i=0;i<g.getChildCount();i++){View c=g.getChildAt(i);b.append(c.getClass().getSimpleName()).append(' ').append(c.getWidth()).append('x').append(c.getHeight()).append(i<g.getChildCount()-1?", ":"");}
        return b.append(']').toString();
    }
}
