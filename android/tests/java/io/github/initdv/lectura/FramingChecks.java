package io.github.initdv.lectura;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Picture;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.RadioButton;
import android.widget.SeekBar;
import java.io.File;
import org.json.JSONObject;
import static io.github.initdv.lectura.DeviceChecks.require;
import static io.github.initdv.lectura.SceneLayout.Control;

final class FramingChecks {
    static void defaults(MainActivity a){
        SceneLayout frame=a.stage.screenLayout();
        require(a.scene.scroll.getHeight()>0&&a.stage.getGlobalVisibleRect(new Rect()),"Le plateau doit occuper une zone visible entre les deux barres");
        SceneLayout.Composition expected=SceneLayout.Composition.of(a.stage.outputRatio());
        require(!frame.atlas&&frame.composition==expected,"Composition du format "+a.stage.outputRatio()+" ; "+geometry(a));
        if(expected==SceneLayout.Composition.VERTICAL)require(near(frame.termWidth,frame.width*.88f)&&near(frame.termHeight,frame.height*.20f)&&near(frame.termY+frame.termHeight,frame.height*.80f),
            "9:16 : texte en bas, dans la zone sûre ; "+geometry(a));
        else require(near(frame.termX+frame.termWidth,frame.width),"Texte à droite du personnage ; "+geometry(a));
        require(frame.terminalBodyAt(frame.termX+8,frame.bodyTop()+8)&&!frame.terminalBodyAt(frame.termX-8,frame.bodyTop()+8)
            &&!frame.terminalBodyAt(frame.termX+8,frame.termY+frame.termHeight+1),"Défilement limité à la fenêtre du terminal");
        View eye=DeviceChecks.named(a.stage,a.t("scene.oeil.masquer")),button=DeviceChecks.named(a.scene.toolbar,a.t("scene.reglages"));
        // Terminal masqué en Projet : pas d’œil visible hors lecture et export ; pendant la lecture, il reste dans le coin.
        require(eye==null||eye.getVisibility()!=View.VISIBLE||eye.getRight()<=a.stage.viewX(frame.termX+frame.termWidth)+a.ui.d(2),"Œil dans le coin du terminal");
        Rect bounds=new Rect();
        require(button!=null&&button.getGlobalVisibleRect(bounds)&&bounds.height()==button.getHeight(),
            "Accès Scène en dehors du terminal ; hauteur visible "+bounds.height()+" / "+(button==null?0:button.getHeight())+" px");
        require(SceneLayout.closePortrait(480,720,true)&&SceneLayout.closePortrait(600,1000,true)&&SceneLayout.closePortrait(720,1200,true),"Portrait étroit ou allongé");
        require(!SceneLayout.closePortrait(600,1243,false)&&!SceneLayout.closePortrait(600,999,true)&&!SceneLayout.closePortrait(721,1500,true),"Paysage, tablette et limites du cadrage");
        JSONObject invalid=Library.PrefsJson("{\"largeur\":-1000,\"hauteur\":1000,\"taille\":-1000,\"horizontal\":9999,\"vertical\":\"invalide\"}");
        require(Control.WIDTH.value(invalid,true,false)==Control.WIDTH.wideMin&&Control.HEIGHT.value(invalid,true,false)==Control.HEIGHT.wideMax
            &&Control.SIZE.value(invalid,true,false)==Control.SIZE.wideMin&&Control.X.value(invalid,true,false)==Control.X.wideMax&&Control.Y.value(invalid,true,false)==0,"Bornage des préférences");
        require(a.refs.characters().size()==7,"Sept dessins à vérifier");
        for(JSONObject def:a.refs.characters()){
            float[] box=a.svg(def.optString("svgScene",def.optString("svg"))).box;
            boolean centered=AichaTrack.matches(def);
            for(int[] viewport:new int[][]{{320,568},{390,780},{430,932},{600,1243},{720,1200}}){
                float w=viewport[0]-2*SceneLayout.SIDE_PADDING;
                float h=SceneLayout.height(viewport[0],viewport[1],false,true);
                SceneLayout portrait=SceneLayout.forComposition(SceneLayout.Composition.VERTICAL,null,box,centered,false);
                require(portrait.actorScale>0&&portrait.actorY>0,"Personnage visible en portrait");
                for(boolean atlas:new boolean[]{false,true})for(int sign:new int[]{-1,1}){
                    JSONObject values=new JSONObject();Refs.put(values,"echelle",400);Refs.put(values,"horizontal",35*sign);Refs.put(values,"vertical",35*sign);
                    SceneLayout ext=SceneLayout.forComposition(SceneLayout.Composition.VERTICAL,values,box,centered,atlas);
                    // Atlas : le personnage tient dans sa bande. Classic : réglage manuel, sortie d’écran acceptée ;
                    // le décalage demandé est appliqué tel quel, sans bornage.
                    if(atlas)require(ext.actorX>=0&&ext.actorY>=0&&ext.actorX+box[2]*ext.actorScale<=ext.width+.01f
                        &&ext.actorY+box[3]*ext.actorScale<=ext.actorLaneBottom()+.01f,"Personnage hors cadre à taille maximale : "+def.optString("id"));
                    else{
                        float shift=35*sign/100f;
                        require(near(ext.actorX,ext.backdropWidth*(.50f+shift)-box[2]*ext.actorScale/2)
                            &&near(ext.actorY,(ext.backdropHeight-box[3]*ext.actorScale)/2+ext.backdropHeight*shift),"Position Classic appliquée sans bornage : "+def.optString("id"));
                    }
                    if(atlas){
                        separated(ext,box);
                        Refs.put(values,SceneLayout.ACTOR_SIDE,"droite");
                        SceneLayout other=SceneLayout.forComposition(SceneLayout.Composition.VERTICAL,values,box,centered,true);
                        separated(other,box);
                        // En 9:16 le côté déplace le personnage dans la bande pleine largeur ; taille et texte inchangés.
                        require(other.actorOnRight&&!ext.actorOnRight&&near(other.actorScale,ext.actorScale)&&near(other.termX,ext.termX)&&other.actorX>ext.actorX,"Atlas 9:16 : le côté doit déplacer le personnage sans changer sa taille");
                    }
                    Refs.put(values,"zoom",65);SceneLayout zoom=SceneLayout.forComposition(SceneLayout.Composition.VERTICAL,values,box,centered,atlas);
                    require(near(zoom.actorScale,ext.actorScale*.65f),"Zoom du personnage");
                    Refs.put(values,"echelle",55);SceneLayout mini=SceneLayout.forComposition(SceneLayout.Composition.VERTICAL,values,box,centered,atlas);
                    require(mini.actorScale<zoom.actorScale,"Échelle sans plateau à taille maximale");
                }
            }
            SceneLayout landscape=SceneLayout.forComposition(SceneLayout.Composition.LANDSCAPE,null,box,centered,false);
            require(near(landscape.termX,960*.38f)&&near(landscape.termHeight,540),"Cadrage par défaut en paysage");
        }
    }

    static boolean onScreen(View v){Rect bounds=new Rect();return v!=null&&v.getGlobalVisibleRect(bounds)&&bounds.height()==v.getHeight();}
    static void presentation(MainActivity a){
        a.scene.capture.performClick();
        require(a.stage.presenting&&a.scene.panel.getVisibility()==View.GONE&&a.scene.dock.getVisibility()==View.GONE,"Commandes masquées en présentation");
        View face=DeviceChecks.named(a.stage,a.t(a.stage.atlasMode?"scene.texte.label":"scene.terminal"));
        require(face!=null,"Zone tactile de la scène (Atlas : "+a.stage.atlasMode+")");
        face.performClick();face.performClick();
        require(!a.stage.presenting&&a.scene.panel.getVisibility()==View.VISIBLE&&DeviceChecks.named(a.scene.toolbar,a.t("scene.reglages"))!=null,
            "Double appui : commandes et cadrage rétablis");
    }

    static String shortPortrait(DeviceChecks d,Context ctx)throws Exception{
        MainActivity a=d.openResumed(ctx);boolean saved=a.stage.atlasMode;
        JSONObject preferences=a.db.settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
        try{
            d.waitFor("Fenêtre du petit portrait",()->a.hasWindowFocus()&&a.firstFrame&&a.stage.screenLayout().width>0,10000);
            d.main(()->{a.dismiss();a.db.set(SceneLayout.ATLAS_PREFERENCE,new JSONObject());
                require(Math.abs(a.scene.scroll.getWidth()/a.ui.density-320)<2,"Portrait court de 320 dp");});
            for(boolean atlas:new boolean[]{false,true}){
                d.main(()->a.setAtlas(atlas));d.click(a,"Réglages de la scène");
                try{
                    d.waitFor("Commandes Scène accessibles sur petit écran (Atlas : "+atlas+")",()->onScreen(DeviceChecks.named(a.modal,a.t("commun.fermer")))
                        &&onScreen(DeviceChecks.named(a.modal,a.t("scene.enregistrer")))
                        &&onScreen(DeviceChecks.named(a.modal,a.t("atlas.cadrage.taille"),SeekBar.class))
                        &&(!atlas||onScreen(side(a,false))&&onScreen(side(a,true))),5000);
                }catch(AssertionError e){
                    d.main(()->{throw new AssertionError(e.getMessage()+" ; fermer "+visible(DeviceChecks.named(a.modal,a.t("commun.fermer")))
                        +" ; vidéo "+visible(DeviceChecks.named(a.modal,a.t("scene.enregistrer")))
                        +" ; taille "+visible(DeviceChecks.named(a.modal,a.t("atlas.cadrage.taille"),SeekBar.class))
                        +" ; gauche "+visible(side(a,false))+" ; droite "+visible(side(a,true)),e);});
                }
                d.main(()->{
                    require(DeviceChecks.named(a.scene.dock,a.t("atlas.cadrage.taille"),SeekBar.class)==null,"Taille uniquement dans Scène");
                    if(atlas){
                        float before=a.stage.screenLayout().actorX;
                        chooseSide(a,true);SceneLayout after=a.stage.screenLayout();
                        require(after.actorOnRight&&after.actorX>before+(after.composition==SceneLayout.Composition.VERTICAL?0:after.width*.60f),"Le choix déplace et sépare réellement l’acteur");
                        separated(after,a.stage.artwork.box);
                        chooseSide(a,false);require(!a.stage.screenLayout().actorOnRight,"Retour à gauche sans défilement");
                    }
                });
                if(atlas)d.screen(a,DeviceChecks.proofDirectory(ctx),"atlas-commandes-320",320,568,false);
                d.click(a,"Fermer");
                d.waitFor("Commandes accessibles en défilant",()->onScreen(a.scene.launch)&&onScreen(a.scene.mute),5000);
                d.main(()->presentation(a));
                d.waitFor("Commandes à nouveau accessibles après présentation",()->onScreen(a.scene.launch),5000);
            }
            return "320×568, Classic et Atlas : vidéo, taille et côtés Atlas accessibles sans défilement ; permutation réelle dans les deux sens ; lecture et volume dans le dock, sortie de présentation en deux appuis";
        }finally{d.main(()->{a.db.set(SceneLayout.ATLAS_PREFERENCE,preferences);a.setAtlas(saved);a.finish();});}
    }

    private static String visible(View v){
        if(v==null)return "absent";
        Rect rect=new Rect();boolean shown=v.getGlobalVisibleRect(rect);
        return v.getWidth()+"×"+v.getHeight()+" "+(shown?rect.toShortString():"masqué");
    }

    static void duringPlayback(DeviceChecks d,MainActivity a)throws Exception{
        Reading reading=a.reading;Stage stage=a.stage;
        double[] before=new double[1];
        d.main(()->before[0]=reading.time());
        d.click(a,"Réglages de la scène");
        d.main(()->set(a,Control.WIDTH,61));
        d.waitFor("Lecture et terminal actifs pendant le cadrage",()->a.reading==reading&&a.stage==stage&&reading.playing
            &&reading.time()>before[0]+200&&near(stage.screenLayout().termWidth,stage.screenLayout().width*.61f),5000);
        d.click(a,"Réinitialiser le cadrage");d.click(a,"Fermer");
        d.main(()->require(a.reading==reading&&reading.playing&&a.stage==stage,"Cadrage sans recréer la lecture"));
    }

    static String run(DeviceChecks d,Context ctx)throws Exception{
        d.progress("Portrait allongé : ouverture");MainActivity a=d.openResumed(ctx);
        Project previous=a.project;
        JSONObject saved=a.db.settings.optJSONObject(SceneLayout.PREFERENCE),savedAtlas=a.db.settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
        boolean atlas=a.db.settings.optBoolean("modeAtlas");
        String format=a.db.settings.optString("formatVideo","9:16");
        try{
            d.main(()->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            d.waitFor("Fenêtre du portrait allongé",()->a.isForeground&&a.hasWindowFocus()&&a.firstFrame
                &&a.root.getWidth()==1080&&a.root.getHeight()==2400,12000);
            d.progress("Portrait allongé : préparation d’Aïcha");
            d.main(()->{
                // Précondition du portrait allongé : le format 9:16 (TikTok), indépendamment des tests précédents.
                a.db.set("formatVideo","9:16");a.db.set("modeAtlas",false);a.db.set(SceneLayout.PREFERENCE,new JSONObject());
                Project p=new Project(a.db.settings);p.character="aicha";p.emotions=true;
                p.text="Je te présente le nouveau cadrage de Lectura. Le personnage apparaît devant le terminal.\n".repeat(36);
                a.open(p);a.stage.aicha.reduced=false;
            });
            d.waitFor("Montage de la scène",()->a.stage.screenLayout().width>0&&onScreen(a.scene.launch),10000);
            File dir=DeviceChecks.proofDirectory(ctx);
            d.main(()->{
                float width=a.scene.scroll.getWidth()/a.ui.density;
                require(Math.abs(width-600)<2&&a.stage.aicha!=null,"Portrait de 600 dp et Aïcha attendus : "+width+" dp");
            });
            d.progress("Portrait allongé : rotation et retour");
            rotate(d,a,dir);
            d.progress("LECTURA_OK rotation-scene : 1080×2400 → 2400×1080 → 1080×2400 à 288 dpi ; cadrages Classic et aperçu en pause conservé à 3200 ms, reprise du même aperçu");
            d.main(()->{
                a.launch(false);
                require(!a.reading.playing,"Pause pour le contrôle visuel en portrait");
                a.seek((int)(a.reading.duration-3000-a.reading.time()));
            });
            d.progress("Portrait allongé : terminal à droite et défilement");
            d.screen(a,dir,"portrait-terminal-droite",1080,2400,false);
            d.main(()->touchContract(a));
            d.click(a,"Masquer le texte du terminal");d.main(()->require(a.stage.masked,"Œil du terminal en portrait allongé"));
            d.click(a,"Afficher le texte du terminal");
            d.progress("Portrait allongé : réglages et premier plan");
            change(d,a);
            d.screen(a,dir,"portrait-curseurs",1080,2400,false);
            d.click(a,"Fermer");
            d.main(()->{
                // Use a marked right-hand gesture, not an arbitrary timestamp near the
                // end: the reading plan now deliberately leaves the hands at rest there.
                var cue=a.reading.aicha.plan.cues.stream().filter(c->c.hand>0&&c.kind.equals("presente")).findFirst().orElseThrow();
                a.reading.seek((cue.start+(cue.end-cue.start)*.52)*1000);a.stage.updatePose(1200);a.stage.refresh();
            });
            d.screen(a,dir,"portrait-main-premier-plan",1080,2400,false);
            int[] palmPixels=new int[1];d.main(()->palmPixels[0]=front(a.stage));
            d.main(()->{a.go("reglages");a.go("scene");});d.click(a,"Réglages de la scène");
            d.waitFor("Retour à la scène avec les curseurs",()->a.modal!=null&&a.stage!=null&&a.stage.screenLayout().width>0,6000);
            d.main(()->require(near(a.stage.screenLayout().termWidth,a.stage.screenLayout().width*.63f),"Cadrage retrouvé après navigation"));
            d.click(a,"Réinitialiser le cadrage");d.click(a,"Fermer");
            d.main(()->defaults(a));
            d.progress("LECTURA_OK atlas-personnage : "+atlasActor(d,a,dir));
            return "1080×2400 à 288 dpi : terminal à droite, œil et défilement, "+palmPixels[0]
                +" pixels de la main animée devant le terminal ; cadrage réglable, persistant et réinitialisé, PNG et rendu vidéo 9:16/16:9";
        }finally{d.main(()->{
            a.db.set(SceneLayout.PREFERENCE,saved);a.db.set(SceneLayout.ATLAS_PREFERENCE,savedAtlas);a.db.set("modeAtlas",atlas);
            a.db.set("formatVideo",format);
            a.open(previous);a.draft();a.finish();
        });}
    }

    private static String atlasActor(DeviceChecks d,MainActivity a,File dir)throws Exception{
        d.main(()->{
            a.db.set("modeAtlas",true);a.db.set(SceneLayout.ATLAS_PREFERENCE,new JSONObject().put("largeur",60));
            Project p=new Project(a.db.settings);p.character="aicha";p.speed=1;p.cps=28;
            p.text="Voici une histoire originale qui traverse le plus grand éventail possible de sentiments humains.";
            a.open(p);a.stage.aicha.reduced=false;a.launch(true);
        });
        d.waitFor("Aperçu Atlas et cadrage prêts",()->a.reading!=null&&a.reading.playing&&a.stage.screenLayout().atlas
            &&onScreen(a.stage),10000);
        Reading[] before={null};String[] hand={null};double[] pos={0},measured=new double[3];float[][] calm={null};
        d.main(()->{
            Reading r=before[0]=a.reading;r.pause();
            var cue=r.aicha.plan.cues.stream().filter(c->c.kind.equals("illustre")&&c.hand!=0).findFirst().orElseThrow();
            r.seek(1000*(cue.start+.66*(cue.end-cue.start)));pos[0]=r.time();hand[0]=cue.hand>0?"r":"l";a.playState();
        });
        d.click(a,a.t("scene.reglages"));
        d.main(()->{
            SceneLayout first=a.stage.screenLayout();set(a,Control.SIZE,400);SceneLayout max=a.stage.screenLayout();
            a.stage.updatePose(1000);
            int oldHeight=silhouette(a.stage.artwork,first.actorScale),newHeight=silhouette(a.stage.artwork,max.actorScale);
            measured[0]=(double)newHeight/oldHeight;measured[1]=newHeight/max.height;
            require(measured[0]>1.55&&near(first.termWidth,max.termWidth),"Agrandissement dans la colonne sans réduire le texte");
            separated(max,a.stage.artwork.box);
            set(a,Control.X,-35);float farLeft=a.stage.screenLayout().actorX;
            set(a,Control.X,35);require(a.stage.screenLayout().actorX>farLeft+3,"La position horizontale doit bouger à 400 %");
            set(a,Control.X,0);
        });
        d.main(()->{chooseMotion(a,"calme");a.stage.updatePose(1000);calm[0]=handPoint(a.stage.artwork,hand[0]);});
        d.main(()->{
            chooseMotion(a,"vif");a.stage.updatePose(1000);
            float[] lively=handPoint(a.stage.artwork,hand[0]);
            measured[2]=Math.hypot(lively[0]-calm[0][0],lively[1]-calm[0][1])*a.stage.screenLayout().actorScale;
            require(measured[2]>20,"La main doit se déplacer visiblement à temps source constant : "+measured[2]+" dp");
            require(a.db.draft().motion.equals("vif"),"Mouvements Vifs retrouvés dans le brouillon");
            actorPixels(a.stage);videoMatchesPreview(a.stage,360,640);
        });
        d.screen(a,dir,"atlas-commandes-et-taille",1080,2400,false);
        d.click(a,a.t("commun.fermer"));
        d.screen(a,dir,"atlas-aicha-max-gauche",1080,2400,false);
        d.click(a,a.t("scene.reglages"));
        d.waitFor("Commande de côté du personnage",()->onScreen(side(a,true)),5000);
        d.main(()->{
            SceneLayout left=a.stage.screenLayout();chooseSide(a,true);SceneLayout right=a.stage.screenLayout();
            require(right.actorOnRight&&right.actorX-left.actorX>(left.composition==SceneLayout.Composition.VERTICAL?0:left.width*.58f)&&near(left.actorScale,right.actorScale),"Permutation visible, taille inchangée à 400 %");
            a.stage.updatePose(1000);actorPixels(a.stage);videoMatchesPreview(a.stage,360,640);
        });
        d.click(a,a.t("commun.fermer"));
        d.screen(a,dir,"atlas-aicha-max-droite",1080,2400,false);
        d.main(()->{
            samePause(a,before[0],pos[0]);
            require(a.scene.launch.getLineCount()==1&&a.scene.launch.getLayout().getEllipsisCount(0)==0,"Reprendre sur une seule ligne sans rognage");
            JSONObject preferences=new Library(a.refs).settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
            require(preferences!=null&&preferences.optInt("echelle")==400&&preferences.optString(SceneLayout.ACTOR_SIDE).equals("droite"),"Côté et taille Atlas conservés après fermeture");
        });
        d.click(a,a.t("scene.reglages"));
        d.main(()->{
            set(a,Control.WIDTH,30);SceneLayout f=a.stage.screenLayout();
            // En 9:16 la limite est la hauteur de la bande du personnage (le texte est en bas) ; en 16:9, la colonne.
            float need=f.composition==SceneLayout.Composition.VERTICAL?f.actorLaneBottom()*.75f:f.height*.65f;
            require(silhouette(a.stage.artwork,f.actorScale)>need,"On peut agrandir Aïcha en réduisant l’espace HOLO");
            actorPixels(a.stage);
        });
        d.click(a,a.t("commun.fermer"));
        d.screen(a,dir,"atlas-aicha-max-droite-holo-etroit",1080,2400,false);
        d.click(a,a.t("scene.reglages"));d.click(a,a.t("atlas.cadrage.reset"));
        d.main(()->require(!a.stage.screenLayout().actorOnRight&&DeviceChecks.named(a.modal,a.t("android.atlas.actorLeft"),RadioButton.class).isChecked(),"Réinitialisation vers la gauche"));
        d.click(a,a.t("commun.fermer"));
        return String.format(java.util.Locale.ROOT,"Aïcha à 400 %% dans Atlas : silhouette ×%.2f dans la même colonne, %.0f %% du plateau à largeur HOLO 60 %%, puis plus de 65 %% à largeur 30 %% ; déplacement main Calmes → Vifs %.1f dp ; permutation et parité PNG/vidéo sans chevauchement",measured[0],100*measured[1],measured[2]);
    }

    static RadioButton side(MainActivity a,boolean right){
        return DeviceChecks.named(a.modal,a.t(right?"android.atlas.actorRight":"android.atlas.actorLeft"),RadioButton.class);
    }
    static void chooseSide(MainActivity a,boolean right){
        RadioButton b=side(a,right);require(onScreen(b)&&b.isEnabled(),"Commande de côté Atlas accessible");
        b.performClick();require(b.isChecked(),"Côté Atlas choisi");
    }
    private static void separated(SceneLayout f,float[] box){
        require(f.actorX>=f.actorLaneLeft()&&f.actorX+f.actorScale*box[2]<=f.actorLaneRight()+.01f,"Le personnage doit tenir dans sa colonne Atlas");
        float x=(f.bodyLeft()+f.bodyRight())*.5f,y=(f.bodyTop()+f.bodyBottom())*.5f;
        // En 9:16, le personnage est dans la bande haute et le texte dans la bande basse : on compare ces bandes.
        float actorY=f.composition==SceneLayout.Composition.VERTICAL?f.actorLaneBottom()*.5f:y;
        require(f.terminalBodyAt(x,y)&&!f.terminalBodyAt((f.actorLaneLeft()+f.actorLaneRight())*.5f,actorY),"Zone tactile distincte du personnage");
    }
    private static void actorPixels(Stage stage){
        SceneLayout f=stage.screenLayout();separated(f,stage.artwork.box);
        Bitmap b=Bitmap.createBitmap((int)Math.ceil(f.width),(int)Math.ceil(f.height),Bitmap.Config.ARGB_8888);
        try{
            stage.artwork.draw(new Canvas(b),f.actorX,f.actorY,f.actorScale);
            int w=b.getWidth(),total=0;int[] row=new int[w];
            for(int y=0;y<b.getHeight();y++){
                b.getPixels(row,0,w,0,y,w,1);
                for(int x=0;x<w;x++)if((row[x]>>>24)>170){
                    require(x+1>f.actorLaneLeft()&&x<f.actorLaneRight(),"Silhouette ou main dans le texte à x="+x);
                    total++;
                }
            }
            require(total>800,"Aïcha doit être visiblement dessinée dans sa colonne");
        }finally{b.recycle();}
    }

    private static int silhouette(Svg art,float scale){
        Bitmap b=Bitmap.createBitmap((int)Math.ceil(art.box[2]*scale),(int)Math.ceil(art.box[3]*scale),Bitmap.Config.ARGB_8888);
        try{
            art.draw(new Canvas(b),0,0,scale);
            int w=b.getWidth(),first=b.getHeight(),last=-1;int[] row=new int[w];
            for(int y=0;y<b.getHeight();y++){
                b.getPixels(row,0,w,0,y,w,1);int solid=0;
                for(int argb:row)if((argb>>>24)>224)solid++;
                if(solid>=5){first=Math.min(first,y);last=y;}
            }
            require(last>first,"Silhouette de la lectrice absente");return last-first+1;
        }finally{b.recycle();}
    }

    private static void chooseMotion(MainActivity a,String id){
        RadioButton button=DeviceChecks.named(a.modal,a.t("reglages.mouvements."+id),RadioButton.class);
        require(onScreen(button)&&button.isEnabled(),"Réglage de mouvement visible dans Scène : "+id);
        button.performClick();require(button.isChecked()&&a.project.motion.equals(id),"Réglage de mouvement actif : "+id);
    }

    private static void rotate(DeviceChecks d,MainActivity a,File dir)throws Exception{
        d.main(()->{defaults(a);a.launch(true);});
        d.waitFor("Aperçu prêt pour la rotation",()->a.reading!=null&&a.reading.playing&&onScreen(a.scene.launch),10000);
        Reading[] previous=new Reading[1];double[] time=new double[1];
        d.click(a,a.t("scene.pause"));
        d.main(()->{
            Reading r=previous[0]=a.reading;require(!r.playing,"Aperçu en pause avant rotation");
            r.seek(3200);time[0]=r.time();
            a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        });
        d.waitFor("Rotation en paysage",()->a.root.getWidth()==2400&&a.root.getHeight()==1080&&!a.stage.screenLayout().closePortrait,10000);
        d.main(()->{
            SceneLayout frame=a.stage.screenLayout();
            // Un téléphone couché affiche le cadre du format choisi, centré ; en 16:9 le terminal reste à droite.
            SceneLayout.Composition expected=SceneLayout.Composition.of(a.stage.outputRatio());
            require(frame.composition==expected&&(expected!=SceneLayout.Composition.LANDSCAPE
                ||(near(frame.termWidth,.62f*frame.width)&&near(frame.termHeight,frame.height))),"Cadre du format "+a.stage.outputRatio()+" en paysage ; "+geometry(a));
            samePause(a,previous[0],time[0]);
        });
        d.screen(a,dir,"rotation-paysage",2400,1080,false);
        d.main(()->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        d.waitFor("Retour en portrait",()->a.root.getWidth()==1080&&a.root.getHeight()==2400&&a.stage.screenLayout().closePortrait,10000);
        d.waitFor("Barres sûres restaurées en portrait",()->{
            WindowInsets insets=a.root.getRootWindowInsets();
            return a.scene!=null&&!a.scene.isLandscape()&&insets!=null&&!insets.isVisible(WindowInsets.Type.ime())
                &&a.root.getPaddingBottom()>=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()).bottom;
        },5000);
        d.main(()->{defaults(a);samePause(a,previous[0],time[0]);});
        d.screen(a,dir,"rotation-retour-portrait",1080,2400,false);
        d.click(a,a.t("scene.reprendre"));
        d.waitFor("Reprise sans recréer l’aperçu après rotation",()->a.reading==previous[0]&&a.reading.playing&&a.reading.time()>time[0]+200,5000);
    }

    private static void samePause(MainActivity a,Reading r,double position){
        boolean same=a.reading==r,paused=!r.playing,notStopped=!a.stopped;
        double delta=Math.abs(r.time()-position);boolean visible=a.scene!=null&&onScreen(a.scene.launch);
        require(same&&paused&&notStopped&&delta<1&&visible,
            "La rotation doit conserver la lecture, sa position et le contrôle Reprendre (même lecture="+same+", pause="+paused+", non arrêtée="+notStopped+", écart="+delta+" ms, Reprendre visible="+visible+", padding bas="+a.root.getPaddingBottom()+", fenêtre="+a.root.getWidth()+"×"+a.root.getHeight()+", contenu="+a.content.getHeight()+")");
    }
    private static String geometry(MainActivity a){
        var c=a.getResources().getConfiguration();SceneLayout f=a.stage.screenLayout();
        return "orientation="+c.orientation+", écran dp="+c.screenWidthDp+"×"+c.screenHeightDp+", rapproché="+f.closePortrait
            +", Atlas="+f.atlas+", scène="+f.width+"×"+f.height+", terminal="+f.termWidth+"×"+f.termHeight
            +", cadrage="+a.db.settings.optJSONObject(SceneLayout.preference(f.atlas));
    }
    private static boolean near(float a,float b){return Math.abs(a-b)<.025f;}
    static void set(MainActivity a,Control control,int value){
        SeekBar slider=DeviceChecks.named(a.modal,a.t(control.label(a.stage.atlasMode)),SeekBar.class);
        require(slider!=null,"Curseur absent : "+control.key);
        Bundle args=new Bundle();args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,value);
        require(slider.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args),"Curseur inactif : "+control.key);
        require(slider.getProgress()==value&&slider.getStateDescription().toString().endsWith(value+" %"),"Valeur non affichée : "+control.key);
    }

    private static void change(DeviceChecks d,MainActivity a)throws Exception{
        d.click(a,"Réglages de la scène");
        d.main(()->{
            Stage stage=a.stage;Reading r=a.reading;SceneLayout old=stage.screenLayout();
            // Freeze an actual right-arm presentation gesture, not a separate hand prop.
            AichaMotion.Cue cue=r.aicha.plan.cues.stream().filter(c->c.kind.equals("presente")&&c.side==1).findFirst().orElseThrow();
            r.seek(1000*(cue.start+.50*(cue.end-cue.start)));stage.updatePose(0);
            Bitmap portrait=png(stage,360,640),landscape=png(stage,640,360);
            try{
                set(a,Control.WIDTH,63);
                SceneLayout wide=stage.screenLayout();
                require(near(wide.termWidth,old.width*.63f)&&near(wide.termHeight,old.termHeight)&&sameActor(wide,old),"Largeur indépendante du terminal");
                set(a,Control.HEIGHT,88);
                SceneLayout tall=stage.screenLayout();
                float band=old.composition==SceneLayout.Composition.VERTICAL?old.height*.20f:old.height;// 9:16 : le texte a sa propre bande
                require(near(tall.termWidth,wide.termWidth)&&near(tall.termHeight,band*.88f)&&sameActor(tall,old),"Hauteur indépendante du terminal");
                // Base mesurée à 200 % juste avant le réglage (la taille par défaut n’est plus 240) ; la taille ne dépend pas de X/Y.
                set(a,Control.SIZE,200);
                SceneLayout base=stage.screenLayout();
                set(a,Control.SIZE,320);set(a,Control.X,12);set(a,Control.Y,-7);
                SceneLayout f=stage.screenLayout();
                require(near(f.actorScale,320f/200*base.actorScale)&&near(f.termHeight,tall.termHeight)&&near(f.termWidth,tall.termWidth),"Taille indépendante du personnage");
                float[] box=stage.artwork.box;
                // Horizontal : position X dans la bande du personnage, bornée à ses bords (grande silhouette).
                float bw=f.backdropWidth,aw=box[2]*f.actorScale,mx=bw*.04f;
                float expectedX=Refs.clamp(bw*(.50f+.12f)-aw/2,mx,bw-mx-aw);
                require(near(f.actorX,expectedX)
                    &&near(f.actorY+(box[3]*f.actorScale+old.actorLaneBottom()*.14f)/2,old.actorY+box[3]*old.actorScale/2),"Déplacements horizontal et vertical");
                changedPng(stage,portrait);changedPng(stage,landscape);
                videoMatchesPreview(stage,360,640);videoMatchesPreview(stage,640,360);
                a.flushSceneSettings();
                JSONObject saved=new Library(a.refs).settings.optJSONObject(SceneLayout.PREFERENCE);
                require(saved!=null&&saved.optInt(Control.WIDTH.key)==63&&saved.optInt(Control.HEIGHT.key)==88&&saved.optInt(Control.SIZE.key)==320
                    &&saved.optInt(Control.X.key)==12&&saved.optInt(Control.Y.key)==-7,"Cadrage conservé dans le stockage local");
            }finally{portrait.recycle();landscape.recycle();}
        });
    }

    private static boolean sameActor(SceneLayout a,SceneLayout b){
        return near(a.actorScale,b.actorScale)&&near(a.actorX,b.actorX)&&near(a.actorY,b.actorY);
    }
    private static Bitmap png(Stage stage,int width,int height){
        Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        stage.drawPng(new Canvas(b),width,height);return b;
    }
    private static void changedPng(Stage stage,Bitmap before){
        Bitmap after=png(stage,before.getWidth(),before.getHeight());
        try{require(!before.sameAs(after),"Le PNG doit suivre le cadrage affiché");}
        finally{after.recycle();}
    }
    private static void videoMatchesPreview(Stage stage,int w,int h){
        Bitmap expected=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888),actual=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        try{
            SceneLayout scene=SceneLayout.forComposition(SceneLayout.Composition.ofSize(w,h),stage.a.db.settings.optJSONObject(SceneLayout.preference(stage.atlasMode)),stage.artwork.box,stage.aicha!=null,stage.atlasMode);
            float scale=Math.min(w/scene.width,h/scene.height);
            Canvas preview=new Canvas(expected);preview.drawColor(scene.atlas&&!stage.a.db.settings.optBoolean("fondUni")
                ?AtlasProjection.BACKGROUND:Refs.color(stage.project.background)|0xff000000);
            preview.translate((w-scene.width*scale)/2,(h-scene.height*scale)/2);preview.scale(scale,scale);
            stage.drawScreen(preview,scene,0);
            Picture picture=new Picture();stage.recordVideoFrame(picture,w,h,0);new Canvas(actual).drawPicture(picture);
            int sampled=0,different=0;
            for(int y=2;y<h;y+=5)for(int x=2;x<w;x+=5){
                sampled++;if(colorDistance(expected.getPixel(x,y),actual.getPixel(x,y))>3)different++;
            }
            require(different*200L<=sampled,"La vidéo doit reprendre le cadre et le terminal affichés : "+w+"×"+h+", "+different+" / "+sampled+" pixels");
        }finally{expected.recycle();actual.recycle();}
    }

    /**
     * Contrat des gestes en portrait (réglages Classic, 9:16) : un doigt sur le personnage le déplace ; un doigt ailleurs,
     * hors du terminal, fait défiler la page ; un doigt sur le texte du terminal fait défiler le terminal ; deux doigts sur
     * la scène pincent le zoom sans toucher à l’échelle. Les gestes sont envoyés à la fenêtre : ils passent par le ScrollView.
     */
    private static void touchContract(MainActivity a){
        Stage stage=a.stage;SceneLayout f=stage.screenLayout();
        require(f.width>0&&!f.atlas&&f.composition==SceneLayout.Composition.VERTICAL,"Portrait Classic 9:16 attendu pour le contrat des gestes");
        android.widget.ScrollView page=a.scene.scroll;
        // La page ne défile que si son contenu (scène + panneau) dépasse l’écran. La boîte du contenu a une hauteur « enveloppante » :
        // sa hauteur est celle du contenu, pas celle de la fenêtre (le ScrollView étire seulement l’enfant direct).
        View contenu=(View)a.stage.getParent();
        require(contenu!=null,"Boîte du contenu de la scène introuvable");
        boolean defile=contenu.getHeight()>page.getHeight();
        if(!defile)requireVisible(page);
        String savedText=framingText(a);int pageTop=page.getScrollY();
        try{
            // 1. Un doigt sur le personnage : il se déplace, la page reste en place.
            float bodyX=f.actorX+stage.artwork.box[2]*f.actorScale/2,bodyY=f.actorY+stage.artwork.box[3]*f.actorScale/2;
            require(onActor(stage,bodyX,bodyY),"Le centre du personnage doit être sur son dessin");
            JSONObject beforeBody=framing(a);
            float[] body=window(stage,stage.viewX(bodyX),stage.viewY(bodyY));
            gesture(a,new float[][]{body},new float[][]{{body[0]+a.ui.f(24),body[1]+a.ui.f(30)}},12);
            JSONObject afterBody=framing(a);
            require(!sameFraming(beforeBody,afterBody),"Un doigt sur le personnage doit le déplacer : "+beforeBody+" → "+afterBody);
            require(page.getScrollY()==pageTop,"Un doigt sur le personnage ne doit pas faire défiler la page");

            // 2. Un doigt ailleurs, hors du terminal : la page défile si elle déborde (sinon elle reste en place) ; le cadrage ne bouge pas.
            require(!onActor(stage,12,12)&&!onTerminal(f,12,12),"Le point de contrôle doit être hors personnage et hors terminal");
            JSONObject beforePage=framing(a);int scrollBefore=page.getScrollY();
            float[] corner=window(stage,stage.viewX(12),stage.viewY(12));
            gesture(a,new float[][]{corner},new float[][]{{corner[0],corner[1]-a.ui.f(80)}},12);
            if(defile)require(page.getScrollY()!=scrollBefore,"Un doigt ailleurs, hors du terminal, doit faire défiler la page : "+scrollBefore+" → "+page.getScrollY());
            else require(page.getScrollY()==scrollBefore,"Sans débordement, un doigt ailleurs ne doit pas faire défiler la page : "+scrollBefore+" → "+page.getScrollY());
            require(sameFraming(beforePage,framing(a)),"Ce glissement ne doit pas déplacer le personnage");
            page.scrollTo(0,scrollBefore);

            // 3. Un doigt sur le texte du terminal : le terminal défile, la page reste en place.
            require(stage.terminalMaxScroll()>0,"Le terminal doit avoir du texte hors cadre");
            float textScroll=stage.terminalScroll();int pageBeforeText=page.getScrollY();JSONObject beforeText=framing(a);
            float[] text=window(stage,stage.viewX(f.termX+f.termWidth-10),stage.viewY(f.termY+f.termHeight*.38f));
            // Le terminal suit sa dernière ligne (position maximale après chaque mise en page) : depuis la fin, seul un doigt vers
            // le bas (texte plus ancien) peut le faire défiler ; un doigt vers le haut serait demandé vers un texte qui n’existe pas.
            boolean auFond=textScroll>=stage.terminalMaxScroll()-1;
            float glissement=a.ui.f(70)*(auFond?1:-1);
            gesture(a,new float[][]{text},new float[][]{{text[0],text[1]+glissement}},12);
            require(stage.terminalScroll()!=textScroll,"Un doigt sur le texte doit faire défiler le terminal ("+(auFond?"vers le bas, depuis la fin":"vers le haut")+") : "+textScroll+" → "+stage.terminalScroll()+" ; maximum "+stage.terminalMaxScroll());
            require(page.getScrollY()==pageBeforeText,"Le défilement du terminal ne doit pas faire défiler la page");
            require(sameFraming(beforeText,framing(a)),"Le défilement du terminal ne doit pas déplacer le personnage");
            videoMatchesPreview(stage,360,640);
            stage.mask(true);
            try{videoMatchesPreview(stage,360,640);}finally{stage.mask(false);}

            // 4. Deux doigts sur la scène : pincement. Le zoom change, l’échelle Buste/Visage (taille) reste la même.
            JSONObject beforePinch=framing(a);int pagePinch=page.getScrollY();
            float zoomBefore=Control.ZOOM.fvalue(beforePinch,f.closePortrait,false),sizeBefore=Control.SIZE.fvalue(beforePinch,f.closePortrait,false);
            float[] fixed=window(stage,stage.viewX(12),stage.viewY(12));
            float dx=a.ui.f(120),dy=a.ui.f(120);
            // Sonde : même geste que gesture(), avec l’état de la scène relevé à chaque étape (assertions inchangées).
            Reading reading=a.reading;
            String avant="canFrame="+stage.canFrame()+" rendering="+(reading!=null&&reading.rendering())+" busy="+a.exports.busy();
            View decor=a.getWindow().getDecorView();long down=SystemClock.uptimeMillis();
            send(decor,down,down,MotionEvent.ACTION_DOWN,new float[][]{fixed});
            send(decor,down,down+16,MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),new float[][]{fixed,{fixed[0]+dx,fixed[1]+dy}});
            String apresDeuxDoigts="cadrage pris="+sondeBool(stage,"framing");
            float[] p1={fixed[0]+dx,fixed[1]+dy}, q1={fixed[0]+1.6f*dx,fixed[1]+1.6f*dy};
            float[][] to={fixed,q1};
            for(int s2=1;s2<=12;s2++){
                float[][] now={fixed,{p1[0]+(q1[0]-p1[0])*s2/12f,p1[1]+(q1[1]-p1[1])*s2/12f}};
                send(decor,down,down+16L*(s2+1),MotionEvent.ACTION_MOVE,now);
            }
            String vivant="zoom vivant="+sondeZoom(stage);
            long fin=down+16L*14;
            send(decor,down,fin,MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),to);
            send(decor,down,fin+16,MotionEvent.ACTION_UP,new float[][]{to[0]});
            String sonde="Sonde : "+avant+" ; "+apresDeuxDoigts+" ; "+vivant;
            JSONObject afterPinch=framing(a);
            float zoomAfter=Control.ZOOM.fvalue(afterPinch,f.closePortrait,false),sizeAfter=Control.SIZE.fvalue(afterPinch,f.closePortrait,false);
            require(zoomAfter>zoomBefore+20,"Deux doigts doivent zoomer : "+zoomBefore+" → "+zoomAfter+" ; "+sonde);
            require(sizeAfter==sizeBefore,"Le pincement ne doit pas changer l’échelle : "+sizeBefore+" → "+sizeAfter);
            require(page.getScrollY()==pagePinch,"Le pincement ne doit pas faire défiler la page");
            require(Control.ZOOM.fvalue(afterPinch,f.closePortrait,false)<=Control.ZOOM.upper(false,false),"Le zoom reste borné à 1000 %");
        }finally{
            a.db.set(SceneLayout.PREFERENCE,parse(savedText));
            a.stage.updateFraming();a.stage.refresh();
            page.scrollTo(0,pageTop);
        }
    }
    private static String framingText(MainActivity a){JSONObject o=a.db.settings.optJSONObject(SceneLayout.PREFERENCE);return o==null?"{}":o.toString();}
    /** Sonde de diagnostic : lit un champ privé de Stage (ex. « framing ») sans changer le code testé. */
    private static String sondeBool(Stage stage,String champ){
        try{java.lang.reflect.Field f=Stage.class.getDeclaredField(champ);f.setAccessible(true);return String.valueOf(f.get(stage));}
        catch(Exception e){return "illisible ("+e+")";}
    }
    private static String sondeZoom(Stage stage){
        try{java.lang.reflect.Field f=Stage.class.getDeclaredField("liveFraming");f.setAccessible(true);
            Object live=f.get(stage);return live==null?"aucun geste en cours":String.valueOf(((JSONObject)live).optDouble("zoom",-1));}
        catch(Exception e){return "illisible ("+e+")";}
    }
    private static JSONObject framing(MainActivity a){return parse(framingText(a));}
    private static JSONObject parse(String text){try{return new JSONObject(text);}catch(org.json.JSONException e){throw new AssertionError(e);}}
    /**
     * Sans débordement : chaque élément visible de la page est entièrement à l’écran (ni coupé, ni hors cadre) et peut recevoir un
     * geste. Les zones à défilement interne (terminal, éditeur) gardent leur propre cadre : elles sont vérifiées en tant que
     * bloc, sans descendre dans leur contenu défilant.
     */
    private static void requireVisible(View racine){
        if(!(racine instanceof android.view.ViewGroup))return;
        android.view.ViewGroup groupe=(android.view.ViewGroup)racine;
        for(int i=0;i<groupe.getChildCount();i++){
            View v=groupe.getChildAt(i);
            if(v.getVisibility()!=View.VISIBLE||!v.isShown()||v.getWidth()==0||v.getHeight()==0)continue;
            Rect visible=new Rect();
            require(v.getGlobalVisibleRect(visible)&&visible.width()==v.getWidth()&&visible.height()==v.getHeight(),
                "Sans débordement, élément coupé ou hors écran : "+libelle(v)+" ; visible "+visible+" sur "+v.getWidth()+"×"+v.getHeight());
            if(!(v instanceof android.widget.ScrollView)&&!(v instanceof android.widget.HorizontalScrollView))requireVisible(v);
        }
    }
    private static String libelle(View v){
        if(v instanceof android.widget.TextView&&((android.widget.TextView)v).getText().length()>0)return v.getClass().getSimpleName()+" « "+((android.widget.TextView)v).getText()+" »";
        return v.getClass().getSimpleName()+(v.getContentDescription()!=null?" « "+v.getContentDescription()+" »":"");
    }
    private static boolean sameFraming(JSONObject x,JSONObject y){
        for(Control c:new Control[]{Control.X,Control.Y,Control.ZOOM,Control.SIZE})if(x.optDouble(c.key,0)!=y.optDouble(c.key,0))return false;
        return true;
    }
    private static boolean onActor(Stage stage,float x,float y){
        SceneLayout f=stage.screenLayout();
        return x>=f.actorX&&x<=f.actorX+stage.artwork.box[2]*f.actorScale&&y>=f.actorY&&y<=f.actorY+stage.artwork.box[3]*f.actorScale;
    }
    private static boolean onTerminal(SceneLayout f,float x,float y){
        return x>=f.termX&&x<=f.termX+f.termWidth&&y>=f.termY&&y<=f.termY+f.termHeight;
    }
    /** Point de la vue Stage (repère de la vue) converti en coordonnées de la fenêtre. */
    private static float[] window(Stage stage,float x,float y){int[] o=new int[2];stage.getLocationInWindow(o);return new float[]{o[0]+x,o[1]+y};}
    /** Geste d’un ou deux doigts envoyé à la fenêtre, interpolé sur {@code steps} pas. */
    private static void gesture(MainActivity a,float[][] from,float[][] to,int steps){
        View decor=a.getWindow().getDecorView();int n=from.length;
        long down=SystemClock.uptimeMillis();
        send(decor,down,down,MotionEvent.ACTION_DOWN,new float[][]{from[0]});
        if(n==2)send(decor,down,down+16,MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),from);
        long t=down;
        for(int s=1;s<=steps;s++){
            float[][] now=new float[n][2];
            for(int i=0;i<n;i++){now[i][0]=from[i][0]+(to[i][0]-from[i][0])*s/steps;now[i][1]=from[i][1]+(to[i][1]-from[i][1])*s/steps;}
            t=down+16L*(s+1);
            send(decor,down,t,MotionEvent.ACTION_MOVE,now);
        }
        t+=16;
        if(n==2)send(decor,down,t,MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),to);
        send(decor,down,t+16,MotionEvent.ACTION_UP,new float[][]{to[0]});
    }
    private static boolean send(View decor,long down,long now,int action,float[][] pts){
        int n=pts.length;MotionEvent.PointerProperties[] props=new MotionEvent.PointerProperties[n];MotionEvent.PointerCoords[] coords=new MotionEvent.PointerCoords[n];
        for(int i=0;i<n;i++){
            props[i]=new MotionEvent.PointerProperties();props[i].id=i;props[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            coords[i]=new MotionEvent.PointerCoords();coords[i].x=pts[i][0];coords[i].y=pts[i][1];coords[i].pressure=1f;coords[i].size=1f;
        }
        MotionEvent e=MotionEvent.obtain(down,now,action,n,props,coords,0,0,1f,1f,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
        try{return decor.dispatchTouchEvent(e);}finally{e.recycle();}
    }
    private static Bitmap screen(Stage stage){
        SceneLayout f=stage.screenLayout();
        Bitmap b=Bitmap.createBitmap((int)Math.ceil(f.width),(int)Math.ceil(f.height),Bitmap.Config.ARGB_8888);
        stage.drawScreen(new Canvas(b),f,0);return b;
    }
    private static float[] handPoint(Svg svg,String side){
        float[] point={0,5}; // Interior of the palm, before the animated wrist and arm transforms.
        Svg.Node hand=svg.get("main-"+side);require(hand!=null,"Main d’Aïcha absente");
        for(Svg.Node n=hand;n!=null;n=n.parent){Matrix m=n.transform==null?n.staticTransform:n.transform;if(m!=null)m.mapPoints(point);}
        return point;
    }
    private static int front(Stage stage){
        SceneLayout f=stage.screenLayout();Svg svg=stage.artwork;
        float[] point=handPoint(svg,"r");
        int x=Math.round(f.actorX+(point[0]-svg.box[0])*f.actorScale);
        int y=Math.round(f.actorY+(point[1]-svg.box[1])*f.actorScale);
        if(f.composition==SceneLayout.Composition.VERTICAL){
            // 9:16 : le personnage est au-dessus du texte ; la main reste dans sa bande, visible, sans traverser le texte.
            require(x>=0&&x<f.width&&y>=0&&y<f.actorLaneBottom(),"Main visible dans la bande du personnage : "+x+", "+y);
            return 0;
        }
        require(f.terminalBodyAt(x-4,y-4)&&f.terminalBodyAt(x+4,y+4),"La main doit traverser le terminal pour ce contrôle : "+x+", "+y);
        Bitmap composite=screen(stage),reference=null;
        try{
            // Use the same opaque background for both images: translucent paths in the palm
            // must blend with the terminal, not with the transparent black of an isolated sprite.
            svg.root.hidden=true;
            try{reference=screen(stage);}finally{svg.root.hidden=false;}
            require(reference.getPixel(reference.getWidth()-9,80)==Refs.color(stage.term,"bg"),"Le fond du terminal doit être dessiné");
            int[] before=new int[49];reference.getPixels(before,0,7,x-3,y-3,7,7);
            svg.draw(new Canvas(reference),f.actorX,f.actorY,f.actorScale);
            int pixels=0;
            for(int dy=0;dy<7;dy++)for(int dx=0;dx<7;dx++){
                int expected=reference.getPixel(x-3+dx,y-3+dy),actual=composite.getPixel(x-3+dx,y-3+dy),bg=before[dy*7+dx];
                if(colorDistance(expected,bg)<24)continue;
                require(colorDistance(actual,expected)<=2,"Main différente du rendu au premier plan : "
                    +Integer.toHexString(actual)+" / "+Integer.toHexString(expected)+" (fond "+Integer.toHexString(bg)+")");
                pixels++;
            }
            require(pixels>=12,"Échantillon de la main insuffisant : "+pixels);return pixels;
        }finally{if(reference!=null)reference.recycle();composite.recycle();}
    }
    private static int colorDistance(int a,int b){
        return Math.max(Math.abs(Color.red(a)-Color.red(b)),Math.max(Math.abs(Color.green(a)-Color.green(b)),Math.abs(Color.blue(a)-Color.blue(b))));
    }
}
