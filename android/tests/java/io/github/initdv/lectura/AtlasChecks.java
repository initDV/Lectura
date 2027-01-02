package io.github.initdv.lectura;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Picture;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import static io.github.initdv.lectura.DeviceChecks.require;

final class AtlasChecks {
    /** Diagnostic SANS/AVEC : nombre de paires (un enregistrement sans nouvelle marque, puis un avec), et délai depuis le début du test. */
    static final int DIAG_PAIRES=3;
    static final long DIAG_FIN_MS=780_000;
    private static long debutAtlas;
    static String run(DeviceChecks d,Context ctx,Refs refs,JSONObject fixture)throws Exception{
        debutAtlas=SystemClock.uptimeMillis();
        require(Settings.Global.getInt(ctx.getContentResolver(),Settings.Global.AIRPLANE_MODE_ON,0)==1,"Atlas testé en mode avion");
        String directory=directory(d,ctx,fixture.getInt("totalAttendu"));
        AtlasPlan.Catalogue catalogue=refs.atlas();
        long verificationStart=SystemClock.elapsedRealtime();
        int segments=parity(refs,catalogue,fixture,d::fixtureAsset);
        int aliases=parityAlias(catalogue,fixture,d::fixtureAsset);
        long calageMs=SystemClock.elapsedRealtime()-verificationStart;
        long drawingStart=SystemClock.elapsedRealtime();
        int animated=drawings(refs,catalogue,fixture,d::fixtureAsset,fixture.getInt("animationsMin"));
        long dessinMs=SystemClock.elapsedRealtime()-drawingStart;
        String video=stage(d,ctx);
        return catalogue.cards.size()+" planches embarquées rendues hors ligne ("+animated+" animations contrôlées) ; calage Web vérifié ("+aliases+" alias Atelier et "+segments+" segments de textes indépendants), répertoire Atlas, menu, SRT/WAV, pause, sauts, cadre unique, parité PNG/vidéo et MP4 avec son décodé ; "+directory+" ; calage="+calageMs+" ms, dessins="+dessinMs+" ms ; "+video;
    }
    private static int parity(Refs refs,AtlasPlan.Catalogue catalogue,JSONObject fixture,AssetTemoin lire)throws Exception{
        int total=fixture.getInt("totalAttendu");
        require(catalogue.cards.size()==total,"Catalogue Atlas incomplet");
        RecognitionCursor recognition=new RecognitionCursor(fixture,lire);
        int[] count={0};boolean[] cited={false};
        refs.readAtlasDirectory(raw->{
            try{
                JSONArray x=recognition.next();require(x!=null&&count[0]<catalogue.cards.size(),"Répertoire Atlas plus long que ses témoins");
                String text=x.isNull(0)?null:x.getString(0),id=x.getString(1);
                JSONArray path=x.getJSONArray(2);JSONObject svgRef=x.optJSONObject(3);AtlasPacks.Entry entry=new AtlasPacks.Entry(raw);
                AtlasPlan.Card card=catalogue.cards.get(count[0]);
                require(entry.id.equals(id)&&card.id.equals(id),"Ordre ou identifiant du répertoire Atlas : "+id);
                require(entry.name.equals(card.name)&&entry.description.equals(card.description),"Fiche du répertoire Atlas : "+id);
                require(entry.classement.equals(List.of(path.getString(0),path.getString(1),path.getString(2))),"Classement de "+id);
                require(sameReference(entry.svgRef,svgRef)&&sameReference(card.svgRef,svgRef),"Référence de dessin "+id);
                if(id.equals("atelier-web-idl-window-match-media")){
                    require(entry.source.startsWith("MDN CC BY-SA")&&entry.sourceUrl.contains("/mdn/translated-content/blob/"),
                        "Crédit et page de source de la fiche MDN");
                    cited[0]=true;
                }
                if(text==null)require(svgRef!=null,"Déclencheur manquant pour "+id);
                else{
                    AtlasPlan plan=compile(catalogue,text);
                    require(plan.windows.size()==1,"Reconnaissance de "+id+" : "+text);
                    AtlasPlan.Window window=plan.windows.get(0);
                    require(plan.at(window.from)==window&&window.card.id.equals(id)&&plan.at(window.from-.01)==null,"Début du sujet "+id);
                    require(plan.at(-1)==null&&plan.at(7000)==null,"Bornes de "+id);
                }
                count[0]++;
            }catch(Exception e){throw new IllegalStateException(e);}
        });
        require(count[0]==total&&recognition.next()==null,"Répertoire Atlas ou témoins incomplets");
        require(cited[0],"Crédit et page de source de la fiche MDN");
        compareCases(catalogue,fixture.getJSONArray("cases"));
        int lectures=compareCases(catalogue,fixture.getJSONArray("lectures"))+compareCases(catalogue,fixture.getJSONArray("recits"));
        JSONArray atelier=fixture.getJSONArray("atelier");
        return lectures+compareCases(catalogue,atelier);
    }
    @FunctionalInterface interface AssetTemoin { JSONObject lire(String nom)throws Exception; }
    private static final class RecognitionCursor{
        private final int lots,total;private final AssetTemoin lire;
        private int numero,position,consommes;private JSONArray fiches;
        RecognitionCursor(JSONObject fixture,AssetTemoin lire)throws Exception{
            this.lire=lire;lots=fixture.getInt("nombreLotsFiches");total=fixture.getInt("totalAttendu");
            require(lots>0&&lots<=total,"Manifeste de reconnaissance Atlas");
        }
        JSONArray next()throws Exception{
            if(fiches==null||position>=fiches.length()){
                fiches=null;position=0;
                if(numero>=lots){require(consommes==total,"Recette de reconnaissance Atlas incomplète");return null;}
                JSONArray next=lire.lire("atlas-reconnaissance-"+(++numero)+".json").optJSONArray("fiches");
                require(next!=null&&next.length()>0&&next.length()<=total-consommes,"Taille du lot de reconnaissance Atlas");
                fiches=next;consommes+=next.length();
            }
            return fiches.getJSONArray(position++);
        }
    }
    private static boolean sameReference(JSONObject a,JSONObject b){
        return a==null?b==null:b!=null&&a.optInt("catalogue")==b.optInt("catalogue")&&a.optString("id").equals(b.optString("id"));
    }
    static int parityAlias(AtlasPlan.Catalogue catalogue,JSONObject fixture,AssetTemoin lire)throws Exception{
        int controles=0, nombre=fixture.getInt("nombreLotsAlias"), attendu=fixture.getInt("nombreAlias");
        require(nombre>0&&nombre<=attendu,"Manifeste des alias Atelier");
        for(int i=1;i<=nombre;i++){
            JSONArray cas=lire.lire("atlas-verification-"+i+".json").getJSONArray("cas");
            require(cas.length()>0,"Lot d’alias Atelier vide");
            int segments=compareCases(catalogue,cas);
            require(segments==cas.length(),"Un segment par témoin d’alias Atelier");
            controles+=segments;
        }
        require(controles==attendu,"Recette des alias Atelier incomplète : "+controles+" / "+attendu);
        return controles;
    }
    private static int compareCases(AtlasPlan.Catalogue catalogue,JSONArray cases)throws Exception{
        int checked=0;
        for(int i=0;i<cases.length();i++){
            JSONObject c=cases.getJSONObject(i);JSONArray raw=c.getJSONArray("segments"),expected=c.getJSONArray("windows");
            String label=c.optString("id", "cas "+(i+1));
            checked+=raw.length();
            List<Script.Segment> segments=new ArrayList<>();
            for(int j=0;j<raw.length();j++){
                JSONObject seg=raw.getJSONObject(j);String text=seg.getString("texte");
                Script.Segment s=new Script.Segment(text,0,text.length(),Script.type(text));
                s.from=seg.getLong("debutMs");s.to=seg.getLong("finMs");s.speechEnd=seg.optLong("speechEndMs",-1);segments.add(s);
            }
            List<AtlasPlan.Window> actual=catalogue.compile(segments).windows;
            require(expected.length()==actual.size(),"Parité du calage : "+label+" ("+actual.size()+" fenêtres au lieu de "+expected.length()+")");
            for(int j=0;j<actual.size();j++){
                JSONObject want=expected.getJSONObject(j);AtlasPlan.Window got=actual.get(j);
                require(want.getString("id").equals(got.card.id)&&got.from==want.getDouble("debut")&&got.to==want.getDouble("fin"),"Fenêtre Atlas : "+label+" à "+got.from+" ms ("+got.card.id+")");
                JSONObject network=want.optJSONObject("reseau");
                if(network!=null){
                    span(got.network.router,network.getJSONArray("routeur"));span(got.network.links,network.getJSONArray("liens"));
                    JSONArray signals=network.getJSONArray("signaux");require(signals.length()==got.network.signals.size(),"Échange réseau");
                    for(int k=0;k<signals.length();k++){JSONObject s=signals.getJSONObject(k);AtlasPlan.Span g=got.network.signals.get(k);
                        near(s.getDouble("debut"),g.from);near(s.getDouble("fin"),g.to);}
                }else{
                    JSONArray marks=want.optJSONArray("gestes");require(marks==null?got.marks.isEmpty():got.marks.size()==marks.length(),"Nombre de gestes dans "+raw);
                    for(int k=0;marks!=null&&k<marks.length();k++){
                        JSONArray m=marks.getJSONArray(k);AtlasPlan.Mark g=got.marks.get(k);
                        require(m.getInt(0)==g.step.index&&m.getBoolean(3)==g.overview,"Geste dans "+raw);
                        near(m.getDouble(1),g.from);near(m.getDouble(2),g.to);
                        if(g.overview)require(got.active((g.from+g.to)/2,true)==null,"Survol en mouvements réduits");
                    }
                }
            }
        }
        return checked;
    }
    private static void span(AtlasPlan.Span actual,JSONArray expected)throws Exception{near(expected.getDouble(0),actual.from);near(expected.getDouble(1),actual.to);}
    private static void near(double expected,double actual){require(Math.abs(expected-actual)<.00001,"Temps Atlas : "+actual+" au lieu de "+expected);}
    private static AtlasPlan compile(AtlasPlan.Catalogue catalogue,String text){
        Script.Segment s=new Script.Segment(text,0,text.length(),Script.SPOKEN);s.to=7000;
        return catalogue.compile(List.of(s));
    }
    private static int drawings(Refs refs,AtlasPlan.Catalogue catalogue,JSONObject fixture,AssetTemoin lire,int animationMinimum)throws Exception{
        RecognitionCursor recognition=new RecognitionCursor(fixture,lire);
        AtlasProjection projection=new AtlasProjection(refs);Bitmap b=Bitmap.createBitmap(295,272,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        Set<Long> distinct=new HashSet<>();int[] pixels=new int[b.getWidth()*b.getHeight()];
        int animated=0;
        b.eraseColor(AtlasProjection.BACKGROUND);long blank=checksum(b,pixels,0,b.getHeight());
        try{
            for(int i=0;i<catalogue.cards.size();i++){
                JSONArray row=recognition.next();require(row!=null,"Témoin de dessin Atlas manquant à "+i);
                AtlasPlan.Card card=catalogue.cards.get(i);String id=row.getString(1);JSONObject svgRef=row.optJSONObject(3);
                require(card.id.equals(id)&&sameReference(card.svgRef,svgRef),"Ordre des dessins Atlas : "+id);
                if(svgRef!=null&&i%40!=0)continue; // 25 dessins répartis dans chaque catalogue composite.
                try(InputStream in=refs.openAtlasSvg(id,svgRef)){
                    Svg drawing=new Svg(in,true);require(drawing.box[2]==420&&drawing.box[3]==248,"Format de "+id);
                    b.eraseColor(AtlasProjection.BACKGROUND);
                    drawing.fit(c,0,0,b.getWidth(),b.getHeight(),false);
                    require(checksum(b,pixels,0,b.getHeight())!=blank,"Dessin vide pour "+id);
                }
                if(svgRef!=null)continue; // Les nouveaux dessins sont des fiches statiques, sans scénario de geste.
                // Chaque SVG historique est dessiné une fois. Les poses sont rejouées sur le pilote
                // et le lot Atelier, plus un échantillon réparti du Grand Atlas et les HOLO Android.
                if(i>=1200&&i%40!=0&&!id.startsWith("android-holo-")&&!id.startsWith("atelier-")&&!id.startsWith("recit-")&&!Set.of("geo-ville-1159151173","animal-mesures-balearica-pavonina",
                    "ciel-etoile-hip-32349","ciel-exoplanete-hd-219134-b","geo-region-afg-1741").contains(id))continue;
                animated++;
                AtlasPlan plan=compile(catalogue,row.getString(0));AtlasPlan.Window w=plan.windows.get(0);
                double start=w.marks.isEmpty()?150:(w.marks.get(0).from+w.marks.get(0).to)/2;
                double rest=referenceFrame(w);
                long a=frame(projection,plan,b,c,pixels,start,false),z=frame(projection,plan,b,c,pixels,rest,false);
                require(a!=z,"Pose statique : "+id+" à "+start+" et "+rest+" ms");
                require(a==frame(projection,plan,b,c,pixels,start,false),"Pose non déterministe : "+id+" à "+start+" ms");
                if(i<1200||id.startsWith("android-holo-"))require(distinct.add(frame(projection,plan,b,c,pixels,2800,true)),"Dessin pilote en double : "+id);
                projection.update(plan,7000,true);require(!projection.draw(c,0,0,b.getWidth(),b.getHeight()),"Cadre encore projeté : "+id);
            }
            require(recognition.next()==null,"Témoin de dessin Atlas en trop");
        }finally{b.recycle();}
        require(animated>=animationMinimum,"Échantillon d’animations Atlas incomplet");return animated;
    }
    static double referenceFrame(AtlasPlan.Window window){
        // 6500 ms can still show the same gesture as its midpoint (e.g. DHCP).
        // Compare at full opacity and outside every gesture if such an instant exists.
        double duration=window.to-window.from, fullFrom=window.from+Math.min(560,duration*.22), fullTo=window.to-Math.min(320,duration*.16);
        double time=Math.max(fullFrom,fullTo-180);
        if(window.active(time,false)==null)return time;
        time=fullFrom;
        for(AtlasPlan.Mark m:window.marks){
            if(time<m.from)break;
            time=Math.max(time,m.to);
        }
        return time<fullTo?time:window.from+.12*Math.min(560,duration*.22);
    }
    private static long frame(AtlasProjection projection,AtlasPlan plan,Bitmap b,Canvas c,int[] pixels,double ms,boolean reduced){
        b.eraseColor(AtlasProjection.BACKGROUND);projection.update(plan,ms,reduced);
        require(projection.draw(c,0,0,b.getWidth(),b.getHeight()),"Projection absente à "+ms);
        return checksum(b,pixels,17,197); // Excludes the name below the artwork.
    }
    private static long checksum(Bitmap b,int[] pixels,int top,int rows){
        b.getPixels(pixels,0,b.getWidth(),0,top,b.getWidth(),rows);
        long hash=0xcbf29ce484222325L;for(int i=0;i<b.getWidth()*rows;i++)hash=(hash^pixels[i])*0x100000001b3L;
        return hash;
    }
    private static double directoryFrame(DeviceChecks d,MainActivity a,int total)throws Exception{
        CountDownLatch ready=new CountDownLatch(1);double[] elapsed={0};
        d.main(()->{
            a.appMenu();
            View button=DeviceChecks.named(a.modal,a.t("atlas.catalogue"));
            require(button!=null&&button.isEnabled(),"Bouton d’ouverture du catalogue");
            long start=SystemClock.elapsedRealtimeNanos();
            require(button.performClick(),"Ouverture du catalogue");
            String label=a.t("atlas.resultats","debut",1,"fin",12,"total",total);
            a.root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
                @Override public boolean onPreDraw(){
                    View status=DeviceChecks.named(a.content,label);
                    if(status!=null&&status.getWidth()>0&&status.getHeight()>0){
                        a.root.getViewTreeObserver().removeOnPreDrawListener(this);
                        elapsed[0]=(SystemClock.elapsedRealtimeNanos()-start)/1_000_000.0;
                        ready.countDown();
                    }
                    return true;
                }
            });
        });
        require(ready.await(8,TimeUnit.SECONDS),"Première page du catalogue non mise en page");
        return elapsed[0];
    }
    private static String directory(DeviceChecks d,Context ctx,int total)throws Exception{
        MainActivity a=d.open(ctx);String[] original={null};
        try{
            d.main(()->{a.dismiss();original[0]=a.project.json().toString();a.go("scene");});
            d.waitFor("Fenêtre du catalogue prête",()->a.isForeground&&a.hasWindowFocus()&&a.content.getWidth()>0,10000);
            double cold=directoryFrame(d,a,total);
            d.main(()->a.go("scene"));
            double warm=directoryFrame(d,a,total);
            d.click(a,a.t("atlas.tous"));d.click(a,"Animalier");
            d.main(()->require(DeviceChecks.named(a.content,a.t("atlas.resultats","debut",1,"fin",12,"total",1000))!=null,"1 000 fiches animalières"));
            d.click(a,a.t("atlas.sousTous"));d.click(a,"Reptiles");
            d.main(()->{
                View label=DeviceChecks.named(a.content,a.t("atlas.recherche"));require(label!=null,"Recherche Atlas");
                EditText search=a.content.findViewById(label.getLabelFor());require(search!=null,"Champ de recherche Atlas");search.setText("python regius");
            });
            d.click(a,"Python royal");
            d.main(()->{
                require(DeviceChecks.named(a.modal,"Animalier › Reptiles › Serpents")!=null&&DeviceChecks.named(a.modal,"Python regius")!=null,"Détail du Python royal");
                require(DeviceChecks.named(a.modal,"À observer : Python royal.")!=null,"Phrase d’essai animale");
                require(a.project.json().toString().equals(original[0]),"Le répertoire ne modifie pas le projet");
            });
            return String.format(Locale.ROOT,"répertoire (clic → pré-dessin) %.1f ms à froid / %.1f ms avec index en mémoire",cold,warm);
        }finally{d.main(a::finish);}
    }
    private static String stage(DeviceChecks d,Context ctx)throws Exception{
        MainActivity a=d.open(ctx);Stage[] original={null};File[] source={null};String[] format={null};String[] phrase={null,null};String[] ficheId={null};
        try{
            d.main(()->{
                a.dismiss();format[0]=a.db.settings.optString("formatVideo","9:16");a.db.set("modeAtlas",false);a.db.set(SceneLayout.ATLAS_PREFERENCE,new JSONObject());
                Project p=new Project(a.db.settings);p.character="aicha";p.fileAudio=true;p.fileName="atlas.wav";p.duration=12000;p.speed=1;
                p.title="verification-atlas-"+System.nanoTime();
                Script.importSubtitles("1\n00:00:01,000 --> 00:00:03,200\nDans un prisme optique, le rayon de lumière blanche arrive.\n\n"
                    +"2\n00:00:03,200 --> 00:00:05,600\nLes couleurs se séparent du rouge au violet.\n\n"
                    +"3\n00:00:06,200 --> 00:00:08,500\nLa lecture reprend et le texte continue dans le même cadre.\n\n"
                    +"4\n00:00:08,600 --> 00:00:11,800\nLa commande grep garde les deux lignes de thé.\n",p);
                source[0]=a.db.audio(p);wave(source[0]);a.open(p);original[0]=a.stage;
                // Choix réel : seule la première phrase est activée, avec la première fiche du paquet embarqué.
                // Aucune autre phrase n’a de choix : elles ne doivent produire aucun hologramme.
                ProcesseurPaquet paquet=ProcesseurPanel.paquetPret(a);
                require(paquet!=null&&!paquet.fiches().isEmpty(),"Paquet d’hologrammes absent du test");
                ficheId[0]=paquet.fiches().get(0).id;
                List<int[]> phrases=ApprentissageChoix.phrases(a.project.text);
                phrase[0]=a.project.text.substring(phrases.get(0)[0],phrases.get(0)[1]);
                require(phrase[0].startsWith("Dans un prisme"),"Première phrase de l’essai inattendue : "+phrase[0]);
                ChoixHolo.enregistrer(a,phrase[0],ficheId[0],false,CarnetHolo.SOURCE_CHOIX);
                // Deuxième hologramme dans la phrase suivante : fenêtres rapprochées (écart < 1,5 s), fiche différente.
                require(phrases.size()>1&&paquet.fiches().size()>1,"Deuxième phrase ou fiche absente du test");
                phrase[1]=a.project.text.substring(phrases.get(1)[0],phrases.get(1)[1]);
                require(phrase[1].startsWith("Les couleurs"),"Deuxième phrase de l’essai inattendue : "+phrase[1]);
                ChoixHolo.enregistrer(a,phrase[1],paquet.fiches().get(1).id,false,CarnetHolo.SOURCE_CHOIX);
            });
            d.click(a,a.t("scene.menu"));d.click(a,a.t("scene.atlas"));
            d.main(()->{require(a.stage==original[0]&&a.db.settings.optBoolean("modeAtlas"),"Atlas a changé de scène");a.launch(false);});
            d.waitFor("Lecture locale Atlas non préparée",()->a.reading!=null&&a.reading.playing&&a.reading.atlas!=null,9000);
            SceneLayout[] bounds={null};
            d.main(()->{
                Reading r=a.reading;r.pause();a.playState();r.seek(2300);a.stage.updatePose(100);
                // La colonne de côté n’existe qu’en 16:9 ; le mode Atlas en 9:16 a ses propres vérifications.
                a.db.set("formatVideo","16:9");a.stage.formatChanged();
                bounds[0]=a.stage.screenLayout();require(bounds[0].width>0&&bounds[0].atlas,"Cadre Atlas absent");
                require(bounds[0].termWidth/bounds[0].width>.65,"Terminal dans le cadre de droite");
                require(ficheId[0].equals(a.stage.holoId()),"Phrase activée : son hologramme doit être affiché à 2,3 s (affiché : "+a.stage.holoId()+")");
                require(a.stage.atlasCard()==null,"Sans choix, aucune planche embarquée ne s’affiche dans le cadre Atlas");
                compareOutputs(a.stage);
                r.seek(10_100);a.stage.updatePose(100);
                require(a.stage.holoId()==null&&a.stage.atlasCard()==null,"Phrase non activée : aucun hologramme à 10,1 s (affiché : "+a.stage.holoId()+")");
                compareOutputs(a.stage);
                r.seek(2300);a.stage.updatePose(100);
            });
            d.click(a,a.t("scene.reglages"));
            d.waitFor("Côté Atlas disponible",()->FramingChecks.onScreen(FramingChecks.side(a,true)),5000);
            int size=400; // Exercise the larger silhouette in the decoded video, too.
            d.main(()->{
                SceneLayout base=bounds[0];
                FramingChecks.set(a,SceneLayout.Control.WIDTH,60);
                SceneLayout narrower=a.stage.screenLayout();
                near(narrower.termWidth,base.width*.60f);near(narrower.termHeight,base.termHeight);
                require(narrower.actorScale>base.actorScale,"Élargir la colonne réservée au personnage");
                FramingChecks.set(a,SceneLayout.Control.HEIGHT,82);
                SceneLayout shorter=a.stage.screenLayout();
                near(shorter.termWidth,narrower.termWidth);near(shorter.termHeight,base.height*.82f);
                near(shorter.actorScale,narrower.actorScale);
                FramingChecks.set(a,SceneLayout.Control.SIZE,size);
                SceneLayout adjusted=a.stage.screenLayout();
                near(adjusted.actorScale,shorter.actorScale*size/SceneLayout.Control.SIZE.atlas);near(shorter.termWidth,adjusted.termWidth);
                near(shorter.bodyBottom(),adjusted.bodyBottom());
                FramingChecks.chooseSide(a,true);
                bounds[0]=a.stage.screenLayout();
                require(bounds[0].actorOnRight&&bounds[0].termX==0,"HOLO à gauche pendant la vidéo");
            });
            d.click(a,a.t("commun.fermer"));
            d.main(()->{
                JSONObject saved=new Library(a.refs).settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
                require(saved!=null&&saved.optInt("largeur")==60&&saved.optInt("hauteur")==82&&saved.optInt("echelle")==size&&saved.optString(SceneLayout.ACTOR_SIDE).equals("droite"),"Cadrage Atlas local et persistant");
                compareOutputs(a.stage);
            });
            d.click(a,a.t("android.atlas.avance"));
            d.waitFor("Le texte doit reprendre après le saut",()->a.stage.atlasCard()==null&&a.reading.terminal.shown>a.project.text.indexOf("La lecture reprend"),3000);
            d.main(()->{
                SceneLayout frame=a.stage.screenLayout();near(bounds[0].termX,frame.termX);near(bounds[0].bodyTop(),frame.bodyTop());
                near(bounds[0].bodyRight(),frame.bodyRight());near(bounds[0].bodyBottom(),frame.bodyBottom());
                View text=DeviceChecks.named(a.stage,a.t("scene.texte.label"));
                require(text!=null&&text.createAccessibilityNodeInfo().getText().toString().contains("La lecture"),"Texte accessible à la position courante");
            });
            d.click(a,a.t("android.atlas.recul"));
            d.waitFor("Le saut arrière ne retrouve pas l’hologramme activé",()->ficheId[0].equals(a.stage.holoId()),3000);
            String video=controle(d,a,ctx,bounds[0],ficheId[0]);
            d.main(()->{a.reading.seek(2300);a.stage.updatePose(100);});
            d.click(a,a.t("scene.menu"));d.click(a,a.t("scene.atlas"));
            d.main(()->require(a.stage==original[0]&&!a.stage.atlasMode&&!a.reading.playing&&a.reading.time()<3000,"La bascule ne doit pas relancer la lecture (scène identique "+(a.stage==original[0])+", Atlas "+a.stage.atlasMode+" ; "+a.reading.diagnostic()+")"));
            return video;
        }finally{d.main(()->{if(phrase[0]!=null)ChoixHolo.enregistrer(a,phrase[0],null,false,CarnetHolo.SOURCE_CHOIX);if(phrase[1]!=null)ChoixHolo.enregistrer(a,phrase[1],null,false,CarnetHolo.SOURCE_CHOIX);a.db.set("modeAtlas",false);a.db.set(SceneLayout.ATLAS_PREFERENCE,new JSONObject());if(format[0]!=null)a.db.set("formatVideo",format[0]);a.finish();if(source[0]!=null)source[0].delete();});}
    }
    /**
     * Contrôle de la relance (diagnostic, aucun correctif). Deux enregistrements identiques, blocage simulé pendant chacun :
     * le premier garde le comportement actuel (aucune marque après la relance), le second pose une marque neuve dès que la
     * relance a eu lieu. Pour chacun : le bilan habituel (MP4, horloge) et les images acceptées par l’encodeur.
     * Hypothèses fixées avant la mesure :
     *  - marque : sans marque neuve, l’écart entre l’horloge source et l’horloge d’enregistrement change après la relance ;
     *    avec marque neuve, il reste constant ;
     *  - encodeur : une image acceptée portant l’hologramme et absente du MP4 à cet instant est abandonnée après l’offre
     *    (indépendamment de la marque).
     */
    private static String controle(DeviceChecks d,MainActivity a,Context ctx,SceneLayout bounds,String ficheId)throws Exception{
        List<String> bilans=new ArrayList<>(),resume=new ArrayList<>();String video=null;boolean tout=true;long paireMs=0;
        for(int paire=1;paire<=DIAG_PAIRES;paire++){
            long debutPaire=SystemClock.uptimeMillis();
            // Une paire n’est lancée que si elle tient dans le délai de la phase (sinon le test serait coupé en cours de route).
            if(paire>1&&debutPaire+paireMs*1.15>debutAtlas+DIAG_FIN_MS){
                bilans.add("essais répétés : délai de la phase atteint, paire "+paire+" non lancée ("+(paire-1)+" paire(s) sur "+DIAG_PAIRES+")");
                break;
            }
            for(boolean reancrage:new boolean[]{false,true}){
                String nom=(reancrage?"AVEC nouvelle marque":"SANS nouvelle marque")+" (paire "+paire+")";
                String etiquette="paire"+paire+(reancrage?"-AVEC":"-SANS");
                try{
                    String v=record(d,a,ctx,bounds,ficheId,reancrage,etiquette);
                    if(video==null)video=v;
                    bilans.add(nom+" : bilan conforme");
                    resume.add(etiquette+"=ok");
                }catch(AssertionError e){
                    tout=false;bilans.add(nom+" : "+e.getMessage());
                    resume.add(etiquette+"=KO");
                }
                bilans.add(nom+" | images acceptées : "+acceptees(d,a));
            }
            paireMs=SystemClock.uptimeMillis()-debutPaire;
        }
        // Résumé d’abord (lisible même si le message d’erreur est tronqué) ; le détail est aussi écrit sur l’appareil.
        String bilan=String.join(" ; ",resume)+" ## "+String.join(" ## ",bilans);
        Files.write(new File(DeviceChecks.proofDirectory(ctx),"atlas-diagnostic-paires.txt").toPath(),
            (String.join("\n",resume)+"\n"+String.join("\n",bilans)+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if(!tout)throw new AssertionError(bilan);
        return video;
    }
    /** Diagnostic : pour les hologrammes de l’export terminé, images acceptées par l’encodeur, horloge et dessin. */
    private static String acceptees(DeviceChecks d,MainActivity a)throws Exception{
        String[] out={"aucun export"};
        d.main(()->{
            MediaExport.Recording r=a.exports.lastExport();
            if(r==null||a.reading==null||a.reading.atlas==null)return;
            String[] images=r.accepted().trim().split(" ");
            StringBuilder b=new StringBuilder(images.length+" images");
            for(HoloPlan.Window w:a.reading.atlas.holo.windows()){
                long premier=-1;int avec=0,vides=0,sansDansFenetre=0;
                double premierDelta=Double.NaN,dernierDelta=Double.NaN;
                for(String image:images){
                    if(image.isEmpty())continue;
                    String[] p=image.split(":",3);
                    long ms=Long.parseLong(p[0]);double source=Double.parseDouble(p[1]);String holo=p[2];
                    boolean dansFenetre=source>=w.from&&source<=w.to;
                    if(holo.startsWith(w.id)){
                        avec++;if(holo.endsWith("(vide)"))vides++;
                        if(premier<0){premier=ms;premierDelta=source-ms;}
                        dernierDelta=source-ms;
                    }else if(dansFenetre)sansDansFenetre++;
                }
                b.append(String.format(Locale.ROOT," ; %s : première image acceptée avec hologramme à %d ms (écart source−enregistrement %.0f ms au début, %.0f ms à la fin) ; %d acceptées avec hologramme, %d vides ; %d acceptées dans la fenêtre sans hologramme",
                    w.id,premier,premierDelta,dernierDelta,avec,vides,sansDansFenetre));
            }
            out[0]=b.toString();
        });
        return out[0];
    }
    private static String record(DeviceChecks d,MainActivity a,Context ctx,SceneLayout bounds,String ficheId,boolean reancrage,String etiquette)throws Exception{
        String title=a.project.base(),format=a.db.settings.optString("formatVideo"),quality=a.db.settings.optString("qualiteVideo");
        try{
            SceneLayout[] frame={null};
            d.main(()->{a.db.set("formatVideo","9:16");a.db.set("qualiteVideo","720p");a.stage.formatChanged();frame[0]=a.stage.screenLayout();});
            d.click(a,a.t("scene.reglages"));d.click(a,a.t("scene.enregistrer"));
            d.waitFor("Vidéo Atlas non démarrée",()->a.exports.capturing()&&a.reading.playing,15000);
            // Essai du contournement : le MediaPlayer est figé pendant l’enregistrement ; le lecteur doit être recréé et la vidéo rester juste.
            Reading[] lecteurSimule={null};
            d.main(()->{lecteurSimule[0]=a.reading;lecteurSimule[0].simulerBlocage();});
            // Rien ne doit se préparer pendant l’enregistrement : voix, plan et images des hologrammes validés sont prêts.
            require(!a.preparingVideo&&!a.stage.atlasPreparing()&&a.reading.atlas!=null&&a.reading.atlas.holo!=null&&a.reading.atlas.holo.preload(),
                "Préparation encore en cours au démarrage de l’enregistrement");
            // Enregistrement : horloge et état du lecteur relevés à chaque passage, dans un journal complet (aucune assertion pendant le relevé).
            // Ordre des vérifications : d’abord les hologrammes du MP4, puis le recul d’horloge. Les deux résultats sont rapportés ;
            // le test échoue si l’un des deux échoue.
            double[] last={0};boolean[] ended={false};String[] diag={""};boolean[] reanc={false};
            double[] prev={-1};int[] recules={0};double[] pire={0};int[] baisses={0};double[] pireBaisse={0};
            String etat=etatExport(a);
            StringBuilder trace=new StringBuilder(),journal=new StringBuilder(),holos=new StringBuilder();
            List<String> echecs=new ArrayList<>();
            long[] sampled={0};long debut=SystemClock.uptimeMillis();
            String download=a.t("dl.bouton.telecharger");
            File dir=DeviceChecks.proofDirectory(ctx);
            int[] mesures={0,0,0,0};int peak=0;String sha="",attente=null;
            try{
                try{
                    d.waitFor("Dialogue d’export Atlas absent après la fin du WAV",()->{
                        Reading reading=a.reading;
                        long milli=SystemClock.uptimeMillis()-debut;
                        // Contrôle : une marque neuve après la relance (une seule fois), si la variante le demande.
                        if(reancrage&&!reanc[0]&&reading!=null&&!reading.relanceJournal().isEmpty()){reanc[0]=true;a.handler.post(()->a.exports.mark(true));}
                        if(reading!=null){
                            last[0]=reading.time();ended[0]=reading.ended;diag[0]=" ; lecture : "+reading.playing+", attente tampon : "+reading.buffering();
                            String marque="";
                            if(prev[0]>=0&&last[0]<prev[0]){
                                baisses[0]++;pireBaisse[0]=Math.max(pireBaisse[0],prev[0]-last[0]);marque=" baisse";
                                if(last[0]<prev[0]-60){recules[0]++;pire[0]=Math.max(pire[0],prev[0]-last[0]);marque=" RECUL";}
                            }
                            prev[0]=last[0];
                            String lecteur;
                            try{lecteur=reading.diagnostic();}catch(RuntimeException illisible){lecteur="illisible : "+illisible;}
                            journal.append(String.format(Locale.ROOT,"%7d ms | horloge %9.1f |%s | holo %s | %s%n",milli,last[0],marque,a.stage.holoId(),lecteur));
                        }
                        if(milli-sampled[0]>=500&&trace.length()<6000){
                            sampled[0]=milli;
                            trace.append(String.format(Locale.ROOT,"[%d ms : pos %.0f, lecture %s, holo %s] ",milli,last[0],reading!=null&&reading.playing,a.stage.holoId()));
                        }
                        return DeviceChecks.named(a.modal,download)!=null;
                    },30_000);
                }catch(AssertionError e){
                    attente=e.getMessage()+" ; dernière position : "+last[0]+" ms ; fin : "+ended[0]+diag[0]+" ; "+etat+" ; trace : "+trace+" ; blocage détecté par l’app : "+a.exports.stallReport()+" ; "+a.exports.frameReport();
                }
                if(attente==null){
                    d.click(a,download);
                    Movies library=new Movies(ctx);Movies.Entry movie=null;
                    for(int i=0;i<100&&movie==null;i++){
                        for(Movies.Entry item:library.list())if(item.title.equals(title)){movie=item;break;}
                        if(movie==null)Thread.sleep(100);
                    }
                    if(movie==null)echecs.add("Le MP4 Atlas n’a pas été enregistré");
                    else try{
                        try{
                            require(movie.format.equals("mp4"),"Export Atlas attendu en MP4");
                            MediaExport.verify(movie.file,new MediaExport.Format(MediaFormat.MIMETYPE_VIDEO_AVC,false),720,1280,true);
                            File proof=new File(dir,"lectura-atlas.mp4");
                            Files.copy(movie.file.toPath(),proof.toPath(),StandardCopyOption.REPLACE_EXISTING);
                            try(Pcm audio=Pcm.decode(movie.file,dir)){
                                short[] values=new short[4096];int n=audio.read(audio.rate*2,values,values.length);
                                for(int i=0;i<n;i++)peak=Math.max(peak,Math.abs((int)values[i]));
                            }
                            require(peak>500,"La piste du WAV est muette dans la vidéo Atlas : "+peak);
                            sha=VoicePacks.sha256(proof);
                        }catch(Exception|AssertionError e){echecs.add("Contrôle MP4 : "+e.getMessage());}
                        try(MediaMetadataRetriever decoder=new MediaMetadataRetriever()){
                            decoder.setDataSource(movie.file.getPath());
                            long duration=Long.parseLong(decoder.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
                            // Fin non coupée : le MP4 doit couvrir jusqu’à la fin du WAV Atlas (12 s), pas seulement la dernière image demandée.
                            require(duration>=11_800,"La vidéo est coupée avant la fin du WAV : "+duration+" ms (minimum 11 800 ms)");
                            // Couleurs du dessin de la fiche activée, mesurées sur le cadre entier du MP4.
                            int[] colors=palette(fiche(a,ficheId));
                            mesures[0]=palettePixels(decoder,2_300_000,colors,new File(dir,"atlas-mp4-hologramme-2-3s.png"));
                            mesures[1]=palettePixels(decoder,7_300_000,colors,new File(dir,"atlas-mp4-sans-holo-7-3s.png"));
                            mesures[2]=palettePixels(decoder,9_200_000,colors,new File(dir,"atlas-mp4-sans-holo-9-2s.png"));
                            mesures[3]=palettePixels(decoder,10_100_000,colors,new File(dir,"atlas-mp4-sans-holo-10-1s.png"));
                            // Chaque hologramme validé doit être présent au milieu de sa fenêtre. Autour de la fenêtre, un balayage
                            // (±500 ms, pas de 500 ms) distingue « décalé » (présent ailleurs) de « absent » (nulle part).
                            String autotest=debutAutotest();
                            if(autotest!=null)echecs.add(autotest);
                            HoloPlan.Window precedent=null;
                            for(HoloPlan.Window w:a.reading.atlas.holo.windows()){
                                int[] couleurs=palette(fiche(a,w.id));
                                double milieu=(w.from+w.to)/2;
                                int px=palettePixels(decoder,Math.round(milieu*1000),couleurs,new File(dir,"atlas-mp4-"+w.id+".png"));
                                boolean ailleurs=false;StringBuilder balayage=new StringBuilder();
                                for(long ms=Math.round(w.from)-500;ms<=Math.round(w.to)+500;ms+=500){
                                    int p=palettePixels(decoder,Math.max(0L,ms)*1000,couleurs,null);
                                    balayage.append(' ').append(ms).append(" ms : ").append(p).append(" px ;");
                                    if(p>=HOLO_MIN)ailleurs=true;
                                }
                                String etatHolo=px>=HOLO_MIN?"présent":ailleurs?"décalé":"absent";
                                holos.append(String.format(Locale.ROOT," %s %s au milieu (%.0f ms : %d px ; balayage :%s)",w.id,etatHolo,milieu,px,balayage));
                                if(px<HOLO_MIN)echecs.add("Hologramme validé "+etatHolo+" dans le MP4 : "+w.id+" à "+Math.round(milieu)+" ms ("+px+" px ; minimum "+HOLO_MIN+")");
                                // Début de fenêtre : première image du MP4 avec l’hologramme, comparée à « from » (même horloge que le son).
                                // Apparition = saut montant du compte de pixels, pas un seuil absolu : cpu-001 et cpu-002 partagent
                                // presque toutes leurs couleurs (run bf711c4 : 907 px de palette pour cpu-001 seul, à 2900-3050 ms).
                                List<Long> tms=new ArrayList<>();List<Integer> tpx=new ArrayList<>();
                                for(long ms=Math.max(0L,Math.round(w.from)-400);ms<=Math.round(w.from)+400;ms+=50){
                                    tms.add(ms);tpx.add(palettePixels(decoder,ms*1000,couleurs,null));
                                }
                                long premier=debut(tms,tpx,Math.round(w.from));
                                holos.append(String.format(Locale.ROOT," ; %s première image dans le MP4 : %s ms (fenêtre : %.0f ms)",w.id,premier<0?"aucune":String.valueOf(premier),w.from));
                                holos.append(" ; ").append(a.stage.holoLoadReport());
                                if(premier<0||Math.abs(premier-w.from)>HOLO_DEBUT_TOLERANCE_MS)echecs.add("Hologramme décalé par rapport au son : "+w.id+" apparaît à "+(premier<0?"jamais":premier+" ms")+", fenêtre à "+Math.round(w.from)+" ms (tolérance ±"+HOLO_DEBUT_TOLERANCE_MS+" ms)");
                                // Export : premier tirage de l’hologramme à l’heure de sa fenêtre, aucune image vide pendant la fenêtre.
                                double[] audit=a.stage.holoAudit(w.id);
                                if(audit==null)echecs.add("Hologramme validé jamais dessiné à l’export : "+w.id);
                                else{
                                    holos.append(String.format(Locale.ROOT," ; %s export : premier tirage %.0f ms, %.0f tirages, %.0f vides",w.id,audit[0],audit[1],audit[2]));
                                    if(Math.abs(audit[0]-w.from)>HOLO_DEBUT_TOLERANCE_MS)echecs.add("Export : premier tirage décalé : "+w.id+" à "+Math.round(audit[0])+" ms, fenêtre à "+Math.round(w.from)+" ms");
                                    if(audit[2]>0)echecs.add("Export : images vides pendant "+w.id+" ("+(int)audit[2]+")");
                                }
                                // Preuve visuelle : début de la fenêtre (avant, au départ, puis 150, 400 et 800 ms après).
                                bandeau(decoder,new long[]{Math.round(w.from)-200,Math.round(w.from),Math.round(w.from)+150,Math.round(w.from)+400,Math.round(w.from)+800},
                                    new File(dir,"atlas-mp4-"+w.id+"-debut.png"));
                                fenetreFine(decoder,w,couleurs,milieu,dir,holos);
                                // Ancien dessin : l’hologramme précédent ne doit pas rester visible au milieu de cette fenêtre.
                                if(precedent!=null){
                                    int ancien=palettePixels(decoder,Math.round(milieu*1000),palette(fiche(a,precedent.id)),null);
                                    holos.append(String.format(Locale.ROOT," ; %s : %s encore visible au milieu : %d px",w.id,precedent.id,ancien));
                                    if(ancien>=HOLO_MIN&&px<HOLO_MIN)echecs.add("Ancien dessin à la place de "+w.id+" : "+precedent.id+" ("+ancien+" px)");
                                }
                                precedent=w;
                            }
                            // Instants signalés : images du MP4 à 2800, 3000, 3200 et 3400 ms, et instant de la première image vide de l’export.
                            // Pour chaque instant : pixels de la palette de chaque hologramme dans le MP4 et trace des dessins de l’export.
                            try{
                                List<HoloPlan.Window> toutes=a.reading.atlas.holo.windows();
                                List<Long> instants=new ArrayList<>(java.util.Arrays.asList(2800L,3000L,3200L,3400L));
                                for(HoloPlan.Window w:toutes){
                                    double[] au=a.stage.holoAudit(w.id);
                                    if(au!=null&&au[2]>0&&au[3]>=0)instants.add(Math.round(au[3]));
                                }
                                for(HoloPlan.Window w:toutes)holos.append(String.format(Locale.ROOT," ; export, dessins de %s (instant:oui|vide) :%s",w.id,a.stage.holoAuditTrace(w.id)));
                                for(long ms:instants){
                                    Bitmap cadre=cadreMp4(decoder,ms*1000);
                                    try(FileOutputStream sortie=new FileOutputStream(new File(dir,"atlas-mp4-instant-"+ms+"-ms.png"))){
                                        require(cadre.compress(Bitmap.CompressFormat.PNG,100,sortie),"Capture à "+ms+" ms");
                                    }finally{cadre.recycle();}
                                    StringBuilder compte=new StringBuilder();
                                    for(HoloPlan.Window w:toutes)compte.append(w.id).append(' ').append(palettePixels(decoder,ms*1000,palette(fiche(a,w.id)),null)).append(" px ; ");
                                    holos.append(String.format(Locale.ROOT," ; MP4 à %d ms : %s",ms,compte));
                                }
                            }catch(Exception|AssertionError e){holos.append(" ; instants non évalués : ").append(e.getMessage());}
                            // Fenêtres rapprochées : chaque paire de fenêtres à moins de 1,5 s est listée (et vérifiée ci-dessus).
                            List<HoloPlan.Window> fenetres=a.reading.atlas.holo.windows();int paires=0;
                            for(int k=1;k<fenetres.size();k++){
                                double ecart=fenetres.get(k).from-fenetres.get(k-1).to;
                                if(ecart<1500){paires++;holos.append(String.format(Locale.ROOT," ; paire rapprochée %s / %s : écart %.0f ms",fenetres.get(k-1).id,fenetres.get(k).id,ecart));}
                            }
                            if(paires==0)holos.append(" ; aucune paire de fenêtres à moins de 1,5 s dans cet export");
                            if(mesures[0]<HOLO_MIN)echecs.add("Phrase activée : hologramme absent du MP4 à 2,3 s ("+mesures[0]+" px ; minimum "+HOLO_MIN+")");
                            int base=Math.max(mesures[1],Math.max(mesures[2],mesures[3]));
                            if(base>HOLO_MAX_SANS)echecs.add("Sans choix activé, un hologramme apparaît dans le MP4 ("+mesures[1]+" / "+mesures[2]+" / "+mesures[3]+" px ; maximum "+HOLO_MAX_SANS+")");
                        }catch(Exception|AssertionError e){echecs.add("Hologrammes du MP4 non évalués : "+e.getMessage());}
                    }finally{library.delete(movie);}
                }
            }finally{
                // Journal complet, écrit même en cas d’échec : en-tête « BILAN » puis une ligne par passage de l’horloge.
            holos.append(" ; contournement : ").append(lecteurSimule[0]==null?"aucun lecteur":lecteurSimule[0].relanceJournal().trim().replace("\n"," ; "));
                byte[] journalOctets=(bilanAtlas(recules[0],pire[0],baisses[0],pireBaisse[0],holos.toString(),mesures,attente!=null,echecs.size())+"\n"+journal)
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8);
                // Un journal par enregistrement (SANS/AVEC de chaque paire) ; « atlas-journal.txt » reste le dernier enregistrement.
                Files.write(new File(dir,"atlas-journal-"+etiquette+".txt").toPath(),journalOctets);
                Files.write(new File(dir,"atlas-journal.txt").toPath(),journalOctets);
            }
            if(attente!=null)echecs.add(0,attente);
            // Le recul de l’horloge du lecteur est journalisé (bilan, journal) mais ne fait échouer l’export que s’il a
            // atteint la vidéo : c’est alors le contrôle MP4 ci-dessus qui échoue.
            if(lecteurSimule[0]!=null&&!lecteurSimule[0].relanceJournal().contains("relance du lecteur :"))echecs.add("Blocage simulé sans relance du lecteur");
            if(attente==null&&!(ended[0]&&last[0]>=11_800))echecs.add("La lecture n’a pas atteint la fin du WAV Atlas : "+last[0]+" ; "+a.exports.frameReport());
            if(!echecs.isEmpty())throw new AssertionError(String.join(" ; ",echecs)+" ; "+bilanAtlas(recules[0],pire[0],baisses[0],pireBaisse[0],holos.toString(),mesures,attente!=null,echecs.size()));
            return "Aïcha à 400 % ; hologramme activé dans le MP4 : "+mesures[0]+" px à 2,3 s ; sans hologramme : "+mesures[1]+" / "+mesures[2]+" / "+mesures[3]+" px à 7,3 / 9,2 / 10,1 s ; hologrammes validés :"+holos+" ; horloge du lecteur : "+recules[0]+" recul(s) journalisé(s), pire "+String.format(Locale.ROOT,"%.1f",pire[0])+" ms, sans effet sur la vidéo ; crête PCM "+peak+" ; SHA-256 MP4 : "+sha;
        }finally{d.main(()->{a.dismiss();a.db.set("formatVideo",format);a.db.set("qualiteVideo",quality);});}
    }
    /** Ligne d’en-tête du journal Atlas : recul, hologrammes présents, décalés ou absents, et phrase activée. */
    private static String bilanAtlas(int recules,double pire,int baisses,double pireBaisse,String holos,int[] mesures,boolean sansDialogue,int erreurs){
        String fenetres=holos.isEmpty()?"non évalués":holos.trim();
        String phrase=sansDialogue?"MP4 non vérifié (dialogue absent)":"phrase 2,3 s : "+mesures[0]+" px ; sans choix : "+mesures[1]+" / "+mesures[2]+" / "+mesures[3]+" px";
        return String.format(Locale.ROOT,"BILAN horloge : %d recul(s) de plus de 60 ms (pire %.1f ms) ; %d baisse(s) (pire %.1f ms) ; hologrammes : %s ; %s ; erreurs : %d",
            recules,pire,baisses,pireBaisse,fenetres,phrase,erreurs);
    }
    /**
     * Mesure CI 51929878216 (émulateur API 31) : 120 px à 2,3 s (phrase activée), 0 px à 4,5 / 7,3 / 10,1 s.
     * Présence : au moins HOLO_MIN px à 2,3 s. Absence : au plus HOLO_MAX_SANS px dans les trois autres images.
     */
    static final int HOLO_MIN=60,HOLO_MAX_SANS=20;
    /** Écart toléré entre le début d’une fenêtre d’hologramme et sa première image dans le MP4 (balayage à 100 ms). */
    static final long HOLO_DEBUT_TOLERANCE_MS=200;

    /** Premier saut montant d’au moins HOLO_MIN px entre deux échantillons, à ±400 ms de {@code from} ; -1 si aucun. */
    static long debut(List<Long> ms,List<Integer> px,long from){
        for(int i=1;i<ms.size();i++){
            long t=ms.get(i);
            if(t<from-400||t>from+400)continue;
            if(px.get(i)-px.get(i-1)>=HOLO_MIN)return t;
        }
        return -1;
    }

    private static boolean conforme(long t,long from){
        return t>=0&&Math.abs(t-from)<=HOLO_DEBUT_TOLERANCE_MS;
    }

    /**
     * Autotest du détecteur, exécuté avant la mesure. Trace réelle du run bf711c4 (journal atlas-echec, cpu-002, pas de 50 ms,
     * fenêtre à 3200 ms) : doit être conforme. La même trace décalée de 250 ms doit échouer (hors tolérance de ±200 ms), décalée
     * de 150 ms doit réussir, et une courbe plate doit échouer. Renvoie null si tout est conforme, sinon le motif.
     */
    static String debutAutotest(){
        long[] t={2900,2950,3000,3050,3100,3150,3200,3250,3300,3350,3400,3450,3500};
        int[] reel={907,907,907,907,45,45,829,829,829,828,828,828,847};
        long from=3200;
        List<Long> ms=new ArrayList<>();for(long x:t)ms.add(x);
        List<Integer> px=new ArrayList<>();for(int x:reel)px.add(x);
        long vrai=debut(ms,px,from);
        if(!conforme(vrai,from))return "autotest : la trace réelle doit être conforme à 3200 ms, obtenu "+vrai;
        // Même trace décalée de k échantillons (50 ms) vers le début : l’apparition arrive k × 50 ms trop tôt.
        for(int[] cas:new int[][]{{5,0},{3,1}}){
            int k=cas[0];
            List<Long> dm=new ArrayList<>();List<Integer> dp=new ArrayList<>();
            for(int i=0;i+k<reel.length;i++){dm.add(t[i]);dp.add(reel[i+k]);}
            long d=debut(dm,dp,from);
            boolean attendu=cas[1]==1;
            if(conforme(d,from)!=attendu)return "autotest : décalage de "+(k*50)+" ms, tolérance ±"+HOLO_DEBUT_TOLERANCE_MS+" ms : attendu "+(attendu?"conforme":"échec")+", obtenu "+d;
        }
        List<Long> pm=new ArrayList<>();List<Integer> pp=new ArrayList<>();
        for(long x:t){pm.add(x);pp.add(907);}
        if(conforme(debut(pm,pp,from),from))return "autotest : sans apparition, le contrôle doit échouer";
        return null;
    }
    /** Diagnostic : phrases activées dans le carnet au moment de l’export (identifiant, bornes du texte). */
    private static String etatExport(MainActivity a){
        try{
            ProcesseurPaquet paquet=ProcesseurPanel.paquetPret(a);
            List<HoloPreplanner.Placement> ps=ChoixPhrases.placements(a,paquet,a.project.text);
            StringBuilder b=new StringBuilder("phrases activées à l’export : "+ps.size());
            for(HoloPreplanner.Placement p:ps)b.append(" [").append(p.id).append(" ").append(p.from).append("-").append(p.to).append("]");
            return b.toString();
        }catch(RuntimeException e){return "phrases activées illisibles : "+e;}
    }
    private static ProcesseurPaquet.Fiche fiche(MainActivity a,String id){
        ProcesseurPaquet paquet=ProcesseurPanel.paquetPret(a);
        require(paquet!=null,"Paquet d’hologrammes absent du test");
        for(ProcesseurPaquet.Fiche f:paquet.fiches())if(f.id.equals(id))return f;
        throw new AssertionError("Fiche absente du paquet : "+id);
    }
    /** Couleurs saturées les plus fréquentes du dessin de la fiche (blanc, gris et noir exclus). */
    private static int[] palette(ProcesseurPaquet.Fiche f){
        require(f.svgBytes!=null&&f.svgBytes.length>0,"Dessin de la fiche absent : "+f.id);
        java.util.Map<Integer,Integer> n=new java.util.HashMap<>();
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("#([0-9a-fA-F]{6})").matcher(new String(f.svgBytes,java.nio.charset.StandardCharsets.UTF_8));
        while(m.find()){
            int c=Integer.parseInt(m.group(1),16),r=c>>16&255,g=c>>8&255,b=c&255;
            if(Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<60)continue;
            n.merge(c,1,Integer::sum);
        }
        List<java.util.Map.Entry<Integer,Integer>> e=new ArrayList<>(n.entrySet());
        e.sort((x,y)->y.getValue()-x.getValue());
        int[] out=new int[Math.min(3,e.size())];
        for(int i=0;i<out.length;i++)out[i]=e.get(i).getKey();
        require(out.length>0,"Aucune couleur saturée dans le dessin de la fiche : "+f.id);
        return out;
    }
    /** Pixels du cadre MP4 (360×640) dont la couleur est proche d’une couleur du dessin ; capture écrite pour la preuve. */
    /** Preuve visuelle : une bande d’images du MP4 (une par instant, en ms), pour voir le début d’une fenêtre. */
    /** Pixel de l’hologramme : même critère que palettePixels. */
    private static boolean correspond(int rgb,int[] couleurs){
        int r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
        for(int c:couleurs)if(Math.abs(r-(c>>16&255))<=20&&Math.abs(g-(c>>8&255))<=20&&Math.abs(b-(c&255))<=20)return true;
        return false;
    }
    private static Bitmap cadreMp4(MediaMetadataRetriever decoder,long micros){
        Bitmap frame=decoder.getScaledFrameAtTime(micros,MediaMetadataRetriever.OPTION_CLOSEST,360,640);
        require(frame!=null,"Image MP4 indécodable à "+micros+" µs");
        return frame;
    }
    /**
     * Trace fine à 50 ms, de 300 ms avant à 300 ms après le début de la fenêtre : nombre de pixels de l’hologramme,
     * variation d’une image à l’autre dans sa boîte (animation), point blanc (x 85–105, y 365–395 du cadre 360×640).
     * La bande des images est écrite dans atlas-mp4-<id>-fin.png, une image par pas de 50 ms, dans l’ordre.
     */
    private static void fenetreFine(MediaMetadataRetriever decoder,HoloPlan.Window w,int[] couleurs,double milieu,File dir,StringBuilder holos)throws IOException{
        long debut=Math.max(0L,Math.round(w.from)-300),fin=Math.round(w.from)+300;
        Bitmap centre=cadreMp4(decoder,Math.round(milieu)*1000L);
        int x0=centre.getWidth(),y0=centre.getHeight(),x1=-1,y1=-1;
        for(int y=0;y<centre.getHeight();y++)for(int x=0;x<centre.getWidth();x++)
            if(correspond(centre.getPixel(x,y),couleurs)){x0=Math.min(x0,x);y0=Math.min(y0,y);x1=Math.max(x1,x);y1=Math.max(y1,y);}
        centre.recycle();
        require(x1>=0,"Boîte de l’hologramme introuvable au milieu de "+w.id);
        x0=Math.max(0,x0-60);y0=Math.max(0,y0-60);x1=Math.min(359,x1+60);y1=Math.min(639,y1+60);
        int lw=x1-x0+1,lh=y1-y0+1;
        List<Bitmap> bandes=new ArrayList<>();int[] precedent=null;long premierMouvement=-1;
        StringBuilder trace=new StringBuilder();
        for(long ms=debut;ms<=fin;ms+=50){
            Bitmap cadre=cadreMp4(decoder,ms*1000);
            int blancs=0;
            for(int y=365;y<=395;y++)for(int x=85;x<=105;x++){
                int rgb=cadre.getPixel(x,y);
                if((rgb>>16&255)>200&&(rgb>>8&255)>200&&(rgb&255)>200)blancs++;
            }
            Bitmap crop=Bitmap.createBitmap(cadre,x0,y0,lw,lh);
            cadre.recycle();
            int[] pix=new int[lw*lh];crop.getPixels(pix,0,lw,0,0,lw,lh);
            int px=0,diff=0;
            for(int i=0;i<pix.length;i++){
                if(correspond(pix[i],couleurs))px++;
                if(precedent!=null){
                    int a=pix[i],b=precedent[i];
                    int d=Math.abs((a>>16&255)-(b>>16&255))+Math.abs((a>>8&255)-(b>>8&255))+Math.abs((a&255)-(b&255));
                    if(d>60)diff++;
                }
            }
            if(precedent!=null&&diff>0&&premierMouvement<0)premierMouvement=ms;
            precedent=pix;
            trace.append(String.format(Locale.ROOT," %d ms : %d px, variation %d, point blanc %d ;",ms,px,diff,blancs));
            bandes.add(Bitmap.createScaledBitmap(crop,Math.max(1,lw/2),Math.max(1,lh/2),true));
            crop.recycle();
        }
        int total=0;for(Bitmap b:bandes)total+=b.getWidth();
        Bitmap bande=Bitmap.createBitmap(total,bandes.get(0).getHeight(),Bitmap.Config.ARGB_8888);
        Canvas toile=new Canvas(bande);toile.drawColor(0xFFFFFFFF);
        int xx=0;for(Bitmap b:bandes){toile.drawBitmap(b,xx,0,null);xx+=b.getWidth();b.recycle();}
        try(FileOutputStream sortie=new FileOutputStream(new File(dir,"atlas-mp4-"+w.id+"-fin.png"))){bande.compress(Bitmap.CompressFormat.PNG,90,sortie);}
        bande.recycle();
        holos.append(String.format(Locale.ROOT," ; %s fin (%d à %d ms, pas 50 ms, fenêtre à %.0f ms ; premier mouvement à %s) :%s",
            w.id,debut,fin,w.from,premierMouvement<0?"aucun":premierMouvement+" ms",trace));
    }
    private static void bandeau(MediaMetadataRetriever decoder,long[] millis,File file)throws IOException{
        int largeur=180,hauteur=320;
        Bitmap bande=Bitmap.createBitmap(largeur*millis.length,hauteur,Bitmap.Config.ARGB_8888);
        Canvas toile=new Canvas(bande);toile.drawColor(0xFFFFFFFF);
        for(int i=0;i<millis.length;i++){
            Bitmap cadre=decoder.getScaledFrameAtTime(Math.max(0L,millis[i])*1000,MediaMetadataRetriever.OPTION_CLOSEST,largeur,hauteur);
            if(cadre!=null){toile.drawBitmap(cadre,i*largeur,0,null);cadre.recycle();}
        }
        try(FileOutputStream sortie=new FileOutputStream(file)){bande.compress(Bitmap.CompressFormat.PNG,90,sortie);}
        bande.recycle();
    }
    private static int palettePixels(MediaMetadataRetriever decoder,long micros,int[] colors,File image)throws IOException{
        Bitmap frame=decoder.getScaledFrameAtTime(micros,MediaMetadataRetriever.OPTION_CLOSEST,360,640);
        require(frame!=null,"Image MP4 indécodable à "+micros+" µs");
        try{
            if(image!=null)try(FileOutputStream out=new FileOutputStream(image)){
                require(frame.compress(Bitmap.CompressFormat.PNG,100,out),"Capture du MP4 à "+micros+" µs");
            }
            int n=0;
            for(int y=0;y<frame.getHeight();y++)for(int x=0;x<frame.getWidth();x++){
                int rgb=frame.getPixel(x,y),r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
                for(int c:colors){
                    if(Math.abs(r-(c>>16&255))<=20&&Math.abs(g-(c>>8&255))<=20&&Math.abs(b-(c&255))<=20){n++;break;}
                }
            }
            return n;
        }finally{frame.recycle();}
    }
    private static int mint(Bitmap image,float x,float y,float k,int top,int bottom){
        int n=0;
        for(int j=(int)Math.floor(y+top*k);j<Math.ceil(y+bottom*k);j++)
            for(int i=(int)Math.floor(x+276*k);i<Math.ceil(x+363*k);i++){
                int rgb=image.getPixel(i,j),r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
                if(g>=96&&g>r+20&&b>r+13&&g+8>=b)n++;
            }
        return n;
    }
    static void compareOutputs(Stage stage){
        int w=420,h=748;Bitmap png=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888),video=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        try{
            stage.drawPng(new Canvas(png),w,h);Picture frames=new Picture();stage.recordVideoFrame(frames,w,h,8000);new Canvas(video).drawPicture(frames);
            int visible=0,different=0;
            for(int y=0;y<h;y+=2)for(int x=w/3;x<w;x+=2){
                int a=png.getPixel(x,y),b=video.getPixel(x,y);
                if((a>>8&255)>128)visible++;
                if(Math.abs((a&255)-(b&255))>8||Math.abs((a>>8&255)-(b>>8&255))>8||Math.abs((a>>16&255)-(b>>16&255))>8)different++;
            }
            require(visible>90&&different<150,"Planche absente ou différente dans le PNG et le cadre vidéo : "+visible+"/"+different);
        }finally{png.recycle();video.recycle();}
    }
    private static void wave(File f)throws Exception{
        int rate=16000,length=192000;
        ByteBuffer samples=ByteBuffer.allocate(length*2).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i<length;i++)samples.putShort((short)(1400*Math.sin(i*2*Math.PI*200/rate)));
        try(RandomAccessFile out=new RandomAccessFile(f,"rw")){Pcm.header(out,1,rate,length*2L);out.write(samples.array());}
    }
}
