package io.github.initdv.lectura;

import org.json.JSONObject;

/** Shared scale and Atlas framing in dp; Classic keeps the native right-hand terminal. */
final class SceneLayout {
    static final float SIDE_PADDING=12, TERMINAL_HEADER=48;
    static final String PREFERENCE="cadrageScene", ATLAS_PREFERENCE="cadrageAtlas", ACTOR_SIDE="cotePersonnage";
    static String preference(boolean atlas){return atlas?ATLAS_PREFERENCE:PREFERENCE;}
    enum Control {
        WIDTH("largeur",30,78,62,66), HEIGHT("hauteur",28,100,100,100),
        SIZE("echelle",55,400,400,240), ZOOM("zoom",65,100,100,100), X("horizontal",-35,35,0,0), Y("vertical",-35,35,0,0);
        final String key;final int min,max,classic,atlas;
        Control(String key,int min,int max,int classic,int atlas){this.key=key;this.min=min;this.max=max;this.classic=classic;this.atlas=atlas;}
        String label(boolean projection){
            if(this==ZOOM)return "scene.zoom";
            if(this==SIZE)return "atlas.cadrage.taille";
            return (!projection&&(this==WIDTH||this==HEIGHT)?"scene.cadrage.":"atlas.cadrage.")+key;
        }
        int value(JSONObject preferences,boolean portrait,boolean projection){
            int fallback=projection?atlas:portrait&&this==WIDTH?48:portrait&&this==HEIGHT?78:classic;
            if(preferences==null)return fallback;
            if(this==SIZE&&preferences.has("taille"))fallback=(int)Math.round(preferences.optDouble("taille",100)*2.4);
            return Math.max(min,Math.min(max,preferences.optInt(key,fallback)));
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
    final boolean closePortrait,atlas,actorOnRight;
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
        return new SceneLayout(composition.width,composition.height,closePortrait,options,box,centered,atlas,composition);
    }
    /** Réglage de cadrage en pourcentage ; sans réglage de l’utilisateur, la valeur propre au format. */
    private static float share(Control control,JSONObject options,boolean atlas,int fallbackPercent){
        return (options!=null&&options.has(control.key)?control.value(options,false,atlas):fallbackPercent)/100f;
    }
    private SceneLayout(float width,float height,boolean closePortrait,JSONObject options,float[] box,boolean centered,boolean atlas,Composition composition){
        this.width=width;this.height=height;this.closePortrait=closePortrait;this.atlas=atlas;this.composition=composition;
        float x=Control.X.value(options,closePortrait,atlas)/100f,y=Control.Y.value(options,closePortrait,atlas)/100f;
        actorOnRight=atlas&&options!=null&&options.optString(ACTOR_SIDE).equals("droite");
        switch(composition){
            case VERTICAL: { // Personnage et hologramme en haut ; texte dans la zone sûre basse, au-dessus des 20 % réservés.
                // Carte Atlas : presque toute la largeur de la zone basse (sous-titres au-dessus de la zone TikTok).
                float tw=share(Control.WIDTH,options,atlas,atlas?96:88),th=share(Control.HEIGHT,options,atlas,100);
                // Atlas : la planche a besoin de plus de hauteur (30 %) pour rester lisible ; personnage à 50 %.
                backdropWidth=width;backdropHeight=height*(atlas?.50f:.60f);
                termWidth=width*tw;termHeight=height*(atlas?.30f:.20f)*th;termX=(width-termWidth)/2;termY=height*.80f-termHeight;
                break;
            }
            case SQUARE: { // Personnage à gauche, texte à droite ; le côté Atlas les permute.
                float tw=share(Control.WIDTH,options,atlas,46),th=share(Control.HEIGHT,options,atlas,88);
                termWidth=width*tw;termHeight=height*th;termX=actorOnRight?0:width-termWidth;termY=(height-termHeight)/2;
                backdropWidth=actorOnRight?width-termWidth:termX;backdropHeight=height;
                break;
            }
            default: { // Paysage : répartition de l’écran paysage, réglages de cadrage conservés.
                float tw=Control.WIDTH.value(options,false,atlas)/100f,th=Control.HEIGHT.value(options,false,atlas)/100f;
                termWidth=width*tw;termHeight=height*th;termX=actorOnRight?0:width-termWidth;termY=0;
                backdropWidth=atlas?width:width*.38f;backdropHeight=height;
            }
        }
        float w=backdropWidth,h=backdropHeight,my=h*.045f;
        float fit=atlas?actorLaneRight()-actorLaneLeft():w;
        float maximum=Math.min(fit*.92f/box[2],(h-2*my)/box[3]);
        actorScale=maximum*(Control.SIZE.value(options,closePortrait,atlas)/400f)*(Control.ZOOM.value(options,closePortrait,atlas)/100f);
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
            float mx=w*.04f;
            actorX=Refs.clamp(w*(.50f+x)-aw/2,mx,w-mx-aw);
        }
        // Personnage centré verticalement dans sa zone, comme la maquette (taille pleine hauteur par défaut).
        actorY=Refs.clamp((h-ah)/2+h*y,my,h-my-ah);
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
