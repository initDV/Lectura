package io.github.initdv.lectura;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.concurrent.CancellationException;

/** Read only the committed prefix. The producer never waits on AudioTrack. */
final class BenchPlayback implements AutoCloseable,VoiceRender.Prefix {
    static final int PREBUFFER_MS=10_000, POLL_MS=12, GAP_MS=60;
    private final long click;
    private final int rate;
    private final boolean progressive,entire;
    private final Thread thread;
    private File source;
    private long ready;
    private boolean complete;
    private volatile long firstMs=-1;
    private long gaps,waitMs,underruns;
    private Exception error;
    BenchPlayback(long click,int rate,boolean progressive,boolean entire){
        this.click=click;this.rate=rate;this.progressive=progressive;this.entire=entire||progressive;
        thread=new Thread(this::run,"Banc-sortie-audio");thread.start();
    }
    @Override public synchronized void written(File partial,long frames)throws IOException {
        if(source!=null&&!source.equals(partial)||frames<ready||complete)throw new IOException("Préfixe WAV incohérent.");
        source=partial;ready=frames;notifyAll();
    }
    synchronized void finish(Pcm wave)throws IOException {written(wave.file,wave.frames);complete=true;notifyAll();}
    private synchronized long frames(){return ready;}
    private synchronized boolean done(){return complete;}
    long first(){return firstMs;}
    long gaps(){return gaps;}
    long waits(){return waitMs;}
    long underruns(){return underruns;}
    void await()throws Exception {thread.join();if(error!=null)throw error;if(firstMs<0)throw new IOException("Aucun premier son mesuré.");}
    private void run(){
        try{
            File file;
            synchronized(this){
                long buffer=rate*(long)PREBUFFER_MS/1000;
                while(!complete&&(!progressive||ready<buffer))wait();file=source;
            }
            play(file);
        }catch(InterruptedException|CancellationException e){Thread.currentThread().interrupt();}
        catch(Exception e){error=e;}
    }
    private void play(File file)throws Exception {
        int min=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if(min<=0)throw new IOException("Sortie PCM indisponible à "+rate+" Hz.");
        AudioTrack track=new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(Math.max(min,rate/5*2)).build();
        try(RandomAccessFile pcm=new RandomAccessFile(file,"r")){
            if(track.getState()!=AudioTrack.STATE_INITIALIZED)throw new IOException("AudioTrack non initialisé.");
            track.setStartThresholdInFrames(Math.max(1,Math.min(track.getBufferSizeInFrames(),rate/40)));
            byte[] bytes=new byte[2*Math.max(1,rate/20)];
            Audibility audible=new Audibility(rate);
            long submitted=0,head=0,lastAdvance=SystemClock.elapsedRealtime(),starved=-1;
            boolean playing=false;
            while(true){
                Pcm.interrupted();long now=SystemClock.elapsedRealtime();
                boolean finished=done();long available=frames();
                long next=Integer.toUnsignedLong(track.getPlaybackHeadPosition());
                if(next>head){head=next;lastAdvance=now;}
                if(firstMs<0&&audible.frame>=0&&head>audible.frame)firstMs=now-click;
                // Only count playback drains caused by the producer; ignore silence in the WAV and the final drain.
                if(playing&&!finished&&head>=submitted&&submitted==available){if(starved<0)starved=now;}
                else if(starved>=0&&head<submitted){
                    long pause=now-starved;if(pause>=GAP_MS){gaps++;waitMs+=pause;}starved=-1;
                }
                if((finished&&head>=available)||(!entire&&firstMs>=0&&now-click-firstMs>=200))break;
                int n=(int)Math.min(bytes.length/2,available-submitted);
                if(n>0){
                    pcm.seek(44+2*submitted);pcm.readFully(bytes,0,2*n);
                    int sent=track.write(bytes,0,2*n,AudioTrack.WRITE_NON_BLOCKING);
                    if(sent<0||(sent&1)!=0)throw new IOException("Écriture AudioTrack : "+sent);
                    if(sent>0){
                        audible.append(bytes,sent);submitted+=sent/2;
                        if(!playing){track.play();playing=true;lastAdvance=now;}
                    }
                }
                if(submitted>head&&now-lastAdvance>8000&&starved<0)throw new IOException("L’horloge audio n’avance pas.");
                if(n==0)lastAdvance=now; // Waiting for synthesis is not a stuck device.
                SystemClock.sleep(POLL_MS);
            }
            underruns=track.getUnderrunCount();
        }finally{try{if(track.getPlayState()==AudioTrack.PLAYSTATE_PLAYING)track.pause();}finally{track.release();}}
    }
    static final class Audibility {
        private final int window;
        private long count,squares;
        private int used;
        long frame=-1;
        Audibility(int rate){window=Math.max(1,rate/250);}
        void append(byte[] bytes,int n){
            for(int i=0;i<n&&frame<0;i+=2){
                int s=(short)((bytes[i]&255)|(bytes[i+1]<<8));squares+=(long)s*s;count++;
                if(++used==window){if(squares>=window*96L*96)frame=count-window;squares=0;used=0;}
            }
        }
    }
    @Override public void close(){
        thread.interrupt();boolean interrupted=false;
        while(thread.isAlive())try{thread.join();}catch(InterruptedException e){interrupted=true;}
        if(interrupted)Thread.currentThread().interrupt();
    }
}
