package cn.subtrack.app;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.widget.*;
import android.view.*;
import java.util.*;
import java.io.*;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.action.ViewActions.click;

@RunWith(AndroidJUnit4.class)
public class FlowTest {
    Instrumentation ins=InstrumentationRegistry.getInstrumentation();
    Context ctx=ins.getTargetContext();
    void main(Runnable r){ins.runOnMainSync(r);}
    void settle(){ins.waitForIdleSync();SystemClock.sleep(650);}
    Screen top(){
        Activity[] a=new Activity[1];
        main(()->a[0]=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).iterator().next());
        return (Screen)a[0];
    }
    View find(View v,String text){
        if(v instanceof TextView&&((TextView)v).getText().toString().equals(text))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            View r=find(((ViewGroup)v).getChildAt(i),text);if(r!=null)return r;
        }
        return null;
    }
    void tap(String s){
        settle();Screen a=top();main(()->{
            View v=find(a.root,s);assertNotNull("missing "+s,v);
            while(!v.isClickable())v=(View)v.getParent();
            v.performClick();
        });settle();
    }
    void back(){Screen a=top();main(a::finish);settle();}
    void shot(String f) throws Exception {
        settle();SystemClock.sleep(1300);
        Bitmap b=ins.getUiAutomation().takeScreenshot();assertNotNull(b);
        try(FileOutputStream out=new FileOutputStream(new File(ctx.getCacheDir(),f+".png"))){
            b.compress(Bitmap.CompressFormat.PNG,100,out);
        }
        b.recycle();
    }
    void seed(String name,int cat,int color,int cents,int days,boolean trial){
        Plan p=new Plan();p.name=name;p.cat=cat;p.color=color;p.cents=cents;
        p.anchor=Dates.add(Dates.today(),days);p.trial=trial;p.check();
        ctx.getContentResolver().insert(Store.URI,p.values());
    }
    @Test public void flow()throws Exception{
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("allowEmpty","").equals("yes"));
        assertTrue(Store.all(ctx).isEmpty()&&Store.history(ctx).isEmpty());
        seed("网易云音乐",1,2,1500,2,false);
        seed("ChatGPT",2,0,13800,5,true);
        seed("iCloud+",3,4,600,10,false);
        Intent start=new Intent(ctx,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ins.startActivitySync(start);shot("01");
        tap("＋ 添加");shot("02");tap("哔哩哔哩");
        EditActivity edit=(EditActivity)top();
        main(()->edit.save());shot("03");
        main(()->{edit.amount.setError(null);edit.amount.setText("25");edit.due.setText(Dates.today());});
        shot("04");tap("保存订阅");shot("05");assertEquals(4,Store.all(ctx).size());
        MainActivity m=(MainActivity)top();
        main(()->((EditText)((LinearLayout)m.list.getTag()).getChildAt(0)).setText("哔哩"));
        shot("06");tap("哔哩哔哩");shot("07");tap("编辑");
        EditActivity e=(EditActivity)top();main(()->e.amount.setText("22"));shot("08");
        tap("保存修改");shot("09");
        assertEquals(2200,((DetailActivity)top()).p.cents);
        tap("确认本期已付款");onView(withText("确认记录")).perform(click());shot("10");
        assertEquals(1,Store.history(ctx).size());
        back();tap("统计");shot("11");tap("概览");shot("12");
        tap("日历");CalendarActivity cal=(CalendarActivity)top();
        main(()->{cal.selected="";cal.drawMonth();});shot("13");back();
        tap("＋ 添加");tap("＋  自定义订阅");EditActivity own=(EditActivity)top();
        main(()->{own.name.setText("绘画素材库");own.amount.setText("12.50");own.due.setText(Dates.today());});
        shot("14");tap("保存订阅");tap("绘画素材库");tap("暂停订阅");shot("15");
        tap("删除订阅");shot("16");onView(withText("删除")).perform(click());shot("17");
        assertEquals(4,Store.all(ctx).size());tap("我的");tap("设置与备份");
        tap("立即检查到期项目");shot("18");assertTrue(Rates.prefs(ctx).contains("scan"));
        tap("深色模式");shot("19");back();tap("概览");shot("20");
        tap("我的");tap("设置与备份");tap("深色模式");tap("更新参考汇率");
        SystemClock.sleep(10500);shot("21");tap("查看或手动设置");shot("22");onView(withText("取消")).perform(click());back();
        String json=ctx.getContentResolver().call(Store.URI,"export",null,null).getString("json");
        assertNotNull(json);
        assertFalse(ctx.getContentResolver().call(Store.URI,"restore","{\"format\":\"SubTrack1\",\"plans\":[]}",null).getBoolean("ok"));
        assertEquals(4,Store.all(ctx).size());
        seed("temp",0,1,100,1,false);
        assertTrue(ctx.getContentResolver().call(Store.URI,"restore",json,null).getBoolean("ok"));
        assertEquals(4,Store.all(ctx).size());assertEquals(1,Store.history(ctx).size());
    }
}

