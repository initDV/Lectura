package io.github.initdv.lectura;

import android.graphics.Typeface;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.InputStream;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Future;
import io.github.initdv.lectura.AtlasPacks.Entry;

/** The bundled directory is independent of the current project and playback. */
final class AtlasDirectory {
    private static final int PAGE = 12;
    private final MainActivity a;
    private final Ui u;
    private final LinearLayout panel, rows;
    private final TextView domain, topic, status, previous, next;
    private List<Entry> index = List.of();
    private final Collator order = Collator.getInstance(Locale.FRENCH);
    private String selected = "", group = "", query = "";
    private int offset;

    private static String fold(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
            .replace("œ", "oe").replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
    AtlasDirectory(MainActivity activity, LinearLayout parent) {
        a=activity;u=a.ui;panel=u.card();u.add(parent,panel,14);
        order.setStrength(Collator.PRIMARY);
        domain=u.button(a.t("atlas.tous"),null,false,true,()->filter(false));
        topic=u.button(a.t("atlas.sousTous"),null,false,true,()->filter(true));
        control("atlas.domaine",domain);control("atlas.sousDomaine",topic);
        EditText field=u.field("",a.t("atlas.recherche"),false,120,s->{query=s;offset=0;render();});
        field.setInputType(InputType.TYPE_CLASS_TEXT);control("atlas.recherche",field);
        status=u.p("");status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);u.add(panel,status,10);
        LinearLayout buttons=u.row();u.add(panel,buttons,4);
        previous=u.button(a.t("atlas.precedent"),null,false,true,()->{offset-=PAGE;render();});
        next=u.button(a.t("atlas.suivant"),null,false,true,()->{offset+=PAGE;render();});
        u.grow(buttons,previous);u.gap(buttons,6);u.grow(buttons,next);
        rows=u.col();u.add(panel,rows,5);
        parent.setFocusableInTouchMode(true);parent.requestFocus();
        status.setText(a.t("commun.chargement"));
        for(View control:List.of(domain,topic,previous,next,field))u.enable(control,false,.5f);
        Future<?> loading=a.queue.submit(()->{
            try{
                List<Entry> data=a.refs.atlasDirectory();
                a.handler.post(()->{
                    if(!panel.isAttachedToWindow()||a.isFinishing())return;
                    index=data;u.enable(domain,true,.5f);u.enable(field,true,.5f);render();
                });
            }catch(CancellationException ignored){}catch(RuntimeException error){
                a.handler.post(()->{if(panel.isAttachedToWindow()&&!a.isFinishing()){
                    a.log("atlas",error);status.setText(a.t("err.ecranTitre"));
                }});
            }
        });
        panel.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){}
            @Override public void onViewDetachedFromWindow(View v){loading.cancel(true);v.removeOnAttachStateChangeListener(this);}
        });
    }
    private void control(String key,View v) {
        TextView label=u.text(a.t(key),14,u.text,600);v.setId(View.generateViewId());label.setLabelFor(v.getId());
        u.add(panel,label,9);u.add(panel,v,4);
    }
    private void filter(boolean topicOnly) {
        TreeSet<String> paths=new TreeSet<>(order);
        for(Entry entry:index)if(!topicOnly||entry.classement.get(0).equals(selected))paths.add(entry.classement.get(topicOnly?1:0));
        List<String> names=new ArrayList<>(paths);names.add(0,a.t(topicOnly?"atlas.sousTous":"atlas.tous"));
        a.choose(a.t(topicOnly?"atlas.sousDomaine":"atlas.domaine"),names,Math.max(0,names.indexOf(topicOnly?group:selected)),i->{
            if(topicOnly){group=i==0?"":names.get(i);topic.setText(names.get(i));}
            else{selected=i==0?"":names.get(i);domain.setText(names.get(i));group="";topic.setText(a.t("atlas.sousTous"));}
            offset=0;render();
        });
    }
    private void render() {
        String[] terms=fold(query).split(" +");
        List<Entry> found=new ArrayList<>();
        search: for(Entry e:index){
            if(!selected.isEmpty()&&!selected.equals(e.classement.get(0)))continue;
            if(!group.isEmpty()&&!group.equals(e.classement.get(1)))continue;
            for(String term:terms)if(!e.search.contains(term))continue search;
            found.add(e);
        }
        int end=Math.min(offset+PAGE,found.size());
        status.setText(found.isEmpty()?a.t("atlas.vide"):a.t("atlas.resultats","debut",offset+1,"fin",end,"total",found.size()));
        u.enable(topic,!selected.isEmpty(),.5f);u.enable(previous,offset>0,.5f);u.enable(next,end<found.size(),.5f);
        rows.removeAllViews();
        for(int i=offset;i<end;i++) {
            Entry e=found.get(i);
            u.add(rows,u.choice(e.name,"chevron",false,()->show(e)),0);
            u.add(rows,u.text(e.path,12,u.mutedText,400),0);u.gap(rows,7);
        }
    }
    private void show(Entry entry) {
        Entry c=entry;LinearLayout detail=a.sheet(c.name);
        u.add(detail,u.text(c.path,13,u.mutedText,500),7);
        if(!c.species.isEmpty()){TextView taxon=u.p(c.species);taxon.setTypeface(null,Typeface.ITALIC);u.add(detail,taxon,6);}
        try(InputStream in=a.refs.openAtlasSvg(c.id,c.svgRef)) {
            detail.addView(u.art(new Svg(in,true),1),u.lp(Ui.MATCH,236));
        } catch(Exception e) { a.log("atlas",e);u.add(detail,u.p(a.t("err.ecranTitre")),8); }
        u.add(detail,u.p(c.description),8);
        if(!c.source.isEmpty()){
            TextView ref=u.text(a.t("atlas.source")+" : "+c.source+(c.sourceUrl.isEmpty()?"":"\n"+c.sourceUrl),12,u.mutedText,500);
            ref.setTextIsSelectable(true);u.add(detail,ref,7);
        }
        if(!c.example.isEmpty()) {
            u.add(detail,u.p(c.example),8);
            u.add(detail,u.button(a.t("atlas.copier"),null,false,true,()->a.copy(c.name,c.example)),8);
        }
    }
}
