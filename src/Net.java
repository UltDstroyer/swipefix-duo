package dev.lena.swipefix;
import java.io.*;
import java.util.*;

final class Net {
    static volatile Net current;
    static volatile boolean enabled;
    final int threshold;
    final String[] vocabulary=new String[1024];
    final String[][] pairs=new String[16][];
    final byte[] weights;
    final boolean packed;

    Net(InputStream stream,boolean packed)throws IOException{
        this.packed=packed;
        weights=new byte[packed?16512:66048];
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(stream))){
            threshold=in.readInt();
            for(int i=0;i<1024;i++)vocabulary[i]=in.readUTF();
            for(int i=0;i<16;i++)pairs[i]=in.readUTF().split(" ");
            in.readFully(weights);
            if(in.read()!=-1)throw new IOException("Unexpected model size");
        }
    }
    static synchronized void load(InputStream stream,boolean active){
        try{current=new Net(stream,true);enabled=active;}
        catch(IOException ex){current=null;enabled=false;}
    }
    int score(int l,int r,int g){
        int sum=0;
        if(packed){
            for(int i=0;i<8;i++){
                int a=weights[l*8+i],b=weights[r*8+i],c=weights[g*8+i];
                for(int shift=0;shift<8;shift+=2){
                    int h=2*(((a>>shift)&3)+((b>>shift)&3))-6;
                    sum+=Math.max(0,h)*(2*((c>>shift)&3)-3);
                }
            }
        }else{
            for(int i=0;i<32;i++)sum+=Math.max(0,weights[l*32+i]+weights[r*32+i])*weights[g*32+i];
        }
        return sum;
    }
    String predict(String left,String mid,String right){
        for(int g=0;g<16;g++){
            String[] p=pairs[g];
            if(!mid.equals(p[0])&&!mid.equals(p[1]))continue;
            int l=Arrays.binarySearch(vocabulary,left),r=Arrays.binarySearch(vocabulary,right);
            if(l<0||r<0)return null;
            int s=score(l,1024+r,2048+g);
            String word=p[s>0?1:0];
            return Math.abs(s)>=threshold && !mid.equals(word)?word:null;
        }
        return null;
    }
}
