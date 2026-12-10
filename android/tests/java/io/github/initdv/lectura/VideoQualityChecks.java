package io.github.initdv.lectura;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Picture;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import org.json.JSONObject;
import static io.github.initdv.lectura.DeviceChecks.require;

/** Both UHD ratios use the real UI, including explicit refusal on codec-limited devices. */
final class VideoQualityChecks {
    private static final String HD="HD · 720 × 1280",PORTRAIT="4K UHD · 2160 × 3840",LANDSCAPE="4K UHD · 3840 × 2160";
    private static final String VERTICAL="Vertical 9:16 (TikTok)",HORIZONTAL="Paysage 16:9 (YouTube)";
    private static final String KEY=MediaExport.Quality.KEY;

    static String run(DeviceChecks d,Context ctx)throws Exception{
        d.waitFor("Test UHD en mode avion",()->DeviceChecks.noNetwork(ctx),10000);
        MainActivity setup=d.openResumed(ctx);
        try{
            d.waitFor("Plateau visible avant le choix UHD",()->setup.firstFrame&&FramingChecks.onScreen(setup.stage),10000);
            d.main(()->require(setup.db.settings.optString(KEY).equals("720p"),"720p doit rester la qualité par défaut"));
            // The previous test may have left the persisted 16:9 choice. Set the
            // starting ratio through Scène instead of assuming a fresh install.
            d.click(setup,"Réglages de la scène");
            if("16:9".equals(setup.db.settings.optString("formatVideo"))){
                d.click(setup,HORIZONTAL);d.click(setup,VERTICAL);
            }
            d.click(setup,HD);d.click(setup,PORTRAIT);
        }finally{d.main(setup::finish);}
        MainActivity a=d.openResumed(ctx);File wav=d.tone(ctx,8),dir=wav.getParentFile();
        boolean atlas=a.db.settings.optBoolean("modeAtlas");JSONObject framing=a.db.settings.optJSONObject(SceneLayout.PREFERENCE);
        try{
            d.main(()->{
                require(a.db.settings.optString(KEY).equals("4k")&&a.db.settings.optString("formatVideo").equals("9:16"),"Choix 4K non conservé après réouverture");
                // The UHD drawing assertion is for Classic's terminal background.
                // Do not depend on which mode the previous instrumentation left on disk.
                a.db.set("modeAtlas",false);a.db.set(SceneLayout.PREFERENCE,new JSONObject());
                Project p=new Project(a.db.settings);p.character="aicha";p.emotions=true;p.speed=1;a.open(p);a.stage.aicha.reduced=false;
                a.scene.edit.setText("Les mains accompagnent le récit, puis elles se reposent. Je t’explique la suite.");
                a.importAudio(Uri.fromFile(wav),"tonalité.wav");
            });
            d.waitFor("Audio UHD importé",()->a.project.fileAudio,10000);
            d.main(()->{a.muted=true;a.launch(false);});
            d.waitFor("Lecture UHD prête",()->a.reading!=null&&a.reading.pcm!=null&&a.reading.playing,12000);
            d.main(()->{a.reading.pause();a.reading.seek(1050);a.playState();});
            String portrait=check(d,a,dir,true);
            if(portrait.startsWith("hors test"))return portrait;
            d.click(a,"Réglages de la scène");d.click(a,VERTICAL);d.click(a,HORIZONTAL);
            // If portrait was refused we explicitly selected HD, so re-select UHD in landscape.
            if(a.db.settings.optString(KEY).equals("720p")){d.click(a,"HD · 1280 × 720");d.click(a,LANDSCAPE);}
            d.main(()->{
                require(DeviceChecks.named(a.modal,LANDSCAPE)!=null&&a.db.settings.optString(KEY).equals("4k"),"Résolution et ratio doivent être indépendants");
                a.dismiss();a.reading.seek(1050);
            });
            return "4K persistante, rendu UHD natif et test de codec dans les deux ratios : "+portrait+" ; "+check(d,a,dir,false);
        }finally{
            wav.delete();d.main(()->{
                a.db.set(KEY,"720p");a.db.set("formatVideo","9:16");
                a.db.set("modeAtlas",atlas);a.db.set(SceneLayout.PREFERENCE,framing);
                a.db.audio(a.project).delete();a.finish();
            });
        }
    }

    /** True only when the app shows its explicit UHD refusal for this exact size. */
    private static boolean refusedByEncoder(DeviceChecks d,MainActivity a,String size)throws Exception{
        boolean[] refused={false};
        d.main(()->refused[0]=DeviceChecks.named(a.modal,a.t("android.video.uhdUnsupported","detail",size))!=null);
        return refused[0];
    }
    private static String skippedByEncoder(DeviceChecks d,MainActivity a,String size,String tag,String drawing)throws Exception{
        d.main(a::dismiss);
        return "hors test : encodeur UHD "+size+" refusé par l’appareil pendant la prise ("+tag+"), aucun export 4K vérifié ; "+drawing;
    }

    private static String check(DeviceChecks d,MainActivity a,File dir,boolean portrait)throws Exception{
        int w=portrait?2160:3840,h=portrait?3840:2160;String size=MediaExport.dimensions(w,h);
        String tag=portrait?"portrait":"paysage",title="test-uhd-"+tag;
        String drawing=render(d,a,dir,tag,w,h);
        int available=MediaExport.available(w,h,true,a.reading.pcm.channels,a.reading.pcm.rate).size();
        d.main(()->a.project.title=title);
        d.click(a,"Réglages de la scène");d.click(a,a.t("scene.enregistrer"));
        d.waitFor("Enregistrement UHD ou refus en "+tag,()->a.exports.capturing()||a.modal!=null,25000);
        if(!a.exports.capturing()){
            String ratio=portrait?"9:16":"16:9";
            d.main(()->{
                String warning=a.t("android.video.uhdUnsupported","detail",size);
                require(DeviceChecks.named(a.modal,warning)!=null,"Pas de refus explicite de l’encodeur UHD : "+size);
                require(!a.exports.busy()&&!a.stage.recording&&!a.reading.playing&&Math.abs(a.reading.time()-1050)<1,"Un refus ne doit pas rembobiner la scène");
                var saved=new Library(a.refs).settings;
                require(a.db.settings.optString(KEY).equals("4k")&&saved.optString(KEY).equals("4k")&&saved.optString("formatVideo").equals(ratio),"Pas de repli silencieux en HD");
            });
            d.screen(a,dir,portrait?"video-4k-indisponible":"video-4k-indisponible-paysage",390,780,false);
            d.click(a,a.t("android.video.useHd"));
            d.main(()->{
                require(a.db.settings.optString(KEY).equals("720p")&&a.db.settings.optString("formatVideo").equals(ratio),"Retour explicite en HD sans changer le ratio");
                require(!a.exports.busy()&&!a.reading.playing&&Math.abs(a.reading.time()-1050)<1,"Choisir HD ne doit pas lancer une nouvelle prise");
            });
            return tag+" "+size+" : refus expliqué ("+available+" encodeur(s) annoncé(s)), retour HD sur demande ; "+drawing;
        }
        Thread.sleep(1450);
        // Codec-limited emulators may refuse the 4K encoder after the take has started.
        // Report that refusal as a skipped check; HD export and all other checks still run.
        if(refusedByEncoder(d,a,size))return skippedByEncoder(d,a,size,tag,drawing);
        MediaExport.Recording[] session={null};
        d.main(()->{
            session[0]=a.exports.recording;
            require(session[0].w==w&&session[0].h==h,"Pas de mise à l’échelle depuis la HD");
        });
        d.click(a,"Réglages de la scène");d.click(a,a.t("scene.arreterEnregistrement"));
        d.waitFor("Téléchargement UHD ou refus de l’encodeur",()->!a.exports.busy()&&(DeviceChecks.named(a.modal,a.t("dl.bouton.telecharger"))!=null||DeviceChecks.named(a.modal,a.t("android.video.uhdUnsupported","detail",size))!=null),35000);
        if(refusedByEncoder(d,a,size))return skippedByEncoder(d,a,size,tag,drawing);
        d.click(a,a.t("dl.bouton.telecharger"));
        Movies movies=new Movies(a);Movies.Entry movie=null;
        try{
            for(int i=0;i<120&&movie==null;i++){
                for(Movies.Entry e:movies.list())if(e.title.equals(title)){movie=e;break;}
                if(movie==null)Thread.sleep(100);
            }
            require(movie!=null,"Vidéo UHD absente de Mes vidéos");
            String mime=null;
            MediaExtractor extractor=new MediaExtractor();
            try{
                extractor.setDataSource(movie.file.getPath());
                for(int i=0;i<extractor.getTrackCount();i++){
                    MediaFormat track=extractor.getTrackFormat(i);String type=track.getString(MediaFormat.KEY_MIME);
                    if(type!=null&&type.startsWith("video/"))mime=type;
                }
            }finally{extractor.release();}
            require(mime!=null,"Piste vidéo manquante");
            MediaExport.verify(movie.file,new MediaExport.Format(mime,movie.format.equals("webm")),w,h,true);
            try(Pcm decoded=Pcm.decode(movie.file,dir)){
                short[] audio=new short[4096];int n=decoded.read(decoded.rate/2,audio,audio.length),peak=0;
                for(int i=0;i<n;i++)peak=Math.max(peak,Math.abs((int)audio[i]));
                require(peak>5000,"Audio UHD muet");
            }
            Files.copy(movie.file.toPath(),new File(dir,"lectura-4k-"+tag+"."+movie.format).toPath(),StandardCopyOption.REPLACE_EXISTING);
            return tag+" "+size+" : "+mime+" avec son, téléchargé dans Mes vidéos ; "+drawing+" ; "+session[0].timings();
        }finally{
            if(movie!=null)movies.delete(movie);
            a.getContentResolver().delete(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                MediaStore.MediaColumns.DISPLAY_NAME+" IN (?,?)",new String[]{title+".mp4",title+".webm"});
        }
    }

    private static String render(DeviceChecks d,MainActivity a,File dir,String tag,int w,int h)throws Exception{
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);File file=new File(dir,"lectura-rendu-uhd-"+tag+".png");
        try{
            Canvas canvas=new Canvas(b);Picture picture=new Picture();
            long[] direct=new long[6],commands=new long[6],raster=new long[6];
            for(int i=-1;i<direct.length;i++){
                int sample=i;
                d.main(()->{
                    a.stage.updatePose(1100);
                    long start=System.nanoTime();a.stage.drawVideoFrame(canvas,w,h,1100);
                    long recorded=System.nanoTime();a.stage.recordVideoFrame(picture,w,h,1100);long end=System.nanoTime();
                    if(sample>=0){direct[sample]=recorded-start;commands[sample]=end-recorded;}
                    if(sample==direct.length-1){
                        // The queued picture must not see later mutations of the pose or terminal.
                        String forced=a.forced;a.forced="surpris";a.stage.updatePose(1100);
                        a.reading.terminal.shown=a.reading.text.length();a.forced=forced;a.stage.refresh();
                    }
                });
                int[] expected=i==direct.length-1?pixels(b):null;
                b.eraseColor(0);long start=System.nanoTime();canvas.drawPicture(picture);
                if(i>=0)raster[i]=System.nanoTime()-start;
                if(expected!=null){
                    int[] actual=pixels(b);int different=0;
                    for(int k=0;k<expected.length;k++)if(colorGap(expected[k],actual[k])>3)different++;
                    require(different*200L<=expected.length,"Commandes UHD différentes du dessin direct : "+different+" / "+expected.length);
                }
            }
            SceneLayout f=a.stage.screenLayout();float scale=Math.min(w/f.width,h/f.height);
            float x=(w-f.width*scale)/2,y=(h-f.height*scale)/2;
            int background=Refs.color(a.stage.project.background)|0xff000000;
            // Le texte d’une composition 9:16 est en bas : le point de contrôle suit le terminal de la composition.
            float probeX=f.termX+f.termWidth-11,probeY=f.composition==SceneLayout.Composition.VERTICAL?f.bodyTop()+6:70;
            require(!f.atlas&&b.getPixel((int)(x+probeX*scale),(int)(y+probeY*scale))==Refs.color(a.stage.term,"bg"),
                "Terminal Classic à droite dans le rendu UHD (Atlas : "+f.atlas+", scène : "+f.width+" × "+f.height+")");
            if(x>1)require(b.getPixel(0,h/2)==background&&b.getPixel(w-1,h/2)==background,"Marges UHD latérales");
            if(y>1)require(b.getPixel(w/2,0)==background&&b.getPixel(w/2,h-1)==background,"Marges UHD verticales");
            try(FileOutputStream out=new FileOutputStream(file)){require(b.compress(Bitmap.CompressFormat.PNG,100,out),"Capture du rendu UHD");}
            return String.format(Locale.ROOT,"médianes sur 6 images : dessin direct UI %.2f ms, commandes UI %.2f ms, raster hors UI %.2f ms",
                medianMillis(direct),medianMillis(commands),medianMillis(raster));
        }finally{b.recycle();}
    }
    private static int[] pixels(Bitmap b){
        int w=b.getWidth(),h=b.getHeight(),step=16;int[] row=new int[w],sample=new int[(w/step)*(h/step)];int i=0;
        for(int y=0;y<h/step;y++){
            b.getPixels(row,0,w,0,y*step+step/2,w,1);
            for(int x=0;x<w/step;x++)sample[i++]=row[x*step+step/2];
        }
        return sample;
    }
    private static int colorGap(int a,int b){
        int gap=0;for(int shift=0;shift<=24;shift+=8)gap=Math.max(gap,Math.abs((a>>>shift&255)-(b>>>shift&255)));return gap;
    }
    private static double medianMillis(long[] samples){
        Arrays.sort(samples);int i=samples.length/2;return (samples[i-1]+samples[i])/2_000_000.;
    }
}
