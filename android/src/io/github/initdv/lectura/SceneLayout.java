package io.github.initdv.lectura;

import org.json.JSONException;
import org.json.JSONObject;

/** Shared scale and Atlas framing in dp; Classic keeps the native right-hand terminal. */
final class SceneLayout {
    static final float SIDE_PADDING=12, TERMINAL_HEADER=48;
    static final String PREFERENCE="cadrageScene", ATLAS_PREFERENCE="cadrageAtlas", ACTOR_SIDE="cotePersonnage";
    static String preference(boolean atlas){return atlas?ATLAS_PREFERENCE:PREFERENCE;}
    /** Mode face caméra : réglages propres, séparés du cadrage Classic et Atlas. */
    static final String FACE_PREFERENCE="cadrageFace";
    /** Mode face caméra, cadrage par défaut « buste » : tête jusqu’au bas du sweat (taille 1400 %, hauteur -15 % du cadre). */
    static final float FACE_SIZE=1400,FACE_Y=-15;
    /** Cadrage « visage » : tête et haut des épaules, plus serré (2600 %, -30 %). */
    static final float FACE_VISAGE_SIZE=2600,FACE_VISAGE_Y=-30;
    /** Zoom minimum en mode face caméra : à 50 %, le personnage entier reste lisible dans le cadre 9:16. */
    static final int FACE_ZOOM_MIN=50;
    /** Réglages prédéfinis en mode face caméra (buste ou visage) ; « réinitialiser » enregistre un réglage vide, donc le buste. */
    static JSONObject faceFraming(boolean visage){
        JSONObject o=new JSONObject();
        try{o.put(Control.SIZE.key,visage?FACE_VISAGE_SIZE:FACE_SIZE);o.put(Control.Y.key,visage?FACE_VISAGE_Y:FACE_Y);}
        catch(JSONException e){throw new IllegalStateException(e);}
        return o;
    }
    static String preference(boolean atlas,boolean face){return face?FACE_PREFERENCE:preference(atlas);}
    enum Control {
        // min/max : bornes Atlas. wideMin/wideMax : bornes Classic, sans limite d’écran (le personnage et le texte peuvent sortir du cadre).
        WIDTH("largeur",30,78,62,66,5,300), HEIGHT("hauteur",28,100,100,100,5,300),
        SIZE("echelle",1,5000,400,240,1,5000), ZOOM("zoom",65,100,100,100,5,1000),
        X("horizontal",-35,35,0,0,-100,100), Y("vertical",-35,35,0,0,-100,100),
        TEXT_X("texteHorizontal",-35,35,0,0,-100,100), TEXT_Y("texteVertical",-35,35,0,0,-100,100);
        final String key;final int min,max,classic,atlas,wideMin,wideMax;
        Control(String key,int min,int max,int classic,int atlas,int wideMin,int wideMax){
            this.key=key;this.min=min;this.max=max;this.classic=classic;this.atlas=atlas;this.wideMin=wideMin;this.wideMax=wideMax;
        }
        /** Position de la zone de texte : réglage Classic seulement. */
        boolean classicOnly(){return this==TEXT_X||this==TEXT_Y;}
        int min(boolean projection){return projection?min:wideMin;}
        int max(boolean projection){return projection?max:wideMax;}
        String label(boolean projection){
            if(this==TEXT_X)return "scene.reglages.texteHorizontal";
            if(this==TEXT_Y)return "scene.reglages.texteVertical";
            if(this==ZOOM)return "scene.zoom";
            if(this==SIZE)return "atlas.cadrage.taille";
            return (!projection&&(this==WIDTH||this==HEIGHT)?"scene.cadrage.":"atlas.cadrage.")+key;
        }
        /** Bornes effectives : en face caméra, bornes larges (zoom mini 50 %) ; sinon celles du mode (Atlas ou classique). */
        int lower(boolean projection,boolean face){
            if(!face)return min(projection);
            return this==ZOOM?FACE_ZOOM_MIN:wideMin;
        }
        int upper(boolean projection,boolean face){return face?wideMax:max(projection);}
        /** Mode face caméra : taille, hauteur et zoom propres (buste par défaut) ; un réglage enregistré l’emporte, dans ses bornes. */
        float faceValue(JSONObject preferences){
            float fallback=this==SIZE?FACE_SIZE:this==Y?FACE_Y:this==ZOOM?100:classic;
            double stored=preferences==null?fallback:preferences.optDouble(key,fallback);
            if(Double.isNaN(stored))stored=fallback;
            return (float)Math.max(lower(false,true),Math.min(upper(false,true),stored));
        }
        /** Valeur exacte en pourcentage, au dixième près ; une saisie incorrecte revient à la valeur par défaut. */
        float fvalue(JSONObject preferences,boolean portrait,boolean projection){
            int fallback=projection?atlas:portrait&&this==WIDTH?48:portrait&&this==HEIGHT?78:classic;
            if(preferences==null)return fallback;
            if(this==SIZE&&preferences.has("taille"))fallback=(int)Math.round(preferences.optDouble("taille",100)*2.4);
            double stored=preferences.optDouble(key,fallback);
            if(Double.isNaN(stored))stored=fallback;
            return (float)Math.max(min(projection),Math.min(max(projection),stored));
        }
        int value(JSONObject preferences,boolean portrait,boolean projection){
            return Math.round(fvalue(preferences,portrait,projection));
        }
    }
    /** Une composition par format de sortie, dans un repère virtuel au rapport exact du cadre. */
    enum Composition {
        LANDSCAPE(960,540), SQUARE(720,720), VERTICAL(540,960);
        final float width,height;
        Composition(float width,float height){this.width=width;this.height=height;}
        static Composition of(String ratio){return "9:16".equals(ratio)?VERTICAL:"1:1".equals(ratio)?SQUARE:LANDSCAPE;}
        static Composition ofSize(int w,int h){return w>h?LANDSCAPE:w==h?SQUARE:VERTICAL;}
    }
    final Composition composition;
    final boolean closePortrait,atlas,actorOnRight,faceCamera;
    final float width,height,termX,termY,termWidth,termHeight;
    final float backdropWidth,backdropHeight;
    final float actorX,actorY,actorScale;

    static boolean closePortrait(float viewportWidth,float windowHeight,boolean portrait){
        return portrait&&(viewportWidth<=480||(viewportWidth<=720&&viewportWidth*5<=windowHeight*3));
    }
    static float height(float viewportWidth,float viewportHeight,boolean presenting,boolean closePortrait){
        return presenting?Math.max(80,viewportHeight-20):Math.max(245,Math.min(.55f*viewportHeight,720));
    }
    /** Même mise en page pour l’aperçu et pour l’export : seul le facteur d’échelle change. */
    static SceneLayout forComposition(Composition composition,JSONObject options,float[] box,boolean centered,boolean atlas){
        return forComposition(composition,options,box,centered,atlas,false);
    }
    /** closePortrait : téléphone allongé en portrait (réglages de repli portrait) ; il ne change pas la composition. */
    static SceneLayout forComposition(Composition composition,JSONObject options,float[] box,boolean centered,boolean atlas,boolean closePortrait){
        return forComposition(composition,options,box,centered,atlas,closePortrait,false);
    }
    /** faceCamera : personnage seul, sans terminal ni hologramme (format vertical uniquement). */
    static SceneLayout forComposition(Composition composition,JSONObject options,float[] box,boolean centered,boolean atlas,boolean closePortrait,boolean faceCamera){
        return new SceneLayout(composition.width,composition.height,closePortrait,options,box,centered,atlas,composition,faceCamera);
    }
    /** Réglage de cadrage en pourcentage ; sans réglage de l’utilisateur, la valeur propre au format. */
    private static float share(Control control,JSONObject options,boolean atlas,int fallbackPercent){
        return (options!=null&&options.has(control.key)?control.fvalue(options,false,atlas):fallbackPercent)/100f;
    }
    private SceneLayout(float width,float height,boolean closePortrait,JSONObject options,float[] box,boolean centered,boolean atlas,Composition composition,boolean faceCamera){
        this.width=width;this.height=height;this.closePortrait=closePortrait;this.atlas=atlas;this.composition=composition;this.faceCamera=faceCamera;
        float x=Control.X.fvalue(options,closePortrait,atlas)/100f;
        float y=(faceCamera?Control.Y.faceValue(options):Control.Y.fvalue(options,closePortrait,atlas))/100f;
        // Zone de texte : décalage en pourcentage de la composition (Classic seulement ; Atlas garde sa mise en page).
        float tx=atlas?0:Control.TEXT_X.fvalue(options,false,false)/100f,ty=atlas?0:Control.TEXT_Y.fvalue(options,false,false)/100f;
        actorOnRight=atlas&&options!=null&&options.optString(ACTOR_SIDE).equals("droite");
        switch(composition){
            case VERTICAL: { // Personnage et hologramme en haut ; texte dans la zone sûre basse, au-dessus des 20 % réservés.
                if(faceCamera){ // Face caméra : le personnage occupe tout le cadre ; aucune zone de terminal.
                    backdropWidth=width;backdropHeight=height;termWidth=0;termHeight=0;termX=0;termY=0;
                    break;
                }
                // Carte Atlas : presque toute la largeur de la zone basse (sous-titres au-dessus de la zone TikTok).
                float tw=share(Control.WIDTH,options,atlas,atlas?96:88),th=share(Control.HEIGHT,options,atlas,100);
                // Atlas : la planche a besoin de plus de hauteur (30 %) pour rester lisible ; personnage à 50 %.
                backdropWidth=width;backdropHeight=height*(atlas?.50f:.60f);
                termWidth=width*tw;termHeight=height*(atlas?.30f:.20f)*th;termX=(width-termWidth)/2+tx*width;termY=height*.80f-termHeight+ty*height;
                break;
            }
            case SQUARE: { // Personnage à gauche, texte à droite ; le côté Atlas les permute.
                float tw=share(Control.WIDTH,options,atlas,46),th=share(Control.HEIGHT,options,atlas,88);
                termWidth=width*tw;termHeight=height*th;float baseX=actorOnRight?0:width-termWidth;
                termX=baseX+tx*width;termY=(height-termHeight)/2+ty*height;
                backdropWidth=actorOnRight?width-termWidth:baseX;backdropHeight=height;
                break;
            }
            default: { // Paysage : répartition de l’écran paysage, réglages de cadrage conservés.
                float tw=Control.WIDTH.fvalue(options,false,atlas)/100f,th=Control.HEIGHT.fvalue(options,false,atlas)/100f;
                termWidth=width*tw;termHeight=height*th;termX=(actorOnRight?0:width-termWidth)+tx*width;termY=ty*height;
                backdropWidth=atlas?width:width*.38f;backdropHeight=height;
            }
        }
        float w=backdropWidth,h=backdropHeight,my=h*.045f;
        float fit=atlas?actorLaneRight()-actorLaneLeft():w;
        float maximum=Math.min(fit*.92f/box[2],(h-2*my)/box[3]);
        float size=faceCamera?Control.SIZE.faceValue(options):Control.SIZE.fvalue(options,closePortrait,atlas);
        float zoom=faceCamera?Control.ZOOM.faceValue(options):Control.ZOOM.fvalue(options,closePortrait,atlas);
        actorScale=maximum*(size/400f)*(zoom/100f);
        float aw=box[2]*actorScale,ah=box[3]*actorScale;
        if(atlas){
            // Fit the entire rig (hand travel included) in its lane.
            // Horizontal position uses the available travel, so both ends still work at 400%.
            float left=actorLaneLeft(),laneWidth=actorLaneRight()-left;
            float mx=laneWidth*.02f,travel=Math.max(0,laneWidth-aw-2*mx);
            // En 9:16 la bande du personnage est pleine largeur : le côté déplace le personnage vers sa moitié.
            float home=composition==Composition.VERTICAL?(actorOnRight?.65f:.35f):.5f;
            actorX=left+mx+travel*Refs.clamp(home+x/.70f,0,1);
        }else{
            // Sans bornage : le personnage peut sortir complètement du cadre (réglage manuel).
            actorX=w*(.50f+x)-aw/2;
        }
        // Personnage centré verticalement dans sa zone (taille pleine hauteur par défaut) ; Atlas reste borné à sa zone.
        // Face caméra : le haut du personnage est calé en haut du cadre (buste) ; le réglage vertical le décale.
        float centerY=faceCamera?my+h*y:(h-ah)/2+h*y;
        actorY=atlas?Refs.clamp(centerY,my,h-my-ah):centerY;
    }
    float actorLaneLeft(){return composition!=Composition.VERTICAL&&actorOnRight?termWidth:0;}
    float actorLaneRight(){
        if(composition==Composition.VERTICAL)return width;
        return actorOnRight?width:termX;
    }
    float actorLaneBottom(){return composition==Composition.VERTICAL?backdropHeight:height;}
    float bodyTop(){return termY+(atlas?Math.min(34,termHeight*.075f):TERMINAL_HEADER);}
    float bodyBottom(){return termY+termHeight-(atlas?Math.min(54,termHeight*.13f):0);}
    private float edgePadding(){return atlas?Math.min(30,width*.038f):0;}
    // En 9:16 le terminal est centré : le retrait du texte est symétrique. En 16:9 il suit le côté du personnage.
    float bodyLeft(){return termX+(composition==Composition.VERTICAL||actorOnRight?edgePadding():0);}
    float bodyRight(){return termX+termWidth-(composition==Composition.VERTICAL||!actorOnRight?edgePadding():0);}
    boolean terminalBodyAt(float x,float y){return x>=bodyLeft()&&x<bodyRight()&&y>bodyTop()&&y<bodyBottom();}
}
