package io.github.initdv.lectura;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import org.json.JSONObject;

/** Local opt-in packs, isolated from the production model catalogue. */
final class BenchPacks {
    static final String PHONON_REV="87f56c5c66cf5c8bdd963b6f409a55a64760930f";
    enum Kind {
        INT8("estelle-int8",VoicePacks.ESTELLE.sha,Map.of("flow_lm_main.onnx",158_000_000L,"NOTICE.txt",48_000L)),
        PHONON("phonon-fr",PHONON_REV,Map.of("model.q8.gguf",80_000_000L,"config.json",100_000L,
            "tokenizer.json",2_000_000L,"default-voice.safetensors",4_000_000L,"NOTICE.txt",48_000L));
        final String id,revision;final Map<String,Long> limits;
        Kind(String id,String revision,Map<String,Long> limits){this.id=id;this.revision=revision;this.limits=limits;}
    }
    private BenchPacks(){}
    static File directory(File root,Kind kind){return new File(root,kind.id);}
    static JSONObject installed(File root,Kind kind)throws Exception {
        File dir=directory(root,kind);
        JSONObject m=new JSONObject(new String(Files.readAllBytes(new File(dir,"manifest.json").toPath()),StandardCharsets.UTF_8));
        verifyManifest(m,kind);
        for(var entry:kind.limits.entrySet()){
            File f=new File(dir,entry.getKey());long n=f.length();
            if(!f.isFile()||n<=0||n>entry.getValue())throw new IOException("Pack local incomplet : "+entry.getKey());
        }
        return m;
    }
    private static void verifyManifest(JSONObject m,Kind kind)throws Exception {
        if(m.optInt("format")!=1||!kind.id.equals(m.optString("id"))||!kind.revision.equals(m.optString("revision")))
            throw new IOException("Mauvais pack ou révision incompatible : "+kind.id);
        JSONObject hashes=m.getJSONObject("sha256");
        if(hashes.length()!=kind.limits.size())throw new IOException("Inventaire de pack invalide.");
        for(String name:kind.limits.keySet())if(!hashes.optString(name).matches("[0-9a-f]{64}"))throw new IOException("Empreinte manquante : "+name);
    }
    static void install(File root,Kind kind,InputStream stream)throws Exception {
        long limit=kind.limits.values().stream().mapToLong(Long::longValue).sum()+65_536;
        File archive=File.createTempFile(kind.id,".zip.part",root),staged=null;
        try {
            try(FileOutputStream out=new FileOutputStream(archive)){copy(stream,out,limit);}
            try(ZipFile zip=new ZipFile(archive)){
                Set<String> names=new HashSet<>();
                var items=zip.entries();while(items.hasMoreElements()){
                    var entry=items.nextElement();String name=entry.getName();long n=entry.getSize();
                    long cap=name.equals("manifest.json")?16_384:kind.limits.getOrDefault(name,0L);
                    if(!names.add(name)||entry.isDirectory()||n<=0||n>cap)throw new IOException("Entrée de pack inattendue : "+name);
                }
                if(names.size()!=kind.limits.size()+1||!names.contains("manifest.json"))throw new IOException("Archive vocale incomplète.");
                JSONObject m;
                try(InputStream in=zip.getInputStream(zip.getEntry("manifest.json"))){m=new JSONObject(new String(Refs.read(in,16_384),StandardCharsets.UTF_8));}
                verifyManifest(m,kind);JSONObject hashes=m.getJSONObject("sha256");
                staged=Files.createTempDirectory(root.toPath(),kind.id+"-").toFile();
                for(String name:kind.limits.keySet()){
                    File dst=new File(staged,name);
                    try(InputStream in=zip.getInputStream(zip.getEntry(name));FileOutputStream out=new FileOutputStream(dst)){
                        if(copy(in,out,kind.limits.get(name))!=zip.getEntry(name).getSize())throw new IOException("Longueur de fichier incohérente.");
                    }
                    if(!VoicePacks.sha256(dst).equals(hashes.getString(name)))throw new IOException("Fichier corrompu : "+name);
                }
                Pcm.interrupted();VoiceBench.writeUtf8(new File(staged,"manifest.json"),m.toString());
            }
            File target=directory(root,kind);
            Pcm.interrupted();VoicePacks.erase(target);Files.move(staged.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE);
        } finally {archive.delete();if(staged!=null)VoicePacks.erase(staged);}
    }
    private static long copy(InputStream in,FileOutputStream out,long limit)throws IOException {
        byte[] bytes=new byte[65_536];long n=0;
        for(int k;(k=in.read(bytes))!=-1;){Pcm.interrupted();if((n+=k)>limit)throw new IOException("Pack trop volumineux.");out.write(bytes,0,k);}
        return n;
    }
}
