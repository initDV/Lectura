package io.github.initdv.lectura;

import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.text.InputType;
import java.util.ArrayList;
import java.util.Locale;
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
    /** Hauteur de la feuille en % du studio. Réglable à la poignée ou par le bouton Agrandir ; retenue entre les ouvertures. */
    static final int MIN_PCT=40,MAX_PCT=96,DEFAULT_PCT=60;
    private int heightPct=DEFAULT_PCT;
    private View overlayView,cardView;
    private TextView expandButton;

    FramingPanel(MainActivity a){
        this.a=a;stage=a.stage;u=a.ui;
        preference=SceneLayout.preference(stage.atlasMode,stage.faceCamera());
        FrameLayout overlay=a.showModal(0x2006060a,true);
        LinearLayout card=u.card();u.pad(card,16,6,16,10);
        card.setFocusableInTouchMode(true);card.setClickable(true);
        heightPct=clampPct(a.db.settings.optInt("panneauSceneHauteur",DEFAULT_PCT));
        overlayView=overlay;cardView=card;
        grip(card);a.sheetHeader(card,a.t("scene.reglages"));
        recordButton=u.button("",null,()->{a.dismiss();a.record();});
        recordButton.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        // Enregistrer et Agrandir sur une même ligne : la feuille reste utilisable sur téléphone.
        LinearLayout quick=u.row();u.grow(quick,recordButton);u.gap(quick,8);
        // Icône seule : le libellé ferait passer Enregistrer la vidéo sur deux lignes sur petit écran.
        expandButton=u.button("",null,false,false,this::toggleExpanded);
        expandButton.setMinWidth(u.d(52));expandButton.setMinimumWidth(u.d(52));
        updateExpandIcon();
        quick.addView(expandButton,u.lp(Ui.WRAP,48));
        u.add(card,quick,0);syncRecording();
        // Keep the quick controls out of the scroller (especially on short phones).
        // Leave the live preview visible above the sheet, and let finer controls scroll.
        if(stage.atlasMode)actorSide(card);
        rows.add(new Row(card,SceneLayout.Control.SIZE));
        ScrollView scroll=u.scroll();scroll.setVerticalScrollBarEnabled(true);
        card.addView(scroll,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        LinearLayout body=u.col();scroll.addView(body,new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        movements(body);
        for(SceneLayout.Control control:SceneLayout.Control.values())if(control!=SceneLayout.Control.SIZE&&!((stage.atlasMode||stage.faceCamera())&&control.classicOnly()))rows.add(new Row(body,control));
        u.add(body,u.button(a.t("atlas.cadrage.reset"),null,()->{
            a.db.set(preference,new JSONObject());
            stage.updateFraming();sync();scroll.smoothScrollTo(0,0);
        }),8);
        u.add(body,u.heading(a.t("android.video.settings"),3),12);
        a.exports.videoSettings(body);
        u.add(body,u.heading(a.t("reglages.decor"),3),12);
        android.widget.Switch atlas=toggle(body,"scene.atlas",stage.atlasMode);
        atlas.setOnCheckedChangeListener((v,value)->{a.dismiss();a.setAtlas(value);});
        atlas.setEnabled(!stage.faceCamera());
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
        });body.addView(lumiere,u.lp(Ui.MATCH,48));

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
        int desired=Math.max(u.d(sides==null?214:260),Math.round(height*heightPct/100f));
        int h=Math.max(1,Math.min(available,desired));
        FrameLayout.LayoutParams layout=(FrameLayout.LayoutParams)card.getLayoutParams();
        if(layout.width!=w||layout.height!=h){layout.width=w;layout.height=h;card.setLayoutParams(layout);}
    }

    private static int clampPct(int value){return Math.max(MIN_PCT,Math.min(MAX_PCT,value));}

    /** Poignée glissable : vers le haut, la feuille grandit ; vers le bas, elle se réduit. Un appui simple ne change rien. */
    private void grip(LinearLayout card){
        FrameLayout area=new FrameLayout(a);View bar=new View(a);bar.setBackground(u.shape(u.muted,99,0,0));
        area.addView(bar,u.fp(36,4,Gravity.CENTER));card.addView(area,u.lp(Ui.MATCH,24));
        area.setContentDescription(a.t("app.panneau.taille"));
        final float[] startY={0};final int[] startPct={0};
        area.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case android.view.MotionEvent.ACTION_DOWN:
                    startY[0]=e.getRawY();startPct[0]=heightPct;v.getParent().requestDisallowInterceptTouchEvent(true);return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    int studio=a.content.getHeight();if(studio<=0)return true;
                    float delta=(startY[0]-e.getRawY())*100f/studio;
                    setHeight(clampPct(Math.round(startPct[0]+delta)));return true;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    if(heightPct!=startPct[0])a.db.set("panneauSceneHauteur",heightPct);return true;
                default:return false;
            }
        });
    }

    private void setHeight(int pct){
        heightPct=pct;
        if(overlayView!=null&&cardView!=null){size(overlayView,cardView,a.content.getWidth(),a.content.getHeight());cardView.requestLayout();}
        updateExpandIcon();
    }

    private void updateExpandIcon(){
        if(expandButton==null)return;
        boolean full=heightPct>=MAX_PCT;
        expandButton.setCompoundDrawablesRelativeWithIntrinsicBounds(u.iconDrawable(full?"minus":"plus",20,u.text),null,null,null);
        expandButton.setContentDescription(a.t(full?"app.panneau.reduire":"app.panneau.agrandir"));
    }

    private void toggleExpanded(){
        int next=heightPct>=MAX_PCT?DEFAULT_PCT:MAX_PCT;
        setHeight(next);a.db.set("panneauSceneHauteur",heightPct);
    }

    private android.widget.Switch toggle(LinearLayout body,String label,boolean checked){
        android.widget.Switch control=new android.widget.Switch(a);u.style(control,15,u.text,500);
        control.setText(a.t(label));control.setChecked(checked);body.addView(control,u.lp(Ui.MATCH,48));return control;
    }
    private float fvalue(SceneLayout.Control control){
        JSONObject options=a.db.settings.optJSONObject(preference);
        if(stage.faceCamera())return control.faceValue(options);
        return control.fvalue(options,stage.screenLayout().closePortrait,stage.atlasMode);
    }
    /** Millimètres physiques d’une unité de composition sur cet écran ; 0 si le cadre n’est pas encore mesuré. */
    private float mmPerUnit(){
        float[] frame=stage.outputFrame();SceneLayout layout=stage.screenLayout();
        if(frame[2]<=0||layout.width<=0)return 0;
        float xdpi=Math.max(160,a.getResources().getDisplayMetrics().xdpi);
        return frame[2]/layout.width*25.4f/xdpi;
    }
    /** Valeurs affichées remises à jour après un geste sur la scène. */
    void refreshValues(){sync();}
    private void sync(){
        for(Row row:rows)row.show(fvalue(row.control));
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
        sides.addView(option,new RadioGroup.LayoutParams(0,u.d(48),1));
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
            group.addView(option,new RadioGroup.LayoutParams(0,u.d(48),1));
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
        final EditText valueField;
        final TextView millimetres;
        final SeekBar slider;
        Row(LinearLayout panel,SceneLayout.Control control){
            this.control=control;
            LinearLayout line=u.row(),caption=u.col();String nameText=a.t(control.label(stage.atlasMode));
            panel.addView(line,u.lp(Ui.MATCH,Ui.WRAP));
            line.addView(caption,new LinearLayout.LayoutParams(0,Ui.WRAP,1));
            TextView name=u.text(nameText,13.6f,u.text,550);u.add(caption,name,0);
            // Valeur exacte, saisie au clavier (virgule ou point), au dixième de pour cent.
            LinearLayout valueLine=u.row();u.add(caption,valueLine,2);
            valueField=u.field("","",false,0,text->{});
            valueField.setSingleLine(true);valueField.setContentDescription(nameText);
            valueField.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
            valueField.setOnEditorActionListener((v,actionId,event)->{commitText();v.clearFocus();return true;});
            valueField.setOnFocusChangeListener((v,focused)->{if(!focused)commitText();});
            valueLine.addView(valueField,new LinearLayout.LayoutParams(u.d(104),u.d(48)));
            valueLine.addView(u.small("%"),u.lp(Ui.WRAP,Ui.WRAP));
            millimetres=u.small("");u.add(caption,millimetres,0);
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            slider=u.range(control.lower(stage.atlasMode,stage.faceCamera()),control.upper(stage.atlasMode,stage.faceCamera()),Math.round(FramingPanel.this.fvalue(control)),u.accent,this::adjust);
            slider.setContentDescription(nameText);slider.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            line.addView(slider,new LinearLayout.LayoutParams(0,u.d(50),1.1f));
            // Réglage fin : pas de 0,1 % (la taille grandit son pas avec la valeur).
            line.addView(u.iconButton("minus",a.t("scene.reglages.moins"),u.mutedText,20,()->step(-1)),u.lp(48,48));
            line.addView(u.iconButton("plus",a.t("scene.reglages.plus"),u.mutedText,20,()->step(1)),u.lp(48,48));
            show(FramingPanel.this.fvalue(control));
        }
        private float stepFor(float current){
            if(control==SceneLayout.Control.SIZE)return current<100?.1f:current<1000?1:10;
            return .1f;
        }
        private void step(int direction){
            float current=FramingPanel.this.fvalue(control);
            setValue(current+direction*stepFor(current));
        }
        private void commitText(){
            String raw=valueField.getText().toString().trim().replace(',','.');
            try{setValue(Float.parseFloat(raw));}catch(NumberFormatException e){show(FramingPanel.this.fvalue(control));}
        }
        /** Curseur : valeur entière. */
        private void adjust(int n){setValue(n);}
        private void setValue(float requested){
            float lo=control.lower(stage.atlasMode,stage.faceCamera()),hi=control.upper(stage.atlasMode,stage.faceCamera());
            float rounded=Math.round(Math.max(lo,Math.min(hi,requested))*10)/10f;
            Object stored=rounded==Math.round(rounded)?(Object)Integer.valueOf(Math.round(rounded)):(Object)Double.valueOf(rounded);
            JSONObject settings=Refs.object(a.db.settings,preference);
            a.sceneSetting(preference,Refs.put(settings,control.key,stored));
            stage.updateFraming();show(rounded);
        }
        String format(float n){
            return n==Math.round(n)?String.valueOf(Math.round(n)):String.format(Locale.FRANCE,"%.1f",n);
        }
        void show(float n){
            // Bornes suivies à chaque affichage : le mode face caméra change le zoom minimum.
            int lo=control.lower(stage.atlasMode,stage.faceCamera()),hi=control.upper(stage.atlasMode,stage.faceCamera());
            if(slider.getMin()!=lo)slider.setMin(lo);
            if(slider.getMax()!=hi)slider.setMax(hi);
            slider.setProgress(Math.round(n));
            String text=format(n);
            if(!valueField.hasFocus())valueField.setText(text);
            String percent=(control.lower(stage.atlasMode,stage.faceCamera())<0&&n>0?"+":"")+text+" %";
            slider.setStateDescription(percent);
            millimetres.setText(millimetresText(n));
        }
        /** Équivalent physique sur cet écran, en mode Classic : position, taille du personnage et zone de texte. */
        private String millimetresText(float n){
            if(stage.atlasMode)return "";
            float mm=mmPerUnit();
            if(mm<=0)return "";
            SceneLayout layout=stage.screenLayout();
            float[] box=stage.artwork.box;
            switch(control){
                case SIZE: return String.format(Locale.FRANCE,"≈ %.1f mm de haut",box[3]*layout.actorScale*mm);
                case WIDTH: return String.format(Locale.FRANCE,"≈ %.1f mm de large",layout.termWidth*mm);
                case HEIGHT: return String.format(Locale.FRANCE,"≈ %.1f mm de haut",layout.termHeight*mm);
                case X: return String.format(Locale.FRANCE,"≈ %+.1f mm",n/100f*layout.backdropWidth*mm);
                case Y: return String.format(Locale.FRANCE,"≈ %+.1f mm",n/100f*layout.backdropHeight*mm);
                case TEXT_X: return String.format(Locale.FRANCE,"≈ %+.1f mm",n/100f*layout.width*mm);
                case TEXT_Y: return String.format(Locale.FRANCE,"≈ %+.1f mm",n/100f*layout.height*mm);
                default: return "";
            }
        }
    }
}
