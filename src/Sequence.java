package dev.lena.swipefix;
import java.io.*;
import java.util.*;
import java.util.regex.*;

final class Sequence {
    static final int N=7812, D=128;
    static volatile Sequence current;
    static volatile boolean enabled;
    static float threshold=791;
    private static final Pattern WORD=Pattern.compile("[A-Za-z]+(?:['’][A-Za-z]+)?");
    private final HashMap<String,Integer> ids=new HashMap<>(11000);
    private final String[] names=new String[N];
    private final short[][] near=new short[N][];
    private final byte[] weights;
    private final long[] live=new long[N*8];
    private final int[] starts=new int[N*4];
    private final float skip;
    Sequence(InputStream stream)throws IOException{
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(stream,65536))){
            skip=in.readUnsignedByte()/100f;
            ByteArrayOutputStream packed=new ByteArrayOutputStream(400000);
            byte[] buffer=new byte[128];
            for(int i=0;i<N;i++){
                names[i]=in.readUTF(); ids.put(names[i],i);
                short[] choices=near[i]=new short[in.readUnsignedShort()];
                for(int j=0;j<choices.length;j++)choices[j]=in.readShort();
                int values=0;
                for(int j=0;j<8;j++){
                    if((j&1)==0)starts[i*4+j/2]=packed.size()*4+values;
                    long mask=Long.reverseBytes(in.readLong());
                    live[i*8+j]=mask;
                    values+=Long.bitCount(mask);
                }
                int bytes=(values+3)/4;
                in.readFully(buffer,0,bytes);
                packed.write(buffer,0,bytes);
            }
            weights=packed.toByteArray();
            if(in.read()!=-1)throw new IOException("Unexpected size");
        }
    }
    int code(int pos){return 2*((weights[pos>>2]>>((pos&3)*2))&3)-3;}
    int weight(int offset){
        long mask=live[offset>>6],bit=1L<<(offset&63);
        if((mask&bit)==0)return 0;
        int pos=starts[offset>>7]+Long.bitCount(mask&(bit-1));
        if((offset&64)!=0)pos+=Long.bitCount(live[(offset>>6)-1]);
        return code(pos);
    }
    // Walk only live bits. Each 128-component block has one packed start index.
    void add(int block,float[] dest,int base,float scale){
        int pos=starts[block];
        for(int half=0;half<2;half++){
            for(long mask=live[block*2+half];mask!=0;mask&=mask-1)
                dest[base+half*64+Long.numberOfTrailingZeros(mask)]+=scale*code(pos++);
        }
    }
    float dot(int block,float[] state,int base){
        float sum=0;
        int pos=starts[block];
        for(int half=0;half<2;half++){
            for(long mask=live[block*2+half];mask!=0;mask&=mask-1)
                sum+=state[base+half*64+Long.numberOfTrailingZeros(mask)]*code(pos++);
        }
        return sum;
    }
    float score(int id,float[] left,int base,float[] right){
        return dot(id*4+2,left,base)+dot(id*4+3,right,0);
    }
    static class Edit{
        int start,end;float margin;String word;
        String apply(String s){return margin>=threshold?s.substring(0,start)+word+s.substring(end):s;}
    }
    Edit find(String s){
        Matcher m=WORD.matcher(s);
        int[] id=new int[48],start=new int[48],end=new int[48];
        int n=0;Edit best=new Edit();
        while(m.find()){
            if(n==48)return best;
            start[n]=m.start();end[n]=m.end();
            id[n++]=ids.getOrDefault(m.group().toLowerCase(Locale.ROOT),-1);
        }
        if(n<4)return best;
        float[] left=new float[n*D],right=new float[D];
        for(int i=1;i<n;i++){
            int prev=id[i-1];
            for(int k=0;k<D;k++)left[i*D+k]=.375f*left[(i-1)*D+k];
            if(prev>=0)add(prev*4,left,i*D,1);
        }
        // Forward neighbors only to the scoring step. Do not feed the skip into future states.
        float[] direct=new float[D];
        for(int i=n-1;i>=0;i--){
            int a=id[i];
            if(a>=0 && near[a].length>0 && s.regionMatches(start[i],names[a],0,end[i]-start[i])
              && (start[i]==0||Character.isWhitespace(s.charAt(start[i]-1)))
              && (end[i]==s.length() || " .?!,".indexOf(s.charAt(end[i]))>=0)){
                int prev=i>0?id[i-1]:-1, next=i+1<n?id[i+1]:-1;
                if(prev>=0)add(prev*4,left,i*D,skip);
                System.arraycopy(right,0,direct,0,D);
                if(next>=0)add(next*4+1,direct,0,skip);
                float original=score(a,left,i*D,direct);
                for(int b:near[a]){
                    float margin=score(b,left,i*D,direct)-original;
                    if(margin>best.margin){
                        best.margin=margin;best.word=names[b];best.start=start[i];best.end=end[i];
                    }
                }
            }
            for(int k=0;k<D;k++)right[k]*=.375f;
            if(a>=0)add(a*4+1,right,0,1);
        }
        return best;
    }
}
