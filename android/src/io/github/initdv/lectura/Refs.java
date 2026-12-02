package io.github.initdv.lectura;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Immutable drawings, dictionaries and tokens from the audited web source. */
final class Refs {
    final Context context;
    final JSONObject defaults, themes, icons, fr;
    private JSONObject en, poses, robotAssets;
    private RigPose rig;
    private G2p phonetics;
    private AichaMotion.Visages visages;
    private AichaDirection direction;
    private Typeface mono;
    private MotionBank motionBank;
    private AtlasPlan.Catalogue atlas;
    private JSONObject atlasMergedIndex;
    private Set<String> atlasHologramFiles, atlasHologramIds;
    private final Object directoryLock=new Object();
    private List<AtlasPacks.Entry> atlasDirectory;
    private JSONArray actorIds;
    private final Map<String,JSONObject> actors=new LinkedHashMap<>();
    private final LinkedHashMap<String,Svg> drawings=new LinkedHashMap<>(8,.75f,true);
    Refs(Context c) {
        context=c;defaults=json("defaults.json");themes=json("themes.json");icons=json("icons.json");fr=json("fr.json");
    }
    private JSONObject poses(){if(poses==null)poses=json("expressions.json");return poses;}
    synchronized JSONObject expressions(){return object(poses(),"expressions");}
    synchronized G2p phonetics(){if(phonetics==null)phonetics=new G2p(json("g2p.json"));return phonetics;}
    synchronized RigPose rig(){if(rig==null)rig=new RigPose(object(poses(),"neutral"),expressions());return rig;}
    synchronized AichaMotion.Visages visages(){if(visages==null)visages=new AichaMotion.Visages(object(poses(),"visages"));return visages;}
    synchronized MotionBank motionBank(){if(motionBank==null)motionBank=new MotionBank(json("mouvements.json"));return motionBank;}
    synchronized AichaDirection direction(){if(direction==null)direction=new AichaDirection(json("lectrices.json"));return direction;}
    synchronized JSONObject robotAssets(){if(robotAssets==null)robotAssets=json("robot-stage.json");return robotAssets;}
    synchronized Typeface mono(){if(mono==null)mono=Typeface.createFromAsset(context.getAssets(),"jetbrains-mono.ttf");return mono;}
    synchronized Svg svg(String path){
        Svg dessin=drawings.get(path);
        if(dessin==null){
            try(InputStream in=open("characters/"+path)){dessin=new Svg(in);}
            catch(IOException e){throw new IllegalArgumentException(path,e);}
            drawings.put(path,dessin);
            if(drawings.size()>5)drawings.remove(drawings.keySet().iterator().next());
        }
        return dessin.fresh();
    }
    InputStream open(String file) throws IOException { return context.getAssets().open(file); }
    synchronized AtlasPlan.Catalogue atlas(){
        if(atlas==null)atlas=new AtlasPlan.Catalogue(nativeAtlasIndex(),this::atlasAsset);
        return atlas;
    }
    List<AtlasPacks.Entry> atlasDirectory(){
        synchronized(directoryLock){
            if(atlasDirectory==null)atlasDirectory=AtlasPacks.directory(nativeAtlasIndex(),this::atlasAsset);
            return atlasDirectory;
        }
    }
    private synchronized JSONObject nativeAtlasIndex(){
        if(atlasMergedIndex!=null)return atlasMergedIndex;
        JSONObject base=json("atlas/index.json"),extra=json("atlas-hologrammes/index.json");
        if(base.optInt("format")!=1||extra.optInt("format")!=1||extra.optInt("total")<=0)
            throw new IllegalArgumentException("Atlas Android : manifeste invalide.");
        JSONArray lots=new JSONArray();Set<String> files=new HashSet<>();atlasHologramFiles=new HashSet<>();
        appendAtlasLots(base,lots,files,null);appendAtlasLots(extra,lots,files,atlasHologramFiles);
        JSONArray ids=array(extra,"ids");atlasHologramIds=new HashSet<>();
        for(int i=0;i<ids.length();i++){
            String id=ids.optString(i);
            if(!id.startsWith("android-holo-")||!atlasHologramIds.add(id))
                throw new IllegalArgumentException("Atlas Android : identifiant HOLO répété ou invalide : "+id);
        }
        if(atlasHologramIds.size()!=extra.optInt("total"))
            throw new IllegalArgumentException("Atlas Android : inventaire HOLO incohérent.");
        atlasMergedIndex=new JSONObject(base.toString());
        put(atlasMergedIndex,"total",base.optInt("total")+extra.optInt("total"));
        put(atlasMergedIndex,"lots",lots);
        return atlasMergedIndex;
    }
    private static void appendAtlasLots(JSONObject index,JSONArray all,Set<String> names,Set<String> supplemental){
        JSONArray lots=array(index,"lots");
        for(int i=0;i<lots.length();i++){
            JSONObject lot=lots.optJSONObject(i);
            if(lot==null)throw new IllegalArgumentException("Atlas Android : lot manquant.");
            for(String type:new String[]{"calage","repertoire"}){
                JSONObject part=lot.optJSONObject(type);String file=part==null?"":part.optString("fichier");
                if(file.isEmpty()||!names.add(file))throw new IllegalArgumentException("Atlas Android : fichier de lot ambigu : "+file);
                if(supplemental!=null)supplemental.add(file);
            }
            all.put(lot);
        }
    }
    private JSONObject atlasAsset(String file){
        nativeAtlasIndex();
        return json((atlasHologramFiles.contains(file)?"atlas-hologrammes/":"atlas/")+file);
    }
    InputStream openAtlasSvg(String id)throws IOException{
        nativeAtlasIndex();
        return open((atlasHologramIds.contains(id)?"atlas-hologrammes/":"atlas/")+id+".svg");
    }
    String text(String file) {
        try (InputStream in = open(file)) { return new String(read(in, 4_000_000), StandardCharsets.UTF_8); }
        catch (IOException e) { throw new IllegalStateException(file, e); }
    }
    static byte[] read(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] bytes = new byte[8192];
        for (int n; (n=in.read(bytes)) != -1;) {
            if (out.size()+n>max) throw new IOException("Fichier trop volumineux.");
            out.write(bytes,0,n);
        }
        return out.toByteArray();
    }
    JSONObject json(String file) { return parse(text(file)); }
    private JSONArray actorIds(){if(actorIds==null)actorIds=array(json("characters/index.json"),"personnages");return actorIds;}
    synchronized JSONObject character(String id) {
        JSONArray ids=actorIds();
        for(int i=0;i<ids.length();i++)if(ids.optString(i).equals(id))return actors.computeIfAbsent(id,k->json("characters/"+k+".json"));
        return null;
    }
    synchronized List<JSONObject> characters(){
        JSONArray ids=actorIds();List<JSONObject> result=new ArrayList<>();
        for(int i=0;i<ids.length();i++)result.add(character(ids.optString(i)));
        return result;
    }
    private synchronized JSONObject english(){if(en==null)en=json("en.json");return en;}
    String label(String lang, String key, Object... values) {
        String s = (lang.equals("en") ? english() : fr).optString(key, fr.optString(key, key));
        for (int i = 0; i + 1 < values.length; i += 2) s = s.replace("{" + values[i] + "}", String.valueOf(values[i+1]));
        return s;
    }
    static JSONObject parse(String text) {
        try { return new JSONObject(text); }
        catch (JSONException e) { throw new IllegalArgumentException(e); }
    }
    static JSONObject object(JSONObject o, String k) { JSONObject v = o.optJSONObject(k); return v == null ? new JSONObject() : v; }
    static JSONArray array(JSONObject o, String k) { JSONArray v = o.optJSONArray(k); return v == null ? new JSONArray() : v; }
    static JSONObject put(JSONObject o, String k, Object v) {
        try { return o.put(k,v); }
        catch (JSONException e) { throw new IllegalArgumentException(k, e); }
    }
    static JSONObject merge(JSONObject a, JSONObject b) {
        JSONObject o = new JSONObject();
        for (JSONObject p : new JSONObject[]{a,b}) for (Iterator<String> it = p.keys(); it.hasNext();) { String k = it.next(); put(o,k,p.opt(k)); }
        return o;
    }
    static int color(String s) {
        if (s.matches("#[0-9a-fA-F]{3}")) s = "#"+s.charAt(1)+s.charAt(1)+s.charAt(2)+s.charAt(2)+s.charAt(3)+s.charAt(3);
        try { return Color.parseColor(s); } catch (IllegalArgumentException e) { return Color.BLACK; }
    }
    static int color(JSONObject o, String k) { return color(o.optString(k,"#000000")); }
    static float clamp(float v, float a, float b) { return Math.max(a,Math.min(b,v)); }
    static String size(long bytes) {
        if (bytes < 1048576) return Math.max(1,Math.round(bytes/1024d))+" Ko";
        if (bytes < 1073741824L) return String.format(Locale.ROOT,bytes < 10485760 ? "%.1f Mo" : "%.0f Mo",bytes/1048576d);
        return String.format(Locale.ROOT,"%.1f Go",bytes/1073741824d);
    }
    static String time(long ms) { long s=Math.max(0,ms/1000); return String.format(Locale.ROOT,"%d:%02d",s/60,s%60); }
}
