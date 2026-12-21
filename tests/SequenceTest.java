package dev.lena.swipefix;
import java.io.*;
public class SequenceTest {
 public static void main(String[] args)throws Exception{
    Net.load(new FileInputStream("assets/q.bin"),true);
    Sequence q=Sequence.current=new Sequence(new FileInputStream("assets/r.bin"));
    Sequence.enabled=true;
    int[] counts=new int[7];
    for(int i=0;i<7812*512;i++)counts[q.weight(i)+3]++;
    System.out.println(java.util.Arrays.toString(counts));
    if(counts[3]==0 || counts[0]==0 || counts[6]==0)throw new AssertionError();
    float[] probe=new float[128];
    for(int k=0;k<128;k++)probe[k]=(k%9)-4;
    for(int b=0;b<7812*4;b++){
        float[] decoded=new float[128];
        q.add(b,decoded,0,1);
        float expected=0;
        for(int k=0;k<128;k++){
            int value=q.weight(b*128+k);
            if(value!=decoded[k])throw new AssertionError("mask");
            expected+=probe[k]*value;
        }
        if(expected!=q.dot(b,probe,0))throw new AssertionError("score");
    }
    Checks.check("Can you send me thee address?","Can you send me the address?");
    Checks.check("I want to book a table four two.","I want to book a table for two.");
    Checks.check("I want to book a table for two.","I want to book a table for two.");
    Checks.check("Can you tell me the phone number?","Can you tell me the phone number?");
    Checks.check("i have a question.","i have a question.");
    System.out.println("All 31248 blocks checked, "+Checks.count+" sentence checks passed");
    for(String s:new String[]{"I want to book a table for two.","I want to book a table four two.","I'm looking for a pizza ship.","I'm waiting four you.","I want to order a pizza.","Can you book a table four me?","Can you tell me the phone number?","I need to book a fight.","How soon will my uber be here?","I need to order a pizza.","I want to book a table for too.","Can you send me thee address?","What is thee phone number?","I would like to book a table four two."})
       System.out.println(s+" => "+Rules.fix(s)+" margin "+q.find(s).margin);
 }
}
