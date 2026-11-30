package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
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
                    long click=SystemClock.elapsedRealtime();
                    VoiceBench.Result r=bench.run(profile,VoiceBench.Sample.LONG,click,(done,total)->{
                        if(done%25==0)send("RECETTE_PROGRESS "+phase+" "+done+"/"+total);
                    });
                    validate(r.values,profile,i==1);
                    File copy=Library.dir(external,phase);
                    for(String name:new String[]{"mesure.json","source.txt","voix.wav","voix.srt","reperes.json"})
                        Files.copy(new File(r.directory,name).toPath(),new File(copy,name).toPath(),StandardCopyOption.REPLACE_EXISTING);
                    send("RECETTE_JSON "+phase+" "+r.values);
                    if(i==1){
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
    private void send(String text){Bundle state=new Bundle();state.putString("stream","\n"+text+"\n");sendStatus(1,state);}
    private static void require(boolean ok,String error){if(!ok)throw new AssertionError(error);}
}
