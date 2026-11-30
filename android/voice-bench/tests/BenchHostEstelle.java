package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.json.JSONObject;

/** Real ONNX weights, common Java front end and final WAV; Linux CPU only, not Android. */
public final class BenchHostEstelle {
    static final class Engine implements AutoCloseable {
        private final Pocket pocket;
        private final Random random=new Random();
        Engine(File pack,File graph,VoiceBench.Profile profile)throws Exception {
            pocket=new Pocket(pack,profile.threads(),profile.threads(),profile.prepack(),false,random,graph);
        }
        float[] generate(String s,int i)throws Exception {
            try{random.setSeed(VoiceBench.SEED+i*1_000_003L);return pocket.generate(s);}
            catch(Exception e){throw new IOException("Phrase "+(i+1)+" : "+s+" : "+e.getMessage(),e);}
        }
        @Override public void close(){pocket.close();}
    }
    public static void main(String[] args)throws Exception {
        File pack=new File(args[0]),graph=args[1].equals("-")?null:new File(args[1]),dir=new File(args[3]);
        VoiceBench.Profile profile=VoiceBench.Profile.valueOf(args[2]);
        JSONObject lex=new JSONObject(Files.readString(Paths.get("android/data/prononciation.json"))).getJSONObject("fr");
        String source=String.join(" ",Files.readAllLines(Paths.get("android/voice-bench/assets/100-phrases.txt")));
        List<SpeechPlan.Fragment> plan=SpeechPlan.plan(source,"fr",lex,true);
        if(plan.size()!=100||plan.stream().anyMatch(f->f.spoken.isEmpty()))throw new IOException("Corpus incomplet.");
        List<String> phrases=new ArrayList<>();for(var f:plan)phrases.add(f.spoken);
        List<long[]> prefixes=new ArrayList<>();long loadStart=System.nanoTime();
        try(Engine first=new Engine(pack,graph,profile);Engine second=profile==VoiceBench.Profile.PARALLEL?new Engine(pack,graph,profile):null){
            long loaded=System.nanoTime();long[] ready={0};
            VoiceRender.Prefix count=(f,n)->{prefixes.add(new long[]{n,(System.nanoTime()-loaded)/1_000_000});ready[0]=n;};
            Hd.Synthesis out;
            if(second!=null){
                try(BenchParallel parallel=new BenchParallel(phrases,first::generate,second::generate)){
                    out=VoiceRender.render(dir,null,null,plan,24_000,14,VoiceRender.Profile.ESTELLE,parallel,(done,total)->{},count);
                }
            }else{
                int[] i={0};out=VoiceRender.render(dir,null,null,plan,24_000,14,VoiceRender.Profile.ESTELLE,s->first.generate(s,i[0]++),(done,total)->{},count);
            }
            long rendered=System.nanoTime();
            try(Pcm pcm=out.pcm){
                if(ready[0]!=pcm.frames||Pcm.mono16Frames(pcm.file,pcm.rate)!=pcm.frames||out.segments.get(99).to!=Math.round(pcm.duration()))
                    throw new IOException("WAV et repères divergents.");
                JSONObject measure=new JSONObject().put("profil",profile.name()).put("fils_par_graphe",profile.threads())
                    .put("architecture",System.getProperty("os.arch")).put("phrases",100).put("charge_ms",(loaded-loadStart)/1_000_000)
                    .put("generation_ms",(rendered-loaded)/1_000_000).put("audio_ms",Math.round(pcm.duration()))
                    .put("wav_sha256",VoicePacks.sha256(pcm.file));
                if(profile==VoiceBench.Profile.REFERENCE){
                    double at=prefixes.stream().filter(x->x[0]>=240_000).findFirst().orElseThrow()[1];
                    measure.put("simulation_depart_ms",at);long previous=0;int n=0;double wait=0;
                    for(long[] p:prefixes){if(p[1]>at){n++;wait+=p[1]-at;at=p[1];}at+=(p[0]-previous)/24.;previous=p[0];}
                    measure.put("simulation_attentes",n).put("simulation_attente_ms",Math.round(wait));
                }
                Files.writeString(new File(dir,profile.name()+".json").toPath(),measure.toString(2));
                System.out.printf(Locale.ROOT,"::notice title=Linux ARM64 %s::100 phrases, rendu %.2f s, chargement %.2f s, audio %.2f s%n",
                    profile,(rendered-loaded)/1e9,(loaded-loadStart)/1e9,pcm.duration()/1000.);
            }
        }
    }
}
