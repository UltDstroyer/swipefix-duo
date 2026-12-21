package dev.lena.swipefix;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.lang.reflect.*;
public class Matched {
 static Object field(Sequence q,String key)throws Exception{
    Field f=Sequence.class.getDeclaredField(key);f.setAccessible(true);return f.get(q);
 }
 @SuppressWarnings("unchecked")
 public static void main(String[] args)throws Exception{
    Sequence q=new Sequence(new FileInputStream(args[0]));
    Map<String,Integer> ids=(Map<String,Integer>)field(q,"ids");
    short[][] near=(short[][])field(q,"near");
    ArrayList<Float> m=new ArrayList<>();
    for(String part:new String[]{"val","validation"})for(String row:Files.readAllLines(Paths.get(part+".tsv")))
        m.add(q.find(row.split("\t")[0]).margin);
    m.sort(Collections.reverseOrder());
    for(String part:new String[]{"test","noisy"}){
        List<String> data=Files.readAllLines(Paths.get(part+".tsv"));
        int cover=0,known=0,lead=0;
        int[] clean=new int[4],hit=new int[4],wrong=new int[4];int[] target={14,23,29,58};
        for(String row:data){
            String[] p=row.split("\t"),g=p[0].replace(".","").split(" "),b=p[1].replace(".","").split(" ");
            int i=0;while(g[i].equals(b[i]))i++;
            Integer orig=ids.get(g[i]),bad=ids.get(b[i]);
            if(orig!=null && bad!=null){
                known++;
                for(short j:near[bad])if(j==orig){cover++;break;}
            }
            Sequence.Edit a=q.find(p[0]),z=q.find(p[1]);
            boolean correct=z.word!=null && (p[1].substring(0,z.start)+z.word+p[1].substring(z.end)).equals(p[0]);
            if(correct)lead++;
            for(int k=0;k<target.length;k++){
                double t=Math.ceil(m.get(target[k])+.01);
                if(a.margin>=t)clean[k]++;
                if(z.margin>=t){if(correct)hit[k]++;else wrong[k]++;}
            }
        }
        System.out.printf("%s n=%d known=%d edge=%d correctTop=%d%n",part,data.size(),known,cover,lead);
        for(int k=0;k<target.length;k++)System.out.printf("validation budget %d/5836 threshold %.0f cleanChanged %d restored %d other %d%n",target[k],Math.ceil(m.get(target[k])+.01),clean[k],hit[k],wrong[k]);
    }
 }
}
