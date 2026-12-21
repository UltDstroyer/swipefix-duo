package dev.lena.swipefix;
import java.util.regex.*;

final class Punctuation {
    private static final String SUB="(?:i|you|we|they|he|she|it|this|that|there|anyone|someone|everybody)";
    private static final String AUX="(?:am|are|is|was|were|do|does|did|can|could|would|should|will|shall|have|has|had|may|might|must|isn't|aren't|don't|didn't|won't|can't|wouldn't|shouldn't)";
    private static Pattern re(String s){return Pattern.compile(s,Pattern.CASE_INSENSITIVE);}
    private static final Pattern LEAD=re("^(hey|yeah|yes|nope|nah|okay|ok|well|honestly|actually|sorry|thanks|by the way|of course|to be honest|in fact|however|unfortunately|luckily|meanwhile|for example|no)(,? +)(?="+SUB+"\\b|"+AUX+"\\b|what\\b|where\\b|why\\b|how\\b|when\\b|who\\b|which\\b|let me\\b|please\\b|thank you\\b|thanks\\b|tell me\\b|send me\\b)");
    private static final Pattern Q=re("^(?:"+AUX+" +"+SUB+"\\b|(?:who|what|when|where|why|how|which) +"+AUX+"\\b|(?:who|what|where|when|how|why)'(?:s|re|d)\\b|(?:what|which) +(?:time|day|date|one|way|kind|color|size|place|movie|game|version) +"+AUX+"\\b|how +(?:long|much|many|far|often|old|soon|late|early|fast|big)\\b|(?:who|what) +(?:happened|called|left|said|wants|knows|told|took|made)\\b|(?:how|what) about\\b|(?:is|are|was|were|does|did|can|will) (?:the|your|my|our|their|any|everyone) +[a-z]+ +[a-z]+|(?:want to|wanna|need a hand|you ready|you free|you okay|you sure|you coming|you busy|you there)\\b)");
    private static final Pattern CLAUSE=re("^((?:if|when|once|after|before|unless|while|as soon as) +"+SUB+" +[a-z' ]{2,55}?)(,? +)(?=(?:can|could|would|will|should|do|did|are) +"+SUB+"\\b|(?:please |just )?(?:call|text|tell|let|send|give|meet|remind|ask) me\\b|(?:i'll|we'll|you'll|i will|we can|we should|i can|we will|you can|i need to)\\b)");
    private static final Pattern JOIN=re(" +(?=(?:but|so|yet) +(?:i|we|you|she|he|it|they)(?:'[a-z]+)? +[a-z])");
    private static final Pattern TAG=re(" +((?:isn't|aren't|don't|didn't|won't|can't|wouldn't|shouldn't|wasn't|haven't|doesn't) +"+SUB+"|right)$");
    private static final Pattern STOP=re(".*\\b(?:the|a|an|my|your|their|to|for|with|at|in|of|by|on|and|or|but|so|if|because|when|that|how|where|what|then|just|really|very|can|could|would|should|will|i|we|they|he|she|am|are|is|was|were|going to|want to|have to|mr|dr|mrs|ms)$");
    private static final Pattern STATEMENT=re("^(?:"+SUB+"(?:'[a-z]+)? +[a-z]|(?:please +)?(?:let me|call me|text me|tell me|send me|give me|remember to|don't forget|meet me|remind me|thank you)\\b)");
    private static final Pattern RISK=re("[@#/:{}`=<>_0-9\\\"\\uFFFC]|\\b(?:www|https?)\\b");
    private static final Pattern OFF=re("\\b(?:fuck|piss|back|buzz|shut|switch|turn|take|log|sign|show|drop|get|lay|hold|call|kick|cut|cool|come|run|go|walk|hang|pay|pull|put|send|set|write|head|shake|fall|fell) +(?:it +|me +|them +|him +|her +)?(of)(?=(?:,? +(?:please|now|already|right now))?$)");
    static String fix(String draft,boolean periods){
        if(draft.length()>Rules.LIMIT)return draft;
        int end=draft.length();
        while(end>0&&Character.isWhitespace(draft.charAt(end-1)))end--;
        int stop=end;
        while(stop>0&&".?!".indexOf(draft.charAt(stop-1))>=0)stop--;
        if(stop==0)return draft;
        int start=stop;
        while(start>0&&".?!\n".indexOf(draft.charAt(start-1))<0)start--;
        if(start>0&&draft.charAt(start-1)!='\n'&&!Character.isWhitespace(draft.charAt(start)))return draft;
        while(start<stop&&draft.charAt(start)==' ')start++;
        String body=draft.substring(start,stop),mark=draft.substring(stop,end);
        if(body.isEmpty()||RISK.matcher(body).find()||!body.matches("[A-Za-z'’ ,\\-]+[a-zA-Z]"))return draft;
        Matcher off=OFF.matcher(body);
        if(off.find()&&!body.substring(0,off.start()).matches("(?i).*(?:^|\\b)(?:a|an|the|one|this|that|some|my|your|our|their|let|lets|letting) +$"))body=body.substring(0,off.end(1))+(off.group(1).equals("OF")?"F":"f")+body.substring(off.end(1));
        if(end-stop>1){
            String revised=draft.substring(0,start)+body+draft.substring(stop);
            return revised.length()<=Rules.LIMIT?revised:draft;
        }
        String norm=body.replace('’',(char)39);
        String prefix="";
        Matcher lead=LEAD.matcher(norm);
        if(lead.find()){
            prefix=body.substring(0,lead.end(1))+","+lead.group(2).replace(",","");
            body=body.substring(lead.end());norm=norm.substring(lead.end());
        }
        Matcher clause=CLAUSE.matcher(norm);
        if(clause.find() && !clause.group(1).matches("(?i).*\\b(?:think|know|say|believe|wish|hope|mean|guess|said|feel|tell|told|ask|asked|wonder|that|if|when|why|how|what|where|and|or|to)$")){
            prefix+=body.substring(0,clause.end(1))+","+clause.group(2).replace(",","");
            body=body.substring(clause.end());norm=norm.substring(clause.end());
        }
        int count=norm.split(" +").length;
        boolean question=Q.matcher(norm).find()&&!norm.matches("(?i)^(?:what|how|why|where|who|when) (?:i|you|we|they|he|she|it) .*");
        boolean incomplete=STOP.matcher(norm).matches()&&!norm.matches("(?i).*(?:where are you|how are you|who are you|what is this|what is that|what do you think|what about you|how about you|who is he|who is she|how can i|can i|should i|are you|do you|can you|will you|what happened|how much|how many|how long|why not|i am|we are)$");
        Matcher tag=TAG.matcher(norm);
        if(count>=4 && tag.find() && STATEMENT.matcher(norm).find() &&
           (!tag.group(1).equalsIgnoreCase("right") || norm.matches("(?i).*(?:coming|going|tomorrow|tonight|today|ready|okay|fine|there|here|works|open|closed|later),? +right$"))){
            if(body.charAt(tag.start()-1)!=',')body=body.substring(0,tag.start())+","+body.substring(tag.start());
            question=true;incomplete=false;
        }
        if(incomplete&&mark.isEmpty()&&!(question&&norm.toLowerCase(java.util.Locale.ROOT).endsWith(" that")))return draft;
        if(STATEMENT.matcher(norm).find()){
            Matcher join=JOIN.matcher(body);
            if(join.find()&&join.start()>0&&body.charAt(join.start()-1)!=','&&body.substring(0,join.start()).split(" +").length>=3)
                body=body.substring(0,join.start())+","+body.substring(join.start());
        }
        if(question&&(mark.isEmpty()||mark.equals(".")))mark="?";
        else if(mark.isEmpty()&&periods&&(count>=3||norm.matches("(?i)(call|text|tell|meet) me"))&&STATEMENT.matcher(norm).find())mark=".";
        String out=draft.substring(0,start)+prefix+body+mark+draft.substring(end);
        return out.length()<=Rules.LIMIT?out:draft;
    }
}
