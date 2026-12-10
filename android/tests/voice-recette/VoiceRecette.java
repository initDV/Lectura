package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CancellationException;
import org.json.JSONObject;

/** Run a cold call and a genuinely uncached call with the same resident engine. CI only. */
public final class VoiceRecette extends Instrumentation {
    private Bundle arguments;
    @Override public void onCreate(Bundle args){super.onCreate(args);arguments=args;start();}
    @Override public void onStart(){
        Bundle result=new Bundle();boolean ok=false;
        try(VoiceBench bench=new VoiceBench(getTargetContext())){
            var profile=VoiceBench.Profile.valueOf(arguments.getString("profil","REFERENCE"));
            File external=getTargetContext().getExternalMediaDirs()[0];
            if("install".equals(arguments.getString("mode"))){
                install(bench,external,profile);
            }else{
                require(bench.offline()&&!bench.warm(profile),"La première synthèse doit démarrer hors réseau et sans moteur chargé.");
                // This sets neither a phrase nor a whole-WAV cache. Each VoiceBench.run regenerates all 100 fragments.
                for(int i=0;i<2;i++){
                    final String phase=i==0?"froid":"chaud";
                    int[] completed={0};
                    long click=SystemClock.elapsedRealtime();
                    VoiceBench.Result r=bench.run(profile,VoiceBench.Sample.LONG,click,(done,total)->{
                        completed[0]=(int)done;
                        if(done%25==0)send("RECETTE_PROGRESS "+phase+" "+done+"/"+total);
                    });
                    long returned=SystemClock.elapsedRealtime()-click;
                    require(completed[0]==100,"Rendu incomplet (ou PCM réutilisé).");
                    validate(r.values,profile,i==1);
                    File copy=Library.dir(external,phase);
                    for(String name:new String[]{"source.txt","voix.wav","voix.srt","reperes.json"})
                        Files.copy(new File(r.directory,name).toPath(),new File(copy,name).toPath(),StandardCopyOption.REPLACE_EXISTING);
                    r.values.put("pid",android.os.Process.myPid()).put("temps_retour_ms",returned)
                        .put("phrases_rendues",completed[0]).put("verifications_levres",mouth(bench,r,profile));
                    VoiceBench.writeUtf8(new File(copy,"mesure.json"),r.values.toString(2));
                    send("RECETTE_JSON "+phase+" "+r.values);
                    if(i==1){
                        if(profile==VoiceBench.Profile.REFERENCE||profile==VoiceBench.Profile.PARALLEL||profile==VoiceBench.Profile.PROGRESSIVE)
                            cancelAndResume(bench,r,profile,copy);
                        bench.closeEngine(); // Exports are timed separately, after the synthesis clocks.
                        File check=new File(copy,"export-video.txt");
                        try{
                            String details=BenchVideo.make(r.directory,getTargetContext().getCacheDir());
                            Files.copy(new File(r.directory,"temoin.mp4").toPath(),new File(copy,"temoin.mp4").toPath(),StandardCopyOption.REPLACE_EXISTING);
                            VoiceBench.writeUtf8(check,"OK : "+details+"\n");send("RECETTE_MP4 "+details);
                        }catch(Exception e){
                            VoiceBench.writeUtf8(check,"ÉCHEC : "+e+"\n");send("RECETTE_MP4_ERREUR "+e);
                            throw e;
                        }
                    }
                }
            }
            ok=true;result.putString("stream","\nRECETTE_OK\n");
        }catch(Throwable e){result.putString("stream","\nRECETTE_ERROR "+android.util.Log.getStackTraceString(e)+"\n");}
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
    private void install(VoiceBench bench,File external,VoiceBench.Profile profile)throws Exception {
        if(profile!=VoiceBench.Profile.PHONON)bench.install(profile,(done,total)->{});
        if(profile==VoiceBench.Profile.INT8||profile==VoiceBench.Profile.PHONON){
            boolean phonon=profile==VoiceBench.Profile.PHONON;
            File zip=new File(external,phonon?"Phonon-local.zip":"Estelle-banc-int8.zip");
            try(var in=Files.newInputStream(zip.toPath())){bench.install(phonon?BenchPacks.Kind.PHONON:BenchPacks.Kind.INT8,in);}
            Files.delete(zip.toPath());
        }
        require(bench.installed(profile),"Poids non installés : "+profile);
        if(profile==VoiceBench.Profile.PHONON||profile==VoiceBench.Profile.INT8||profile==VoiceBench.Profile.REFERENCE){
            try(BenchPhonon unused=new BenchPhonon(new File(bench.root,"absent"))){throw new AssertionError("Checkpoint absent accepté");}
            catch(IOException e){require(e.getMessage()!=null&&e.getMessage().contains("config.json"),"Contrat JNI Phonon : "+e);}
        }
    }
    private static void validate(JSONObject r,VoiceBench.Profile profile,boolean warm)throws Exception {
        require(r.getBoolean("avion")&&r.getInt("phrases")==100&&r.getString("profil").equals(profile.name()),"Protocole non respecté.");
        require(r.getBoolean("modele_deja_charge")==warm&&(warm?r.getLong("chargement_ms")==0:r.getLong("chargement_ms")>0),"État froid/chaud invalide.");
        require(r.getLong("premier_son_ms")>0&&r.getLong("wav_pret_ms")>0&&r.getLong("audio_ms")>0&&r.getLong("rss_pic_kio")>0,"Mesure incomplète.");
        if(profile!=VoiceBench.Profile.PROGRESSIVE)
            require(r.getLong("premier_son_ms")>=r.getLong("wav_pret_ms")&&r.getInt("coupures")==0,"Lecture déclenchée avant le WAV complet.");
    }
    private static int mouth(VoiceBench bench,VoiceBench.Result result,VoiceBench.Profile p)throws Exception {
        var marks=Library.readJson(new File(result.directory,"reperes.json")).getJSONArray("phrases");
        String source=new String(Files.readAllBytes(new File(result.directory,"source.txt").toPath()),StandardCharsets.UTF_8);
        G2p french=new G2p(new JSONObject(bench.readAsset("g2p.json")));
        G2p.Profile style=p==VoiceBench.Profile.KOKORO?G2p.Profile.KOKORO:p==VoiceBench.Profile.PIPER?G2p.Profile.SIWIS:G2p.Profile.PIPER;
        AichaMouth lips=new AichaMouth();
        for(int i=0;i<marks.length();i++){
            var s=marks.getJSONObject(i);
            String fragment=source.substring(s.getInt("debut_source_utf16"),s.getInt("fin_source_utf16"));
            lips.add(french.phrase(fragment,style),s.getLong("debut_ms"),s.getLong("parole_fin_ms"));
        }
        for(int i=0;i<marks.length();i++){
            var s=marks.getJSONObject(i);
            long from=s.getLong("debut_ms"),stop=s.getLong("parole_fin_ms"),end=s.getLong("fin_ms");
            boolean moves=false;
            for(int j=1;j<10;j++)moves|=!rest(lips,from+(stop-from)*j/10.0);
            require(moves&&(end<=stop||rest(lips,(stop+end)/2.0)),"Visèmes hors de la fenêtre de parole "+(i+1));
        }
        require(rest(lips,-1)&&rest(lips,1+result.values.getLong("audio_ms")),"Visèmes en dehors du WAV.");
        return marks.length(); // Window consistency, not acoustic phoneme/viseme alignment.
    }
    private static boolean rest(AichaMouth lips,double at){return Arrays.equals(lips.atTime(at,1),AichaMotion.REST_MOUTH);}
    private void cancelAndResume(VoiceBench bench,VoiceBench.Result previous,VoiceBench.Profile p,File out)throws Exception {
        File cache=getTargetContext().getCacheDir(),ledger=new File(bench.root,"mesures.jsonl");
        Set<String> staged=stages(cache,bench.results);
        String before=VoicePacks.sha256(ledger);
        require(bench.warm(p),"Annulation attendue avec le moteur résident.");
        long[] request={0};boolean cancelled=false;
        try{
            bench.run(p,VoiceBench.Sample.LONG,SystemClock.elapsedRealtime(),(done,total)->{
                if(done==6){request[0]=SystemClock.elapsedRealtime();Thread.currentThread().interrupt();}
            });
        }catch(CancellationException expected){cancelled=true;}
        catch(InterruptedException expected){cancelled=true;}
        finally{Thread.interrupted();}
        long delay=SystemClock.elapsedRealtime()-request[0];
        require(request[0]>0&&cancelled&&!bench.warm(p),"Annulation/fermeture moteur non détectée.");
        require(stages(cache,bench.results).equals(staged),"Un fichier temporaire a survécu à l’annulation.");
        require(VoicePacks.sha256(ledger).equals(before)&&VoicePacks.sha256(previous.wav()).equals(previous.values.getString("wav_sha256")),"Historique ou WAV précédent écrasé.");
        var resumed=bench.run(p,VoiceBench.Sample.DICTION,SystemClock.elapsedRealtime(),(done,total)->{}).values;
        require(resumed.getBoolean("avion")&&!resumed.getBoolean("modele_deja_charge")&&resumed.getInt("phrases")==12,"Relance après annulation invalide.");
        var proof=new JSONObject().put("profil",p.name()).put("annule_apres_phrases",6).put("annulation_ms",delay)
            .put("precedent_intact",true).put("temporaire_supprime",true).put("relance_phrases",12);
        VoiceBench.writeUtf8(new File(out,"annulation.json"),proof.toString(2));send("RECETTE_ANNULATION "+proof);
    }
    private static Set<String> stages(File cache,File results){
        var names=new TreeSet<String>();
        for(File dir:new File[]{cache,results}){
            var files=dir.list((folder,name)->name.endsWith(".part")||name.startsWith("en-cours-"));
            if(files!=null)names.addAll(Arrays.asList(files));
        }
        return names;
    }
    private void send(String text){Bundle state=new Bundle();state.putString("stream","\n"+text+"\n");sendStatus(1,state);}
    private static void require(boolean ok,String error){if(!ok)throw new AssertionError(error);}
}
