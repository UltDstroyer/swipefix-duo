package dev.lena.swipefix;
import java.io.*;
public class DuoChecks {
    static int count;
    static void verify(boolean ok){if(!ok)throw new AssertionError("check "+count);count++;}
    public static void main(String[] args)throws Exception{
        Sequence.current=new Sequence(new FileInputStream("assets/r.bin"));
        Sequence.enabled=true;
        String s="Teh first. Can you send me thee adress?";
        Spelling p=new Spelling(Spelling.sentence(s));
        verify(p.source.equals(" Can you send me thee adress?"));
        p.offer(p.source.indexOf("adress"),6,"address",true,false,true);
        verify(p.apply().equals(" Can you send me thee address?"));
        verify(p.finish(s).equals("Teh first. Can you send me the address?"));
        verify(p.finish(s+"a").equals(s+"a"));
        Spelling a=new Spelling("teh adress.");
        a.offer(4,6,"address",true,false,true);
        a.offer(0,3,"the",true,false,true);
        verify(a.apply().equals("the address."));
        for(int i=0;i<3;i++){
            Spelling b=new Spelling("teh");
            b.offer(0,3,"the",i!=0,i==1,i!=2);
            verify(b.apply().equals("teh"));
        }
        for(String x:new String[]{"Teh","TEH","teh's","teh-o","tehx"}){
            Spelling b=new Spelling(x);b.offer(0,3,"the",true,false,true);
            verify(b.apply().equals(x));
        }
        for(String x:new String[]{"hey @bob.","abc@d.org","https://xyz.com","pass 5412.","","a/b."})verify(Spelling.sentence(x).isEmpty());
        verify(!Spelling.close("game","home"));
        verify(Spelling.close("adress","address"));
        verify(Spelling.close("teh","the"));
        verify(Spelling.close("home","hope"));
        System.out.println(count+" two-pass tests passed");
    }
}
