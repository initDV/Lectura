package io.github.initdv.lectura;

import android.app.ActivityManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.json.JSONArray;
import org.json.JSONObject;

/** Shared by the separate APK's controls and Android instrumentation. No render/phrase cache. */
final class VoiceBench implements AutoCloseable {
    static final long SEED=84_973_151L;
    static final long MIB=1024*1024L;
    enum Profile {
        REFERENCE("Estelle · ONNX actuel", "estelle"),
        PREPACK("Estelle · poids réorganisés", "estelle"),
        THREADS("Estelle · deux fils", "estelle"),
        TUNED("Estelle · poids réorganisés + deux fils", "estelle"),
        INT8("Estelle · deux fils + réorganisation + INT8", "estelle"),
        PARALLEL("Estelle · deux moteurs, blocs de 4", "estelle"),
        PROGRESSIVE("Estelle · progressif (10 s d’avance)", "estelle"),
        PIPER("Piper · Siwis douce", "siwis"),
        KOKORO("Kokoro-82M INT8 · Siwis", "kokoro-siwis"),
        PHONON("Phonon 40M français Q8 · voix par défaut", "phonon");
        final String title,model;
        Profile(String title,String model){this.title=title;this.model=model;}
        @Override public String toString(){return title;}
        boolean prepack(){return this==PREPACK||this==TUNED||this==INT8;}
        int threads(){return this==PARALLEL?Math.max(1,Pocket.defaultThreads()/2):
            this==THREADS||this==TUNED||this==INT8?Math.min(2,Pocket.defaultThreads()):Pocket.defaultThreads();}
    }
    enum Sample {
        LONG("100 phrases",100), DICTION("Diction · 12 phrases",12);
        final String title;final int count;
        Sample(String title,int count){this.title=title;this.count=count;}
        @Override public String toString(){return title;}
    }
    static final class Result {
        final File directory; final JSONObject values;
        Result(File directory,JSONObject values){this.directory=directory;this.values=values;}
        File wav(){return new File(directory,"voix.wav");}
        String message(){
            JSONObject r=values;
            return r.optString("nom")+" · "+r.optString("corpus")+" · "+(r.optBoolean("modele_deja_charge")?"chaud":"froid")
                +"\nPremier son : "+seconds(r.optLong("premier_son_ms"))+" · WAV + repères : "+seconds(r.optLong("wav_pret_ms"))
                +"\nGénération : "+seconds(r.optLong("generation_ms"))+" · Audio : "+seconds(r.optLong("audio_ms"))
                +"\nChargement : "+seconds(r.optLong("chargement_ms"))+" · RSS échantillonné : "+r.optLong("rss_pic_kio")/1024+" Mio"
                +"\nAttentes de synthèse : "+r.optInt("coupures")+" ("+seconds(r.optLong("attente_ms"))+") · Atlas : "+r.optInt("atlas_fenetres")+" repères";
        }
        private static String seconds(long ms){return String.format(Locale.FRANCE,"%.2f s",ms/1000.);}
    }
    final Context context;
    final File root,models,results;
    private final Hd packs;
    private final JSONObject lex;
    private final G2p g2p;
    private Session active;
    private AtlasPlan.Catalogue atlas;
    VoiceBench(Context context){
        this.context=context.getApplicationContext();root=Library.dir(this.context.getFilesDir(),"banc");
        models=Library.dir(this.context.getFilesDir(),"models");results=Library.dir(root,"resultats");
        packs=new Hd(this.context,this::json);lex=Refs.object(json("prononciation.json"),"fr");g2p=new G2p(json("g2p.json"));
    }
    String readAsset(String path){
        try(InputStream in=context.getAssets().open(path)){return new String(Refs.read(in,4_000_000),StandardCharsets.UTF_8);}
        catch(IOException e){throw new IllegalStateException(path,e);}
    }
    private JSONObject json(String path){return Refs.parse(readAsset(path));}
    String text(Sample sample){
        String[] lines=readAsset("100-phrases.txt").trim().split("\\R");
        if(lines.length!=100)throw new IllegalStateException("Corpus incomplet.");
        return String.join(" ",Arrays.copyOf(lines,sample.count));
    }
    private List<SpeechPlan.Fragment> plan(String text,Sample sample)throws IOException {
        List<SpeechPlan.Fragment> plan=SpeechPlan.plan(text,"fr",lex,true);
        if(plan.size()!=sample.count||plan.stream().anyMatch(f->f.spoken.isEmpty()))throw new IOException("Corpus : le découpage n’a pas produit "+sample.count+" phrases.");
        return plan;
    }
    boolean offline(){
        ConnectivityManager manager=context.getSystemService(ConnectivityManager.class);
        return Settings.Global.getInt(context.getContentResolver(),Settings.Global.AIRPLANE_MODE_ON,0)==1
            &&manager!=null&&manager.getActiveNetwork()==null;
    }
    boolean installed(Profile p){
        try{
            if(p==Profile.PHONON){BenchPacks.installed(root,BenchPacks.Kind.PHONON);return true;}
            if(p==Profile.INT8)BenchPacks.installed(root,BenchPacks.Kind.INT8);
            return packs.installed(packs.voice(p.model));
        }catch(Exception e){return false;}
    }
    void install(Profile p,Hd.Progress progress)throws IOException {
        if(p==Profile.PHONON)throw new IOException("Importe le ZIP Phonon que tu as préparé depuis le modèle officiel.");
        closeEngine();packs.download(p.model,progress);
    }
    void install(BenchPacks.Kind kind,InputStream src)throws Exception {closeEngine();BenchPacks.install(root,kind,src);}
    boolean warm(Profile p){return active!=null&&active.profile==p;}
    void closeEngine(){if(active!=null){active.close();active=null;}}
    @Override public void close(){closeEngine();packs.close();}
    private Session load(Profile p)throws Exception {
        if(p==Profile.PARALLEL){
            ActivityManager.MemoryInfo ram=new ActivityManager.MemoryInfo();context.getSystemService(ActivityManager.class).getMemoryInfo(ram);
            if(ram.lowMemory||ram.availMem<2*MIB*1024)throw new IOException("Essai parallèle refusé : il faut au moins 2 Gio de RAM actuellement disponible pour les deux moteurs.");
        }
        return new Session(p);
    }
    private final class Session implements AutoCloseable {
        final Profile profile;
        Pocket one,two;BenchPhonon phonon;Hd.Ort piper;Kokoro kokoro;
        JSONObject voice,config;
        int rate=24_000;long weightBytes;
        final Random first=new Random(),second=new Random();
        Session(Profile p)throws Exception {
            profile=p;
            try{
                if(p==Profile.PHONON){
                    File dir=BenchPacks.directory(root,BenchPacks.Kind.PHONON);phonon=new BenchPhonon(dir);weightBytes=bytes(dir);
                }else if(p==Profile.PIPER){
                    voice=packs.voice(p.model);String model=voice.optString("modele");
                    File graph=new File(models,model+".onnx"),cfg=new File(models,model+".onnx.json");
                    config=Library.readJson(cfg);rate=Refs.object(config,"audio").optInt("sample_rate",22050);
                    piper=new Hd.Ort(graph);weightBytes=graph.length()+cfg.length();
                }else if(p==Profile.KOKORO){
                    File dir=new VoicePacks(models).path(VoicePacks.KOKORO);kokoro=new Kokoro(dir,g2p);rate=kokoro.rate;weightBytes=bytes(dir);
                }else{
                    File dir=new VoicePacks(models).path(VoicePacks.ESTELLE);
                    File main=p==Profile.INT8?new File(BenchPacks.directory(root,BenchPacks.Kind.INT8),"flow_lm_main.onnx"):null;
                    one=new Pocket(dir,p.threads(),p.threads(),p.prepack(),false,first,main);
                    if(p==Profile.PARALLEL)two=new Pocket(dir,p.threads(),p.threads(),p.prepack(),false,second);
                    weightBytes=bytes(dir)+(main==null?0:main.length()-new File(dir,"models/flow_lm_main.onnx").length());
                }
            }catch(Exception|LinkageError e){close();throw e;}
        }
        VoiceRender.Profile sound(){return piper!=null?VoiceRender.Profile.SIWIS:
            kokoro!=null||phonon!=null?VoiceRender.Profile.PACK:VoiceRender.Profile.ESTELLE;}
        float[] generate(String text,int i)throws Exception {
            long seed=SEED+i*1_000_003L;
            if(piper!=null)return Hd.generatePiper(piper,g2p,voice,config,text);
            if(kokoro!=null)return kokoro.generate(text);
            if(phonon!=null)return phonon.generate(text,seed);
            first.setSeed(seed);return one.generate(text);
        }
        float[] second(String text,int i)throws Exception {second.setSeed(SEED+i*1_000_003L);return two.generate(text);}
        @Override public void close(){OrtLocal.dispose(two);OrtLocal.dispose(one);OrtLocal.dispose(phonon);OrtLocal.dispose(kokoro);OrtLocal.dispose(piper);}
    }
    Result run(Profile profile,Sample sample,long click,Hd.Progress progress)throws Exception {
        if(!offline())throw new IOException("Active le mode avion et coupe aussi le Wi-Fi avant de lancer la mesure.");
        if(!installed(profile))throw new IOException("Voix manquante. Installe les fichiers requis avant de passer en mode avion.");
        // Release the previous profile before loading another. Closing it is not model load time.
        boolean warm=warm(profile);if(!warm)closeEngine();
        int thermalStart=thermal();Result result;
        try(PeakRss memory=new PeakRss()){
            long loadStart=SystemClock.elapsedRealtime();if(!warm)active=load(profile);
            long loaded=SystemClock.elapsedRealtime();Pcm.interrupted();
            long generationStart=SystemClock.elapsedRealtime();String source=text(sample);List<SpeechPlan.Fragment> plan=plan(source,sample);
            int rate=active.rate,threads=profile==Profile.PIPER?1:profile==Profile.KOKORO?Math.min(3,Runtime.getRuntime().availableProcessors()):
                profile==Profile.PHONON?BenchPhonon.THREADS:profile.threads();
            boolean progressive=profile==Profile.PROGRESSIVE;
            Hd.Synthesis take=null;
            try(BenchPlayback audio=new BenchPlayback(click,rate,progressive,sample==Sample.DICTION)){
                try{
                    take=render(profile,plan,progress,audio,progressive);
                    long ready=SystemClock.elapsedRealtime();
                    // No playback of a full-mode run before the complete WAV and in-memory marks.
                    audio.finish(take.pcm);memory.stop();int thermalEnd=thermal();
                    audio.await();if(!offline())throw new IOException("Le réseau a été réactivé pendant l’essai ; mesure écartée.");
                    Pcm.interrupted();
                    JSONObject r=new JSONObject().put("format",1).put("profil",profile.name()).put("nom",profile.title)
                        .put("corpus",sample.title).put("phrases",sample.count).put("modele_deja_charge",warm).put("avion",true)
                        .put("corpus_sha256",hex(source.getBytes(StandardCharsets.UTF_8))).put("graine_estelle_phonon",SEED)
                        .put("revision_apk",json("version.json").optString("native")).put("appareil",Build.MANUFACTURER+" "+Build.MODEL)
                        .put("android_api",Build.VERSION.SDK_INT).put("abi",Build.SUPPORTED_ABIS[0]).put("date_epoch_ms",System.currentTimeMillis())
                        .put("threads_par_graphe",threads).put("prepack",profile.prepack()).put("taux_hz",rate).put("pcm_frames",take.pcm.frames)
                        .put("chargement_ms",warm?0:loaded-loadStart).put("generation_ms",ready-generationStart)
                        .put("wav_pret_ms",ready-click).put("premier_son_ms",audio.first()).put("audio_ms",Math.round(take.pcm.duration()))
                        .put("coupures",audio.gaps()).put("attente_ms",audio.waits()).put("underruns_audio_track",audio.underruns())
                        .put("rss_base_kio",memory.base).put("rss_pic_kio",memory.peak).put("thermique_debut",thermalStart).put("thermique_fin",thermalEnd)
                        .put("apk_octets",new File(context.getPackageCodePath()).length()).put("fichiers_modele_octets",active.weightBytes)
                        .put("modele_id",modelId(profile));
                    result=save(profile,sample,source,take,r);
                }finally{
                    audio.close();if(take!=null)take.pcm.close();
                }
            }
        }catch(Exception|LinkageError e){closeEngine();throw e;}
        return result;
    }
    private Hd.Synthesis render(Profile p,List<SpeechPlan.Fragment> plan,Hd.Progress progress,BenchPlayback audio,boolean progressive)throws Exception {
        if(p==Profile.PARALLEL){
            List<String> phrases=new ArrayList<>();for(var f:plan)phrases.add(f.spoken);
            try(BenchParallel parallel=new BenchParallel(phrases,active::generate,active::second)){
                return VoiceRender.render(context.getCacheDir(),null,null,plan,active.rate,Script.VOICE_CPS,active.sound(),parallel,progress);
            }
        }
        int[] index={0};
        return VoiceRender.render(context.getCacheDir(),null,null,plan,active.rate,Script.VOICE_CPS,active.sound(),text->{
            int i=index[0]++;try{return active.generate(text,i);}catch(Exception e){
                Pcm.interrupted();throw new IOException("Phrase "+(i+1)+" : "+e.getMessage(),e);
            }
        },progress,progressive?audio:null);
    }
    private String modelId(Profile p)throws Exception {
        if(p==Profile.PHONON||p==Profile.INT8){
            BenchPacks.Kind kind=p==Profile.PHONON?BenchPacks.Kind.PHONON:BenchPacks.Kind.INT8;
            return BenchPacks.installed(root,kind).getJSONObject("sha256").getString(p==Profile.PHONON?"model.q8.gguf":"flow_lm_main.onnx");
        }
        if(p==Profile.PIPER)return VoicePacks.sha256(new File(models,"siwis.onnx"));
        return (p==Profile.KOKORO?VoicePacks.KOKORO:VoicePacks.ESTELLE).sha;
    }
    private Result save(Profile p,Sample sample,String source,Hd.Synthesis take,JSONObject r)throws Exception {
        Pcm wave=take.pcm;long start=SystemClock.elapsedRealtime();
        if(Pcm.mono16Frames(wave.file,wave.rate)!=wave.frames||take.segments.size()!=sample.count)throw new IOException("WAV ou nombre de repères incorrect.");
        JSONArray spans=new JSONArray();long time=0;
        for(var segment:take.segments){
            Pcm.interrupted();
            if(segment.from!=time||segment.speechEnd<=segment.from||segment.to<segment.speechEnd||!source.substring(segment.start,segment.end).equals(segment.text))
                throw new IOException("Repères non alignés sur le texte ou le WAV.");
            time=segment.to;
            spans.put(new JSONObject().put("debut_ms",segment.from).put("parole_fin_ms",segment.speechEnd).put("fin_ms",segment.to)
                .put("debut_source_utf16",segment.start).put("fin_source_utf16",segment.end));
        }
        if(time!=Math.round(wave.duration()))throw new IOException("Le dernier repère ne correspond pas à la fin audio.");
        List<Script.Segment> cues=Script.spokenSubtitleTimings(take.segments,1);
        if(cues.size()!=sample.count||cues.get(cues.size()-1).to>time)throw new IOException("Sous-titres hors horloge audio.");
        if(atlas==null)atlas=new AtlasPlan.Catalogue(json("atlas/index.json"),name->json("atlas/"+name));
        AtlasPlan scene=atlas.compile(take.segments);
        if(scene.windows.stream().noneMatch(w->w.card.id.contains("prisme")))throw new IOException("Repère Atlas du prisme absent.");
        JSONArray drawings=new JSONArray();
        for(var w:scene.windows){
            if(w.from<0||w.to>time||w.from>=w.to)throw new IOException("Repère Atlas hors horloge audio.");
            drawings.put(new JSONObject().put("id",w.card.id).put("debut_ms",w.from).put("fin_ms",w.to));
        }
        r.put("atlas_fenetres",drawings.length()).put("controle_reperes_ms",SystemClock.elapsedRealtime()-start);
        File staged=Files.createTempDirectory(results.toPath(),"en-cours-").toFile();
        try{
            Files.copy(wave.file.toPath(),new File(staged,"voix.wav").toPath());
            r.put("wav_sha256",VoicePacks.sha256(new File(staged,"voix.wav")));
            writeUtf8(new File(staged,"source.txt"),source+"\n");
            writeUtf8(new File(staged,"voix.srt"),Script.subtitles(cues,false));
            writeUtf8(new File(staged,"reperes.json"),new JSONObject().put("phrases",spans).put("atlas",drawings).toString(2));
            writeUtf8(new File(staged,"mesure.json"),r.toString(2));
            Pcm.interrupted();
            File target=new File(results,p.name().toLowerCase(Locale.ROOT)+"-"+sample.name().toLowerCase(Locale.ROOT));
            VoicePacks.erase(target);Files.move(staged.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE);
            writeUtf8(new File(root,"mesures.jsonl"),r+"\n",java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.APPEND);
            return new Result(target,r);
        }finally{VoicePacks.erase(staged);}
    }
    static void writeUtf8(File file,String text,java.nio.file.OpenOption... options)throws IOException {
        Files.write(file.toPath(),text.getBytes(StandardCharsets.UTF_8),options);
    }
    private int thermal(){PowerManager power=context.getSystemService(PowerManager.class);return power==null?-1:power.getCurrentThermalStatus();}
    private static String hex(byte[] data)throws Exception {
        StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
    }
    private static long bytes(File f){File[] children=f.listFiles();if(children==null)return f.length();long n=0;for(File child:children)n+=bytes(child);return n;}
    static final class PeakRss implements AutoCloseable {
        final long base=rss();volatile long peak=base;private final Thread thread;
        PeakRss(){
            thread=new Thread(()->{
                try{while(!Thread.currentThread().isInterrupted()){peak=Math.max(peak,rss());Thread.sleep(500);}}
                catch(InterruptedException e){Thread.currentThread().interrupt();}
            },"Banc-memoire");thread.start();
        }
        private static long rss(){
            try(BufferedReader status=Files.newBufferedReader(Paths.get("/proc/self/status"))){
                for(String line;(line=status.readLine())!=null;)if(line.startsWith("VmRSS:"))return Long.parseLong(line.trim().split("\\s+")[1]);
            }catch(IOException|RuntimeException ignored){}return -1;
        }
        void stop(){close();peak=Math.max(peak,rss());}
        @Override public void close(){
            thread.interrupt();boolean interrupted=false;while(thread.isAlive())try{thread.join();}catch(InterruptedException e){interrupted=true;}
            if(interrupted)Thread.currentThread().interrupt();
        }
    }
}
