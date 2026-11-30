package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipFile;

/** Explicit local import of the tested graph. Never modifies Estelle's downloaded base files. */
final class EstelleVariant {
    static final long ZIP_BYTES=46_390_216L;
    private static final long MAX_GRAPH=158_000_000L;
    private static final String ARCHIVE_SHA="e35361b3b76045650ba9e9fb235fede05668394febec6a713a44dd3f0ceada17";
    static final String GRAPH_SHA="ffeac1474140abecf1ca4d74fa0c496e7669b050e6a0ec114624fa1e6d2d6a3c";
    final File graph;
    EstelleVariant(File models){graph=new File(models,"estelle-int8-1.onnx");}
    boolean installed(){return graph.isFile()&&graph.length()>0&&graph.length()<MAX_GRAPH;}
    void install(InputStream source)throws IOException {
        File dir=graph.getParentFile();
        if(dir.getUsableSpace()<ZIP_BYTES+MAX_GRAPH+24L*1024*1024)
            throw new IOException("Espace insuffisant pour la variante Estelle INT8.");
        File archive=File.createTempFile("estelle-int8-",".part",dir),staged=null;
        try {
            copy(source,archive,ZIP_BYTES);
            if(!ARCHIVE_SHA.equals(VoicePacks.sha256(archive)))throw new IOException("Archive Estelle INT8 non reconnue (SHA-256). Aucun fichier remplacé.");
            try(ZipFile zip=new ZipFile(archive)){
                var entry=zip.getEntry("flow_lm_main.onnx");
                if(entry==null||entry.isDirectory()||entry.getSize()<=0||entry.getSize()>=MAX_GRAPH)
                    throw new IOException("Graphe Estelle INT8 manquant.");
                staged=File.createTempFile("estelle-graphe-",".part",dir);
                try(InputStream in=zip.getInputStream(entry)){copy(in,staged,entry.getSize());}
            }
            if(!GRAPH_SHA.equals(VoicePacks.sha256(staged)))throw new IOException("Graphe Estelle INT8 corrompu.");
            Pcm.interrupted();Files.move(staged.toPath(),graph.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{archive.delete();if(staged!=null)staged.delete();}
    }
    private static void copy(InputStream in,File target,long expected)throws IOException {
        if(in==null)throw new IOException("Archive Estelle INT8 illisible.");
        try(var out=Files.newOutputStream(target.toPath())){
            long count=0;byte[] bytes=new byte[65536];
            for(int n;(n=in.read(bytes))!=-1;){
                Pcm.interrupted();if((count+=n)>expected)throw new IOException("Taille du pack Estelle INT8 invalide.");
                out.write(bytes,0,n);
            }
            if(count!=expected)throw new IOException("Archive Estelle INT8 incomplète ou non reconnue.");
        }
    }
}
