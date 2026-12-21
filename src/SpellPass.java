package dev.lena.swipefix;
import android.content.Context;
import android.os.*;
import android.view.textservice.*;
import java.util.Locale;

final class SpellPass {
    interface Done {void accept(String text,String note);}
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Context context;
    private SpellCheckerSession session;
    private int ticket;
    SpellPass(Context c){context=c;}
    boolean punctuation(){return context.getSharedPreferences("options",0).getBoolean("punct",true);}
    String local(String draft){
        return punctuation()?Punctuation.fix(draft,context.getSharedPreferences("options",0).getBoolean("periods",true)):Rules.fix(draft);
    }
    boolean active(){return context.getSharedPreferences("options",0).getBoolean("google",false);}
    String provider(){
        try{
            TextServicesManager t=context.getSystemService(TextServicesManager.class);
            if(t==null||!t.isSpellCheckerEnabled())return "Disabled";
            SpellCheckerInfo i=t.getCurrentSpellCheckerInfo();
            return i==null?"Unavailable":i.getPackageName();
        }catch(RuntimeException e){return "Unavailable";}
    }
    static boolean google(String p){
        return "com.google.android.inputmethod.latin".equals(p)||"com.google.android.googlequicksearchbox".equals(p)
             ||"com.google.android.spellchecker".equals(p);
    }
    void cancel(){
        ticket++;handler.removeCallbacksAndMessages(null);
        SpellCheckerSession old=session;session=null;
        if(old!=null)try{old.close();}catch(RuntimeException ignored){}
    }
    void run(String draft,Done done){
        cancel();
        String s=Spelling.sentence(draft);
        if(!active()||s.isEmpty()||!google(provider())){
            done.accept(local(draft),"Local check only");return;
        }
        final int id=ticket;
        Runnable fallback=()->{
            if(id!=ticket)return;
            cancel();done.accept(local(draft),"Spelling unavailable · Local check only");
        };
        try{
            TextServicesManager t=context.getSystemService(TextServicesManager.class);
            session=t.newSpellCheckerSession(null,Locale.ENGLISH,new SpellCheckerSession.SpellCheckerSessionListener(){
                public void onGetSuggestions(SuggestionsInfo[] unused){fallback.run();}
                public void onGetSentenceSuggestions(SentenceSuggestionsInfo[] results){
                    if(id!=ticket)return;
                    if(!active()||results==null||results.length!=1||results[0]==null){fallback.run();return;}
                    Spelling p=new Spelling(s);
                    try{
                        SentenceSuggestionsInfo list=results[0];
                        for(int i=0;i<list.getSuggestionsCount();i++){
                            SuggestionsInfo a=list.getSuggestionsInfoAt(i);
                            if(a==null||a.getSuggestionsCount()<=0)continue;
                            int flags=a.getSuggestionsAttributes();
                            p.offer(list.getOffsetAt(i),list.getLengthAt(i),a.getSuggestionAt(0),
                              (flags&SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO)!=0,
                              (flags&SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY)!=0,
                              (flags&SuggestionsInfo.RESULT_ATTR_HAS_RECOMMENDED_SUGGESTIONS)!=0);
                        }
                    }catch(RuntimeException ex){fallback.run();return;}
                    cancel();
                    String spelled=draft.substring(0,draft.length()-s.length())+p.apply();
                    String result=spelled.length()>Rules.LIMIT?draft:local(spelled);
                    done.accept(result,"Spelling edits "+p.edits.size()+(punctuation()?" · Punctuation ":" · Context ")+(result.equals(spelled)?"unchanged":"edited"));
                }
            },true);
            if(session==null||!google(provider())){fallback.run();return;}
            handler.postDelayed(fallback,250);
            session.getSentenceSuggestions(new TextInfo[]{new TextInfo(s)},3);
        }catch(RuntimeException ex){fallback.run();}
    }
}
