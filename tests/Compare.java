package dev.lena.swipefix;
import java.io.*;
import java.util.*;
public class Compare {
 static volatile int sink;
 static void test(Net net,int bits)throws Exception{
    int[][] rows=new int[200][4];
    try(Scanner in=new Scanner(new File("tests/scores"+bits+".txt"))){
        for(int[] row:rows){
            for(int j=0;j<4;j++)row[j]=in.nextInt();
            if(net.score(row[0],row[1],row[2])!=row[3])throw new AssertionError();
        }
    }
    long[] times=new long[1000];int sum=0;
    for(int j=-500;j<1000;j++){
        long t=System.nanoTime();
        for(int[] r:rows)sum+=net.score(r[0],r[1],r[2]);
        if(j>=0)times[j]=System.nanoTime()-t;
    }
    sink=sum;Arrays.sort(times);
    System.out.printf("%d-bit 200/200 matched, median ns/score %.1f%n",bits,times[500]/200.);
 }
 public static void main(String[] args)throws Exception{
    Net q=new Net(new FileInputStream("assets/q.bin"),true);
    Net i=new Net(new FileInputStream("tests/int8.bin"),false);
    test(q,2);test(i,8);
    Net.current=q;Net.enabled=true;
    Checks.main(args);
    for(String s:new String[]{"I want too go.","I need too go.","I need too know.","you have too try.","I hope too see you.","try too get some sleep.","I want too sleep.","I had too leave.","Can you hear me?","I know how you feel.","I have no idea.","I need two more.","I think that you know me.","I was there for you.","Are you here now?","I'll see you then.","we were there.","I will be there.","I'm here for you.","I want too much."}){
       Net.enabled=false;String base=Rules.fix(s);
       Net.enabled=true;String actual=Rules.fix(s);
       if(!actual.equals(base))System.out.println("Additional change "+s+" -> "+actual);
    }
    Bench.main(args);
 }
}
