package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CancellationException;
import java.util.stream.Collectors;
import org.json.JSONArray;
import org.json.JSONObject;

/** The INT8 Pocket path is unchanged between the complete and progressive treatments. */
public final class EstelleProgressive extends Instrumentation {
    private static final VoiceBench.Profile INT8=VoiceBench.Profile.INT8;
    private static final int RATE=GuardedPlayback.RATE, INTERRUPTION_APRES=6;
    private Bundle args;
    @Override public void onCreate(Bundle a){super.onCreate(a);args=a;start();}
    @Override public void onStart(){
        Bundle result=new Bundle();boolean ok=false;
        try(VoiceBench bench=new VoiceBench(getTargetContext())){
            File external=Library.dir(getTargetContext().getExternalMediaDirs()[0],"estelle-progressif");
            String mode=args.getString("mode");
            if("install".equals(mode)){
                bench.install(VoiceBench.Profile.REFERENCE,(done,total)->{});
                File pack=new File(external,"Estelle-banc-int8.zip");
                try(var in=Files.newInputStream(pack.toPath())){bench.install(BenchPacks.Kind.INT8,in);}
                Files.delete(pack.toPath());require(bench.installed(INT8),"Estelle ou le graphe INT8 manquant.");
            }else{
                require(bench.offline()&&bench.installed(INT8),"Le modèle doit être installé et le réseau coupé.");
                require(Runtime.getRuntime().availableProcessors()==4,"VM de recette à 4 vCPU requise.");
                try(Resident engine=new Resident(bench)){
                    if("complet".equals(mode)||"progressif".equals(mode)){
                        File dir=Library.dir(external,mode);
                        for(String phase:List.of("froid","chaud"))
                            measure(bench,engine,mode,phase,VoiceBench.Sample.LONG,Library.dir(dir,phase),null);
                        engine.close();
                        if("progressif".equals(mode))send("INT8_PROGRESSIF_MP4 "+BenchVideo.make(new File(dir,"chaud"),getTargetContext().getCacheDir()));
                    }else if("epreuves".equals(mode)){
                        File dir=Library.dir(external,mode),stress=Library.dir(dir,"retard"),resume=Library.dir(dir,"relance");
                        measure(bench,engine,"retard","froid",VoiceBench.Sample.DICTION,stress,null);
                        File saved=new File(stress,"voix.wav");String sha=VoicePacks.sha256(saved);
                        Set<String> before=stages();long[] click={-1};boolean cancelled=false;
                        File tmp=Library.dir(dir,"annule");
                        try{measure(bench,engine,"annulation","chaud",VoiceBench.Sample.DICTION,tmp,click);}
                        catch(CancellationException expected){cancelled=true;}
                        finally{Thread.interrupted();}
                        long delay=SystemClock.elapsedRealtime()-click[0];
                        require(cancelled&&click[0]>=0&&stages().equals(before)&&VoicePacks.sha256(saved).equals(sha)
                            &&!new File(tmp,"voix.wav").exists(),"Arrêt ou fichier temporaire non maîtrisé.");
                        engine.close();
                        measure(bench,engine,"relance","froid",VoiceBench.Sample.DICTION,resume,null);
                        require(VoicePacks.sha256(new File(resume,"voix.wav")).equals(sha),"Le retard a modifié le WAV rendu.");
                        JSONObject receipt=new JSONObject().put("arrete_apres_phrases",INTERRUPTION_APRES).put("apres_premier_son",true)
                            .put("arret_ms",delay).put("temporaire_supprime",true).put("ancien_wav_intact",true)
                            .put("relance_phrases",12).put("wav_relance_identique",true);
                        VoiceBench.writeUtf8(new File(dir,"annulation.json"),receipt.toString(2));send("INT8_PROGRESSIF_ARRET "+receipt);
                    }else throw new IOException("Mode inconnu : "+mode);
                }
            }
            ok=true;result.putString("stream","\nINT8_PROGRESSIF_OK\n");
        }catch(Throwable e){result.putString("stream","\nINT8_PROGRESSIF_ERROR "+android.util.Log.getStackTraceString(e)+"\n");}
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
    private static final class Resident implements AutoCloseable {
        final File root,graph;
        final String model;
        final int threads=INT8.threads();
        final Random rng=new Random();
        Pocket engine;
        Resident(VoiceBench bench)throws Exception{
            root=new VoicePacks(bench.models).path(VoicePacks.ESTELLE);
            graph=new File(BenchPacks.directory(bench.root,BenchPacks.Kind.INT8),"flow_lm_main.onnx");
            model=BenchPacks.installed(bench.root,BenchPacks.Kind.INT8).getJSONObject("sha256").getString(graph.getName());
        }
        void open()throws Exception {engine=new Pocket(root,threads,threads,true,false,rng,graph);}
        float[] one(String text,int i)throws Exception {rng.setSeed(VoiceBench.SEED+i*1_000_003L);return engine.generate(text);}
        @Override public void close(){OrtLocal.dispose(engine);engine=null;}
    }
    private void measure(VoiceBench bench,Resident engine,String mode,String phase,VoiceBench.Sample sample,File out,long[] cancel)throws Exception {
        boolean stress="retard".equals(mode),progressive=stress||cancel!=null||"progressif".equals(mode);
        boolean warm=engine.engine!=null;
        require(warm==phase.equals("chaud")&&bench.offline(),"État initial non conforme.");
        String source=bench.text(sample);
        PowerManager power=getTargetContext().getSystemService(PowerManager.class);
        int thermal=power==null?-1:power.getCurrentThermalStatus();
        long cpuStart=android.os.Process.getElapsedCpuTime(),click=SystemClock.elapsedRealtime();
        try(var memory=new VoiceBench.PeakRss();var player=new GuardedPlayback(click,progressive)){
            long open=SystemClock.elapsedRealtime();if(!warm)engine.open();long loaded=SystemClock.elapsedRealtime();
            var lex=new JSONObject(bench.readAsset("prononciation.json")).getJSONObject("fr");
            var plan=SpeechPlan.plan(source,"fr",lex,true);
            require(plan.size()==sample.count&&plan.stream().noneMatch(f->f.spoken.isEmpty()),"Le corpus ne produit pas les phrases attendues.");
            int[] generated={0};
            Hd.Synthesis result=VoiceRender.render(getTargetContext().getCacheDir(),null,null,plan,RATE,Script.VOICE_CPS,
                VoiceRender.Profile.ESTELLE,text->{
                    if(generated[0]==INTERRUPTION_APRES){
                        if(stress){player.expectPause();Thread.sleep(500);}
                        if(cancel!=null){player.expectStart();cancel[0]=SystemClock.elapsedRealtime();Thread.currentThread().interrupt();Pcm.interrupted();}
                    }
                    return engine.one(text,generated[0]++);
                },(done,total)->{if(done==total||done>0&&done%50==0)send("INT8_PROGRESSIF_RENDU "+mode+" "+phase+" "+done+"/"+total);},
                progressive?player:null);
            try(Pcm pcm=result.pcm){
                long ready=SystemClock.elapsedRealtime();
                if(progressive)player.seal(pcm);
                require(generated[0]==sample.count&&result.segments.size()==sample.count,"Rendu partiel.");
                int windows=save(bench,out,source,result);
                long complete=SystemClock.elapsedRealtime(),cpu=android.os.Process.getElapsedCpuTime()-cpuStart;
                memory.stop();
                if(!progressive)player.seal(pcm);
                player.await();
                require(bench.offline(),"Réseau réactivé pendant la recette.");
                JSONObject r=player.measurement();
                if(stress)require(r.getInt("pauses_protection")==1&&r.getLong("attente_rebuffer_ms")>=500,"Ralentissement témoin non mis en évidence.");
                else if(!progressive)require(r.getLong("premier_son_ms")>=complete-click,"Lecture du témoin avant le WAV complet.");
                r.put("mode",mode).put("phase",phase).put("phrases",sample.count).put("avion",true).put("modele_deja_charge",warm)
                    .put("pid",android.os.Process.myPid()).put("abi",Build.SUPPORTED_ABIS[0]).put("api",Build.VERSION.SDK_INT)
                    .put("vcpu",Runtime.getRuntime().availableProcessors()).put("threads",engine.threads).put("prepack",true).put("modele_id",engine.model)
                    .put("chargement_ms",warm?0:loaded-open).put("generation_ms",ready-loaded).put("wav_pret_ms",ready-click)
                    .put("wav_reperes_prets_ms",complete-click).put("cpu_jusqu_livrable_ms",cpu).put("audio_ms",Math.round(pcm.duration()))
                    .put("taux_hz",RATE).put("pcm_frames",pcm.frames).put("rss_pic_kio",memory.peak)
                    .put("thermique_debut",thermal).put("thermique_fin",power==null?-1:power.getCurrentThermalStatus())
                    .put("corpus_sha256",digest(source)).put("plan_sha256",digest(String.join("\n",plan.stream().map(p->p.spoken).collect(Collectors.toList()))))
                    .put("wav_sha256",VoicePacks.sha256(new File(out,"voix.wav"))).put("atlas_fenetres",windows);
                VoiceBench.writeUtf8(new File(out,"trace.json"),player.trace().toString());
                VoiceBench.writeUtf8(new File(out,"mesure.json"),r.toString(2));send("INT8_PROGRESSIF_MESURE "+r);
            }
        }
    }
    private int save(VoiceBench bench,File out,String source,Hd.Synthesis result)throws Exception {
        Pcm pcm=result.pcm;
        require(pcm.frames==Pcm.mono16Frames(pcm.file,RATE),"Trames PCM inattendues.");
        JSONArray phrases=new JSONArray(),atlas=new JSONArray();long end=0;
        for(Script.Segment s:result.segments){
            require(s.from==end&&s.speechEnd>s.from&&s.to>=s.speechEnd&&s.text.equals(source.substring(s.start,s.end)),"Repères non alignés.");
            phrases.put(new JSONObject().put("debut_ms",s.from).put("parole_fin_ms",s.speechEnd).put("fin_ms",s.to)
                .put("debut_source_utf16",s.start).put("fin_source_utf16",s.end));end=s.to;
        }
        require(end==Math.round(pcm.duration()),"Le dernier repère dépasse le WAV.");
        var catalogue=new AtlasPlan.Catalogue(Refs.parse(bench.readAsset("atlas/index.json")),s->Refs.parse(bench.readAsset("atlas/"+s)));
        for(var w:catalogue.compile(result.segments).windows){
            require(0<=w.from&&w.from<w.to&&w.to<=end,"Fenêtre Atlas hors WAV.");
            atlas.put(new JSONObject().put("id",w.card.id).put("debut_ms",w.from).put("fin_ms",w.to));
        }
        require(atlas.length()>0,"Témoin Atlas manquant.");
        Files.copy(pcm.file.toPath(),new File(out,"voix.wav").toPath(),StandardCopyOption.REPLACE_EXISTING);
        VoiceBench.writeUtf8(new File(out,"source.txt"),source+"\n");
        VoiceBench.writeUtf8(new File(out,"voix.srt"),Script.subtitles(Script.spokenSubtitleTimings(result.segments,1),false));
        VoiceBench.writeUtf8(new File(out,"reperes.json"),new JSONObject().put("phrases",phrases).put("atlas",atlas).toString(2));
        return atlas.length();
    }
    private Set<String> stages(){
        Set<String> values=new TreeSet<>();String[] names=getTargetContext().getCacheDir().list((dir,name)->name.startsWith("synthese-")&&name.endsWith(".part"));
        if(names!=null)java.util.Collections.addAll(values,names);return values;
    }
    private static String digest(String s)throws Exception {return GuardedPlayback.hex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
    private static void require(boolean ok,String reason)throws IOException {if(!ok)throw new IOException(reason);}
    private void send(String text){Bundle b=new Bundle();b.putString("stream","\n"+text+"\n");sendStatus(1,b);}
}
