package io.github.initdv.lectura;

import android.app.Activity;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class VoiceBenchActivity extends Activity {
    private static final int INT8=401,PHONON=402,SAVE=403;
    private final ExecutorService work=Executors.newSingleThreadExecutor(r->new Thread(r,"Banc-voix"));
    private volatile Thread running;
    private volatile boolean cancel,disposed;
    private VoiceBench bench;
    private LinearLayout content;
    private Spinner profile,sample;
    private Button launch,install,importInt8,importPhonon,unload,stop,listen,video,save;
    private TextView status;
    private VoiceBench.Result last;
    private MediaPlayer player;
    private boolean busy;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);setTitle("Lectura · Banc voix");
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        bench=new VoiceBench(this);
        ScrollView scroll=new ScrollView(this);content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        int spacing=Math.round(20*getResources().getDisplayMetrics().density);content.setPadding(spacing,spacing,spacing,spacing);
        scroll.addView(content);setContentView(scroll);
        label("Banc voix Lectura",26);
        label("Essai séparé · Android 12+ · aucun projet Lectura modifié",15);
        label("1. Choisis un profil, puis installe ses poids.\n2. Active le mode avion, coupe le Wi-Fi et lance.\n3. Relance le même profil pour la mesure à chaud.\nLe progressif peut s’interrompre : il ne modifie pas Lectura.",15);
        profile=choices(VoiceBench.Profile.values());sample=choices(VoiceBench.Sample.values());
        launch=button("Lancer la mesure",v->measure());stop=button("Arrêter",v->cancel());
        status=label("Choisis 100 phrases pour la vitesse ou Diction pour l’écoute.",16);
        install=button("Installer les poids publics du profil",v->download());
        importInt8=button("Importer le ZIP Estelle INT8",v->pick(INT8));
        importPhonon=button("Importer le ZIP Phonon (essai non commercial)",v->pick(PHONON));
        unload=button("Décharger le moteur (repartir à froid)",v->task(()->{bench.closeEngine();return "Moteur déchargé ; les poids restent installés.";},status::setText));
        listen=button("Réécouter le WAV de ce profil",v->listen());
        video=button("Créer un MP4 témoin pour ce rendu",v->video());
        save=button("Exporter le rapport et le dernier WAV (ZIP)",v->share());
        refresh();
    }
    private TextView label(String text,int size){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setPadding(0,6,0,12);content.addView(t);return t;
    }
    private Spinner choices(Object[] values){
        Spinner field=new Spinner(this,Spinner.MODE_DIALOG);ArrayAdapter<Object> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);
        field.setAdapter(a);content.addView(field,new LinearLayout.LayoutParams(-1,Math.round(56*getResources().getDisplayMetrics().density)));return field;
    }
    private Button button(String text,View.OnClickListener action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setOnClickListener(action);content.addView(b);return b;
    }
    private void refresh(){
        for(View view:new View[]{profile,sample,launch,install,importInt8,importPhonon,unload,listen,video,save})view.setEnabled(!busy);
        stop.setEnabled(busy||player!=null);
        if(busy)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    private VoiceBench.Profile profile(){return (VoiceBench.Profile)profile.getSelectedItem();}
    private VoiceBench.Sample sample(){return (VoiceBench.Sample)sample.getSelectedItem();}
    private void measure(){
        VoiceBench.Profile p=profile();VoiceBench.Sample corpus=sample();long click=SystemClock.elapsedRealtime();
        status.setText("Vérification et préparation…");
        task(()->bench.run(p,corpus,click,(done,total)->update("Génération · "+done+" / "+total+" phrases"
                +(done==total?" · Vérification et lecture en cours…":""))),r->{last=r;status.setText(r.message());});
    }
    private void download(){
        VoiceBench.Profile p=profile();status.setText("Installation des poids (hors chronomètre)…");
        task(()->{bench.install(p,(n,total)->update("Installation · "+(100*n/Math.max(1,total))+" %"));
            return p==VoiceBench.Profile.INT8?"Pack Estelle prêt. Importe aussi le ZIP INT8.":"Poids prêts. Active le mode avion avant la mesure.";},status::setText);
    }
    private void pick(int code){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent,code);
    }
    private File selection(){return new File(bench.results,profile().name().toLowerCase(java.util.Locale.ROOT)+"-"+sample().name().toLowerCase(java.util.Locale.ROOT));}
    private void listen(){
        stopPlayer();File wav=new File(selection(),"voix.wav");
        if(!wav.isFile()){status.setText("Aucun WAV enregistré pour ce profil et ce corpus.");return;}
        MediaPlayer reading=new MediaPlayer();player=reading;
        try{
            reading.setDataSource(wav.getPath());reading.setOnPreparedListener(MediaPlayer::start);
            reading.setOnCompletionListener(p->stopPlayer());reading.setOnErrorListener((p,a,b)->{stopPlayer();status.setText("WAV illisible.");return true;});
            reading.prepareAsync();refresh();
        }catch(IOException|RuntimeException e){stopPlayer();status.setText("WAV illisible : "+e.getMessage());}
    }
    private void stopPlayer(){if(player!=null){MediaPlayer old=player;player=null;old.release();if(!disposed)refresh();}}
    private void video(){
        File dir=selection();if(!new File(dir,"voix.wav").isFile()){status.setText("Génère d’abord un WAV pour ce profil.");return;}
        status.setText("Encodage du MP4 témoin (hors chronomètre)…");
        task(()->{bench.closeEngine();return BenchVideo.make(dir,bench.context.getCacheDir());},s->status.setText(s+" · À exporter dans le ZIP."));
    }
    private void share(){
        File journal=new File(bench.root,"mesures.jsonl");
        if(!journal.isFile()){status.setText("Lance une mesure avant d’exporter.");return;}
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_TITLE,"Lectura-banc-voix.zip");startActivityForResult(intent,SAVE);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(request==SAVE){
            File chosen=selection();File dir=new File(chosen,"voix.wav").isFile()?chosen:last==null?null:last.directory;
            task(()->{
                try(OutputStream sink=getContentResolver().openOutputStream(uri,"wt")){
                    if(sink==null)throw new IOException("Le dossier ne permet pas d’écrire.");
                    try(ZipOutputStream zip=new ZipOutputStream(sink)){
                        zip.setLevel(1);add(zip,new File(bench.root,"mesures.jsonl"),"mesures.jsonl");
                        File[] summaries=bench.results.listFiles(File::isDirectory);
                        if(summaries!=null){Arrays.sort(summaries);for(File r:summaries)add(zip,new File(r,"mesure.json"),"profils/"+r.getName()+".json");}
                        if(dir!=null)for(String f:new String[]{"voix.wav","voix.srt","mesure.json","source.txt","reperes.json","temoin.mp4","temoin-video.txt"})add(zip,new File(dir,f),f);
                    }
                }
                return "ZIP exporté. Tu peux transmettre le journal ou le ZIP pour comparer les profils.";
            },status::setText);
        }else if(request==INT8||request==PHONON){
            status.setText("Contrôle de l’archive locale…");
            task(()->{try(InputStream stream=getContentResolver().openInputStream(uri)){
                if(stream==null)throw new IOException("Archive introuvable.");bench.install(request==INT8?BenchPacks.Kind.INT8:BenchPacks.Kind.PHONON,stream);
            }return "Archive installée. Choisis le profil correspondant, puis le mode avion.";},status::setText);
        }
    }
    private static void add(ZipOutputStream zip,File file,String name)throws IOException {
        if(!file.isFile())return;zip.putNextEntry(new ZipEntry(name));
        try(InputStream in=Files.newInputStream(file.toPath())){
            byte[] buf=new byte[65536];for(int n;(n=in.read(buf))!=-1;){Pcm.interrupted();zip.write(buf,0,n);}
        }
        zip.closeEntry();
    }
    private <T> void task(Callable<T> operation,Consumer<T> success){
        if(busy||disposed)return;stopPlayer();busy=true;cancel=false;refresh();
        work.execute(()->{
            running=Thread.currentThread();
            try{
                if(cancel||disposed)throw new CancellationException();
                T value=operation.call();runOnUiThread(()->{if(!disposed&&!cancel)success.accept(value);});
            }catch(Exception|LinkageError e){
                boolean stopped=cancel||e instanceof CancellationException||e instanceof InterruptedException;
                runOnUiThread(()->{if(!disposed)status.setText(stopped?"Essai arrêté ; aucun résultat incomplet utilisé.":"Essai indisponible : "+e.getMessage());});
            }finally{
                running=null;Thread.interrupted();runOnUiThread(()->{if(!disposed){busy=false;refresh();}});
            }
        });
    }
    private void update(String text){runOnUiThread(()->{if(!disposed&&!cancel)status.setText(text);});}
    private void cancel(){cancel=true;stopPlayer();Thread current=running;if(current!=null)current.interrupt();}
    @Override protected void onStop(){super.onStop();cancel();}
    @Override protected void onDestroy(){disposed=true;cancel();work.execute(bench::close);work.shutdown();super.onDestroy();}
}
