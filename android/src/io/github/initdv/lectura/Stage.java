package io.github.initdv.lectura;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.ScaleGestureDetector;
import android.text.Layout;
import android.text.Spannable;
import android.text.StaticLayout;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.ReplacementSpan;
import android.text.style.TypefaceSpan;
import android.util.LruCache;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import org.json.JSONException;
import org.json.JSONObject;
import static io.github.initdv.lectura.Refs.*;

/** Scene composition and clock-coupled sprite/terminal, shared with the capture renderer. */
final class Stage extends FrameLayout {
    final MainActivity a; final Ui ui; final Project project; final Sprite sprite;final Decor decor;
    final Svg artwork;
    final AichaStage aicha;
    final JSONObject term;
    private final int termBg,termBar,termBorder,termFg,termComment,termPrompt,termCommand;
    final String title;
    final boolean reduced;
    boolean masked, presenting, recording;
    final long initial=SystemClock.uptimeMillis();
    long clickAt;
    final Runnable singleClick=()->{clickAt=0;onSingle();};
    private final View eye;
    private final Face face;
    final Typeface termFont;
    private final Typeface terminalBold;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    final Path clip=new Path();
    final ScreenText screenText;
    private final TextPaint titlePaint=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private float titleWindowWidth=-1;
    private CharSequence titleLabel;
    private final int radius;
    private Reading lastReading;
    private SceneLayout screen;
    private String screenRatio="";
    private float frameLeft,frameTop,frameScale=1;
    private boolean closePortrait;
    boolean atlasMode;
    private AtlasProjection projection;
    private Reading atlasRequested;
    private Future<?> atlasTask;
    /** Horloge du dernier dessin (ms de lecture) et hologramme exporté dans la dernière image (diagnostic de l’export). */
    private double poseMs=-1;
    private String exportedHolo;
    private boolean exportedDrawn;
    private final boolean atlasReduced;

    Stage(MainActivity a,JSONObject def){
        super(a);this.a=a;ui=a.ui;project=a.project;reduced=a.reduced();
        decor=new Decor(object(a.db.settings,"decor"));
        JSONObject ts=object(a.refs.themes,"terminal");JSONObject t=ts.optJSONObject(project.terminalTheme);term=t==null?object(ts,"sombre"):t;
        termBg=color(term,"bg");termBar=color(term,"bar");termBorder=color(term,"bord");termFg=color(term,"fg");
        termComment=color(term,"com");termPrompt=color(term,"prompt");termCommand=color(term,"cmd");
        termFont=project.font.equals("Système")?Typeface.MONOSPACE:ui.mono(400);
        terminalBold=Typeface.create(termFont,700,false);
        title=a.db.settings.optString("titreTerminal");radius=Math.round(ui.radiusLg);
        titlePaint.setTypeface(ui.mono(500));titlePaint.setColor(termComment);
        boolean reduce=reduced||a.db.settings.optBoolean("reduireAnimations");atlasReduced=reduce;
        double gain=motionGain();
        if(AichaTrack.matches(def)){
            sprite=null;artwork=a.svg(def.optString("svg"));artwork.box[1]-=8;artwork.box[3]+=8;
            aicha=new AichaStage(artwork,decor,gain,reduce,a.refs.visages(),AichaGeometry.HipAnchor.read(def.optJSONArray("appuiHanche")));
        }else{
            aicha=null;sprite=new Sprite(a.refs,def,true);artwork=sprite.svg;sprite.reduced=reduce;sprite.gain=gain;
        }
        face=new Face();screenText=new ScreenText();addView(face,ui.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP));
        eye=ui.iconButton("eye",a.t("scene.oeil.masquer"),ui.violet,20,()->mask(!masked));FrameLayout.LayoutParams ep=ui.fp(48,48,Gravity.RIGHT|Gravity.TOP);ep.topMargin=ui.d(5);ep.rightMargin=ui.d(7);addView(eye,ep);eye.setVisibility(GONE);
        if(a.db.settings.optBoolean("modeAtlas"))setAtlas(true);
        else updateFraming();
    }
    void loadIdleMotions(){
        if(aicha==null||aicha.reduced)return;
        a.queue.execute(()->{
            try{
                MotionBank.Track track=a.refs.motionBank().track(AichaMotion.REST,"repos:"+project.character);
                a.handler.post(()->{if(a.stage==this){aicha.idle(track);refresh();}});
            }catch(RuntimeException e){a.handler.post(()->a.log("mouvements",e));}
        });
    }
    void closePortrait(boolean yes){
        if(closePortrait==yes)return;
        closePortrait=yes;updateFraming();
    }
    private double motionGain(){return project.motion.equals("calme")?.6:project.motion.equals("vif")?1.3:1;}
    void updateMotion(){if(aicha!=null)aicha.gain(motionGain());else sprite.gain=motionGain();refresh();}
    boolean motionReduced(){return aicha!=null?aicha.reduced:sprite.reduced;}
    void updateFraming(){
        screenRatio=outputRatio();
        screen=SceneLayout.forComposition(SceneLayout.Composition.of(screenRatio),
            framingOptions(),artwork.box,aicha!=null,atlasMode,closePortrait,faceCamera());
        placeFrame();
        face.invalidate();
        if(eye.getVisibility()==VISIBLE&&getWidth()>0){
            int r=Math.round(frameLeft+(screen.termX+screen.termWidth)*frameScale)-ui.d(7),t=Math.round(frameTop+(screen.termY+2)*frameScale),hit=ui.d(48);
            eye.layout(r-hit,t,r,t+hit);
        }
    }
    /** Cadre de sortie centré dans la scène, au rapport exact du format choisi. */
    private void placeFrame(){
        float pw=getWidth(),ph=getHeight();
        if(pw<=0||ph<=0){frameScale=ui.density;frameLeft=0;frameTop=0;return;}
        frameScale=Math.min(pw/screen.width,ph/screen.height);
        frameLeft=(pw-screen.width*frameScale)/2;frameTop=(ph-screen.height*frameScale)/2;
    }
    /** Le doigt touche-t-il le personnage ? Zone = boîte de son dessin (coin haut-gauche en actorX/actorY), en repère de la composition. */
    boolean actorAt(MotionEvent e){
        SceneLayout s=screen;
        if(s==null||artwork==null||s.actorScale<=0||frameScale<=0)return false;
        float x=(e.getX()-frameLeft)/frameScale,y=(e.getY()-frameTop)/frameScale;
        float w=artwork.box[2]*s.actorScale,h=artwork.box[3]*s.actorScale;
        return x>=s.actorX&&x<=s.actorX+w&&y>=s.actorY&&y<=s.actorY+h;
    }
    /** Réglages de cadrage affichés : copie en cours pendant un geste, sinon les réglages sauvegardés. */
    private JSONObject framingOptions(){
        return liveFraming!=null?liveFraming:a.db.settings.optJSONObject(SceneLayout.preference(atlasMode,faceCamera()));
    }
    // Gestes de cadrage, tous modes : pincer = zoom, glisser = déplacement. Mêmes bornes et même moteur que les réglages.
    // La copie du geste ne s’enregistre qu’à la fin du geste (un seul écrit par geste).
    private boolean framing,framingMoved;
    private float lastCx,lastCy,startCx,startCy;
    private JSONObject liveFraming;
    /** Pas de geste pendant un enregistrement ou un rendu : l’export doit garder le cadrage qu’il a commencé. */
    boolean canFrame(){return !a.exports.busy()&&!(a.reading!=null&&a.reading.rendering());}
    private static float centroidX(MotionEvent e,int skip){float s=0;int n=0;for(int i=0;i<e.getPointerCount();i++){if(i==skip)continue;s+=e.getX(i);n++;}return n==0?e.getX():s/n;}
    private static float centroidY(MotionEvent e,int skip){float s=0;int n=0;for(int i=0;i<e.getPointerCount();i++){if(i==skip)continue;s+=e.getY(i);n++;}return n==0?e.getY():s/n;}
    private static float round1(float v){return Math.round(v*10)/10f;}
    void beginFraming(MotionEvent e){
        framing=true;framingMoved=false;
        lastCx=startCx=centroidX(e,-1);lastCy=startCy=centroidY(e,-1);
        JSONObject base=a.db.settings.optJSONObject(SceneLayout.preference(atlasMode,faceCamera()));
        try{liveFraming=base==null?new JSONObject():new JSONObject(base.toString());}
        catch(JSONException x){liveFraming=new JSONObject();}
        // Valeurs de départ = celles affichées (mêmes repères que SceneLayout), pour que le geste parte du cadrage visible.
        boolean face=faceCamera();
        Refs.put(liveFraming,SceneLayout.Control.ZOOM.key,face?SceneLayout.Control.ZOOM.faceValue(base):SceneLayout.Control.ZOOM.fvalue(base,screen.closePortrait,atlasMode));
        Refs.put(liveFraming,SceneLayout.Control.X.key,face?SceneLayout.Control.X.faceValue(base):SceneLayout.Control.X.fvalue(base,screen.closePortrait,atlasMode));
        Refs.put(liveFraming,SceneLayout.Control.Y.key,face?SceneLayout.Control.Y.faceValue(base):SceneLayout.Control.Y.fvalue(base,screen.closePortrait,atlasMode));
    }
    void zoomBy(float factor){
        if(liveFraming==null||factor==1f)return;
        SceneLayout.Control z=SceneLayout.Control.ZOOM;
        float now=(float)liveFraming.optDouble(z.key,100);
        float next=round1(Refs.clamp(now*factor,z.lower(atlasMode,faceCamera()),z.upper(atlasMode,faceCamera())));
        if(next==now)return;
        Refs.put(liveFraming,z.key,next);framingMoved=true;updateFraming();
    }
    /** Déplacement en pixels de la vue, converti dans le même repère que X et Y (pourcentages du cadre). */
    void panBy(float dxView,float dyView){
        if(liveFraming==null||screen==null||frameScale<=0)return;
        float ux=dxView/frameScale,uy=dyView/frameScale,dx,dy;
        if(screen.atlas){
            // Atlas : la position suit la voie du personnage (x/0,70 entre ses bornes) ; 1 px = 0,70 / travel.
            float lane=screen.actorLaneRight()-screen.actorLaneLeft();
            float aw=artwork.box[2]*screen.actorScale,mx=lane*.02f,travel=lane-aw-2*mx;
            dx=travel>1?ux*.70f/travel*100:0;
        }else dx=screen.backdropWidth>0?ux/screen.backdropWidth*100:0;
        dy=screen.backdropHeight>0?uy/screen.backdropHeight*100:0;
        SceneLayout.Control X=SceneLayout.Control.X,Y=SceneLayout.Control.Y;
        float oldX=(float)liveFraming.optDouble(X.key,0),oldY=(float)liveFraming.optDouble(Y.key,0);
        boolean face=faceCamera();
        float nx=round1(Refs.clamp(oldX+dx,X.lower(atlasMode,face),X.upper(atlasMode,face)));
        float ny=round1(Refs.clamp(oldY+dy,Y.lower(atlasMode,face),Y.upper(atlasMode,face)));
        if(nx==oldX&&ny==oldY)return;
        Refs.put(liveFraming,X.key,nx);Refs.put(liveFraming,Y.key,ny);framingMoved=true;updateFraming();
    }
    /** Fin de geste : sauvegarde unique (si le cadrage a changé), puis les réglages affichés suivent. */
    void endFraming(){
        if(!framing)return;
        framing=false;
        JSONObject live=liveFraming;liveFraming=null;
        if(live!=null&&framingMoved){
            a.db.set(SceneLayout.preference(atlasMode,faceCamera()),live);
            if(a.framingPanel!=null)a.framingPanel.refreshValues();
            if(a.scene!=null)a.scene.update();
        }
        updateFraming();
    }
    /** Mode face caméra (réglage enregistré) : personnage seul, sortie 9:16. */
    boolean faceCamera(){return a.db.settings.optBoolean("modeFaceCamera");}
    String outputRatio(){if(faceCamera())return "9:16";String r=a.db.settings.optString("formatVideo","9:16");return r.equals("16:9")||r.equals("1:1")?r:"9:16";}
    /** Conversion d’une coordonnée de la composition vers la vue, en pixels. */
    float viewX(float x){return frameLeft+x*frameScale;}
    float viewY(float y){return frameTop+y*frameScale;}
    /** Rectangle du cadre de sortie en pixels : gauche, haut, largeur, hauteur. */
    float[] outputFrame(){return new float[]{frameLeft,frameTop,screen.width*frameScale,screen.height*frameScale};}
    /** Appelé quand le format change : le cadre et la composition suivent immédiatement. */
    void formatChanged(){if(!outputRatio().equals(screenRatio))updateFraming();}
    SceneLayout screenLayout(){return screen;}
    /** Défilement du texte du terminal (essais de gestes) : position courante et position maximale. */
    float terminalScroll(){return screenText.scroll;}
    float terminalMaxScroll(){return screenText.maxScroll;}
    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        updateFraming();
    }
    void mask(boolean yes){masked=yes;eye.setSelected(yes);eye.setContentDescription(a.t(yes?"scene.oeil.afficher":"scene.oeil.masquer"));
        ((android.widget.ImageView)eye).setImageDrawable(ui.iconDrawable(yes?"eye-off":"eye",20,ui.violet));face.invalidate();}
    void setAtlas(boolean yes){
        if(yes&&faceCamera())return;
        if(yes==atlasMode)return;
        atlasMode=yes;
        if(yes&&projection==null)projection=new AtlasProjection(a.refs);
        if(!yes)projection.update(null,0,atlasReduced);
        updateChrome();screenText.reset();updateFraming();
        face.setContentDescription(a.t(yes?"scene.texte.label":"scene.terminal"));
    }
    private void updateChrome(){
        eye.setVisibility(atlasMode||!terminalShown()?GONE:VISIBLE);
    }
    void present(boolean yes){presenting=yes;face.removeCallbacks(singleClick);clickAt=0;updateChrome();refresh();}
    private void onSingle(){if(presenting)a.launch(false);}
    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();face.removeCallbacks(singleClick);cancelAtlasPlan();releaseHolo();}
    private void cancelAtlasPlan(){
        if(atlasTask!=null)atlasTask.cancel(true);
        atlasTask=null;atlasRequested=null;
    }
    // Hologramme de l’Atlas téléchargeable : WebView posée sur la zone de l’Atlas.
    private HoloView holo;
    private HoloPlan.Window holoShown;
    /** Cadence d’export pendant l’enregistrement (30 ou 60), fixée par ExportUi. */
    int recordingFps=60;
    /** Instants des dessins à l’écran, pour le diagnostic de fluidité. */
    final FrameCadence.Stats drawStats=new FrameCadence.Stats(900);
    // Export seulement : vue de service à la taille de sortie (netteté 1080p), dessinée dans le Picture, jamais affichée.
    private byte[] holoSvg;private float exportScale=1;
    /**
     * Deux pages d’export en alternance : la page de l’hologramme affiché, et la suivante, chargée à l’avance.
     * {@code exportWin[i]} : fenêtre dont la page est chargée dans {@code exportViews[i]} (null : aucune).
     */
    private final HoloView[] exportViews=new HoloView[2];
    private final HoloExportCache[] exportCaches=new HoloExportCache[2];
    private final HoloPlan.Window[] exportWin=new HoloPlan.Window[2];
    private int exportFrameW=-1,exportFrameH=-1;
    private final int[] exportW={-1,-1},exportH={-1,-1};
    /** Temps de la source de l’image d’export en cours (-1 hors export) et audit des tirages d’hologramme par identifiant. */
    private double exportSourceMs=-1;
    private final java.util.Map<String,double[]> holoAudit=new java.util.HashMap<>();
    /** Trace de chaque dessin de l’export : instant (temps de la source) et « oui » ou « vide ». */
    private final java.util.Map<String,StringBuilder> holoAuditLog=new java.util.HashMap<>();
    private static final double HOLO_PRELOAD_MS=2500;
    // Hologramme de l’export : rafraîchi toutes les N images selon son coût (voir HoloExportCache).
    private HoloExportCache holoCache;
    // Régime de la dernière mesure de dessin et depuis quand ; dernière mesure de lecture (pour le diagnostic).
    private String drawRegime="repos";private long regimeSince=-1;
    private FrameCadence.Stats.Summary lastPlayback;private long lastPlaybackAt=-1;private int lastPlaybackTarget;
    // Vrai pendant le rendu de l’export : la WebView de l’écran ne doit pas être repositionnée à ce moment.
    private boolean exporting;
    // Taille et décalages de l’hologramme (réglages persistés) ; zone de la dernière image pour le geste.
    private double holoTaille=-1,holoX,holoY;
    private float holoZw,holoZh;
    private final HoloView.Placement holoPlacement=new HoloView.Placement(){
        @Override public void drag(float dx,float dy){
            if(holoZw<=0||holoZh<=0||frameScale<=0)return;
            holoSet(holoTaille,holoX+dx/(holoZw*frameScale)*100,holoY+dy/(holoZh*frameScale)*100,false);
        }
        @Override public void scale(float factor){holoSet(holoTaille*factor,holoX,holoY,false);}
        @Override public void release(){holoSet(holoTaille,holoX,holoY,true);}
    };
    private void holoLoad(){
        if(holoTaille>=0)return;
        JSONObject s=a.db.settings;
        holoTaille=HoloPlacement.clampSize(s.optDouble("holoTaille",HoloPlacement.SIZE_DEFAULT));
        holoX=HoloPlacement.clampOffset(s.optDouble("holoX",0));
        holoY=HoloPlacement.clampOffset(s.optDouble("holoY",0));
    }
    double holoTaille(){holoLoad();return holoTaille;}
    double holoX(){holoLoad();return holoX;}
    double holoY(){holoLoad();return holoY;}
    /** Applique le placement en direct ; {@code save} le conserve entre les sessions. */
    void holoSet(double taille,double x,double y,boolean save){
        holoLoad();
        holoTaille=HoloPlacement.clampSize(taille);holoX=HoloPlacement.clampOffset(x);holoY=HoloPlacement.clampOffset(y);
        if(save){a.db.set("holoTaille",holoTaille);a.db.set("holoX",holoX);a.db.set("holoY",holoY);}
        invalidate();
    }
    void holoReset(){holoSet(HoloPlacement.SIZE_DEFAULT,0,0,true);}
    private int holoL=-1,holoT=-1,holoW=-1,holoH=-1;
    private void holoUpdate(HoloPlan plan,double ms){
        HoloPlan.Window w=plan!=null?plan.at(ms):null;
        if(w!=holoShown){
            holoShown=w;
            if(holoCache!=null)holoCache.invalidate();
            if(w==null){if(holo!=null)holo.clear();holoSvg=null;return;}
            byte[] svg=plan.catalog.svg(w.id);
            if(svg==null){holoShown=null;holoSvg=null;return;}
            if(holo==null){holo=new HoloView(a,holoPlacement);addView(holo,new FrameLayout.LayoutParams(0,0));}
            holo.show(svg,atlasReduced);
            holoSvg=svg;
        }
        if(plan!=null&&a.exports.capturing())preloadNext(plan,ms);
    }
    /**
     * Export : la page de la fenêtre suivante est chargée à l’avance, jusqu’à HOLO_PRELOAD_MS avant son début (temps de la
     * source), dans la page qui ne sert pas à l’hologramme affiché. Le premier chargement dure environ 0,7 s : sans cette
     * avance, l’hologramme arrivait en retard dans le MP4 par rapport au son.
     */
    private void preloadNext(HoloPlan plan,double ms){
        if(exportFrameW<=0)return;
        for(HoloPlan.Window x:plan.windows()){
            if(x.from<=ms)continue;
            if(x.from-ms>HOLO_PRELOAD_MS)return;
            if(exportSlot(x)<0)loadExport(freeSlot(),x,plan.catalog.svg(x.id));
            return;
        }
    }
    /** Indice de la page qui porte cette fenêtre, ou -1. */
    private int exportSlot(HoloPlan.Window w){
        for(int i=0;i<2;i++)if(exportWin[i]==w&&exportViews[i]!=null)return i;
        return -1;
    }
    /** Page libre : pas celle de l’hologramme affiché. */
    private int freeSlot(){return exportWin[0]!=null&&exportWin[0]==holoShown?1:0;}
    /** Charge {@code svg} dans la page {@code i}. Le cache de cette page est jeté : il contenait l’ancien hologramme. */
    private void loadExport(int i,HoloPlan.Window w,byte[] svg){
        if(svg==null)return;
        if(exportViews[i]==null){
            exportViews[i]=new HoloView(a);
            exportViews[i].sourceClock();
            addView(exportViews[i],new FrameLayout.LayoutParams(0,0));
        }
        exportCaches[i]=null;
        exportWin[i]=w;exportW[i]=-1;exportH[i]=-1;
        // Taille provisoire : la page est redimensionnée au moment du dessin (exportHolo).
        sizeExport(i,exportFrameW,exportFrameH);
        exportViews[i].show(svg,atlasReduced);
    }
    /** Met la page {@code i} à la taille W×H, hors de l’écran : elle n’est jamais affichée, seulement dessinée dans l’image. */
    private void sizeExport(int i,int W,int H){
        HoloView v=exportViews[i];
        if(v==null||W<=0||H<=0)return;
        exportW[i]=W;exportH[i]=H;
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(W,H,Gravity.LEFT|Gravity.TOP);
        lp.leftMargin=-W-16;lp.topMargin=-H-16;v.setLayoutParams(lp);
        v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
        v.layout(-W-16,-H-16,-16,-16);
    }
    /** Couleurs du décor appliquées tout de suite, sans attendre le prochain retour à la scène. */
    void decorChanged(){decor.update(Refs.object(a.db.settings,"decor"));refresh();}
    /** Audit d’export : premier tirage visible (temps de la source), nombre d’images de la fenêtre, images sans hologramme visible. */
    private void holoAuditDraw(String id,double sourceMs,boolean drawn){
        if(sourceMs<0)return;
        double[] v=holoAudit.get(id);
        if(v==null){v=new double[]{-1,0,0,-1};holoAudit.put(id,v);}
        v[1]++;
        holoAuditLog.computeIfAbsent(id,k->new StringBuilder()).append(String.format(java.util.Locale.ROOT," %.0f:%s",sourceMs,drawn?"oui":"vide"));
        if(!drawn){v[2]++;if(v[3]<0)v[3]=sourceMs;}
        else if(v[0]<0)v[0]=sourceMs;
    }
    /** Trace des dessins de l’export pour {@code id} (instant:oui|vide), ou « aucun ». */
    String holoAuditTrace(String id){StringBuilder b=holoAuditLog.get(id);return b==null?"aucun":b.toString().trim();}
    /** Audit de l’hologramme {@code id} : {premier tirage ms, tirages, tirages vides}, ou null si jamais dessiné. */
    double[] holoAudit(String id){double[] v=holoAudit.get(id);return v==null?null:v.clone();}
    void holoAuditReset(){holoAudit.clear();holoAuditLog.clear();}
    private void exportHolo(Canvas c,float[] p){
        if(holoSvg==null||holoShown==null)return;
        int W=Math.round(p[2]*exportScale),H=Math.round(p[3]*exportScale);
        if(W<=0||H<=0)return;
        int i=exportSlot(holoShown);
        if(i<0){i=freeSlot();loadExport(i,holoShown,holoSvg);}
        // Même page, autre taille : mise en page seulement, pas de rechargement.
        if(exportW[i]!=W||exportH[i]!=H)sizeExport(i,W,H);
        if(exportCaches[i]==null||exportCaches[i].width()!=W||exportCaches[i].height()!=H)exportCaches[i]=new HoloExportCache(exportViews[i],W,H);
        // Les animations de la page se placent au temps de la source, à partir du début de la fenêtre.
        if(exportSourceMs>=0)exportViews[i].seekSource(exportSourceMs-holoShown.from);
        holoCache=exportCaches[i];
        boolean drawn=holoCache.draw(c,p[0],p[1],1/exportScale,1000.0/Math.max(1,recordingFps));
        holoAuditDraw(holoShown.id,exportSourceMs,drawn);
        exportedHolo=holoShown.id;exportedDrawn=drawn;
    }
    // Accès du diagnostic : régime de la mesure en cours, son âge, et la dernière mesure de lecture.
    String drawRegime(){return drawRegime;}
    long regimeAgeMs(long now){return regimeSince<0?0:Math.max(0,now-regimeSince);}
    FrameCadence.Stats.Summary lastPlayback(){return lastPlayback;}
    long lastPlaybackAt(){return lastPlaybackAt;}
    int lastPlaybackTarget(){return lastPlaybackTarget;}
    /** Résumé du rafraîchissement de l’hologramme à l’export (vide avant le premier export). */
    String holoExportSummary(){return holoCache==null?"":holoCache.summary();}
    /** Diagnostic : délais de chargement de l’hologramme de l’export et images dessinées pendant le chargement. */
    String holoLoadReport(){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<2;i++)if(exportViews[i]!=null)b.append(i==0?"":" ; ").append("page ").append(i).append(" chargée après (ms) : ").append(exportViews[i].readyReport());
        if(b.length()==0)return "hologramme de l’export non créé";
        return b+" ; images dessinées avant le chargement : "+(holoCache==null?0:holoCache.waitingDraws());
    }
    /** Fréquence de l’écran actif (60 Hz si l’écran ne répond pas). */
    double refreshHz(){Display d=getDisplay();return d==null||d.getRefreshRate()<=0?60:d.getRefreshRate();}
    /** Cible d’affichage effective : le réglage de l’utilisateur, ou la cadence du décideur automatique (60, 45 ou 30). */
    int displayTarget(){
        int setting=FrameCadence.displayTarget(a.db.settings.optInt("fluiditeEcran",FrameCadence.DISPLAY_DEFAULT));
        if(setting!=FrameCadence.AUTO)return setting;
        return a.compatibilityMode()?FrameCadence.LEVELS[0]:screenAutoTarget();
    }
    // Décideur automatique de l’écran : une évaluation par seconde pendant la lecture.
    private FrameCadence.Governor screenGovernor;
    private long screenEvalMs=-1000000;
    String screenReason(){return screenGovernor==null?"":screenGovernor.reason();}
    int screenAutoTarget(){
        if(screenGovernor==null)screenGovernor=new FrameCadence.Governor(60,60);
        return screenGovernor.target();
    }
    /** Décideur d’écran et mesure de lecture : appelé pendant la lecture seulement (jamais au repos). */
    private void evaluateScreen(long now){
        if(a.compatibilityMode()||now-screenEvalMs<1000)return;
        screenEvalMs=now;
        int target=screenAutoTarget();
        // Mesure de lecture : appelée seulement quand la scène joue (voir onDraw), gardée pour le diagnostic.
        FrameCadence.Stats.Summary s=drawStats.summary(now,2000,FrameCadence.intervalMs(target,refreshHz()));
        lastPlayback=s;lastPlaybackAt=now;lastPlaybackTarget=target;
        if(FrameCadence.displayTarget(a.db.settings.optInt("fluiditeEcran",FrameCadence.DISPLAY_DEFAULT))!=FrameCadence.AUTO)return;
        double achieved=s.frames>=4?s.fps:s.frames/2.0;
        screenGovernor.update(now,achieved,a.thermal());
    }
    private void placeHolo(float x,float y,float w,float h){
        if(holo==null)return;
        // x, y, w, h sont en unités de repère (960 × 540) : conversion en pixels écran.
        int L=Math.round(viewX(x)),T=Math.round(viewY(y)),W=Math.max(0,Math.round(w*frameScale)),H=Math.max(0,Math.round(h*frameScale));
        if(L!=holoL||T!=holoT||W!=holoW||H!=holoH){
            holoL=L;holoT=T;holoW=W;holoH=H;
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(W,H,Gravity.LEFT|Gravity.TOP);
            lp.leftMargin=L;lp.topMargin=T;holo.setLayoutParams(lp);
        }
        int visibility=holoShown!=null&&W>0&&H>0?VISIBLE:GONE;
        if(holo.getVisibility()!=visibility)holo.setVisibility(visibility);
    }
    private void releaseHolo(){
        if(holo!=null){holo.clear();holo.setVisibility(GONE);}
        for(int i=0;i<2;i++){if(exportViews[i]!=null)exportViews[i].clear();exportWin[i]=null;exportCaches[i]=null;}
    }
    private void atlasPose(Reading r,double ms){
        if(atlasRequested!=null&&atlasRequested!=r)cancelAtlasPlan();
        if(r!=null&&!r.rendering()&&r.atlas==null&&atlasRequested==null){
            atlasRequested=r;
            // Enabled in the middle of a reading: keep the text visible while the worker compiles its plan.
            atlasTask=a.queue.submit(()->{
                AtlasPlan plan=a.prepareAtlas(r.timeline.text,r.timeline.parts,a.project.holoContext,a.project.holoDecisions);
                a.handler.post(()->{
                    if(a.stage!=this||a.reading!=r)return;
                    if(r.atlas==null){r.atlas=plan;a.avertirHolo(plan);}
                    refresh();
                });
            });
        }
        if(atlasMode)projection.update(r==null?null:r.atlas,ms,atlasReduced);
        holoUpdate(r==null||r.atlas==null||faceCamera()?null:r.atlas.holo,ms);
    }
    AtlasPlan.Card atlasCard(){return atlasMode?projection.card():null;}
    /** Identifiant de l’hologramme affiché à cet instant (aperçu ou lecture), ou null. Lecture seule, pour les tests. */
    String holoId(){return holoShown==null?null:holoShown.id;}
    /** Horloge de lecture utilisée pour le dernier dessin, en ms (-1 avant le premier dessin). Diagnostic seulement. */
    double poseMs(){return poseMs;}
    /** Hologramme effectivement dessiné dans la dernière image exportée, ou null. Diagnostic seulement. */
    String exportedHolo(){return exportedHolo;}
    /** Diagnostic : vrai si l’hologramme de la dernière image exportée a été dessiné (et non « vide »). */
    boolean exportedDrawn(){return exportedDrawn;}
    /** Vrai tant que le plan d’hologrammes de la lecture courante se prépare. */
    boolean atlasPreparing(){return atlasTask!=null&&!atlasTask.isDone();}
    private boolean forceTerminal,terminalWasShown;
    /** Nombre d’appels de {@link #updatePose} depuis le lancement. Diagnostic et contrôle de l’export seulement. */
    private int poses;
    int poseCount(){return poses;}
    /** Le terminal n’apparaît qu’à la lecture et à l’export ; le mode Atlas le garde affiché. */
    private boolean terminalShown(){
        if(faceCamera())return false;
        return forceTerminal||atlasMode||(a.reading!=null&&!a.reading.ended&&!a.stopped)||a.exports.capturing();
    }
    /** Met l’œil et le cadrage à jour quand le terminal apparaît ou disparaît ; la scène reste dessinée. */
    private void syncTerminal(){
        boolean shown=terminalShown();
        if(shown==terminalWasShown)return;
        terminalWasShown=shown;
        eye.setVisibility(atlasMode||!shown?GONE:VISIBLE);
        updateFraming();
    }
    void updatePose(double now){updatePose(now,-1);}
    /** Pose à l’horloge de lecture de l’écran (sourceMs négatif), ou à une position donnée de la source (export). */
    void updatePose(double now,double sourceMs){
        poses++;
        syncTerminal();
        Reading r=a.reading;
        if(r!=lastReading){lastReading=r;screenText.reset();}
        if(r!=null&&!a.preparing){
            double ms=sourceMs>=0?sourceMs:r.time(),cursor=r.chars(ms);r.terminal.shown=(int)cursor;poseMs=ms;
            atlasPose(a.stopped||r.ended?null:r,ms);
            if(aicha!=null){
                boolean idle=a.stopped&&!r.ended;
                aicha.update(idle?null:r.aicha,ms,idle?0:r.aichaMouthLevel(ms,cursor),now,r.ended,a.forced);
                return;
            }
            Script.Segment seg=r.timeline.at(ms);
            long end=seg==null?0:seg.speechEnd<0?seg.to:seg.speechEnd;
            boolean voicing=r.playing&&!r.buffering()&&seg!=null&&seg.type==Script.SPOKEN&&ms<end;
            sprite.choreography=a.stopped&&!r.ended?null:r.choreography;
            sprite.direct(a.stopped?null:r.performance,ms,a.forced);
            sprite.viseme=voicing?r.viseme(ms,ms,cursor):0;sprite.shape=voicing?r.shape():48;
            sprite.letter=voicing?Reading.letterAt(r.text,cursor):"";sprite.quietMouth=!voicing;
            sprite.talk=voicing?(sprite.viseme>0?1:.15)*RigPose.ease((ms-seg.from)/65)*RigPose.ease((end-ms)/85):0;
        }else{
            atlasPose(null,0);
            if(aicha!=null){aicha.update(null,0,0,now,false,a.forced);return;}
            sprite.choreography=null;sprite.direct(null,-1,a.forced);sprite.quietMouth=false;sprite.viseme=0;sprite.shape=48;sprite.letter="";sprite.talk=0;
        }
        sprite.tick(now);
    }
    private final class Face extends View {
        private final Runnable redraw=this::invalidate;
        // Lecture et enregistrement : boucle calée sur les battements, qui se reprogramme seule (ne dépend pas de onDraw).
        private final FrameCadence.Pacer pacer=new FrameCadence.Pacer(FrameCadence.intervalMs(60,60));
        private boolean pacedOn;
        private final Runnable paced=new Runnable(){@Override public void run(){
            if(!pacedOn)return;
            if(getWindowVisibility()!=VISIBLE||!a.isForeground){pacedOn=false;return;}
            if(pacer.due(SystemClock.uptimeMillis()))invalidate();
            postOnAnimation(this);
        }};
        private float startY,origin;private boolean dragged,terminalTouch;
        private final ScaleGestureDetector scaler;
        Face(){super(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);setContentDescription(a.t("scene.terminal"));
            scaler=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
                @Override public boolean onScale(ScaleGestureDetector d){if(!framing)return false;dragged=true;zoomBy(d.getScaleFactor());return true;}
            });}
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);
            AtlasPlan.Card card=atlasCard();
            if(card!=null){info.setClassName("android.widget.ImageView");info.setContentDescription(card.name+". "+card.description);return;}
            Reading r=a.reading;if(r!=null&&(atlasMode||!masked))info.setText(r.text.substring(Math.max(0,r.terminal.shown-700),r.terminal.shown));}
        @Override protected void onWindowVisibilityChanged(int visibility){
            super.onWindowVisibilityChanged(visibility);
            if(visibility==VISIBLE)invalidate();else{removeCallbacks(redraw);pacedOn=false;}
        }
        @Override protected void onDetachedFromWindow(){removeCallbacks(redraw);pacedOn=false;super.onDetachedFromWindow();}
        @Override protected void onDraw(Canvas c){
            removeCallbacks(redraw);
            long start=SystemClock.uptimeMillis(),now=start-initial;Stage.this.updatePose(now);
            if(!outputRatio().equals(screenRatio))updateFraming();
            c.drawColor(ui.bg);  // Hors du cadre de sortie, rien de l’ancien format ne doit rester.
            c.save();c.translate(frameLeft,frameTop);c.scale(frameScale,frameScale);
            drawScreen(c,screen,now);
            c.restore();
            if(recording){c.save();c.scale(ui.density,ui.density);round(c,50,10,111,36,99,0xcc0d0d12);paint.setColor(ui.danger);c.drawCircle(65,23,5,paint);
                style(ui.font(700),12.8f,0xffff8a8a);c.drawText("REC",76,baseline(paint,23),paint);c.restore();}
            a.firstSceneFrame();
            if(getWindowVisibility()!=VISIBLE||!a.isForeground)return;
            a.recordFrame(now);
            Reading r=a.reading;boolean playing=r!=null&&r.playing;
            // Cadence mesurée seulement pendant la lecture ou l’enregistrement, jamais au repos.
            if(playing||recording)drawStats.mark(start);
            boolean animated=aicha!=null?!aicha.reduced:!sprite.reduced;
            boolean idle=animated&&!a.preparing&&(r==null||aicha!=null&&(a.stopped||r.ended));
            boolean settling=sprite!=null&&sprite.gliding(now);
            // Trois régimes : export (cadence d’export), lecture (cadence d’affichage), repos.
            // La pose vient toujours de l’horloge, jamais d’un compteur d’images.
            if(playing&&!recording)evaluateScreen(start);
            String regime=FrameCadence.regime(recording,playing);
            if(regimeSince<0||!regime.equals(drawRegime)){drawRegime=regime;regimeSince=start;}
            long delay=recording?FrameCadence.delayFor(FrameCadence.intervalMs(recordingFps,refreshHz()))
                :playing?FrameCadence.delayFor(FrameCadence.intervalMs(displayTarget(),refreshHz()))
                :idle||settling?FrameCadence.IDLE_MS:0;
            if(delay>0&&a.dimmedScene&&!recording)delay=Math.max(delay,FrameCadence.DIMMED_MS);
            if(delay==0&&r!=null&&(atlasMode?!atlasReduced&&atlasCard()==null:!masked&&!reduced))delay=500-now%500;
            if(delay>0&&(recording||playing)&&!a.compatibilityMode()&&!(a.dimmedScene&&!recording)){
                pacer.setIntervalMs(recording?FrameCadence.intervalMs(recordingFps,refreshHz()):FrameCadence.intervalMs(displayTarget(),refreshHz()));
                if(!pacedOn){pacedOn=true;postOnAnimation(paced);}
            }else{
                pacedOn=false;
                if(delay>0)postOnAnimationDelayed(redraw,Math.max(0,start+delay-SystemClock.uptimeMillis()));
            }
        }
        @Override public boolean performClick(){super.performClick();if(presenting){long now=SystemClock.uptimeMillis();boolean twice=clickAt>0&&now-clickAt<280;removeCallbacks(singleClick);
            if(twice){clickAt=0;a.presentation(false);}else{clickAt=now;postDelayed(singleClick,280);}}return true;}
        @Override public boolean onTouchEvent(MotionEvent e){
            scaler.onTouchEvent(e);
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN: startY=e.getY();origin=screenText.scroll;dragged=false;
                    terminalTouch=(atlasMode?atlasCard()==null:!masked)&&screenText.maxScroll>0&&screen.terminalBodyAt((e.getX()-frameLeft)/frameScale,(startY-frameTop)/frameScale);
                    // Contrat des gestes : le texte du terminal défile sous le doigt.
                    if(terminalTouch){getParent().requestDisallowInterceptTouchEvent(true);return true;}
                    if(!canFrame())return presenting;
                    // Un doigt sur le personnage le déplace ; la page ne défile pas pendant ce geste.
                    if(actorAt(e)){getParent().requestDisallowInterceptTouchEvent(true);beginFraming(e);return true;}
                    // Ailleurs, hors du terminal : pas de cadrage. Le doigt reste ici pour un pincement à deux doigts ;
                    // un glissement vertical est pris par la page (le parent intercepte le geste).
                    return true;
                case MotionEvent.ACTION_POINTER_DOWN: // Deuxième doigt : pincement de la scène, même depuis le terminal.
                    if(!canFrame())return true;
                    terminalTouch=false;getParent().requestDisallowInterceptTouchEvent(true);
                    if(!framing)beginFraming(e);else{lastCx=centroidX(e,-1);lastCy=centroidY(e,-1);}
                    return true;
                case MotionEvent.ACTION_POINTER_UP:
                    if(framing){int lifted=e.getActionIndex();lastCx=centroidX(e,lifted);lastCy=centroidY(e,lifted);}
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if(framing){
                        float cx=centroidX(e,-1),cy=centroidY(e,-1);
                        if(Math.abs(cx-startCx)+Math.abs(cy-startCy)>ui.f(5))dragged=true;
                        panBy(cx-lastCx,cy-lastCy);lastCx=cx;lastCy=cy;return true;
                    }
                    if(Math.abs(e.getY()-startY)>ui.f(5))dragged=true;
                    if(terminalTouch){screenText.scroll=Refs.clamp(origin+(startY-e.getY())/frameScale,0,screenText.maxScroll);invalidate();}return true;
                case MotionEvent.ACTION_UP: endFraming(); if(!dragged&&presenting)performClick();return true;
                case MotionEvent.ACTION_CANCEL: endFraming();return true;
                default:return super.onTouchEvent(e);
            }
        }
    }
    void refresh(){face.invalidate();}
    void drawScreen(Canvas c,SceneLayout frame,double now){
        if(frame.width<=0||frame.height<=0)return;
        c.save();clip.rewind();clip.addRoundRect(0,0,frame.width,frame.height,radius,radius,Path.Direction.CW);
        c.clipPath(clip);
        // Mode face caméra : fond uni, sans décor (horizon, lignes néon) ; même chemin pour l’aperçu et l’export.
        boolean uni=a.db.settings.optBoolean("fondUni")||frame.faceCamera;
        c.drawColor(frame.atlas&&!uni?AtlasProjection.BACKGROUND:color(project.background));
        if(!uni){
            if(frame.atlas)projection.background(c,frame.width,frame.height);
            else if(frame.backdropWidth>0&&frame.backdropHeight>0){
                c.save();c.clipRect(0,0,frame.backdropWidth,frame.backdropHeight);
                if(aicha!=null)aicha.paintBackdrop(c,frame.backdropWidth,frame.backdropHeight,frame.actorX,frame.actorY,frame.actorScale);
                else decor.screen(c,frame.backdropWidth,frame.backdropHeight,frame.closePortrait);
                c.restore();
            }
        }
        int light=Math.max(70,Math.min(130,a.db.settings.optInt("lumiereScene",100)))-100;
        if(light!=0)rect(c,0,0,frame.backdropWidth,frame.backdropHeight,
            (Math.round(Math.abs(light)*2.55f)<<24)|(light>0?0xffffff:0));
        // Scène classique : un hologramme activé occupe la zone du terminal, qui n’est pas dessiné dessous.
        boolean holoClassique=!frame.atlas&&holoShown!=null&&terminalShown();
        if(!frame.atlas&&terminalShown()&&!holoClassique)drawWindow(c,frame.termX,frame.termY,frame.termWidth,frame.termHeight,now);
        if(frame.actorScale>0){
            c.save();
            if(frame.atlas)c.clipRect(frame.actorLaneLeft(),0,frame.actorLaneRight(),frame.actorLaneBottom());
            artwork.draw(c,frame.actorX,frame.actorY,frame.actorScale);
            c.restore();
        }
        if(frame.atlas)drawAtlasWindow(c,frame,now);
        else if(holoClassique){
            placeHoloIn(c,frame.termX,frame.termY,frame.termX+frame.termWidth,frame.termY+frame.termHeight);
            c.restore();return;
        }
        c.restore();
    }
    /** Hologramme dans la zone (l, t, r, b) : à l’écran, ou dessiné dans l’image de l’export. */
    private void placeHoloIn(Canvas c,float l,float t,float r,float b){
        float[] p=HoloPlacement.rect(l+2,t+2,r-2,b-2,holoTaille(),holoX(),holoY());
        if(!exporting){holoZw=r-l-4;holoZh=b-t-4;placeHolo(p[0],p[1],p[2],p[3]);}
        else exportHolo(c,p);
    }
    private void drawAtlasWindow(Canvas c,SceneLayout frame,double now){
        float l=frame.bodyLeft(),t=frame.bodyTop(),r=frame.bodyRight(),b=frame.bodyBottom();
        c.save();c.clipRect(l,t,r,b);
        if(frame.actorOnRight){rect(c,r-1,t,r,b,AtlasProjection.RULE);r-=1;}
        else{rect(c,l,t,l+1,b,AtlasProjection.RULE);l+=1;}
        // Zone libre : à l’intérieur de la règle, avec 2 px de retrait ; l’hologramme n’y touche jamais.
        placeHoloIn(c,l,t,r,b);
        // Un hologramme occupe la zone entière : le texte n’est pas dessiné dessous.
        if(holoShown!=null){c.restore();return;}
        // Exactly one content rectangle: no texture or overlay remains on top of the text.
        if(!projection.draw(c,l,t,r-l,b-t)&&a.reading!=null){
            float pad=clamp((r-l)*.035f,10,22);
            screenText.draw(c,a.reading.terminal,l+pad,t,r-pad,b,clamp((r-l)*.075f,11,project.fontSize),now);
        }
        c.restore();
    }
    private void drawWindow(Canvas c,float x,float y,float w,float h,double now){
        float l=x+1,t=y+1,r=x+w-1,b=y+h-1,bodyTop=y+SceneLayout.TERMINAL_HEADER;
        boolean compact=w<180;
        float titleX=l+(compact?50:74);
        round(c,x,y,x+w,y+h,radius,termBorder);
        clip.rewind();clip.addRoundRect(l,t,r,b,radius-1,radius-1,Path.Direction.CW);c.save();c.clipPath(clip);
        rect(c,l,t,r,b,termBg);rect(c,l,t,r,bodyTop-1,termBar);rect(c,l,bodyTop-1,r,bodyTop,termBorder);
        dots(c,l+(compact?12:19.5f),t+26.5f,compact?12:18,compact?4:5.5f);
        if(w!=titleWindowWidth){
            titleWindowWidth=w;titlePaint.setTextSize(clamp((w-2)*.034f,10.56f,12.8f));
            titleLabel=TextUtils.ellipsize(title,titlePaint,Math.max(0,r-titleX-57),TextUtils.TruncateAt.END);
        }
        c.drawText(titleLabel,0,titleLabel.length(),titleX,baseline(titlePaint,t+26.5f),titlePaint);
        Reading aReading=a.reading;
        if(aReading!=null&&!masked)screenText.draw(c,aReading.terminal,l+14,bodyTop,r-14,b,clamp((w-2)*.052f,11,project.fontSize),now);
        c.restore();
    }
    void recordVideoFrame(Picture picture,int w,int h,double now){recordVideoFrame(picture,w,h,now,-1);}
    /**
     * Image d’export. Avec {@code sourceMs} positif, la pose est calculée à la position de la source de cette image
     * (la même que le son), puis l’horloge de l’écran est rétablie : le dessin à l’écran ne change pas.
     */
    void recordVideoFrame(Picture picture,int w,int h,double now,double sourceMs){
        long t0=System.nanoTime();exportedHolo=null;exportFrameW=w;exportFrameH=h;exportSourceMs=sourceMs;exportedDrawn=false;
        boolean dated=sourceMs>=0;
        if(dated)updatePose(now,sourceMs);
        try{
            Canvas commands=picture.beginRecording(w,h);
            try{drawVideoFrame(commands,w,h,now);}finally{picture.endRecording();}
        }finally{if(dated)restoreAfterExport(now);}
        // La part de la scène (sans l’hologramme) sert au choix de N : voir HoloExportCache.frameDone.
        if(holoCache!=null)holoCache.frameDone((System.nanoTime()-t0)/1e6);
    }
    /**
     * Après une image exportée à la position de la source. Pour Aïcha, le rig est recalculé au prochain dessin de
     * l’écran (updatePose, cache par arguments) : pas de seconde pose ici. L’Atlas et l’hologramme, lus entre deux
     * dessins, reviennent tout de suite à l’horloge de l’écran. Les robots gardent la restauration complète.
     */
    private void restoreAfterExport(double now){
        if(aicha==null){updatePose(now);return;}
        Reading r=a.reading;
        if(r!=null&&!a.preparing){double ms=r.time();atlasPose(a.stopped||r.ended?null:r,ms);}
        else atlasPose(null,0);
    }
    void drawVideoFrame(Canvas c,int w,int h,double now){
        exporting=true;
        try{drawComposition(c,w,h,now);}finally{exporting=false;}
    }
    private void drawComposition(Canvas c,int w,int h,double now){
        // Each output size has its own composition. The frame has exactly the output ratio,
        // so one uniform scale fills it without bands.
        c.drawColor(atlasMode&&!a.db.settings.optBoolean("fondUni")?AtlasProjection.BACKGROUND:color(project.background));
        SceneLayout frame=SceneLayout.forComposition(SceneLayout.Composition.ofSize(w,h),
            a.db.settings.optJSONObject(SceneLayout.preference(atlasMode,faceCamera())),artwork.box,aicha!=null,atlasMode,closePortrait,faceCamera());
        if(frame.width<=0||frame.height<=0)return;
        float scale=Math.min(w/frame.width,h/frame.height);
        exportScale=scale;
        c.save();c.translate((w-frame.width*scale)/2,(h-frame.height*scale)/2);c.scale(scale,scale);
        drawScreen(c,frame,now);c.restore();
    }
    void drawPng(Canvas c,int w,int h){forceTerminal=true;try{drawVideoFrame(c,w,h,SystemClock.uptimeMillis()-initial);}finally{forceTerminal=false;}}
    private int ink(String cat,Script.Terminal data){
        if(cat==null)return atlasMode?AtlasProjection.TEXT:termFg;
        switch(cat){
            case "__com":return termComment;case "__prompt":return termPrompt;case "__cmd":return termCommand;
            default:return cat.startsWith("__")?color(term,cat.substring(2)):data.keywords.colors.getOrDefault(cat,termFg);
        }
    }
    private void style(Typeface font,float size,int ink){paint.setTypeface(font);paint.setTextSize(size);paint.setColor(ink);paint.setStyle(Paint.Style.FILL);}
    private void rect(Canvas c,float l,float t,float r,float b,int ink){paint.setColor(ink);c.drawRect(l,t,r,b,paint);}
    private void round(Canvas c,float l,float t,float r,float b,float radius,int ink){paint.setColor(ink);c.drawRoundRect(l,t,r,b,radius,radius,paint);}
    private void dots(Canvas c,float x,float y,float spacing,float radius){int i=0;for(int color:new int[]{0xffff5f57,0xfffebc2e,0xff28c840}){paint.setColor(color);c.drawCircle(x+spacing*i++,y,radius,paint);}}
    private static float baseline(Paint p,float center){return center-(p.ascent()+p.descent())/2;}
    private final class ScreenText {
        final TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        final ArrayList<StaticLayout> rows=new ArrayList<>(40);int shown=-1,cacheWidth=-1;float cacheSize,scroll,maxScroll,total;
        // Only the active line changes as characters appear. Bound the completed
        // layouts so advancing through a long project doesn't retain every line.
        private final LruCache<Integer,StaticLayout> completed=new LruCache<>(48);
        boolean cursor;
        void reset(){shown=-1;completed.evictAll();rows.clear();scroll=maxScroll=total=0;}
        private StaticLayout layout(Script.Terminal data,Script.Line line,int count,int width,float size,boolean active){
            SpannableStringBuilder s=new SpannableStringBuilder(line.text,0,count);
            for(Script.Token tok:line.tokens){
                if(tok.start>=count)break;
                int b=Math.min(tok.end,count);if(b<=tok.start)continue;
                s.setSpan(new ForegroundColorSpan(ink(tok.cat,data)),tok.start,b,Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                if(tok.cat.equals("__prompt")||!tok.cat.startsWith("__"))s.setSpan(new TypefaceSpan(terminalBold),tok.start,b,Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if(active){int end=s.length();s.append('\ufffc');s.setSpan(new ReplacementSpan(){
                @Override public int getSize(Paint p,CharSequence t,int a,int b,Paint.FontMetricsInt fm){return Math.round(size*.6f+1);}
                @Override public void draw(Canvas c,CharSequence t,int a,int b,float x,int top,int y,int bot,Paint paint){if(cursor)c.drawRect(x+1,y-size*.99f,x+1+size*.6f,y+size*.11f,paint);}
            },end,end+1,Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);}
            return StaticLayout.Builder.obtain(s,0,s.length(),p,width).setIncludePad(false).setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE).setLineSpacing(size*1.55f-(p.descent()-p.ascent()),1).build();
        }
        void draw(Canvas c,Script.Terminal data,float x,float top,float right,float bottom,float size,double now){
            int width=(int)(right-x);if(width<=0)return;
            p.setTypeface(termFont);p.setTextSize(size);p.setColor(atlasMode?AtlasProjection.TEXT:termFg);float lh=size*1.55f;
            boolean geometryChanged=width!=cacheWidth||cacheSize!=size;
            boolean reflow=data.shown!=shown||geometryChanged;
            if(reflow){
                if(geometryChanged)completed.evictAll();shown=data.shown;cacheWidth=width;cacheSize=size;
                rows.clear();total=0;int last=data.lineAt(shown);
                for(int i=Math.max(0,last-39);i<=last;i++){
                    Script.Line line=data.lines.get(i);StaticLayout l;
                    if(i==last){int count=Math.max(0,Math.min(line.text.length(),shown-line.start));l=layout(data,line,count,width,size,true);}
                    else {l=completed.get(i);if(l==null){l=layout(data,line,line.text.length(),width,size,false);completed.put(i,l);}}
                    rows.add(l);total+=l.getLineCount()*lh;
                }
            }
            float limit=Math.max(0,total+24-(bottom-top));
            if(reflow||limit!=maxScroll){maxScroll=limit;scroll=limit;}
            cursor=(atlasMode?atlasReduced:reduced)||((long)(now/500))%2==0;float yy=top+12-scroll;
            c.save();c.clipRect(x-14,top,right+14,bottom);
            for(StaticLayout l:rows){float h=l.getLineCount()*lh;if(yy+h>top&&yy<bottom){c.save();c.translate(x,yy+(lh-(p.descent()-p.ascent()))*.5f);l.draw(c);c.restore();}yy+=h;}
            if(maxScroll>0){float h=bottom-top,thumb=h*h/(total+24),offset=(h-thumb)*(scroll/maxScroll);round(c,right+10,top+offset,right+13,top+offset+thumb,1.5f,0x66757580);}
            c.restore();
        }
    }
}
