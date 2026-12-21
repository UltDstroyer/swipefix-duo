package dev.lena.swipefix;
import java.util.*;
import java.util.regex.*;

final class Rules {
    static final int LIMIT = 512;
    private static final Map<Pattern,String> rules = new LinkedHashMap<>();
    static {
        add("teh","the"); add("adn","and"); add("recieve","receive");
        add("definately","definitely"); add("seperate","separate");
        add("alot","a lot"); add("wierd","weird"); add("tommorow","tomorrow");
        add("dont","don't"); add("doesnt","doesn't"); add("didnt","didn't");
        add("couldnt","couldn't"); add("wouldnt","wouldn't"); add("shouldnt","shouldn't");
        add("isnt","isn't"); add("wasnt","wasn't"); add("havent","haven't");
        add("arent","aren't"); add("wont(?= (?:be|go|do|have|let|work)\\b)","won't");
        add("i['’]?m(?= (?:going|here|so|really|still|doing|trying|not|sure|sorry|on)\\b)","I'm");
        add("i(?= (?:don't|didn't|can't|won't|have|think|want|am|went|need|was|will|would|know)\\b)","I");
        add("(?<=i )want(?= to (?:the |a )?[a-z]+(?: [a-z]+)? yesterday\\b)","went");
        add("(?<=(?:don't|didn't) )thing(?= (?:that|you|it|we|he|she|i|so|this)\\b)","think");
        add("thats","that's");
        add("(?<=(?:that's|that’s|is) )write(?=[.!?]*$)","right");
        add("(?<=have )know(?= idea\\b)","no");
        add("your(?= (?:going to (?:love|be|need|have|get|see|do|make)|doing (?:it|this|that|great|well)|welcome[.!?]*$|right[.!?]*$))","you're");
        add("(?<=what )your(?= doing[.!?]*$)","you're");
        add("(?<=i )new(?= (?:that|you|it|he|she)\\b)","knew");
        add("(?<=i )fill(?= (?:like|really|so)\\b)","feel");
        add("(?<=i )wood(?= (?:like|love|rather)\\b)","would");
        add("(?<=i )sea(?= (?:you|what|a|the)\\b)","see");
        add("(?<=(?:could|would|should) )of(?= (?:been|gone|done|seen|known|said|had|made)\\b)","have");
    }
    static void add(String p,String replacement){
        rules.put(Pattern.compile("\\b"+p+"\\b",Pattern.CASE_INSENSITIVE),replacement);
    }
    static int delay(String draft,boolean pause){return delay(draft,pause,1500);}
    static int delay(String draft,boolean pause,int pauseMs){
        String s=draft.trim();
        if(s.isEmpty() || draft.length()>LIMIT) return -1;
        if(".!?".indexOf(s.charAt(s.length()-1))>=0) return 110;
        return pause ? pauseMs : -1;
    }
    static String fix(String draft){
        if(draft.length()>LIMIT)return draft;
        int end=draft.length();
        while(end>0 && Character.isWhitespace(draft.charAt(end-1)))end--;
        int i=end;
        while(i>0 && ".!?".indexOf(draft.charAt(i-1))>=0)i--;
        while(i>0 && ".!?\n".indexOf(draft.charAt(i-1))<0)i--;
        if(i>0 && i<end && draft.charAt(i-1)!='\n' && !Character.isWhitespace(draft.charAt(i)))return draft;
        String s=draft.substring(i,end);
        if(s.matches("(?s).*[@#/:{}`=<>_].*") || s.contains("\""))return draft;
        boolean careful=Sequence.enabled;
        if(careful){
            if(Sequence.current==null)return draft;
            String fixed=Sequence.current.find(s).apply(s);
            return draft.substring(0,i)+fixed+draft.substring(end);
        }
        s=Context.fix(s);
        for(Map.Entry<Pattern,String> entry:rules.entrySet()){
            Matcher m=entry.getKey().matcher(s);
            if(!m.find())continue;
            m.reset();
            StringBuffer buf=new StringBuffer();
            while(m.find()){
                String old=m.group(), r=entry.getValue();
                if(old.length()>1 && old.equals(old.toUpperCase(Locale.ROOT)))r=old;
                else if(Character.isUpperCase(old.charAt(0)))r=Character.toUpperCase(r.charAt(0))+r.substring(1);
                m.appendReplacement(buf,Matcher.quoteReplacement(r));
            }
            s=m.appendTail(buf).toString();
        }
        return draft.substring(0,i)+s+draft.substring(end);
    }
}
