package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Gradium CPU C ABI. Complete phrase PCM returns to the common Lectura assembler. */
final class BenchPhonon implements AutoCloseable {
    static final int THREADS=2;
    private static boolean loaded;
    private long handle;
    private static synchronized void library()throws IOException {
        if(loaded)return;
        try{System.loadLibrary("benchphonon");loaded=true;}
        catch(LinkageError e){throw new IOException("Bibliothèque Phonon absente de cet APK ou ABI incompatible.",e);}
    }
    BenchPhonon(File dir)throws Exception {
        library();handle=open(utf8(dir.getPath()),THREADS);
        if(handle==0)throw new IOException("Phonon : aucun modèle chargé.");
    }
    private static byte[] utf8(String text){return (text+'\0').getBytes(StandardCharsets.UTF_8);}
    float[] generate(String text,long seed)throws IOException {
        Pcm.interrupted();float[] result=speak(handle,utf8(text),seed,Thread.currentThread());Pcm.interrupted();
        if(result==null||result.length==0)throw new IOException("Phonon : parole vide.");return result;
    }
    @Override public void close(){if(handle!=0){free(handle);handle=0;}}
    private static native long open(byte[] directory,int threads)throws IOException;
    private static native float[] speak(long handle,byte[] text,long seed,Thread owner)throws IOException;
    private static native void free(long handle);
}
