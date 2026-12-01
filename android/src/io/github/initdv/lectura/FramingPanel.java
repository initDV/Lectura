package io.github.initdv.lectura;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/** Scene controls with a live preview: only the bottom of the stage is covered. */
final class FramingPanel {
    private final String preference;
    private final MainActivity a;
    private final Stage stage;
    private final Ui u;
    private final TextView recordButton;
    private final List<Row> rows=new ArrayList<>();
    private RadioGroup sides;
    private int leftSide,rightSide;

    FramingPanel(MainActivity a){
        this.a=a;stage=a.stage;u=a.ui;
        preference=SceneLayout.preference(stage.atlasMode);
        FrameLayout overlay=a.showModal(0x2006060a,true);
        LinearLayout card=u.card();u.pad(card,16,6,16,10);
        card.setFocusableInTouchMode(true);card.setClickable(true);
        a.sheetHandle(card,card);a.sheetHeader(card,a.t("nav.scene"));
        recordButton=u.button("",null,()->{a.dismiss();a.record();});
        recordButton.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        u.add(card,recordButton,0);syncRecording();
        ScrollView scroll=u.scroll();scroll.setVerticalScrollBarEnabled(true);
        card.addView(scroll,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        LinearLayout body=u.col();scroll.addView(body,new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        // The sheet already has a title; keep both Atlas orientation choices next to Size
        // above the fold on a short portrait viewport.
        if(!stage.atlasMode)u.add(body,u.heading(a.t("scene.cadrage"),3),10);
        else u.gap(body,4);
        rows.add(new Row(body,SceneLayout.Control.SIZE));
        if(stage.atlasMode)actorSide(body);
        movements(body);
        for(SceneLayout.Control control:SceneLayout.Control.values())if(control!=SceneLayout.Control.SIZE)rows.add(new Row(body,control));
        u.add(body,u.button(a.t("atlas.cadrage.reset"),null,()->{
            a.db.set(preference,new JSONObject());
            stage.updateFraming();sync();scroll.smoothScrollTo(0,0);
        }),8);
        u.add(body,u.small(a.t(stage.atlasMode?"android.atlas.fitHelp":"scene.echelleAide")),8);
        u.add(body,u.heading(a.t("android.video.settings"),3),12);
        a.exports.videoSettings(body);
        u.add(body,u.heading(a.t("reglages.decor"),3),12);
        android.widget.Switch atlas=toggle(body,"scene.atlas",stage.atlasMode);
        atlas.setOnCheckedChangeListener((v,value)->{a.dismiss();a.setAtlas(value);});
        android.widget.Switch uni=toggle(body,"scene.fondUni",a.db.settings.optBoolean("fondUni"));
        TextView caption=u.small(a.t("reglages.fond"));u.add(body,caption,8);
        android.widget.EditText fond=u.field(a.project.background,"#0b0f14",false,7,text->{
            if(text.matches("#[0-9a-fA-F]{6}")){a.project.background=text;stage.refresh();}
        });fond.setContentDescription(a.t("reglages.fond"));u.add(body,fond,2);fond.setEnabled(uni.isChecked());
        uni.setOnCheckedChangeListener((v,value)->{a.db.set("fondUni",value);fond.setEnabled(value);stage.refresh();});
        String nom=a.t("scene.eclairage");int niveau=Math.max(70,Math.min(130,a.db.settings.optInt("lumiereScene",100)));
        TextView eclairage=u.small(nom+" · "+niveau+" %");u.add(body,eclairage,8);
        SeekBar lumiere=u.range(70,130,niveau,u.accent,value->{});
        lumiere.setContentDescription(nom);lumiere.setStateDescription(niveau+" %");
        lumiere.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onStartTrackingTouch(SeekBar bar){}
            @Override public void onStopTrackingTouch(SeekBar bar){}
            @Override public void onProgressChanged(SeekBar bar,int value,boolean fromUser){if(fromUser){
                a.sceneSetting("lumiereScene",value);eclairage.setText(nom+" · "+value+" %");bar.setStateDescription(value+" %");stage.refresh();
            }}
        });body.addView(lumiere,u.lp(Ui.MATCH,44));

        overlay.addView(card,u.fp(460,Ui.WRAP,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
        size(overlay,card,a.content.getWidth(),a.content.getHeight());
        overlay.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->size(v,card,r-l,b-t));
        View.OnLayoutChangeListener changed=(v,l,t,r,b,ol,ot,or,ob)->sync();
        stage.addOnLayoutChangeListener(changed);
        a.modalCleanup=()->{stage.removeOnLayoutChangeListener(changed);a.framingPanel=null;};
        card.requestFocus();sync();
    }

    private void size(View overlay,View card,int width,int height){
        if(width<=0||height<=0)return;
        int w=Math.max(1,Math.min(u.d(460),width-overlay.getPaddingLeft()-overlay.getPaddingRight()));
        int available=height-overlay.getPaddingTop()-overlay.getPaddingBottom();
        int desired=Math.max(u.d(140),Math.min(u.d(530),Math.round(height*.60f)));
        int h=Math.max(1,Math.min(available,desired));
        FrameLayout.LayoutParams layout=(FrameLayout.LayoutParams)card.getLayoutParams();
        if(layout.width!=w||layout.height!=h){layout.width=w;layout.height=h;card.setLayoutParams(layout);}
    }

    private android.widget.Switch toggle(LinearLayout body,String label,boolean checked){
        android.widget.Switch control=new android.widget.Switch(a);u.style(control,15,u.text,500);
        control.setText(a.t(label));control.setChecked(checked);body.addView(control,u.lp(Ui.MATCH,44));return control;
    }
    private int value(SceneLayout.Control control){
        return control.value(a.db.settings.optJSONObject(preference),stage.screenLayout().closePortrait,stage.atlasMode);
    }
    private void sync(){
        for(Row row:rows)row.show(value(row.control));
        if(sides!=null){
            int wanted=stage.screenLayout().actorOnRight?rightSide:leftSide;
            if(sides.getCheckedRadioButtonId()!=wanted)sides.check(wanted);
        }
    }
    private void actorSide(LinearLayout body){
        sides=new RadioGroup(a);sides.setOrientation(RadioGroup.HORIZONTAL);
        sides.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        leftSide=sideOption("android.atlas.actorLeft");rightSide=sideOption("android.atlas.actorRight");
        u.add(body,sides,2);
        sides.setOnCheckedChangeListener((group,id)->{
            boolean right=id==rightSide;
            if(id==-1||stage.screenLayout().actorOnRight==right)return;
            JSONObject settings=Refs.object(a.db.settings,preference);
            a.sceneSetting(preference,Refs.put(settings,SceneLayout.ACTOR_SIDE,right?"droite":"gauche"));
            stage.updateFraming();
        });
    }
    private int sideOption(String key){
        RadioButton option=new RadioButton(a);option.setId(View.generateViewId());
        u.style(option,13.6f,u.text,550);option.setText(a.t(key));
        sides.addView(option,new RadioGroup.LayoutParams(0,u.d(44),1));
        return option.getId();
    }
    void syncRecording(){a.exports.updateRecordButton(recordButton);}

    private void movements(LinearLayout body){
        TextView title=u.small(a.t("reglages.mouvements"));u.add(body,title,4);
        RadioGroup group=new RadioGroup(a);group.setOrientation(RadioGroup.HORIZONTAL);u.add(body,group,0);
        group.setId(View.generateViewId());title.setLabelFor(group.getId());
        for(String id:List.of("calme","normal","vif")){
            RadioButton option=new RadioButton(a);option.setId(View.generateViewId());option.setTag(id);
            u.style(option,13.6f,u.text,550);option.setText(a.t("reglages.mouvements."+id));u.one(option);
            group.addView(option,new RadioGroup.LayoutParams(0,u.d(44),1));
            if(id.equals(a.project.motion))group.check(option.getId());
        }
        group.setOnCheckedChangeListener((view,id)->{
            View option=view.findViewById(id);if(option==null)return;
            a.project.motion=(String)option.getTag();stage.updateMotion();a.draft();
        });
        if(stage.motionReduced())u.add(body,u.small(a.t("android.scene.reducedMotion")),0);
        u.gap(body,8);
    }

    private final class Row {
        final SceneLayout.Control control;
        final TextView value;
        final SeekBar slider;
        Row(LinearLayout panel,SceneLayout.Control control){
            this.control=control;
            LinearLayout line=u.row(),caption=u.col();String nameText=a.t(control.label(stage.atlasMode));
            panel.addView(line,u.lp(Ui.MATCH,Ui.WRAP));
            line.addView(caption,new LinearLayout.LayoutParams(0,Ui.WRAP,1));
            TextView name=u.text(nameText,13.6f,u.text,550);u.add(caption,name,0);
            value=u.text("",12.8f,u.accentText,700);u.add(caption,value,2);u.gap(line,8);
            slider=u.range(control.min,control.max,FramingPanel.this.value(control),u.accent,this::adjust);
            slider.setContentDescription(nameText);slider.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            line.addView(slider,new LinearLayout.LayoutParams(0,u.d(50),1.1f));
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        private void adjust(int n){
            JSONObject settings=Refs.object(a.db.settings,preference);
            a.sceneSetting(preference,Refs.put(settings,control.key,n));
            stage.updateFraming();show(n);
        }
        void show(int n){
            slider.setProgress(n);
            String text=(control.min<0&&n>0?"+":"")+n+" %";
            value.setText(text);slider.setStateDescription(text);
        }
    }
}
