package dev.lena.swipefix;
import android.content.Context;
import android.os.*;
import java.io.IOException;
final class Loader {
    static volatile boolean failed;
    static void load(Context c,Runnable done){
        Context app=c.getApplicationContext();
        new Thread(()->{
            synchronized(Loader.class){
                if(Sequence.current==null){
                    try{
                        Sequence.current=new Sequence(app.getAssets().open("r.bin"));
                        failed=false;
                    }catch(IOException e){failed=true;}
                }

            }
            if(done!=null)new Handler(Looper.getMainLooper()).post(done);
        },"SwipeFix-load").start();
    }
}
