package dev.lena.swipefix;
import java.util.*;
public class Bench {
 static String[] chats={"I want too go home.","I have too go!","I no what you mean.","I'm waiting four you.",
 "I have know idea what your doing.","lol 😭 that was wild.","nah i'm good thanks!","Your dog is here.",
 "I need two tickets.","Do you want to come too?","I miss you so much.","Are we still on for tonight?",
 "I'll be there in 5.","I don't thing that's write.","👍","ok see you soon!"};
 static volatile String sink;
 static void run(boolean model){
    long[] times=new long[20000];
    for(int i=-5000;i<times.length;i++){
        String s=chats[(i+5000)%chats.length];
        long start=System.nanoTime();
        sink=model?Context.fix(s):Rules.fix(s);
        if(i>=0)times[i]=System.nanoTime()-start;
    }
    Arrays.sort(times);
    System.out.printf(Locale.ROOT,"%s p50 %.2f us p95 %.2f us p99 %.2f us%n",model?"Model":"Full",times[10000]/1e3,times[19000]/1e3,times[19800]/1e3);
 }
 public static void main(String[] args){
    long start=System.nanoTime();
    sink=Context.fix(chats[0]);
    System.out.println("First model call us "+(System.nanoTime()-start)/1000);
    for(String s:chats)System.out.println(s+" -> "+Rules.fix(s));
    run(true);run(false);
 }
}
