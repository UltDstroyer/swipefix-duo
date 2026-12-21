package dev.lena.swipefix;
import android.accessibilityservice.InputMethod;
import android.accessibilityservice.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.*;
import android.os.*;
import android.content.SharedPreferences;
import android.text.InputType;

public final class Companion extends AccessibilityService {
    static final String MESSAGES="com.google.android.apps.messaging", DISCORD="com.discord";
    private final Handler h=new Handler(Looper.getMainLooper());
    private final SpellPass spell=new SpellPass(this);
    private void cancel(){spell.cancel();h.removeCallbacksAndMessages(null);}
    public void onCreate(){super.onCreate();Sequence.enabled=getSharedPreferences("options",MODE_PRIVATE).getBoolean("sequence",true);if(Sequence.enabled&&!spell.punctuation())Loader.load(this,null);try{Net.load(getAssets().open("q.bin"),getSharedPreferences("options",MODE_PRIVATE).getBoolean("neural",false));}
        catch(java.io.IOException ex){Net.enabled=false;}}
    public void onAccessibilityEvent(AccessibilityEvent ignored){}
    public void onInterrupt(){cancel();}
    public void onDestroy(){cancel(); super.onDestroy();}
    public InputMethod onCreateInputMethod(){return new Driver();}
    private final class Driver extends InputMethod {
        Driver(){super(Companion.this);}
        private final SharedPreferences prefs=getSharedPreferences("options",MODE_PRIVATE);
        private boolean allowed(){
            EditorInfo info=getCurrentInputEditorInfo();
            if(info==null || !(MESSAGES.equals(info.packageName)||DISCORD.equals(info.packageName))
                || !prefs.getBoolean(info.packageName,false))return false;
            int kind=info.inputType & (InputType.TYPE_MASK_CLASS|InputType.TYPE_MASK_VARIATION);
            return (kind==1 || kind==0x41 || kind==0x51)
                && (info.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)==0
                && (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0;
        }
        public void onStartInput(EditorInfo info,boolean restarting){cancel();composing=false;super.onStartInput(info,restarting);}
        public void onFinishInput(){cancel();super.onFinishInput();}
        private String read(int cursor){
            if(!allowed() || getCurrentInputConnection()==null)return null;
            SurroundingText t=getCurrentInputConnection().getSurroundingText(Rules.LIMIT,1,0);
            if(t==null || t.getSelectionStart()!=cursor || t.getSelectionEnd()!=cursor ||
               t.getText().length()!=cursor)return null;
            String s=t.getText().toString();
            return s.contains("\ufffc")?null:s;
        }
        private boolean composing;
        public void onUpdateSelection(int a,int b,int start,int end,int cs,int ce){
            cancel();
            boolean justFinished=composing && cs<0 && ce<0;
            composing=cs>=0||ce>=0;
            if(start!=end || start<b || (start==b&&!justFinished) || a!=b || end>Rules.LIMIT || cs>=0 || ce>=0 || !allowed())return;
            h.postDelayed(()->{
                String s=read(end);
                if(s==null)return;
                int delay=Rules.delay(s,prefs.getBoolean("autoPause",true),prefs.getInt("pauseMs",1500));
                if(delay<0)return;
                h.postDelayed(()->{
                    if(!s.equals(read(end)))return;
                    spell.run(s,(fixed,note)->{
                    if(fixed.equals(s)||!s.equals(read(end)))return;
                    int from=0;
                    while(from<s.length() && from<fixed.length() && s.charAt(from)==fixed.charAt(from))from++;
                    AccessibilityInputConnection c=getCurrentInputConnection();
                    if(c==null)return;
                    c.setSelection(from,end);
                    // A custom editor can ignore selection requests. Never append blindly.
                    SurroundingText selected=c.getSurroundingText(Rules.LIMIT,1,0);
                    if(selected==null || selected.getSelectionStart()!=from ||
                       selected.getSelectionEnd()!=end || !s.contentEquals(selected.getText()) ||
                       !allowed())return;
                    c.commitText(fixed.substring(from),1,null);
                    });
                },Math.max(0,delay-110));
            },110);
        }
    }
}
