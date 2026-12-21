package dev.lena.swipefix;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.BaseInputConnection;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

public class Main extends Activity {
    LinearLayout page;
    EditText box;
    Button undo;
    TextView status;
    SharedPreferences prefs;
    boolean internal;
    String previous;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String text,int size,int color){
        TextView v=new TextView(this);
        v.setText(text);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(0,dp(10),0,dp(5));page.addView(v);return v;
    }
    Button button(String title,View.OnClickListener action){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);
        b.setOnClickListener(action);b.setTextColor(0xff12584e);return b;
    }
    Switch compact,sequenceSwitch,periodSwitch;
    void updateMode(){
        boolean punct=spell.punctuation();
        if(sequenceSwitch!=null)sequenceSwitch.setEnabled(!punct);
        if(compact!=null)compact.setEnabled(!punct&&!Sequence.enabled);
        if(periodSwitch!=null)periodSwitch.setEnabled(punct);
        if(!punct && Sequence.enabled && Sequence.current==null)Loader.load(this,this::modelStatus);
        modelStatus();
    }
    void toggle(String title,String key){
        Switch v=new Switch(this);v.setText(title);v.setTextSize(16);v.setMinHeight(dp(52));
        if(key.equals("neural")){
            compact=v;compact.setEnabled(!prefs.getBoolean("sequence",true));
        }
        if(key.equals("sequence"))sequenceSwitch=v;
        if(key.equals("periods"))periodSwitch=v;
        v.setChecked(prefs.getBoolean(key,key.equals("sequence")||key.equals("punct")||key.equals("periods")||key.equals("autoPause")));
        v.setOnCheckedChangeListener((view,on)->{spell.cancel();prefs.edit().putBoolean(key,on).apply();if(key.equals("neural"))Net.enabled=on;
            if(key.equals("punct"))updateMode();
            if(key.equals("sequence")){
                if(compact!=null)compact.setEnabled(!on);
                Sequence.enabled=on;
                if(on && Sequence.current==null)Loader.load(this,this::modelStatus);
                modelStatus();
            }});
        page.addView(v);
    }
    TextView modelLabel;
    void modelStatus(){
        if(modelLabel==null)return;
        if(spell.punctuation()){modelLabel.setText("Word replacement is paused in punctuation mode.");return;}
        modelLabel.setText(!prefs.getBoolean("sequence",true)?"Off · Enable to try the swipe sample.":
            Loader.failed?"Model failed to load.":Sequence.current!=null?"Ready · Checks up to 48 words per sentence.":"Loading offline model…");
    }
    void replace(String s){
        internal=true;box.setText(s);box.setSelection(s.length());internal=false;
    }
    private final SpellPass spell=new SpellPass(this);
    final Runnable check=()->{
        Editable e=box.getText();
        if(box.getSelectionStart()!=e.length() || box.getSelectionEnd()!=e.length()
            || BaseInputConnection.getComposingSpanStart(e)>=0)return;
        String s=e.toString();
        status.setText("Checking…");
        spell.run(s,(fixed,note)->{
            Editable now=box.getText();
            if(!s.contentEquals(now)||box.getSelectionStart()!=s.length()||box.getSelectionEnd()!=s.length()
               ||BaseInputConnection.getComposingSpanStart(now)>=0)return;
            if(!s.equals(fixed)){
                previous=s;replace(fixed);undo.setEnabled(true);
                status.setText(note+" · Undo available");
            }else status.setText(note+" · No change");
        });
    };
    private TextView provider;
    protected void onResume(){
        super.onResume();
        String pkg=spell.provider();
        provider.setText(SpellPass.google(pkg)?"Selected provider · "+pkg:
            "Local only · "+pkg+". Choose Google or Gboard in Android’s English spell checker settings.");
    }
    protected void onPause(){spell.cancel();box.removeCallbacks(check);super.onPause();}
    protected void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("options",MODE_PRIVATE);
        try{Net.load(getAssets().open("q.bin"),getSharedPreferences("options",MODE_PRIVATE).getBoolean("neural",false));}
        catch(java.io.IOException ex){Net.enabled=false;}
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xfff3f7f6);
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());
            v.setPadding(dp(22)+i.left,i.top+dp(16),dp(22)+i.right,i.bottom+dp(20));return w;
        });
        setContentView(scroll);
        Sequence.enabled=prefs.getBoolean("sequence",true);
        int ink=0xff162e36,green=0xff14695c;
        label("SWIPEFIX DUO    /    0.9",13,green);
        label("Try a sentence",30,ink);
        label("Swipe a sentence and pause. Try the sample without granting accessibility access.",16,ink);
        toggle("Punctuation mode","punct");
        toggle("End clear statements with periods","periods");
        toggle("Check after a pause","autoPause");
        Button delayButton=button("",v->{
            int ms=prefs.getInt("pauseMs",1500);
            int next=ms==1000?1500:ms==1500?2000:ms==2000?3000:1000;
            prefs.edit().putInt("pauseMs",next).apply();
            ((Button)v).setText("Pause · "+next/1000f+" s · Tap to change");
            spell.cancel();box.removeCallbacks(check);
        });
        delayButton.setText("Pause · "+prefs.getInt("pauseMs",1500)/1000f+" s · Tap to change");
        page.addView(delayButton);
        toggle("Google spelling first","google");
        label("When enabled, the selected Google spelling service receives the last eligible sentence. Its own privacy and network settings apply. SwipeFix handles punctuation locally.",14,ink);
        provider=label("",14,green);
        page.addView(button("Spelling settings",v->{
            try{startActivity(new Intent("android.settings.SPELL_CHECKER_SETTINGS"));}
            catch(ActivityNotFoundException ex){startActivity(new Intent(Settings.ACTION_SETTINGS));}
        }));
        box=new EditText(this);box.setMinLines(3);box.setGravity(Gravity.TOP);
        box.setHint("Hey can you send me the address");box.setTextSize(19);box.setSaveEnabled(false);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xffffffff);bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1),0xffa4c9be);box.setBackground(bg);box.setPadding(dp(14),dp(14),dp(14),dp(14));
        page.addView(box);
        status=label("Try the sample or type your own.",14,green);
        LinearLayout row=new LinearLayout(this);page.addView(row);
        row.addView(button("Try sample",v->{box.setText(box.getHint().toString());box.setSelection(box.length());}));
        undo=button("Undo",v->{replace(previous);undo.setEnabled(false);status.setText("Original restored.");});
        undo.setEnabled(false);row.addView(undo);row.addView(button("Clear",v->box.setText("")));
        box.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable e){
                spell.cancel();box.removeCallbacks(check);if(internal)return;
                undo.setEnabled(false);previous=null;
                int delay=Rules.delay(e.toString(),prefs.getBoolean("autoPause",true),prefs.getInt("pauseMs",1500));
                status.setText(e.length()>Rules.LIMIT?"Draft exceeds 512 characters.":"Waiting for a sentence…");
                if(delay>0)box.postDelayed(check,delay);
            }
        });
        toggle("Pruned model · 4M weights","sequence");
        modelLabel=label("",14,green);
        modelStatus();

        label("The pruned model applies at most one swipe correction and skips compact and grammar rules. Check important drafts.",14,ink);
        toggle("Compact model · 16 word pairs","neural");

        updateMode();
        TextView result=label("Time the offline engine with sample messages.",14,green);
        page.addView(button("Run speed test",v->{
            if(!spell.punctuation() && Sequence.enabled && Sequence.current==null){result.setText("Wait until the model is ready.");return;}
            v.setEnabled(false);result.setText("Testing 1,000 short messages…");
            new Thread(()->{
                String[] cases={"Can you send me thee address?","I'm waiting four you.","I have know idea what your doing.",
                    "lol 😭 that was wild.","Do you want to come too?","I don't thing that's write."};
                long[] times=new long[1000];
                int chars=0;
                for(int n=-100;n<times.length;n++){
                    String sample=cases[(n+100)%cases.length];
                    long t=System.nanoTime();
                    chars+=spell.local(sample).length();
                    if(n>=0)times[n]=System.nanoTime()-t;
                }
                java.util.Arrays.sort(times);
                String stats=String.format(java.util.Locale.US,
                    "Median %.3f ms · 95th percentile %.3f ms\nEngine only. Excludes the 110 ms wait and edits in other apps.",
                    times[499]/1e6,times[949]/1e6);
                if(chars>0)runOnUiThread(()->{result.setText(stats);v.setEnabled(true);});
            }).start();
        }));
        label("Use in other apps",23,ink);
        label("Experimental. Choose apps below and enable SwipeFix in Accessibility. It can read and edit eligible text fields in those apps. SwipeFix does not save drafts. The optional spelling service can process their text. Undo is only available here.",15,ink);
        toggle("Google Messages",Companion.MESSAGES);toggle("Discord",Companion.DISCORD);
        page.addView(button("Open accessibility settings",v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        label("Training data · Taskmaster-1 by Bill Byrne, Karthik Krishnamoorthi, Chinnadhurai Sankar, Arvind Neelakantan, Amit Dubey, Kyu-Young Kim and Andy Cedilnik, Google LLC. Adapted for swipe prediction under CC BY 4.0.\nhttps://github.com/google-research-datasets/Taskmaster/tree/master/TM-1-2019\nhttps://creativecommons.org/licenses/by/4.0/",12,green);
    }
}
