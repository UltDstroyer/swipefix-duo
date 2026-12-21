package dev.lena.swipefix;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public class Evaluate {
 public static void main(String[] args)throws Exception{
    Net.load(new FileInputStream("assets/q.bin"),true);
    Sequence q=Sequence.current=new Sequence(new FileInputStream("assets/r.bin"));
    Sequence.enabled=true;
    if(args.length==0){
        List<String> val=Files.readAllLines(Paths.get("val.tsv"));
        val.addAll(Files.readAllLines(Paths.get("validation.tsv")));
        float[] margins=new float[val.size()];int n=0;
        for(String row:val)margins[n++]=q.find(row.split("\t")[0]).margin;
        Arrays.sort(margins);
        Sequence.threshold=(float)Math.ceil(margins[n-1-n/400]+.01);
    }
    System.out.println("threshold "+Sequence.threshold);
    for(String file:(args.length==0?new String[]{"val","validation"}:args)){
        List<String> test=Files.readAllLines(Paths.get(file+".tsv"));
        int fixed=0,bad=0,wrong=0,cf=0,cb=0,cw=0,only=0,changed=0,wrongOnly=0;
        long[] ns=new long[test.size()];int i=0;
        for(int warm=0;warm<1500;warm++)Rules.fix(test.get(warm).split("\t")[1]);
        for(String row:test){
            String[] pair=row.split("\t");
            String clean=Rules.fix(pair[0]);
            long start=System.nanoTime();
            String result=Rules.fix(pair[1]);
            ns[i++]=System.nanoTime()-start;
            if(!clean.equals(pair[0]))bad++;
            if(!clean.equalsIgnoreCase(pair[0]))cb++;
            if(result.equalsIgnoreCase(pair[0]))cf++;
            else if(!result.equalsIgnoreCase(pair[1]))cw++;
            if(!q.find(pair[0]).apply(pair[0]).equals(pair[0]))changed++;
            String out=q.find(pair[1]).apply(pair[1]);
            if(out.equals(pair[0]))only++;
            else if(!out.equals(pair[1]))wrongOnly++;
            if(result.equals(pair[0]))fixed++;
            else if(!result.equals(pair[1]))wrong++;
        }
        System.out.printf("%s ignore case restored %d cleanChanged %d other %d. Sequence alone restored %d cleanChanged %d other %d%n",file,cf,cb,cw,only,changed,wrongOnly);
        Arrays.sort(ns);
        System.out.printf("%s total %d exact %d cleanChanged %d otherEdit %d p50 %d p95 %d p99 %d ns%n",file,i,fixed,bad,wrong,ns[i/2],ns[i*95/100],ns[i*99/100]);
    }
 }
}
