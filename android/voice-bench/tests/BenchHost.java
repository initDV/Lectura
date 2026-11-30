package io.github.initdv.lectura;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

public final class BenchHost {
    private static void require(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception {
        var lex=new JSONObject(Files.readString(new File("android/data/prononciation.json").toPath())).getJSONObject("fr");
        String[] lines=Files.readString(new File("android/voice-bench/assets/100-phrases.txt").toPath()).trim().split("\\R");
        String source=String.join(" ",lines);require(lines.length==100&&source.length()<SpeechPlan.MAX_TEXT);
        var plan=SpeechPlan.plan(source,"fr",lex,true);
        require(plan.size()==100);
        for(int i=0;i<lines.length;i++){
            var p=plan.get(i);require(p.original.text.equals(lines[i])&&!p.spoken.isEmpty()&&p.original.cursor.length==p.spoken.length());
        }
        for(int i:new int[]{0,3,4})require(plan.get(i).spoken.startsWith("À huit heures trente"));
        require(plan.get(5).spoken.contains("douze virgule cinq"));
        require(plan.get(7).spoken.contains("quatre-vingts pour cent")||plan.get(7).spoken.contains("quatre-vingt pour cent"));
        List<String> spoken=plan.stream().map(p->p.spoken).collect(java.util.stream.Collectors.toList());
        CountDownLatch both=new CountDownLatch(2);
        BenchParallel.Indexed generate=(text,i)->{
            both.countDown();if(!both.await(3,TimeUnit.SECONDS))throw new AssertionError("Pas de recouvrement des deux blocs");
            require(spoken.get(i).equals(text));return new float[]{i};
        };
        try(BenchParallel parallel=new BenchParallel(spoken,generate,generate)){
            for(int i=0;i<spoken.size();i++)require(Arrays.equals(parallel.generate(spoken.get(i)),new float[]{i}));
        }
        // PCM written in complete-span order; no header is required for a readable data prefix.
        File dir=Files.createTempDirectory("bench-test-").toFile();
        float[] samples=new float[2400];Arrays.fill(samples,.16f);
        int[] prefixes={0};long[] prev={0};
        try {
            var rendering=VoiceRender.render(dir,null,null,plan,24000,14,VoiceRender.Profile.ESTELLE,t->samples,(i,n)->{},(progress,frames)->{
                require(frames>prev[0]&&progress.length()==44+frames*2);prefixes[0]++;prev[0]=frames;
            });
            try(Pcm pcm=rendering.pcm){
                require(prefixes[0]==100&&prev[0]==pcm.frames&&Pcm.mono16Frames(pcm.file,24000)==prev[0]);
                require(rendering.segments.get(99).to==Math.round(pcm.duration()));
                var plain=VoiceRender.render(dir,null,null,SpeechPlan.plan(source,"fr",lex,true),24000,14,VoiceRender.Profile.ESTELLE,t->samples,(i,n)->{});
                try(Pcm same=plain.pcm){require(VoicePacks.sha256(same.file).equals(VoicePacks.sha256(pcm.file)));}
            }
            var audible=new BenchPlayback.Audibility(24000);byte[] quiet=new byte[192],loud=new byte[192];
            Arrays.fill(loud,(byte)1);audible.append(quiet,192);audible.append(loud,192);require(audible.frame==96);
        }finally{VoicePacks.erase(dir);}
        System.out.println("100 phrases et positions exactes, heures et décimales, 2 blocs simultanés ordonnés, WAV complet identique avec observateur, seuil PCM vérifié.");
    }
}
