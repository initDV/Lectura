package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Instrumentation only. A call returns one whole phrase to the shared WAV assembler. */
final class EstelleRust implements AutoCloseable {
    private long handle;
    EstelleRust(File directory,int threads)throws IOException {
        System.loadLibrary("estelle_rust_engine");
        System.loadLibrary("estelle_rust");
        handle=open(utf8(directory.getAbsolutePath()),threads);
        if(handle==0)throw new IOException("Session Estelle Rust absente.");
    }
    float[] generate(String text,long seed)throws IOException {
        Pcm.interrupted();
        if(handle==0)throw new IOException("Session Estelle Rust fermée.");
        float[] result=speak(handle,utf8(text),seed);
        Pcm.interrupted();
        if(result==null||result.length==0)throw new IOException("PCM Estelle Rust vide.");
        return result;
    }
    @Override public void close(){if(handle!=0){dispose(handle);handle=0;}}
    private static byte[] utf8(String s){
        if(s.indexOf('\0')>=0)throw new IllegalArgumentException("NUL dans le texte ou le chemin.");
        return (s+'\0').getBytes(StandardCharsets.UTF_8);
    }
    private static native long open(byte[] directory,int threads)throws IOException;
    private static native float[] speak(long handle,byte[] utf8,long seed)throws IOException;
    private static native void dispose(long handle);
}
