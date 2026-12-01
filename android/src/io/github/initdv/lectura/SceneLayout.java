package io.github.initdv.lectura;

import org.json.JSONObject;

/** Shared scale and Atlas framing in dp; Classic keeps the native right-hand terminal. */
final class SceneLayout {
    static final float SIDE_PADDING=12, TERMINAL_HEADER=48;
    static final String PREFERENCE="cadrageScene", ATLAS_PREFERENCE="cadrageAtlas", ACTOR_SIDE="cotePersonnage";
    static String preference(boolean atlas){return atlas?ATLAS_PREFERENCE:PREFERENCE;}
    enum Control {
        WIDTH("largeur",30,78,62,66), HEIGHT("hauteur",28,100,100,100),
        SIZE("echelle",55,400,240,240), ZOOM("zoom",65,100,100,100), X("horizontal",-35,35,0,0), Y("vertical",-35,35,0,0);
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
    SceneLayout(float width,float height,boolean closePortrait,JSONObject options,float[] box,boolean centered){
        this(width,height,closePortrait,options,box,centered,false);
    }
    SceneLayout(float width,float height,boolean portrait,JSONObject options,float[] box,boolean centered,boolean atlas){
        this.width=width;this.height=height;closePortrait=portrait;this.atlas=atlas;
        float tw=Control.WIDTH.value(options,portrait,atlas)/100f,th=Control.HEIGHT.value(options,portrait,atlas)/100f;
        actorOnRight=atlas&&options!=null&&options.optString(ACTOR_SIDE).equals("droite");
        termWidth=width*tw;termHeight=height*th;termX=actorOnRight?0:width-termWidth;termY=0;
        backdropWidth=atlas||portrait?width:width*.38f;backdropHeight=height;
        float w=backdropWidth,h=backdropHeight,my=h*.045f;
        float x=Control.X.value(options,portrait,atlas)/100f,y=Control.Y.value(options,portrait,atlas)/100f;
        float actorWidth=atlas?width-termWidth:w;
        float fit=atlas?actorWidth:portrait?w*.80f:w;
        float maximum=Math.min(fit*.92f/box[2],(h-2*my)/box[3]);
        actorScale=maximum*(Control.SIZE.value(options,portrait,atlas)/400f)*(Control.ZOOM.value(options,portrait,atlas)/100f);
        float aw=box[2]*actorScale,ah=box[3]*actorScale;
        if(atlas){
            // Fit the entire rig (hand travel included) in the other column.
            // Horizontal position uses the available travel, so both ends still work at 400%.
            float mx=actorWidth*.02f,travel=Math.max(0,actorWidth-aw-2*mx);
            actorX=actorLaneLeft()+mx+travel*(.5f+x/.70f);
        }else{
            float mx=w*.04f;
            actorX=Refs.clamp(w*((portrait?.40f:.50f)+x)-aw/2,mx,w-mx-aw);
        }
        actorY=Refs.clamp((atlas||centered||portrait?(h-ah)/2:h-my-ah)+h*y,my,h-my-ah);
    }
    float actorLaneLeft(){return actorOnRight?termWidth:0;}
    float actorLaneRight(){return actorOnRight?width:termX;}
    float bodyTop(){return termY+(atlas?Math.min(34,termHeight*.075f):TERMINAL_HEADER);}
    float bodyBottom(){return termY+termHeight-(atlas?Math.min(54,termHeight*.13f):0);}
    private float edgePadding(){return atlas?Math.min(30,width*.038f):0;}
    float bodyLeft(){return termX+(actorOnRight?edgePadding():0);}
    float bodyRight(){return termX+termWidth-(actorOnRight?0:edgePadding());}
    boolean terminalBodyAt(float x,float y){return x>=bodyLeft()&&x<bodyRight()&&y>bodyTop()&&y<bodyBottom();}
}
