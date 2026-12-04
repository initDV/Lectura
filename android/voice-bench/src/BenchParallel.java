package io.github.initdv.lectura;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Two isolated engines, 4-fragment blocks, at most 8 pending PCM arrays in source order. */
final class BenchParallel implements VoiceRender.Renderer,AutoCloseable {
    static final int BLOCK=4;
    interface Indexed {float[] generate(String phrase,int index)throws Exception;}
    private final Indexed[] engines;
    private final List<String> phrases;
    private final ExecutorService[] workers={worker(1),worker(2)};
    private final ArrayDeque<Future<float[]>> fifo=new ArrayDeque<>();
    private int scheduled,consumed;
    private static ExecutorService worker(int i){return Executors.newSingleThreadExecutor(job->new Thread(job,"Banc-bloc-"+i));}
    BenchParallel(List<String> phrases,Indexed one,Indexed two){
        this.phrases=phrases;engines=new Indexed[]{one,two};
        for(int i=0;i<2*BLOCK;i++)submit();
    }
    private void submit(){
        if(scheduled>=phrases.size())return;
        int i=scheduled++,w=i/BLOCK%2;
        fifo.add(workers[w].submit(()->{Pcm.interrupted();return engines[w].generate(phrases.get(i),i);}));
    }
    @Override public float[] generate(String text)throws Exception {
        if(consumed>=phrases.size()||!phrases.get(consumed).equals(text))throw new IOException("Bloc vocal désordonné.");
        try {float[] pcm=fifo.remove().get();consumed++;submit();return pcm;}
        catch(ExecutionException e){Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;if(cause instanceof Error)throw (Error)cause;throw e;}
    }
    @Override public void close(){
        for(var worker:workers)worker.shutdownNow();
        // JNI sessions must not be freed while a worker still executes them.
        boolean interrupted=false;
        for(var worker:workers)while(!worker.isTerminated())try{worker.awaitTermination(1,TimeUnit.SECONDS);}catch(InterruptedException e){interrupted=true;}
        if(interrupted)Thread.currentThread().interrupt();
    }
}
