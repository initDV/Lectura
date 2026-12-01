package io.github.initdv.lectura;

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** scene-controls.js, with real edit, button, switch and seek controls. */
final class ScenePage {
    final MainActivity a;final Ui u;final Stage stage;final ScrollView scroll;final LinearLayout root,panel,dock,toolbar;final EditText edit;
    final TextView minus,plus,speed,voice,launch,sizeValue,estelleValue,volumeValue;
    final View stop,volMinus,volPlus;
    final SeekBar size,estelle;
    final LinearLayout estelleRow;
    final android.widget.ImageView mute;
    final View capture;
    final LinearLayout actions,atlasSeeks;
    private int labelMode=-1;
    private String playerKey="";
    final TextView back5,next5,progressiveStatus;
    ScenePage(MainActivity a,Stage stage){
        this.a=a;u=a.ui;this.stage=stage;root=u.col();scroll=u.scroll();scroll.setFillViewport(true);
        toolbar=u.row();u.pad(toolbar,12,2);
        // Fit the button plus the individually rounded padding (e.g. 79 + 4 + 4 px at 288 dpi).
        int toolbarHeight=u.d(44)+toolbar.getPaddingTop()+toolbar.getPaddingBottom();
        root.addView(u.centered(toolbar,1100),new LinearLayout.LayoutParams(Ui.MATCH,toolbarHeight));
        toolbar.addView(u.button(a.t("nav.scene"),"present",a::framing),u.lp(Ui.WRAP,44));u.gap(toolbar,6);
        toolbar.addView(u.button(a.t("scene.parametres"),"settings",a::settingsDrawer),u.lp(Ui.WRAP,44));
        // A plain View at WRAP_CONTENT takes the whole height under AT_MOST.
        // Only this spacer's width is weighted; it must not collapse the scene viewport.
        toolbar.addView(new android.widget.Space(a),new LinearLayout.LayoutParams(0,0,1));
        toolbar.addView(u.iconButton("menu",a.t("scene.menu"),u.mutedText,20,a::menu),u.lp(44,44));
        root.addView(scroll,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        LinearLayout box=u.col();box.setFocusableInTouchMode(true);box.setDescendantFocusability(LinearLayout.FOCUS_BEFORE_DESCENDANTS);
        u.pad(box,SceneLayout.SIDE_PADDING,6,SceneLayout.SIDE_PADDING,10);
        scroll.addView(u.centered(box,1100),new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        box.addView(stage,u.lp(Ui.MATCH,280));panel=u.col();u.add(box,panel,8);
        LinearLayout tools=u.col();tools.setVisibility(View.GONE);
        LinearLayout line=u.row();tools.addView(line,u.lp(Ui.MATCH,44));
        line.addView(u.icon("camera",20,u.mutedText),u.lp(20,20));u.gap(line,12);u.grow(line,u.p(a.t("scene.capturer")));
        capture=new View(a){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override public CharSequence getAccessibilityClassName(){return "android.widget.Switch";}
            @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setCheckable(true);info.setChecked(stage.presenting);}
            @Override protected void onDraw(Canvas c){float y=(getHeight()-u.f(30))/2;p.setColor(stage.presenting?u.fill:u.muted);
                c.drawRoundRect(0,y,u.f(54),y+u.f(30),u.f(15),u.f(15),p);p.setColor(0xffe6e6ec);c.drawCircle(u.f(stage.presenting?39:15),y+u.f(15),u.f(12),p);}
        };capture.setContentDescription(a.t("scene.capturer"));u.click(capture,()->a.presentation(!stage.presenting));line.addView(capture,u.lp(54,44));
        line=u.row();tools.addView(line,u.lp(Ui.MATCH,44));u.grow(line,u.p(a.t("scene.vitesseCourt")));
        minus=round("minus",a.t("scene.vitesse.moins"),-.25f);line.addView(minus,u.lp(44,44));u.gap(line,12);
        speed=u.text("",15,u.white,700);speed.setGravity(Gravity.CENTER);line.addView(speed,u.lp(49.5f,44));u.gap(line,12);
        plus=round("plus",a.t("scene.vitesse.plus"),.25f);line.addView(plus,u.lp(44,44));
        u.gap(panel,6);line=u.row();panel.addView(line,u.lp(Ui.MATCH,44));
        LinearLayout pick=u.row();line.addView(pick,new LinearLayout.LayoutParams(0,Ui.MATCH,1));
        pick.addView(u.icon("voice",20,u.mutedText),u.lp(20,20));u.gap(pick,10);voice=u.p("• …");u.one(voice);u.grow(pick,voice);u.gap(pick,10);pick.addView(u.icon("chevron",20,u.text),u.lp(20,20));
        pick.setContentDescription(a.t("scene.voix.choisir"));u.click(pick,a::chooseVoice);u.gap(line,12);
        line.addView(u.iconButton("upload",a.t("scene.voix.fichier"),u.mutedText,20,a::pickAudio),u.lp(44,44));
        u.gap(panel,6);edit=u.field(a.project.text,a.t("scene.texte.placeholder"),true,0,s->{a.project.text=s;a.changedText();});
        edit.setContentDescription(a.t("scene.texte.label"));edit.setBackground(u.shape(0,u.radius,0xff5a5a68,1));u.pad(edit,15,10);u.line(edit,21.75f);
        panel.addView(edit,u.lp(Ui.MATCH,64));
        TextView avance=u.button(a.t("scene.avance"),"chevron",()->tools.setVisibility(tools.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        panel.addView(avance,u.lp(Ui.WRAP,40));u.add(panel,tools,0);
        dock=u.col();u.pad(dock,12,3,12,4);dock.setBackgroundColor(u.bg);
        root.addView(u.centered(dock,1100),u.lp(Ui.MATCH,Ui.WRAP));
        LinearLayout tailles=u.row();dock.addView(tailles,u.lp(Ui.MATCH,44));
        tailles.addView(u.small(a.t("scene.tailleCourte")),u.lp(Ui.WRAP,Ui.WRAP));u.gap(tailles,6);
        SceneLayout.Control range=SceneLayout.Control.SIZE;
        size=u.range(range.min,range.max,scale(),u.accent,n->{
            String key=SceneLayout.preference(stage.atlasMode);a.sceneSetting(key,Refs.put(Refs.object(a.db.settings,key),range.key,n));stage.updateFraming();syncSize();
        });size.setContentDescription(a.t("atlas.cadrage.taille"));
        tailles.addView(size,new LinearLayout.LayoutParams(0,u.d(44),1));
        sizeValue=u.small("");sizeValue.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);tailles.addView(sizeValue,u.lp(54,44));syncSize();
        estelleRow=u.row();dock.addView(estelleRow,u.lp(Ui.MATCH,44));
        estelleRow.addView(u.small(a.t("android.voice.estelleVolume")),u.lp(Ui.WRAP,Ui.WRAP));
        estelle=u.range(0,200,a.estelleVolume(),u.accent,a::estelleVolume);estelle.setContentDescription(a.t("android.voice.estelleVolume"));
        estelleRow.addView(estelle,new LinearLayout.LayoutParams(0,u.d(44),1));
        estelleValue=u.small("");estelleValue.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);estelleRow.addView(estelleValue,u.lp(54,44));
        actions=u.row();dock.addView(actions,u.lp(Ui.MATCH,48));
        launch=u.button("","play",true,false,()->a.launch(false));launch.setMinimumWidth(u.d(44));
        launch.setBackground(u.touch(u.fill,99,0,0));actions.addView(launch,u.lp(Ui.WRAP,48));
        stop=u.iconButton("stop",a.t("scene.arreter"),u.mutedText,20,a::stop);actions.addView(stop,u.lp(44,44));
        u.grow(actions,new View(a));
        volMinus=u.iconButton("minus",a.t("scene.volume.moins"),u.mutedText,20,()->volumeBy(-.05f));actions.addView(volMinus,u.lp(44,44));
        mute=(android.widget.ImageView)u.iconButton("volume",a.t("scene.muet"),u.mutedText,20,()->{a.muted=!a.muted;a.adjustVolume();});actions.addView(mute,u.lp(44,44));
        volPlus=u.iconButton("plus",a.t("scene.volume.plus"),u.mutedText,20,()->volumeBy(.05f));actions.addView(volPlus,u.lp(44,44));
        volumeValue=u.small("");volumeValue.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);actions.addView(volumeValue,u.lp(50,44));
        actions.addView(u.iconButton("fullscreen",a.t("scene.pleinEcran"),u.mutedText,20,a::fullscreen),u.lp(44,44));
        progressiveStatus=u.small("");progressiveStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);u.add(panel,progressiveStatus,6);
        atlasSeeks=u.row();atlasSeeks.setGravity(Gravity.CENTER_HORIZONTAL);panel.addView(atlasSeeks,u.lp(Ui.MATCH,48));
        back5=u.button("−5 s","rewind",()->a.seek(-5000));back5.setContentDescription(a.t("android.atlas.recul"));
        next5=u.button("+5 s","forward",()->a.seek(5000));next5.setContentDescription(a.t("android.atlas.avance"));
        atlasSeeks.addView(back5,u.lp(Ui.WRAP,48));u.gap(atlasSeeks,8);atlasSeeks.addView(next5,u.lp(Ui.WRAP,48));
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->layout());update();if(a.firstFrame)voice();
    }
    private TextView round(String id,String label,float delta){
        TextView r=u.button("",id,()->{a.project.speed=Math.max(.5f,Math.min(2,a.project.speed+delta));a.db.set("vitesseVoix",a.project.speed);a.adjustRate();update();});
        r.setContentDescription(label);u.pad(r,12,0);u.setIcon(r,id,20,u.accentText,0);r.setBackground(u.touch(0,99,u.violet,2));return r;
    }
    void layout(){
        float height=a.viewportHeight(),width=scroll.getWidth()/u.density;
        Configuration frame=a.getResources().getConfiguration();
        // The screen configuration, unlike content height, does not shrink above the keyboard.
        boolean portrait=SceneLayout.closePortrait(width,frame.screenHeightDp,frame.orientation==Configuration.ORIENTATION_PORTRAIT);
        int h=u.d(SceneLayout.height(Math.min(width,1100),height,stage.presenting,portrait));
        stage.closePortrait(portrait);
        if(stage.getLayoutParams().height!=h){stage.getLayoutParams().height=h;stage.requestLayout();}
        playerLabel(width);
        volumeValue.setVisibility(width>425?View.VISIBLE:View.GONE);
    }
    private int scale(){return SceneLayout.Control.SIZE.value(a.db.settings.optJSONObject(SceneLayout.preference(stage.atlasMode)),false,stage.atlasMode);}
    void syncSize(){int n=scale();size.setProgress(n);sizeValue.setText(n+" %");size.setStateDescription(n+" %");}
    private void volumeBy(float delta){a.sceneSetting("volume",Math.round(Refs.clamp(a.volume()+delta,0,1)*100)/100.);a.adjustVolume();}
    void present(boolean b){stage.present(b);for(View v:new View[]{panel,dock,toolbar})v.setVisibility(b?View.GONE:View.VISIBLE);capture.invalidate();layout();if(b)scroll.scrollTo(0,0);}
    void voice(){String name=a.voiceName();voice.setText("• "+name);syncVolume();}
    private void syncVolume(){
        int n=a.estelleVolume();estelle.setProgress(n);estelle.setStateDescription(n+" %");estelleValue.setText(n+" %");
        estelleRow.setVisibility(a.estelleSelected()?View.VISIBLE:View.GONE);
        volumeValue.setText(Math.round(a.volume()*100)+" %");
        u.enable(volMinus,a.volume()>0,.45f);u.enable(volPlus,a.volume()<1,.45f);
    }
    private void playerLabel(float width){
        boolean playing=a.reading!=null&&a.reading.playing,paused=a.reading!=null&&!playing&&!a.stopped&&!a.reading.ended;
        String label=a.t(playing?"scene.pause":paused?"scene.reprendre":"scene.lancer");
        int mode=width>425?2:width>380?1:0;
        if(mode==labelMode&&label.equals(playerKey))return;
        labelMode=mode;playerKey=label;
        launch.setText(mode>0?label:"");launch.setContentDescription(label);u.pad(launch,mode==2?16:10,0);
        u.setIcon(launch,playing?"pause":"play",20,0xffffffff,width>380?6:0);
    }
    void update(){
        boolean rendering=a.reading!=null&&a.reading.rendering();
        float s=a.project.speed;speed.setText(String.format(Locale.ROOT,"%.2fx",s));u.enable(minus,!rendering&&s>.5,.4f);u.enable(plus,!rendering&&s<2,.4f);
        if(rendering){String label=a.t(a.reading.buffering()?"android.voice.progressive.wait":"android.voice.progressive.render");
            if(!label.contentEquals(progressiveStatus.getText()))progressiveStatus.setText(label);}
        progressiveStatus.setVisibility(rendering?View.VISIBLE:View.GONE);
        boolean playing=a.reading!=null&&a.reading.playing,paused=a.reading!=null&&!playing&&!a.stopped&&!a.reading.ended;
        syncSize();syncVolume();
        u.enable(launch,!a.preparing,.5f);u.enable(stop,playing||paused||a.preparing,.5f);mute.setImageDrawable(u.iconDrawable(a.muted?"mute":"volume",20,u.mutedText));
        mute.setSelected(a.muted);mute.setContentDescription(a.t(a.muted?"scene.sonActif":"scene.muet"));
        atlasSeeks.setVisibility(stage.atlasMode?View.VISIBLE:View.GONE);
        boolean seekable=a.reading!=null&&(!a.stopped||a.reading.ended)&&!a.preparing&&!rendering;
        u.enable(back5,seekable,.5f);u.enable(next5,seekable,.5f);
        if(scroll.getWidth()>0)layout();else playerLabel(400);
    }
}
