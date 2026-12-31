package io.github.initdv.lectura;

import android.graphics.Picture;
import android.media.MediaFormat;
import android.net.Uri;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Record/stop/download workflow and the private « Mes vidéos » library. */
final class ExportUi implements AutoCloseable {
    final MainActivity a;final Ui u;final Movies movies;final File temp;
    final ExecutorService executor=Executors.newSingleThreadExecutor(r->new Thread(r,"Lectura-export"));
    MediaExport.Recording recording;
    Future<?> task;
    private long origin;
    private boolean finishing,markedPlaying,closed;
    private double markedRate;
    private File mediaToOffer;
    private MediaExport.VideoInfo offerInfo;
    private String offerName;
    private VideoView showing;
    /** Blocage : la position de lecture reste figée pendant ce délai après le début d’un enregistrement. */
    static final long STALL_MS=4000;
    static final long RELANCE_MS=1500;
    private String stall="aucun";
    /** Dernier blocage détecté (état du lecteur), pour le diagnostic ; « aucun » sinon. */
    String stallReport(){return stall;}
    ExportUi(MainActivity a){
        this.a=a;u=a.ui;movies=new Movies(a);temp=Library.dir(a.getCacheDir(),"exports");
        File[] stale=temp.listFiles();if(stale!=null)for(File old:stale)if(old.lastModified()<System.currentTimeMillis()-86400000L)old.delete();
    }
    private String t(String key,Object... args){return a.t(key,args);}
    boolean active(){return recording!=null&&!finishing;}
    boolean capturing(){return active()&&origin>0;}
    boolean busy(){return recording!=null;}
    private String ratio(){
        if(a.faceCamera())return "9:16";
        String value=a.db.settings.optString("formatVideo","9:16");
        return value.equals("16:9")||value.equals("1:1")?value:"9:16";
    }
    /** Cadence d’export choisie : 30 ou 60 i/s (jamais 120 : TikTok et YouTube plafonnent à 60). */
    int fps(){int s=exportSetting();if(s!=FrameCadence.AUTO)return s;return a.compatibilityMode()?30:60;}
    /** Réglage d’export enregistré : 30, 60, ou automatique (défaut). */
    int exportSetting(){return FrameCadence.exportTarget(a.db.settings.optInt("cadenceExport",FrameCadence.EXPORT_DEFAULT));}
    MediaExport.Recording session(){return recording;}
    private MediaExport.Quality quality(){return MediaExport.Quality.from(a.db.settings.optString(MediaExport.Quality.KEY));}
    void videoSettings(LinearLayout panel){
        String ratio=ratio();MediaExport.Quality selected=quality();
        var formats=a.db.locale().equals("en")?java.util.List.of("Landscape 16:9 (YouTube)",t("android.studio.formatSquare"),"Portrait 9:16 (TikTok)"):
            java.util.List.of("Paysage 16:9 (YouTube)",t("android.studio.formatSquare"),"Vertical 9:16 (TikTok)");
        var qualities=MediaExport.Quality.values();var labels=new java.util.ArrayList<String>();
        for(var q:qualities)labels.add(q.label(ratio));
        int selectedFormat=ratio.equals("16:9")?0:ratio.equals("1:1")?1:2;
        videoChoice(panel,"android.video.face",java.util.List.of(t("android.video.face.off"),t("android.video.face.on")),a.faceCamera()?1:0,i->a.setFaceCamera(i==1));
        videoChoice(panel,"scene.format",formats,selectedFormat,i->{a.db.set("formatVideo",i==0?"16:9":i==1?"1:1":"9:16");if(a.stage!=null)a.stage.formatChanged();});
        videoChoice(panel,"android.video.resolution",labels,selected.ordinal(),i->a.db.set(MediaExport.Quality.KEY,qualities[i].id));
        int cadence=exportSetting();
        videoChoice(panel,"android.video.cadence",java.util.List.of(t("android.video.cadence.auto"),"30 i/s","60 i/s"),cadence==FrameCadence.AUTO?0:cadence==30?1:2,
            i->a.db.set("cadenceExport",i==0?FrameCadence.AUTO:i==1?30:60));
        u.add(panel,u.small(t("android.video.scene")),4);
    }
    private void videoChoice(LinearLayout panel,String key,java.util.List<String> choices,int selected,java.util.function.Consumer<Integer> changed){
        String title=t(key);
        u.add(panel,u.small(title),8);
        u.add(panel,u.button(choices.get(selected),"chevron",()->{
            a.choose(title,choices,selected,i->{changed.accept(i);a.framing();});
            a.backModal=a::framing;
        }),4);
    }
    boolean offerPending(){return mediaToOffer!=null;}
    /** Dernier export réussi (pour le diagnostic copié après coup) et son instant (uptime, ms). */
    MediaExport.Recording lastExport(){return lastExport;}
    long lastExportAt(){return lastExportAt;}
    private MediaExport.Recording lastExport;private long lastExportAt=-1;
    void syncControls(){if(a.framingPanel!=null)a.framingPanel.syncRecording();}
    void updateRecordButton(TextView button){
        boolean waiting=a.preparing&&!a.preparingVideo||a.reading!=null&&a.reading.rendering();
        String label=finishing?"android.video.finishing":offerPending()?"android.video.downloadReady":
            capturing()?"scene.arreterEnregistrement":busy()||a.preparingVideo?"android.video.cancelPreparation":
            waiting?"android.video.waitAudio":"scene.enregistrer";
        String text=t(label);
        if(!text.contentEquals(button.getText())){
            button.setText(text);
            u.setIcon(button,offerPending()?"download":busy()||a.preparingVideo?"stop":"record",20,
                finishing||waiting||offerPending()?u.mutedText:u.danger,8);
        }
        u.enable(button,!finishing&&(!waiting||offerPending()),.66f);
    }
    void toggle(){
        if(finishing){a.note(t("android.video.finishing"),"info");return;}
        if(recording!=null){stop();return;}
        if(a.reading==null||a.stage==null||a.preparing){a.note(t("scene.err.rienACapturer"),"info");return;}
        if(a.reading.rendering()){a.note(t("android.voice.progressive.export"),"info");return;}
        // Rien ne doit encore se préparer : voix en cours de chargement, plan ou images des hologrammes incomplets.
        boolean holoReady=a.faceCamera()||a.reading.atlas==null||a.reading.atlas.holo==null||a.reading.atlas.holo.preload();
        if(a.preparingVideo||a.reading.buffering()||a.stage.atlasPreparing()||!holoReady){a.note(t("android.video.attentePreparation"),"info");return;}
        Reading reading=a.reading;Stage stage=a.stage;String ratio=ratio();MediaExport.Quality quality=quality();
        String title=a.project.base();
        try{
            // Automatique : la cadence part de celle que l’écran tient en lecture, puis suit l’appareil pendant l’export.
            boolean auto=exportSetting()==FrameCadence.AUTO&&!a.compatibilityMode();
            int start=auto&&a.stage!=null?a.stage.screenAutoTarget():fps();
            MediaExport.Recording session=new MediaExport.Recording(quality.width(ratio),quality.height(ratio),temp,reading.pcm,start);
            if(auto)session.enableAutomatic();
            recording=session;origin=0;markedRate=0;markedPlaying=false;syncControls();
            // La boucle d’écran suit la cadence de l’export pendant l’enregistrement.
            if(a.stage!=null)a.stage.recordingFps=session.fps;
            resetLog();
            task=executor.submit(()->{try{
                File file=session.run(null,()->a.handler.post(()->{
                    if(closed||recording!=session||a.stage!=stage)return;
                    // Only rewind once an encoder is ready, so a refused resolution leaves playback alone.
                    reading.pause();reading.seek(0);reading.terminal.shown=0;
                    stage.holoAuditReset();stage.recording=true;origin=System.nanoTime();
                    a.note(t(session.sound!=null?"scene.videoDebut":"scene.videoSansSon"),session.sound!=null?"info":"warn",7000);
                    a.startPlaying();mark(true); // The first frame comes from the next stage draw, with its sampled pose.
                    stage.refresh();
                    watchPlayback(session,reading);
                }));
                a.handler.post(()->{
                    if(recording!=session){file.delete();return;}
                    recording=null;finishing=false;stage.recording=false;
                    // Dernier export gardé pour le diagnostic, avec ses temps par étape et le rafraîchissement de l’hologramme.
                    session.holoNote=stage.holoExportSummary();lastExport=session;lastExportAt=android.os.SystemClock.uptimeMillis();
                    if(mediaToOffer!=null)mediaToOffer.delete();mediaToOffer=file;offerName=title;offerInfo=session.info();
                    a.note(t("scene.video.verifOk","detail",MediaExport.dimensions(offerInfo.width,offerInfo.height)+" · "+SharedMedia.extension(file.getName()).toUpperCase(Locale.ROOT)),"ok",8000);
                    a.note(t("scene.video.fluidite","detail",session.fluency()),"info",9000);
                    syncControls();foreground();
                });
            }catch(Exception|OutOfMemoryError e){a.handler.post(()->failed(session,e));}});
        }catch(Exception e){a.report("video",e);}
    }
    /** Surveille la position pendant l’enregistrement : si elle reste figée, l’export s’arrête proprement (sans relance). */
    private void watchPlayback(MediaExport.Recording session,Reading reading){
        final double[] last={Double.NaN};final long[] since={android.os.SystemClock.uptimeMillis()};final boolean[] relance={false};
        final Runnable[] tick=new Runnable[1];
        tick[0]=()->{
            if(recording!=session||finishing||closed||a.reading!=reading)return;
            double position=reading.time();long now=android.os.SystemClock.uptimeMillis();
            boolean moving=!Double.isNaN(last[0])&&Math.abs(position-last[0])>=1;
            if(!reading.playing||reading.ended||moving||Double.isNaN(last[0])){last[0]=position;since[0]=now;}
            else if(now-since[0]>=STALL_MS){stalled(session,reading,position,now-since[0]);return;}
            else if(!relance[0]&&now-since[0]>=RELANCE_MS&&!reading.seeking()&&!reading.buffering()){
                // Contournement : une seule relance du lecteur figé, journalisée ; si la lecture repart, l’export continue.
                relance[0]=true;reading.relancer(now-since[0]);since[0]=now;
            }
            a.handler.postDelayed(tick[0],250);
        };
        a.handler.postDelayed(tick[0],250);
    }
    private void stalled(MediaExport.Recording session,Reading reading,double position,long frozenMs){
        String state="position "+Math.round(position)+" ms ; lecture "+reading.playing+" ; fin "+reading.ended+
            " ; seek en attente "+reading.seeking()+" ; attente tampon "+reading.buffering()+
            " ; vitesse "+reading.rate+" ; figée depuis "+frozenMs+" ms ; sans son "+(session.sound==null)+
            " ; enregistrement depuis "+Math.round(nowUs()/1000.)+" ms";
        state+=" ; "+reading.diagnostic();
        stall=state;
        a.log("video-blocage",new IllegalStateException("Lecture figée pendant l’enregistrement : "+state));
        abandon();
        reading.pause();a.playState();
        String message=t("android.video.stall.message");
        if(!a.isForeground||a.modal!=null){a.note(message,"error",9000);return;}
        LinearLayout r=a.sheet(t("android.video.stall.titre"));
        u.add(r,u.p(message),4);
        u.add(r,u.button(t("commun.reessayer"),null,()->{a.dismiss();toggle();}),10);
    }
    private void failed(MediaExport.Recording session,Throwable error){
        if(recording!=session)return;
        abandon();
        if(error instanceof CancellationException)return;
        if(!session.uhd()){a.report("video",error);return;}
        a.log("video-4k",error);
        String size=MediaExport.dimensions(session.w,session.h);
        boolean refused=error instanceof MediaExport.Unavailable;
        String message=t(refused?"android.video.uhdUnsupported":"android.video.uhdFailed","detail",size);
        if(!a.isForeground||a.modal!=null){a.note(message,"error",9000);return;}
        LinearLayout r=a.sheet(t("android.video.uhdTitle"));u.add(r,u.p(message),4);
        u.add(r,u.button(t("android.video.useHd"),null,()->{a.db.set(MediaExport.Quality.KEY,MediaExport.Quality.HD.id);a.dismiss();}),10);
    }
    // Journal de l’export, image par image : horloge de lecture utilisée pour le dessin, temps réel, hologramme attendu
    // (fenêtre de l’horloge), hologramme dessiné dans l’aperçu, hologramme réellement exporté. Diagnostic seulement.
    private static final int LOG_LINES=2000,NOTABLE_LINES=60;
    private final java.util.ArrayDeque<String> frameLog=new java.util.ArrayDeque<>();
    private final java.util.ArrayList<String> notable=new java.util.ArrayList<>();
    private final java.util.Map<String,Integer> entriesByHolo=new java.util.HashMap<>();
    private final java.util.Map<String,Long> firstByHolo=new java.util.HashMap<>();
    private int exportedFrames,backwards;
    private double logClock=-1;private long logUs=-1;private String logExported,logExpected;private boolean logPlaying;
    private synchronized void resetLog(){
        frameLog.clear();notable.clear();entriesByHolo.clear();firstByHolo.clear();
        exportedFrames=0;backwards=0;logClock=-1;logUs=-1;logExported=null;logExpected=null;logPlaying=false;
    }
    private synchronized void event(String text){
        notable.add(String.format(Locale.ROOT,"événement à %.0f ms réel : %s",nowUs()/1000.0,text));
        if(notable.size()>NOTABLE_LINES)notable.remove(0);
    }
    private synchronized void logFrame(long us){
        Reading p=a.reading;Stage s=a.stage;
        double clock=s.poseMs();
        HoloPlan plan=p==null||p.atlas==null?null:p.atlas.holo;
        HoloPlan.Window expected=plan==null||clock<0?null:plan.at(clock);
        String expectedId=expected==null?null:expected.id,exported=s.exportedHolo(),shown=s.holoId();
        double dClock=logClock<0?0:clock-logClock,dWall=logUs<0?0:(us-logUs)/1000.0;
        boolean back=logClock>=0&&dClock<-60;
        exportedFrames++;
        if(back)backwards++;
        if(exported!=null&&!exported.equals(logExported)){
            entriesByHolo.merge(exported,1,Integer::sum);
            firstByHolo.putIfAbsent(exported,us);
        }
        boolean playing=p!=null&&p.playing;
        String line=String.format(Locale.ROOT,"image %d · réel %.0f ms (Δ %.0f) · horloge %.0f ms (Δ %+.0f) · lecture %s · attendu %s · affiché %s · exporté %s",
            exportedFrames,us/1000.0,dWall,clock,dClock,playing,expectedId==null?"-":expectedId,shown==null?"-":shown,exported==null?"-":exported);
        frameLog.addLast(line);
        if(frameLog.size()>LOG_LINES)frameLog.removeFirst();
        boolean changed=back||!java.util.Objects.equals(exported,logExported)||!java.util.Objects.equals(expectedId,logExpected)||playing!=logPlaying;
        if(back)line=line+" · RECUL DE L’HORLOGE";
        if(changed){notable.add(line);if(notable.size()>NOTABLE_LINES)notable.remove(0);}
        logClock=clock;logUs=us;logExported=exported;logExpected=expectedId;logPlaying=playing;
    }
    /** Diagnostic du test : images exportées, reculs, entrées par hologramme, événements, dernières images. */
    synchronized String frameReport(){
        StringBuilder b=new StringBuilder("journal d’export : "+exportedFrames+" images ; reculs d’horloge : "+backwards+" ; entrées par hologramme : "+entriesByHolo);
        for(String n:notable)b.append("\n    ").append(n);
        int skip=Math.max(0,frameLog.size()-12),i=0;
        for(String f:frameLog){if(i++>=skip)b.append("\n    ").append(f);}
        return b.toString();
    }
    int exportedFrames(){return exportedFrames;}
    int backwards(){return backwards;}
    int holoEntries(String id){Integer n=entriesByHolo.get(id);return n==null?0:n;}
    long holoFirstUs(String id){Long u=firstByHolo.get(id);return u==null?-1:u;}
    void mark(boolean force){
        MediaExport.Recording r=recording;Reading p=a.reading;if(r==null||p==null||origin==0||finishing||r.sound==null)return;
        if(force||markedPlaying!=p.playing||markedRate!=p.rate){
            // Read the current rendered clock only once; time() can trigger the end callback.
            boolean nowPlaying=p.playing;
            if(nowPlaying!=markedPlaying)event("lecture "+(nowPlaying?"reprise":"pause"));
            markedPlaying=nowPlaying;markedRate=p.rate;
            r.mark(new MediaExport.Mark(nowUs(),p.time(),p.rate,nowPlaying));
        }
    }
    private long nowUs(){return Math.max(0,(System.nanoTime()-origin)/1000);}
    void frame(double sceneTime){
        MediaExport.Recording r=recording;if(r==null||origin==0||finishing||a.stage==null)return;
        try{
            // Grille de la cadence d’export : le compte des images sautées est fait dans Recording.submit.
            long us=nowUs();
            // Chaque image est datée par son instant dans la vidéo, donc par la même position de source que le son.
            if(r.submitAt(us,(picture,at)->a.stage.recordVideoFrame(picture,r.w,r.h,sceneTime,r.sourceMsAt(at))))logFrame(us);
            // Mode automatique : évaluation une fois par seconde ; la scène suit la nouvelle cadence.
            r.evaluate(nowUs(),a::thermal);
            if(r.fps!=a.stage.recordingFps)a.stage.recordingFps=r.fps;
        }catch(RuntimeException|OutOfMemoryError e){a.handler.post(()->failed(r,e));}
    }
    void naturalEnd(){if(active()&&origin>0){MediaExport.Recording r=recording;a.handler.postDelayed(()->{if(recording==r)stop();},600);}}
    void stop(){
        if(!active())return;
        if(origin==0){abandon();return;}
        finishing=true;recording.end(nowUs());if(a.stage!=null)a.stage.recording=false;
        if(a.reading!=null&&a.reading.playing)a.reading.pause();a.playState();
        if(a.isForeground)a.note(t("android.video.finishing"),"info");
    }
    void abandon(){
        if(recording!=null){recording.cancel();recording=null;if(task!=null)task.cancel(true);}
        finishing=false;origin=0;if(a.stage!=null&&a.stage.recording){a.stage.recording=false;a.stage.refresh();}syncControls();
    }
    void foreground(){if(a.isForeground&&!closed&&mediaToOffer!=null&&a.modal==null&&a.stage!=null)offer();}
    private static String codec(String mime){
        switch(mime){
            case MediaFormat.MIMETYPE_VIDEO_AVC:return "H.264";
            case MediaFormat.MIMETYPE_VIDEO_HEVC:return "HEVC";
            case MediaFormat.MIMETYPE_VIDEO_VP8:return "VP8";
            case MediaFormat.MIMETYPE_VIDEO_VP9:return "VP9";
            case MediaFormat.MIMETYPE_AUDIO_AAC:return "AAC";
            case MediaFormat.MIMETYPE_AUDIO_OPUS:return "Opus";
            default:return mime;
        }
    }
    String videoDetails(MediaExport.VideoInfo info){
        String text=MediaExport.dimensions(info.width,info.height)+" · "+Refs.time(info.durationMs)+" · "+codec(info.video);
        if(!info.audio.isEmpty())text+=" + "+codec(info.audio);
        double fps=info.averageFps();
        if(fps>0){Locale locale=a.db.locale().equals("en")?Locale.US:Locale.FRANCE;
            text+=" · "+t("android.video.averageRate","detail",String.format(locale,"%.1f",fps));}
        return text;
    }
    void offer(){
        File file=mediaToOffer;if(file==null)return;
        String base=offerName,ext=SharedMedia.extension(file.getName());MediaExport.VideoInfo info=offerInfo;boolean sound=!info.audio.isEmpty();
        LinearLayout body=a.sheet(t("dl.titre"));
        u.add(body,u.text(a.db.locale().equals("en")?"Videos are saved to Movies/Lectura. Use Share to send the file.":"Les vidéos sont enregistrées dans Movies/Lectura. Utilise Partager pour envoyer le fichier.",13.6f,0xff7fdfff,400),8);
        CheckBox keep=new CheckBox(a);u.style(keep,15,u.text,500);keep.setChecked(true);keep.setText(t("dl.garder"));keep.setButtonTintList(android.content.res.ColorStateList.valueOf(u.accent));u.add(body,keep,8);
        for(String option:new String[]{"mp4","webm","mp3"}){
            boolean audio=option.equals("mp3"),active=audio?sound:option.equals(ext);
            LinearLayout row=u.col();row.setBackground(u.shape(0,6,0xff333333,1));u.pad(row,8,8);u.add(body,row,8);
            u.add(row,u.text(option.toUpperCase(Locale.ROOT),15,u.text,700),0);
            String help=audio?t(sound?"dl.mp3.genere":"scene.videoSansSon"):active?sound?t("dl.formatVideo"):t("scene.videoSansSon"):
                (a.db.locale().equals("en")?"Recorded as ":"Enregistré en ")+ext.toUpperCase(Locale.ROOT)+".";
            u.add(row,u.small(help),4);
            if(!active){row.setAlpha(.5f);continue;}
            if(!audio){u.add(row,u.small(videoDetails(info)),4);u.add(row,u.small(Refs.size(file.length())),2);}
            LinearLayout r=u.row();u.add(row,r,6);
            addAction(r,t("dl.bouton.telecharger"),()->take(file,base,option,keep.isChecked(),false,info));u.gap(r,6);
            addAction(r,t("dl.bouton.partager"),()->take(file,base,option,keep.isChecked(),true,info));
        }
        a.modalCleanup=()->{if(mediaToOffer==file){mediaToOffer=null;file.delete();}};
    }
    private void addAction(LinearLayout row,String s,Runnable r){TextView b=u.button(s,null,r);u.pad(b,8,0);u.grow(row,b);}
    private void take(File file,String base,String ext,boolean keep,boolean share,MediaExport.VideoInfo info){
        if(mediaToOffer!=file)return;mediaToOffer=null;a.dismiss();output(file,base,ext,keep,share,info);
    }
    private void output(File original,String base,String ext,boolean keep,boolean share,MediaExport.VideoInfo info){
        boolean mp3=ext.equals("mp3");if(mp3&&info.audio.isEmpty()){a.note(t("dl.mp3.echec"),"error");original.delete();return;}
        if(mp3)a.note(t("dl.mp3.encours"),"info");
        String name=base+"."+ext;
        executor.submit(()->{
            File encoded=original;
            try{
                if(mp3){encoded=File.createTempFile("lecture-",".mp3",temp);Mp3.transcode(original,encoded,temp);}
                long size=encoded.length();
                Uri uri=share?SharedMedia.reserveShare(a,encoded,name):SharedMedia.publish(a,encoded,name);
                if(keep){try{movies.save(encoded,name,mp3?null:info);}catch(IOException e){a.handler.post(()->a.report("mes-videos",e));}}
                if(share)a.handler.post(()->share(uri,name));
                else a.handler.post(()->{
                    if(!closed)a.note(mp3?t("dl.mp3.ok","taille",Refs.size(size)):t("scene.videoPrete","format",ext.toUpperCase(Locale.ROOT),"taille",Refs.size(size)),"ok");});
            }catch(Exception e){a.handler.post(()->a.report(mp3?"audio-export":"video-export",e));}
            finally{if(encoded!=original)encoded.delete();original.delete();}
        });
    }
    private void share(Uri uri,String name){if(closed||!a.isForeground)return;try{SharedMedia.share(a,uri,name);}catch(Exception e){a.report("partage",e);}}
    void library(){library("tous");}
    private void library(String filter){
        LinearLayout r=a.sheet(t("mv.titre"));
        u.add(r,u.small(t("mv.filtre")),0);
        LinearLayout filters=u.row();u.add(r,filters,4);
        for(String f:new String[]{"tous","audio","video"}){
            if(filters.getChildCount()!=0)u.gap(filters,6);
            u.grow(filters,u.button(t("mv."+f),null,filter.equals(f),false,()->library(f)));
        }
        try{
            var files=movies.list();if(files.isEmpty()){u.add(r,u.small(t("mv.vide")),8);return;}
            DateTimeFormatter time=DateTimeFormatter.ofPattern(a.db.locale().equals("en")?"MM/dd/yyyy, HH:mm:ss":"dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
            int visible=0;
            for(Movies.Entry e:files){
                if(!filter.equals("tous")&&e.audio()!=filter.equals("audio"))continue;
                visible++;
                LinearLayout panel=u.col();panel.setBackground(u.shape(0,6,0xff333333,1));u.pad(panel,9,9);u.add(r,panel,6);
                u.add(panel,u.text(e.title,15,u.text,700),0);u.add(panel,u.small(time.format(Instant.parse(e.date))+" · "+e.format.toUpperCase(Locale.ROOT)+" · "+Refs.size(e.file.length())),3);
                if(e.video!=null)u.add(panel,u.small(videoDetails(e.video)),3);
                LinearLayout row=u.row();u.add(panel,row,6);
                addAction(row,t("mv.lire"),()->view(e,filter));u.gap(row,6);
                addAction(row,t("mv.partager"),()->copy(e,true));u.gap(row,6);
                addAction(row,t("mv.enregistrer"),()->copy(e,false));
                LinearLayout edit=u.row();u.add(panel,edit,6);
                addAction(edit,t("mv.renommer"),()->rename(e,filter));u.gap(edit,6);
                addAction(edit,t("mv.supprimer"),()->confirmDelete(e,filter));
            }
            if(visible==0)u.add(r,u.small(t("mv.filtreVide")),8);
        }catch(Exception e){a.report("mediatheque",e);}
    }
    private void copy(Movies.Entry entry,boolean sharing){
        executor.submit(()->{
            try{
                String name=entry.name();
                if(sharing){Uri uri=SharedMedia.reserveShare(a,entry.file,name);a.handler.post(()->share(uri,name));}
                else{SharedMedia.publish(a,entry.file,name);a.handler.post(()->a.note(t("mv.enregistre"),"ok"));}
            }catch(Exception e){a.handler.post(()->a.report("mediatheque",e));}
        });
    }
    private void confirmDelete(Movies.Entry entry,String filter){
        LinearLayout r=a.sheet(t("mv.supprimer"));u.add(r,u.p(t("mv.confirmer","titre",entry.title)),8);
        LinearLayout actions=u.row();u.add(r,actions,8);
        addAction(actions,t("commun.annuler"),()->library(filter));u.gap(actions,6);
        addAction(actions,t("commun.oui"),()->{
            try{movies.delete(entry);a.note(t("mv.supprimee"),"ok");}
            catch(IOException e){a.report("mediatheque",e);}
            library(filter);
        });
        a.backModal=()->library(filter);
    }
    private void rename(Movies.Entry entry,String filter){
        LinearLayout r=a.sheet(t("mv.renommer"));
        EditText name=u.field(entry.title,t("mv.nom"),false,120,s->{});name.setContentDescription(t("mv.nom"));u.add(r,name,8);
        LinearLayout actions=u.row();u.add(r,actions,8);
        addAction(actions,t("commun.annuler"),()->library(filter));u.gap(actions,6);
        addAction(actions,t("editeur.enregistrer"),()->{
            String value=name.getText().toString().trim();
            if(value.isEmpty()){name.setError(t("mv.nomVide"));return;}
            try{movies.rename(entry,value);library(filter);}
            catch(IOException e){a.report("mediatheque",e);}
        });
        a.backModal=()->library(filter);
    }
    private void view(Movies.Entry entry,String filter){
        if(!entry.file.isFile()){a.note(t("mv.introuvable"),"warn");return;}
        LinearLayout r=a.sheet(t("mv.lecteur"));VideoView video=new VideoView(a);showing=video;video.setBackgroundColor(0xff000000);
        u.add(r,u.p(entry.title),4);video.setContentDescription(entry.title);
        r.addView(video,u.lp(Ui.MATCH,entry.audio()?100:Math.min(a.viewportHeight()*.7f,450)));
        MediaController controller=new MediaController(a);controller.setAnchorView(video);video.setMediaController(controller);
        video.setOnErrorListener((player,error,extra)->{a.report("lecture-video",new IOException(error+" / "+extra));return true;});
        video.setOnPreparedListener(player->{video.setBackgroundColor(0);video.start();});video.setVideoPath(entry.file.getPath());
        u.add(r,u.button(t("mv.retour"),null,()->library(filter)),8);
        a.backModal=()->library(filter);a.modalCleanup=()->{controller.hide();video.stopPlayback();if(showing==video)showing=null;};
    }
    void background(){if(active())stop();if(showing!=null&&showing.isPlaying())showing.pause();}
    @Override public void close(){closed=true;abandon();executor.shutdown();if(mediaToOffer!=null){mediaToOffer.delete();mediaToOffer=null;}}
}
