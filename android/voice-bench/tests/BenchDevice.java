package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** x86_64 smoke checks, never a replacement for the physical ARM64 runs. */
public final class BenchDevice extends Instrumentation {
    private Bundle arguments;
    @Override public void onCreate(Bundle args){super.onCreate(args);arguments=args;start();}
    @Override public void onStart(){
        Context app=getTargetContext();Bundle status=new Bundle();boolean ok=false;
        try(VoiceBench bench=new VoiceBench(app)){
            String mode=arguments.getString("mode","smoke");
            File external=app.getExternalMediaDirs()[0];
            if(mode.equals("install")){
                for(var p:new VoiceBench.Profile[]{VoiceBench.Profile.REFERENCE,VoiceBench.Profile.KOKORO,VoiceBench.Profile.PIPER}){
                    bench.install(p,(done,total)->{});require(bench.installed(p),"Installation "+p);
                    send("Pack installé · "+p);
                }
                File int8=new File(external,"Estelle-banc-int8.zip");
                try(var in=Files.newInputStream(int8.toPath())){bench.install(BenchPacks.Kind.INT8,in);}
                require(bench.installed(VoiceBench.Profile.INT8),"INT8 indisponible");int8.delete();
            }else {
                require(bench.offline(),"Réseau encore actif");
                // Refuse a nonexistent model inside the real JNI library, not a mock voice.
                try(BenchPhonon unused=new BenchPhonon(new File(bench.root,"absent"))){throw new AssertionError("Checkpoint absent accepté");}
                catch(IOException e){require(e.getMessage()!=null&&e.getMessage().contains("config.json"),"JNI Gradium : "+e);}
                if(mode.equals("ui")){
                    Intent intro=new Intent(app,VoiceBenchActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    Activity activity=startActivitySync(intro);require(activity instanceof VoiceBenchActivity,"Écran du banc indisponible");
                    runOnMainSync(activity::finish);
                }else{
                    VoiceBench.Profile p=VoiceBench.Profile.valueOf(arguments.getString("profil","REFERENCE"));
                    VoiceBench.Sample sample=VoiceBench.Sample.valueOf(arguments.getString("corpus","DICTION"));
                    VoiceBench.Result r=bench.run(p,sample,SystemClock.elapsedRealtime(),(done,total)->{});
                    require(r.values.getInt("phrases")==sample.count&&r.values.getLong("chargement_ms")>=0,"Mesure incomplète");
                    require(r.values.getLong("premier_son_ms")>0&&r.values.getLong("wav_pret_ms")>0,"Sortie audio non mesurée");
                    if(p!=VoiceBench.Profile.PROGRESSIVE)require(r.values.getLong("premier_son_ms")>=r.values.getLong("wav_pret_ms"),"Lecture partie avant le WAV entier");
                    boolean video=arguments.getBoolean("mp4",false)||"true".equals(arguments.getString("mp4"));
                    if(video){bench.closeEngine();send(BenchVideo.make(r.directory,app.getCacheDir()));}
                    File summary=Library.dir(external,p.name());
                    for(String name:new String[]{"mesure.json","voix.wav","voix.srt","reperes.json","temoin.mp4","temoin-video.txt"}){
                        File f=new File(r.directory,name);if(f.isFile())Files.copy(f.toPath(),new File(summary,name).toPath(),StandardCopyOption.REPLACE_EXISTING);
                    }
                    send(r.values.toString());
                }
            }
            ok=true;status.putString("stream","\nBANC_OK "+mode+"\n");
        }catch(Throwable e){status.putString("stream","\nBANC_ERROR "+android.util.Log.getStackTraceString(e)+"\n");}
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,status);
    }
    private void send(String text){Bundle status=new Bundle();status.putString("stream","\n"+text+"\n");sendStatus(1,status);}
    private static void require(boolean ok,String why){if(!ok)throw new AssertionError(why);}
}
