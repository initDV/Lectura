package io.github.initdv.lectura;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Parse one small shard at a time. Directory and planner never read each other's data. */
final class AtlasPacks {
    private static final int FORMAT=1;
    private static final Pattern ID=Pattern.compile("[a-z0-9]+(?:-+[a-z0-9]+)*"), HASH=Pattern.compile("[a-f0-9]{64}");
    static void read(JSONObject index,Function<String,JSONObject> file,String type,Consumer<JSONObject> entry){
        JSONArray lots=index.optJSONArray("lots");int total=index.optInt("total");
        if(index.optInt("format")!=FORMAT||lots==null||lots.length()==0||total<=0)throw new IllegalArgumentException("Atlas : manifeste invalide");
        Set<String> seen=new HashSet<>();
        for(int i=0;i<lots.length();i++){
            if(Thread.currentThread().isInterrupted())throw new CancellationException();
            JSONObject lot=lots.optJSONObject(i),part=lot==null?null:lot.optJSONObject(type);
            String sha=part==null?"":part.optString("sha256");
            if(!HASH.matcher(sha).matches())throw new IllegalArgumentException("Atlas : référence de lot invalide");
            String name=type+"-"+sha.substring(0,16)+".json";
            if(!name.equals(part.optString("fichier")))throw new IllegalArgumentException("Atlas : nom de fichier invalide");
            JSONArray rows=file.apply(name).optJSONArray("fiches");
            if(rows==null||rows.length()==0||rows.length()!=lot.optInt("n"))throw new IllegalArgumentException("Atlas : lot incomplet "+name);
            for(int j=0;j<rows.length();j++){
                JSONObject row=rows.optJSONObject(j);String id=row==null?"":row.optString("id");
                if(!ID.matcher(id).matches()||!seen.add(id))throw new IllegalArgumentException("Atlas : identifiant invalide ou répété "+id);
                entry.accept(row);
            }
        }
        if(seen.size()!=total)throw new IllegalArgumentException("Atlas : nombre de fiches incohérent");
    }
    static List<Entry> directory(JSONObject index,Function<String,JSONObject> file){
        ArrayList<Entry> result=new ArrayList<>();
        read(index,file,"repertoire",row->result.add(new Entry(row)));
        Collator order=Collator.getInstance(Locale.FRENCH);order.setStrength(Collator.PRIMARY);
        result.sort((x,y)->{int c=order.compare(x.path,y.path);return c!=0?c:order.compare(x.name,y.name);});
        return List.copyOf(result);
    }
    static final class Entry {
        final String id,name,description,species,example,path,search,source,sourceUrl;
        final JSONObject svgRef;
        final List<String> classement;
        Entry(JSONObject o){
            id=o.optString("id");name=o.optString("nom");description=o.optString("description");
            species=o.optString("espece");example=o.optString("exemple");search=o.optString("recherche");svgRef=o.optJSONObject("svgRef");
            JSONObject ref=o.optJSONObject("source");
            if(ref==null){source="";sourceUrl="";}
            else{
                String n=ref.opt("citation") instanceof String?ref.optString("citation"):ref.optString("ref"),p=ref.optString("path");
                source=p.isEmpty()?n:n+" · "+p;
                sourceUrl=ref.optString("traduction",ref.optString("documentation",ref.optString("url")));
            }
            JSONArray c=o.optJSONArray("classement");
            if(c==null||c.length()!=3||search.isEmpty())throw new IllegalArgumentException("Atlas : métadonnées incomplètes pour "+id);
            classement=List.of(c.optString(0),c.optString(1),c.optString(2));path=String.join(" › ",classement);
        }
    }
}
