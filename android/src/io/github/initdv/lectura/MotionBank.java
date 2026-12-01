package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import static io.github.initdv.lectura.AichaMotion.*;
import static java.lang.Math.*;

/** Native reader of the authored Web keyframes, with the same source-clock scheduler. */
final class MotionBank {
    private static final String[] AXES={"arm","flex","palm","wrist","point","arm2","flex2","palm2","wrist2","weight","hip","settle","breath","neck","tilt","yaw","pitch","gx","gy",
        "inner","outer","asym","lids","focus","blink","blink2","stepX","stepZ","lift","heel","roll","heel2","adjust","sleeve"};
    private static final int ARM=0,FLEX=1,PALM=2,WRIST=3,POINT=4,WEIGHT=9,HIP=10,SETTLE=11,BREATH=12,NECK=13,TILT=14,YAW=15,PITCH=16,GX=17,GY=18,
        INNER=19,OUTER=20,ASYM=21,LIDS=22,FOCUS=23,BLINK=24,BLINK2=25,STEP_X=26,STEP_Z=27,LIFT=28,HEEL=29,ROLL=30,HEEL2=31,ADJUST=32,SLEEVE=33;
    private static final Set<String> ACCENTS=Set.of("accent","rejouit","hoche","nuance"), SANS_MAIN=Set.of("ecoute","question","hoche","accent");
    private final Map<String,List<Clip>> families=new HashMap<>();
    private static final class Clip {
        final String id,family,tag;final double duration;final int weight;final double[][] frames;
        Clip(JSONObject data){
            id=data.optString("id");family=data.optString("famille");tag=data.optString("tag");duration=data.optDouble("duree");weight=data.optInt("poids");
            JSONArray poses=data.optJSONArray("poses");frames=new double[poses.length()][AXES.length+1];
            for(int i=0;i<frames.length;i++)for(int j=0;j<frames[i].length;j++)frames[i][j]=poses.optJSONArray(i).optDouble(j);
        }
    }
    MotionBank(JSONObject data){
        JSONArray axes=data.optJSONArray("canaux"),clips=data.optJSONArray("clips");
        if(axes==null||clips==null||axes.length()!=AXES.length||clips.length()!=100)throw new IllegalArgumentException("Banque de mouvements invalide");
        for(int i=0;i<AXES.length;i++)if(!AXES[i].equals(axes.optString(i)))throw new IllegalArgumentException("Canal de mouvement incompatible");
        for(int i=0;i<clips.length();i++){
            Clip clip=new Clip(clips.optJSONObject(i));families.computeIfAbsent(clip.family,k->new ArrayList<>()).add(clip);
        }
    }
    private static final class Alea {
        private int x;
        Alea(String text,int salt){x=salt;for(int i=0;i<text.length();i++)x=(x^text.charAt(i))*16777619;if(x==0)x=1;}
        double next(){x^=x<<13;x^=x>>>17;x^=x<<5;return Integer.toUnsignedLong(x)/4294967296.;}
    }
    private final class Select {
        final Alea random;final Map<String,Double> last=new HashMap<>();String previous="";
        Select(Alea random){this.random=random;}
        Clip choose(String family,String tag,double now){
            List<Clip> candidates=families.get(family);int total=0;
            for(Clip c:candidates)if(!c.id.equals(previous)&&now-last.getOrDefault(c.id,Double.NEGATIVE_INFINITY)>=7)total+=weight(c,tag);
            boolean cooldown=total!=0;
            if(!cooldown)for(Clip c:candidates)if(!c.id.equals(previous))total+=weight(c,tag);
            double take=random.next()*total;
            for(Clip c:candidates){
                if(c.id.equals(previous)||(cooldown&&now-last.getOrDefault(c.id,Double.NEGATIVE_INFINITY)<7))continue;
                take-=weight(c,tag);if(take<0){previous=c.id;last.put(c.id,now);return c;}
            }
            throw new IllegalStateException("Pas de mouvement compatible : "+family);
        }
        private int weight(Clip c,String tag){return c.weight*(c.tag.equals(tag)?6:1);}
    }
    static final class Event extends Interval {
        private final Clip clip;
        final int side;final double strength;
        Event(Clip c,double a,double b,int side,double strength){super(a,min(b,a+c.duration));clip=c;this.side=side;this.strength=strength;}
        String id(){return clip.id;}
        String family(){return clip.family;}
        void sample(double t,double[] out){
            double u=(t-start)/(end-start);double[][] poses=clip.frames;int i=1;
            while(i<poses.length-1&&poses[i][0]<u)i++;
            double[] a=poses[i-1],b=poses[i];double k=smooth(a[0],b[0],u);
            for(int c=0;c<out.length;c++)out[c]=mix(a[c+1],b[c+1],k);
        }
    }
    Track track(Plan plan,String text){return new Track(plan,text);}
    final class Track {
        final List<Event> speech=new ArrayList<>(),micro=new ArrayList<>();
        private final Plan plan;
        private final Alea random;
        private final Select chooseMicro;
        private final double[] v=new double[AXES.length];
        private double next;
        Track(Plan plan,String text){
            this.plan=plan;Alea a=new Alea(text,0x811c9dc5);Select choose=new Select(a);
            double free=0;
            for(Cue cue:plan.cues){
                double span=cue.end-cue.start;String kind=cue.kind;
                if(span<.50||kind.equals("salut")||cue.start<free-1e-7||(cue.hand==0&&!SANS_MAIN.contains(kind)))continue;
                String tag=kind.equals("ecoute")&&at(plan.returns,cue.end+.12,cue.start)!=null?"reprise":kind;
                boolean accent=ACCENTS.contains(kind)||(!cue.punctuation.isEmpty()&&a.next()<.42);
                String family=kind.equals("question")?"question":kind.equals("ecoute")?"transition":accent?"ponctuation":"parole";
                Clip clip=choose.choose(family,accent&&!cue.punctuation.isEmpty()?cue.punctuation:tag,cue.start);
                double start=cue.start+(family.equals("question")||accent?max(0,span-clip.duration):0);
                Event e=new Event(clip,start,cue.end,cue.hand==0?cue.side:cue.hand,(.81+.19*a.next())*smooth(.34,.90,span));
                speech.add(e);free=e.end+.13;
            }
            random=new Alea(text,0x24af1823);chooseMicro=new Select(random);next=5+10*random.next();
        }
        void extend(double t){
            while(next<=t){
                double start=next,end=start+2;
                boolean speaks=at(plan.speech,end,start)!=null,walks=at(plan.walks,end,start-.12)!=null;
                double sample=random.next();
                String family=walks||sample<(speaks?.57:.29)?"visage":sample<(speaks?.86:.65)?"jambes":"parasite";
                Clip clip=chooseMicro.choose(family,speaks&&!family.equals("jambes")?"speech":"quiet",start);
                micro.add(new Event(clip,start,end,random.next()<.5?-1:1,(speaks?.72:1)*(.74+.26*random.next())));next+=5+10*random.next();
            }
        }
        void apply(Pose p,double ms,double gain,boolean forced,boolean glasses){
            if(gain==0)return;
            double t=max(0,ms/1000);extend(t);
            layer(p,at(speech,t),t,gain,forced,glasses);layer(p,at(micro,t),t,gain,forced,glasses);
        }
        private void arms(Pose p,boolean left,boolean other,double amount){
            int o=other?5:0;double g=amount*(1-bound(left?p.hancheL:p.hancheR));
            if(left){
                p.armL=bound(p.armL+g*v[ARM+o],-20,47);p.flexL=bound(p.flexL+g*v[FLEX+o]*(1-.68*smooth(12,74,p.flexL)),0,112);
                p.openL=max(p.openL,bound(g*v[PALM+o]));p.wristL=bound(p.wristL+g*v[WRIST+o],-19,19);
                if(!other)p.indexL=max(p.indexL,bound(g*v[POINT]));
            }else{
                p.armR=bound(p.armR+g*v[ARM+o],-20,47);p.flexR=bound(p.flexR+g*v[FLEX+o]*(1-.68*smooth(12,74,p.flexR)),0,99);
                p.openR=max(p.openR,bound(g*v[PALM+o]));p.wristR=bound(p.wristR+g*v[WRIST+o],-19,19);
                if(!other)p.indexR=max(p.indexR,bound(g*v[POINT]));
            }
        }
        private void layer(Pose p,Event e,double t,double gain,boolean forced,boolean glasses){
            if(e==null)return;
            e.sample(t,v);double g=min(1.08,gain*e.strength),body=g*(1-.94*p.marche);int side=e.side;
            if(!e.family().equals("visage")){
                arms(p,side<0,false,body);arms(p,side>=0,true,body);
                p.weight+=body*side*v[WEIGHT];p.hip+=body*side*v[HIP];p.settle+=body*v[SETTLE];
                p.breath+=body*v[BREATH];p.neck+=body*side*v[NECK];p.tilt+=body*side*v[TILT];
                p.yaw=bound(p.yaw+body*side*v[YAW],-19,19);p.pitch=bound(p.pitch+body*v[PITCH],-13,13);
                double adjust=v[ADJUST]*body;
                if(glasses){p.lunettes=max(p.lunettes,adjust);p.ajuste-=.8*adjust;}
                p.ourlet=max(p.ourlet,max(body*v[SLEEVE],glasses?0:adjust));
                if(e.family().equals("jambes")){
                    Foot f=side<0?p.stepL:p.stepR,other=side<0?p.stepR:p.stepL;double lift=max(0,body*v[LIFT]);
                    f=new Foot(f.x+body*side*v[STEP_X],f.z+body*v[STEP_Z],f.lift+lift,f.pitch+body*v[HEEL],f.roll+side*body*v[ROLL],f.grounded&&lift<.04);
                    other=new Foot(other.x,other.z,other.lift,other.pitch+body*v[HEEL2],other.roll,other.grounded);
                    p.stepL=side<0?f:other;p.stepR=side<0?other:f;
                }
            }
            if(!forced){
                p.gazeX=bound(p.gazeX+g*side*v[GX],-1.8,1.8);p.gazeY=bound(p.gazeY+g*v[GY],-1.04,1.12);
                p.inner=bound(p.inner+g*v[INNER],-1.12,1.16);p.outer=bound(p.outer+g*v[OUTER],-1.02,1.22);
                p.asym=bound(p.asym+g*side*v[ASYM],-.98,.98);p.lids=bound(p.lids+g*v[LIDS],-1,1);p.focus=bound(p.focus+g*v[FOCUS]);
                p.blinkL=max(p.blinkL,bound(g*v[side<0?BLINK:BLINK2]));p.blinkR=max(p.blinkR,bound(g*v[side<0?BLINK2:BLINK]));
            }
        }
    }
}
