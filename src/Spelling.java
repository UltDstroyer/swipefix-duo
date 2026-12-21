package dev.lena.swipefix;
import java.util.*;
import java.util.regex.Pattern;

final class Spelling {
    static final Pattern SKIP=Pattern.compile("[@#/:{}`=<>_0-9\\\"\\uFFFC]");
    static String sentence(String draft){
        if(draft.length()>Rules.LIMIT)return "";
        int i=draft.length();
        while(i>0&&Character.isWhitespace(draft.charAt(i-1)))i--;
        while(i>0&&".!?".indexOf(draft.charAt(i-1))>=0)i--;
        while(i>0&&".!?\n".indexOf(draft.charAt(i-1))<0)i--;
        if(i>0 && i<draft.length() && draft.charAt(i-1)!='\n' && !Character.isWhitespace(draft.charAt(i)))return "";
        String part=draft.substring(i);
        return part.trim().isEmpty()||SKIP.matcher(part).find()?"":part;
    }
    static boolean close(String a,String b){
        if(a.length()>b.length())return close(b,a);
        if(b.length()-a.length()>1||a.equals(b))return false;
        int k=0;while(k<a.length()&&a.charAt(k)==b.charAt(k))k++;
        if(a.length()!=b.length())return a.substring(k).equals(b.substring(k+1));
        if(a.substring(k+1).equals(b.substring(k+1)))return true;
        return k+1<a.length()&&a.charAt(k)==b.charAt(k+1)&&b.charAt(k)==a.charAt(k+1)
            && a.substring(k+2).equals(b.substring(k+2));
    }
    static boolean boundary(char c){return !Character.isLetterOrDigit(c)&&"'’-_".indexOf(c)<0;}
    final String source;
    final TreeMap<Integer,String> edits=new TreeMap<>();
    final Map<Integer,Integer> ends=new HashMap<>();
    Spelling(String s){source=s;}
    void offer(int start,int len,String word,boolean typo,boolean known,boolean recommended){
        if(!typo||known||!recommended||start<0||len<3||len>30||start>source.length()-len||word==null)return;
        int end=start+len;
        if(start>0&&!boundary(source.charAt(start-1))||end<source.length()&&!boundary(source.charAt(end)))return;
        String old=source.substring(start,end);
        if(!old.matches("[a-z]{3,30}")||!word.matches("[a-z]{2,31}")||!close(old,word))return;
        for(int i:edits.keySet())if(i<end&&ends.get(i)>start)return;
        edits.put(start,word);ends.put(start,end);
    }
    String apply(){
        StringBuilder b=new StringBuilder(source);
        for(int i:edits.descendingKeySet())b.replace(i,ends.get(i),edits.get(i));
        return b.toString();
    }
    String finish(String draft){
        if(!draft.endsWith(source))return draft;
        String spelled=draft.substring(0,draft.length()-source.length())+apply();
        return spelled.length()>Rules.LIMIT?draft:Rules.fix(spelled);
    }
}
