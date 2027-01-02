package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.widget.Switch;
import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static io.github.initdv.lectura.DeviceChecks.require;

/** Exercises the app's settings, prepared-prefix path and usable final PCM against real installed Estelle. */
final class ProgressiveOptionChecks {
    private static final String OPTION="android.voice.progressive";
    static File inputs(Context ctx){return new File(ctx.getExternalMediaDirs()[0],"lecture-option");}
    static String install(Context ctx)throws Exception {
        File dir=inputs(ctx),models=Library.dir(ctx.getFilesDir(),"models");
        File archive=new File(dir,"estelle.zip");
        // Feed the same public verified input to the app's ordinary installation path, without a network dependency in the VM.
        require(offline(ctx),"Réseau actif pendant l'installation de la fixture locale");
        Files.copy(archive.toPath(),new VoicePacks(models).partial(VoicePacks.ESTELLE).toPath(),StandardCopyOption.REPLACE_EXISTING);
        Files.delete(archive.toPath());
        try(Hd hd=new Hd(new Refs(ctx))){
            hd.download("estelle",(done,total)->{});
            require(hd.installed(hd.voice("estelle"))&&!hd.int8Installed(),"Estelle standard absente ou variante activée implicitement");
        }
        return "archive Estelle officielle installée et vérifiée hors réseau ; aucune variante importée";
    }
    static String run(DeviceChecks checks,Context ctx)throws Exception {
        require(offline(ctx),"Réseau actif pendant la recette de lecture");
        File dir=inputs(ctx);String source=String.join("\n",Files.readAllLines(new File(dir,"long.txt").toPath()));
        MainActivity a=checks.openResumed(ctx);
        try {
            checks.main(()->{a.dismiss();a.db.set("tutorielVu",true);a.db.set("langue","fr");a.db.set("modeAtlas",true);a.go("reglages");});
            checks.main(()->{
                Switch toggle=toggle(a);require(!toggle.isChecked()&&!a.progressiveEnabled(),"Interrupteur actif par défaut");
                toggle.performClick();require(toggle.isChecked()&&a.progressiveEnabled(),"Impossible d'activer le progressif");
                a.go("scene");a.go("reglages");
                require(toggle(a).isChecked()&&new Library(a.refs).settings.optBoolean(ProgressivePlayback.SETTING),"Préférence non mémorisée");
            });
            checks.progress("LECTURA_ETAPE import explicite INT8");
            importThroughPicker(checks,a,new File(dir,"Estelle-banc-int8.zip"));
            checks.waitFor("La variante INT8 du ZIP n'a pas été installée",()->a.int8Task==null&&a.hd.int8Installed(),30000);
            require(EstelleVariant.GRAPH_SHA.equals(VoicePacks.sha256(new EstelleVariant(new File(ctx.getFilesDir(),"models")).graph)),"Graphe différent du bench");
            boolean rejected=false;try(InputStream invalid=new java.io.ByteArrayInputStream(new byte[]{1,2,3})){
                a.queue.submit(()->{a.hd.importInt8(invalid);return null;}).get();
            }catch(java.util.concurrent.ExecutionException e){rejected=e.getCause() instanceof java.io.IOException;}
            require(rejected&&a.hd.int8Installed(),"Un import erroné a changé la variante active");
            checks.progress("LECTURA_ETAPE départ progressif attendu");
            long start=SystemClock.elapsedRealtime();
            checks.main(()->{openProject(a,source);a.scene.launch.performClick();});
            checks.waitFor("Pas d’articulation sur le son progressif avant le fichier complet",()->{
                Reading r=a.reading;
                if(r==null||!r.playing||!r.rendering())return false;
                double t=r.time();return t>160&&StoryChecks.opening(r,t)>.16;
            },45000);
            long early=SystemClock.elapsedRealtime()-start;
            final Reading[] active=new Reading[1];double[] mouth=new double[2];
            checks.main(()->{
                Reading r=a.reading;active[0]=r;
                require(r.timeline.parts.size()<36&&r.chars(r.time())<source.length()&&r.atlas!=null&&r.aicha!=null&&r.aicha.motions!=null,"Scène ou repères anticipés non calés");
                require(!a.scene.next5.isEnabled()&&!a.scene.projectSpeedSeek.isEnabled(),"Recherche ou vitesse permise sur un préfixe incomplet");
                for(double t=40;t<r.timeline.parts.get(0).speechEnd-40;t+=20){
                    double opening=StoryChecks.opening(r,t);
                    if(opening>mouth[1]){mouth[0]=t;mouth[1]=opening;}
                }
                require(mouth[1]>.25,"Préfixe Estelle sans ouverture mesurable");
                gain(a,150);require(r.stream.estelleGain()==1.5f&&r.playing,"Gain Estelle lors du préfixe");
                a.muted=true;a.adjustVolume();require(r.mute&&r.playing,"Couper le son du préfixe sans pauser");
                a.muted=false;a.adjustVolume();require(!r.mute,"Rétablir le son du préfixe");
                a.flushSceneSettings();require(new Library(a.refs).settings.optInt(EstelleGain.SETTING)==150,"Gain non mémorisé");
                a.framing();View blocked=DeviceChecks.named(a.modal,a.t("android.video.waitAudio"));
                require(blocked!=null&&!blocked.isEnabled(),"Scène doit attendre le WAV complet avant la vidéo");
                a.dismiss();a.record();require(!a.exports.busy(),"Le raccourci vidéo doit aussi attendre le WAV complet");
                a.scene.launch.performClick();require(!r.playing,"Commande Pause inopérante pendant le rendu");
            });
            checks.progress("LECTURA_ETAPE pause gardée pendant le rendu");
            checks.waitFor("Le WAV final n'a pas été adopté",()->a.reading==active[0]&&a.reading.pcm!=null,155000);
            File wav=active[0].pcm.file;String digest=VoicePacks.sha256(wav);double media=active[0].mediaDuration;
            String srt=Script.subtitles(Script.spokenSubtitleTimings(active[0].timeline.parts,1),false);
            checks.main(()->{
                Reading r=a.reading;
                require(!r.playing,"La finalisation a relancé la lecture");
                require(r.time()<2000,"La finalisation a déplacé la lecture : "+r.time()+" ms");
                require(r.timeline.parts.size()==36,"La finalisation a changé le nombre de phrases");
                require(r.atlas!=null&&r.atlas.holo!=null,"La finalisation a supprimé le plan Atlas");
                // Aucun hologramme sans choix : zéro activé = zéro hologramme.
                require(!r.atlas.holo.windows().isEmpty()||ChoixPhrases.placements(a,ProcesseurPanel.paquetPret(a),r.text).isEmpty(),"Hologramme sans choix activé");
                require(a.scene.next5.isEnabled()&&a.scene.projectSpeedSeek.isEnabled()&&r.pcm.frames>0,"Commandes non rétablies avec le WAV final");
                require(StoryChecks.opening(r,mouth[0])==mouth[1],"L’adoption du WAV final a changé la bouche pour les mêmes échantillons");
                r.seek(media-1800);a.project.speed=1.25f;a.adjustRate();a.scene.launch.performClick();
            });
            checks.waitFor("La piste progressive n'a pas atteint la dernière trame après recherche et reprise",()->a.reading==active[0]&&a.reading.ended,15000);
            checks.main(()->{
                require(a.reading.terminal.shown==source.length(),"Dernier texte non affiché");
                a.go("reglages");toggle(a).performClick();require(!a.progressiveEnabled(),"Impossible de désactiver le progressif");
                require(!new Library(a.refs).settings.optBoolean(ProgressivePlayback.SETTING),"Désactivation non mémorisée");
            });
            // Force a new assembled WAV, but use identical phrase samples from the same voice/variant cache.
            File marks=new File(wav.getParentFile(),wav.getName().replace(".wav",".json"));
            Files.delete(wav.toPath());Files.delete(marks.toPath());
            long launched=SystemClock.elapsedRealtime();
            checks.main(()->{openProject(a,source);a.project.engine="auto";a.project.voice="";a.scene.launch.performClick();});
            checks.waitFor("Le témoin sans progressif ne démarre pas",()->a.reading!=null&&a.reading.playing&&a.reading.time()>100,90000);
            long full=SystemClock.elapsedRealtime()-launched;
            checks.main(()->{
                Reading r=a.reading;
                require(!r.rendering()&&r.stream!=null&&r.stream.complete()&&r.pcm!=null&&a.hd.int8Installed()&&a.synthesisVoice.equals("estelle"),"Désactiver le bouton n'a pas restauré la lecture complète avec le même moteur");
                require(r.stream.estelleGain()==1.5f&&r.aicha!=null&&!r.aicha.motions.speech.isEmpty(),"Gain Estelle non restauré en lecture complète");
                gain(a,200);require(r.stream.estelleGain()==2&&r.playing,"Volume maximal en mode complet");
                require(srt.equals(Script.subtitles(Script.spokenSubtitleTimings(r.timeline.parts,1),false)),"Les sous-titres des deux modes diffèrent");
            });
            require(digest.equals(VoicePacks.sha256(a.reading.pcm.file))&&offline(ctx),"WAV différent ou réseau réactivé");
            String levels=levels(active[0].pcm.file, a.reading.pcm.frames);
            checks.main(()->{a.go("reglages");a.hdExample("estelle","Je suis Estelle, une voix de Lectura.",1);});
            checks.waitFor("Exemple Estelle non lu",()->a.hdEstelle!=null&&a.hdEstelle.time()>80,40000);
            checks.main(()->{require(a.hdEstelle.estelleGain()==2,"Exemple Estelle sans le gain réglé");a.stopHdExample();require(a.hdEstelle==null,"Exemple non libéré");});
            // An actual cancellation must clear the pending producer and its stage, not turn it into a hidden read.
            checks.main(()->{a.go("reglages");toggle(a).performClick();require(a.progressiveEnabled(),"Réactivation");openProject(a,source+"\nVoici la phrase de relance.");a.scene.launch.performClick();a.stop();
                require(!a.preparing&&a.reading==null&&a.stopped,"La lecture continue après Arrêter");});
            a.queue.submit(()->{}).get();
            File[] pending=wav.getParentFile().listFiles((d,n)->n.startsWith("synthese-")&&n.endsWith(".part"));
            require(pending!=null&&pending.length==0,"Préfixe abandonné dans le stockage");
            checks.main(()->{a.go("reglages");toggle(a).performClick();require(!a.progressiveEnabled(),"Retour au réglage désactivé");});
            return "bouton désactivé initialement, OUI/NON mémorisés ; INT8 importé explicitement ; 36 phrases hors réseau ; premier son avant le WAV ("+early+
                " ms incluant au moins 160 ms de lecture), bouche identique sur le préfixe et le WAV final, pause et reprise jusqu’à la fin ; même WAV/SRT en mode complet Auto → Estelle (cache phrases chaud, "+full+" ms, non comparable) ; gain à chaud et exemple, "+levels+" ; export protégé, arrêt nettoyé";
        }finally{checks.main(a::finish);}
    }
    static String feeder(Context ctx)throws Exception {
        // A deterministic starvation fixture, not a benchmark or speech input.
        AtomicReference<Exception> error=new AtomicReference<>();
        File file=File.createTempFile("prefix-track-",".part",ctx.getCacheDir());int rate=ProgressivePlayback.RATE;
        try(ProgressivePlayback player=new ProgressivePlayback(()->{},error::set);RandomAccessFile out=new RandomAccessFile(file,"rw")){
            out.setLength(44+2L*rate*15);out.seek(44);
            for(int i=0;i<rate*15;i++){short sample=(short)(3000*Math.sin(i*.023));out.writeByte(sample&255);out.writeByte(sample>>>8);}
            require(!player.wantsPrefix(rate,3)&&!player.wantsPrefix(7L*rate,2)&&player.wantsPrefix(8L*rate,3),"Seuil de départ incorrect");
            require(player.open(file),"Préfixe PCM non ouvert");player.expose(8L*rate,false);player.play();
            until(13000,()->player.waiting(),"Pas de pause quand le lecteur rattrape le générateur");
            double held=player.time();Thread.sleep(250);
            require(player.time()>=held&&Math.abs(player.time()-held)<150&&player.time()<8000,"La tête a dépassé le préfixe");
            player.expose(rate*15L,true);
            until(13000,player::ended,"Reprise après manque de données incomplète");
            require(error.get()==null&&player.time()==15000,"Sortie de l'épreuve interrompue");
        }finally{file.delete();}
        return "AudioTrack natif : pause au bord du préfixe, horloge arrêtée, reprise à la dernière trame après finalisation";
    }
    private static void gain(MainActivity a,int percent){
        android.os.Bundle args=new android.os.Bundle();args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,percent);
        require(a.scene.estelleRow.getVisibility()==android.view.View.VISIBLE&&a.scene.estelle.performAccessibilityAction(
            android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args),"Curseur Estelle absent");
        require(a.estelleVolume()==percent,"Pourcentage Estelle non appliqué");
    }
    private static String levels(File wav,long frames)throws Exception {
        long n=0;double rms=0,amp=0;int peak=0,boost=0,ceiling=(int)Math.ceil(EstelleGain.CEILING*32768);
        try(Pcm pcm=new Pcm(wav,1,ProgressivePlayback.RATE,frames,false)){
            short[] block=new short[4096];
            for(long at=0;at<frames;){
                int count=pcm.read(at,block,(int)Math.min(block.length,frames-at));require(count>0,"Échantillons manquants");at+=count;
                for(int i=0;i<count;i++){
                    int value=Math.abs((int)block[i]),high=Math.abs((int)EstelleGain.playback(block[i],2));
                    require(EstelleGain.playback(block[i],1)==block[i]&&high>=value&&high<=ceiling,"Écrêtage ou inversion de gain");
                    if(value>16){rms+=(double)value*value;amp+=(double)high*high;n++;}
                    peak=Math.max(peak,value);boost=Math.max(boost,high);
                }
            }
        }
        require(n>10000&&amp>rms&&boost>=peak,"Augmentation d’écoute non mesurable");
        return String.format(java.util.Locale.ROOT,"PCM 100→200 %% : RMS hors silence +%.2f dB, crêtes %d→%d / 32768",10*Math.log10(amp/rms),peak,boost);
    }
    private static void until(long ms,java.util.function.BooleanSupplier ready,String reason)throws InterruptedException {
        long end=SystemClock.elapsedRealtime()+ms;while(!ready.getAsBoolean()&&SystemClock.elapsedRealtime()<end)Thread.sleep(30);
        require(ready.getAsBoolean(),reason);
    }
    private static Switch toggle(MainActivity a){
        Switch s=DeviceChecks.named(a.content,a.t(OPTION),Switch.class);require(s!=null&&s.isEnabled(),"Interrupteur progressif introuvable");return s;
    }
    private static boolean offline(Context ctx){return ctx.getSystemService(ConnectivityManager.class).getActiveNetwork()==null;}
    private static void openProject(MainActivity a,String text){
        Project p=new Project(a.db.settings);p.text=text;p.engine="pocket";p.voice="estelle";p.fileAudio=false;p.speed=1;
        p.cps=28;p.character="aicha";a.open(p);
    }
    private static void importThroughPicker(DeviceChecks checks,MainActivity a,File zip)throws Exception {
        IntentFilter filter=new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);filter.addCategory(Intent.CATEGORY_OPENABLE);filter.addDataType("application/zip");
        Instrumentation.ActivityMonitor watch=checks.addMonitor(filter,new Instrumentation.ActivityResult(Activity.RESULT_OK,new Intent().setData(Uri.fromFile(zip))),true);
        try {
            checks.click(a,a.t("android.voice.int8.import"));
            checks.waitFor("Sélecteur ZIP non appelé",()->watch.getHits()==1&&a.result==null,5000);
        }finally{checks.removeMonitor(watch);}
    }
}
