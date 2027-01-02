package io.github.initdv.lectura;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Picture;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLExt;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.os.SystemClock;
import android.view.Surface;
import org.json.JSONObject;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;

/** Native MP4 (AVC/HEVC + AAC) and WebM (VPx + Opus) recording. */
final class MediaExport {
    /** Cadence par défaut ; l’export peut aussi être à 60 i/s (voir {@link Recording#fps}). */
    static final int FPS=30;
    private static final String AVC=MediaFormat.MIMETYPE_VIDEO_AVC,HEVC=MediaFormat.MIMETYPE_VIDEO_HEVC,
        VP8=MediaFormat.MIMETYPE_VIDEO_VP8,VP9=MediaFormat.MIMETYPE_VIDEO_VP9,AAC=MediaFormat.MIMETYPE_AUDIO_AAC,OPUS=MediaFormat.MIMETYPE_AUDIO_OPUS;
    enum Quality {
        HD("720p",1280,720,720),UHD("4k",3840,2160,2160);
        static final String KEY="qualiteVideo";
        final String id;private final int large,small,square;
        Quality(String id,int large,int small,int square){this.id=id;this.large=large;this.small=small;this.square=square;}
        static Quality from(String id){return UHD.id.equals(id)?UHD:HD;}
        int width(boolean portrait){return portrait?small:large;}
        int height(boolean portrait){return portrait?large:small;}
        int width(String ratio){return "1:1".equals(ratio)?square:"9:16".equals(ratio)?small:large;}
        int height(String ratio){return "1:1".equals(ratio)?square:"9:16".equals(ratio)?large:small;}
        String label(boolean portrait){return label(portrait?"9:16":"16:9");}
        String label(String ratio){return (this==UHD?"4K UHD":"HD")+" · "+dimensions(width(ratio),height(ratio));}
    }
    static String dimensions(int w,int h){return w+" × "+h;}
    /** Facts from the muxed file, not its requested resolution or the codec's nominal rate. */
    static final class VideoInfo {
        final int width,height,images;
        final long durationMs,ptsSpanUs;
        final String video,audio;
        VideoInfo(int w,int h,long duration,String v,String a,int count,long span){
            width=w;height=h;durationMs=duration;video=v;audio=a;images=count;ptsSpanUs=span;
        }
        double averageFps(){return images>=2&&ptsSpanUs>=1_000_000?(images-1)*1_000_000./ptsSpanUs:0;}
        JSONObject json(){
            JSONObject out=new JSONObject();
            Refs.put(out,"width",width);Refs.put(out,"height",height);Refs.put(out,"durationMs",durationMs);
            Refs.put(out,"video",video);Refs.put(out,"audio",audio);Refs.put(out,"images",images);Refs.put(out,"ptsSpanUs",ptsSpanUs);
            return out;
        }
        static VideoInfo fromJson(JSONObject in){
            if(in==null)return null;
            int w=in.optInt("width"),h=in.optInt("height"),n=in.optInt("images");
            long ms=in.optLong("durationMs"),span=in.optLong("ptsSpanUs");
            String v=in.optString("video"),a=in.optString("audio");
            if(w<=0||h<=0||ms<=0||n<1||span<0||!(v.equals(AVC)||v.equals(HEVC)||v.equals(VP8)||v.equals(VP9))
                ||!(a.isEmpty()||a.equals(AAC)||a.equals(OPUS)))return null;
            return new VideoInfo(w,h,ms,v,a,n,span);
        }
    }
    private static boolean uhd(int w,int h){return Math.max(w,h)>=3840||(long)w*h>1920L*1080;}
    static final class Unavailable extends IOException {
        Unavailable(int w,int h,int fps,Exception cause){super("Aucun encodeur vidéo utilisable en "+dimensions(w,h)+" à "+fps+" i/s.",cause);}
    }
    static final class Format {
        final String video,audio,ext,mime;
        final int container;
        String videoCodec,audioCodec;
        int bitRate;
        Format(String video,boolean webm){this.video=video;audio=webm?OPUS:AAC;ext=webm?"webm":"mp4";mime="video/"+ext;
            container=webm?MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM:MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4;}
    }
    static List<Format> available(int w,int h,boolean withAudio,int channels,int rate){return available(w,h,withAudio,channels,rate,FPS);}
    static List<Format> available(int w,int h,boolean withAudio,int channels,int rate,int fps){
        List<Format> out=new ArrayList<>(),software=new ArrayList<>();MediaCodecList codecs=new MediaCodecList(MediaCodecList.REGULAR_CODECS);
        boolean uhd=uhd(w,h);MediaCodecInfo[] infos=codecs.getCodecInfos();
        for(String id:uhd?new String[]{AVC,HEVC,VP9,VP8}:new String[]{AVC,VP9,VP8}){
            boolean webm=id.equals(VP9)||id.equals(VP8);
            String sound=withAudio?codecs.findEncoderForFormat(audio(new Format(id,webm),channels,rate)):null;
            if(withAudio&&sound==null)continue;
            for(MediaCodecInfo info:infos){
                if(!info.isEncoder()||info.isAlias())continue;
                try{
                    MediaCodecInfo.CodecCapabilities caps=info.getCapabilitiesForType(id);
                    MediaCodecInfo.VideoCapabilities video=caps.getVideoCapabilities();
                    if(video==null||!video.areSizeAndRateSupported(w,h,fps))continue;
                    Format f=new Format(id,webm);f.videoCodec=info.getName();f.audioCodec=sound;
                    f.bitRate=video.getBitrateRange().clamp(uhd?id.equals(AVC)?24_000_000:16_000_000:1_200_000);
                    if(caps.isFormatSupported(video(f,w,h,fps))) (uhd&&!info.isHardwareAccelerated()?software:out).add(f);
                }catch(IllegalArgumentException ignored){/* The codec may not implement this MIME type. */}
            }
        }
        out.addAll(software);return out;
    }
    private static MediaFormat video(Format f,int w,int h,int fps){
        MediaFormat m=MediaFormat.createVideoFormat(f.video,w,h);m.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        m.setInteger(MediaFormat.KEY_FRAME_RATE,fps);m.setInteger(MediaFormat.KEY_BIT_RATE,f.bitRate);m.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,2);
        m.setInteger(MediaFormat.KEY_COLOR_RANGE,MediaFormat.COLOR_RANGE_LIMITED);m.setInteger(MediaFormat.KEY_COLOR_STANDARD,MediaFormat.COLOR_STANDARD_BT709);
        m.setInteger(MediaFormat.KEY_COLOR_TRANSFER,MediaFormat.COLOR_TRANSFER_SDR_VIDEO);
        // UHD AVC encoders may only expose higher profiles. Still prevent B-frames in MP4.
        if(f.video.equals(AVC)&&!uhd(w,h))m.setInteger(MediaFormat.KEY_PROFILE,MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline);
        else if(f.video.equals(AVC)||f.video.equals(HEVC))m.setInteger(MediaFormat.KEY_MAX_B_FRAMES,0);
        return m;
    }
    private static int sampleRate(Format f,int rate){return f.audio.equals(OPUS)||rate>48000||rate<8000?48000:rate;}
    private static MediaFormat audio(Format f,int ch,int rate){
        MediaFormat m=MediaFormat.createAudioFormat(f.audio,sampleRate(f,rate),ch);
        m.setInteger(MediaFormat.KEY_BIT_RATE,ch==2?160000:96000);m.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,16384);
        if(f.audio.equals(AAC))m.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        return m;
    }
    private static final class Frame {
        final Picture scene;final long us;
        Frame(Picture scene,long time){this.scene=scene;us=time;}
    }
    /** Timed slices from the audio-only clock. The listening gain and mute are intentionally not copied. */
    static final class Mark {
        final long us;final double sourceMs,rate;final boolean playing;
        Mark(long us,double sourceMs,double rate,boolean playing){this.us=us;this.sourceMs=sourceMs;this.rate=rate;this.playing=playing;}
    }
    static final class Recording {
        /** Test de sûreté seulement : pause de l’encodeur après chaque image, en ms. Toujours 0 dans l’application. */
        static volatile long testEncodeDelayMs;
        final int w,h;volatile int fps;final File dir;final Pcm sound;
        private Frame next;
        // Grille de cadence (une par segment : une bascule commence sur la case suivante), décideur en mode automatique,
        // et cadence réellement obtenue sur 2 s.
        private final FrameCadence.Grid grid;private FrameCadence.Governor governor;private long evaluatedMs=-1000000;
        private final FrameCadence.Stats delivered=new FrameCadence.Stats(400);
        private Picture spare;
        private boolean stopped,cancelled,begun;
        private long stopAt;
        private volatile String timings="";
        /** Résumé du rafraîchissement de l’hologramme pendant cet export (diagnostic). */
        volatile String holoNote="";
        // Pour le message de fluidité : images réellement encodées, durée, et images sautées (lues et écrites sur le fil de l’interface).
        private volatile int encodedFrames;private volatile double seconds;private int skipped;
        private VideoInfo info;
        private final ArrayList<Mark> marks=new ArrayList<>();
        String timings(){return timings;}
        /** Images par seconde réellement encodées, et nombre d’images sautées pendant l’enregistrement. */
        String fluency(){
            double rate=seconds>0?encodedFrames/seconds:0;
            return String.format(Locale.ROOT,"%.1f i/s · %d images sautées · %d bascules de cadence",rate,skipped,grid.changes());
        }
        VideoInfo info(){return info;}
        Recording(int w,int h,File dir,Pcm sound)throws IOException{this(w,h,dir,sound,FPS);}
        Recording(int w,int h,File dir,Pcm sound,int fps)throws IOException{
            this.w=w;this.h=h;this.fps=fps;this.grid=new FrameCadence.Grid(fps);this.dir=dir;this.sound=sound==null?null:new Pcm(sound.file,sound.channels,sound.rate,sound.frames,false);
        }
        /** Images encodées et images sautées, pour le diagnostic et le message de fin. */
        int encodedFrames(){return encodedFrames;}
        int skippedFrames(){return skipped;}
        /**
         * Prend l’image due à {@code nowUs} sur la grille de cadence. Les tours sans image (rendu en retard,
         * image abandonnée) sont comptés comme sautés. Retourne false si rien n’a été pris.
         */
        // Pas de verrou ici : le dessin de la scène ne doit pas bloquer l’encodeur. Seul le fil d’interface appelle cette méthode.
        boolean submit(long nowUs,java.util.function.Consumer<Picture> record){
            return submitAt(nowUs,(picture,at)->record.accept(picture));
        }
        /** Comme {@link #submit}, mais l’image reçoit aussi son instant de sortie, pour la dater dans la vidéo. */
        boolean submitAt(long nowUs,java.util.function.ObjLongConsumer<Picture> record){
            long us=grid.due(nowUs);if(us<0)return false;
            Picture picture=buffer();if(picture==null)return false;
            int gap=grid.missed(us);
            record.accept(picture,us);skipped+=gap;
            offer(picture,us);grid.commit(us);delivered.mark(nowUs/1000.0);
            return true;
        }
        /**
         * Position de la source (ms) à l’instant de sortie {@code us}, avec la même règle que {@link AudioMix} :
         * la dernière marque avant {@code us} avance à sa vitesse, ou reste figée en pause. -1 sans marque.
         */
        synchronized double sourceMsAt(long us){
            Mark current=null;
            for(Mark m:marks){if(m.us>us)break;current=m;}
            if(current==null)return -1;
            return current.playing?current.sourceMs+(us-current.us)/1000.0*current.rate:current.sourceMs;
        }
        /** Cadence automatique : la cible suit ce que l’appareil tient, plafonnée à 60 i/s. */
        void enableAutomatic(){governor=FrameCadence.Governor.forExport(fps);}
        boolean automatic(){return governor!=null;}
        /** Bascules de cadence pendant l’export. */
        int switches(){return grid.changes();}
        String governorReason(){return governor==null?"":governor.reason();}
        /**
         * Mode automatique : une évaluation par seconde. La cadence obtenue sur 2 s et le niveau thermique décident ;
         * une bascule commence sur la case suivante, de sorte que la vidéo reste régulière dans chaque segment.
         * Appelée depuis le fil d’interface, comme {@link #submit}.
         */
        void evaluate(long nowUs,java.util.function.IntSupplier thermal){
            if(governor==null||nowUs/1000-evaluatedMs<1000)return;
            long nowMs=nowUs/1000;evaluatedMs=nowMs;
            FrameCadence.Stats.Summary s=delivered.summary(nowMs,2000,FrameCadence.intervalMs(fps,60));
            double achieved=s.frames>=4?s.fps:s.frames/2.0;
            int target=governor.update(nowMs,achieved,thermal.getAsInt());
            if(target!=fps){grid.switchTo(target,nowUs);fps=target;}
        }
        boolean uhd(){return MediaExport.uhd(w,h);}
        // The scene thread submits only vector commands. Keep one pending picture
        // and never wait for the encoder on the UI thread.
        private boolean room(){return !stopped&&!cancelled&&next==null;}
        synchronized Picture buffer(){
            if(!room())return null;
            Picture p=spare;spare=null;return p==null?new Picture():p;
        }
        // Une image offerte pendant que l’encodeur travaille encore est abandonnée : elle compte comme sautée.
        /** Diagnostic : images acceptées par l’encodeur, « ms:source:hologramme » (hologramme « - » si aucun, « (vide) » si non dessiné). */
        private final StringBuilder accepted=new StringBuilder();
        /** Diagnostic : hologramme de l’image en cours de prise (posé par le dessin, avant l’offre à l’encodeur). */
        volatile String frameHolo="-";
        synchronized void offer(Picture p,long us){
            if(room()){next=new Frame(p,us);notifyAll();accepted.append(String.format(java.util.Locale.ROOT," %d:%.0f:%s",us/1000,sourceMsAt(us),frameHolo));}
            else skipped++;
        }
        /** Diagnostic : liste des images acceptées par l’encodeur (voir {@link #offer}). */
        synchronized String accepted(){return accepted.toString();}
        synchronized void skip(long count){skipped+=(int)Math.max(0,count);}
        synchronized void mark(Mark mark){if(!stopped&&!cancelled&&sound!=null)marks.add(mark);}
        synchronized void end(long us){stopped=true;stopAt=us;spare=null;notifyAll();}
        synchronized void cancel(){
            if(cancelled)return;cancelled=true;next=null;spare=null;
            if(!begun&&sound!=null)sound.close();notifyAll();
        }
        synchronized void check(){if(cancelled||Thread.currentThread().isInterrupted())throw new CancellationException();}
        private synchronized Frame take()throws InterruptedException {
            while(!stopped&&!cancelled&&next==null)wait(100);check();Frame f=next;next=null;return f;
        }
        private synchronized void used(Picture picture){if(!cancelled&&!stopped&&spare==null)spare=picture;}
        File run(String forcedExt,Runnable started)throws Exception {
            synchronized(this){check();begun=true;}
            File video=null,audio=null,merged=null,finalFile=null;
            try{
                List<Format> choices=available(w,h,sound!=null,sound==null?1:sound.channels,sound==null?48000:sound.rate,fps);
                Format f=null;VideoEncoder encoder=null;Exception error=null;
                for(Format candidate:choices){if(forcedExt!=null&&!candidate.ext.equals(forcedExt))continue;
                    check();video=File.createTempFile("lecture-video-","."+candidate.ext,dir);
                    try{encoder=new VideoEncoder(candidate,w,h,fps,video);f=candidate;break;}
                    catch(Exception e){if(error!=null)e.addSuppressed(error);error=e;video.delete();video=null;}}
                if(encoder==null)throw new Unavailable(w,h,fps,error);
                long last=0,rasterNs=0,uploadNs=0,feedNs=0;int n=0;
                try(VideoEncoder destination=encoder){
                    check();
                    // One full-resolution bitmap, owned and rasterized by the encoder worker.
                    Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                    try{
                        Canvas canvas=new Canvas(bitmap);check();started.run();
                        while(true){Frame frame=take();if(frame==null)break;
                            long draw=System.nanoTime();
                            try{canvas.drawPicture(frame.scene);}finally{used(frame.scene);}
                            long feed=System.nanoTime();rasterNs+=feed-draw;
                            uploadNs+=destination.write(bitmap,frame.us);feedNs+=System.nanoTime()-feed;
                            n++;last=frame.us;
                            long pause=testEncodeDelayMs;if(pause>0)Thread.sleep(pause);
                        }
                    }finally{bitmap.recycle();}
                    if(n==0)throw new IOException("Enregistrement vide.");
                    destination.end();
                }
                check();long length=Math.max(last+1_000_000/fps,stopAt);
                if(sound!=null){audio=File.createTempFile("lecture-audio-","."+(f.ext.equals("webm")?"webm":"m4a"),dir);encodeAudio(f,sound,length,new ArrayList<>(marks),audio);
                    merged=File.createTempFile("lectura-","."+f.ext,dir);join(f,video,audio,merged);
                }else{merged=video;video=null;}
                if(f.ext.equals("mp4"))fastStart(merged);
                info=verify(merged,f,w,h,sound!=null);check();
                // Diagnostic wall time per submitted frame, not the codec's asynchronous CPU time.
                encodedFrames=n;seconds=length/1_000_000.;
                timings=String.format(Locale.ROOT,"%d images (%.1f i/s), raster %.2f ms, transfert GL %.2f ms, soumission GL/codec %.2f ms par image",
                    n,n*1_000_000./length,rasterNs/(n*1_000_000.),uploadNs/(n*1_000_000.),(feedNs-uploadNs)/(n*1_000_000.));
                finalFile=merged;return finalFile;
            }finally{
                cancel();if(sound!=null)sound.close();if(video!=null)video.delete();if(audio!=null)audio.delete();if(merged!=null&&merged!=finalFile)merged.delete();
            }
        }
    }
    private static final class VideoEncoder implements AutoCloseable {
        MediaCodec codec;
        Surface window;
        Egl egl;
        Track output;
        VideoEncoder(Format f,int w,int h,int fps,File file)throws Exception {
            try {
                codec=MediaCodec.createByCodecName(f.videoCodec);codec.configure(video(f,w,h,fps),null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
                window=codec.createInputSurface();egl=new Egl(window,w,h);codec.start();output=new Track(file,f.container);
            }catch(Exception|OutOfMemoryError e){try{close();}catch(Exception cleanup){e.addSuppressed(cleanup);}throw e;}
        }
        long write(Bitmap frame,long us)throws IOException{
            output.drain(codec,0);long upload=egl.blit(frame,us);output.drain(codec,0);return upload;
        }
        void end()throws IOException {codec.signalEndOfInputStream();output.untilEnd(codec);output.finish();}
        @Override public void close(){
            if(output!=null)output.close();if(egl!=null)egl.close();if(window!=null)window.release();if(codec!=null)codec.release();
        }
    }
    private static final class Track implements AutoCloseable {
        final MediaMuxer muxer;final MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int track=-1;
        boolean done,started;
        Track(File file,int format)throws IOException{muxer=new MediaMuxer(file.getPath(),format);}
        boolean drain(MediaCodec codec,long wait)throws IOException{
            boolean active=false;
            while(true){Pcm.interrupted();int index=codec.dequeueOutputBuffer(info,wait);if(index==MediaCodec.INFO_TRY_AGAIN_LATER)return active;
                active=true;wait=0;
                if(index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){if(track>=0)throw new IOException("Le format de l'encodeur a changé.");
                    track=muxer.addTrack(codec.getOutputFormat());muxer.start();started=true;}
                else if(index>=0){
                    try{if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
                        ByteBuffer b=codec.getOutputBuffer(index);if(!started||b==null)throw new IOException("Piste non initialisée.");
                        b.position(info.offset).limit(info.offset+info.size);muxer.writeSampleData(track,b,info);}
                        if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0){done=true;return true;}
                    }finally{codec.releaseOutputBuffer(index,false);}
                }
            }
        }
        void untilEnd(MediaCodec codec)throws IOException{
            long time=SystemClock.elapsedRealtime();while(!done){if(drain(codec,20000))time=SystemClock.elapsedRealtime();if(SystemClock.elapsedRealtime()-time>8000)throw new IOException("L'encodeur ne répond plus.");}
        }
        void finish()throws IOException{if(!started)throw new IOException("Aucune piste encodée.");muxer.stop();started=false;}
        @Override public void close(){if(started)try{muxer.stop();}catch(Exception ignored){}muxer.release();}
    }
    private static void encodeAudio(Format f,Pcm sound,long us,List<Mark> marks,File out)throws IOException {
        int rate=sampleRate(f,sound.rate);long total=Math.max(1,Math.round(us*rate/1_000_000.));
        MediaCodec codec=MediaCodec.createByCodecName(f.audioCodec);
        try(Track track=new Track(out,f.container)){
            codec.configure(audio(f,sound.channels,sound.rate),null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);codec.start();
            AudioMix mix=new AudioMix(sound,rate,marks);long clock=SystemClock.elapsedRealtime();long at=0;
            while(at<total){Pcm.interrupted();int index=codec.dequeueInputBuffer(10000);
                if(index>=0){ByteBuffer b=codec.getInputBuffer(index);if(b==null)throw new IOException("Encodeur audio indisponible.");b.clear();b.order(ByteOrder.LITTLE_ENDIAN);
                    int n=(int)Math.min(total-at,Math.min(1024,b.remaining()/(sound.channels*2)));mix.fill(at,n,b);
                    codec.queueInputBuffer(index,0,n*sound.channels*2,at*1_000_000/rate,0);at+=n;clock=SystemClock.elapsedRealtime();
                }
                track.drain(codec,0);if(SystemClock.elapsedRealtime()-clock>8000)throw new IOException("L’encodeur audio ne répond plus.");
            }
            int index;clock=SystemClock.elapsedRealtime();while((index=codec.dequeueInputBuffer(10000))<0){track.drain(codec,0);if(SystemClock.elapsedRealtime()-clock>8000)throw new IOException("Piste audio incomplète.");}
            codec.queueInputBuffer(index,0,0,at*1_000_000/rate,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            track.untilEnd(codec);track.finish();
        }finally{codec.release();}
    }
    /** Overlap-aligned 20 ms grains at non-unit playback speeds; at unit speed samples map directly. */
    private static final class AudioMix {
        final Pcm sound;final int rate,hop,ch;final List<Mark> marks;
        int span=-1;long spanFrame;double first,grain=-1,old=-1;long block=-1;
        long cacheStart=-1;int count;final short[] cache;
        AudioMix(Pcm sound,int rate,List<Mark> marks){this.sound=sound;this.rate=rate;this.marks=marks;ch=sound.channels;hop=rate/50;cache=new short[16384*ch];}
        void fill(long offset,int n,ByteBuffer target)throws IOException{
            for(long i=offset;i<offset+n;i++){
                long us=i*1_000_000/rate;int before=span;while(span+1<marks.size()&&marks.get(span+1).us<=us)span++;
                Mark m=span<0?null:marks.get(span);if(m==null||!m.playing){for(int k=0;k<ch;k++)target.putShort((short)0);continue;}
                if(span!=before){spanFrame=(m.us*rate+999999)/1_000_000;first=m.sourceMs*sound.rate/1000;block=-1;old=-1;}
                double srcStep=sound.rate/(double)rate;long local=Math.max(0,i-spanFrame);
                if(Math.abs(m.rate-1)<.001){for(int k=0;k<ch;k++)target.putShort(sample(first+local*srcStep,k));continue;}
                long pos=local/hop;int within=(int)(local%hop);
                if(pos!=block){
                    old=grain;double wanted=first+pos*hop*srcStep*m.rate;grain=wanted;
                    if(block>=0){double best=-2;int search=sound.rate/200,step=Math.max(1,sound.rate/4000);
                        for(int s=-search;s<=search;s+=3*step){double dot=0,aa=1,bb=1;
                            for(int q=0;q<hop;q+=5*step){double x=sample(old+(hop+q)*srcStep,0),y=sample(wanted+s+q*srcStep,0);dot+=x*y;aa+=x*x;bb+=y*y;}
                            double score=dot/Math.sqrt(aa*bb)-.01*Math.abs(s)/(search+1);if(score>best){best=score;grain=wanted+s;}
                        }
                    }
                    block=pos;
                }
                for(int k=0;k<ch;k++){short x=sample(grain+within*srcStep,k);double t=within/(double)hop;
                    target.putShort(old<0?(short)(x*t):(short)Math.round(sample(old+(hop+within)*srcStep,k)*(1-t)+x*t));}
            }
        }
        private short sample(double at,int channel)throws IOException{
            long i=(long)Math.floor(at);if(i<0||i>=sound.frames)return 0;
            if(i<cacheStart||i+1>=cacheStart+count){cacheStart=Math.max(0,i-4096);count=sound.read(cacheStart,cache,cache.length/ch);}
            int index=(int)((i-cacheStart)*ch+channel);short a=cache[index],b=i+1<sound.frames?cache[index+ch]:0;return (short)Math.round(a+(b-a)*(at-i));
        }
    }
    private static void join(Format f,File video,File audio,File out)throws IOException{
        MediaExtractor v=new MediaExtractor(),a=new MediaExtractor();MediaMuxer m=null;boolean started=false;
        try{
            v.setDataSource(video.getPath());a.setDataSource(audio.getPath());
            if(v.getTrackCount()!=1||a.getTrackCount()!=1)throw new IOException("Pistes vidéo/audio incomplètes.");
            v.selectTrack(0);a.selectTrack(0);m=new MediaMuxer(out.getPath(),f.container);int vt=m.addTrack(v.getTrackFormat(0)),at=m.addTrack(a.getTrackFormat(0));m.start();started=true;
            ByteBuffer buf=ByteBuffer.allocateDirect(2*1024*1024);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            while(v.getSampleTime()>=0||a.getSampleTime()>=0){
                Pcm.interrupted();boolean fromVideo=a.getSampleTime()<0||v.getSampleTime()>=0&&v.getSampleTime()<=a.getSampleTime();MediaExtractor src=fromVideo?v:a;
                buf.clear();long size=src.getSampleSize();if(size>16*1024*1024)throw new IOException("Image encodée trop volumineuse.");if(size>buf.capacity())buf=ByteBuffer.allocateDirect((int)size);
                int got=src.readSampleData(buf,0);if(got<0)break;info.set(0,got,src.getSampleTime(),(src.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);
                m.writeSampleData(fromVideo?vt:at,buf,info);src.advance();
            }
            m.stop();started=false;
        }finally{if(m!=null){if(started)try{m.stop();}catch(Exception ignored){}m.release();}v.release();a.release();}
    }
    static VideoInfo verify(File file,Format f,int w,int h,boolean withAudio)throws IOException {
        int images=0;long first=0,last=-1;boolean ordered=true;String audio="";
        MediaExtractor ex=new MediaExtractor();try {
            ex.setDataSource(file.getPath());int video=-1;
            for(int i=0;i<ex.getTrackCount();i++){
                MediaFormat x=ex.getTrackFormat(i);String mime=x.getString(MediaFormat.KEY_MIME);
                if(f.video.equals(mime)&&x.getInteger(MediaFormat.KEY_WIDTH)==w&&x.getInteger(MediaFormat.KEY_HEIGHT)==h)video=i;
                if(f.audio.equals(mime))audio=mime;
            }
            if(video<0||withAudio&&audio.isEmpty())throw new IOException("Les pistes encodées ne correspondent pas au format demandé.");
            ex.selectTrack(video);
            for(long pts;(pts=ex.getSampleTime())>=0;){
                Pcm.interrupted();
                if(images++==0)first=pts;else if(pts<=last)ordered=false;
                last=pts;
                if(!ex.advance())break;
            }
            if(images==0)throw new IOException("La piste vidéo est vide.");
        }finally{ex.release();}
        try(MediaMetadataRetriever r=new MediaMetadataRetriever()){
            r.setDataSource(file.getPath());String raw=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long duration=raw==null?0:Long.parseLong(raw);
            if(duration<=0)throw new IOException("La durée de la vidéo est illisible.");
            // Verify decoding without retaining another full-resolution ARGB image.
            Bitmap frame=uhd(w,h)?r.getScaledFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,w/6,h/6)
                :r.getFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if(frame==null)throw new IOException("La première image de la vidéo est illisible.");frame.recycle();
            return new VideoInfo(w,h,duration,f.video,audio,images,ordered?last-first:0);
        }
    }
    /** Move a generated MP4's moov ahead of mdat and relocate all chunk offsets. */
    private static void fastStart(File input)throws IOException {
        File result=File.createTempFile("faststart-",".mp4",input.getParentFile());boolean move=false;
        try(RandomAccessFile f=new RandomAccessFile(input,"r")){
            long moov=-1,head=0,mdat=-1,length=0;
            for(long n=0;n+8<=f.length();){f.seek(n);long s=f.readInt()&0xffffffffL;int kind=f.readInt();long header=8;
                if(s==1){s=f.readLong();header=16;}if(s==0)s=f.length()-n;if(s<header||s>f.length()-n)throw new IOException("Boîte MP4 invalide.");
                if(kind==four("ftyp"))head=n+s;else if(kind==four("mdat"))mdat=n;else if(kind==four("moov")){moov=n;length=s;}n+=s;
            }
            if(moov<0||mdat<0)throw new IOException("Index MP4 introuvable.");if(moov<mdat)return;
            if(length>32*1024*1024||head>mdat)throw new IOException("Index MP4 trop grand.");
            ByteBuffer b=ByteBuffer.allocate((int)length);f.seek(moov);f.readFully(b.array());fixOffsets(b,0,(int)length,head,moov,length);
            try(RandomAccessFile out=new RandomAccessFile(result,"rw")){copy(f,out,0,head);out.write(b.array());copy(f,out,head,moov-head);copy(f,out,moov+length,f.length()-moov-length);}move=true;
        }finally{if(!move)result.delete();}
        try{Files.move(result.toPath(),input.toPath(),StandardCopyOption.REPLACE_EXISTING);}finally{result.delete();}
    }
    private static void fixOffsets(ByteBuffer b,int a,int end,long head,long moov,long shift)throws IOException{
        for(int i=a;i+8<=end;){long n=b.getInt(i)&0xffffffffL;int kind=b.getInt(i+4),h=8;if(n==1){n=b.getLong(i+8);h=16;}if(n==0)n=end-i;
            if(n<h||n>end-i)throw new IOException("Index MP4 invalide.");int p=i+h;
            if(kind==four("moov")||kind==four("trak")||kind==four("mdia")||kind==four("minf")||kind==four("stbl"))fixOffsets(b,p,(int)(i+n),head,moov,shift);
            else if(kind==four("stco")||kind==four("co64")){
                int len=kind==four("stco")?4:8,count=b.getInt(p+4);if(count<0||count*(long)len>n-h-8)throw new IOException("Offsets MP4 invalides.");
                for(int j=0;j<count;j++){int k=p+8+j*len;long old=len==4?b.getInt(k)&0xffffffffL:b.getLong(k);
                    if(old>=head&&old<moov){long adjusted=old+shift;if(len==4){if(adjusted>0xffffffffL)throw new IOException("MP4 trop grand.");b.putInt(k,(int)adjusted);}else b.putLong(k,adjusted);}}
            }
            i+=n;
        }
    }
    private static int four(String s){return ByteBuffer.wrap(s.getBytes(StandardCharsets.US_ASCII)).getInt();}
    private static void copy(RandomAccessFile a,RandomAccessFile b,long offset,long size)throws IOException{
        a.seek(offset);byte[] bytes=new byte[65536];while(size>0){Pcm.interrupted();int n=(int)Math.min(size,bytes.length);a.readFully(bytes,0,n);b.write(bytes,0,n);size-=n;}
    }
    private static final class Egl implements AutoCloseable {
        private static final int EGL_RECORDABLE_ANDROID=0x3142;
        EGLDisplay display=EGL14.EGL_NO_DISPLAY;EGLContext context=EGL14.EGL_NO_CONTEXT;EGLSurface surface=EGL14.EGL_NO_SURFACE;
        final int width,height;
        final FloatBuffer vertex=ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();
        int program,tex,xy,uv;
        Egl(Surface target,int w,int h)throws IOException{
            width=w;height=h;
            try{
                display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);int[] ver=new int[2];req(EGL14.eglInitialize(display,ver,0,ver,1));
                int[] spec={EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL_RECORDABLE_ANDROID,1,EGL14.EGL_NONE};
                EGLConfig[] cfg=new EGLConfig[1];int[] n=new int[1];req(EGL14.eglChooseConfig(display,spec,0,cfg,0,1,n,0)&&n[0]==1);
                context=EGL14.eglCreateContext(display,cfg[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);
                surface=EGL14.eglCreateWindowSurface(display,cfg[0],target,new int[]{EGL14.EGL_NONE},0);
                req(EGL14.eglMakeCurrent(display,surface,surface,context));
                int[] max=new int[1];GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE,max,0);
                if(Math.max(w,h)>max[0])throw new IOException("Texture vidéo trop grande : "+dimensions(w,h)+" (limite GPU : "+max[0]+")");
                int v=shader(GLES20.GL_VERTEX_SHADER,"attribute vec2 aPos;attribute vec2 aUv;varying vec2 uv;void main(){uv=aUv;gl_Position=vec4(aPos,0.0,1.0);}");
                int f=shader(GLES20.GL_FRAGMENT_SHADER,"#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\nvarying vec2 uv;uniform sampler2D img;void main(){gl_FragColor=texture2D(img,uv);}");
                program=GLES20.glCreateProgram();GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program);
                int[] ok=new int[1];GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,ok,0);if(ok[0]==0)throw new IOException(GLES20.glGetProgramInfoLog(program));
                GLES20.glDeleteShader(v);GLES20.glDeleteShader(f);GLES20.glUseProgram(program);GLES20.glGenTextures(1,ok,0);tex=ok[0];
                xy=GLES20.glGetAttribLocation(program,"aPos");uv=GLES20.glGetAttribLocation(program,"aUv");
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,tex);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);
                vertex.put(new float[]{-1,-1,0,1, 1,-1,1,1, -1,1,0,0, 1,1,1,0});
                GLES20.glEnableVertexAttribArray(xy);GLES20.glEnableVertexAttribArray(uv);
                vertex.position(0);GLES20.glVertexAttribPointer(xy,2,GLES20.GL_FLOAT,false,16,vertex);vertex.position(2);GLES20.glVertexAttribPointer(uv,2,GLES20.GL_FLOAT,false,16,vertex);
                GLES20.glViewport(0,0,w,h);
                GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D,0,GLES20.GL_RGBA,w,h,0,GLES20.GL_RGBA,GLES20.GL_UNSIGNED_BYTE,null);
                checkGl();
            }catch(Exception|OutOfMemoryError e){close();throw e;}
        }
        long blit(Bitmap b,long us)throws IOException {
            long start=System.nanoTime();GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D,0,0,0,b);long upload=System.nanoTime()-start;
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);checkGl();
            req(EGLExt.eglPresentationTimeANDROID(display,surface,us*1000));req(EGL14.eglSwapBuffers(display,surface));return upload;
        }
        private static int shader(int kind,String source)throws IOException{
            int shader=GLES20.glCreateShader(kind);GLES20.glShaderSource(shader,source);GLES20.glCompileShader(shader);int[] ok=new int[1];GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,ok,0);
            if(ok[0]==0)throw new IOException(GLES20.glGetShaderInfoLog(shader));return shader;
        }
        private static void checkGl()throws IOException{
            int code=GLES20.glGetError();if(code!=GLES20.GL_NO_ERROR)throw new IOException("OpenGL : 0x"+Integer.toHexString(code));
        }
        private void req(boolean ok)throws IOException{if(!ok)throw new IOException("EGL : 0x"+Integer.toHexString(EGL14.eglGetError()));}
        @Override public void close(){if(display!=EGL14.EGL_NO_DISPLAY){
            EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);
            if(surface!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,surface);if(context!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,context);
            EGL14.eglReleaseThread();EGL14.eglTerminate(display);
        }}
    }
}
