package dev.lena.swipefix;
public class PunctChecks {
    static int count;
    static void test(String in,String out){
        String got=Punctuation.fix(in,true);
        if(!out.equals(got)||!got.equals(Punctuation.fix(got,true)))throw new AssertionError(in+" -> "+got+" -> "+Punctuation.fix(got,true));
        count++;
    }
    public static void main(String[] args){
        test("can you fuck of","can you fuck off?");
        test("Can you fuck of.","Can you fuck off?");
        test("CAN YOU FUCK OF?!","CAN YOU FUCK OFF?!");
        test("could you please fuck of  ","could you please fuck off?  ");
        test("fuck of!","fuck off!");
        test("can you turn it of","can you turn it off?");
        test("Please back of.","Please back off.");
        test("can you drop me of please","can you drop me off please?");
        test("I can't let go of","I can't let go of");
        test("a drop of","a drop of");
        test("the back of","the back of");
        test("I was thinking of","I was thinking of");
        test("I want a cup of coffee","I want a cup of coffee.");
        test("What are you afraid of?","What are you afraid of?");
        test("can you fuck off?","can you fuck off?");
        for(int ms:new int[]{1000,1500,2000,3000})
            if(Rules.delay("can you fuck of",true,ms)!=ms||Rules.delay("done.",true,ms)!=110)throw new AssertionError();
        test("Hey can you send me the address","Hey, can you send me the address?");
        test("no thanks!","no, thanks!");
        test("What time is it.","What time is it?");
        test("when are you coming home","when are you coming home?");
        test("Are you still there  ","Are you still there?  ");
        test("I wonder where she is going","I wonder where she is going.");
        test("I think we should go","I think we should go.");
        test("By the way how are you","By the way, how are you?");
        test("If you get home early can you call me","If you get home early, can you call me?");
        test("When you get home text me","When you get home, text me.");
        test("I wanted to go but I was tired","I wanted to go, but I was tired.");
        test("Yeah I think so.","Yeah, I think so.");
        test("You're coming tonight right","You're coming tonight, right?");
        test("You are going aren't you","You are going, aren't you?");
        test("All good. Hey where are you","All good. Hey, where are you?");
        test("why did you do that","why did you do that?");
        test("how long will it take","how long will it take?");
        test("can we go now","can we go now?");
        test("okay can you help me!","okay, can you help me!");
        for(String s:new String[]{"ok","lol","yeah","hey","I think we should","Can you send me the","I'm going to","I don't know...","Wait?!","hello 😭","https://example.org","I am @here","Can you send me 1234","I know where she lives.","What a beautiful day","No one knows","Hey, can you help me?","I was right.","I really like it!","I said \"what time is it\"","I want to go but","I am fine, but I need sleep.","I have a dog and a cat."})test(s,s);
        Spelling p=new Spelling("Hey can you send me the adress");
        p.offer(p.source.indexOf("adress"),6,"address",true,false,true);
        test(p.apply(),"Hey, can you send me the address?");
        if(!Punctuation.fix("I am going home",false).equals("I am going home")||!Punctuation.fix("Where are you",false).equals("Where are you?"))throw new AssertionError();
        System.out.println(count+" punctuation and 2 period toggle checks passed");
    }
}
