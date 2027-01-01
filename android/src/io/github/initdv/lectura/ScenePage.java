package io.github.initdv.lectura;

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.Editable;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** Native writing and playback surface, with a landscape-first studio and the compact portrait layout. */
final class ScenePage {
    private static final int TAB_TEXT=0,TAB_PERSON=1,TAB_CAMERA=2,TAB_DECOR=3,TAB_HOLO=4,TAB_PROJECT=5,TAB_MORE=6,TAB_EXPORT=7,TAB_CERVEAU=8,TAB_APP=9;
    /** Largeur de la colonne d’icônes en dp : chaque cible fait 48 dp de haut et de large, libellé sous l’icône. */
    private static final int RAIL_DP=62;
    /** Ordre visuel de la colonne ; Plus est ajouté en bas à part. */
    private static final int[] RAIL_ORDER={TAB_PROJECT,TAB_PERSON,TAB_DECOR,TAB_TEXT,TAB_CAMERA,TAB_EXPORT,TAB_MORE,TAB_HOLO,TAB_APP};
    private static final int TIMELINE_HEIGHT=56,TIMELINE_GAP=4;
    private static final String[] TAB_KEYS={"text","person","camera","decor","holo","project","settings","export","cerveau","app"};
    private static final String[] TAB_ICONS={"captions","smile","camera","image","hologram","folder","settings","download","cerveau","sparkle"};

    final MainActivity a;
    final Ui u;
    final Stage stage;
    final FrameLayout root;
    ScrollView scroll;
    LinearLayout panel,dock,toolbar,actions,atlasSeeks,estelleRow,portraitTools,rail,textBody;
    final EditText edit;
    final TextView voice,launch,estelleValue,volumeValue;
    final View stop,volMinus,volPlus;
    View timelineStop;
    final SeekBar estelle;
    final android.widget.ImageView mute;
    final View capture;
    final TextView back5,next5,progressiveStatus;
    TextView projectTitle,formatButton,timeLabel,durationLabel,emotionButton;
    TextView[] formatOptions=new TextView[3];
    /** Texte de la scène dans Projet : même donnée que le champ du menu Texte. */
    EditText projectText;TextView sceneCount,editCount;private boolean syncingSceneText;
    SeekBar projectVolumeSeek,projectSpeedSeek;TextView projectVolumeValue,projectSpeedValue;
    View projectExportButton;
    LinearLayout landscapePanel,landscapeMain,timelineBar;
    FrameLayout workspace,panelContent;
    View zoomOutButton,zoomInButton,skipBackButton,skipForwardButton;
    TextView panelLeftButton,panelRightButton;
    TextView presentationButton;
    TextView soundSettingsButton,holoPageButton,zoomValue,characterButton,landscapeProgressiveStatus;
    HoloAtlasPanel holoAtlas;
    android.widget.Switch startPresentationSwitch;
    /** Mode face caméra : interrupteur et boutons Buste / Visage / Réinitialiser, présents sur les pages Caméra et Export. */
    private final java.util.List<android.widget.Switch> faceSwitches=new java.util.ArrayList<>();
    private final java.util.List<TextView> faceButtons=new java.util.ArrayList<>();
    TextView[] studioTabs=new TextView[10];
    View[] studioPages=new View[10];
    SeekBar timelineSeek,lightingSeek,cameraZoom;
    TextView lightingLabel,cameraZoomLabel;
    private final List<EmotionChoice> emotionChoices=new ArrayList<>();
    private boolean landscape,clockScheduled,seekingTimeline;
    private int landscapeBottomInset,activeTab=TAB_PROJECT; // Ouverture sur Projet.
    private BackgroundColorSpan activeSpan;
    private int activeStart=-1,activeEnd=-1;
    private int labelMode=-1;
    private String playerKey="";
    TextView previewNotice;
    private final Runnable hidePreviewNotice;

    private final Runnable clock=new Runnable(){
        @Override public void run(){
            if(a.scene!=ScenePage.this){clockScheduled=false;return;}
            if(!a.isForeground){clockScheduled=false;return;}
            update();
            if(a.reading!=null&&a.reading.playing)a.handler.postDelayed(this,220);else clockScheduled=false;
        }
    };

    ScenePage(MainActivity a,Stage stage){
        this.a=a;u=a.ui;this.stage=stage;
        hidePreviewNotice=()->{
            if(a.scene!=ScenePage.this||previewNotice==null)return;
            previewNotice.animate().alpha(0).setDuration(300).withEndAction(()->{
                if(previewNotice!=null)previewNotice.setVisibility(View.GONE);
            }).start();
        };
        root=new FrameLayout(a);root.setBackgroundColor(u.bg);
        panel=u.col();panel.setBackground(u.shape(u.surface,14,u.border,1));u.pad(panel,10,8,10,8);
        TextView editorTitle=u.heading(a.t("android.studio.text"),2);u.add(panel,editorTitle,0);

        LinearLayout line=u.row();panel.addView(line,u.lp(Ui.MATCH,48));
        LinearLayout pick=u.row();line.addView(pick,new LinearLayout.LayoutParams(0,Ui.MATCH,1));
        pick.addView(u.icon("voice",20,u.mutedText),u.lp(20,20));u.gap(pick,8);
        voice=u.text("",13.6f,u.white,550);u.one(voice);u.grow(pick,voice);u.gap(pick,5);
        pick.addView(u.icon("chevron",18,u.text),u.lp(18,18));
        pick.setContentDescription(a.t("scene.voix.choisir"));u.click(pick,a::chooseVoice);
        line.addView(u.iconButton("upload",a.t("scene.voix.fichier"),u.mutedText,20,a::pickAudio),u.lp(48,48));

        edit=u.field(a.project.text,a.t("scene.texte.placeholder"),true,0,s->setSceneText(s,null));
        edit.setContentDescription(a.t("scene.texte.label"));edit.setMinLines(5);edit.setGravity(Gravity.TOP|Gravity.START);u.line(edit,21.75f);
        // Carte « Texte de la scène », comme dans Projet : même titre, même zone, mêmes boutons et même aide.
        LinearLayout textCard=u.card();
        u.add(panel,textCard,0);
        textCard.addView(cardHeading(a.t("android.studio.sceneText")),u.lp(Ui.MATCH,Ui.WRAP));
        u.add(textCard,edit,6);
        LinearLayout editRow=u.row();
        editCount=u.text("",10.4f,u.mutedText,550);
        editRow.addView(editCount,new LinearLayout.LayoutParams(0,Ui.WRAP,1));
        TextView editPaste=u.button(a.t("android.studio.paste"),null,false,true,this::pasteSceneText);u.one(editPaste);editPaste.setMinimumHeight(u.d(48));
        TextView editClear=u.button(a.t("android.studio.clear"),null,false,true,()->setSceneText("",null));u.one(editClear);editClear.setMinimumHeight(u.d(48));
        editRow.addView(editPaste,u.lp(Ui.WRAP,48));u.gap(editRow,6);editRow.addView(editClear,u.lp(Ui.WRAP,48));
        u.add(textCard,editRow,6);
                editCount.setText(a.project.text.length()+" "+a.t("android.studio.characters"));
        panel.addView(disabled(a.t("android.studio.replySoon"),"plus"),u.lp(Ui.MATCH,48));

        LinearLayout tools=u.col();portraitTools=tools;tools.setVisibility(View.GONE);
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

        buildLandscapePanel();buildRail();makePreviewNotice();
        landscape=landscapeForWindow();rebuild(landscape);
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->layout());
        update();resumeClock();if(a.firstFrame)voice();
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
        landscape=wide;if(!wide)landscapeBottomInset=0;
        root.removeAllViews();
        detach(stage);detach(scroll);detach(panel);detach(dock);detach(launch);detach(mute);detach(rail);detach(landscapePanel);detach(timelineBar);
        workspace=null;landscapeMain=null;scroll=null;toolbar=null;
        if(wide)buildLandscape();
        else{
            LinearLayout base=u.col();root.addView(base,new FrameLayout.LayoutParams(Ui.MATCH,Ui.MATCH));
            toolbar=portraitToolbar();base.addView(toolbar,u.lp(Ui.MATCH,52));buildPortrait(base);
        }
        applyPresentationVisibility();root.requestLayout();
    }

    private LinearLayout portraitToolbar(){
        timeLabel=null;
        LinearLayout bar=u.row();u.pad(bar,12,2);bar.setBackgroundColor(u.surface);
        bar.addView(u.button(a.t("scene.reglages"),"present",a::framing),u.lp(Ui.WRAP,48));u.gap(bar,6);
        bar.addView(u.button(a.t("scene.parametres"),"settings",a::settingsDrawer),u.lp(Ui.WRAP,48));
        bar.addView(new android.widget.Space(a),new LinearLayout.LayoutParams(0,0,1));
        bar.addView(u.iconButton("menu",a.t("scene.menu"),u.mutedText,20,a::menu),u.lp(48,48));
        return bar;
    }

    private void buildPortrait(LinearLayout base){
        detach(landscapePanel);ensurePortraitEditor();ensurePortraitPlayerControls();
        detach(launch);actions.addView(launch,0,u.lp(Ui.WRAP,48));
        if(actions.indexOfChild(stop)<0){detach(stop);actions.addView(stop,Math.min(1,actions.getChildCount()),u.lp(48,48));}
        if(actions.indexOfChild(mute)<0){int index=actions.indexOfChild(volPlus);actions.addView(mute,Math.max(0,index),u.lp(48,48));}
        scroll=u.scroll();scroll.setFillViewport(true);
        LinearLayout box=u.col();box.setFocusableInTouchMode(true);box.setDescendantFocusability(LinearLayout.FOCUS_BEFORE_DESCENDANTS);
        u.pad(box,SceneLayout.SIDE_PADDING,6,SceneLayout.SIDE_PADDING,10);
        stage.setLayoutParams(u.lp(Ui.MATCH,280));box.addView(stage);
        panel.setLayoutParams(u.lp(Ui.MATCH,Ui.WRAP));u.add(box,panel,8);
        scroll.addView(u.centered(box,1100),new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        base.addView(scroll,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        base.addView(u.centered(dock,1100),u.lp(Ui.MATCH,Ui.WRAP));
        estelleRow.setVisibility(a.estelleSelected()?View.VISIBLE:View.GONE);
        edit.setMinLines(2);edit.setLayoutParams(u.lp(Ui.MATCH,64));
    }

    private void ensurePortraitEditor(){
        if(edit.getParent()!=panel){
            detach(edit);edit.setLayoutParams(u.lp(Ui.MATCH,64));
            panel.addView(edit,Math.min(2,panel.getChildCount()),u.lp(Ui.MATCH,64));
        }
    }

    private void ensurePortraitPlayerControls(){
        if(launch.getParent()!=actions)detach(launch);
        if(mute.getParent()!=actions)detach(mute);
    }

    private void buildLandscape(){
        toolbar=null;
        workspace=new FrameLayout(a);
        FrameLayout.LayoutParams wp=u.fp(Ui.MATCH,Ui.MATCH,Gravity.TOP);wp.bottomMargin=landscapeBottomInset;
        root.addView(workspace,wp);
        workspace.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->syncLandscapeSafeHeight());
        landscapeMain=u.row();landscapeMain.setGravity(Gravity.TOP);
        workspace.addView(landscapeMain,new FrameLayout.LayoutParams(Ui.MATCH,Ui.MATCH,Gravity.TOP));
        landscapePanel.setElevation(u.f(2));rail.setElevation(u.f(2));
        scroll=u.scroll();scroll.setFillViewport(true);scroll.setBackgroundColor(u.bg);scroll.setClipToPadding(false);
        stage.setLayoutParams(new ScrollView.LayoutParams(Ui.MATCH,Ui.MATCH));scroll.addView(stage);
        selectStudioTab(activeTab);
        reorderLandscape();
        timelineBar=makeTimelineBar();
        FrameLayout.LayoutParams controls=u.fp(Ui.MATCH,TIMELINE_HEIGHT,Gravity.BOTTOM|Gravity.LEFT);
        controls.bottomMargin=u.d(TIMELINE_GAP);workspace.addView(timelineBar,controls);
        syncLandscapeSafeHeight();syncNoticePosition();
    }

    private LinearLayout makeTimelineBar(){
        LinearLayout bar=u.row();bar.setGravity(Gravity.CENTER_VERTICAL);u.pad(bar,8,3,8,3);
        bar.setBackground(u.shape(0xf21a1b23,8,u.border,1));
        detach(launch);launch.setMinimumWidth(u.d(64));bar.addView(launch,u.lp(Ui.WRAP,48));u.gap(bar,4);
        timelineStop=u.button(a.t("scene.arreter"),"stop",false,true,a::stop);timelineStop.setContentDescription(a.t("scene.arreter"));
        u.style((TextView)timelineStop,12.5f,u.text,550);u.pad(timelineStop,8,0);u.one((TextView)timelineStop);
        bar.addView(timelineStop,u.lp(Ui.WRAP,48));u.gap(bar,4);
        skipBackButton=u.button("−5 s",null,false,true,()->a.seek(-5000));skipBackButton.setContentDescription(a.t("android.studio.skipBack"));
        u.style((TextView)skipBackButton,12.5f,u.text,550);u.pad((TextView)skipBackButton,8,0);
        bar.addView(skipBackButton,u.lp(Ui.WRAP,48));u.gap(bar,4);
        timeLabel=u.text("0:00 / 0:00",11.8f,u.mutedText,550);u.one(timeLabel);timeLabel.setGravity(Gravity.CENTER);
        timeLabel.setContentDescription(a.t("android.studio.active"));bar.addView(timeLabel,u.lp(84,48));u.gap(bar,4);
        timelineSeek=u.range(0,1000,0,u.accent,value->{});timelineSeek.setContentDescription(a.t("android.studio.timeline"));
        timelineSeek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);bar.addView(timelineSeek,new LinearLayout.LayoutParams(0,u.d(48),1));
        timelineSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onStartTrackingTouch(SeekBar seekBar){seekingTimeline=true;}
            @Override public void onStopTrackingTouch(SeekBar seekBar){seekingTimeline=false;if(a.scene==ScenePage.this)a.playState();}
            @Override public void onProgressChanged(SeekBar seekBar,int value,boolean fromUser){if(fromUser)seekTimeline(value);}
        });
        u.gap(bar,4);skipForwardButton=u.button("+5 s",null,false,true,()->a.seek(5000));
        skipForwardButton.setContentDescription(a.t("android.studio.skipForward"));
        u.style((TextView)skipForwardButton,12.5f,u.text,550);u.pad((TextView)skipForwardButton,8,0);
        bar.addView(skipForwardButton,u.lp(Ui.WRAP,48));u.gap(bar,6);
        detach(mute);bar.addView(mute,u.lp(48,48));u.gap(bar,4);  // Muet : en paysage, il est dans la barre de lecture (plus de page Son).
        projectExportButton=u.button(a.t("android.studio.exportShort"),"download",true,false,a::record);
        u.style((TextView)projectExportButton,12.2f,0xffffffff,700);u.pad((TextView)projectExportButton,10,0);
        projectExportButton.setMinimumHeight(u.d(48));projectExportButton.setContentDescription(a.t("android.studio.export"));
        bar.addView(projectExportButton,u.lp(Ui.WRAP,Ui.WRAP));
        return bar;
    }

    private void seekTimeline(int progress){
        Reading r=a.reading;if(r==null||r.rendering())return;
        double duration=Math.max(1,r.duration);if(r.ended)a.stopped=false;
        r.seek(duration*progress/1000d);a.exports.mark(true);
    }

    private void buildLandscapePanel(){
        landscapePanel=u.col();landscapePanel.setBackground(u.shape(u.surface,10,u.border,1));u.pad(landscapePanel,8,6,8,6);
        // Une seule zone : l’icône touchée remplace tout le contenu. Projet ne défile pas ; les autres pages défilent.
        panelContent=new FrameLayout(a);panelContent.setBackgroundColor(u.bg);
        landscapePanel.addView(panelContent,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        landscapeProgressiveStatus=u.small("");landscapeProgressiveStatus.setMaxLines(2);
        landscapeProgressiveStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);landscapeProgressiveStatus.setVisibility(View.GONE);
        u.add(landscapePanel,landscapeProgressiveStatus,2);

        studioPages[TAB_PROJECT]=buildProjectPage();
        textBody=pageBody();pageTitle(textBody,a.t("android.studio.text"));
        addRow(textBody,pageButton(a.t("editeur.importerTexte"),"upload",a::importText),48,6);
        embedSettings(textBody,"texte");
        studioPages[TAB_TEXT]=pageScroll(textBody);
        studioPages[TAB_PERSON]=buildPersonPage();
        studioPages[TAB_CAMERA]=buildCameraPage();
        studioPages[TAB_DECOR]=buildDecorPage();
        studioPages[TAB_MORE]=buildMorePage();
        studioPages[TAB_EXPORT]=buildExportPage();
        studioPages[TAB_HOLO]=buildHoloPage();
    }

    /** Colonne d’icônes étroite : une icône par rubrique, sans texte visible ; Plus reste en bas. */
    private void buildRail(){
        rail=u.col();rail.setBackground(u.shape(u.surface,10,u.border,1));u.pad(rail,4,6,4,6);
        LinearLayout column=u.col();
        for(int i=0;i<RAIL_ORDER.length;i++)addRailTab(column,RAIL_ORDER[i],i>0);
        ScrollView list=u.scroll();list.setFillViewport(true);list.addView(column,new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));
        rail.addView(list,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        syncStudioTabs(activeTab);
        syncFormatControls();updateProjectSummary();
    }

    private void addRailTab(LinearLayout parent,int index,boolean gap){
        TextView button=u.button(a.t("android.studio.rail."+TAB_KEYS[index]),null,false,true,()->selectStudioTab(index));
        u.pad(button,2,4);button.setMinHeight(u.d(56));button.setMinimumWidth(u.d(48));button.setGravity(Gravity.CENTER);
        button.setMaxLines(1);button.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,9.5f);button.setCompoundDrawablePadding(u.d(2));
        button.setContentDescription(a.t("android.studio."+TAB_KEYS[index]));
        LinearLayout.LayoutParams lp=u.lp(Ui.MATCH,48);if(gap)lp.topMargin=u.d(4);
        parent.addView(button,lp);studioTabs[index]=button;
    }

    /** Bouton de page du studio, 48 dp, sur une ligne. */
    private TextView pageButton(String label,String icon,Runnable action){
        TextView b=u.button(label,icon,false,true,action);b.setMinimumHeight(u.d(48));return b;
    }
    /** Cartes Réglages intégrées dans une page du studio (Texte : terminal et mots ; Décor : couleurs). */
    private void embedSettings(LinearLayout body,String section){
        LinearLayout holder=u.col();body.addView(holder,u.lp(Ui.MATCH,Ui.WRAP));new Screens(a,holder,section);
    }

    private void addRow(LinearLayout body,View view,float height,float top){
        LinearLayout.LayoutParams lp=u.lp(Ui.MATCH,height);lp.topMargin=u.d(top);body.addView(view,lp);
    }

    private void pageTitle(LinearLayout body,String name){u.add(body,u.heading(name,2),0);}

    /** Panneau Projet, sans défilement : zone de texte en haut, qui prend la place disponible ; le reste en bas. */
    private View buildProjectPage(){
        LinearLayout body=u.col();u.pad(body,4,6,4,6);pageTitle(body,a.t("android.studio.project"));
        // Zone de texte : même donnée que le menu Texte. Elle occupe tout l’espace du haut, 5 lignes au minimum ; le texte défile dedans si besoin.
        LinearLayout textCard=compactCard();
        projectText=u.field(a.project.text,a.t("scene.texte.placeholder"),true,0,s->setSceneText(s,projectText));
        projectText.setMinLines(5);projectText.setGravity(Gravity.TOP|Gravity.START);
        textCard.addView(projectText,new LinearLayout.LayoutParams(Ui.MATCH,0,1));
        LinearLayout textButtons=u.row();
        TextView paste=u.button(a.t("android.studio.paste"),null,false,true,this::pasteSceneText);u.one(paste);paste.setMinimumHeight(u.d(48));
        TextView clear=u.button(a.t("android.studio.clear"),null,false,true,()->setSceneText("",null));u.one(clear);clear.setMinimumHeight(u.d(48));
        textButtons.addView(paste,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(textButtons,6);textButtons.addView(clear,new LinearLayout.LayoutParams(0,u.d(48),1));
        u.add(textCard,textButtons,4);
        LinearLayout.LayoutParams cardLp=new LinearLayout.LayoutParams(Ui.MATCH,0,1);cardLp.topMargin=u.d(6);
        body.addView(textCard,cardLp);

        // Bas du panneau : titre, format, durée, volume et vitesse, puis Lire et Enregistrer la vidéo.
        projectTitle=u.field(a.project.title,a.t("editeur.sansTitre"),false,200,value->{a.project.title=value;a.draft();});
        projectTitle.setContentDescription(a.t("editeur.titreProjet"));u.style(projectTitle,13.4f,u.white,550);u.one(projectTitle);
        addRow(body,projectTitle,44,6);
        LinearLayout formats=u.row();formats.setBackground(u.shape(u.surface2,7,u.border,1));u.pad(formats,2,1);
        String[] ratios={"16:9","9:16","1:1"};
        for(int i=0;i<ratios.length;i++){
            String ratio=ratios[i];TextView option=u.button(ratio,null,false,true,()->selectFormat(ratio));
            u.style(option,12.6f,u.text,600);u.pad(option,2,0);option.setMaxLines(1);option.setMinimumHeight(u.d(48));
            option.setContentDescription(a.t("scene.format")+" · "+ratio);
            formats.addView(option,new LinearLayout.LayoutParams(0,u.d(48),1));formatOptions[i]=option;
        }
        addRow(body,formats,52,6);  // 2 px de rembourrage : la ligne doit dépasser le bouton de 48 px
        durationLabel=u.text("",12.4f,u.mutedText,550);u.one(durationLabel);durationLabel.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        addRow(body,durationLabel,20,6);
        projectVolumeValue=u.text("",11.6f,u.mutedText,550);
        projectVolumeSeek=u.range(0,100,Math.round(a.volume()*100),u.accent,value->{a.sceneSetting("volume",value/100.0);a.adjustVolume();update();});
        projectVolumeSeek.setContentDescription(a.t("scene.volume"));
        addRow(body,barRow("volume",projectVolumeSeek,projectVolumeValue),36,6);
        projectSpeedValue=u.text("",11.6f,u.mutedText,550);
        projectSpeedSeek=u.range(50,200,Math.round(a.project.speed*100),u.accent,value->{a.project.speed=Refs.clamp(value/100f,.5f,2f);a.db.set("vitesseVoix",a.project.speed);a.adjustRate();update();});
        projectSpeedSeek.setContentDescription(a.t("voix.vitesse"));
        addRow(body,barRow("gauge",projectSpeedSeek,projectSpeedValue),36,6);
        LinearLayout actions=u.row();
        TextView read=u.button(a.t("android.studio.read"),"play",false,false,()->a.launch(false));read.setMinimumHeight(u.d(48));
        TextView record=u.button(a.t("android.studio.recordShort"),"download",true,false,a::record);record.setMinimumHeight(u.d(48));
        actions.addView(read,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(actions,6);
        actions.addView(record,new LinearLayout.LayoutParams(0,u.d(48),1));
        addRow(body,actions,48,6);
        return body;
    }

    /** Icône, curseur et valeur sur une ligne. */
    private LinearLayout barRow(String icon,SeekBar bar,TextView value){
        LinearLayout row=u.row();
        row.addView(u.icon(icon,18,u.mutedText),u.lp(18,18));u.gap(row,6);
        row.addView(bar,new LinearLayout.LayoutParams(0,u.d(36),1));
        value.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);u.one(value);
        row.addView(value,u.lp(50,36));
        return row;
    }

    /** Volume et vitesse du panneau Projet, alignés sur les réglages de la scène. */
    private void syncProjectBars(boolean rendering){
        if(projectSpeedSeek!=null){
            int n=Math.round(a.project.speed*100);if(projectSpeedSeek.getProgress()!=n)projectSpeedSeek.setProgress(n);
            projectSpeedSeek.setEnabled(!rendering);projectSpeedValue.setText(String.format(Locale.ROOT,"%.2fx",a.project.speed));
        }
        if(projectVolumeSeek!=null){
            int n=Math.round(a.volume()*100);if(projectVolumeSeek.getProgress()!=n)projectVolumeSeek.setProgress(n);
            projectVolumeValue.setText(n+" %");
        }
    }

    /** Carte compacte : bord fin et marges réduites. */
    private LinearLayout compactCard(){
        LinearLayout card=u.col();card.setBackground(u.shape(u.surface,u.radius,u.border,1));u.pad(card,10,8,10,8);return card;
    }

    private TextView cardHeading(String name){
        return u.text(name,13.6f,u.mutedText,600);
    }

    /** Écrit le texte de la scène dans le projet et dans les deux champs (Projet et Texte), sans boucle. */
    private void setSceneText(String value,EditText from){
        if(syncingSceneText)return;
        value=Script.letters(value);
        a.project.text=value;
        syncingSceneText=true;
        try{
            if(projectText!=null&&projectText!=from&&!projectText.getText().toString().equals(value))projectText.setText(value);
            if(edit!=null&&edit!=from&&!edit.getText().toString().equals(value))edit.setText(value);
        }finally{syncingSceneText=false;}
        if(sceneCount!=null)sceneCount.setText(value.length()+" "+a.t("android.studio.characters"));
        if(editCount!=null)editCount.setText(value.length()+" "+a.t("android.studio.characters"));
        a.changedText();highlightActive();updateProjectSummary();
    }

    private void pasteSceneText(){
        android.content.ClipboardManager clipboard=a.getSystemService(android.content.ClipboardManager.class);
        CharSequence clip=null;
        if(clipboard!=null&&clipboard.hasPrimaryClip()&&clipboard.getPrimaryClip().getItemCount()>0)
            clip=clipboard.getPrimaryClip().getItemAt(0).coerceToText(a);
        if(clip==null||clip.length()==0){a.note(a.t("android.studio.clipboardEmpty"),"info");return;}
        setSceneText(a.project.text+clip,null);
    }

    private ScrollView pageScroll(LinearLayout body){
        ScrollView result=u.scroll();result.setFillViewport(false);result.setBackgroundColor(u.bg);
        result.addView(body,new ScrollView.LayoutParams(Ui.MATCH,Ui.WRAP));return result;
    }

    private LinearLayout pageBody(){
        LinearLayout body=u.col();u.pad(body,4,7,4,10);return body;
    }

    private void section(LinearLayout body,String name){
        TextView title=u.heading(name,3);u.add(body,title,3);
    }

    private View buildPersonPage(){
        LinearLayout body=pageBody();pageTitle(body,a.t("android.studio.person"));
        characterButton=u.button(characterName(),"smile",false,true,this::chooseCharacter);characterButton.setMinimumHeight(u.d(48));
        characterButton.setContentDescription(a.t("editeur.personnage")+" · "+characterName());u.add(body,characterButton,3);
        section(body,a.t("android.studio.emotion"));
        addEmotionChoices(body);
        TextView more=u.button(a.t("android.studio.allEmotions"),"smile",false,true,this::chooseEmotion);more.setMinimumHeight(u.d(48));u.add(body,more,3);
        TextView perSentence=u.button(a.t("editeur.expressions"),"captions",false,true,()->a.go("personnages"));
        perSentence.setMinimumHeight(u.d(48));u.add(body,perSentence,5);
        return pageScroll(body);
    }

    private void addEmotionChoices(LinearLayout body){
        List<String> ids=new ArrayList<>();ids.add("");
        String[] common={"content","concentre","surpris","enthousiaste","rire","fier","tendre","triste","colere"};
        for(String id:common)if(a.refs.expressions().has(id))ids.add(id);
        for(int start=0;start<ids.size();start+=3){
            LinearLayout row=u.row();row.setGravity(Gravity.CENTER);body.addView(row,u.lp(Ui.MATCH,64));
            for(int col=0;col<3;col++){
                int index=start+col;if(col>0)u.gap(row,3);
                if(index<ids.size()){
                    String id=ids.get(index),label=id.isEmpty()?a.t("android.studio.auto"):a.t("expr."+id);
                    EmotionChoice chip=new EmotionChoice(id,label);emotionChoices.add(chip);
                    if(id.isEmpty())emotionButton=chip.label;
                    row.addView(chip,new LinearLayout.LayoutParams(0,u.d(62),1));
                }else row.addView(new View(a),new LinearLayout.LayoutParams(0,u.d(62),1));
            }
        }
    }

    private View buildCameraPage(){
        LinearLayout body=pageBody();pageTitle(body,a.t("android.studio.camera"));
        faceCameraControls(body);
        TextView framing=u.button(a.t("scene.reglages"),"camera",false,true,a::framing);framing.setMinimumHeight(u.d(48));u.add(body,framing,5);
        presentationButton=u.button(a.t("scene.presentation"),"present",false,true,()->a.presentation(!stage.presenting));
        presentationButton.setContentDescription(a.t("scene.presentation"));presentationButton.setMinimumHeight(u.d(48));u.add(body,presentationButton,5);
        // Le réglage « au démarrage » vit ici, avec le mode présentation qu’il lance.
        startPresentationSwitch=new android.widget.Switch(a);startPresentationSwitch.setText(a.t("reglages.presentation"));
        u.style(startPresentationSwitch,13.2f,u.text,500);startPresentationSwitch.setMinimumHeight(u.d(48));
        startPresentationSwitch.setChecked(a.db.settings.optBoolean("modePresentation"));
        startPresentationSwitch.setOnCheckedChangeListener((button,checked)->a.db.set("modePresentation",checked));
        u.add(body,startPresentationSwitch,5);
        cameraZoomLabel=u.small("");u.add(body,cameraZoomLabel,8);
        cameraZoom=u.range(zoomLower(),zoomUpper(),100,u.accent,value->setZoom(value));
        cameraZoom.setContentDescription(a.t("scene.zoom"));cameraZoom.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);body.addView(cameraZoom,u.lp(Ui.MATCH,48));
        LinearLayout zoomControls=u.row();zoomOutButton=u.iconButton("minus",a.t("android.studio.zoomOut"),u.mutedText,18,()->zoomBy(-5));
        zoomControls.addView(zoomOutButton,u.lp(48,48));u.gap(zoomControls,4);
        zoomValue=u.text("100 %",10.8f,u.mutedText,550);zoomValue.setGravity(Gravity.CENTER);zoomControls.addView(zoomValue,u.lp(48,48));u.gap(zoomControls,4);
        zoomInButton=u.iconButton("plus",a.t("android.studio.zoomIn"),u.mutedText,18,()->zoomBy(5));zoomControls.addView(zoomInButton,u.lp(48,48));
        body.addView(zoomControls,u.lp(Ui.MATCH,48));
        addRow(body,pageButton(a.t("scene.pleinEcran"),"fullscreen",a::fullscreen),48,6);
        addRow(body,pageButton(a.t("scene.apercuSansSon"),"eye",()->a.launch(true)),48,6);
                return pageScroll(body);
    }

    /** Mode face caméra et cadrage rapide : visibles d’un coup d’œil, sans passer par Réglages de la scène. */
    private void faceCameraControls(LinearLayout body){
        android.widget.Switch face=new android.widget.Switch(a);
        face.setText(a.t("android.video.face"));u.style(face,13.2f,u.text,500);face.setMinimumHeight(u.d(48));
        face.setChecked(a.faceCamera());
        face.setOnCheckedChangeListener((button,checked)->{if(checked!=a.faceCamera())a.setFaceCamera(checked);syncFaceControls();});
        faceSwitches.add(face);u.add(body,face,5);
        LinearLayout row=u.row();
        TextView buste=u.button(a.t("android.face.buste"),null,false,true,()->applyFaceFraming(SceneLayout.faceFraming(false)));
        TextView visage=u.button(a.t("android.face.visage"),null,false,true,()->applyFaceFraming(SceneLayout.faceFraming(true)));
        TextView reset=u.button(a.t("android.face.reset"),null,false,true,()->applyFaceFraming(new org.json.JSONObject()));
        for(TextView b:new TextView[]{buste,visage,reset}){
            b.setMinimumHeight(u.d(48));faceButtons.add(b);
        }
        row.addView(buste,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(row,6);
        row.addView(visage,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(row,6);
        row.addView(reset,new LinearLayout.LayoutParams(0,u.d(48),1));
        addRow(body,row,48,5);
        TextView hint=u.small(a.t("android.face.hint"));u.add(body,hint,6);
        syncFaceControls();
    }
    /** Enregistre le cadrage face caméra puis met la scène à jour (aperçu et export). */
    private void applyFaceFraming(org.json.JSONObject framing){
        a.db.set(SceneLayout.FACE_PREFERENCE,framing);
        if(stage!=null){stage.updateFraming();stage.refresh();}
        syncFaceControls();
    }
    /** Interrupteur et boutons suivent le mode réel ; les boutons de cadrage ne servent qu’en mode face caméra. */
    private void syncFaceControls(){
        boolean on=a.faceCamera();
        for(android.widget.Switch s:faceSwitches)if(s.isChecked()!=on)s.setChecked(on);
        for(TextView b:faceButtons)u.enable(b,on,.5f);
    }

    /** Page Cerveau du studio : le même panneau que dans Réglages (état, installation, activation, journal). */
    /** Onglet unique Hologrammes (fusion de Cerveau et HOLO). */
    private View buildHoloPage(){
        LinearLayout body=pageBody();pageTitle(body,a.t("android.studio.holo"));
        // La carte Hologrammes crée la section « Avancé » ; on la remet à zéro avant pour ne jamais ajouter les boutons deux fois.
        a.holoAdvancedBox=null;
        embedSettings(body,"hologrammes");
        if(a.holoAdvancedBox!=null)addHoloAdvanced(a.holoAdvancedBox);
        return pageScroll(body);
    }

    private View buildDecorPage(){
        LinearLayout body=pageBody();pageTitle(body,a.t("android.studio.decor"));
        android.widget.Switch solid=new android.widget.Switch(a);solid.setText(a.t("scene.fondUni"));solid.setChecked(a.db.settings.optBoolean("fondUni"));
        u.style(solid,14.2f,u.text,500);body.addView(solid,u.lp(Ui.MATCH,48));
        solid.setOnCheckedChangeListener((button,checked)->{a.db.set("fondUni",checked);stage.refresh();});
        TextView backgroundTitle=u.small(a.t("scene.fondUni"));u.add(body,backgroundTitle,8);
        android.widget.EditText background=u.field(a.project.background,"#0b0f14",false,7,value->{
            if(value.matches("#[0-9a-fA-F]{6}")){a.project.background=value;stage.refresh();a.draft();}
        });background.setContentDescription(a.t("scene.fondUni"));body.addView(background,u.lp(Ui.MATCH,48));
        int level=Math.max(70,Math.min(130,a.db.settings.optInt("lumiereScene",100)));
        lightingLabel=u.text(a.t("scene.eclairage")+" · "+level+" %",13.2f,u.mutedText,500);u.add(body,lightingLabel,8);
        lightingSeek=u.range(70,130,level,u.accent,value->{a.sceneSetting("lumiereScene",value);lightingLabel.setText(a.t("scene.eclairage")+" · "+value+" %");stage.refresh();});
        lightingSeek.setContentDescription(a.t("scene.eclairage"));body.addView(lightingSeek,u.lp(Ui.MATCH,48));
                embedSettings(body,"decor");
        return pageScroll(body);
    }

    /** Section « Avancé » de l’onglet Hologrammes : contexte et diagnostic (fermés par défaut, voir Screens.holoCard). */
    void addHoloAdvanced(LinearLayout avance){
        String[] contexts={HoloPreplanner.CONTEXT_AUTO,HoloPreplanner.CONTEXT_TECHNIQUE,HoloPreplanner.CONTEXT_RECIT};
        TextView context=u.button(contextName(a.project.holoContext),null,false,true,()->{});context.setMinimumHeight(u.d(48));
        u.click(context,()->{
            List<String> names=new ArrayList<>();int selected=0;
            for(int i=0;i<contexts.length;i++){names.add(contextName(contexts[i]));if(contexts[i].equals(a.project.holoContext))selected=i;}
            a.choose(a.t("holo.contexte"),names,selected,i->{a.project.holoContext=contexts[i];context.setText(names.get(i));});
        });
        u.add(avance,context,8);
        TextView diagnosis=u.button(a.t("holo.diagnostic"),"captions",false,true,this::holoDiagnosis);diagnosis.setMinimumHeight(u.d(48));u.add(avance,diagnosis,8);
    }
    private String contextName(String id){
        return a.t(HoloPreplanner.CONTEXT_TECHNIQUE.equals(id)?"holo.contexte.technique":HoloPreplanner.CONTEXT_RECIT.equals(id)?"holo.contexte.recit":"holo.contexte.auto");
    }
    /** Diagnostic par passage : type, phrases émotionnelles, hologrammes retenus et meilleurs rejets avec leur motif. */
    private void holoDiagnosis(){
        String text=a.project.text;
        // Calcul hors du fil principal : un long texte ne fige plus l’éditeur.
        a.holoDiagnosticAsync(text,a.project.holoContext,a.project.holoDecisions,r->showHoloDiagnosis(text,r));
    }
    private void holoAction(LinearLayout sheet,String key,Runnable action){
        TextView b=u.button(a.t(key),"sparkle",false,true,action);b.setMinimumHeight(u.d(48));u.add(sheet,b,2);
    }
    /** Décision manuelle : enregistre le projet (brouillon) puis rouvre le diagnostic, recalculé avec la décision. */
    private void holoDecide(String action,String window,String id){
        a.project.holoDecide(action,window,id);
        a.draft();
        a.dismiss();
        holoDiagnosis();
    }
    private void showHoloDiagnosis(String text,HoloPreplanner.Result r){
        LinearLayout sheet=a.sheet(a.t("holo.diagnostic"));
        if(r==null){u.add(sheet,u.small(a.t("holo.diagnostic.sansAtlas")),4);return;}
        u.add(sheet,u.small(a.t("holo.diagnostic.resume","n",r.placements.size(),"blocs",r.blocks)),4);
        for(HoloPreplanner.Block b:r.detail){
            u.add(sheet,u.text(a.t("holo.diag.passage","type",a.t("holo.diag."+b.kind),"emo",b.emotional,"cands",b.candidates),13,u.text,600),12);
            String excerpt=text.substring(b.from,Math.min(b.to,b.from+100)).replaceAll("\\s+"," ");
            u.add(sheet,u.small("« "+excerpt+" »"),2);
            if(b.picks.isEmpty())u.add(sheet,u.small(a.t("holo.diagnostic.aucun")),2);
            List<HoloPreplanner.Pick> picks=new ArrayList<>(b.picks);
            picks.sort(java.util.Comparator.comparingInt((HoloPreplanner.Pick k)->k.from));
            for(HoloPreplanner.Pick k:picks){
                u.add(sheet,u.small(a.t("holo.diag.pick","statut",a.t("holo.diag."+k.status),"titre",k.title,"score",String.format(Locale.FRANCE,"%.1f",k.score))),2);
                if(k.to>text.length()||k.from<0)continue;
                String window=text.substring(k.from,k.to);
                // Contrôle manuel : une décision par fenêtre, rejouée par le planificateur (lecture, export, diagnostic).
                switch(k.status){
                    case "retenu": holoAction(sheet,"holo.diag.action.desactiver",()->holoDecide(HoloPreplanner.ACTION_BLOCK,window,null)); break;
                    case "bloque": holoAction(sheet,"holo.diag.action.reactiver",()->holoDecide(null,window,null)); break;
                    case "manuel": holoAction(sheet,"holo.diag.action.retirer",()->holoDecide(null,window,null)); break;
                    case "chevauchement": case "repetition": case "faible": case "conflit":
                        String id=k.id;holoAction(sheet,"holo.diag.action.forcer",()->holoDecide(HoloPreplanner.ACTION_FORCE,window,id)); break;
                    default: break;
                }
            }
        }
    }

    /** Export : le format se choisit dans Projet ; le bouton lance le même enregistrement que la barre de lecture. */
    private View buildExportPage(){
        LinearLayout body=pageBody();pageTitle(body,a.t("android.studio.export"));
        faceCameraControls(body);
        TextView record=u.button(a.t("android.studio.recordVideo"),"download",true,false,a::record);record.setMinimumHeight(u.d(48));
        addRow(body,record,48,6);
        addRow(body,pageButton(a.t("editeur.exporter"),"download",a::exportProject),48,6);
        LinearLayout subs=u.row();
        TextView importSrt=pageButton(a.t("editeur.importerSrt"),"upload",a::importSubtitles);
        TextView srt=pageButton(a.t("menu.exporterSrt"),"download",()->a.exportSubtitles("srt"));
        TextView vtt=pageButton(a.t("menu.exporterVtt"),"download",()->a.exportSubtitles("vtt"));
        subs.addView(importSrt,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(subs,6);
        subs.addView(srt,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(subs,6);subs.addView(vtt,new LinearLayout.LayoutParams(0,u.d(48),1));
        addRow(body,subs,48,6);
        addRow(body,pageButton(a.t("scene.capture"),"camera",a::capturePng),48,6);
        addRow(body,pageButton(a.t("menu.mesVideos"),"video",a::movies),48,6);
                return pageScroll(body);
    }


    /** Plus : réglages généraux, côté du panneau, actions existantes et rubrique unique « À venir ». */
    private View buildMorePage(){
        LinearLayout body=pageBody();pageTitle(body,a.t("android.studio.settings"));
        TextView general=u.button(a.t("android.studio.generalSettings"),"settings",false,true,a::settingsDrawer);
        general.setMinimumHeight(u.d(48));u.add(body,general,4);
        soundSettingsButton=u.button(a.t("scene.voixSection"),"voice",false,true,()->a.settings("voix"));
        soundSettingsButton.setMinimumHeight(u.d(48));u.add(body,soundSettingsButton,4);
        section(body,a.t("android.studio.panelSideTitle"));
        LinearLayout side=u.row();
        panelLeftButton=u.button(a.t("android.studio.panelSideLeft"),null,false,false,()->setPanelLeft(true));
        panelRightButton=u.button(a.t("android.studio.panelSideRight"),null,false,false,()->setPanelLeft(false));
        panelLeftButton.setMinimumHeight(u.d(48));panelRightButton.setMinimumHeight(u.d(48));
        side.addView(panelLeftButton,new LinearLayout.LayoutParams(0,u.d(48),1));u.gap(side,4);
        side.addView(panelRightButton,new LinearLayout.LayoutParams(0,u.d(48),1));
        u.add(body,side,3);syncPanelSide();
        TextView more=u.button(a.t("android.studio.moreActions"),"menu",false,true,a::plusMenu);
        more.setMinimumHeight(u.d(48));u.add(body,more,8);
        return pageScroll(body);
    }

    private void setPanelLeft(boolean left){
        a.db.set("panneauCote",left?"gauche":"droite");
        reorderLandscape();syncPanelSide();
    }

    private boolean panelLeft(){return "gauche".equals(a.db.settings.optString("panneauCote","droite"));}

    private void syncPanelSide(){
        boolean left=panelLeft();styleChoice(panelLeftButton,left);styleChoice(panelRightButton,!left);
    }

    private void styleChoice(TextView button,boolean selected){
        if(button==null)return;
        button.setSelected(selected);button.setTextColor(selected?u.white:u.text);
        button.setBackground(u.touch(selected?u.fill:u.surface2,12,selected?u.violet:u.border,1));
    }

    private void selectStudioTab(int index){
        if(index<0||index>=studioPages.length||panelContent==null)return;
        // Application n’est pas une page du studio : son menu s’ouvre au-dessus, la lecture continue derrière.
        if(index==TAB_APP){a.appMenu();return;}
        a.usage.event("onglet","nom",TAB_KEYS[index]);
        activeTab=index;panelContent.removeAllViews();
        View page=studioPages[index];if(page==null)return;
        detach(page);
        // Le texte revient dans sa page après un passage par le format portrait.
        if(index==TAB_TEXT&&edit.getParent()!=textBody){
            detach(edit);edit.setMinLines(8);edit.setMaxLines(14);textBody.addView(edit,Math.min(1,textBody.getChildCount()),u.lp(Ui.MATCH,Ui.WRAP));
        }
        panelContent.addView(page,new FrameLayout.LayoutParams(Ui.MATCH,Ui.MATCH));
        syncStudioTabs(index);
        updateChrome();
    }

    private void syncStudioTabs(int index){
        for(int i=0;i<studioTabs.length;i++)if(studioTabs[i]!=null){
            boolean selected=i==index;TextView button=studioTabs[i];button.setSelected(selected);
            button.setBackground(u.touch(selected?u.fill:0,10,selected?u.violet:u.border,1));
            railIcon(button,TAB_ICONS[i],selected?u.white:u.text);
        }
    }

    /** Icône au-dessus du libellé, dans la colonne d’icônes. */
    private void railIcon(TextView button,String id,int color){
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(null,u.iconDrawable(id,22,color),null,null);
        button.setTextColor(color);
    }

    private void selectFormat(String ratio){
        if(!ratio.equals("9:16")&&!ratio.equals("16:9")&&!ratio.equals("1:1"))return;
        if(!formatRatio().equals(ratio))a.db.set("formatVideo",ratio);
        updateChrome();
    }

    private void syncFormatControls(){
        String[] ratios={"16:9","9:16","1:1"};formatButton=null;
        for(int i=0;i<formatOptions.length;i++){
            TextView option=formatOptions[i];if(option==null)continue;
            boolean selected=ratios[i].equals(formatRatio());option.setSelected(selected);
            option.setTextColor(selected?u.accentText:u.text);
            option.setBackground(u.touch(selected?u.accent:u.surface2,6,selected?u.accent:u.border,1));
            option.setContentDescription(a.t("scene.format")+" · "+ratios[i]);
            if(selected&&landscape)formatButton=option;
        }
    }

    private void updateProjectSummary(){
        if(projectTitle!=null&&!projectTitle.getText().toString().equals(a.project.title))projectTitle.setText(a.project.title);
        syncFormatControls();
        if(durationLabel==null)return;
        long duration;
        Reading current=a.reading;
        if(a.project.fileAudio&&a.project.duration>0)duration=a.project.duration;
        else if(current!=null&&!current.rendering()&&current.text.equals(a.project.text)&&Double.isFinite(current.duration))duration=Math.max(0,(long)current.duration);
        else duration=Script.estimate(a.project.text,a.project.speed,a.project.cps);
        String value=Refs.time(duration);durationLabel.setText(value);
        durationLabel.setContentDescription(a.t("android.studio.duration")+" · "+value);
    }

    void landscapeBottomInset(int inset){
        int next=landscape?Math.max(0,inset):0;
        if(landscapeBottomInset!=next)landscapeBottomInset=next;
        syncLandscapeSafeHeight();
    }

    private void syncLandscapeSafeHeight(){
        if(!landscape||workspace==null)return;
        if(workspace.getLayoutParams() instanceof FrameLayout.LayoutParams){
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)workspace.getLayoutParams();
            if(p.bottomMargin!=landscapeBottomInset){p.bottomMargin=landscapeBottomInset;workspace.setLayoutParams(p);}
        }
        if(landscapeMain!=null&&landscapeMain.getLayoutParams() instanceof FrameLayout.LayoutParams){
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)landscapeMain.getLayoutParams();
            int bottom=stage.presenting?0:u.d(TIMELINE_HEIGHT+TIMELINE_GAP);
            if(p.bottomMargin!=bottom){p.bottomMargin=bottom;landscapeMain.setLayoutParams(p);}
        }
        if(timelineBar!=null&&timelineBar.getParent()==workspace&&timelineBar.getLayoutParams() instanceof FrameLayout.LayoutParams){
            int full=workspace.getWidth()>0?workspace.getWidth():root.getWidth();
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)timelineBar.getLayoutParams();
            if(p.width!=full||p.height!=u.d(TIMELINE_HEIGHT)||p.leftMargin!=0||p.rightMargin!=0||p.bottomMargin!=u.d(TIMELINE_GAP)){
                p.width=Math.max(1,full);p.height=u.d(TIMELINE_HEIGHT);p.gravity=Gravity.BOTTOM|Gravity.LEFT;
                p.leftMargin=0;p.rightMargin=0;p.bottomMargin=u.d(TIMELINE_GAP);timelineBar.setLayoutParams(p);
            }
        }
        syncNoticePosition();
    }

    private int inspectorWidth(float width){return Math.max(260,Math.min(340,Math.round(width*.40f)));}

    /** Ordre des colonnes : « gauche » = icônes | panneau | scène ; « droite » = scène | panneau | icônes. */
    private void reorderLandscape(){
        if(landscapeMain==null||rail==null||scroll==null||landscapePanel==null)return;
        int dp=Math.round(root.getWidth()/u.density);if(dp<=0)dp=a.getResources().getConfiguration().screenWidthDp;
        int panelWidth=inspectorWidth(dp);
        int room=dp-RAIL_DP-300;if(room>=170&&panelWidth>room)panelWidth=room;
        boolean left=panelLeft();
        // La colonne d’icônes reste à gauche, comme dans Studio ; seul le panneau change de côté.
        View[] order=left?new View[]{rail,landscapePanel,scroll}:new View[]{rail,scroll,landscapePanel};
        boolean already=landscapeMain.getChildCount()==3&&landscapeMain.getChildAt(0)==order[0]
            &&landscapeMain.getChildAt(1)==order[1]&&landscapeMain.getChildAt(2)==order[2];
        if(!already){
            detach(rail);detach(scroll);detach(landscapePanel);
            for(View v:order){
                LinearLayout.LayoutParams lp=v==rail?u.lp(RAIL_DP,Ui.MATCH):v==landscapePanel?u.lp(panelWidth,Ui.MATCH)
                    :new LinearLayout.LayoutParams(0,Ui.MATCH,1);
                landscapeMain.addView(v,lp);
            }
        }else{
            LinearLayout.LayoutParams inspector=(LinearLayout.LayoutParams)landscapePanel.getLayoutParams();
            if(inspector.width!=u.d(panelWidth)){inspector.width=u.d(panelWidth);landscapePanel.setLayoutParams(inspector);}
        }
    }

    private void addEmotion(String id){
        a.forced=id;stage.refresh();update();
    }

    private void chooseCharacter(){
        List<JSONObject> definitions=a.refs.characters();List<String> ids=new ArrayList<>(),names=new ArrayList<>();
        for(JSONObject definition:definitions){String id=definition.optString("id");if(id.isEmpty())continue;
            ids.add(id);names.add(definition.optString("nom",id));}
        if(ids.isEmpty())return;int selected=Math.max(0,ids.indexOf(a.project.character));
        a.choose(a.t("editeur.personnage"),names,selected,index->{
            String id=ids.get(index);if(id.equals(a.project.character))return;
            int returnTab=activeTab;String forced=a.forced;a.project.character=id;a.db.set("personnageId",id);a.draft();
            a.render("scene");a.forced=forced;
            if(a.scene!=null){a.scene.activeTab=returnTab;if(a.scene.landscape)a.scene.selectStudioTab(returnTab);a.stage.refresh();a.scene.update();}
        });
    }

    private void chooseEmotion(){
        List<String> ids=new ArrayList<>(),names=new ArrayList<>();ids.add("");names.add(a.t("android.studio.auto"));
        a.refs.expressions().keys().forEachRemaining(id->{if(!id.equals("neutre")){ids.add(id);names.add(a.t("expr."+id));}});
        int selected=Math.max(0,ids.indexOf(a.forced));
        a.choose(a.t("android.studio.emotion"),names,selected,i->addEmotion(ids.get(i)));
    }

    private void toggleAtlas(){a.setAtlas(!stage.atlasMode);update();}

    /** Atlas HOLO téléchargeable : activation, liste des domaines, mises à jour. */
    /** Ouvre le panneau Atlas HOLO (bouton de la page Holo du studio). Accès de test : même code. */
    void openHoloAtlas(){if(holoAtlas==null)holoAtlas=new HoloAtlasPanel(a,u);holoAtlas.open();}

    private void zoomBy(int delta){
        String preference=SceneLayout.preference(stage.atlasMode,stage.faceCamera());org.json.JSONObject options=Refs.object(a.db.settings,preference);
        int current=Math.round(readZoom(options));
        setZoom(Math.max(zoomLower(),Math.min(zoomUpper(),current+delta)));
    }

    private void setZoom(int value){
        String preference=SceneLayout.preference(stage.atlasMode,stage.faceCamera());org.json.JSONObject options=Refs.object(a.db.settings,preference);
        a.sceneSetting(preference,Refs.put(options,"zoom",value));stage.updateFraming();updateChrome();
    }

    /** Bornes du zoom pour le mode affiché : mêmes bornes que le panneau de cadrage et les gestes. */
    private int zoomLower(){return SceneLayout.Control.ZOOM.lower(stage.atlasMode,stage.faceCamera());}
    private int zoomUpper(){return SceneLayout.Control.ZOOM.upper(stage.atlasMode,stage.faceCamera());}

    /** Zoom affiché : même lecture que le moteur de rendu (mode face caméra compris). */
    private float readZoom(org.json.JSONObject options){
        return stage.faceCamera()?SceneLayout.Control.ZOOM.faceValue(options):SceneLayout.Control.ZOOM.fvalue(options,stage.screenLayout().closePortrait,stage.atlasMode);
    }

    private int currentZoom(){
        String preference=SceneLayout.preference(stage.atlasMode,stage.faceCamera());org.json.JSONObject options=Refs.object(a.db.settings,preference);
        return Math.round(readZoom(options));
    }

    private void makePreviewNotice(){
        previewNotice=u.text("",13.2f,u.white,600);previewNotice.setGravity(Gravity.CENTER);u.pad(previewNotice,12,7);
        previewNotice.setBackground(u.shape(0xf21a1b23,12,u.border,1));previewNotice.setElevation(u.f(5));previewNotice.setVisibility(View.GONE);
        previewNotice.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        FrameLayout.LayoutParams p=u.fp(Ui.WRAP,40,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);p.bottomMargin=u.d(12);
        stage.addView(previewNotice,p);syncNoticePosition();
    }

    private void syncNoticePosition(){
        if(previewNotice==null||!(previewNotice.getLayoutParams() instanceof FrameLayout.LayoutParams))return;
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)previewNotice.getLayoutParams();int bottom=u.d(landscape&&!stage.presenting?TIMELINE_HEIGHT+10:12);
        if(p.bottomMargin!=bottom){p.bottomMargin=bottom;previewNotice.setLayoutParams(p);}
    }

    void showSilentPreviewNotice(String message){
        if(previewNotice==null)return;a.handler.removeCallbacks(hidePreviewNotice);
        previewNotice.setText(message);previewNotice.setAlpha(0);previewNotice.setVisibility(View.VISIBLE);
        previewNotice.animate().cancel();previewNotice.animate().alpha(1).setDuration(180).start();
        a.handler.postDelayed(hidePreviewNotice,2700);
    }

    void dispose(){
        a.handler.removeCallbacks(hidePreviewNotice);if(previewNotice!=null)previewNotice.animate().cancel();
    }

    boolean isLandscape(){return landscape;}

    private void applyPresentationVisibility(){
        boolean hide=stage.presenting;
        for(View view:new View[]{toolbar,panel,rail,landscapePanel,dock,timelineBar})if(view!=null)view.setVisibility(hide?View.GONE:View.VISIBLE);
        if(capture!=null)capture.invalidate();if(presentationButton!=null)presentationButton.setSelected(hide);
    }

    void layout(){
        if(root.getWidth()<=0)return;
        boolean wide=landscapeForWindow();
        if(wide!=landscape){rebuild(wide);a.applySystemBars();a.root.requestApplyInsets();return;}
        float width=(scroll==null?root.getWidth():scroll.getWidth())/u.density,height=a.viewportHeight();
        Configuration frame=a.getResources().getConfiguration();
        boolean portrait=SceneLayout.closePortrait(width,frame.screenHeightDp,frame.orientation==Configuration.ORIENTATION_PORTRAIT);
        stage.closePortrait(portrait);
        if(landscape){
            reorderLandscape();syncLandscapeSafeHeight();
        }else if(stage.getLayoutParams()!=null){
            int h=u.d(SceneLayout.height(Math.min(width,1100),height,stage.presenting,portrait));
            if(stage.getLayoutParams().height!=h){stage.getLayoutParams().height=h;stage.requestLayout();}
        }
        playerLabel(width);updateChrome();
    }

    private String formatRatio(){
        String ratio=a.db.settings.optString("formatVideo","9:16");return ratio.equals("16:9")||ratio.equals("1:1")?ratio:"9:16";
    }

    private String characterName(){JSONObject def=a.refs.character(a.project.character);return def==null?a.project.character:def.optString("nom",a.project.character);}

    private String emotionLabel(){return a.t(a.forced.isEmpty()?"android.studio.auto":"expr."+a.forced);}

    private TextView disabled(String label,String icon){
        TextView view=u.button(label,icon,false,true,()->{});view.setEnabled(false);view.setAlpha(.52f);view.setMinimumHeight(u.d(48));
        view.setContentDescription(label);return view;
    }

    void present(boolean b){
        stage.present(b);applyPresentationVisibility();layout();
        if(b&&scroll!=null)scroll.scrollTo(0,0);
    }

    void voice(){
        String name=a.voiceName();voice.setText("• "+name);
syncVolume();updateChrome();
    }

    private void syncVolume(){
        int n=a.estelleVolume();estelle.setProgress(n);estelle.setStateDescription(n+" %");estelleValue.setText(n+" %");
        estelleRow.setVisibility(a.estelleSelected()?View.VISIBLE:View.GONE);
        int volumePercent=Math.round(a.volume()*100);volumeValue.setText(volumePercent+" %");u.enable(volMinus,a.volume()>0,.45f);u.enable(volPlus,a.volume()<1,.45f);
    }

    private void playerLabel(float width){
        boolean playing=a.reading!=null&&a.reading.playing,paused=a.reading!=null&&!playing&&!a.stopped&&!a.reading.ended;
        String label=a.t(playing?"scene.pause":paused?"scene.reprendre":"scene.lancer");
        int mode=landscape?1:width>425?2:width>380?1:0;
        if(mode==labelMode&&label.equals(playerKey))return;
        labelMode=mode;playerKey=label;launch.setText(mode>0?label:"");launch.setContentDescription(label);u.pad(launch,mode==2?12:8,0);
        u.setIcon(launch,playing?"pause":"play",20,0xffffffff,width>380?5:0);
    }

    private void updateChrome(){
        if(stage!=null)stage.formatChanged();
        updateProjectSummary();
        if(characterButton!=null){String name=characterName();characterButton.setText(name);characterButton.setContentDescription(a.t("editeur.personnage")+" · "+name);}
        if(timeLabel!=null){
            Reading r=a.reading;long now=r==null?0:Math.max(0,(long)r.time());
            long duration=r==null?Script.estimate(a.project.text,a.project.speed,a.project.cps):Math.max(0,(long)r.duration);
            timeLabel.setText(Refs.time(now)+" / "+Refs.time(duration));
            timeLabel.setContentDescription(a.t("android.studio.active")+" · "+Refs.time(now)+" / "+Refs.time(duration));
        }
        if(emotionButton!=null)emotionButton.setContentDescription(a.t("android.studio.emotion")+" · "+emotionLabel());
        if(holoPageButton!=null)syncHoloButton(holoPageButton);
        if(presentationButton!=null){presentationButton.setSelected(stage.presenting);presentationButton.setText(a.t("scene.presentation"));}
        if(cameraZoomLabel!=null)cameraZoomLabel.setText(a.t("scene.zoom")+" · "+currentZoom()+" %");
        if(cameraZoom!=null){
            if(cameraZoom.getMin()!=zoomLower())cameraZoom.setMin(zoomLower());
            if(cameraZoom.getMax()!=zoomUpper())cameraZoom.setMax(zoomUpper());
            if(cameraZoom.getProgress()!=currentZoom())cameraZoom.setProgress(currentZoom());
        }
        if(zoomValue!=null)zoomValue.setText(currentZoom()+" %");
        if(lightingLabel!=null&&lightingSeek!=null)lightingLabel.setText(a.t("scene.eclairage")+" · "+lightingSeek.getProgress()+" %");
        syncEmotionChoices();updateTimeline();
    }

    private void syncHoloButton(TextView button){
        boolean on=stage.atlasMode;button.setText(a.t(on?"commun.oui":"commun.non"));button.setSelected(on);
        button.setBackground(u.touch(on?u.fill:u.surface2,12,on?u.violet:u.border,1));u.setIcon(button,"sparkle",18,on?0xffffffff:u.text,6);
        button.setContentDescription(a.t("android.studio.holoCard")+" · "+a.t(on?"commun.oui":"commun.non"));
    }

    private void syncEmotionChoices(){for(EmotionChoice choice:emotionChoices)choice.refresh();}

    private void updateTimeline(){
        if(timelineSeek==null)return;Reading r=a.reading;boolean available=r!=null&&!r.rendering()&&r.duration>0;
        timelineSeek.setEnabled(available);timelineSeek.setAlpha(available?1:.55f);
        boolean seekable=r!=null&&(!a.stopped||r.ended)&&!a.preparing&&!r.rendering();
        if(skipBackButton!=null)u.enable(skipBackButton,seekable,.5f);
        if(skipForwardButton!=null)u.enable(skipForwardButton,seekable,.5f);
        if(available&&!seekingTimeline){int progress=(int)Math.max(0,Math.min(1000,Math.round(r.time()/r.duration*1000)));
            if(timelineSeek.getProgress()!=progress)timelineSeek.setProgress(progress);}
    }

    void resumeClock(){
        if(!clockScheduled&&a.scene==this&&a.isForeground&&a.reading!=null&&a.reading.playing){clockScheduled=true;a.handler.post(clock);}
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
        if(start==activeStart&&end==activeEnd&&activeSpan!=null&&text.getSpanStart(activeSpan)==start&&text.getSpanEnd(activeSpan)==end)return;
        if(activeSpan!=null&&text.getSpanStart(activeSpan)>=0)text.removeSpan(activeSpan);
        activeSpan=null;activeStart=activeEnd=-1;
        if(start>=0){activeSpan=new BackgroundColorSpan(0x705c49df);activeStart=start;activeEnd=end;text.setSpan(activeSpan,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}
    }

    private void volumeBy(float delta){a.sceneSetting("volume",Math.round(Refs.clamp(a.volume()+delta,0,1)*100)/100.);a.adjustVolume();}

    void update(){
        if(a.reading!=null&&a.reading.playing)resumeClock();
        // La case « Afficher les hologrammes » suit le mode réel (Atlas changé ailleurs) ; idempotent : pas de boucle.
        if(a.holoCheck!=null&&stage!=null&&a.holoCheck.isChecked()!=stage.atlasMode)a.holoCheck.setChecked(stage.atlasMode);
        boolean rendering=a.reading!=null&&a.reading.rendering();
        syncProjectBars(rendering);syncFaceControls();
        if(rendering){String label=a.t(a.reading.buffering()?"android.voice.progressive.wait":"android.voice.progressive.render");
            if(!label.contentEquals(progressiveStatus.getText()))progressiveStatus.setText(label);}
        progressiveStatus.setVisibility(rendering?View.VISIBLE:View.GONE);
        if(landscapeProgressiveStatus!=null){landscapeProgressiveStatus.setText(progressiveStatus.getText());
            landscapeProgressiveStatus.setContentDescription(progressiveStatus.getText());
            landscapeProgressiveStatus.setVisibility(rendering?View.VISIBLE:View.GONE);}
        boolean playing=a.reading!=null&&a.reading.playing,paused=a.reading!=null&&!playing&&!a.stopped&&!a.reading.ended;
        syncVolume();u.enable(launch,!a.preparing,.5f);u.enable(stop,playing||paused||a.preparing,.5f);
        if(timelineStop!=null)u.enable(timelineStop,playing||paused||a.preparing,.5f);
        mute.setImageDrawable(u.iconDrawable(a.muted?"mute":"volume",20,u.mutedText));mute.setSelected(a.muted);
        mute.setContentDescription(a.t(a.muted?"scene.sonActif":"scene.muet"));
        atlasSeeks.setVisibility(stage.atlasMode?View.VISIBLE:View.GONE);
        boolean seekable=a.reading!=null&&(!a.stopped||a.reading.ended)&&!a.preparing&&!rendering;
        u.enable(back5,seekable,.5f);u.enable(next5,seekable,.5f);
        highlightActive();updateChrome();
        if(scroll!=null&&scroll.getWidth()>0)layout();else playerLabel(400);
    }

    private final class EmotionChoice extends LinearLayout {
        final String id;
        final TextView label;
        final FaceIcon face;
        EmotionChoice(String id,String name){
            super(a);this.id=id;setOrientation(VERTICAL);setGravity(Gravity.CENTER);u.pad(this,2,2,2,2);
            face=new FaceIcon(id);addView(face,u.lp(26,26));
            label=u.text(name,10.2f,u.text,500);label.setGravity(Gravity.CENTER);u.one(label);addView(label,u.lp(Ui.MATCH,16));
            setMinimumHeight(u.d(52));setContentDescription(name);setFocusable(true);setClickable(true);
            setOnClickListener(v->addEmotion(id));refresh();
        }
        @Override public CharSequence getAccessibilityClassName(){return "android.widget.Button";}
        void refresh(){boolean selected=id.equals(a.forced);setSelected(selected);
            setBackground(u.touch(selected?u.fill:0,10,selected?u.violet:u.border,selected?1:0));label.setTextColor(selected?u.white:u.text);face.invalidate();}
    }

    private final class FaceIcon extends View {
        final String id;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        final Path mouth=new Path();
        FaceIcon(String id){super(a);this.id=id;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(getWidth(),getHeight())*.43f;
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffd47d);canvas.drawCircle(cx,cy,r,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(u.f(1.2f));paint.setColor(0xffb77943);canvas.drawCircle(cx,cy,r,paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xff3d3440);
            float eyeY=cy-r*.20f,eyeX=r*.34f,eyeR=Math.max(u.f(1.1f),r*.075f);
            canvas.drawCircle(cx-eyeX,eyeY,eyeR,paint);canvas.drawCircle(cx+eyeX,eyeY,eyeR,paint);
            boolean surprised=id.equals("surpris")||id.equals("peur")||id.equals("confus");
            boolean sad=id.equals("triste")||id.equals("fatigue")||id.equals("resigne")||id.equals("gene");
            boolean happy=id.equals("content")||id.equals("enthousiaste")||id.equals("rire")||id.equals("fier")||id.equals("tendre")
                ||id.equals("excite")||id.equals("apaise")||id.equals("amuse")||id.equals("reconnaissant")||id.equals("rassurant");
            if(surprised){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(u.f(1.6f));canvas.drawOval(new RectF(cx-r*.22f,cy+r*.10f,cx+r*.22f,cy+r*.50f),paint);}
            else{
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(u.f(1.6f));paint.setStrokeCap(Paint.Cap.ROUND);mouth.reset();
                if(happy){mouth.moveTo(cx-r*.45f,cy+r*.08f);mouth.quadTo(cx,cy+r*.70f,cx+r*.45f,cy+r*.08f);}
                else if(sad){mouth.moveTo(cx-r*.42f,cy+r*.42f);mouth.quadTo(cx,cy-r*.05f,cx+r*.42f,cy+r*.42f);}
                else{mouth.moveTo(cx-r*.32f,cy+r*.25f);mouth.lineTo(cx+r*.32f,cy+r*.25f);}
                canvas.drawPath(mouth,paint);
            }
            if(id.equals("colere")||id.equals("sceptique")){paint.setStrokeWidth(u.f(1.4f));canvas.drawLine(cx-eyeX-r*.12f,eyeY-r*.28f,cx-eyeX+r*.1f,eyeY-r*.12f,paint);}
        }
    }
}
