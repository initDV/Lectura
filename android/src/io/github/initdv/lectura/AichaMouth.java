package io.github.initdv.lectura;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static java.lang.Math.*;
import static io.github.initdv.lectura.AichaMotion.*;

/** Phonetic envelopes from aicha/mouth.js. Windows are in source milliseconds. */
final class AichaMouth {
    private static final String[] PHONES={"aɑæɐ","ɛeəɜɚɪ","ij","oɔœøɒ","uüyʊwɥ","mbp","fv","lnɲ","szʃʒ",".!?…",",;:"};
    private static final double[] WEIGHTS={1.8,1.65,1.65,1.8,1.7,.94,1.04,.99,1.04,.99,1.55,.9};
    private static final double[][] SHAPES={
        {1.02,3.42,.10,1.64,0,.12},{1.08,2.06,.01,.96,0,0},{1.17,1.04,0,.39,0,0},
        {.69,2.72,.79,1.28,0,0},{.52,1.58,1,.54,0,0},{.96,0,0,.04,0,0},
        {.91,.78,0,.28,1,0},{1,1.75,.05,.68,0,1},{1.03,.83,.21,.26,0,0},
        REST_MOUTH,REST_MOUTH,{.94,.92,.16,.32,0,0}
    };
    // Fermeture : b, p et la ponctuation. Elles gardent une ouverture plancher liée à la voyelle voisine, selon le niveau du son
    // (comme aicha/mouth.js) : une fermeture sur un son qui passe ne ferme pas la bouche. Le m reste une fermeture franche (nasale).
    // Sans son, toute fermeture reste fermée.
    private static final double FERMETURE_FRAC=.35, FERMETURE_MAX=.8;
    private static final class Phone extends Interval {
        final double[] form;final boolean closed;
        Phone(double a,double b,double[] form,boolean closed){super(a,b);this.form=form;this.closed=closed;}
    }
    private static final class Phrase extends Interval {
        final List<Phone> phones;
        Phrase(double a,double b,List<Phone> phones){super(a,b);this.phones=phones;}
    }
    private final List<Phrase> track=new ArrayList<>();
    static String english(String s){return s.toLowerCase(Locale.ROOT).replaceAll("oo|ou","u").replaceAll("ee|ea","i").replace("ph","f").replaceAll("sh|ch","ʃ");}
    void add(String phonemes,double start,double end){
        if(end<=start)return;
        var counts=new ArrayList<Phone>();double total=0;
        for(int i=0;i<phonemes.length();){
            int c=phonemes.codePointAt(i);i+=Character.charCount(c);
            if(!Character.isLetter(c)&&".!?…,;:".indexOf(c)<0)continue;
            int type=0;while(type<PHONES.length&&PHONES[type].indexOf(c)<0)type++;
            double next=total+WEIGHTS[type];
            boolean closed=SHAPES[type][1]<.1&&(c=='b'||c=='p'||".!?…,;:".indexOf(c)>=0);
            counts.add(new Phone(total,next,SHAPES[type],closed));total=next;
        }
        if(counts.isEmpty())return;
        var phones=new ArrayList<Phone>(counts.size());
        for(Phone p:counts)phones.add(new Phone(start+(end-start)*(p.start/total),start+(end-start)*(p.end/total),p.form,p.closed));
        track.add(new Phrase(start,end,phones));
    }
    private static double[] blend(double[] a,double[] b,double u){double[] v=new double[a.length];for(int i=0;i<v.length;i++)v[i]=mix(a[i],b[i],u);return v;}
    double[] atTime(double ms,double gain){
        if(gain<=0)return REST_MOUTH;
        Phrase phrase=at(track,ms);Phone p=phrase==null?null:at(phrase.phones,ms);if(p==null)return REST_MOUTH;
        double span=p.end-p.start;Phone before=at(phrase.phones,p.start-.0001),after=at(phrase.phones,p.end);
        double in=min(22,min(span*.27,(before==null?span:before.end-before.start)*.34));
        double out=min(22,min(span*.27,(after==null?span:after.end-after.start)*.34));
        double[] form=ms-p.start<in?blend(before==null?REST_MOUTH:before.form,p.form,smooth(p.start-in,p.start+in,ms)):
            p.end-ms<out?blend(p.form,after==null?REST_MOUTH:after.form,smooth(p.end-out,p.end+out,ms)):p.form;
        if(p.closed){
            double voisin=max(before==null?0:before.form[1],after==null?0:after.form[1]);
            double plancher=min(FERMETURE_MAX,FERMETURE_FRAC*voisin)*smooth(.25,.6,gain);
            if(plancher>form[1]){form=form.clone();form[1]=plancher;}  // copie : les formes sont partagées
        }
        double edge=min(37,(phrase.end-phrase.start)*.22),k=bound(gain)*smooth(phrase.start,phrase.start+edge,ms)*(1-smooth(phrase.end-edge,phrase.end,ms));
        return blend(REST_MOUTH,form,k);
    }

    /** A small, deterministic PCM window for long files and for Estelle's growing prefix.
     * Unlike the robot's viseme/FFT, the gain depends neither on a previous peak nor on render cadence. */
    static final class PcmLevel {
        private final Pcm pcm;
        private final int window;
        private final short[] samples;
        private long last=-1;
        private double level;
        PcmLevel(Pcm pcm){
            this.pcm=pcm;window=max(1,pcm.rate*20/1000);samples=new short[window*pcm.channels];
        }
        double at(double ms){
            long end=min(pcm.frames,(long)(ms*pcm.rate/1000));
            if(end<=0)return 0;
            if(end==last)return level;
            long start=max(0,end-window);int n;
            try{n=pcm.read(start,samples,(int)(end-start));}catch(IOException ignored){return 0;}
            if(n<=0)return 0;
            double rms=0;
            for(int c=0;c<pcm.channels;c++){
                double sum=0;for(int i=c;i<n*pcm.channels;i+=pcm.channels)sum+=square(samples[i]/32768.);
                rms=max(rms,sqrt(sum/n));
            }
            // Soft syllables still read visibly; true silence and the noise floor don't drive the rig.
            level=.33*smooth(.0018,.016,rms)+.67*smooth(.014,.15,rms);last=end;
            return level;
        }
    }
}
