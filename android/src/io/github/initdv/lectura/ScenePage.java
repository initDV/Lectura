package io.github.initdv.lectura;

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Editable;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Native writing and playback surface, with a landscape-first studio and the compact portrait layout. */
final class ScenePage {
    final MainActivity a;
    final Ui u;
    final Stage stage;
    final FrameLayout root;
    ScrollView scroll;
    LinearLayout panel, dock, toolbar, actions, atlasSeeks, estelleRow;
    final EditText edit;
    final TextView minus, plus, speed, voice, launch, estelleValue, volumeValue;
    final View stop, volMinus, volPlus;
    final SeekBar estelle;
    final android.widget.ImageView mute;
    final View capture;
    final TextView back5, next5, progressiveStatus;
    TextView projectTitle, formatButton, timeLabel, voiceCardButton, emotionButton, holoButton;
    LinearLayout settingsTray, settingsHeader, landscapeScenes, timelineNotice, landscapeMain, landscapeControls;
    View landscapeRail;
    FrameLayout workspace;
    private boolean landscape, trayOpen, clockScheduled;
    private int landscapeBottomInset;
    private BackgroundColorSpan activeSpan;
    private int activeStart=-1,activeEnd=-1;
    private int labelMode=-1;
    private String playerKey="";

    private final Runnable clock=new Runnable(){
        @Override public void run(){
            if(a.scene!=ScenePage.this){clockScheduled=false;return;}
            if(!a.isForeground){clockScheduled=false;return;}
            update();
            if(a.reading!=null&&a.reading.playing)a.handler.postDelayed(this,220);else clockScheduled=false;
        }
    };

    ScenePage(MainActivity a,Stage stage){
        this.a=a;u=a.ui;this.stage=stage;root=new FrameLayout(a);root.setBackgroundColor(u.bg);
        panel=u.col();panel.setBackground(u.shape(u.surface,14,u.border,1));u.pad(panel,10,8,10,8);
        TextView editorTitle=u.heading(a.t("android.studio.text"),2);u.add(panel,editorTitle,0);

        LinearLayout line=u.row();panel.addView(line,u.lp(Ui.MATCH,48));
        LinearLayout pick=u.row();line.addView(pick,new LinearLayout.LayoutParams(0,Ui.MATCH,1));
        pick.addView(u.icon("voice",20,u.mutedText),u.lp(20,20));u.gap(pick,8);
        voice=u.text("",13.6f,u.white,550);u.one(voice);u.grow(pick,voice);u.gap(pick,5);
        pick.addView(u.icon("chevron",18,u.text),u.lp(18,18));
        pick.setContentDescription(a.t("scene.voix.choisir"));u.click(pick,a::chooseVoice);
        line.addView(u.iconButton("upload",a.t("scene.voix.fichier"),u.mutedText,20,a::pickAudio),u.lp(48,48));

        edit=u.field(a.project.text,a.t("scene.texte.placeholder"),true,0,s->{a.project.text=s;a.changedText();highlightActive();});
        edit.setContentDescription(a.t("scene.texte.label"));edit.setBackground(u.shape(u.bg,u.radius,0xff5a5a68,1));u.pad(edit,12,10);u.line(edit,21.75f);
        panel.addView(edit,u.lp(Ui.MATCH,64));
        panel.addView(disabled(a.t("android.studio.replySoon"),"plus"),u.lp(Ui.MATCH,48));

        LinearLayout tools=u.col();tools.setVisibility(View.GONE);
        line=u.row();tools.addView(line,u.lp(Ui.MATCH,48));
        line.addView(u.icon("camera",20,u.mutedText),u.lp(20,20));u.gap(line,10);u.grow(line,u.p(a.t("scene.capturer")));
        capture=new View(a){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override public CharSequence getAccessibilityClassName(){return "android.widget.Switch";}
            @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setCheckable(true);info.setChecked(stage.presenting);}
            @Override protected void onDraw(Canvas c){float y=(getHeight()-u.f(30))/2;p.setColor(stage.presenting?u.fill:u.muted);
                c.drawRoundRect(0,y,u.f(54),y+u.f(30),u.f(15),u.f(15),p);p.setColor(0xffe6e6ec);c.drawCircle(u.f(stage.presenting?39:15),y+u.f(15),u.f(12),p);}
        };
        capture.setContentDescription(a.t("scene.capturer"));u.click(capture,()->a.presentation(!stage.presenting));line.addView(capture,u.lp(54,48));
        line=u.row();tools.addView(line,u.lp(Ui.MATCH,48));u.grow(line,u.p(a.t("scene.vitesseCourt")));
        minus=round("minus",a.t("scene.vitesse.moins"),-.25f);line.addView(minus,u.lp(48,48));u.gap(line,8);
        speed=u.text("",14,u.white,700);speed.setGravity(Gravity.CENTER);line.addView(speed,u.lp(48,48));u.gap(line,8);
        plus=round("plus",a.t("scene.vitesse.plus"),.25f);line.addView(plus,u.lp(48,48));
        u.add(panel,u.button(a.t("scene.avance"),"chevron",()->tools.setVisibility(tools.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE)),4);
        u.add(panel,tools,0);
        progressiveStatus=u.small("");progressiveStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);u.add(panel,progressiveStatus,4);
        atlasSeeks=u.row();atlasSeeks.setGravity(Gravity.CENTER_HORIZONTAL);panel.addView(atlasSeeks,u.lp(Ui.MATCH,48));
        back5=u.button("−5 s","rewind",()->a.seek(-5000));back5.setContentDescription(a.t("android.atlas.recul"));
        next5=u.button("+5 s","forward",()->a.seek(5000));next5.setContentDescription(a.t("android.atlas.avance"));
        atlasSeeks.addView(back5,u.lp(Ui.WRAP,48));u.gap(atlasSeeks,8);atlasSeeks.addView(next5,u.lp(Ui.WRAP,48));

        dock=u.col();u.pad(dock,12,2,12,4);dock.setBackgroundColor(u.bg);
        estelleRow=u.row();dock.addView(estelleRow,u.lp(Ui.MATCH,48));
        estelleRow.addView(u.small(a.t("android.voice.estelleVolume")),u.lp(Ui.WRAP,Ui.WRAP));
        estelle=u.range(0,200,a.estelleVolume(),u.accent,a::estelleVolume);estelle.setContentDescription(a.t("android.voice.estelleVolume"));
        estelleRow.addView(estelle,new LinearLayout.LayoutParams(0,u.d(48),1));
        estelleValue=u.small("");estelleValue.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);estelleRow.addView(estelleValue,u.lp(54,48));
        actions=u.row();dock.addView(actions,u.lp(Ui.MATCH,48));
        launch=u.button("","play",true,false,()->a.launch(false));launch.setMinimumWidth(u.d(48));u.one(launch);
        stop=u.iconButton("stop",a.t("scene.arreter"),u.mutedText,20,a::stop);
        volMinus=u.iconButton("minus",a.t("scene.volume.moins"),u.mutedText,20,()->volumeBy(-.05f));
        mute=(android.widget.ImageView)u.iconButton("volume",a.t("scene.muet"),u.mutedText,20,()->{a.muted=!a.muted;a.adjustVolume();});
        volPlus=u.iconButton("plus",a.t("scene.volume.plus"),u.mutedText,20,()->volumeBy(.05f));
        volumeValue=u.small("");volumeValue.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        actions.addView(launch,u.lp(Ui.WRAP,48));actions.addView(stop,u.lp(48,48));u.grow(actions,new View(a));
        actions.addView(volMinus,u.lp(48,48));actions.addView(mute,u.lp(48,48));actions.addView(volPlus,u.lp(48,48));
        actions.addView(volumeValue,u.lp(50,48));actions.addView(u.iconButton("fullscreen",a.t("scene.pleinEcran"),u.mutedText,20,a::fullscreen),u.lp(48,48));
        projectTitle=null;formatButton=null;timeLabel=null;
        settingsTray=makeSettingsTray();timelineNotice=makeTimelineNotice();
        landscape=landscapeForWindow();rebuild(landscape);
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->layout());
        update();resumeClock();if(a.firstFrame)voice();
    }

    private TextView round(String id,String label,float delta){
        TextView r=u.button("",id,()->{a.project.speed=Math.max(.5f,Math.min(2,a.project.speed+delta));a.db.set("vitesseVoix",a.project.speed);a.adjustRate();update();});
        r.setContentDescription(label);u.pad(r,12,0);u.setIcon(r,id,20,u.accentText,0);r.setBackground(u.touch(0,99,u.violet,2));return r;
    }

    private boolean landscapeForWindow(){
        Configuration c=a.getResources().getConfiguration();
        if(c.orientation==Configuration.ORIENTATION_LANDSCAPE)return true;
        return root.getWidth()>root.getHeight()&&root.getWidth()>u.d(640);
    }

    private static void detach(View view){
        if(view!=null&&view.getParent() instanceof ViewGroup)((ViewGroup)view.getParent()).removeView(view);
    }

    private void rebuild(boolean wide){
        landscape=wide;if(!wide)landscapeBottomInset=0;root.removeAllViews();
        for(View view:new View[]{stage,panel,dock,launch,settingsTray,timelineNotice,landscapeScenes,landscapeRail})detach(view);
        workspace=null;landscapeMain=null;landscapeScenes=null;landscapeRail=null;landscapeControls=null;
        if(wide){
            toolbar=landscapeToolbar();buildLandscape();
            root.addView(toolbar,u.fp(Ui.MATCH,54,Gravity.TOP));
            landscapeControls=u.col();landscapeControls.setElevation(u.f(3));
            landscapeControls.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->syncLandscapeSafeHeight());
            landscapeControls.addView(timelineNotice,u.lp(Ui.MATCH,30));
            dock.setLayoutParams(u.lp(Ui.MATCH,Ui.WRAP));landscapeControls.addView(dock);
            FrameLayout.LayoutParams controls=u.fp(Ui.MATCH,Ui.WRAP,Gravity.BOTTOM);controls.bottomMargin=landscapeBottomInset;
            root.addView(landscapeControls,controls);
            syncLandscapeSafeHeight();
        }else{
            LinearLayout base=u.col();root.addView(base,new FrameLayout.LayoutParams(Ui.MATCH,Ui.MATCH));
            toolbar=portraitToolbar();base.addView(toolbar,u.lp(Ui.MATCH,52));buildPortrait(base);
        }
        applyPresentationVisibility();root.requestLayout();
    }

    private LinearLayout portraitToolbar(){
        projectTitle=null;formatButton=null;timeLabel=null;
        LinearLayout bar=u.row();u.pad(bar,12,2);bar.setBackgroundColor(u.surface);
        bar.addView(u.button(a.t("nav.scene"),"present",a::framing),u.lp(Ui.WRAP,48));u.gap(bar,6);
        bar.addView(u.button(a.t("scene.parametres"),"settings",a::settingsDrawer),u.lp(Ui.WRAP,48));
        bar.addView(new android.widget.Space(a),new LinearLayout.LayoutParams(0,0,1));
        bar.addView(u.iconButton("menu",a.t("scene.menu"),u.mutedText,20,a::menu),u.lp(48,48));
        return bar;
    }

    private LinearLayout landscapeToolbar(){
        LinearLayout bar=u.row();u.pad(bar,10,2);bar.setBackgroundColor(u.surface);
        projectTitle=u.text(projectName(),15,u.white,650);u.one(projectTitle);projectTitle.setContentDescription(a.t("editeur.titreProjet"));
        bar.addView(projectTitle,new LinearLayout.LayoutParams(0,Ui.MATCH,1));u.gap(bar,4);
        formatButton=u.button(formatRatio(),"chevron",this::chooseFormat);formatButton.setMinimumWidth(u.d(58));u.pad(formatButton,8,0);
        formatButton.setContentDescription(a.t("scene.format"));bar.addView(formatButton,u.lp(Ui.WRAP,48));u.gap(bar,3);
        timeLabel=u.text("0:00 / 0:00",12.2f,u.mutedText,550);timeLabel.setGravity(Gravity.CENTER);timeLabel.setContentDescription(a.t("android.studio.active"));
        bar.addView(timeLabel,u.lp(88,48));u.gap(bar,2);
        View undo=u.iconButton("undo",a.t("android.studio.undo")+" · "+a.t("android.studio.soon"),u.mutedText,19,()->{});undo.setEnabled(false);undo.setAlpha(.42f);bar.addView(undo,u.lp(48,48));
        View redo=u.iconButton("redo",a.t("android.studio.redo")+" · "+a.t("android.studio.soon"),u.mutedText,19,()->{});redo.setEnabled(false);redo.setAlpha(.42f);bar.addView(redo,u.lp(48,48));
        u.gap(bar,2);bar.addView(u.iconButton("sliders",a.t("nav.scene"),u.mutedText,20,a::framing),u.lp(48,48));
        detach(launch);bar.addView(launch,u.lp(Ui.WRAP,48));u.gap(bar,2);
        bar.addView(u.iconButton("download",a.t("android.studio.export"),u.accentText,20,a::record),u.lp(48,48));
        bar.addView(u.iconButton("settings",a.t("android.studio.settings"),u.accentText,20,this::toggleSettings),u.lp(48,48));
        bar.setContentDescription(a.t("android.studio.title"));return bar;
    }

    private void buildPortrait(LinearLayout base){
        detach(launch);actions.addView(launch,0,u.lp(Ui.WRAP,48));
        scroll=u.scroll();scroll.setFillViewport(true);
        LinearLayout box=u.col();box.setFocusableInTouchMode(true);box.setDescendantFocusability(LinearLayout.FOCUS_BEFORE_DESCENDANTS);
        u.pad(box,SceneLayout.SIDE_PADDING,6,SceneLayout.SIDE_PADDING,10);
        stage.setLayoutParams(u.lp(Ui.MATCH,280));box.addView(stage);
        detach(panel);panel.setLayoutParams(u.lp(Ui.MATCH,Ui.WRAP));u.add(box,panel,8);
        scroll.addView(u.centered(box,1100),new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        base.addView(scroll,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        detach(dock);base.addView(u.centered(dock,1100),u.lp(Ui.MATCH,Ui.WRAP));
        estelleRow.setVisibility(a.estelleSelected()?View.VISIBLE:View.GONE);
        edit.setMinLines(2);setEditWeight(false);
    }

    private void buildLandscape(){
        workspace=new FrameLayout(a);FrameLayout.LayoutParams wp=u.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP);wp.topMargin=u.d(54);root.addView(workspace,wp);
        workspace.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->syncLandscapeSafeHeight());
        landscapeMain=u.row();landscapeMain.setGravity(Gravity.TOP);workspace.addView(landscapeMain,new FrameLayout.LayoutParams(Ui.MATCH,Ui.MATCH));
        landscapeRail=makeRail();landscapeMain.addView(landscapeRail,u.lp(68,Ui.MATCH));
        int width=Math.round(root.getWidth()/u.density);if(width<=0)width=a.getResources().getConfiguration().screenWidthDp;
        detach(panel);panel.setLayoutParams(u.lp(editorWidth(width),Ui.MATCH));
        panel.setElevation(u.f(2));landscapeMain.addView(panel);
        scroll=u.scroll();scroll.setFillViewport(true);scroll.setBackgroundColor(u.bg);
        stage.setLayoutParams(new ScrollView.LayoutParams(Ui.MATCH,Ui.MATCH));scroll.addView(stage);
        landscapeMain.addView(scroll,new LinearLayout.LayoutParams(0,Ui.MATCH,1));
        if(width>=1000){
            landscapeScenes=makeScenesPlaceholder();landscapeMain.addView(landscapeScenes,u.lp(154,Ui.MATCH));
        }
        estelleRow.setVisibility(a.estelleSelected()?View.VISIBLE:View.GONE);
        edit.setMinLines(4);setEditWeight(true);
        detach(settingsTray);FrameLayout.LayoutParams tray=new FrameLayout.LayoutParams(Ui.MATCH,u.d(148),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        tray.leftMargin=tray.rightMargin=u.d(8);tray.bottomMargin=u.d(6)+landscapeBottomInset;workspace.addView(settingsTray,tray);
        settingsTray.setVisibility(trayOpen&&!stage.presenting?View.VISIBLE:View.GONE);
    }

    boolean isLandscape(){return landscape;}

    void landscapeBottomInset(int inset){
        int next=landscape?Math.max(0,inset):0;
        if(landscapeBottomInset!=next)landscapeBottomInset=next;
        if(landscapeControls!=null&&landscapeControls.getLayoutParams() instanceof FrameLayout.LayoutParams){
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)landscapeControls.getLayoutParams();
            if(p.bottomMargin!=landscapeBottomInset){p.bottomMargin=landscapeBottomInset;landscapeControls.setLayoutParams(p);}
        }
        syncLandscapeSafeHeight();
    }

    private void syncLandscapeSafeHeight(){
        if(!landscape||landscapeMain==null)return;
        int controlsHeight=landscapeControls==null?0:landscapeControls.getHeight();
        int safeHeight=Math.max(0,landscapeMain.getHeight()-landscapeBottomInset-controlsHeight);
        if(settingsTray!=null&&settingsTray.getLayoutParams() instanceof FrameLayout.LayoutParams){
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)settingsTray.getLayoutParams();int margin=u.d(6)+landscapeBottomInset+controlsHeight;
            if(p.bottomMargin!=margin){p.bottomMargin=margin;settingsTray.setLayoutParams(p);}
        }
        for(View v:new View[]{landscapeRail,panel,landscapeScenes})if(v!=null&&v.getParent()==landscapeMain){
            ViewGroup.LayoutParams p=v.getLayoutParams();if(p.height!=safeHeight){p.height=safeHeight;v.setLayoutParams(p);}
        }
    }

    private int editorWidth(float width){
        int result=Math.max(154,Math.min(330,Math.round(width*.285f)));
        if(width<650)result=Math.max(148,Math.round(width*.30f));
        return result;
    }

    private void setEditWeight(boolean wide){
        LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)edit.getLayoutParams();
        p.height=wide?0:u.d(64);p.weight=wide?1:0;edit.setLayoutParams(p);
    }

    private View makeRail(){
        LinearLayout rail=u.col();u.pad(rail,4,6,4,6);rail.setBackgroundColor(u.surface);
        ScrollView sc=u.scroll();sc.setFillViewport(false);sc.setBackgroundColor(u.surface);
        LinearLayout list=u.col();list.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);sc.addView(list,new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        addRail(list,a.t("android.studio.person"),"smile",()->a.go("personnages"),true,false);
        addRail(list,a.t("android.studio.camera"),"camera",a::framing,true,false);
        addRail(list,a.t("android.studio.decor"),"sparkle",null,false,true);
        addRail(list,a.t("android.studio.sound"),"volume",null,false,true);
        addRail(list,a.t("android.studio.holo"),"sparkle",()->a.setAtlas(!stage.atlasMode),true,false);
        addRail(list,a.t("android.studio.plus"),"plus",a::plusMenu,true,false);
        rail.addView(sc,u.lp(Ui.MATCH,Ui.MATCH));return rail;
    }

    private void addRail(LinearLayout rail,String label,String icon,Runnable action,boolean enabled,boolean soon){
        LinearLayout item=u.col();item.setGravity(Gravity.CENTER);u.pad(item,2,3,2,3);
        item.setMinimumHeight(u.d(soon?62:54));item.setBackground(u.touch(0,10,enabled&&label.equals(a.t("android.studio.holo"))&&stage.atlasMode?u.violet:0,enabled&&label.equals(a.t("android.studio.holo"))&&stage.atlasMode?1:0));
        item.addView(u.icon(icon,18,enabled?u.text:u.mutedText),u.lp(22,22));
        TextView caption=u.text(label,10.4f,enabled?u.text:u.mutedText,550);caption.setGravity(Gravity.CENTER);u.one(caption);item.addView(caption,u.lp(Ui.MATCH,16));
        if(soon){TextView badge=u.text(a.t("android.studio.soon"),8.6f,u.mutedText,400);badge.setGravity(Gravity.CENTER);item.addView(badge,u.lp(Ui.MATCH,12));}
        item.setContentDescription(label+(soon?" · "+a.t("android.studio.soon"):""));
        if(enabled){u.click(item,action);item.setFocusable(true);}else{item.setEnabled(false);item.setAlpha(.55f);}
        u.add(rail,item,3);
    }

    private LinearLayout makeScenesPlaceholder(){
        LinearLayout aside=u.col();u.pad(aside,8,10,8,8);aside.setBackground(u.shape(u.surface,12,u.border,1));aside.setEnabled(false);
        TextView heading=u.heading(a.t("android.studio.scenesSoon"),3);u.add(aside,heading,0);
        u.add(aside,u.small(a.t("android.studio.scenesHelp")),8);
        TextView empty=disabled(a.t("android.studio.scenesSoon"),"layers");u.add(aside,empty,12);
        return aside;
    }

    private LinearLayout makeTimelineNotice(){
        LinearLayout line=u.row();line.setGravity(Gravity.CENTER_VERTICAL);u.pad(line,14,0);line.setBackgroundColor(u.surface2);line.setEnabled(false);
        TextView label=u.small(a.t("android.studio.timelineSoon"));line.addView(label,u.lp(Ui.WRAP,30));
        View rule=new View(a);rule.setBackground(u.shape(u.border,99,0,0));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,u.d(2),1);rp.leftMargin=u.d(12);rp.rightMargin=u.d(10);line.addView(rule,rp);
        TextView soon=u.small(a.t("android.studio.soon"));line.addView(soon,u.lp(Ui.WRAP,30));line.setContentDescription(a.t("android.studio.timelineSoon"));return line;
    }

    private LinearLayout makeSettingsTray(){
        LinearLayout tray=u.col();u.pad(tray,10,6,10,8);tray.setBackground(u.shape(0xf21a1b23,14,u.border,1));tray.setElevation(u.f(10));tray.setVisibility(View.GONE);
        LinearLayout header=u.row();settingsHeader=header;tray.addView(header,u.lp(Ui.MATCH,48));
        TextView title=u.text(a.t("android.studio.settings"),13.6f,u.white,650);u.grow(header,title);u.gap(header,8);
        header.addView(u.iconButton("x",a.t("commun.fermer"),u.mutedText,18,this::toggleSettings),u.lp(48,48));
        HorizontalScrollView h=new HorizontalScrollView(a);h.setHorizontalScrollBarEnabled(false);h.setFillViewport(false);h.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout cards=u.row();cards.setGravity(Gravity.CENTER_VERTICAL);h.addView(cards,new HorizontalScrollView.LayoutParams(Ui.WRAP,Ui.MATCH));
        tray.addView(h,new LinearLayout.LayoutParams(Ui.MATCH,0,1));

        LinearLayout emotion=settingCard(a.t("android.studio.emotion"));
        emotionButton=u.button(emotionLabel(),"smile",false,true,this::chooseEmotion);emotionButton.setMinimumHeight(u.d(48));u.one(emotionButton);u.pad(emotionButton,7,0);
        u.add(emotion,emotionButton,4);appendCard(cards,emotion);

        LinearLayout gesture=settingCard(a.t("android.studio.gesture"));
        LinearLayout motions=u.row();motions.setContentDescription(a.t("android.studio.intensity"));gesture.addView(motions,u.lp(Ui.MATCH,48));
        String[] ids={"calme","normal","vif"};
        for(int i=0;i<ids.length;i++){
            if(i>0)u.gap(motions,3);String id=ids[i];TextView button=u.button(a.t("reglages.mouvements."+id),null,a.project.motion.equals(id),false,()->setMotion(id));
            u.style(button,11.2f,a.project.motion.equals(id)?0xffffffff:u.text,a.project.motion.equals(id)?700:500);u.pad(button,3,0);button.setMinimumHeight(u.d(48));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,u.d(48),1);motions.addView(button,lp);
        }
        appendCard(cards,gesture);

        LinearLayout voiceCard=settingCard(a.t("android.studio.voice"));
        voiceCardButton=u.button(a.voiceName(),"voice",false,true,a::chooseVoice);voiceCardButton.setMinimumHeight(u.d(48));u.style(voiceCardButton,11.6f,u.text,500);u.pad(voiceCardButton,6,0);u.one(voiceCardButton);
        voiceCardButton.setContentDescription(a.t("scene.voix.choisir"));u.add(voiceCard,voiceCardButton,4);appendCard(cards,voiceCard);

        LinearLayout holo=settingCard(a.t("android.studio.holoCard"));
        holoButton=u.button("","sparkle",false,true,()->{a.setAtlas(!stage.atlasMode);update();});holoButton.setMinimumHeight(u.d(48));
        u.add(holo,holoButton,4);appendCard(cards,holo);

        LinearLayout camera=settingCard(a.t("android.studio.cameraCard"));
        TextView framing=u.button(a.t("android.studio.framing"),"camera",false,true,a::framing);framing.setMinimumHeight(u.d(48));u.style(framing,12.2f,u.text,550);u.pad(framing,6,0);
        u.add(camera,framing,4);appendCard(cards,camera);

        LinearLayout subtitles=settingCard(a.t("android.studio.subtitles"));
        u.add(subtitles,disabled(a.t("android.studio.soon"),"captions"),4);appendCard(cards,subtitles);
        return tray;
    }

    private LinearLayout settingCard(String title){
        LinearLayout card=u.col();u.pad(card,7,4,7,4);card.setBackground(u.shape(u.surface2,10,u.border,1));
        TextView heading=u.text(title,12.4f,u.mutedText,600);u.one(heading);card.addView(heading,u.lp(Ui.MATCH,16));
        card.setAccessibilityPaneTitle(title);return card;
    }

    private void appendCard(LinearLayout row,LinearLayout card){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(u.d(188),Ui.MATCH);row.addView(card,lp);u.gap(row,8);
    }

    private TextView disabled(String label,String icon){
        TextView view=u.button(label,"clock",false,true,()->{});view.setEnabled(false);view.setAlpha(.55f);view.setMinimumHeight(u.d(48));
        view.setContentDescription(label+" · "+a.t("android.studio.soon"));return view;
    }

    private void toggleSettings(){
        if(!landscape){a.settingsDrawer();return;}
        trayOpen=!trayOpen;if(settingsTray!=null)settingsTray.setVisibility(trayOpen&&!stage.presenting?View.VISIBLE:View.GONE);
    }

    private void chooseFormat(){
        String[] ratios={"9:16","1:1","16:9"};String[] names=a.db.locale().equals("en")?
            new String[]{"Portrait 9:16 (TikTok)",a.t("android.studio.formatSquare"),"Landscape 16:9 (YouTube)"}:
            new String[]{"Vertical 9:16 (TikTok)",a.t("android.studio.formatSquare"),"Paysage 16:9 (YouTube)"};
        List<String> options=List.of(names);String current=formatRatio();int selected=current.equals("1:1")?1:current.equals("16:9")?2:0;
        a.choose(a.t("scene.format"),options,selected,i->{a.db.set("formatVideo",ratios[i]);update();});
    }

    private String formatRatio(){
        String ratio=a.db.settings.optString("formatVideo","9:16");return ratio.equals("16:9")||ratio.equals("1:1")?ratio:"9:16";
    }

    private String projectName(){return a.project.title.isEmpty()?a.t("editeur.sansTitre"):a.project.title;}

    private String emotionLabel(){return a.t(a.forced.isEmpty()?"expr.auto":"expr."+a.forced);}

    private void chooseEmotion(){
        List<String> ids=new ArrayList<>(),names=new ArrayList<>();ids.add("");names.add(a.t("android.studio.auto"));
        a.refs.expressions().keys().forEachRemaining(id->{if(!id.equals("neutre")){ids.add(id);names.add(a.t("expr."+id));}});
        int selected=Math.max(0,ids.indexOf(a.forced));
        a.choose(a.t("android.studio.emotion"),names,selected,i->{a.forced=ids.get(i);stage.refresh();update();});
    }

    private void setMotion(String motion){
        a.project.motion=motion;a.stage.updateMotion();a.draft();update();
    }

    private void applyPresentationVisibility(){
        boolean hide=stage.presenting;
        for(View view:new View[]{toolbar,panel,dock,landscapeRail,landscapeScenes,timelineNotice,settingsTray})
            if(view!=null)view.setVisibility(hide?View.GONE:View.VISIBLE);
        if(settingsTray!=null&&(!trayOpen||hide))settingsTray.setVisibility(View.GONE);
        if(!hide&&settingsTray!=null&&landscape&&trayOpen)settingsTray.setVisibility(View.VISIBLE);
        if(!hide&&estelleRow!=null)estelleRow.setVisibility(a.estelleSelected()?View.VISIBLE:View.GONE);
    }

    void layout(){
        if(root.getWidth()<=0)return;
        boolean wide=landscapeForWindow();
        if(wide!=landscape){rebuild(wide);a.root.requestApplyInsets();return;}
        float width=(scroll==null?root.getWidth():scroll.getWidth())/u.density,height=a.viewportHeight();
        Configuration frame=a.getResources().getConfiguration();
        boolean portrait=SceneLayout.closePortrait(width,frame.screenHeightDp,frame.orientation==Configuration.ORIENTATION_PORTRAIT);
        stage.closePortrait(portrait);
        if(landscape){
            int wanted=editorWidth(root.getWidth()/u.density);LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)panel.getLayoutParams();
            if(p.width!=u.d(wanted)){p.width=u.d(wanted);panel.setLayoutParams(p);}
            boolean needScenes=root.getWidth()/u.density>=1000;
            if(needScenes&&landscapeScenes==null&&landscapeMain!=null){landscapeScenes=makeScenesPlaceholder();landscapeMain.addView(landscapeScenes,u.lp(154,Ui.MATCH));}
            else if(!needScenes&&landscapeScenes!=null){detach(landscapeScenes);landscapeScenes=null;}
        }
        if(!landscape&&stage.getLayoutParams()!=null){
            int h=u.d(SceneLayout.height(Math.min(width,1100),height,stage.presenting,portrait));
            if(stage.getLayoutParams().height!=h){stage.getLayoutParams().height=h;stage.requestLayout();}
        }else if(landscape&&stage.getLayoutParams()!=null&&stage.getLayoutParams().height!=Ui.MATCH){
            stage.getLayoutParams().height=Ui.MATCH;stage.requestLayout();
        }
        syncLandscapeSafeHeight();playerLabel(width);updateChrome();
        if(settingsTray!=null&&workspace!=null&&workspace.getHeight()>0){
            int h=Math.max(u.d(140),Math.min(u.d(156),Math.round(workspace.getHeight()*.33f)));
            FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)settingsTray.getLayoutParams();
            if(lp.height!=h){lp.height=h;settingsTray.setLayoutParams(lp);}
        }
    }

    private void updateChrome(){
        if(projectTitle!=null)projectTitle.setText(projectName());
        if(formatButton!=null){formatButton.setText(formatRatio());formatButton.setContentDescription(a.t("scene.format")+" · "+formatRatio());}
        if(timeLabel!=null){
            Reading r=a.reading;long now=r==null?0:Math.max(0,(long)r.time());
            long duration=r==null?Script.estimate(a.project.text,a.project.speed,a.project.cps):Math.max(0,(long)r.duration);
            timeLabel.setText(Refs.time(now)+" / "+Refs.time(duration));
            timeLabel.setContentDescription(a.t("android.studio.active")+" · "+Refs.time(now)+" / "+Refs.time(duration));
        }
        if(emotionButton!=null){emotionButton.setText(emotionLabel());emotionButton.setContentDescription(a.t("android.studio.emotion")+" · "+emotionLabel());}
        if(voiceCardButton!=null){voiceCardButton.setText(a.voiceName());voiceCardButton.setContentDescription(a.t("scene.voix.choisir")+" · "+a.voiceName());}
        if(holoButton!=null){boolean on=stage.atlasMode;holoButton.setText(a.t(on?"commun.oui":"commun.non"));holoButton.setSelected(on);holoButton.setBackground(u.touch(on?u.fill:u.surface2,12,on?u.violet:u.border,1));
            u.setIcon(holoButton,"sparkle",18,on?0xffffffff:u.text,6);holoButton.setContentDescription(a.t("android.studio.holoCard")+" · "+a.t(on?"commun.oui":"commun.non"));}
    }

    void resumeClock(){
        if(!clockScheduled&&a.scene==this&&a.isForeground&&a.reading!=null&&a.reading.playing){
            clockScheduled=true;a.handler.post(clock);
        }
    }

    private void highlightActive(){
        Editable text=edit.getText();Reading r=a.reading;
        int start=-1,end=-1;
        if(r!=null&&r.text.equals(a.project.text)&&!r.ended&&!r.rendering()&&text.length()>0){
            int cursor=(int)r.chars(r.time());Script.Segment active=r.timeline.segment(cursor);
            if(active!=null&&active.type==Script.SPOKEN){
                start=Math.max(0,Math.min(text.length(),active.start));end=Math.max(start,Math.min(text.length(),active.end));
                if(end<=start)start=end=-1;
            }
        }
        if(start==activeStart&&end==activeEnd&&activeSpan!=null
            &&text.getSpanStart(activeSpan)==start&&text.getSpanEnd(activeSpan)==end)return;
        if(activeSpan!=null&&text.getSpanStart(activeSpan)>=0)text.removeSpan(activeSpan);
        activeSpan=null;activeStart=activeEnd=-1;
        if(start>=0){
            activeSpan=new BackgroundColorSpan(0x705c49df);activeStart=start;activeEnd=end;
            text.setSpan(activeSpan,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private void volumeBy(float delta){a.sceneSetting("volume",Math.round(Refs.clamp(a.volume()+delta,0,1)*100)/100.);a.adjustVolume();}

    void present(boolean b){
        stage.present(b);trayOpen=b?false:trayOpen;applyPresentationVisibility();capture.invalidate();layout();
        if(b&&scroll!=null)scroll.scrollTo(0,0);
    }

    void voice(){
        String name=a.voiceName();voice.setText("• "+name);if(voiceCardButton!=null)voiceCardButton.setText(name);syncVolume();updateChrome();
    }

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
        labelMode=mode;playerKey=label;launch.setText(mode>0?label:"");launch.setContentDescription(label);u.pad(launch,mode==2?12:8,0);
        u.setIcon(launch,playing?"pause":"play",20,0xffffffff,width>380?5:0);
    }

    void update(){
        if(a.reading!=null&&a.reading.playing)resumeClock();
        boolean rendering=a.reading!=null&&a.reading.rendering();float s=a.project.speed;
        speed.setText(String.format(Locale.ROOT,"%.2fx",s));u.enable(minus,!rendering&&s>.5f,.4f);u.enable(plus,!rendering&&s<2,.4f);
        if(rendering){String label=a.t(a.reading.buffering()?"android.voice.progressive.wait":"android.voice.progressive.render");
            if(!label.contentEquals(progressiveStatus.getText()))progressiveStatus.setText(label);}
        progressiveStatus.setVisibility(rendering?View.VISIBLE:View.GONE);
        boolean playing=a.reading!=null&&a.reading.playing,paused=a.reading!=null&&!playing&&!a.stopped&&!a.reading.ended;
        syncVolume();u.enable(launch,!a.preparing,.5f);u.enable(stop,playing||paused||a.preparing,.5f);
        mute.setImageDrawable(u.iconDrawable(a.muted?"mute":"volume",20,u.mutedText));mute.setSelected(a.muted);
        mute.setContentDescription(a.t(a.muted?"scene.sonActif":"scene.muet"));
        atlasSeeks.setVisibility(stage.atlasMode?View.VISIBLE:View.GONE);
        boolean seekable=a.reading!=null&&(!a.stopped||a.reading.ended)&&!a.preparing&&!rendering;
        u.enable(back5,seekable,.5f);u.enable(next5,seekable,.5f);
        highlightActive();updateChrome();
        if(scroll!=null&&scroll.getWidth()>0)layout();else playerLabel(400);
    }
}
