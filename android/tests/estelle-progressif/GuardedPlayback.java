package io.github.initdv.lectura;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.concurrent.CancellationException;
import org.json.JSONArray;
import org.json.JSONObject;

/** CI only: stream committed PCM from disk, never from a partly written phrase. */
final class GuardedPlayback implements AutoCloseable, VoiceRender.Prefix {
    static final int RATE=24_000, RESERVE_MS=6000, GUARD_MS=125, EOF_MS=250;
    private final long click;
    private final boolean progressive;
    private final Thread thread;
    private static final class Prefix {
        final File file; final long frames,at;
        final int phrases; final boolean sealed;
        Prefix(File file,long frames,long at,int phrases,boolean sealed){
            this.file=file;this.frames=frames;this.at=at;this.phrases=phrases;this.sealed=sealed;
        }
    }
    private volatile Prefix prefix=new Prefix(null,0,0,0,false);
    private volatile Throwable failure;
    private final JSONArray commits=new JSONArray(), trace=new JSONArray(), underrunEvents=new JSONArray(), pauses=new JSONArray();
    private long first=-1, ended=-1, startReserve=-1, startAt=-1, minReserve=Long.MAX_VALUE, waitMillis;
    private long written,head,padding,underruns;
    private int held;
    private boolean early;
    private String submittedHash;

    GuardedPlayback(long click,boolean progressive){
        this.click=click;this.progressive=progressive;
        thread=new Thread(this::run,"Estelle-PCM-progressif");thread.start();
    }
    @Override public synchronized void written(File file,long frames)throws IOException {
        Prefix p=prefix;
        if(p.sealed||p.file!=null&&!p.file.equals(file)||frames<=p.frames)throw new IOException("Préfixe de phrase incohérent.");
        prefix=new Prefix(file,frames,now(),p.phrases+1,false);
        commits.put(new JSONArray().put(prefix.at).put(frames).put(prefix.phrases));
        notifyAll();
    }
    synchronized void seal(Pcm pcm)throws IOException {
        Prefix p=prefix;
        if(p.sealed||p.file!=null&&(!p.file.equals(pcm.file)||p.frames!=pcm.frames)||pcm.rate!=RATE||pcm.channels!=1)
            throw new IOException("La fin du WAV ne correspond pas au préfixe lu.");
        prefix=new Prefix(pcm.file,pcm.frames,now(),p.phrases,true);notifyAll();
    }
    private static long frames(int millis){return millis*(long)RATE/1000;}
    private static long ms(long frames){return Math.round(frames*1000./RATE);}
    private long now(){return SystemClock.elapsedRealtime()-click;}
    private boolean canStart(Prefix p){
        // When generation cannot sustain 1.25× over the observed prefix (load included),
        // keep building a reserve, or simply wait for the complete WAV. No prediction of future phrases.
        return p.sealed||(progressive&&p.phrases>=3&&p.frames>=frames(RESERVE_MS)&&4*ms(p.frames)>=5*p.at);
    }
    private synchronized void signal(){notifyAll();}
    private synchronized void expect(boolean hold)throws Exception {
        long deadline=now()+25_000;
        while(failure==null&&(hold?held==0:first<0)){
            long left=deadline-now();if(left<=0)throw new IOException("Le témoin n’a pas observé "+(hold?"de pause de protection.":"de début audio."));
            wait(left);
        }
        checkError();
    }
    void expectPause()throws Exception {expect(true);}
    void expectStart()throws Exception {expect(false);}
    private void checkError()throws IOException {if(failure!=null)throw new IOException("Lecture PCM : "+failure,failure);}
    void await()throws Exception {thread.join();checkError();if(first<0||ended<0)throw new IOException("Chronologie de lecture incomplète.");}
    private void run(){
        try{
            File file;
            synchronized(this){while(!canStart(prefix))wait();file=prefix.file;}
            play(file);
        }catch(InterruptedException|CancellationException interrupted){Thread.currentThread().interrupt();}
        catch(Throwable error){failure=error;signal();}
    }
    private void play(File file)throws Exception {
        int min=AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if(min<=0)throw new IOException("Sortie mono 24 kHz indisponible.");
        AudioTrack track=new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(Math.max(min,RATE*2/3)).build();
        try(RandomAccessFile pcm=new RandomAccessFile(file,"r")){
            if(track.getState()!=AudioTrack.STATE_INITIALIZED)throw new IOException("AudioTrack non initialisé.");
            int prime=(int)Math.min(track.getBufferSizeInFrames(),frames(200));
            track.setStartThresholdInFrames(prime);
            byte[] bytes=new byte[(int)frames(50)*2],zero=new byte[bytes.length];
            BenchPlayback.Audibility audible=new BenchPlayback.Audibility(RATE);
            MessageDigest sha=MessageDigest.getInstance("SHA-256");
            boolean playing=false;
            long heldAt=-1,heldHead=0,lastAdvance=now(),lastTrace=-1000;
            int previousUnderruns=track.getUnderrunCount();
            while(true){
                Pcm.interrupted();
                Prefix p=prefix;long time=now();
                long at=Integer.toUnsignedLong(track.getPlaybackHeadPosition());
                if(at>head){head=at;lastAdvance=time;}
                if(head>written+padding)throw new IOException("Horloge de sortie après les trames soumises.");
                int count=track.getUnderrunCount();
                if(count>previousUnderruns){
                    int delta=count-previousUnderruns;underruns+=delta;
                    underrunEvents.put(new JSONObject().put("a_ms",time).put("tete_trames",head).put("produites_trames",p.frames)
                        .put("envoyees_trames",written).put("apres_synthese",p.sealed).put("nombre",delta));previousUnderruns=count;
                }
                if(first<0&&audible.frame>=0&&head>audible.frame){first=time;signal();}
                if(playing&&!p.sealed)minReserve=Math.min(minReserve,p.frames-head);
                if(startAt>=0&&time-lastTrace>=1000){
                    trace.put(new JSONArray().put(time).put(p.frames).put(written).put(head).put(playing));lastTrace=time;
                }
                if(p.sealed&&head>=p.frames||!progressive&&first>=0&&time-first>=200){ended=time;break;}
                // Pause without flushing. The short guard is taken *before* the committed prefix runs out.
                // This preserves the queued samples and prevents replay or skipping on resume.
                if(playing&&!p.sealed&&written==p.frames&&p.frames-head<=frames(GUARD_MS)){
                    track.pause();playing=false;heldAt=time;heldHead=head;held++;signal();
                }
                if(heldAt>=0&&!p.sealed&&p.frames-head<frames(RESERVE_MS)){
                    synchronized(this){if(prefix==p)wait(100);}
                    continue;
                }
                int n=(int)Math.min(bytes.length/2,p.frames-written);
                int sent=0;
                if(n>0){
                    pcm.seek(44+2*written);pcm.readFully(bytes,0,2*n);
                    sent=write(track,bytes,2*n);
                    if(sent>0){sha.update(bytes,0,sent);audible.append(bytes,sent);written+=sent/2;}
                }else if(p.sealed&&progressive&&padding<frames(EOF_MS)){
                    // Guard the real final frame against a queue underflow. Silence is output-only,
                    // never exported, never hashed as programme PCM; pause once the real end is reached.
                    sent=write(track,zero,(int)Math.min(zero.length,2*(frames(EOF_MS)-padding)));padding+=sent/2;
                }
                if(!playing&&written+padding-head>=Math.min(prime,p.frames+(p.sealed&&progressive?frames(EOF_MS):0)-head)){
                    track.play();playing=true;lastAdvance=now();
                    if(startAt<0){startAt=lastAdvance;startReserve=ms(p.frames-head);early=!p.sealed;}
                    if(heldAt>=0){long delay=lastAdvance-heldAt;waitMillis+=delay;
                        pauses.put(new JSONObject().put("pause_ms",heldAt).put("reprise_ms",lastAdvance)
                            .put("attente_ms",delay).put("tete_trames",heldHead).put("reserve_reprise_ms",ms(p.frames-head)));
                        heldAt=-1;
                    }
                }
                if(playing&&written>head&&time-lastAdvance>8000)throw new IOException("La tête AudioTrack ne progresse plus.");
                if(sent==0)Thread.sleep(8);
            }
            submittedHash=hex(sha.digest());
        }finally{try{if(track.getPlayState()==AudioTrack.PLAYSTATE_PLAYING)track.pause();}finally{track.release();}}
    }
    private static int write(AudioTrack track,byte[] data,int n)throws IOException {
        int sent=track.write(data,0,n,AudioTrack.WRITE_NON_BLOCKING);
        if(sent<0||(sent&1)!=0)throw new IOException("Écriture AudioTrack : "+sent);return sent;
    }
    static String hex(byte[] data){StringBuilder text=new StringBuilder();
        for(byte b:data)text.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return text.toString();}
    JSONObject measurement()throws Exception {
        return new JSONObject().put("premier_son_ms",first).put("fin_lecture_ms",ended).put("depart_ms",startAt)
            .put("depart_avant_wav",early).put("prebuffer_reel_ms",startReserve)
            .put("reserve_min_avant_fin_ms",minReserve==Long.MAX_VALUE?-1:ms(minReserve))
            .put("pauses_protection",held).put("attente_rebuffer_ms",waitMillis).put("underruns",underruns)
            .put("trames_soumises",written).put("tete_trames",head).put("garde_fin_trames_soumises",padding)
            .put("pcm_soumis_sha256",submittedHash);
    }
    JSONObject trace()throws Exception {return new JSONObject().put("prefixes_ms_trames_phrases",commits)
        .put("lecture_ms_produit_soumis_tete_actif",trace).put("pauses",pauses).put("underrun",underrunEvents);}
    @Override public void close(){
        thread.interrupt();boolean interrupted=false;
        while(thread.isAlive())try{thread.join();}catch(InterruptedException e){interrupted=true;}
        if(interrupted)Thread.currentThread().interrupt();
    }
}
