package io.github.initdv.lectura;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;
import static io.github.initdv.lectura.DeviceChecks.require;

/** Real Pocket TTS (standard pack, not a tone or the INT8 variant), on the native reading clock. */
final class StoryChecks {
    static String run(DeviceChecks d,Context ctx)throws Exception {
        String source;
        try(InputStream in=d.getContext().getAssets().open("train-minuit.txt")){
            source=new String(Refs.read(in,16_000),StandardCharsets.UTF_8);
        }
        // Aucune planche sans choix : les fiches attendues sont celles que le test active dans le carnet, une par émotion, en ordre de texte.
        List<String> expected=new java.util.ArrayList<>();
        List<String> emotionKeys=List.of("vint la **honte**","avec une **tendresse**","J’avais **peur**","je ressens surtout");
        List<String> excerpts=List.of("Voici une histoire", "contre cette question trop juste", "vint la **honte**", "avec une **tendresse**",
            "J’avais **peur**", "je ressens surtout", "Ce son lui arracha une **compassion**", "un **soulagement** immense", "Quand le train s’arrêta enfin", "Un vrai sourire");
        MainActivity a=d.openResumed(ctx);File dir=DeviceChecks.proofDirectory(ctx);
        JSONObject settings=a.db.settings.optJSONObject(SceneLayout.ATLAS_PREFERENCE);
        boolean atlas=a.db.settings.optBoolean("modeAtlas"),progressive=a.progressiveEnabled();int gain=a.estelleVolume();
        try{
            d.main(()->{
                a.dismiss();a.db.set("langue","fr");a.db.set("modeAtlas",true);a.db.set(ProgressivePlayback.SETTING,false);
                a.db.set(SceneLayout.ATLAS_PREFERENCE,Library.PrefsJson("{\"echelle\":400,\"largeur\":60,\"cotePersonnage\":\"droite\"}"));
                require(!a.hd.int8Installed(),"Utiliser le pack Estelle standard pour le récit");
                Project p=new Project(a.db.settings);p.character="aicha";p.engine="pocket";p.voice="estelle";p.speed=1;p.emotions=true;p.text=source;
                a.open(p);a.estelleVolume(38);
                ProcesseurPaquet paquet=ProcesseurPanel.paquetPret(a);
                require(paquet!=null&&paquet.fiches().size()>=emotionKeys.size(),"Paquet de choix absent");
                require(ChoixPhrases.placements(a,paquet,"Une phrase sans choix.").isEmpty(),"Hologramme sans choix");
                for(String cle:emotionKeys){
                    String phrase=null;
                    for(int[] b:ApprentissageChoix.phrases(source)){String texte=source.substring(b[0],b[1]);if(phrase==null&&texte.contains(cle))phrase=texte;}
                    require(phrase!=null,"Phrase du récit introuvable : "+cle);
                    String fiche=paquet.fiches().get(expected.size()).id;
                    ChoixHolo.enregistrer(a,phrase,fiche,false,"choose");
                    expected.add(fiche);
                }
                require(ChoixPhrases.placements(a,paquet,source).size()==expected.size(),"Choix activés non lus dans le récit");
                a.scene.launch.performClick();
            });
            d.waitFor("Estelle n’a pas lancé le récit complet",()->a.reading!=null&&a.reading.pcm!=null&&a.reading.playing&&a.reading.time()>200,245_000);
            Reading r=a.reading;
            d.main(()->{
                require(a.synthesisVoice.equals("estelle")&&r.mediaDuration>120_000&&r.stream.complete()&&r.stream.estelleGain()==.38f,"Voix, durée ou gain différents de la recette");
                require(r.text.equals(source),"Texte préparé différent du récit original");
                a.scene.launch.performClick();require(!r.playing,"Pause réelle du récit");
                require(r.atlas!=null&&r.atlas.holo!=null&&a.stage.screenLayout().actorOnRight,"Côté et plan Atlas du récit");
                require(r.atlas.holo.windows().stream().map(w->w.id).collect(java.util.stream.Collectors.toList()).equals(expected),
                    "Plan du récit : "+r.atlas.holo.windows().stream().map(w->w.id).collect(java.util.stream.Collectors.joining(", ")));
            });
            JSONObject report=new JSONObject().put("voice","estelle (standard)").put("gain",38).put("durationMs",r.mediaDuration)
                .put("wavSha256",VoicePacks.sha256(r.pcm.file)).put("story", "Le dernier train de minuit — texte intégral, mode avion");
            JSONArray measurements=new JSONArray(),projections=new JSONArray();double[] openAt={0},pauseAt={0},lateFrom={0};StringBuilder trace=new StringBuilder();
            for(HoloPlan.Window w:r.atlas.holo.windows())projections.put(new JSONObject().put("id",w.id).put("fromMs",w.from).put("toMs",w.to));
            try(Pcm samples=new Pcm(r.pcm.file,r.pcm.channels,r.pcm.rate,r.pcm.frames,false)){
                Lip before=new Lip(samples);
                int tested=0;int win=samples.rate*20/1000;short[] data=new short[win];
                for(Script.Segment s:r.timeline.parts){
                    if(s.type!=Script.SPOKEN||s.speechEnd<=s.from){before.reset();continue;}
                    boolean record=excerpts.stream().anyMatch(s.text::contains);
                    int audible=0,visible=0,oldVisible=0,closed=0,maxClosed=0,oldClosed=0,maxOldClosed=0;
                    double peak=0,chosen=0;
                    for(long t=s.from+28;t<s.speechEnd-28;t+=28){
                        double oldGain=before.read(t)/3.;
                        if(!record)continue;
                        long end=t*samples.rate/1000;int n=samples.read(end-win,data,win);double squared=0;
                        for(int i=0;i<n;i++)squared+=(double)data[i]*data[i];
                        if(n==0||Math.sqrt(squared/n)/32768.<.01){closed=oldClosed=0;continue;}
                        double opening=opening(r,t),older=r.aicha.lips.atTime(t,oldGain)[1];
                        audible++;
                        if(opening>.16){visible++;closed=0;}else maxClosed=Math.max(maxClosed,closed+=28);
                        if(older>.16){oldVisible++;oldClosed=0;}else maxOldClosed=Math.max(maxOldClosed,oldClosed+=28);
                        if(opening>peak){peak=opening;chosen=t;}
                    }
                    before.reset();
                    if(!record)continue;
                    measurements.put(new JSONObject().put("text",s.text).put("fromMs",s.from).put("speechEndMs",s.speechEnd)
                        .put("audible",audible).put("open",visible).put("openLegacy",oldVisible).put("closedMs",maxClosed).put("closedLegacyMs",maxOldClosed));
                    require(audible>=8&&visible*3>=audible&&maxClosed<560,"Bouche peu mobile à "+s.from+" ms : "+s.text+" ; "+visible+" / "+audible+" fenêtres audibles");
                    if(trace.length()>0)trace.append(" ; ");
                    trace.append(String.format(Locale.ROOT,"%.1f s : %d/%d fenêtres ouvertes (avant %d), fermeture max. %d ms (avant %d)",
                        s.from/1000.,visible,audible,oldVisible,maxClosed,maxOldClosed));
                    tested++;
                    if(s.text.contains("Quand le train s’arrêta enfin")&&s.from>60_000&&s.to-s.speechEnd>80){
                        openAt[0]=chosen;pauseAt[0]=s.speechEnd+50;lateFrom[0]=s.from;
                    }
                }
                require(tested==excerpts.size()&&openAt[0]>60_000,"Les passages cibles n’ont pas tous été mesurés : "+tested+" / "+excerpts.size());
            }
            Files.write(new File(dir,"train-minuit-synchro.json").toPath(),report.put("pcm20ms_rmsMin",.01).put("measures",measurements)
                .put("projections",projections).toString(2).getBytes(StandardCharsets.UTF_8));
            d.progress("LECTURA_OK recit-pcm : "+trace);
            d.main(()->{
                for(int i=0;i<expected.size();i++){
                    HoloPlan.Window w=r.atlas.holo.windows().get(i);
                    require(w.id.equals(expected.get(i)),"Hologramme associé à la mauvaise émotion");
                    seek(a,w.from-1);require(a.stage.holoId()==null,"Hologramme avant la locution");
                    double moment=(w.from+w.to)*.5;
                    seek(a,moment);require(w.id.equals(a.stage.holoId()),"Hologramme activé invisible : "+w.id+" (affiché : "+a.stage.holoId()+")");
                    AtlasChecks.compareOutputs(a.stage);
                    png(a.stage,dir,"recit-hologramme-"+(i+1));
                    seek(a,w.to+1);require(a.stage.holoId()==null&&r.terminal.shown>=r.chars(moment),"Retour au texte après "+w.id);
                }
                a.stage.aicha.reduced=true;a.forced="neutre"; // Isolate the articulation from emotion for the proof.
                seek(a,openAt[0]);double height=aperture(a.stage),opening=opening(r,openAt[0]);
                require(opening>.3&&height>.3,"Bouche non rendue dans la pose tardive : ouverture="+opening+", hauteur="+height);
                png(a.stage,dir,"train-minuit-bouche-ouverte");
                seek(a,pauseAt[0]);require(opening(r,pauseAt[0])==0&&aperture(a.stage)<height-.18,"Ouverture pendant un vrai silence");
                png(a.stage,dir,"train-minuit-silence");
                seek(a,openAt[0]);require(aperture(a.stage)==height,"Même prononciation après saut arrière");
                seek(a,lateFrom[0]);a.scene.launch.performClick();
            });
            d.waitFor("Le plateau ne suit pas la lecture réelle après le saut tardif",()->{
                double t=r.time();
                // Require visible articulation and advancing text on an actual AudioTrack frame.
                a.stage.updatePose(800);
                return r.playing&&t>lateFrom[0]+300&&t<pauseAt[0]-120
                    &&r.terminal.shown>r.chars(lateFrom[0])+4&&opening(r,t)>.35&&aperture(a.stage)>.3;
            },8000);
            d.main(()->seek(a,r.duration-2200));
            d.waitFor("Le récit et son texte n’ont pas atteint la fin après reprise",()->r.ended&&r.terminal.shown==source.length()&&a.stage.atlasCard()==null,15000);
            return String.format(Locale.ROOT,"Estelle standard %.1f s à 38 %% en mode avion ; %d passages PCM/lèvres, articulation et texte en lecture tardive, silence, pause, saut et reprise ; %d HOLO ancrés et parité PNG/vidéo",r.mediaDuration/1000,excerpts.size(),expected.size());
        }finally{d.main(()->{
            a.db.set("modeAtlas",atlas);a.db.set(SceneLayout.ATLAS_PREFERENCE,settings);a.db.set(ProgressivePlayback.SETTING,progressive);
            a.estelleVolume(gain);a.flushSceneSettings();a.finish();
        });}
    }

    static double opening(Reading r,double ms){return r.aicha.lips.atTime(ms,r.aichaMouthLevel(ms,r.chars(ms)))[1];}
    private static void seek(MainActivity a,double ms){a.reading.seek(ms);a.stage.updatePose(800);}
    private static double aperture(Stage stage){
        // Read the actual mouth clip without clearing the path built by AichaRig.
        RectF b=new RectF();stage.artwork.get("bord-bouche").outline().computeBounds(b,true);return b.height();
    }
    private static void png(Stage stage,File dir,String name)throws Exception{
        Bitmap b=Bitmap.createBitmap(900,1000,Bitmap.Config.ARGB_8888);
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){
            stage.drawPng(new Canvas(b),b.getWidth(),b.getHeight());
            require(b.compress(Bitmap.CompressFormat.PNG,100,out),"Preuve PNG : "+name);
        }finally{b.recycle();}
    }

    static String quietPcm(Context ctx)throws Exception{
        // A loud early syllable followed by quiet but voiced samples after 60 s. The old
        // global peak/hysteresis could zero them. Use the same source instant after a jump.
        int rate=8000;File wav=File.createTempFile("lips-long-",".wav",ctx.getCacheDir());
        try{
            try(RandomAccessFile out=new RandomAccessFile(wav,"rw")){
                out.setLength(44+148L*rate);Pcm.header(out,1,rate,148L*rate);
                for(int sec:new int[]{1,70}){
                    out.seek(44+2L*sec*rate);
                    for(int i=0;i<rate;i++){int value=(int)((sec==1?19_000:540)*Math.sin(i*.22));out.writeByte(value);out.writeByte(value>>>8);}
                }
            }
            try(Pcm pcm=new Pcm(wav,1,rate,74L*rate,false)){
                Lip old=new Lip(pcm);for(int t=1200;t<1700;t+=25)old.read(t);
                old.reset();require(old.read(70500)==0,"Témoin du seuil de l’ancien analyseur");
                var level=new AichaMouth.PcmLevel(pcm);
                double soft=level.at(70500);require(soft>.20&&level.at(1500)>soft&&level.at(67500)==0&&level.at(70500)==soft,
                    "Parole douce après 60 s ou pose non déterministe après saut");
            }
        }finally{wav.delete();}
        return "PCM de 74 s : les syllabes douces restent visibles après un pic ; silence fermé et lecture répétable à la même position";
    }
}
