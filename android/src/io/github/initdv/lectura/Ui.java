package io.github.initdv.lectura;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.HashMap;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import org.json.JSONObject;
import static io.github.initdv.lectura.Refs.*;

/** Native view primitives with Lectura's CSS tokens; units are density-independent. */
final class Ui {
    static final int MATCH=ViewGroup.LayoutParams.MATCH_PARENT, WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;
    private final Context context;
    final Refs refs;
    final float density;
    final HashMap<String,Path> paths=new HashMap<>();
    final HashMap<Integer,Typeface> weights=new HashMap<>();
    JSONObject tokens;
    int bg,surface,surface2,border,text,white,muted,mutedText,accent,accentText,violet,fill,danger,ok,warn,focus;
    float radius,radiusLg;
    String uiFamily;
    Ui(Context context,Refs refs){this.context=context;this.refs=refs;density=context.getResources().getDisplayMetrics().density;}
    void theme(String id){
        JSONObject all=object(refs.themes,"app");tokens=merge(object(all,"actuel"),object(all,id));
        bg=c("bg");surface=c("surface");surface2=c("surface-2");border=c("border");text=c("text");white=c("text-strong");muted=c("muted");mutedText=c("muted-text");
        accent=c("accent");accentText=c("accent-text");violet=c("violet");fill=c("violet-fill");danger=c("danger");ok=c("ok");warn=c("warn");focus=c("focus");
        radius=num("radius");radiusLg=num("radius-lg");String font=tokens.optString("font-ui");uiFamily=font.startsWith("'JetBrains")?"jetbrains":font.startsWith("Georgia")?"serif":font.startsWith("ui-monospace")?"monospace":"sans-serif";
    }
    int c(String key){return color(tokens,key);}float num(String key){return Float.parseFloat(tokens.optString(key,"0").replace("px",""));}
    int d(float x){return Math.round(x*density);} float f(float x){return x*density;}
    private int dim(float x){return x==MATCH?MATCH:x==WRAP?WRAP:d(x);}
    LinearLayout.LayoutParams lp(float w,float h){return new LinearLayout.LayoutParams(dim(w),dim(h));}
    FrameLayout.LayoutParams fp(float w,float h,int gravity){return new FrameLayout.LayoutParams(dim(w),dim(h),gravity);}
    LinearLayout row(){LinearLayout v=new LinearLayout(context);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    LinearLayout col(){LinearLayout v=new LinearLayout(context);v.setOrientation(LinearLayout.VERTICAL);return v;}
    void pad(View v,float x,float y){pad(v,x,y,x,y);}void pad(View v,float l,float t,float r,float b){v.setPadding(d(l),d(t),d(r),d(b));}
    void gap(LinearLayout p,float size){View v=new View(context);p.addView(v,p.getOrientation()==LinearLayout.VERTICAL?lp(1,size):lp(size,1));}
    void add(LinearLayout p,View child,float top){LinearLayout.LayoutParams lp=lp(MATCH,WRAP);lp.topMargin=d(top);p.addView(child,lp);}
    void grow(LinearLayout p,View child){p.addView(child,new LinearLayout.LayoutParams(0,WRAP,1));}
    ScrollView scroll(){ScrollView s=new ScrollView(context);s.setVerticalScrollBarEnabled(false);s.setOverScrollMode(View.OVER_SCROLL_NEVER);return s;}
    GradientDrawable shape(int color,float r,int stroke,float width){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(f(r));if(width>0)g.setStroke(d(width),stroke);return g;}
    Drawable touch(int color,float r,int stroke,float width){return new RippleDrawable(ColorStateList.valueOf(Decor.alpha(accent,.15)),shape(color,r,stroke,width),shape(0xffffffff,r,0,0));}
    Typeface mono(int weight){return weights.computeIfAbsent(weight,w->Typeface.create(refs.mono(),w,false));}
    Typeface font(int weight){return uiFamily.equals("jetbrains")?mono(weight):Typeface.create(Typeface.create(uiFamily,Typeface.NORMAL),weight,false);}
    void style(TextView t,float s,int ink,int w){
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX,f(s));t.setTextColor(ink);t.setTypeface(font(w));t.setIncludeFontPadding(false);
        t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
    }
    TextView text(String s,float size,int color,int weight){TextView t=new TextView(context);style(t,size,color,weight);t.setText(s);return t;}
    TextView p(String s){TextView t=text(s,15,text,400);line(t,22.5f);return t;}
    TextView small(String s){TextView t=text(s,13.6f,mutedText,400);line(t,20.4f);return t;}
    void line(TextView v,float h){v.setLineHeight(d(h));}
    TextView heading(String name,int level){return text(name,level==1?21.6f:level==2?16.8f:16,white,700);}
    void one(TextView t){t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);}
    // Icônes propres à l’application Android (absentes de src/ui/icons.js partagé).
    private static final java.util.Map<String,String> EXTRA_ICONS=new java.util.HashMap<>();
    static{
        EXTRA_ICONS.put("image","M3 5h18v14H3z M3 16l5-5 4 4 3-3 6 6 M15.5 8.5a1.2 1.2 0 1 0 0 2.4 1.2 1.2 0 0 0 0-2.4z");
        EXTRA_ICONS.put("captions","M3 5h18v14H3z M7 10c-.6-.7-2-.8-2 .5s1.4 1.2 2 1.8 M13 10c-.6-.7-2-.8-2 .5s1.4 1.2 2 1.8 M16 10h3 M16 13h3");
        EXTRA_ICONS.put("help","M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z M9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.7.3-1 .9-1 1.7 M12 17h.01");
        EXTRA_ICONS.put("hologram","M12 3l8 4.5v9L12 21l-8-4.5v-9z M4 7.5l8 4.5 8-4.5 M12 12v9");
        EXTRA_ICONS.put("cerveau","M6 6h.01 M18 6h.01 M12 18h.01 M6 6h12 M6.5 6.8L11 17.5 M17.5 6.8L13 17.5");
        EXTRA_ICONS.put("gauge","M4 15a8 8 0 1 1 16 0 M12 15l4-4");
    }
    Path path(String id){return paths.computeIfAbsent(id,key->Svg.parsePath(refs.icons.has(id)?refs.icons.optString(id):EXTRA_ICONS.containsKey(id)?EXTRA_ICONS.get(id):refs.icons.optString("info")));}
    Drawable iconDrawable(String id,float size,int color){return new Drawable(){
        final Path path=path(id);final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override public void draw(Canvas c){Svg.icon(c,p,path,getBounds().left,getBounds().top,Math.min(getBounds().width(),getBounds().height()),color);}
        @Override public int getIntrinsicWidth(){return d(size);}@Override public int getIntrinsicHeight(){return d(size);}
        @Override public void setAlpha(int a){}@Override public void setColorFilter(android.graphics.ColorFilter cf){}@Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    };}
    View icon(String id,float size,int color){android.widget.ImageView v=new android.widget.ImageView(context);v.setImageDrawable(iconDrawable(id,size,color));v.setScaleType(android.widget.ImageView.ScaleType.CENTER);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;}
    TextView button(String name,String icon,Runnable action){return button(name,icon,false,false,action);}
    TextView button(String name,String icon,boolean primary,boolean ghost,Runnable action){
        TextView b=new TextView(context){@Override public CharSequence getAccessibilityClassName(){return "android.widget.Button";}};
        style(b,15,primary?0xffffffff:text,primary?700:550);b.setText(name);b.setGravity(Gravity.CENTER);b.setMinHeight(d(48));
        b.setBackground(touch(primary?fill:ghost?0:surface2,12,primary?fill:border,1));pad(b,16,0);
        // « chevron » : flèche décorative retirée (1.0.0). Les autres icônes restent.
        if(icon!=null&&!icon.equals("chevron"))setIcon(b,icon,20,primary?0xffffffff:text,8);
        click(b,action);return b;
    }
    void setIcon(TextView v,String id,float size,int color,float gap){v.setCompoundDrawablesRelativeWithIntrinsicBounds(id==null?null:iconDrawable(id,size,color),null,null,null);v.setCompoundDrawablePadding(d(gap));}
    View iconButton(String id,String desc,int ink,float size,Runnable action){
        android.widget.ImageView v=new android.widget.ImageView(context){@Override public CharSequence getAccessibilityClassName(){return "android.widget.Button";}};
        v.setScaleType(android.widget.ImageView.ScaleType.CENTER);v.setImageDrawable(iconDrawable(id,size,ink));v.setContentDescription(desc);v.setBackground(touch(0,999,0,0));
        v.setMinimumWidth(d(48));v.setMinimumHeight(d(48));click(v,action);return v;
    }
    void click(View v,Runnable action){v.setFocusable(true);v.setOnClickListener(b->action.run());}
    void enable(View v,boolean b,float disabled){v.setEnabled(b);v.setAlpha(b?1:disabled);}
    EditText field(String value,String hint,boolean multi,int max,Consumer<String> update){
        EditText e=new EditText(context);e.setInputType(InputType.TYPE_CLASS_TEXT|(multi?InputType.TYPE_TEXT_FLAG_MULTI_LINE:InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        e.setSingleLine(!multi);e.setHorizontallyScrolling(!multi);style(e,15,text,400);e.setHintTextColor(mutedText);
        e.setGravity(multi?Gravity.TOP|Gravity.START:Gravity.CENTER_VERTICAL|Gravity.START);
        e.setBackground(shape(bg,12,border,1));pad(e,12,10);e.setMinHeight(d(48));if(multi)e.setMinLines(2);
        if(max>0)e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setText(value);e.setHint(hint);line(e,22.5f);
        e.addTextChangedListener(new TextWatcher(){@Override public void beforeTextChanged(CharSequence s,int start,int c,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){update.accept(s.toString());}@Override public void afterTextChanged(Editable s){}});
        return e;
    }
    SeekBar range(int max,int progress,int color,IntConsumer change){return range(0,max,progress,color,change);}
    SeekBar range(int min,int max,int progress,int color,IntConsumer change){
        SeekBar bar=new SeekBar(context);pad(bar,7,0);bar.setMax(max);bar.setMin(min);bar.setProgress(progress);
        bar.setProgressTintList(ColorStateList.valueOf(color));bar.setThumbTintList(ColorStateList.valueOf(color));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(muted));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){@Override public void onProgressChanged(SeekBar b,int p,boolean user){if(user)change.accept(p);}
            @Override public void onStartTrackingTouch(SeekBar b){}@Override public void onStopTrackingTouch(SeekBar b){}});return bar;
    }
    FrameLayout centered(LinearLayout inner,int maxWidth){
        FrameLayout v=new FrameLayout(context){@Override protected void onMeasure(int w,int h){
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)inner.getLayoutParams();p.width=Math.min(MeasureSpec.getSize(w),d(maxWidth));super.onMeasure(w,h);
        }};v.addView(inner,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP|Gravity.CENTER_HORIZONTAL));return v;
    }
    /** Section sans boîte : une fine ligne en haut et de l’espace (pas de carte, pas de carte dans une carte). */
    LinearLayout card(){
        LinearLayout c=col();
        LayerDrawable rule=new LayerDrawable(new Drawable[]{new ColorDrawable(border)});
        rule.setLayerGravity(0,Gravity.TOP|Gravity.FILL_HORIZONTAL);rule.setLayerHeight(0,d(1));
        c.setBackground(rule);pad(c,0,14,0,14);return c;
    }
    void group(LinearLayout p,String section,boolean first){TextView h=text(section,13.6f,mutedText,600);add(p,h,first?6:14);gap(p,6);}
    void menuGroup(LinearLayout p,String section,float bottom){
        TextView h=text(section,13.6f,mutedText,600);
        LinearLayout.LayoutParams size=lp(MATCH,16);size.topMargin=d(14);size.bottomMargin=d(bottom);p.addView(h,size);
    }
    View choice(String name,String id,boolean selected,Runnable action){
        LinearLayout r=row();r.setMinimumHeight(d(48));r.setBackground(touch(0,12,selected?violet:0,selected?1:0));pad(r,11,5);
        r.setClipChildren(false);if(id!=null){r.addView(icon(id,20,selected?white:text),lp(20,20));gap(r,10);}
        TextView t=text(name,15,selected?white:text,400);line(t,22.5f);
        Paint.FontMetricsInt m=t.getPaint().getFontMetricsInt();int extra=Math.max(0,d(22.5f)-(m.descent-m.ascent));
        t.setPadding(0,extra/2,0,extra-extra/2);grow(r,t);
        r.setSelected(selected);r.setContentDescription(name);click(r,action);return r;
    }
    View art(Svg svg,float alpha){View v=new View(context){@Override protected void onDraw(Canvas c){svg.fit(c,0,0,getWidth(),getHeight(),false);}};v.setAlpha(alpha);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;}
}
