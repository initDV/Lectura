package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/** Host-only cold/resident measurements with the Android normalization and WAV assembler. */
public final class BenchHostRecette {
    static final Path CORPUS=Path.of("android/voice-bench/assets/100-phrases.txt");
    static final JSONObject LEX=Refs.object(Refs.parse(read(Path.of("android/data/prononciation.json"))),"fr");
    static final String SOURCE=String.join(" ",read(CORPUS).lines().toArray(String[]::new));
    static List<SpeechPlan.Fragment> plan()throws IOException {
        var plan=SpeechPlan.plan(SOURCE,"fr",LEX,true);
        if(plan.size()!=100||plan.stream().anyMatch(f->f.spoken.isEmpty()))throw new IOException("100 fragments parlés requis.");
        return plan;
    }
    static String read(Path path){try{return Files.readString(path);}catch(IOException e){throw new IllegalStateException(path.toString(),e);}}
    static void writePlan(Path path)throws Exception {
        var rows=new JSONArray();
        for(var f:plan())rows.put(new JSONObject().put("texte",f.original.text).put("parle",f.spoken)
            .put("debut_source_utf16",f.original.start).put("fin_source_utf16",f.original.end));
        Files.writeString(path,rows.toString(2)+"\n");
    }
    public static void main(String[] args)throws Exception {
        if(args[0].equals("plan")){writePlan(Path.of(args[1]));return;}
        String name=args[0];Path out=Files.createDirectories(Path.of(args[1]));
        int threads;boolean rust=name.equals("RUST");
        long click=System.nanoTime();
        var profile=rust?null:VoiceBench.Profile.valueOf(name);
        try(var memory=new VoiceBench.PeakRss();
            Rust rustEngine=rust?new Rust(Path.of(args[2]),Path.of(args[3]),Path.of(args[4]),out):null;
            BenchHostEstelle.Engine one=rust?null:new BenchHostEstelle.Engine(new File(args[2]),graph(args[3]),profile);
            BenchHostEstelle.Engine two=profile==VoiceBench.Profile.PARALLEL?new BenchHostEstelle.Engine(new File(args[2]),null,profile):null){
            long load=ms(System.nanoTime()-click);
            threads=rust?Integer.parseInt(System.getenv().getOrDefault("RAYON_NUM_THREADS","4")):profile.threads();
            for(int phase=0;phase<2;phase++){
                if(phase==1)click=System.nanoTime();
                long start=System.nanoTime();
                var fragments=plan();Hd.Synthesis render;
                if(two!=null){
                    List<String> phrases=new ArrayList<>();for(var f:fragments)phrases.add(f.spoken);
                    try(var blocks=new BenchParallel(phrases,one::generate,two::generate)){
                        render=VoiceRender.render(out.toFile(),null,null,fragments,24_000,Script.VOICE_CPS,VoiceRender.Profile.ESTELLE,blocks,(a,b)->{});
                    }
                }else{
                    int[] i={0};
                    render=VoiceRender.render(out.toFile(),null,null,fragments,24_000,Script.VOICE_CPS,VoiceRender.Profile.ESTELLE,
                        rust?rustEngine::generate:s->one.generate(s,i[0]++),(a,b)->{});
                }
                long ready=System.nanoTime(),generation=ms(ready-start);
                // Independent phase RSS snapshots in addition to the process' cumulative high-water mark below.
                try(Pcm pcm=render.pcm){
                    if(Pcm.mono16Frames(pcm.file,24_000)!=pcm.frames||render.segments.size()!=100||render.segments.get(99).to!=Math.round(pcm.duration()))
                        throw new IOException("WAV ou repères invalides.");
                    Path dir=Files.createDirectories(out.resolve(phase==0?"froid":"chaud"));
                    Path wav=dir.resolve("voix.wav");Files.copy(pcm.file.toPath(),wav);
                    Files.writeString(dir.resolve("source.txt"),SOURCE+"\n");
                    Files.writeString(dir.resolve("voix.srt"),Script.subtitles(Script.spokenSubtitleTimings(render.segments,1),false));
                    var marks=new JSONArray();
                    for(Script.Segment s:render.segments)marks.put(new JSONObject().put("debut_ms",s.from).put("parole_fin_ms",s.speechEnd)
                        .put("fin_ms",s.to).put("debut_source_utf16",s.start).put("fin_source_utf16",s.end));
                    Files.writeString(dir.resolve("reperes.json"),new JSONObject().put("phrases",marks).toString(2)+"\n");
                    var row=new JSONObject().put("profil",name).put("phase",dir.getFileName().toString()).put("phrases",100)
                        .put("architecture",System.getProperty("os.arch")).put("threads_par_graphe",threads)
                        .put("chargement_ms",phase==0?load:0).put("generation_ms",generation).put("wav_pret_ms",ms(ready-click))
                        .put("audio_ms",Math.round(pcm.duration())).put("taux_hz",24_000).put("wav_sha256",VoicePacks.sha256(wav.toFile()))
                        .put("rss_pic_java_cumule_kio",memory.peak);
                    if(rust)row.put("rss_pic_serveur_cumule_kio",rustEngine.highWater());
                    Files.writeString(dir.resolve("mesure.json"),row.toString(2)+"\n");
                    System.out.println("::notice title=Hôte 100 "+name+" "+dir.getFileName()+"::"+row);
                }
            }
        }
    }
    private static File graph(String p){return p.equals("-")?null:new File(p);}
    private static long ms(long ns){return TimeUnit.NANOSECONDS.toMillis(ns);}

    private static final class Rust implements AutoCloseable {
        private static final String BASE="http://127.0.0.1:8765";
        private final Process child;
        Rust(Path binary,Path config,Path voice,Path out)throws Exception{
            child=new ProcessBuilder(binary.toString(),"serve","--host","127.0.0.1","--port","8765","--config",config.toString(),"--default-voice",voice.toString())
                .redirectErrorStream(true).redirectOutput(out.resolve("rust.log").toFile()).start();
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(60);
            try{
                while(System.nanoTime()<deadline&&child.isAlive()){
                    HttpURLConnection c=connection("/health");
                    try{if(c.getResponseCode()==200)return;}
                    catch(IOException waiting){/* Listen socket not yet open. */}
                    finally{c.disconnect();}
                    Thread.sleep(50);
                }
                throw new IOException("Pocket TTS Rust n’est pas prêt ; "+read(out.resolve("rust.log")));
            }catch(Exception e){close();throw e;}
        }
        private static HttpURLConnection connection(String path)throws IOException {
            HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection(Proxy.NO_PROXY);
            c.setConnectTimeout(250);c.setReadTimeout(30_000);return c;
        }
        long highWater()throws IOException {
            for(String line:Files.readAllLines(Path.of("/proc",Long.toString(child.pid()),"status")))
                if(line.startsWith("VmHWM:"))return Long.parseLong(line.trim().split("\\s+")[1]);
            throw new IOException("RSS du serveur Rust indisponible.");
        }
        float[] generate(String text)throws Exception {
            HttpURLConnection c=connection("/tts");c.setRequestMethod("POST");c.setDoOutput(true);
            byte[] request=("text="+URLEncoder.encode(text,StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
            c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.setFixedLengthStreamingMode(request.length);
            try{
                try(var body=c.getOutputStream()){body.write(request);}
                if(c.getResponseCode()!=200)throw new IOException("Rust /tts : HTTP "+c.getResponseCode());
                try(var in=c.getInputStream()){
                    // Server writes a fixed 44-byte mono PCM16 WAV header with a placeholder length.
                    byte[] frame=in.readNBytes(44+24_000*2*91);
                    var pcm=ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN);
                    if(frame.length<44+2*24_000/5||(frame.length&1)!=0||pcm.getInt(0)!=0x46464952||pcm.getInt(8)!=0x45564157
                        ||pcm.getShort(20)!=1||pcm.getShort(22)!=1||pcm.getInt(24)!=24_000||pcm.getShort(34)!=16||pcm.getInt(36)!=0x61746164)
                        throw new IOException("Trame WAV Rust inattendue.");
                    int end=frame.length-2*24_000/5; // Known 200 ms of server padding, not part of the spoken fragment.
                    pcm.position(end);while(pcm.remaining()>=2)if(pcm.getShort()!=0)throw new IOException("Fin du flux Rust incomplète.");
                    float[] audio=new float[(end-44)/2];pcm.position(44);
                    for(int i=0;i<audio.length;i++)audio[i]=pcm.getShort()/32767f;
                    return audio;
                }
            }finally{c.disconnect();}
        }
        @Override public void close(){child.destroy();try{if(!child.waitFor(3,TimeUnit.SECONDS))child.destroyForcibly();}
            catch(InterruptedException e){child.destroyForcibly();Thread.currentThread().interrupt();}}
    }
}
