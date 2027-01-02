package io.github.initdv.lectura;

import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.SystemClock;
import android.speech.tts.Voice;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** A source clock, a single UTF-16 position and a prepared terminal. Used only on the main thread. */
final class Reading implements AutoCloseable {
    final String text;
    Script.Timeline timeline;
    final Script.Terminal terminal;
    Pcm pcm;
    Performance performance;
    AichaTrack aicha;
    RobotChoreo choreography;
    AtlasPlan atlas; // Prepared against the same immutable source segments as timeline.
    private double aichaMs=-1,aichaLevel;
    final boolean silent;
    double mediaDuration;
    double duration;
    final float baseRate;
    private final Lip lip;
    private final Pcm samples;
    private AichaMouth.PcmLevel mouthEnergy;
    final ProgressivePlayback stream;
    private MediaPlayer player;
    private final Talk.Queue queue;
    private final Runnable finish;
    boolean playing,ended;
    private boolean outro;
    float rate=1,volume=1;
    boolean mute;
    private double position;
    private long mark;
    private int pendingSeek=-1;
    // Diagnostic du lecteur : démarrages, recherches demandées et terminées, dernier code d’information.
    private int startCalls,seekCalls,seekDone,infoCode=-1,infoCount;
    private int relances;
    private final StringBuilder relanceJournal=new StringBuilder();
    private final Consumer<String> fail;
    private float appliedRate=1;
    Reading(String text,List<Script.Segment> parts,Script.Terminal terminal,boolean silent,Pcm pcm,Talk talk,Voice voice,
            Project p,float baseRate,Runnable finish,Consumer<String> fail)throws IOException{
        this.stream=null;this.text=text;this.silent=silent;this.pcm=pcm;this.samples=pcm;this.baseRate=baseRate;this.finish=finish;this.terminal=terminal;this.fail=fail;
        timeline=new Script.Timeline(text,parts);
        if(pcm!=null){
            mediaDuration=pcm.duration();lip=new Lip(pcm);queue=null;player=new MediaPlayer();
            try(FileInputStream in=new FileInputStream(pcm.file)){
                player.setDataSource(in.getFD());player.prepare();
            } catch(IOException|RuntimeException e){player.release();throw e;}
            ecouter(player,fail);
        }else{
            player=null;lip=null;mediaDuration=Math.max(1,silent?text.length()*1000./p.cps:timeline.duration);
            queue=silent?null:new Talk.Queue(talk,voice,text,p.cps,p.speed,p.pitch,this::mediaFinished,code->{playing=false;fail.accept(code);});
        }
        duration=mediaDuration;rate=p.speed/baseRate;
    }
    Reading(String text,AudioPreparation.Result first,ProgressivePlayback stream,Runnable finish){
        this.text=text;this.stream=stream;this.finish=finish;this.fail=null;terminal=first.terminal;
        silent=false;player=null;queue=null;baseRate=1;
        samples=stream.samples();lip=new Lip(samples);
        installPrefix(first);
    }
    void installPrefix(AudioPreparation.Result prepared){
        timeline=new Script.Timeline(text,prepared.segments);
        pcm=prepared.pcm;duration=mediaDuration=pcm==null?timeline.duration:pcm.duration();
        performance=prepared.performance;aicha=prepared.aicha;
        aichaMs=-1;
    }
    boolean rendering(){return stream!=null&&pcm==null;}
    boolean buffering(){return stream!=null&&stream.waiting();}
    void choreograph(RobotChoreo track){choreography=track;duration=track==null?mediaDuration:track.end;}
    private void mediaFinished(){
        if(!playing||outro)return;
        if(duration>mediaDuration){outro=true;position=mediaDuration;mark=SystemClock.uptimeMillis();if(lip!=null)lip.reset();}
        else complete();
    }
    private void complete(){if(!playing)return;ended=true;playing=false;position=duration;terminal.shown=text.length();finish.run();}
    double time(){
        if(ended)return duration;
        if(!outro){
            if(queue!=null)return queue.position()*mediaDuration/Math.max(1,text.length());
            if(player!=null)return pendingSeek>=0?pendingSeek:player.getCurrentPosition();
            if(stream!=null){
                if(stream.ended()&&playing){mediaFinished();return ended?duration:mediaDuration;}
                return stream.time();
            }
        }
        if(!playing)return position;
        double t=position+(SystemClock.uptimeMillis()-mark)*rate;
        if(t>= (outro?duration:mediaDuration)){
            if(outro)complete();else mediaFinished();
            return ended?duration:mediaDuration;
        }
        return t;
    }
    double chars(double time){
        if(rendering()&&time>=timeline.duration)return timeline.parts.get(timeline.parts.size()-1).end;
        return ended||outro?text.length():queue==null?timeline.charAt(time):queue.pos;
    }
    static String letterAt(String text,double chars){
        // scene.js indexes the string with the raw cursor. A fractional SpeechSource cursor
        // selects no letter (the terminal and simulatedViseme still use the integer part).
        int i=(int)chars;
        return i==chars&&i>=0&&i<text.length()?text.substring(i,i+1):"";
    }
    void play(){
        if(playing)return;if(ended)seek(0);playing=true;
        if(outro)mark=SystemClock.uptimeMillis();else playMedia();
    }
    private void playMedia(){
        if(queue!=null)queue.play();else if(player!=null){startCalls++;player.start();applyRate();}else if(stream!=null)stream.play();else mark=SystemClock.uptimeMillis();
    }
    private void ecouter(MediaPlayer m,Consumer<String> fail){
        m.setOnCompletionListener(ignored->mediaFinished());
        m.setOnSeekCompleteListener(ignored->{pendingSeek=-1;seekDone++;});
        m.setOnInfoListener((ignored,what,extra)->{infoCode=what;infoCount++;return false;});
        m.setOnErrorListener((ignored,w,e)->{playing=false;fail.accept("audio "+w+"/"+e);return true;});
    }
    /**
     * Contournement : MediaPlayer figé alors que la lecture est demandée (position qui ne bouge plus).
     * Le lecteur est recréé sur le même fichier, placé à la position courante, puis relancé si la lecture est active.
     * Une seule fois par lecture ; si la nouvelle instance ne s’ouvre pas, l’ancienne reste en place et le journal le dit.
     */
    boolean relancer(long figeMs){
        if(player==null||pcm==null||relances>0)return false;
        relances++;
        double cible=Math.max(0,player.getCurrentPosition());
        MediaPlayer neuf=new MediaPlayer();
        try(FileInputStream in=new FileInputStream(pcm.file)){
            neuf.setDataSource(in.getFD());neuf.prepare();
        }catch(IOException|RuntimeException e){
            neuf.release();
            relanceJournal.append("relance du lecteur refusée (").append(e.getClass().getSimpleName()).append(") : l’instance précédente reste en place\n");
            return false;
        }
        MediaPlayer ancien=player;
        try{ancien.release();}catch(RuntimeException ignore){}
        player=neuf;ecouter(neuf,fail);
        neuf.setVolume(mute?0:volume,mute?0:volume);
        if(cible>0){pendingSeek=(int)Math.round(cible);neuf.seekTo(pendingSeek,MediaPlayer.SEEK_CLOSEST);}
        if(playing){appliedRate=1;neuf.start();applyRate();}
        relanceJournal.append("relance du lecteur : figé depuis ").append(figeMs).append(" ms à la position ").append(Math.round(cible))
            .append(" ms ; nouvelle instance préparée, lecture ").append(playing?"relancée":"en pause").append("\n");
        return true;
    }
    /** Journal du contournement de lecteur figé (vide si rien n’a été relancé). */
    String relanceJournal(){return relanceJournal.toString();}
    /** Test seulement : simule un MediaPlayer figé (lecture demandée, position immobile). */
    void simulerBlocage(){if(player!=null&&playing)player.pause();}
    /** Diagnostic : un seek demandé n’est pas encore confirmé par le lecteur. */
    boolean seeking(){return pendingSeek>=0;}
    /** Diagnostic seulement, sans effet de bord : état du lecteur MediaPlayer (position lue telle quelle). */
    String diagnostic(){
        String media="-";
        if(player!=null){
            String lecture;try{lecture=String.valueOf(player.isPlaying());}catch(RuntimeException illisible){lecture="illisible";}
            media="position MediaPlayer "+player.getCurrentPosition()+", en lecture "+lecture+", démarrages "+startCalls+", recherches "+seekCalls+"/"+seekDone+", dernière info "+infoCode+" (x"+infoCount+")";
        }
        return "lecture "+playing+", fin "+ended+", outro "+outro+", position "+position+", seek en attente "+pendingSeek+", "+media
            +(stream==null?"":" ; "+stream.diagnostic());
    }
    void pause(){
        if(!playing)return;position=time();playing=false;
        if(!outro)pauseMedia();
    }
    private void pauseMedia(){if(queue!=null)queue.pause();if(player!=null)player.pause();if(stream!=null)stream.pause();if(lip!=null)lip.reset();}
    void seek(double ms){
        if(rendering())return;
        boolean wasOutro=outro;
        position=Math.max(0,Math.min(duration-1,ms));ended=false;mark=SystemClock.uptimeMillis();aichaMs=-1;
        outro=duration>mediaDuration&&position>=mediaDuration;
        if(outro){if(playing&&!wasOutro)pauseMedia();return;}
        if(queue!=null)queue.seek((int)(position/mediaDuration*text.length()));
        if(lip!=null)lip.reset();
        if(player!=null){
            int target=(int)position;
            if(pendingSeek>=0||player.getCurrentPosition()!=target){pendingSeek=target;seekCalls++;player.seekTo(target,MediaPlayer.SEEK_CLOSEST);}
            else pendingSeek=-1; // A no-op seek (notably 0 → 0) need not wait for a callback Android may omit.
        }
        if(stream!=null)stream.seek(position);
        if(wasOutro&&playing)playMedia();
    }
    void speed(float speed){
        if(rendering())return;
        if(queue!=null)queue.setRate(speed);
        if(queue==null||outro){position=time();mark=SystemClock.uptimeMillis();}
        rate=speed/baseRate;
        if(player!=null&&playing&&!outro)applyRate();
        if(stream!=null)stream.speed(rate);
    }
    private void applyRate(){
        if(appliedRate==rate)return; // Leave the default, unmodified 1× mixer path on first playback.
        player.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(rate).setPitch(1));appliedRate=rate;
    }
    void volume(float v,boolean muted){volume=Float.isFinite(v)?Math.max(0,Math.min(1,v)):1;
        if(stream!=null)stream.volume(muted?0:volume);
        if(player!=null)player.setVolume(muted?0:volume,muted?0:volume);
        if(queue!=null){queue.volume=volume;if(mute!=muted)queue.mute(muted);}mute=muted;}
    int viseme(double time,double frame,double chars){
        if(!playing||outro||buffering())return 0;
        // The requested seek position isn't yet playing. Don't analyse its future samples.
        if(lip!=null){Script.Segment span=timeline.at(time);
            if(pendingSeek>=0||span!=null&&span.speechEnd>=0&&(span.type!=Script.SPOKEN||time>=span.speechEnd)){lip.reset();return 0;}
            return lip.read(time);
        }
        if(queue!=null)return speechViseme(frame,queue.speaking(),text,chars);
        int n=(int)(time/mediaDuration*text.length());
        return simulated(frame,n<text.length()?text.charAt(n):' ');
    }
    static int speechViseme(double frame,boolean speaking,String text,double chars){
        int n=(int)chars;
        return speaking&&n>=0&&n<text.length()?simulated(frame,text.charAt(n)):0;
    }
    static int simulated(double ms,char c){
        if(Script.space(c)||".,;:!?…()«»\"-".indexOf(c)>=0)return 0;double t=ms/1000,hz=7.5+1.5*Math.sin(t*2.1);
        double a=Math.abs(Math.sin(Math.PI*hz*t))*(.65+.35*Math.sin(t*3.7+1));return a>.72?3:a>.4?2:a>.12?1:0;
    }
    double aichaMouthLevel(double ms,double chars){
        if(aicha==null||ended||buffering())return 0;
        if(silent)return 1;
        Script.Segment span=timeline.at(ms);
        if(span==null||span.type!=Script.SPOKEN||ms>=span.to||span.speechEnd>=0&&ms>=span.speechEnd)return 0;
        if(aicha.envelope!=null)return aicha.envelope.level(ms);
        if(samples!=null){
            if(mouthEnergy==null)mouthEnergy=new AichaMouth.PcmLevel(samples);
            return mouthEnergy.at(ms);
        }
        if(playing){aichaLevel=viseme(ms,ms,chars)/3.;aichaMs=ms;}
        return aichaMs==ms?aichaLevel:0;
    }
    int shape(){return lip==null?48:lip.shape;}
    @Override public void close(){playing=false;if(queue!=null)queue.stop();if(player!=null)player.release();if(stream!=null)stream.close();if(pcm!=null)pcm.close();}
}
