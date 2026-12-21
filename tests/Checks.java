package dev.lena.swipefix;
public class Checks {
    static int count;
    static void check(String s,String expected){
        String got=Rules.fix(s);
        if(!got.equals(expected)||!Rules.fix(got).equals(got))throw new AssertionError(s+" -> "+got);
        count++;
    }
    public static void main(String[] args){
        check("I have know idea what your doing.","I have no idea what you're doing.");
        check("I want to the store yesterday.","I went to the store yesterday.");
        check("I don't thing that's write.","I don't think that's right.");
        check("Your going to love this.","You're going to love this.");
        check("Teh first.  I dont know!  ","Teh first.  I don't know!  ");
        check("😭 i dont know?!","😭 I don't know?!");
        check("I should of done it.","I should have done it.");
        for(String s:new String[]{"Your dog is here.","I want to go tomorrow.","Your going away party.","@teh dont.","https://teh.org/a.","I write.","TEH.","","I fill a cup.","I saw your new car.","I have no idea.","teh "+new String(new char[520])+"."})check(s,s);
        check("I want too go home.","I want to go home.");
        check("I have too go!","I have to go!");
        check("I no what you mean.","I know what you mean.");
        check("I'm waiting four you.","I'm waiting for you.");
        for(String s:new String[]{"I need two tickets.","Do you want to come too?","I want TOO go.","nah i'm good thanks!","I miss you so much.","ok see you soon!","lol 😭 that was wild.","I want, too go."})check(s,s);
        if(Rules.delay("hello",false)!=-1||Rules.delay("hello",true)!=1500||Rules.delay("Hi! ",false)!=110)throw new AssertionError();
        System.out.println(count+" sentence checks and 3 timing checks passed");
    }
}
