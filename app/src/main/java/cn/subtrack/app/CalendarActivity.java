package cn.subtrack.app;
import android.os.*;
import android.widget.*;
import java.util.*;

public class CalendarActivity extends Screen {
    String month=Dates.month(Dates.today(),0),selected=Dates.today();
    @Override protected void onCreate(Bundle b){super.onCreate(b);}
    @Override protected void onResume(){super.onResume();drawMonth();}
    void move(int step){month=Dates.month(month+"-01",step);selected="";drawMonth();}
    void drawMonth(){
        reset();top("续费日历");
        LinearLayout p=panel(body,6),r=row();add(p,r,0);
        r.addView(pill("‹",false,()->move(-1)));
        TextView name=title(month.replace("-"," 年 ")+" 月");name.setGravity(17);flex(r,name);
        r.addView(pill("›",false,()->move(1)));
        Calendar c=Dates.parse(month+"-01");
        int shift=(c.get(Calendar.DAY_OF_WEEK)+5)%7,days=c.getActualMaximum(5);
        Map<String,List<Plan>> events=new TreeMap<>();
        for(Plan plan:Store.all(this))if(plan.active){
            int index=plan.seq;
            if(plan.period>=3){
                int delta=Dates.gap(plan.anchor,month+"-01");
                index=Math.max(index,delta/(plan.period==3?7:plan.step));
            }else{
                Calendar start=Dates.parse(plan.anchor);
                int delta=(c.get(1)-start.get(1))*12+c.get(2)-start.get(2);
                index=Math.max(index,delta/new int[]{1,12,3}[plan.period]);
            }
            if(!plan.auto||plan.trial)index=plan.seq;
            for(int i=index;i<=index+31;i++){
                String date=Dates.occurrence(plan.anchor,plan.period,plan.step,i);
                if(!date.startsWith(month))break;
                events.computeIfAbsent(date,k->new ArrayList<>()).add(plan);
                if(!plan.auto||plan.trial)break;
            }
        }
        r=row();add(p,r,16);
        for(char s:"一二三四五六日".toCharArray()){
            TextView t=small(""+s);t.setGravity(17);flex(r,t);
        }
        for(int i=0;i<((days+shift+6)/7)*7;i++){
            if(i%7==0){r=row();add(p,r,4);}
            int day=i-shift+1;String date=month+String.format(Locale.US,"-%02d",day);
            boolean valid=day>=1&&day<=days,has=events.containsKey(date);
            TextView v=txt(valid?day+(has?"•":""):"",14,has?accent:ink,has);
            v.setGravity(17);v.setMinHeight(dp(40));flex(r,v);
            if(!valid)continue;
            if(date.equals(selected)){v.setBackground(box(accent,11));v.setTextColor(card);}
            else if(has||date.equals(Dates.today()))v.setBackground(box(tint,11));
            click(v,()->{selected=selected.equals(date)?"":date;drawMonth();});
        }
        note("圆点标记预计日期。再次点击所选日期可查看整月。");
        label(selected.isEmpty()?"本月安排":selected);
        int n=0;
        for(String date:events.keySet())if(selected.isEmpty()||date.equals(selected))
            for(Plan plan:events.get(date)){planCard(body,plan,date+" · "+plan.kind());n++;}
        if(n==0)empty(body,"没有到期安排","选择带圆点的日期查看订阅。");
    }
}
