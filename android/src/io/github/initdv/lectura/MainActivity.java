package io.github.initdv.lectura;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Insets;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.speech.tts.Voice;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import static io.github.initdv.lectura.Refs.*;

public final class MainActivity extends Activity {
    Refs refs;Ui ui;Library db;Project project;
    FrameLayout root,content,modal;
    LinearLayout toasts;
    /** Boîte « Avancé » de l’onglet Hologrammes, remplie par ScenePage une fois la page construite. */
    LinearLayout holoAdvancedBox;
    /** Case « Afficher les hologrammes » de l’onglet Hologrammes, resynchronisée avec le mode Atlas. */
    android.widget.CheckBox holoCheck;
    ScenePage scene;Stage stage;FramingPanel framingPanel;Screens screens;Reading reading;Talk talk;Hd hd;ExportUi exports;
    String settingsSection="voix";
    String route="scene",forced="",sig="",lastDraft="";
    boolean muted,preparing,preparingVideo,stopped=true,isForeground,fullscreen,dimmedScene;
    boolean firstFrame;
    long sceneDrawMs;
    private long createdAt;
    private final Runnable saveSceneSettings=()->db.saveSettings();
    private View focusBeforeModal;
    final Handler handler=new Handler(Looper.getMainLooper());
    private final PcmDelivery pcmDelivery=new PcmDelivery(handler::post);
    final ExecutorService queue=Executors.newSingleThreadExecutor();
    final ArrayDeque<String> journal=new ArrayDeque<>();
    final Runnable draftTimer=new Runnable(){@Override public void run(){draft();handler.postDelayed(this,5000);}};
    Future<?> preparation,prewarm,hdDownload,hdListening,int8Task;
    private ProgressivePlayback preparingStream;
    Runnable prewarmTimer;
    WarmText warming;
    // The main thread owns the request; only its two hand-off flags are shared with the voice worker.
    static final class WarmText {
        final String text,id;final int cps;
        volatile boolean started,requested;
        WarmText(String text,String id,int cps){this.text=text;this.id=id;this.cps=cps;}
    }
    android.media.MediaPlayer hdPlayer;
    ProgressivePlayback hdEstelle;
    String hdChoice="",synthesisVoice="",hdDownloading="";
    int generation,hdDemoGen,downloadGen;
    long hdDownloaded,hdDownloadTotal;
    Runnable downloadProgress;
    Telemetry usage;
    UpdatePrompt updates;
    Consumer<Uri> result;
    Runnable backModal,modalCleanup;

    @Override public void onCreate(Bundle state){
        createdAt=android.os.SystemClock.elapsedRealtime();super.onCreate(state);refs=new Refs(this);db=new Library(refs);hd=new Hd(refs);project=db.draft();ui=new Ui(this,refs);exports=new ExportUi(this);usage=new Telemetry(db,db.files,Updater.installed(this));updates=new UpdatePrompt(this);
        getWindow().setDecorFitsSystemWindows(false);getWindow().setStatusBarColor(0);getWindow().setNavigationBarColor(0);
        getWindow().setNavigationBarContrastEnforced(false);getWindow().setStatusBarContrastEnforced(false);
        root=new FrameLayout(this);root.setOnApplyWindowInsetsListener((v,i)->{
            Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            Insets keyboard=i.getInsets(WindowInsets.Type.ime());boolean imeVisible=i.isVisible(WindowInsets.Type.ime());
            boolean landscapeStudio=route.equals("scene")&&scene!=null&&scene.isLandscape();
            boolean extendedStudio=landscapeStudio&&!imeVisible;
            int bottom=imeVisible?Math.max(bars.bottom,keyboard.bottom):extendedStudio?0:bars.bottom;
            root.setPadding(bars.left,landscapeStudio?0:bars.top,bars.right,bottom);
            if(scene!=null)scene.landscapeBottomInset(extendedStudio?bars.bottom:0);
            return WindowInsets.CONSUMED;
        });
        content=new FrameLayout(this);content.setFocusableInTouchMode(true);root.addView(content,new FrameLayout.LayoutParams(-1,-1));
        toasts=ui.col();FrameLayout.LayoutParams tp=ui.fp(Ui.MATCH,Ui.WRAP,Gravity.TOP|Gravity.CENTER_HORIZONTAL);tp.topMargin=ui.d(10);tp.leftMargin=tp.rightMargin=ui.d(12);root.addView(toasts,tp);
        toasts.setElevation(ui.f(16));setContentView(root);applyDisplayMode();
        // On API 31, the DecorView does not exist until the activity's content is installed.
        WindowInsetsController bars=getWindow().getInsetsController();
        if(bars!=null)bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        render("scene");handler.postDelayed(draftTimer,5000);
        usage.event("ouverture","ecran","studio");
        if(!reduced())Intro.play(root,ui,()->{});
        handler.postDelayed(()->updates.check(false),2500);
    }
    void firstSceneFrame(){
        if(firstFrame)return;
        firstFrame=true;sceneDrawMs=android.os.SystemClock.elapsedRealtime()-createdAt;
        // No TTS binding, tutorial drawing or model warm-up before the selected scene.
        handler.post(()->{if(isFinishing()||isDestroyed())return;
            reportFullyDrawn();
            initTalk();
            if(scene!=null){scene.voice();stage.loadIdleMotions();}
            if(scene!=null&&!db.settings.optBoolean("tutorielVu"))tutorial(1);
            if(scene!=null&&!preparing&&reading==null)preloadVoice();
        });
    }
    private void initTalk(){
        if(talk==null)talk=new Talk(this,()->{if(scene!=null)scene.voice();else if(screens!=null&&route.equals("reglages")&&settingsSection.equals("voix"))screens.refresh();});
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)applySystemBars();}
    @Override protected void onResume(){super.onResume();applyDisplayMode();applySystemBars();isForeground=true;if(scene!=null)scene.resumeClock();if(stage!=null)stage.refresh();exports.foreground();
        if(firstFrame&&scene!=null&&reading==null&&!preparing&&prewarmTimer==null&&hdId().equals("estelle"))preloadVoice();
    }
    @Override protected void onPause(){isForeground=false;exports.background();usage.flush();if(preparingVideo)stop();cancelPrewarm();stopHdExample();flushSceneSettings();if(reading!=null&&reading.playing){reading.pause();playState();}draft();super.onPause();}
    @Override protected void onDestroy(){dismiss();disposeScene();refs.releaseAtlasDirectory();refs.releaseAtlasPlanner();exports.close();pcmDelivery.close();handler.removeCallbacksAndMessages(null);
        if(hdDownload!=null)hdDownload.cancel(true);if(int8Task!=null)int8Task.cancel(true);queue.submit(hd::close);queue.shutdown();if(talk!=null)talk.close();usage.close();super.onDestroy();}
    @Override public void onBackPressed(){
        if(modal!=null){Runnable r=backModal;dismiss();if(r!=null)r.run();}
        else if(fullscreen)fullscreen();else if(stage!=null&&stage.presenting)presentation(false);else if(route.equals("atlas"))go("scene");else if(!route.equals("scene"))go("scene");else super.onBackPressed();
    }
    boolean reduced(){return !android.animation.ValueAnimator.areAnimatorsEnabled();}
    boolean online(){ConnectivityManager cm=getSystemService(ConnectivityManager.class);return cm.getActiveNetwork()!=null;}
    float volume(){float v=(float)db.settings.optDouble("volume",1);return Float.isFinite(v)?Refs.clamp(v,0,1):1;}
    int estelleVolume(){return Math.max(0,Math.min(200,db.settings.optInt(EstelleGain.SETTING,100)));}
    boolean estelleSelected(){return !project.fileAudio&&(reading!=null&&!stopped&&!reading.silent?synthesisVoice.equals("estelle"):hdId().equals("estelle"));}
    void estelleVolume(int pct){sceneSetting(EstelleGain.SETTING,Math.max(0,Math.min(200,pct)));adjustVolume();}
    void sceneSetting(String key,Object value){Refs.put(db.settings,key,value);handler.removeCallbacks(saveSceneSettings);handler.postDelayed(saveSceneSettings,180);}
    void flushSceneSettings(){if(handler.hasCallbacks(saveSceneSettings)){handler.removeCallbacks(saveSceneSettings);saveSceneSettings.run();}}
    float viewportHeight(){return content.getHeight()>0?content.getHeight()/ui.density:getResources().getDisplayMetrics().heightPixels/ui.density;}
    String t(String key,Object... data){return refs.label(db.locale(),key,data);}
    void go(String name){if(name.equals("reglages"))settingsSection="voix";draft();render(name);}
    /** Menu Application : au-dessus du studio, la lecture continue derrière. Le thème et la langue passent par un rendu du studio. */
    void appMenu(){
        FrameLayout overlay=showModal(ui.bg,false);
        overlay.setPadding(0,0,0,0);
        LinearLayout column=ui.col();column.setBackgroundColor(ui.bg);
        LinearLayout bar=ui.row();bar.setBackgroundColor(ui.surface);ui.pad(bar,14,4);
        bar.addView(ui.button(t("nav.retour"),"back",this::dismiss),ui.lp(Ui.WRAP,48));ui.gap(bar,10);
        ui.grow(bar,ui.heading(t("app.titre"),1));
        column.addView(bar,ui.lp(Ui.MATCH,54));
        ScrollView scroll=ui.scroll();LinearLayout body=ui.col();ui.pad(body,14,16,14,48);
        scroll.addView(ui.centered(body,960),new ScrollView.LayoutParams(-1,-2));
        column.addView(scroll,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        new Screens(this,body,"application");
        overlay.addView(column,ui.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP));
    }
    /** Langue ou thème changé dans le menu Application : le studio est reconstruit avec les nouvelles couleurs, puis le menu revient. */
    void appSettingsChanged(){render("scene");appMenu();}
    /** Cible d’affichage réglée par l’utilisateur : 30, 60, ou {@link FrameCadence#MAX} pour la fréquence maximale. */
    int displayTarget(){
        int setting=FrameCadence.displayTarget(db.settings.optInt("fluiditeEcran",FrameCadence.DISPLAY_DEFAULT));
        return setting==FrameCadence.AUTO&&compatibilityMode()?FrameCadence.LEVELS[0]:setting;
    }
    /** Mode compatibilité (réglage « Affichage et fluidité ») : ancienne boucle à délai fixe, cadences fixes, sans décideur. */
    boolean compatibilityMode(){return db.settings.optBoolean("modeCompatibilite",false);}
    /** Niveau thermique de l’appareil (0 à 6) ; 0 avant Android 10. */
    int thermal(){
        android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);
        return pm!=null&&android.os.Build.VERSION.SDK_INT>=29?pm.getCurrentThermalStatus():FrameCadence.THERMAL_NONE;
    }
    /**
     * Demande à l’écran la fréquence choisie : même résolution que le mode actif, fréquence la plus haute
     * sans dépasser la cible. Sans API, l’écran garde son réglage par défaut.
     */
    void applyDisplayMode(){
        Display d=getDisplay();if(d==null)return;
        Display.Mode current=d.getMode();Display.Mode[] modes=d.getSupportedModes();
        int n=modes.length;int[] ids=new int[n],widths=new int[n],heights=new int[n];float[] rates=new float[n];
        for(int i=0;i<n;i++){ids[i]=modes[i].getModeId();widths[i]=modes[i].getPhysicalWidth();heights[i]=modes[i].getPhysicalHeight();rates[i]=modes[i].getRefreshRate();}
        // Automatique : l’écran est demandé à 60 Hz au plus ; la cadence réelle est choisie par le décideur.
        int target=displayTarget();int wanted=target==FrameCadence.AUTO?FrameCadence.LEVELS[0]:target;
        int pick=FrameCadence.pickMode(widths,heights,rates,current.getPhysicalWidth(),current.getPhysicalHeight(),wanted);
        WindowManager.LayoutParams lp=getWindow().getAttributes();
        int id=pick>=0?ids[pick]:0;float hz=wanted>0?wanted:0;
        if(lp.preferredDisplayModeId==id&&lp.preferredRefreshRate==hz)return;
        lp.preferredDisplayModeId=id;lp.preferredRefreshRate=hz;getWindow().setAttributes(lp);
    }
    void settings(String section){settingsSection=section;draft();render("reglages");}
    void render(String name){
        dismiss();hideKeyboard();if(fullscreen&&!name.equals("scene"))fullscreen=false;disposeScene();applySystemBars();
        if(name.equals("atlas")){refs.releaseAtlasPlanner();}
        else{refs.releaseAtlasDirectory();if(!name.equals("scene"))refs.releaseAtlasPlanner();}
        ui.theme(db.settings.optString("themeApp","noir-rouge"));root.setBackgroundColor(ui.bg);content.removeAllViews();route=name;
        int light=android.graphics.Color.luminance(ui.bg)>.5?WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS:0;
        WindowInsetsController bars=getWindow().getInsetsController();
        if(bars!=null)bars.setSystemBarsAppearance(light,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        if(name.equals("scene")){
            JSONObject d=refs.character(project.character);
            if(d==null){
                note(t("scene.persoIntrouvable","id",project.character),"warn");
                d=refs.character("robot_lectura");
            }
            stage=new Stage(this,d);scene=new ScenePage(this,stage);content.addView(scene.root,ui.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP));applySystemBars();
            if(db.settings.optBoolean("modePresentation"))presentation(true);
            if(firstFrame){stage.loadIdleMotions();preloadVoice();}
        }else renderRoute(name);
        root.requestApplyInsets();content.requestFocus();
    }
    private void disposeScene(){exports.abandon();clearOverlay();cancelPrewarm();stopHdExample();cancelPreparation();
        if(scene!=null)scene.dispose();if(reading!=null)reading.close();reading=null;sig="";forced="";stopped=true;muted=false;scene=null;stage=null;screens=null;
        downloadProgress=null;if(talk!=null)talk.cancel();getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
    void draft(){if(project==null)return;String key=project.json().toString();if(key.equals(lastDraft))return;
        try{db.draft(project);lastDraft=key;}catch(IOException ex){log("brouillon",ex);}}
    private void cancelPrewarm(){
        if(prewarmTimer!=null){handler.removeCallbacks(prewarmTimer);prewarmTimer=null;}
        if(prewarm!=null){prewarm.cancel(true);prewarm=null;}
        warming=null;
    }
    private void keepOrCancelPrewarm(boolean silent,String text,String id){
        if(!silent&&!project.fileAudio&&id.equals("estelle")&&warming!=null&&warming.started
            &&warming.id.equals(id)&&warming.cps==project.cps&&warming.text.equals(text)){
            // The launch queues right behind the active fragment. Do not discard a partly loaded
            // model or duplicate the same inference. An untouched timer/task gets cancelled instead.
            warming.requested=true;return;
        }
        cancelPrewarm();
    }
    private void scheduleWarm(boolean editing){
        cancelPrewarm();String text=project.text,id=hdId();JSONObject voice=hd.voice(id);
        if(project.fileAudio||text.length()>SpeechPlan.MAX_TEXT||!hd.installed(voice))return;
        boolean estelle=id.equals("estelle");
        String trimmed=estelle?text.trim():text;
        boolean complete=!trimmed.isEmpty()&&".!?…".indexOf(trimmed.charAt(trimmed.length()-1))>=0;
        boolean prefix=estelle?!trimmed.isEmpty()&&(!editing||trimmed.length()>=26||complete):text.length()>=30;
        if(editing&&!prefix)return;
        boolean preparePrefix=prefix&&(editing||estelle||Hd.engine(voice).equals("piper"));
        WarmText warm=new WarmText(text,id,project.cps);
        prewarmTimer=()->{
            prewarmTimer=null;if(!isForeground||preparing||reading!=null&&reading.playing)return;
            warming=warm;
            prewarm=queue.submit(()->{
                warm.started=true;
                try{if(preparePrefix)hd.prewarm(text,id,warm.cps,()->warm.requested);else hd.preload(id);}catch(Exception ignored){/* Preparation will surface real errors on demand. */}
            });
        };
        handler.postDelayed(prewarmTimer,estelle?(preparePrefix?800:400):preparePrefix?2000:650);
    }
    void changedText(){if(preparing||reading!=null&&reading.rendering())stop();scheduleWarm(true);}
    private void preloadVoice(){scheduleWarm(false);}
    void presentation(boolean yes){if(scene==null)return;hideKeyboard();scene.present(yes);if(yes)note(t("scene.presentationAide"),"info",3500);}
    void framing(){
        if(scene==null)return;
        if(stage.presenting)presentation(false);
        scene.scroll.scrollTo(0,0);
        framingPanel=new FramingPanel(this);
    }
    /** Studio paysage : plein écran automatique. Ailleurs, le bouton Plein écran garde sa bascule. */
    void applySystemBars(){
        WindowInsetsController i=getWindow().getInsetsController();if(i==null)return;
        if(fullscreen||scene!=null&&scene.isLandscape())i.hide(WindowInsets.Type.systemBars());else i.show(WindowInsets.Type.systemBars());
    }
    void fullscreen(){fullscreen=!fullscreen;applySystemBars();}
    void open(Project p){project=p;render("scene");}
    void example(){Project p=new Project(db.settings);p.title=t("accueil.exempleTitre");p.text=refs.text("data/samples/exemple_"+db.locale()+".txt").trim();open(p);}
    void tutorial(int n){
        LinearLayout r=sheet(null,22,false);r.setGravity(Gravity.CENTER_HORIZONTAL);r.addView(ui.art(svg("robot_lectura.svg"),1),ui.lp(72,180));ui.gap(r,4);
        TextView title=ui.heading(t("tuto."+n+".titre"),2);title.setGravity(Gravity.CENTER);ui.add(r,title,0);
        TextView text=ui.p(t("tuto."+n+".texte"));text.setGravity(Gravity.CENTER);ui.add(r,text,8);
        LinearLayout dots=ui.row();dots.setGravity(Gravity.CENTER);ui.add(r,dots,12);
        for(int j=1;j<=3;j++){if(j>1)ui.gap(dots,8);View v=new View(this);v.setBackground(ui.shape(j==n?ui.accent:ui.border,99,0,0));dots.addView(v,ui.lp(8,8));}
        LinearLayout row=ui.row();row.setGravity(Gravity.RIGHT);ui.add(r,row,12);row.addView(ui.button(t("tuto.passer"),null,false,true,()->{dismiss();db.set("tutorielVu",true);}));ui.gap(row,10);
        row.addView(ui.button(t(n<3?"tuto.suivant":"tuto.commencer"),null,true,false,()->{if(n<3)tutorial(n+1);else {dismiss();db.set("tutorielVu",true);example();}}));
        backModal=()->db.set("tutorielVu",true);
    }
    Svg svg(String path){return refs.svg(path);}
    FrameLayout showModal(int shade,boolean dismissOutside){
        dismiss();focusBeforeModal=getCurrentFocus();hideKeyboard();modal=new FrameLayout(this);modal.setBackgroundColor(shade);ui.pad(modal,16,16);modal.setElevation(ui.f(12));
        modal.setOnClickListener(v->{if(dismissOutside)dismiss();});content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        root.addView(modal,ui.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP));return modal;
    }
    void sheetHeader(LinearLayout parent,String title){
        LinearLayout h=ui.row();ui.grow(h,ui.heading(title,2));ui.gap(h,8);
        h.addView(ui.iconButton("x",t("commun.fermer"),ui.mutedText,20,this::dismiss),ui.lp(48,48));ui.add(parent,h,0);parent.setAccessibilityPaneTitle(title);
    }
    LinearLayout sheet(String title){return sheet(title,16,true);}
    LinearLayout sheet(String title,int padding,boolean dismissOutside){return sheet(title,padding,dismissOutside,false);}
    LinearLayout sheet(String title,int padding,boolean dismissOutside,boolean bottom){
        FrameLayout overlay=showModal(0xd106060a,dismissOutside);
        dimmedScene=true; // Unlike the translucent live framing controls.
        LinearLayout r=ui.col();ui.pad(r,padding+1,padding+1);r.setFocusableInTouchMode(true);r.setClickable(true);
        ScrollView s=ui.scroll();s.setBackground(ui.shape(ui.surface,title==null?18:ui.radiusLg,ui.border,1));s.setClipToOutline(true);s.addView(r,new ScrollView.LayoutParams(-1,-2));
        if(bottom)sheetHandle(r,s);
        if(title!=null)sheetHeader(r,title);
        FrameLayout.LayoutParams lp=ui.fp(Math.min(460,Math.max(180,root.getWidth()>0?(root.getWidth()-root.getPaddingLeft()-root.getPaddingRight())/ui.density-32:getResources().getDisplayMetrics().widthPixels/ui.density-32)),Ui.WRAP,bottom?Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL:Gravity.CENTER);
        overlay.addView(s,lp);r.requestFocus();return r;
    }
    void sheetHandle(LinearLayout parent,View sheet){
        FrameLayout area=new FrameLayout(this);View grip=new View(this);grip.setBackground(ui.shape(ui.muted,99,0,0));
        area.addView(grip,ui.fp(36,4,Gravity.CENTER));parent.addView(area,ui.lp(Ui.MATCH,24));
        area.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        final float[] y={0};area.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case android.view.MotionEvent.ACTION_DOWN:y[0]=e.getRawY();v.getParent().requestDisallowInterceptTouchEvent(true);return true;
                case android.view.MotionEvent.ACTION_MOVE:sheet.setTranslationY(Math.max(0,e.getRawY()-y[0]));return true;
                case android.view.MotionEvent.ACTION_UP:if(e.getRawY()-y[0]>=ui.f(60))dismiss();
                case android.view.MotionEvent.ACTION_CANCEL:sheet.setTranslationY(0);return true;
                default:return false;
            }
        });
    }
    void settingsDrawer(){
        LinearLayout r=sheet(t("scene.parametres"),14,true,true);
        choice(r,t("nav.personnages"),"smile",false,()->go("personnages"));
        choice(r,t("scene.voixSection"),"voice",false,()->settings("voix"));
        choice(r,t("app.titre"),"settings",false,this::appMenu);
    }
    void dismiss(){flushSceneSettings();backModal=null;if(modalCleanup!=null){Runnable clean=modalCleanup;modalCleanup=null;clean.run();}if(modal!=null){
        root.removeView(modal);modal=null;dimmedScene=false;content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(focusBeforeModal!=null&&focusBeforeModal.isAttachedToWindow())focusBeforeModal.requestFocus();focusBeforeModal=null;
        if(stage!=null)stage.refresh();}
        if(isForeground&&exports!=null)handler.post(exports::foreground);
    }
    void choice(LinearLayout r,String title,String icon,boolean selected,Runnable fn){ui.add(r,ui.choice(title,icon,selected,fn),4);}
    void choose(String title,List<String> names,int selected,Consumer<Integer> fn){LinearLayout r=sheet(title);for(int i=0;i<names.size();i++){int p=i;choice(r,names.get(i),null,i==selected,()->{dismiss();fn.accept(p);});}}
    void confirm(String title,Runnable fn){LinearLayout r=sheet(t("commun.oui"));ui.add(r,ui.p(title),4);LinearLayout row=ui.row();row.setGravity(Gravity.RIGHT);ui.add(r,row,12);
        row.addView(ui.button(t("commun.annuler"),null,this::dismiss));ui.gap(row,10);row.addView(ui.button(t("commun.oui"),null,true,false,()->{dismiss();fn.run();}));}
    void note(String m,String type){note(m,type,4500);}
    void note(String m,String type,long duration){
        if(root==null)return;LinearLayout r=ui.row();r.setBackground(ui.shape(ui.surface2,12,ui.border,1));ui.pad(r,0,0,6,0);
        View bar=new View(this);bar.setBackgroundColor(type.equals("warn")?ui.warn:type.equals("error")?ui.danger:type.equals("ok")?ui.ok:ui.accent);r.addView(bar,ui.lp(4,44));ui.gap(r,12);
        TextView p=ui.p(m);ui.pad(p,0,10);ui.grow(r,p);
        // Erreur ou alerte : un bouton « Copier » pour envoyer le message exact.
        if(type.equals("error")||type.equals("warn")){TextView c=ui.button("Copier",null,false,true,()->copy("Lectura",m));ui.pad(c,8,0);r.addView(c,ui.lp(Ui.WRAP,48));}
        View x=ui.iconButton("x",t("commun.fermer"),ui.mutedText,16,()->toasts.removeView(r));r.addView(x,ui.lp(48,48));
        if(toasts.getChildCount()>=3)toasts.removeViewAt(0);ui.add(toasts,r,0);p.announceForAccessibility(m);handler.postDelayed(()->toasts.removeView(r),duration);
    }
    void log(String where,Throwable e){String m=e.getMessage()!=null?e.getMessage():e.toString();journal.addLast(Instant.now()+" ["+where+"] "+m);
        if(usage!=null)usage.event("erreur","ou",where,"type",e.getClass().getSimpleName());
        if(journal.size()>50)journal.removeFirst();android.util.Log.e("Lectura",where,e);}
    void report(String where,Throwable e){log(where,e);note(e.getMessage()==null?e.toString():e.getMessage(),"error",6500);}
    void copy(String desc,String text){getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(desc,text));note(t("commun.copie"),"ok");}
    void hideKeyboard(){if(getCurrentFocus()!=null)getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getCurrentFocus().getWindowToken(),0);}

    boolean progressiveEnabled(){return db.settings.optBoolean(ProgressivePlayback.SETTING,false);}
    private String signature(boolean silent){return project.text+"\u0001"+silent+"|"+project.fileAudio+"|"+project.fileName+"|"+project.engine+"|"+project.voice+"|"+hdId()+"|"+project.pitch+"|"+project.cps+"|"+progressiveEnabled()+"|"+project.holoContext+"|"+HoloPreplanner.decisionsKey(project.holoDecisions)+"|"+ChoixHolo.empreinte(this);}
    void launch(boolean silent){launch(silent,false);}
    private void launch(boolean silent,boolean video){
        if(scene==null||preparing)return;initTalk();if(!video&&reading!=null&&reading.playing&&!silent){reading.pause();playState();return;}
        String text=project.text;if(text.trim().isEmpty()){note(t("scene.err.texteVide"),"warn");scene.edit.requestFocus();return;}
        String signature=signature(silent);
        if(exports.capturing()&&!silent){startPlaying();return;}
        if(exports.busy())return;
        if(!video&&reading!=null&&(sig.equals(signature)||!silent&&reading.silent&&!stopped&&!reading.ended)){
            if(stopped||reading.ended)reading.seek(0);startPlaying();return;}
        if(!silent&&!project.fileAudio&&!Hd.hdEngine(project.engine)&&hdId().isEmpty()&&!talk.ready&&!talk.failure){note(t("scene.prep.ressources"),"info");return;}
        keepOrCancelPrewarm(silent,text,hdId());if(preparingStream!=null)cancelPreparation();hideKeyboard();content.requestFocus();if(reading!=null){reading.close();reading=null;}stopped=true;preparing=true;preparingVideo=video;playState();
        int ticket=++generation;final long prepStarted=android.os.SystemClock.elapsedRealtime();Project cfg=Project.fromJson(project.json());String lang=db.locale();
        boolean automatic=cfg.engine.equals("auto");List<String> choices=automatic?hd.automatic(lang):Hd.hdEngine(cfg.engine)?List.of(cfg.voice):List.of();
        JSONObject personal=object(db.settings,"motsPerso");Voice v=!silent&&!cfg.fileAudio&&!Hd.hdEngine(cfg.engine)?talk.choose(lang,automatic?"":cfg.voice):null;
        boolean localReady=talk.ready;File audio=db.audio(project),cache=getCacheDir();
        LinearLayout loading=sceneOverlay(t(video?"android.video.preparing":"scene.prep.titre"));TextView loadingText=ui.small(t("scene.prep.ressources"));ui.add(loading,loadingText,5);
        SentenceLoader bar=new SentenceLoader(this,ui,!reduced());ui.add(loading,bar,12);
        ui.add(loading,ui.button(t("commun.annuler"),null,this::stop),8);
        AudioPreparation.Request request=new AudioPreparation.Request(cfg,text,lang,silent,automatic,choices,personal,v,localReady,audio,cache);
        Hd.Progress progress=(n,total)->handler.post(()->{
            if(ticket!=generation||!preparing)return;
            loadingText.setText(t("voix.hd.synthesePhrase","i",Math.min(n+1,total),"n",total));bar.progress(n,total);
        });
        // Les hologrammes se préparent dans toutes les scènes, pas seulement en mode Atlas.
        prefetchHolo(text,cfg.holoContext,cfg.holoDecisions);
        boolean progressive=!video&&ProgressivePlayback.eligible(progressiveEnabled(),silent,cfg.fileAudio,choices.isEmpty()?"":choices.get(0),cfg.speed);
        ProgressivePlayback stream=progressive?new ProgressivePlayback(
            ()->handler.post(()->{if(ticket==generation&&reading!=null){reading.time();playState();}}),
            error->handler.post(()->{if(ticket==generation)sceneError(error);})):null;
        preparingStream=stream;
        preparation=queue.submit(()->new AudioPreparation(refs,hd,talk).run(request,this::t,progress,
            prepared->{
                AtlasPlan atlas=prepareAtlas(text,prepared.segments,cfg.holoContext,cfg.holoDecisions);
                return pcmDelivery.post(()->{
                    if(generation!=ticket||scene==null){prepared.close();return;}
                    boolean attached=false;
                    try{
                        boolean continued=stream!=null&&reading!=null&&reading.stream==stream;
                        if(continued){
                            // La finalisation garde l’état choisi par l’utilisateur : une lecture en pause reste en pause.
                            boolean wasPlaying=reading.playing;
                            reading.installPrefix(prepared);attached=true;
                            stream.expose(prepared.pcm.frames,true);
                            if(!wasPlaying&&!reading.playing)stream.pause();
                        }else{
                            if(stream!=null)stream.close();
                            if(prepared.voiceUsed.equals("estelle")&&prepared.pcm!=null&&!silent&&!cfg.fileAudio){
                                ProgressivePlayback full=new ProgressivePlayback(
                                    ()->handler.post(()->{if(ticket==generation&&reading!=null){reading.time();playState();}}),
                                    error->handler.post(()->{if(ticket==generation)sceneError(error);}));
                                try{full.openFinal(prepared.pcm);reading=new Reading(text,prepared,full,this::readingFinished);}
                                catch(Exception error){full.close();throw error;}
                            }else reading=new Reading(text,prepared.segments,prepared.terminal,silent,prepared.pcm,talk,v,cfg,1,this::readingFinished,this::readingError);
                            attached=true;
                        }
                        preparation=null;preparingStream=null;
                        String voiceUsed=prepared.voiceUsed;synthesisVoice=voiceUsed;
                        if(!silent&&!cfg.fileAudio&&!choices.isEmpty()&&!choices.get(0).equals(voiceUsed)){
                            JSONObject fallback=hd.voice(voiceUsed);note(t("android.voice.fallback","nom",fallback==null?voiceUsed:fallback.optString("nom")),"warn",5000);
                        }
                        reading.performance=prepared.performance;reading.aicha=prepared.aicha;reading.atlas=atlas;avertirHolo(atlas);
                        if(stage.sprite!=null&&stage.sprite.robotStage!=null&&!stage.sprite.reduced&&cfg.emotions)
                            reading.choreograph(RobotChoreo.plan(prepared.segments,reading.mediaDuration));
                        preparing=false;preparingVideo=false;sig=signature;clearOverlay();applyVolume();reading.speed(project.speed);
                        usage.event("preparation","ms",String.valueOf(android.os.SystemClock.elapsedRealtime()-prepStarted),"moteur",cfg.engine,"mode",video?"video":silent?"apercu":"lecture");
                        if(silent&&scene!=null)scene.showSilentPreviewNotice(t("scene.apercuActif"));
                        if(video){
                            // Record from the beginning only after the complete audio is ready.
                            // The encoder, not the audio worker, starts the playback clock.
                            playState();if(isForeground)exports.toggle();
                        }else if(!continued&&isForeground)startPlaying();else playState();
                    }catch(Exception e){if(!attached)prepared.close();sceneError(e);}
                },prepared::close);
            },
            e->handler.post(()->{if(ticket==generation)sceneError(e);}),stream,
            (part,frames)->{
                AtlasPlan atlas=prepareAtlas(text,part.segments,cfg.holoContext,cfg.holoDecisions);
                handler.post(()->{
                    if(generation!=ticket||preparingStream!=stream||scene==null)return;
                    try{
                        boolean first=reading==null;
                        if(first){
                            reading=new Reading(text,part,stream,this::readingFinished);
                            synthesisVoice="estelle";preparing=false;stopped=false;sig=signature;clearOverlay();
                            applyVolume();
                        }else reading.installPrefix(part);
                        reading.atlas=atlas;if(first)avertirHolo(atlas);stream.expose(frames,false);
                        if(first&&isForeground)startPlaying();else playState();
                    }catch(Exception e){sceneError(e);}
                });
            }));
    }
    private void cancelPreparation(){
        generation++;if(preparation!=null)preparation.cancel(true);preparation=null;preparing=false;preparingVideo=false;
        if(preparingStream!=null){preparingStream.close();preparingStream=null;}
    }
    /**
     * Hologrammes de la lecture. Aucune planche de repli : si l’Atlas manque, la vidéo n’en montre aucun et
     * {@link AtlasPlan#manque} dit pourquoi (affiché à l’écran).
     */
    AtlasPlan prepareAtlas(String text,List<Script.Segment> parts,String context,List<HoloPreplanner.Decision> decisions){
        try{
            if(ChoixHolo.actif(this)){
                // Choix par phrase (défaut) : exactement les hologrammes activés dans le carnet.
                ProcesseurPaquet paquet=ProcesseurPanel.paquetPret(this);
                AtlasPlan choix=new AtlasPlan(new java.util.ArrayList<>());
                if(paquet!=null){
                    HoloCatalog catalogue=ChoixPhrases.catalogue(paquet);
                    // Délai 0 : deux phrases choisies avec la même fiche restent toutes les deux visibles.
                    choix.holo=HoloPlan.fromPlacements(holoPlacements(text,context,catalogue,decisions),parts,id->catalogue.item(id)!=null,catalogue,0);
                }
                int[] bilan=ChoixPhrases.bilan(this,paquet,text);
                if(bilan[0]>0&&paquet==null)choix.manque="holo.manque.paquet";
                else if(bilan[0]>bilan[1])choix.manque="holo.manque.fiche";
                return choix;
            }
            // Planificateur historique : Atlas téléchargé requis, sans planches embarquées.
            HoloAtlas holoAtlas=new HoloAtlas(getFilesDir());
            AtlasPlan plan=new AtlasPlan(new java.util.ArrayList<>());
            if(!holoAtlas.enabled()){plan.manque="holo.manque.atlas";return plan;}
            HoloCatalog catalog=HoloCatalog.load(holoAtlas,holoAtlas.cachedIndex());
            plan.holo=HoloPlan.fromPlacements(holoPlacements(text,context,catalog,decisions),parts,id->catalog.item(id)!=null,catalog,holoDelayMs());
            return plan;
        }
        catch(java.util.concurrent.CancellationException ignored){return null;}
        catch(RuntimeException e){handler.post(()->log("atlas",e));return null;} // A missing drawing never prevents reading.
    }
    /** Dit à l’écran pourquoi un hologramme activé ne peut pas s’afficher. */
    void avertirHolo(AtlasPlan plan){
        if(plan!=null&&plan.manque!=null)note(t(plan.manque),"warn",6500);
    }
    // Pré-planification du texte entier, calculée une fois : la lecture, chaque partie progressive et l’export la reprennent.
    // Elle tourne sur un fil dédié, lancé dès le début de la lecture : le premier son n’attend pas le planificateur.
    private final ExecutorService holoPlanner=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"holo-plan");t.setDaemon(true);return t;});
    private final Object holoLock=new Object();
    private String holoKey;private List<HoloPreplanner.Placement> holoPlaced;
    List<HoloPreplanner.Placement> holoPlacements(String text,String context,HoloCatalog catalog,List<HoloPreplanner.Decision> decisions){
        // Choix par phrase : lus dans le carnet à chaque appel (pas de cache : un choix change sans changer le texte).
        if(ChoixHolo.actif(this))return ChoixPhrases.placements(this,ProcesseurPanel.paquetPret(this),text);
        int ids=0;for(HoloTriggers.Entry e:catalog.entries())ids=31*ids+e.id.hashCode();
        String key=context+"|"+catalog.entries().size()+"|"+ids+"|"+text.length()+"|"+text.hashCode()+"|"+HoloPreplanner.decisionsKey(decisions);
        synchronized(holoLock){
            if(!key.equals(holoKey)){holoPlaced=HoloPreplanner.plan(text,catalog.entries(),holoGate(),context,decisions).placements;holoKey=key;}
            return holoPlaced;
        }
    }
    /** Lance la pré-planification en arrière-plan ; l’appel suivant de holoPlacements l’attend au lieu de la refaire. */
    void prefetchHolo(String text,String context,List<HoloPreplanner.Decision> decisions){
        holoPlanner.submit(()->{
            try{
                HoloAtlas holoAtlas=new HoloAtlas(getFilesDir());
                if(holoAtlas.enabled())holoPlacements(text,context,HoloCatalog.load(holoAtlas,holoAtlas.cachedIndex()),decisions);
            }catch(RuntimeException e){handler.post(()->log("atlas",e));}
        });
    }
    /** Détecteur émotionnel du planificateur : toujours actif, indépendamment du réglage des émotions de la voix. */
    HoloMoodGate holoGate(){
        Script.Keywords words=new Script.Keywords(refs,db.locale(),Refs.object(db.settings,"motsPerso"));
        return new HoloMoodGate(new Mood(refs,db.locale(),words,true,false));
    }
    /** Diagnostic calculé hors du fil principal ; le résultat (null si l’Atlas n’est pas installé) revient sur le fil principal. */
    void holoDiagnosticAsync(String text,String context,List<HoloPreplanner.Decision> decisions,Consumer<HoloPreplanner.Result> done){
        holoPlanner.submit(()->{
            HoloPreplanner.Result result=null;
            try{result=holoDiagnostic(text,context,decisions);}catch(RuntimeException e){handler.post(()->log("atlas",e));}
            HoloPreplanner.Result shown=result;
            handler.post(()->done.accept(shown));
        });
    }
    /** Diagnostic du planificateur pour l’éditeur (passages, décisions, motifs) ; null si l’Atlas n’est pas installé. */
    HoloPreplanner.Result holoDiagnostic(String text,String context,List<HoloPreplanner.Decision> decisions){
        HoloAtlas holoAtlas=new HoloAtlas(getFilesDir());
        if(!holoAtlas.enabled())return null;
        return HoloPreplanner.plan(text,HoloCatalog.load(holoAtlas,holoAtlas.cachedIndex()).entries(),holoGate(),context,decisions);
    }
    /** Délai avant qu’un même hologramme ne réapparaisse (réglage de l’Atlas, 20 s par défaut). */
    long holoDelayMs(){return Math.max(0,db.settings.optInt("holoDelai",20))*1000L;}
    boolean faceCamera(){return db.settings.optBoolean("modeFaceCamera");}
    /** Mode face caméra : personnage seul en 9:16. L’Atlas est coupé à l’entrée et rétabli à la sortie. */
    void setFaceCamera(boolean on){
        if(stage==null||on==faceCamera())return;
        if(on){db.set("modeAtlasAvantFace",db.settings.optBoolean("modeAtlas"));db.set("modeFaceCamera",true);db.set("modeAtlas",false);stage.setAtlas(false);}
        else{boolean atlasAvant=db.settings.optBoolean("modeAtlasAvantFace");db.set("modeFaceCamera",false);db.set("modeAtlas",atlasAvant);stage.setAtlas(atlasAvant);}
        stage.updateFraming();stage.refresh();scene.update();
    }
    void setAtlas(boolean enabled){
        if(stage==null)return;
        if(enabled&&faceCamera()){note(t("android.video.face.atlas"),"info");return;}
        db.set("modeAtlas",enabled);stage.setAtlas(enabled);scene.update();
    }
    FrameLayout sceneOverlay;
    LinearLayout sceneOverlay(String title){
        clearOverlay();sceneOverlay=new FrameLayout(this);sceneOverlay.setBackground(ui.shape(0xe00d0d12,ui.radiusLg,0,0));sceneOverlay.setClickable(true);sceneOverlay.setElevation(ui.f(9));ui.pad(sceneOverlay,12,12);
        LinearLayout c=ui.card();c.setGravity(Gravity.CENTER_HORIZONTAL);TextView h=ui.heading(title,2);h.setGravity(Gravity.CENTER);ui.add(c,h,0);
        ScrollView s=ui.scroll();s.addView(c,new ScrollView.LayoutParams(-1,-2));
        sceneOverlay.addView(s,ui.fp(Math.max(120,Math.min(440,stage.getWidth()/ui.density-24)),Ui.WRAP,Gravity.CENTER));stage.addView(sceneOverlay,ui.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP));return c;
    }
    void clearOverlay(){if(sceneOverlay!=null){if(sceneOverlay.getParent() instanceof FrameLayout)((FrameLayout)sceneOverlay.getParent()).removeView(sceneOverlay);sceneOverlay=null;}}
    void sceneError(Throwable error){if(stage==null)return;exports.abandon();log("scene",error);cancelPreparation();if(reading!=null){reading.close();reading=null;}sig="";preparing=false;stopped=true;playState();
        LinearLayout card=sceneOverlay(t("scene.err.titre"));TextView p=ui.p(error.getMessage()==null?error.toString():error.getMessage());p.setGravity(Gravity.CENTER);ui.add(card,p,8);
        ui.add(card,ui.button(t("commun.fermer"),null,this::clearOverlay),8);ui.add(card,ui.button(t("nav.reglages"),null,()->go("reglages")),6);
        ui.add(card,ui.button(t("scene.voix.choisir"),"voice",this::chooseVoice),6);
        ui.add(card,ui.button(t("scene.apercuSansSon"),null,()->launch(true)),6);ui.add(card,ui.button(t("commun.reessayer"),null,true,false,()->launch(false)),6);
    }
    private void readingError(String code){sceneError(new IOException(code.equals("bloquee")?t("voix.err.bloquee"):code.equals("non-demarree")?t("voix.err.nonDemarree"):t("voix.err.lecture","code",code)));}
    void startPlaying(){try{stopped=false;reading.play();playState();}catch(Exception e){sceneError(e);}}
    void adjustRate(){try{if(reading!=null){reading.speed(project.speed);exports.mark(true);}}catch(RuntimeException e){sceneError(e);}}
    private void applyVolume(){if(reading.stream!=null)reading.stream.estelleGain(estelleVolume()/100f);reading.volume(volume(),muted);}
    void adjustVolume(){if(reading!=null)applyVolume();if(hdEstelle!=null){hdEstelle.estelleGain(estelleVolume()/100f);hdEstelle.volume(muted?0:volume());}if(hdPlayer!=null)hdPlayer.setVolume(muted?0:volume(),muted?0:volume());if(scene!=null)scene.update();}
    void stop(){cancelPrewarm();exports.stop();if(preparing||preparingStream!=null){cancelPreparation();clearOverlay();
        if(reading!=null&&reading.rendering()){reading.close();reading=null;sig="";}}
        if(reading!=null)reading.pause();stopped=true;playState();}
    void readingFinished(){stopped=true;playState();exports.naturalEnd();}
    void playState(){exports.mark(false);exports.syncControls();if(scene!=null){scene.update();stage.refresh();}if(reading!=null&&reading.playing)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
    void seek(int ms){if(reading==null||reading.rendering())return;double now=reading.time();if(reading.ended)stopped=false;reading.seek(now+ms);playState();exports.mark(true);}
    void nextExpression(){List<String> ids=new ArrayList<>();ids.add("");refs.expressions().keys().forEachRemaining(id->{if(!id.equals("neutre"))ids.add(id);});
        forced=ids.get((ids.indexOf(forced)+1)%ids.size());if(stage!=null)stage.refresh();
        note(t("scene.expression")+" : "+t("expr."+(forced.isEmpty()?"auto":forced)),"info",1800);}
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getKeyCode()==KeyEvent.KEYCODE_ESCAPE&&modal!=null){onBackPressed();return true;}
        if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0&&!e.isCtrlPressed()&&!e.isMetaPressed()&&!e.isAltPressed()&&modal==null&&stage!=null&&!(getCurrentFocus() instanceof EditText)){
            switch(e.getKeyCode()){
                case KeyEvent.KEYCODE_SPACE:if(getCurrentFocus()!=null&&getCurrentFocus().isClickable())break;launch(false);return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:seek(-5000);return true;case KeyEvent.KEYCODE_DPAD_RIGHT:seek(5000);return true;
                case KeyEvent.KEYCODE_P:presentation(!stage.presenting);return true;case KeyEvent.KEYCODE_M:muted=!muted;adjustVolume();return true;
                case KeyEvent.KEYCODE_F:fullscreen();return true;case KeyEvent.KEYCODE_E:nextExpression();return true;
                case KeyEvent.KEYCODE_ESCAPE:presentation(false);return true;
                case KeyEvent.KEYCODE_S:capturePng();return true;case KeyEvent.KEYCODE_R:record();return true;
                default:break;}
        }return super.dispatchKeyEvent(e);
    }
    String hdId(){return project.engine.equals("auto")?hd.autoVoice(db.locale()):Hd.hdEngine(project.engine)?project.voice:"";}
    String voiceName(){
        if(project.fileAudio)return project.fileName.isEmpty()?t("scene.voix.fichierAbsent"):project.fileName+" · "+Refs.time(project.duration);
        String id=hdId();
        if(!id.isEmpty()||Hd.hdEngine(project.engine)){
            JSONObject v=hd.voice(id);return hd.installed(v)?"Lectura HD · "+v.optString("nom"):t("scene.voix.hdAbsente");
        }
        Voice v=talk==null?null:talk.choose(db.locale(),project.engine.equals("auto")?"":project.voice);
        if(v!=null)return v.getName();return t("scene.voix.aucune");
    }
    void chooseVoice(){
        initTalk();
        LinearLayout r=sheet(t("scene.voix.choisir"));ui.group(r,t("android.voice.sources"),true);
        choice(r,t("android.voice.auto"),"sparkle",!project.fileAudio&&project.engine.equals("auto"),()->{dismiss();selectVoice("auto","");});
        for(JSONObject v:installedHd()){
            String id=v.optString("id"),engine=Hd.engine(v);
            choice(r,"Lectura HD · "+v.optString("nom"),"sparkle",!project.fileAudio&&project.engine.equals(engine)&&project.voice.equals(id),()->{dismiss();selectVoice(engine,id);});
        }
        choice(r,t("voix.hd.gerer"),"download",false,()->go("reglages"));
        ui.group(r,t("scene.voix.systeme"),false);List<Voice> voices=talk.voices(db.locale());
        if(voices.isEmpty())ui.add(r,ui.small(t("voix.err.aucune")),0);
        for(Voice voice:voices)choice(r,voice.getName(),"voice",!project.fileAudio&&project.engine.equals("webspeech")&&project.voice.equals(voice.getName()),()->{dismiss();selectVoice("webspeech",voice.getName());});
        ui.group(r,t("scene.voix.fichierTitre"),false);choice(r,project.fileAudio?voiceName():t("scene.voix.fichier"),"upload",project.fileAudio,()->{dismiss();pickAudio();});
    }
    void selectVoice(String engine,String id){
        if(preparing||reading!=null&&(reading.playing||reading.rendering()))stop();clearOverlay();
        project.fileAudio=false;project.engine=engine;project.voice=id;db.set("moteurVoix",engine);db.set("voixId",id);
        if(scene!=null){scene.voice();preloadVoice();}else if(screens!=null&&route.equals("reglages"))screens.refresh();
    }
    void pick(String mime,Consumer<Uri> onResult){Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime);request(intent,onResult);}
    void createFile(String mime,String name,Consumer<Uri> writer){request(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name),writer);}
    private void request(Intent intent,Consumer<Uri> callback){if(result!=null)return;result=callback;try{startActivityForResult(intent,73);}catch(Exception e){result=null;report("fichier",e);}}
    @Override protected void onActivityResult(int code,int outcome,Intent data){super.onActivityResult(code,outcome,data);if(code==73){Consumer<Uri> cb=result;result=null;if(outcome==RESULT_OK&&data!=null&&data.getData()!=null&&cb!=null)cb.accept(data.getData());}}
    String fileName(Uri uri){try(android.database.Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return "audio";}
    String fileText(Uri uri,int max)throws IOException {try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Fichier illisible.");return new String(Refs.read(in,max),StandardCharsets.UTF_8).replaceFirst("^\ufeff","");}}
    void writeDoc(String mime,String file,String text){createFile(mime,file,uri->{try(java.io.OutputStream o=getContentResolver().openOutputStream(uri,"wt")){if(o==null)throw new IOException("Fichier indisponible.");o.write(text.getBytes(StandardCharsets.UTF_8));}catch(Exception e){report("fichier",e);}});}
    void pickAudio(){
        request(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"audio/*","video/webm","application/ogg"}),uri->importAudio(uri,fileName(uri)));
    }
    void importAudio(Uri uri,String name){
        Project target=project;File dest=db.audio(target);queue.submit(()->{
            File temp=null;try{temp=File.createTempFile("import-",".audio",dest.getParentFile());
                try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(temp)){
                    if(in==null)throw new IOException("Fichier illisible.");byte[] bytes=new byte[65536];long total=0;for(int n;(n=in.read(bytes))>=0;){Pcm.interrupted();if((total+=n)>Pcm.MAX_BYTES)throw new IOException("Fichier audio trop volumineux.");out.write(bytes,0,n);}}
                String duration;try(android.media.MediaMetadataRetriever media=new android.media.MediaMetadataRetriever()){
                    media.setDataSource(temp.getPath());duration=media.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
                    if(duration==null||!"yes".equals(media.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)))throw new IOException("Format audio non reconnu (MP3, WAV, Ogg, M4A, AAC, WebM).");}
                java.nio.file.Files.move(temp.toPath(),dest.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);long ms=Long.parseLong(duration);
                handler.post(()->{target.fileAudio=true;target.fileName=name;target.duration=ms;sig="";if(scene!=null)scene.voice();});
            }catch(Exception e){handler.post(()->report("audio",e));}finally{if(temp!=null)temp.delete();}
        });
    }
    void capturePng(){if(reading==null){note(t("scene.err.rienACapturer"),"info");return;}
        boolean portrait=viewportHeight()>content.getWidth()/ui.density;int w=portrait?1080:1280,h=portrait?1920:720;
        android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
        stage.updatePose(SystemClock.uptimeMillis()-stage.initial);stage.drawPng(new android.graphics.Canvas(b),w,h);
        String name=project.base()+"-"+Instant.now().toString().substring(0,19).replaceAll("[:T]","-")+".png";
        createFile("image/png",name,uri->{try(java.io.OutputStream output=getContentResolver().openOutputStream(uri,"wt")){if(output==null||!b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output))throw new IOException("Capture impossible.");note(t("scene.captureOk"),"ok");}catch(Exception e){report("capture",e);}finally{b.recycle();}});}
    void record(){
        if(scene==null)return;
        if(preparingVideo){stop();return;}
        if(exports.offerPending()){exports.foreground();return;}
        if(exports.busy()||preparing||(reading!=null&&(reading.rendering()||sig.equals(signature(reading.silent))))){exports.toggle();return;}
        launch(false,true);
    }
    void recordFrame(double now){exports.frame(now);}
    void renderRoute(String name){if(name.equals("reglages")&&settingsSection.equals("voix"))initTalk();screens=new Screens(this,name);}
    List<JSONObject> installedHd(){return hd.installed();}
    void hdPanel(LinearLayout c){LinearLayout rows=ui.col();ui.add(c,rows,0);new HdPanel(this,rows);}
    void stopHdExample(){hdDemoGen++;if(hdListening!=null)hdListening.cancel(true);hdListening=null;if(hdEstelle!=null){hdEstelle.close();hdEstelle=null;}if(hdPlayer!=null){hdPlayer.release();hdPlayer=null;}}
    void hdExample(String id,String text,float rate){
        boolean loading=hdListening!=null&&!hdListening.isDone();stopHdExample();if(loading)return;
        initTalk();talk.cancel();int ticket=hdDemoGen;note(t("voix.hd.ecoute.chargement"),"info",8000);
        hdListening=queue.submit(()->{try(HdResult r=new HdResult(hd.synth(text,id,28,(now,total)->{}))){
            File wav=r.synthesis.pcm.file;handler.post(()->{if(ticket!=hdDemoGen||!isForeground)return;
                try{
                    if(id.equals("estelle")){
                        hdEstelle=new ProgressivePlayback(()->handler.post(()->{if(ticket==hdDemoGen&&hdEstelle!=null&&hdEstelle.ended())stopHdExample();}),
                            e->handler.post(()->{if(ticket==hdDemoGen){stopHdExample();report("voix-hd",e);}}));
                        hdEstelle.openFinal(r.synthesis.pcm);hdEstelle.speed(rate);hdEstelle.estelleGain(estelleVolume()/100f);hdEstelle.volume(muted?0:volume());hdEstelle.play();return;
                    }
                    hdPlayer=new android.media.MediaPlayer();hdPlayer.setDataSource(wav.getPath());hdPlayer.setVolume(muted?0:volume(),muted?0:volume());
                    hdPlayer.setOnCompletionListener(player->{player.release();if(hdPlayer==player)hdPlayer=null;});hdPlayer.setOnPreparedListener(player->{player.start();player.setPlaybackParams(new android.media.PlaybackParams().allowDefaults().setSpeed(rate).setPitch(1));});hdPlayer.prepareAsync();
                }catch(Exception e){stopHdExample();report("voix-hd",e);}
            });
        }catch(Exception e){handler.post(()->{if(ticket==hdDemoGen)report("voix-hd",e);});}});
    }
    private static final class HdResult implements AutoCloseable {
        final Hd.Synthesis synthesis;HdResult(Hd.Synthesis s){synthesis=s;}
        @Override public void close(){synthesis.pcm.close();}
    }
    void downloadVoice(String id){
        if(!hdDownloading.isEmpty())return;
        int ticket=++downloadGen;hdDownloading=id;hdDownloaded=0;hdDownloadTotal=hd.size(hd.voice(id));
        cancelPrewarm();stopHdExample();refreshVoicePanel();
        hdDownload=queue.submit(()->{
            try{
                hd.download(id,(n,total)->handler.post(()->{if(ticket==downloadGen){hdDownloaded=n;hdDownloadTotal=total;if(downloadProgress!=null)downloadProgress.run();}}));
                handler.post(()->{if(ticket==downloadGen){hdDownloading="";note(t("voix.hd.prete"),"ok");refreshVoicePanel();if(scene!=null)scene.voice();}});
            }catch(Exception e){handler.post(()->{if(ticket==downloadGen){hdDownloading="";refreshVoicePanel();report("voix-hd",e);}});}
        });
    }
    void cancelVoiceDownload(){
        downloadGen++;if(hdDownload!=null)hdDownload.cancel(true);hdDownload=null;hdDownloading="";
    }
    void pickInt8(){
        pick("application/zip",uri->changeInt8(uri));
    }
    void changeInt8(Uri uri){
        if(int8Task!=null)return;
        cancelPrewarm();stopHdExample();
        if(uri!=null)note(t("android.voice.int8.verify"),"info");
        int8Task=queue.submit(()->{
            try{
                if(uri==null)hd.removeInt8();
                else try(InputStream in=getContentResolver().openInputStream(uri)){hd.importInt8(in);}
                handler.post(()->{int8Task=null;sig="";note(t(uri==null?"android.voice.int8.removed":"android.voice.int8.active"),"ok");refreshVoicePanel();});
            }catch(Exception e){handler.post(()->{int8Task=null;report("estelle-int8",e);refreshVoicePanel();});}
        });
        refreshVoicePanel();
    }
    void refreshVoicePanel(){if(screens!=null&&route.equals("reglages"))screens.refresh();}
    void clearHd(){stopHdExample();cancelVoiceDownload();queue.submit(()->{hd.removeAll();handler.post(()->{
        note(t("reglages.stockage.libere"),"ok");if(screens!=null&&route.equals("reglages"))screens.refresh();});});}
    private List<Script.Segment> subtitleTimings(){
        if(project.fileAudio||reading==null||reading.silent||!reading.text.equals(project.text)||!sig.equals(signature(false)))return project.recalc();
        return Script.spokenSubtitleTimings(reading.timeline.parts,reading.rate);
    }
    void menu(){menu(t("scene.menu"));}
    void plusMenu(){menu(t("android.studio.plus"));}
    /** Enregistre le projet courant ; utilisé par le menu Plus et par la page Projet du studio. */
    void saveProject(){try{project.recalc();db.save(project);lastDraft=project.json().toString();note(t("editeur.enregistre"),"ok");}catch(IOException e){report("projet",e);}}
    /** Menu ⋮ : projets et atlas, raccourcis de scène. Titre, Enregistrer et Export vidéo sont dans leurs pages ; SRT/VTT, .lectura, capture et Mes vidéos dans Export. */
    private void menu(String heading){
        LinearLayout r=sheet(heading);ui.menuGroup(r,t("menu.projet"),6);
        choice(r,t("editeur.enregistrer"),"save",false,()->{dismiss();saveProject();}); // Seul accès à la bibliothèque Projets : ne pas retirer sans autre entrée.
        choice(r,t("nav.projets"),"folder",false,()->go("projets"));
        ui.menuGroup(r,t("menu.scene"),2);
        choice(r,t("scene.atlas"),"sparkle",stage.atlasMode,()->{dismiss();setAtlas(!stage.atlasMode);});
        ui.add(r,ui.small("● "+t(online()?"net.enLigne":"net.horsLigne")),14);
    }
    /** Import d’un texte depuis le menu ⋮. */
    void importText(){pick("text/*",uri->{try{project.text=Script.letters(fileText(uri,2_000_000));if(project.title.isEmpty())project.title=fileName(uri).replaceFirst("\\.[^.]+$", "");
        project.recalc();scene.edit.setText(project.text);}catch(Exception e){report("import",e);}});}
    /** Import de sous-titres SRT ; page Export du studio. */
    void importSubtitles(){pick("*/*",uri->{try{
        Script.importSubtitles(fileText(uri,500000),project);
        open(project); // Reprepare even if the new cues contain the same text with different times.
        note(t("editeur.sousTitresImportes","n",project.segments.length()),"ok");
    }catch(Exception e){report("sous-titres",e);}});}
    /** Export du projet .lectura ; page Export du studio. */
    void exportProject(){project.recalc();writeDoc("application/json",project.base()+".lectura",project.json().toString());}
    /** Export des sous-titres SRT ou VTT ; page Export du studio. */
    void exportSubtitles(String format){
        if(preparingStream!=null){note(t("android.voice.progressive.export"),"info");return;}
        if(project.text.trim().isEmpty()){note(t("scene.err.texteVide"),"warn");return;}
        writeDoc(format.equals("srt")?"application/x-subrip":"text/vtt",project.base()+"."+format,Script.subtitles(subtitleTimings(),format.equals("vtt")));
    }
    void movies(){exports.library();}
}
