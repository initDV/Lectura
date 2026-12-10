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
import org.json.JSONArray;
import org.json.JSONObject;

/** Four engines/settings on one Android VM with identical speech plan, clocks and PCM assembler. */
public final class EstelleAB extends Instrumentation {
    private static final int RATE=24_000;
    private static final List<String> RUST_FILES=List.of("model.safetensors","tokenizer.json","estelle.safetensors");
    enum Profile { REFERENCE, PREPACK, INT8, RUST }
    private Bundle arguments;
    @Override public void onCreate(Bundle args){super.onCreate(args);arguments=args;start();}
    @Override public void onStart(){
        Bundle status=new Bundle();boolean ok=false;
        try(VoiceBench bench=new VoiceBench(getTargetContext())){
            File external=getTargetContext().getExternalMediaDirs()[0];
            if("install".equals(arguments.getString("mode"))){
                install(bench,external);
            }else{
                Profile profile=Profile.valueOf(arguments.getString("profil"));
                boolean smoke="smoke".equals(arguments.getString("mode"));
                require(bench.offline(),"Mode avion sans réseau requis.");
                require(Runtime.getRuntime().availableProcessors()==4,"Le plan apparié requiert exactement 4 vCPU.");
                Inputs inputs=new Inputs(bench,external,profile);
                String round=arguments.getString("tour", "0");
                require(round.matches("[012]")&&(smoke=="0".equals(round)),"Tour de mesure invalide.");
                File target=Library.dir(Library.dir(external,"tour-"+round),profile.name());
                String source=bench.text(VoiceBench.Sample.LONG);
                if(smoke)source=bench.readAsset("100-phrases.txt").split("\\R",2)[0];
                try(Resident engine=new Resident(inputs)){
                    for(String phase:smoke?List.of("froid"):List.of("froid","chaud"))
                        measure(bench,engine,source,smoke?1:100,phase,Library.dir(target,phase),Integer.parseInt(round));
                }
                require(bench.offline(),"Réseau actif après la synthèse.");
                if(!smoke){
                    String mp4=BenchVideo.make(new File(target,"chaud"),getTargetContext().getCacheDir());
                    send("ESTELLE_AB_MP4 "+profile.name()+" "+mp4);
                }
            }
            ok=true;status.putString("stream","\nESTELLE_AB_OK\n");
        }catch(Throwable ex){status.putString("stream","\nESTELLE_AB_ERROR "+android.util.Log.getStackTraceString(ex)+"\n");}
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,status);
    }
    private void install(VoiceBench bench,File external)throws Exception {
        bench.install(VoiceBench.Profile.REFERENCE,(a,b)->{});
        require(bench.installed(VoiceBench.Profile.REFERENCE),"Pack Estelle absent.");
        File archive=new File(external,"Estelle-banc-int8.zip");
        try(var in=Files.newInputStream(archive.toPath())){bench.install(BenchPacks.Kind.INT8,in);}
        Files.delete(archive.toPath());
        require(bench.installed(VoiceBench.Profile.INT8),"Graphe INT8 absent.");
        File manifest=new File(new VoicePacks(bench.models).path(VoicePacks.ESTELLE),"manifest.json");
        if(manifest.isFile())Files.copy(manifest.toPath(),new File(external,"onnx-manifest.json").toPath(),StandardCopyOption.REPLACE_EXISTING);
        File rust=new File(external,"poids-rust");
        JSONObject inventory=Library.readJson(new File(rust,"manifest.json"));
        for(String name:RUST_FILES){
            File file=new File(rust,name);
            JSONObject proof=inventory.getJSONObject(name);
            require(file.isFile()&&file.length()==proof.getLong("octets")&&VoicePacks.sha256(file).equals(proof.getString("sha256")),"Intégrité : "+name);
        }
        send("ESTELLE_AB_PACKS_VERIFIES");
    }
    private static final class Inputs {
        final Profile profile; final File root,override; final long modelBytes; final String artifact;
        Inputs(VoiceBench bench,File external,Profile p)throws Exception {
            profile=p;
            if(p==Profile.RUST){
                root=new File(external,"poids-rust");override=null;
                JSONObject m=Library.readJson(new File(root,"manifest.json"));
                long n=0;
                for(String name:RUST_FILES){
                    File f=new File(root,name);
                    require(f.isFile()&&f.length()==m.getJSONObject(name).getLong("octets"),"Poids Rust absent : "+name);
                    n+=f.length();
                }
                modelBytes=n;artifact=m.getJSONObject("model.safetensors").getString("sha256");
            }else{
                boolean quant=p==Profile.INT8;
                require(bench.installed(quant?VoiceBench.Profile.INT8:VoiceBench.Profile.REFERENCE),"Poids ONNX absents.");
                root=new VoicePacks(bench.models).path(VoicePacks.ESTELLE);
                override=quant?new File(BenchPacks.directory(bench.root,BenchPacks.Kind.INT8),"flow_lm_main.onnx"):null;
                modelBytes=size(root)+(quant?override.length()-new File(root,"models/flow_lm_main.onnx").length():0);
                artifact=quant?BenchPacks.installed(bench.root,BenchPacks.Kind.INT8).getJSONObject("sha256").getString("flow_lm_main.onnx")
                    :VoicePacks.ESTELLE.sha;
            }
        }
        private static long size(File f){File[] names=f.listFiles();if(names==null)return f.length();long n=0;for(File child:names)n+=size(child);return n;}
    }
    private static final class Resident implements AutoCloseable {
        final Inputs in;
        final Random random=new Random();
        Pocket onnx;
        EstelleRust rust;
        Resident(Inputs in){this.in=in;}
        boolean open(){return onnx!=null||rust!=null;}
        boolean prepack(){return in.profile==Profile.PREPACK||in.profile==Profile.INT8;}
        int threads(){return in.profile==Profile.INT8?VoiceBench.Profile.INT8.threads():Pocket.defaultThreads();}
        void load()throws Exception {
            if(in.profile==Profile.RUST)rust=new EstelleRust(in.root,threads());
            else onnx=new Pocket(in.root,threads(),threads(),prepack(),false,random,in.override);
        }
        float[] generate(String text,int id)throws Exception {
            long seed=VoiceBench.SEED+id*1_000_003L;
            if(rust!=null)return rust.generate(text,seed);
            random.setSeed(seed);return onnx.generate(text);
        }
        @Override public void close(){OrtLocal.dispose(onnx);OrtLocal.dispose(rust);onnx=null;rust=null;}
    }
    private void measure(VoiceBench bench,Resident engine,String source,int count,String phase,File dest,int round)throws Exception {
        require(bench.offline(),"Le réseau est actif au départ.");
        boolean warm=engine.open();
        require(warm==phase.equals("chaud"),"Session non appariée.");
        PowerManager power=getTargetContext().getSystemService(PowerManager.class);
        int before=power==null?-1:power.getCurrentThermalStatus();
        long click=SystemClock.elapsedRealtimeNanos();
        try(var memory=new VoiceBench.PeakRss();var playback=new BenchPlayback(click/1_000_000,RATE,false,false)){
            long loadStart=SystemClock.elapsedRealtimeNanos();
            if(!warm)engine.load();
            long loaded=SystemClock.elapsedRealtimeNanos();
            JSONObject lex=new JSONObject(bench.readAsset("prononciation.json")).getJSONObject("fr");
            var plan=SpeechPlan.plan(source,"fr",lex,true);
            require(plan.size()==count&&plan.stream().noneMatch(p->p.spoken.isEmpty()),"Plan du corpus différent.");
            int[] called={0};
            Hd.Synthesis take=VoiceRender.render(getTargetContext().getCacheDir(),null,null,plan,RATE,Script.VOICE_CPS,VoiceRender.Profile.ESTELLE,
                text->{int index=called[0]++;try{return engine.generate(text,index);}
                    catch(Exception e){Pcm.interrupted();throw new IOException("Phrase "+(index+1)+" : "+text,e);}},
                (done,total)->{if(done%25==0||done==total)send("ESTELLE_AB_PROGRESS "+engine.in.profile+" "+phase+" "+done+"/"+total);});
            try(Pcm pcm=take.pcm){
                long ready=SystemClock.elapsedRealtimeNanos();
                require(called[0]==count,"Synthèse interrompue.");
                int atlas=write(bench,dest,source,take,round!=0);
                long complete=SystemClock.elapsedRealtimeNanos();
                memory.stop();
                int thermal=power==null?-1:power.getCurrentThermalStatus();
                playback.finish(pcm);
                playback.await();
                long first=playback.first();
                require(bench.offline()&&first>=ms(complete-click)&&playback.gaps()==0,"Réseau actif ou lecture avant la fin du WAV et de ses repères.");
                var row=new JSONObject().put("profil",engine.in.profile.name()).put("phase",phase).put("tour",round).put("avion",true)
                    .put("modele_deja_charge",warm).put("pid",android.os.Process.myPid()).put("phrases",called[0])
                    .put("abi",Build.SUPPORTED_ABIS[0]).put("api",Build.VERSION.SDK_INT).put("vcpu",Runtime.getRuntime().availableProcessors())
                    .put("threads_par_graphe",engine.threads()).put("prepack",engine.prepack()).put("taux_hz",RATE)
                    .put("chargement_ms",warm?0:ms(loaded-loadStart)).put("generation_ms",ms(ready-loaded))
                    .put("wav_pret_ms",ms(ready-click)).put("wav_reperes_prets_ms",ms(complete-click))
                    .put("premier_son_ms",first).put("audio_ms",Math.round(pcm.duration()))
                    .put("coupures",playback.gaps()).put("underruns_audio_track",playback.underruns()).put("pcm_frames",pcm.frames)
                    .put("rss_base_kio",memory.base).put("rss_pic_kio",memory.peak).put("thermique_debut",before).put("thermique_fin",thermal)
                    .put("graine_base",VoiceBench.SEED).put("apk_revision",new JSONObject(bench.readAsset("version.json")).optString("native"))
                    .put("corpus_sha256",digest(source)).put("plan_sha256",digest(String.join("\n",plan.stream().map(f->f.spoken).collect(java.util.stream.Collectors.toList()))))
                    .put("fichiers_modele_octets",engine.in.modelBytes).put("modele_id",engine.in.artifact);
                require(memory.peak>0&&(warm||row.getLong("chargement_ms")>0),"Ouverture ou RSS non mesuré.");
                row.put("wav_sha256",VoicePacks.sha256(new File(dest,"voix.wav"))).put("atlas_fenetres",atlas)
                    .put("verifications_levres",mouth(bench,take.segments,Math.round(pcm.duration())));
                VoiceBench.writeUtf8(new File(dest,"mesure.json"),row.toString(2));
                send("ESTELLE_AB_JSON "+row);
            }
        }
    }
    private int write(VoiceBench bench,File dir,String source,Hd.Synthesis take,boolean requireAtlas)throws Exception {
        var wave=take.pcm;
        require(Pcm.mono16Frames(wave.file,wave.rate)==wave.frames,"WAV incomplet.");
        var marks=new JSONArray();long t=0;
        for(Script.Segment s:take.segments){
            require(s.from==t&&s.speechEnd>s.from&&s.to>=s.speechEnd&&source.substring(s.start,s.end).equals(s.text),"Repères non alignés.");
            marks.put(new JSONObject().put("debut_ms",s.from).put("parole_fin_ms",s.speechEnd).put("fin_ms",s.to)
                .put("debut_source_utf16",s.start).put("fin_source_utf16",s.end));
            t=s.to;
        }
        require(t==Math.round(wave.duration()),"Dernier repère hors WAV.");
        var atlas=new AtlasPlan.Catalogue(new JSONObject(bench.readAsset("atlas/index.json")),s->Refs.parse(bench.readAsset("atlas/"+s)));
        var windows=new JSONArray();
        for(var w:atlas.compile(take.segments).windows){
            require(0<=w.from&&w.from<w.to&&w.to<=t,"Fenêtre Atlas hors WAV.");
            windows.put(new JSONObject().put("id",w.card.id).put("debut_ms",w.from).put("fin_ms",w.to));
        }
        require(!requireAtlas||windows.length()>0,"Repère Atlas de contrôle absent.");
        File wav=new File(dir,"voix.wav");
        Files.copy(wave.file.toPath(),wav.toPath(),StandardCopyOption.REPLACE_EXISTING);
        VoiceBench.writeUtf8(new File(dir,"source.txt"),source+"\n");
        VoiceBench.writeUtf8(new File(dir,"voix.srt"),Script.subtitles(Script.spokenSubtitleTimings(take.segments,1),false));
        VoiceBench.writeUtf8(new File(dir,"reperes.json"),new JSONObject().put("phrases",marks).put("atlas",windows).toString(2));
        return windows.length();
    }
    // A clock-window check, not acoustic alignment of phonemes.
    private int mouth(VoiceBench bench,List<Script.Segment> spans,long duration)throws Exception {
        var lips=new AichaMouth();var phones=new G2p(new JSONObject(bench.readAsset("g2p.json")));
        for(var s:spans)lips.add(phones.phrase(s.text,G2p.Profile.PIPER),s.from,s.speechEnd);
        for(var s:spans){
            boolean moving=false;
            for(int i=1;i<=9;i++)moving|=!rest(lips,s.from+(s.speechEnd-s.from)*i/10.);
            require(moving&&(s.to<=s.speechEnd||rest(lips,(s.to+s.speechEnd)/2.)),"Visèmes hors fenêtre de parole.");
        }
        require(rest(lips,-1)&&rest(lips,duration+1),"Visèmes hors WAV.");
        return spans.size();
    }
    private static boolean rest(AichaMouth lips,double t){return java.util.Arrays.equals(lips.atTime(t,1),AichaMotion.REST_MOUTH);
    }
    private static String digest(String s)throws Exception {
        var d=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)))d.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return d.toString();
    }
    private static long ms(long t){return t/1_000_000;}
    private static void require(boolean ok,String error)throws IOException {if(!ok)throw new IOException(error);}
    private void send(String line){Bundle b=new Bundle();b.putString("stream","\n"+line+"\n");sendStatus(1,b);}
}
