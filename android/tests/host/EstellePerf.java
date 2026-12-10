package io.github.initdv.lectura;

import java.io.File;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Host-only timing of the real, pinned Estelle pack. No phrase cache or playback. */
public final class EstellePerf {
    private static final long SEED=84_973_151L;
    private static final String[] TEXT={
        "Le prisme optique sépare les couleurs de la lumière blanche.",
        "À 8 h 30, les enfants traversent la place avant de rentrer chez eux.",
        "Lorsque la pluie s’arrête, on entend le vent dans les arbres.",
        "Nous posons la tasse et le cahier sur la grande table en bois.",
        "La fenêtre donne sur une cour silencieuse, loin de la rue.",
        "En reculant de quelques pas, le dessin devient plus facile à lire.",
        "Avant de reprendre, vérifions ensemble la dernière mesure.",
        "Tu veux venir ce soir ?"
    };
    private static final class Bloc {
        final float[] pcm;final long ns;
        Bloc(float[] pcm,long ns){this.pcm=pcm;this.ns=ns;}
    }
    private static Bloc decoder(Pocket voice,float[] latent)throws Exception {
        long t=System.nanoTime();float[] pcm=voice.decode(latent);
        if(pcm.length!=latent.length/Mimi.LATENT*Mimi.SAMPLES_PER_LATENT)throw new AssertionError("Taille PCM divergente");
        return new Bloc(pcm,System.nanoTime()-t);
    }
    private static final class Mesure {
        final MessageDigest hash=MessageDigest.getInstance("SHA-256");
        long gen,dec,frames;
        Mesure()throws Exception{}
        void append(Bloc bloc){
            if(bloc.pcm.length==0)throw new AssertionError("Phrase vide");
            float peak=0;
            for(float f:bloc.pcm){
                if(!Float.isFinite(f))throw new AssertionError("PCM non fini");
                peak=Math.max(peak,Math.abs(f));
                int v=Float.floatToRawIntBits(f);
                hash.update((byte)v);hash.update((byte)(v>>>8));hash.update((byte)(v>>>16));hash.update((byte)(v>>>24));
            }
            if(peak<.003f)throw new AssertionError("Phrase muette");
            dec+=bloc.ns;frames+=bloc.pcm.length;
        }
    }
    private static Mesure corpus(Pocket voice,Random noise,ExecutorService worker)throws Exception {
        noise.setSeed(SEED);
        Mesure m=new Mesure();Future<Bloc> pending=null;
        for(String phrase:TEXT){
            long t=System.nanoTime();float[] latent=voice.latents(phrase);m.gen+=System.nanoTime()-t;
            if(worker==null)m.append(decoder(voice,latent));
            else{
                if(pending!=null)m.append(pending.get());
                pending=worker.submit(()->decoder(voice,latent));
            }
        }
        if(pending!=null)m.append(pending.get());
        return m;
    }
    private static void shutdown(ExecutorService worker){
        if(worker==null)return;
        worker.shutdownNow();boolean interrupted=false;
        // The JNI sessions must outlive the worker even if the caller was interrupted.
        try{
            while(!worker.isTerminated())try{worker.awaitTermination(1,TimeUnit.SECONDS);}
            catch(InterruptedException e){interrupted=true;}
        }finally{if(interrupted)Thread.currentThread().interrupt();}
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=7)throw new IllegalArgumentException("pack mode threads-génération threads-décodeur prepack arena passages");
        File pack=new File(args[0]);String mode=args[1];int g=Integer.parseInt(args[2]),d=Integer.parseInt(args[3]),n=Integer.parseInt(args[6]);
        if(!mode.matches("(?:reference|deux-fils|prepack|arena|pipeline|reference-fin)")||g<1||g>4||d<1||d>4||n<1||n>5)
            throw new IllegalArgumentException("Profil invalide");
        boolean prepack=Boolean.parseBoolean(args[4]),arena=Boolean.parseBoolean(args[5]);
        Random noise=new Random(SEED);long start=System.nanoTime();
        try(Pocket voice=new Pocket(pack,g,d,prepack,arena,noise)){
            double load=(System.nanoTime()-start)/1e6;
            ExecutorService worker=mode.equals("pipeline")?Executors.newSingleThreadExecutor():null;
            try{
                for(int i=0;i<n;i++){
                    long t=System.nanoTime();Mesure m=corpus(voice,noise,worker);double total=(System.nanoTime()-t)/1e6;
                    StringBuilder sha=new StringBuilder();for(byte b:m.hash.digest())sha.append(String.format(Locale.ROOT,"%02x",b&255));
                    System.out.printf(Locale.ROOT,"%s\t%d\t%d\t%b\t%b\t%d\t%.3f\t%.3f\t%.3f\t%.3f\t%d\t%s%n",
                        mode,g,d,prepack,arena,i+1,load,m.gen/1e6,m.dec/1e6,total,m.frames,sha);
                }
            }finally{shutdown(worker);}
        }
    }
}
