package io.github.initdv.lectura;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Extract a bounded set of standalone vector cards from one checked composite catalogue. */
final class AtlasSvg {
    private static final String NS="http://www.w3.org/2000/svg";
    private AtlasSvg(){}

    static Map<String,byte[]> extraire(byte[] source,int attendu)throws IOException{
        try{
            XmlPullParser parser=Xml.newPullParser();parser.setInput(new java.io.ByteArrayInputStream(source),"UTF-8");
            int event;do{event=parser.next();}while(event!=XmlPullParser.START_TAG&&event!=XmlPullParser.END_DOCUMENT);
            if(event!=XmlPullParser.START_TAG||!"svg".equals(parser.getName())||!NS.equals(parser.getNamespace()))
                throw new IOException("Atlas SVG : racine du catalogue invalide.");
            int depth=parser.getDepth();String style=null,defs=null;
            LinkedHashMap<String,String> groupes=new LinkedHashMap<>();
            while(true){
                event=parser.next();
                if(event==XmlPullParser.END_TAG&&parser.getDepth()==depth)break;
                if(event!=XmlPullParser.START_TAG||parser.getDepth()!=depth+1)continue;
                String name=parser.getName();
                if("style".equals(name))style=serialiser(parser,false);
                else if("defs".equals(name))defs=serialiser(parser,false);
                else if("g".equals(name)&&"1".equals(parser.getAttributeValue(null,"data-drawing"))){
                    String id=parser.getAttributeValue(null,"id");
                    if(id==null||!id.matches("[a-z0-9]+(?:-+[a-z0-9]+)*")||groupes.containsKey(id))
                        throw new IOException("Atlas SVG : identifiant de dessin invalide ou répété.");
                    groupes.put(id,serialiser(parser,true));
                }
            }
            if(style==null||defs==null||groupes.size()!=attendu)
                throw new IOException("Atlas SVG : catalogue incomplet.");
            LinkedHashMap<String,byte[]> result=new LinkedHashMap<>();
            String prefix="<svg xmlns=\""+NS+"\" width=\"420\" height=\"248\" viewBox=\"0 0 420 248\">"+style+defs+
                "<g transform=\"translate(58.444444 0) scale(1.3777778)\">";
            for(Map.Entry<String,String> groupe:groupes.entrySet()){
                String svg=prefix+groupe.getValue()+"</g></svg>";
                result.put(groupe.getKey(),svg.getBytes(StandardCharsets.UTF_8));
            }
            return result;
        }catch(XmlPullParserException e){throw new IOException("Atlas SVG : XML invalide.",e);}
    }

    private static String serialiser(XmlPullParser parser,boolean retirerTransform)throws IOException,XmlPullParserException{
        StringWriter output=new StringWriter();XmlSerializer serializer=Xml.newSerializer();serializer.setOutput(output);
        serializer.setPrefix("",NS);int rootDepth=parser.getDepth(),event=parser.getEventType();
        while(true){
            if(event==XmlPullParser.START_TAG){
                String namespace=parser.getNamespace();if(namespace==null||namespace.isEmpty())namespace=NS;
                serializer.startTag(namespace,parser.getName());
                for(int i=0;i<parser.getAttributeCount();i++){
                    String name=parser.getAttributeName(i);
                    if(retirerTransform&&parser.getDepth()==rootDepth&&"transform".equals(name))continue;
                    String uri=parser.getAttributeNamespace(i);
                    serializer.attribute(uri==null?"":uri,name,parser.getAttributeValue(i));
                }
            }else if(event==XmlPullParser.TEXT){serializer.text(parser.getText());}
            else if(event==XmlPullParser.CDSECT){serializer.cdsect(parser.getText());}
            else if(event==XmlPullParser.ENTITY_REF){serializer.entityRef(parser.getName());}
            else if(event==XmlPullParser.END_TAG){
                String namespace=parser.getNamespace();if(namespace==null||namespace.isEmpty())namespace=NS;
                serializer.endTag(namespace,parser.getName());
                if(parser.getDepth()==rootDepth)break;
            }
            event=parser.next();
        }
        serializer.flush();return output.toString();
    }
}
