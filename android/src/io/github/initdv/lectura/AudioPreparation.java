package io.github.initdv.lectura;

import android.speech.tts.Voice;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.json.JSONObject;
import static io.github.initdv.lectura.Refs.object;

/** Prepares one scene on the caller's worker; does not schedule or start playback. */
final class AudioPreparation {
    @FunctionalInterface interface Preview {void show(Result result,long frames);}
    @FunctionalInterface interface Labels {String text(String key,Object... args);}

    static final class Request {
        final Project project;
        final String text,lang;
        final boolean silent,automatic,localReady;
        final List<String> choices;
        final JSONObject personal;
        final Voice systemVoice;
        final File audio,cache;

        Request(Project project,String text,String lang,boolean silent,boolean automatic,List<String> choices,
                JSONObject personal,Voice systemVoice,boolean localReady,File audio,File cache){
            this.project=project;this.text=text;this.lang=lang;this.silent=silent;this.automatic=automatic;
            this.choices=choices;this.personal=personal;this.systemVoice=systemVoice;this.localReady=localReady;
            this.audio=audio;this.cache=cache;
        }
    }

    static final class Result implements AutoCloseable {
        final Pcm pcm;
        final List<Script.Segment> segments;
        final Script.Terminal terminal;
        final Performance performance;
        final AichaTrack aicha;
        final String voiceUsed;

        Result(Pcm pcm,List<Script.Segment> segments,Script.Terminal terminal,Performance performance,AichaTrack aicha,String voiceUsed){
            this.pcm=pcm;this.segments=segments;this.terminal=terminal;this.performance=performance;this.aicha=aicha;this.voiceUsed=voiceUsed;
        }
        @Override public void close(){if(pcm!=null)pcm.close();}
    }

    private final Refs refs;
    private final Hd hd;
    private final Talk talk;

    AudioPreparation(Refs refs,Hd hd,Talk talk){this.refs=refs;this.hd=hd;this.talk=talk;}

    /** The receiver owns the final PCM only if delivery accepts it. Preview results never own a PCM. */
    void run(Request request,Labels labels,Hd.Progress progress,Predicate<Result> deliver,Consumer<Exception> fail){
        run(request,labels,progress,deliver,fail,null,null);
    }
    void run(Request request,Labels labels,Hd.Progress progress,Predicate<Result> deliver,Consumer<Exception> fail,
             ProgressivePlayback stream,Preview preview){
        Pcm decoded=null;boolean delivered=false;
        try{
            Project cfg=request.project;String text=request.text,lang=request.lang;int cps=cfg.cps;
            Scene scene=new Scene(request);List<Script.Segment> segments;String spokenBy="";
            if(request.silent)segments=Script.timing(text,text.length()*1000./cps,1);
            else if(cfg.fileAudio){
                if(!request.audio.isFile())throw new IOException(labels.text("scene.err.sansAudio"));
                decoded=Pcm.decode(request.audio,request.cache);segments=cfg.subtitles?Script.locate(text,cfg.segments,true):null;
                if(segments==null)segments=Script.timing(text,decoded.duration(),0);
            }else {
                if(!request.automatic&&!request.choices.isEmpty()&&text.length()>SpeechPlan.MAX_TEXT)
                    throw new IOException(labels.text("voix.hd.err.tropLong","max",SpeechPlan.MAX_TEXT,"n",text.length()));
                Hd.Synthesis syn=null;Exception hdError=null;
                final boolean[] previewSent={false};
                VoiceRender.Prefix prefix=stream==null?null:new VoiceRender.Prefix(){
                    int seen,spoken;
                    long last;
                    @Override public void written(File file,long frames){}
                    @Override public void written(File file,long frames,List<Script.Segment> committed)throws IOException {
                        Script.Segment tail=committed.get(seen++);
                        if(tail.type==Script.SPOKEN&&tail.speechEnd>tail.from)spoken++;
                        if(frames<=last||!stream.wantsPrefix(frames,spoken))return;
                        // The renderer still owns its segments and will attach full expressions at finalisation.
                        List<Script.Segment> copy=new ArrayList<>(committed.size());
                        for(Script.Segment src:committed){
                            Script.Segment p=new Script.Segment(src.text,src.start,src.end,src.type);
                            p.from=src.from;p.to=src.to;p.speechEnd=src.speechEnd;p.cursor=src.cursor;copy.add(p);
                        }
                        Result upcoming=scene.prepare(copy,null,"estelle",frames*1000./ProgressivePlayback.RATE);
                        if(stream.open(file)){preview.show(upcoming,frames);last=frames;previewSent[0]=true;}
                    }
                };
                for(String id:request.choices){
                    try{
                        if(!hd.installed(hd.voice(id)))throw new IOException(labels.text("voix.hd.err.manquant"));
                        syn=hd.synth(text,id,cps,progress,id.equals("estelle")?prefix:null);spokenBy=id;break;
                    }catch(Exception e){
                        Pcm.interrupted();
                        if(!request.automatic||previewSent[0])throw e; // Never stitch a fallback voice to an audible prefix.
                        hdError=e;hd.close();
                    }
                }
                if(syn==null){
                    Voice v=request.systemVoice;
                    if(v==null){if(hdError!=null)throw hdError;
                        throw new IOException(labels.text(request.automatic?"android.voice.noAudio":request.localReady?"voix.err.aucune":"voix.err.absente"));}
                    syn=talk.render(request.cache,text,lang,object(refs.json("prononciation.json"),lang),v,cps,cfg.pitch,progress);spokenBy=v.getName();
                }
                decoded=syn.pcm;segments=syn.segments;
            }
            if(segments.isEmpty())throw new IOException(labels.text("scene.err.texteVide"));
            double duration=decoded!=null?decoded.duration():Math.max(1,request.silent?text.length()*1000./cps:segments.get(segments.size()-1).to);
            delivered=deliver.test(scene.prepare(segments,decoded,spokenBy,duration));
        }catch(Exception e){fail.accept(e);}finally{if(!delivered&&decoded!=null)decoded.close();}
    }

    private final class Scene {
        final Request request;
        final boolean lectrice;
        final Script.Keywords words;
        final Mood mood;
        Script.Terminal terminal;
        Scene(Request request){
            this.request=request;Project cfg=request.project;
            lectrice=AichaTrack.matches(refs.character(cfg.character));
            words=new Script.Keywords(refs,request.lang,request.personal);
            mood=new Mood(refs,request.lang,words,cfg.emotions,lectrice);
        }
        Result prepare(List<Script.Segment> segments,Pcm pcm,String spokenBy,double duration){
            Project cfg=request.project;String text=request.text,lang=request.lang;
            Script.reportExpressions(text,segments,cfg.segments);
            G2p.Profile phones=spokenBy.equals("siwis")?G2p.Profile.SIWIS:spokenBy.equals("kokoro-siwis")?G2p.Profile.KOKORO:G2p.Profile.PIPER;
            // Estelle always samples the same PCM envelope on the source clock, before and after sealing.
            AichaTrack aicha=lectrice?new AichaTrack(refs,text,segments,duration,mood,cfg.emotions,lang,phones,spokenBy.equals("estelle")?null:pcm):null;
            Performance performance=lectrice?null:new Performance(segments,mood,refs.rig());
            Pcm.interrupted();if(terminal==null)terminal=new Script.Terminal(text,words);Pcm.interrupted();
            return new Result(pcm,segments,terminal,performance,aicha,spokenBy);
        }
    }
}
