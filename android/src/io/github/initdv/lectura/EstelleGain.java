package io.github.initdv.lectura;

/** Estelle only. The soft knee has unit slope at entry and approaches -0.6 dBFS;
 * there is no hard clipping, look-ahead, or modification to the number of samples. */
final class EstelleGain {
    static final String SETTING="volumeEstelle";
    static final float DEFAULT_GAIN=1.30f;
    static final float KNEE=.66f, CEILING=.936f;
    static float limited(float x){
        float a=Math.abs(x);
        if(a<=KNEE)return x;
        float above=a-KNEE,range=CEILING-KNEE;
        return Math.copySign(KNEE+range*above/(range+above),x);
    }
    static short playback(short sample,float gain){
        if(gain==1)return sample;
        float original=Math.abs(sample/32768f),adjusted=original*gain;
        // The WAV already went through the render knee. Limit the additional
        // amplification without reducing a peak as the slider passes 100%.
        if(gain>1){
            float knee=Math.max(KNEE,original),above=adjusted-knee,headroom=CEILING-knee;
            if(above>0)adjusted=knee+(headroom>0?headroom*above/(headroom+above):0);
        }
        return (short)Math.round(Math.copySign(adjusted,sample)*32768f);
    }
    private EstelleGain(){}
}
