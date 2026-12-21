package dev.lena.swipefix;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.*;

final class Context {
    private static final Pattern WORD=Pattern.compile("[A-Za-z]+(?:['’][A-Za-z]+)?");
    static String fix(String text){
        Matcher m=WORD.matcher(text);
        String left=null,mid=null;
        int start=0,end=0,copy=0;
        StringBuilder out=null;
        while(m.find()){
            if(m.start()!=end+1 || text.charAt(end)!=' '){left=null;mid=null;}
            String next=m.group().toLowerCase(Locale.ROOT).replace('’',(char)39);
            if(left!=null && text.charAt(start)>='a' && text.substring(start,end).equals(mid)){
                String key=left+" "+mid+" "+next+"=";
                String[] table=Weights.data;
                int idx=~Arrays.binarySearch(table,key);
                String edit=null;
                if(idx>=0 && idx<table.length && table[idx].startsWith(key))
                    edit=table[idx].substring(key.length());
                else if(Net.enabled && Net.current!=null)
                    edit=Net.current.predict(left,mid,next);
                if(edit!=null){
                    if(out==null)out=new StringBuilder(text.length()+8);
                    out.append(text,copy,start).append(edit);
                    copy=end;
                    next=null; // avoid cascading changes across overlapping trigrams
                }
            }
            left=next==null?null:mid;mid=next;start=m.start();end=m.end();
        }
        return out==null?text:out.append(text,copy,text.length()).toString();
    }
}
