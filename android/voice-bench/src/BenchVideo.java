package io.github.initdv.lectura;

import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;

/** A short native AVC/AAC witness driven by the *measured* PCM/Atlas clock, not a mock export. */
final class BenchVideo {
    private BenchVideo(){}
    static String make(File dir,File temp)throws Exception {
        File wav=new File(dir,"voix.wav");int rate=Library.readJson(new File(dir,"mesure.json")).getInt("taux_hz");
        JSONArray cards=Library.readJson(new File(dir,"reperes.json")).getJSONArray("atlas");
        File out=null;long start=SystemClock.elapsedRealtime();
        try(Pcm sound=new Pcm(wav,1,rate,Pcm.mono16Frames(wav,rate),false)){
            long last=Math.min(12_000,Math.round(sound.duration()));
            if(cards.length()>0)last=Math.min(last,Math.max(4_000,cards.getJSONObject(0).optLong("fin_ms")+300));
            int count=(int)(last*MediaExport.FPS/1000);long end=count*1_000_000L/MediaExport.FPS;
            MediaExport.Recording recording=new MediaExport.Recording(480,272,temp,sound);
            var pool=Executors.newSingleThreadExecutor();
            var render=pool.submit(()->recording.run("mp4",()->{}));
            try{
                recording.mark(new MediaExport.Mark(0,0,1,true));
                for(int i=0;i<count;i++){
                    Picture picture;long deadline=SystemClock.elapsedRealtime()+12_000;
                    while((picture=recording.buffer())==null){
                        Pcm.interrupted();if(render.isDone())render.get();
                        if(SystemClock.elapsedRealtime()>deadline)throw new IOException("Encodeur vidéo sans réponse.");Thread.sleep(4);
                    }
                    long us=i*1_000_000L/MediaExport.FPS;
                    draw(picture,us/1000,Math.max(1,end/1000),cards);recording.offer(picture,us);
                }
                recording.end(end);out=render.get(60,TimeUnit.SECONDS);
                String proof=verify(out,temp,end);
                Files.move(out.toPath(),new File(dir,"temoin.mp4").toPath(),StandardCopyOption.REPLACE_EXISTING);
                String detail=proof+" ; encodage + contrôle "+(SystemClock.elapsedRealtime()-start)+" ms";
                VoiceBench.writeUtf8(new File(dir,"temoin-video.txt"),detail+"\n");return detail;
            }finally{
                boolean interrupted=false;recording.cancel();pool.shutdownNow();
                while(!pool.isTerminated())try{pool.awaitTermination(1,TimeUnit.SECONDS);}catch(InterruptedException e){interrupted=true;}
                if(out==null&&render.isDone()&&!render.isCancelled())try{File f=render.get();if(f!=null)f.delete();}catch(Exception ignored){}
                if(interrupted)Thread.currentThread().interrupt();
            }
        }finally{if(out!=null)out.delete();}
    }
    private static void draw(Picture picture,long ms,long end,JSONArray cards)throws Exception {
        var canvas=picture.beginRecording(480,272);canvas.drawColor(0xff14283b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);p.setTextSize(24);canvas.drawText("Lectura · repères audio",28,56,p);
        String active="Aucun repère Atlas actif";
        for(int i=0;i<cards.length();i++){
            var w=cards.getJSONObject(i);
            if(ms>=w.optDouble("debut_ms")&&ms<w.optDouble("fin_ms")){active=w.optString("id");break;}
        }
        p.setTextSize(18);canvas.drawText(active,28,130,p);
        canvas.drawText(String.format(Locale.ROOT,"%.2f s",ms/1000.),28,175,p);
        p.setColor(0xff7be7c6);canvas.drawRect(28,205,28+424*ms/(float)end,212,p);picture.endRecording();
    }
    private static String verify(File video,File temp,long targetUs)throws IOException {
        MediaExtractor ex=new MediaExtractor();long audio=-1,frames=-1;
        try{
            ex.setDataSource(video.getPath());
            for(int i=0;i<ex.getTrackCount();i++){
                MediaFormat f=ex.getTrackFormat(i);String mime=f.getString(MediaFormat.KEY_MIME);
                if(MediaFormat.MIMETYPE_AUDIO_AAC.equals(mime))audio=f.getLong(MediaFormat.KEY_DURATION);
                if(MediaFormat.MIMETYPE_VIDEO_AVC.equals(mime))frames=f.getLong(MediaFormat.KEY_DURATION);
            }
        }finally{ex.release();}
        if(audio<0||frames<0||Math.abs(audio-frames)>160_000||Math.abs(frames-targetUs)>100_000)
            throw new IOException("Pistes AVC/AAC absentes ou hors horloge.");
        try(Pcm decoded=Pcm.decode(video,temp)){
            short[] pcm=new short[2048];boolean speech=false;
            for(long at=0;at<Math.min(decoded.frames,4L*decoded.rate)&&!speech;at+=1024){
                int n=decoded.read(at,pcm,1024)*decoded.channels;
                for(int i=0;i<n;i++)if(Math.abs(pcm[i])>256){speech=true;break;}
            }
            if(!speech)throw new IOException("L’audio décodé du MP4 est muet.");
        }
        return "MP4 AVC/AAC relu · vidéo "+frames/1000+" ms · audio "+audio/1000+" ms";
    }
}
