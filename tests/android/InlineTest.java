package app.materialless.inlinetest;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.EditText;
import java.util.*;

public class InlineTest extends Instrumentation {
    public static class Host extends Activity {}
    static class Editor extends EditText implements InlineMathController.Delegate {
        int account;
        InlineMathController math;
        Editor(Context c) { super(c); math = new InlineMathController(this, this); }
        public int account() {return account;}
        public int accentColor() {return 0xff445566;}
        public void runProgrammatic(Runnable action) {action.run();}
        protected void onTextChanged(CharSequence s,int start,int before,int after) {
            super.onTextChanged(s,start,before,after);
            if (math!=null) math.onTextChanged();
        }
        protected void onSelectionChanged(int start,int end) {
            super.onSelectionChanged(start,end);
            if (math!=null) math.invalidateState();
        }
        void input(String text) {
            math.cancel();setFilters(new InputFilter[0]);setText(text);setSelection(text.length());
            measure(MeasureSpec.makeMeasureSpec(900, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(300, MeasureSpec.AT_MOST));
            layout(0,0,getMeasuredWidth(),getMeasuredHeight());math.updateOnMeasure();
        }
        boolean key(int code) {return math.onKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));}
        boolean space() {return key(KeyEvent.KEYCODE_SPACE);}
        void imeSpace() {math.wrap(onCreateInputConnection(new EditorInfo())).commitText(" ",1);}
        String text() {return getText().toString();}
    }
    final ArrayList<String> failures=new ArrayList<>();
    int count;
    void check(boolean ok,String label){if(!ok)failures.add(label);else count++;}
    void run(Host host) {
        Editor e=new Editor(host);host.setContentView(e);e.requestFocus();
        check(e.isFocused(),"editor not focused");
        e.input("6*7=");e.imeSpace();
        check(e.text().equals("6*7=42"),"keyboard insertion "+e.text());
        check(!e.math.reveal.isRunning(),"reduced motion masked result");
        check(e.key(KeyEvent.KEYCODE_DEL)&&e.text().equals("6*7="),"undo");
        e.input("6*7=");e.getText().replace(0,1,"9");e.space();
        check(!e.text().endsWith("42"),"stale result after edit");
        for(int room=0;room<=1;room++) {
            e.input("6*7=");e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(e.length()+room)});
            try {e.space();check(e.text().equals("6*7="),"partial result "+e.text());}
            catch(Throwable t){failures.add("filter "+room+" "+t);}
        }
        e.input("6*7=");ChatsConfig.inlineMathResult.value=false;e.space();
        check(e.text().equals("6*7="),"disabled calculator inserted");
        ChatsConfig.inlineMathResult.value=true;
        MaterialMotion.motion=true;e.input("6*7=");e.space();
        check(e.math.reveal.isRunning(),"missing reveal");
        e.math.reveal.stop(true);e.input("7*7=");e.space();AndroidUtilities.drain();
        check(e.math.reveal.isRunning()&&e.getText().getSpans(0,e.length(),MathRevealAnimation.MaskSpan.class).length==1,"previous cleanup removed new mask");
        e.math.cancel();MaterialMotion.motion=false;
        check(e.getText().getSpans(0,e.length(),MathRevealAnimation.MaskSpan.class).length==0,"mask leaked");
        int[] refreshed={0,0};
        for(int i=0;i<2;i++) {
            final int index=i;
            InlineOptions options=InlineResults.options('.',()->refreshed[index]++);
            options.rates.rate("EUR","USD");
        }
        e.input("20 EUR to USD =");e.imeSpace();
        check(ConnectionsManager.pending.isEmpty(),"bot queried during local rate loading");
        ExchangeRates.complete();AndroidUtilities.drain();
        check(e.text().replace('\u00a0',' ').equals("20 EUR to USD = 40 $"),"local delayed result "+e.text());
        check(ConnectionsManager.pending.isEmpty(),"local result also triggered bot");
        check(Arrays.equals(refreshed,new int[]{1,1}),"lost exchange rate listener "+Arrays.toString(refreshed));
        e.account=1;e.input("100 stars to USD =");
        check(e.math.suggestion!=null&&e.math.suggestion.value.startsWith("2"),"stars price used selected account");
        e.input("10 USD =");
        check(e.math.suggestion!=null&&e.math.suggestion.value.endsWith("€"),"automatic currency used another account");
        e.account=0;
        int[] notices={0,0};
        Runnable one=()->notices[0]++,two=()->notices[1]++;
        CalcmulaCurrency.request(0,"10 xmr",one);CalcmulaCurrency.request(0,"10 xmr",one);CalcmulaCurrency.request(0,"10 xmr",two);
        check(ConnectionsManager.pending.size()==1,"duplicate requests");
        ConnectionsManager.finish("= 10 USD");AndroidUtilities.drain();
        check(Arrays.equals(notices,new int[]{1,1}),"lost bot listener "+Arrays.toString(notices));
        CalcmulaCurrency.request(1,"10 xmr",two);
        check(ConnectionsManager.pending.size()==1,"account shared bot cache");
        if(!ConnectionsManager.pending.isEmpty()){ConnectionsManager.finish("= 20 USD");AndroidUtilities.drain();}
        for(int i=0;i<5;i++) {
            String test=(50+i)+" xmr =";
            e.account=0;e.input(test);e.imeSpace();
            check(e.text().equals(test+" "),"pending space "+i);
            if(i==1)e.account=1;
            if(i==2)ChatsConfig.inlineMathCalcmula.value=false;
            if(i==3)UserConfig.users[0].id++;
            if(i==4)e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(e.length()+2)});
            ConnectionsManager.finish("= 99 USD");
            try {AndroidUtilities.drain();check(e.text().equals(test+(i==0?" 99 USD":" ")),"delayed insert "+i+" "+e.text());}
            catch(Throwable t){failures.add("pending filter "+t);}
            ChatsConfig.inlineMathCalcmula.value=true;
        }
        e.input("81 xmr =");e.imeSpace();e.math.onFocusChanged(false);e.math.onFocusChanged(true);
        ConnectionsManager.finish("= 112 USD");AndroidUtilities.drain();
        check(e.text().equals("81 xmr = "),"focus loss did not cancel acceptance");
        e.input("93 xmr =");e.imeSpace();e.append("x");e.getText().delete(e.length()-1,e.length());e.setSelection(e.length());
        ConnectionsManager.finish("= 50 USD");AndroidUtilities.drain();
        check(e.text().equals("93 xmr = "),"restored text accepted old result");
        e.input("71 xmr =");e.imeSpace();e.setSelection(0);e.setSelection(e.length());
        ConnectionsManager.finish("= 820 USD");AndroidUtilities.drain();
        check(e.text().equals("71 xmr = "),"moved caret accepted old result");
        e.input("72 xmr =");e.imeSpace();e.math.cancel();
        ConnectionsManager.finish("= 830 USD");AndroidUtilities.drain();
        check(e.text().equals("72 xmr = "),"cancelled field accepted old result");
        e.input("72 xmr =");ChatsConfig.inlineMathCalcmula.value=false;e.space();
        check(e.text().equals("72 xmr ="),"disabled bot suggestion was committed");
        ChatsConfig.inlineMathCalcmula.value=true;
        e.input("73 xmr =");e.imeSpace();e.setEnabled(false);
        ConnectionsManager.finish("= 840 USD");AndroidUtilities.drain();
        check(e.text().equals("73 xmr = "),"disabled field accepted result");e.setEnabled(true);e.requestFocus();
        e.input("74 xmr =");e.imeSpace();ConnectionsManager.finish(null);AndroidUtilities.drain();
        check(e.text().equals("74 xmr = ")&&CalcmulaCurrency.resultFor(0,"74 xmr")==null,"bad response changed text");
        e.input("75 xmr =");e.imeSpace();
        var pending=CalcmulaCurrency.PENDING.values().iterator().next();
        pending.timeout.run();ConnectionsManager.finish("= 999 USD");AndroidUtilities.drain();
        check(e.text().equals("75 xmr = ")&&CalcmulaCurrency.resultFor(0,"75 xmr")==null,"late answer after timeout");
        MessagesController.resolve=true;
        CalcmulaCurrency.request(0,"2 xrp",one);UserConfig.users[0].id++;
        ConnectionsManager.pending.remove(0).run(new TLRPC.TL_contacts_resolvedPeer(),null);AndroidUtilities.drain();
        check(ConnectionsManager.pending.isEmpty(),"old lookup queried bot as new owner");
    }
    public void onCreate(Bundle args){start();}
    public void onStart(){
        Host host=(Host)startActivitySync(new Intent(getTargetContext(),Host.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        runOnMainSync(()->{try{run(host);}catch(Throwable t){failures.add(android.util.Log.getStackTraceString(t));}finally{host.finish();}});
        Bundle result=new Bundle();result.putString("stream",failures.isEmpty()?count+" Android inline checks passed":failures.toString());
        finish(failures.isEmpty()?-1:0,result);
    }
}
