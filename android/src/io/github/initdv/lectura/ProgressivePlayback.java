package io.github.initdv.lectura;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.PlaybackParams;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

/** Plays only committed, individually timed PCM. The feeder owns the AudioTrack, not the UI or ONNX thread. */
final class ProgressivePlayback implements AutoCloseable {
    static final String SETTING="lectureProgressiveEstelle";
    static final int RATE=Pocket.RATE;
    private static final long RESERVE=6L*RATE, LOW=125L*RATE/1000, LOOKAHEAD=9L*RATE;
    private static final int TAIL=RATE/4; // Output-only silence; the content clock and the WAV exclude this.
    private final long launched=SystemClock.elapsedRealtime();
    private final Runnable change;
    private final Consumer<Exception> failure;
    private long ready,position,seekFrame,request;
    private boolean sealed,playing,closed,ended,waiting;
    private float volume=1,speed=1,estelleGain=1;
    private Pcm input;
    private Thread thread;
    // Diagnostic : dernier état de la boucle de sortie, relevé à chaque passage.
    private long dLoops,dLoopAt,dSent,dPad,dLimit,dHeard,dRaw;
    private boolean dActive,dHold,dRun;

    ProgressivePlayback(Runnable change,Consumer<Exception> failure){this.change=change;this.failure=failure;}
    static boolean eligible(boolean enabled,boolean silent,boolean imported,String firstVoice,float rate){
        return enabled&&!silent&&!imported&&firstVoice.equals("estelle")&&rate==1f;
    }
    synchronized boolean wantsPrefix(long frames,int spoken){
        if(closed||sealed)return false;
        if(ready!=0)return frames>ready&&ready-position<LOOKAHEAD;
        return spoken>=3&&frames>=RESERVE&&4*frames*1000>=5*(SystemClock.elapsedRealtime()-launched)*RATE;
    }
    /** Open the inode on the rendering thread, before VoiceRender renames its staging file. */
    synchronized boolean open(File partial)throws IOException {
        if(closed)return false;
        if(input==null)input=new Pcm(partial,1,RATE,0,false);
        else if(!input.file.equals(partial))throw new IOException("Préfixe Estelle incohérent.");
        return true;
    }
    synchronized void openFinal(Pcm pcm)throws IOException {
        if(pcm.channels!=1||pcm.rate!=RATE||pcm.frames<=0||input!=null||closed)throw new IOException("Format PCM Estelle inattendu.");
        input=new Pcm(pcm.file,1,RATE,pcm.frames,false);
        expose(pcm.frames,true);
    }
    synchronized void estelleGain(float gain){estelleGain=Float.isFinite(gain)?Math.max(0,Math.min(2,gain)):1;notifyAll();}
    synchronized float estelleGain(){return estelleGain;}
    synchronized Pcm samples(){return input;}
    /** Called after attaching the same prefix's scene timings; publication cannot overtake the visual clock. */
    synchronized void expose(long frames,boolean complete){
        if(closed||input==null||frames<ready)return;
        input.frames=ready=frames;sealed=complete;notifyAll();
    }
    synchronized boolean complete(){return sealed;}
    /** Diagnostic seulement : fil, état et compteurs de la boucle de sortie. */
    synchronized String diagnostic(){
        long age=SystemClock.elapsedRealtime()-dLoopAt;
        return "flux [fil "+(thread==null?"absent":thread.isAlive()?"vivant":"arrêté")+", fermé "+closed+", entrée "+(input!=null)
            +", prêt "+ready+", scellé "+sealed+", position "+position+", boucles "+dLoops+" (dernière il y a "+(dLoops==0?"-":age+" ms")+")"
            +", lecture "+playing+", marche "+dRun+", active "+dActive+", retenue "+dHold+", envoyé "+dSent+", fin de bloc "+dPad
            +", limite "+dLimit+", entendu "+dHeard+", tête "+dRaw+", demande "+request+"]";
    }
    synchronized boolean ended(){return ended;}
    synchronized boolean waiting(){return waiting;}
    synchronized double time(){return position*1000./RATE;}
    synchronized void volume(float gain){volume=gain;notifyAll();}
    synchronized void speed(float rate){if(sealed)speed=rate;notifyAll();}
    synchronized void seek(double ms){
        if(!sealed||closed)return;
        seekFrame=position=Math.min(ready-1,Math.max(0,(long)(ms*RATE/1000)));request++;ended=false;notifyAll();
    }
    synchronized void play(){
        if(closed||input==null)return;
        playing=true;
        if(thread==null){thread=new Thread(this::feed,"Lectura-Estelle-PCM");thread.start();}
        notifyAll();
    }
    synchronized void pause(){playing=false;notifyAll();}
    private void feed(){
        AudioTrack track=null;
        try {
            int min=AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0)throw new IOException("Sortie PCM indisponible.");
            track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setSampleRate(RATE).build())
                .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(Math.max(min,2*RATE/3)).build();
            if(track.getState()!=AudioTrack.STATE_INITIALIZED)throw new IOException("Sortie PCM non initialisée.");
            int prime=track.setStartThresholdInFrames(Math.min(track.getBufferSizeInFrames(),RATE/5));
            pump(track,prime);
        }catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(Exception e){synchronized(this){if(!closed)failure.accept(e);}}
        finally{
            try{if(track!=null)track.release();}
            finally{synchronized(this){if(input!=null)input.close();input=null;}}
        }
    }
    private void pump(AudioTrack track,int prime)throws InterruptedException,IOException {
        short[] block=new short[RATE/20],silence=new short[block.length];
        long epoch=0,base=0,sent=0,pad=0,lastHead=0,lastMove=SystemClock.elapsedRealtime();
        boolean active=false,hold=false;
        float gain=-1,rate=1;
        while(true){
            boolean run,done;long limit,version,target;float nextGain,nextRate,boost;
            synchronized(this){
                if(closed)return;
                run=playing;done=sealed;limit=ready;version=request;target=seekFrame;nextGain=volume;nextRate=speed;boost=estelleGain;
            }
            if(version!=epoch){
                track.pause();track.flush();active=false;hold=false;epoch=version;base=sent=target;pad=0;lastHead=0;
                lastMove=SystemClock.elapsedRealtime();
            }
            long now=SystemClock.elapsedRealtime();
            long head=Math.min(sent+pad-base,Integer.toUnsignedLong(track.getPlaybackHeadPosition()));
            if(head>lastHead){lastHead=head;lastMove=now;}
            long heard=Math.min(sent,base+lastHead);
            boolean over=done&&heard>=limit&&limit>0;
            if(!done&&active&&sent==limit&&limit-heard<=LOW)hold=true;
            if(hold&&(done||limit-heard>=RESERVE))hold=false;
            if(active&&(!run||over||hold)){track.pause();active=false;}
            // Signal current mixer volume without exceeding the platform's 0..1 API.
            float master=boost==0?0:nextGain;
            if(gain!=master){track.setVolume(master);gain=master;}
            synchronized(this){
                dLoops++;dLoopAt=now;dSent=sent;dPad=pad;dLimit=limit;dHeard=heard;dRaw=lastHead;dActive=active;dHold=hold;dRun=run;
                if(epoch==request){
                    position=heard;
                    if(ended!=over||waiting!=hold){ended=over;waiting=hold;change.run();}
                }
                if(closed)return;
                if(!playing||over||hold){wait(80);continue;}
            }
            if(rate!=nextRate){track.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(nextRate).setPitch(1));rate=nextRate;}
            int n=(int)Math.min(block.length,limit-sent),wrote=0;
            if(n>0){
                if(input.read(sent,block,n)!=n)throw new IOException("Préfixe PCM trop court.");
                if(boost!=1)for(int i=0;i<n;i++)block[i]=EstelleGain.playback(block[i],boost);
                wrote=write(track,block,n);sent+=wrote;
            }else if(done&&pad<TAIL){
                wrote=write(track,silence,(int)Math.min(silence.length,TAIL-pad));pad+=wrote;
            }
            if(!active&&sent+pad-heard>=prime){track.play();active=true;lastMove=now;}
            if(active&&now-lastMove>8000)throw new IOException("La sortie Estelle ne progresse plus.");
            if(wrote==0)Thread.sleep(8);
        }
    }
    private static int write(AudioTrack track,short[] data,int count)throws IOException {
        int n=track.write(data,0,count,AudioTrack.WRITE_NON_BLOCKING);
        if(n<0||n>count)throw new IOException("Écriture PCM : "+n);
        return n;
    }
    @Override public synchronized void close(){
        closed=true;playing=false;notifyAll();
        if(thread!=null)thread.interrupt();else if(input!=null){input.close();input=null;}
    }
}
