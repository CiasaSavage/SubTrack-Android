package cn.subtrack.app;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import androidx.recyclerview.widget.*;
import androidx.core.content.ContextCompat;
import java.util.*;

public class MainActivity extends Screen {
    int tab,filter;
    String query="";
    boolean showPaused;
    ArrayList<Plan> plans;
    List<Store.Bill> bills;
    RecyclerView list;
    final BroadcastReceiver changed=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){if(hasWindowFocus())redraw();}
    };
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){tab=state.getInt("tab");filter=state.getInt("filter");query=state.getString("q","");}
        ContextCompat.registerReceiver(this,changed,new IntentFilter(Store.CHANGE),ContextCompat.RECEIVER_NOT_EXPORTED);
        ReminderJob.schedule(this);
    }
    @Override protected void onSaveInstanceState(Bundle b){
        b.putInt("tab",tab);b.putInt("filter",filter);b.putString("q",query);super.onSaveInstanceState(b);
    }
    @Override protected void onResume(){
        super.onResume();
        if(dark!=pref.getBoolean("dark",false)){recreate();return;}
        redraw();
    }
    @Override protected void onDestroy(){unregisterReceiver(changed);super.onDestroy();}
    void go(int i){tab=i;scroll.scrollTo(0,0);redraw();}
    void redraw(){
        plans=Store.all(this);bills=Store.history(this);
        reset();if(list!=null){root.removeView((View)list.getTag());root.removeView(list);list=null;}
        pad(body,18,2,18,24);scroll.setVisibility(View.VISIBLE);
        String[] names={"概览","订阅","统计","我的"};
        flex(head,txt(tab==0?"续期":names[tab],26,ink,true));
        if(tab==0||tab==1){
            head.addView(pill("日历",false,()->open(CalendarActivity.class)));gap(head,8);
            head.addView(pill("＋ 添加",true,()->startActivityForResult(new Intent(this,LibraryActivity.class),10)));
        }
        foot.setBackgroundColor(card);pad(foot,6,8,6,7);
        for(int i=0;i<4;i++){
            int pos=i,fg=i==tab?accent:muted;
            LinearLayout btn=col();btn.setGravity(17);flex(foot,btn);
            btn.addView(new Art(this,i,fg),dp(23),dp(23));gap(btn,4);
            btn.addView(txt(names[i],12,fg,i==tab),-2,-2);click(btn,()->go(pos));
        }
        if(tab==0)home();
        else if(tab==1)subscriptions();
        else if(tab==2)stats();
        else mine();
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==10&&result==RESULT_OK&&data!=null){
            tab=1;query="";filter=0;showPaused=false;
            toast("已添加订阅");
            if(Build.VERSION.SDK_INT>=33&&!pref.getBoolean("asked",false)&&pref.getBoolean("notify",true)){
                pref.edit().putBoolean("asked",true).apply();
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},41);
            }
        }
    }
    long sum(String prefix){
        long v=0;for(Store.Bill b:bills)if(b.paid.startsWith(prefix))v+=b.yuan;return v;
    }
    void home(){
        long paid=sum(Dates.month(Dates.today(),0)),year=0;
        int live=0,missing=0,soon=0;
        for(Plan p:plans)if(p.active){
            live++;int days=Dates.gap(Dates.today(),p.due());if(days>=0&&days<=7)soon++;
            if(!p.auto)continue;
            long amount=Rates.yuan(this,p.ccy,p.cents);
            if(amount<0)missing++;else year+=Math.round(amount*p.annual());
        }
        FrameLayout hero=new FrameLayout(this);add(body,hero,6);
        GradientDrawable backdrop=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{color("#103838"),color("#006F60")});
        backdrop.setCornerRadius(dp(23));hero.setBackground(backdrop);hero.setClipToOutline(true);
        hero.addView(new Art(this,4,0x30ABF1DB),-1,-1);
        LinearLayout content=col();pad(content,20,20,18,20);hero.addView(content,-1,-2);
        int white=Color.WHITE,mint=color("#C7ECE3");
        content.addView(txt("本月已确认支出  ·  CNY",14,mint,false));
        TextView total=txt(Plan.money(0,paid),35,white,true);add(content,total,7);
        gap(content,19);LinearLayout metrics=row();add(content,metrics,0);
        String[] values={""+live,""+soon,Plan.money(0,year)};
        for(int i=0;i<3;i++){
            LinearLayout segment=col();
            metrics.addView(segment,new LinearLayout.LayoutParams(0,-2,i==2?1.5f:1));
            segment.addView(txt(new String[]{"启用中","7 天内到期","年化续费估算"}[i],12,mint,false));
            add(segment,txt(values[i],17,white,true),5);
        }
        click(hero,()->go(2));
        if(missing>0)add(body,pill(missing+" 项外币待换算 · 设置汇率",false,()->open(SettingsActivity.class)),10);
        if(!ReminderJob.allowed(this)&&live>0&&pref.getBoolean("notify",true))
            add(body,pill("开启系统通知，接收到期提醒",false,()->open(SettingsActivity.class)),10);
        LinearLayout r=row();add(body,r,21);flex(r,txt("续费与到期",18,ink,true));
        TextView more=txt("查看全部  ›",14,accent,true);click(more,()->go(1));r.addView(more);
        if(live==0){
            empty(body,"暂无启用中的订阅","从常用服务中选择，或自己定义一项订阅。");
            add(body,button("添加第一项订阅",()->startActivityForResult(new Intent(this,LibraryActivity.class),10)),12);
        }
        int n=0;
        for(Plan p:plans)if(p.active&&n++<5)
            planCard(body,p,p.due().substring(5).replace("-","/")+"  ·  "+Dates.when(p.due())+" "+p.kind());
        if(live>0)note("确认付款后计入支出。年化估算仅包含自动续费项目。");
    }
    class Holder extends RecyclerView.ViewHolder{
        LinearLayout box;
        Holder(LinearLayout v){super(v);box=v;}
    }
    class Items extends RecyclerView.Adapter<Holder>{
        final List<Plan> rows=new ArrayList<>();
        public Holder onCreateViewHolder(ViewGroup parent,int type){
            LinearLayout r=row();
            RecyclerView.LayoutParams lp=new RecyclerView.LayoutParams(-1,-2);lp.bottomMargin=dp(9);r.setLayoutParams(lp);
            return new Holder(r);
        }
        public void onBindViewHolder(Holder h,int i){
            Plan p=rows.get(i);planRow(h.box,p,Plan.groups[p.cat]+" · "+p.due().substring(5).replace("-","/"));
        }
        public int getItemCount(){return rows.size();}
        void apply(TextView count){
            rows.clear();
            for(Plan p:plans){
                if(filter!=0&&p.cat!=filter-1)continue;
                if(showPaused&&p.active)continue;
                String hay=(p.name+" "+p.note+" "+Plan.groups[p.cat]).toLowerCase(Locale.ROOT);
                if(hay.contains(query.toLowerCase(Locale.ROOT).trim()))rows.add(p);
            }
            count.setText(rows.isEmpty()?"没有匹配的订阅":"共 "+rows.size()+" 项 · 按到期日排列");
            notifyDataSetChanged();
        }
    }
    void subscriptions(){
        scroll.setVisibility(View.GONE);
        list=new RecyclerView(this);list.setLayoutManager(new LinearLayoutManager(this));
        root.addView(list,2,new LinearLayout.LayoutParams(-1,0,1));pad(list,18,0,18,6);
        LinearLayout controls=col();pad(controls,18,4,18,10);
        list.setTag(controls);root.addView(controls,2);
        EditText search=input("搜索名称、分类或备注",query,60);add(controls,search,0);
        String[] options=new String[9];options[0]="全部";System.arraycopy(Plan.groups,0,options,1,8);
        chips(controls,options,filter,i->{filter=i;redraw();});
        LinearLayout bar=row();add(controls,bar,8);TextView count=small("");flex(bar,count);
        TextView pause=txt(showPaused?"显示全部":"只看暂停",13,accent,true);pad(pause,8,7,2,7);
        click(pause,()->{showPaused=!showPaused;redraw();});bar.addView(pause);
        Items adapter=new Items();list.setAdapter(adapter);adapter.apply(count);
        search.addTextChangedListener(new Watch(){
            public void afterTextChanged(Editable e){query=e.toString();adapter.apply(count);}
        });
    }
    void stats(){
        String month=Dates.month(Dates.today(),0);
        LinearLayout totals=panel(body,6);
        totals.addView(small("本年度已确认支出 · "+month.substring(0,4)));
        add(totals,txt(Plan.money(0,sum(month.substring(0,4))),30,ink,true),6);
        field(totals,"本月支出",Plan.money(0,sum(month)));
        label("近六个月支出");
        LinearLayout chart=panel(body,9);Art a=new Art(this,5,ink);a.values=new long[6];
        for(int i=0;i<6;i++)a.values[i]=sum(Dates.month(Dates.today(),i-5));
        chart.addView(a,-1,dp(132));
        label("本月分类占比");
        long[] cats=new long[8];long total=sum(month);
        for(Store.Bill b:bills)if(b.paid.startsWith(month))cats[b.cat]+=b.yuan;
        if(total==0)empty(body,"本月暂无账单","在订阅详情确认付款后查看分类占比。");
        else{
            LinearLayout group=panel(body,9);
            for(int i=0;i<8;i++)if(cats[i]>0){
                float f=(float)cats[i]/total;
                field(group,Plan.groups[i],Plan.money(0,cats[i])+String.format(Locale.CHINA,"   %.1f%%",100*f));
                LinearLayout line=row();add(group,line,7);line.setBackground(box(bg,4));line.setWeightSum(1f);
                View bar=new View(this);bar.setBackground(box(color(Plan.colors[i]),4));line.addView(bar,new LinearLayout.LayoutParams(0,dp(7),f));
            }
        }
        label("全部账单");
        if(bills.isEmpty())note("这里仅记录手动确认的付款。");
        for(Store.Bill b:bills){
            LinearLayout group=panel(body,9);field(group,b.name,Plan.money(0,b.yuan));
            add(group,small(b.paid+"  ·  "+Plan.money(b.ccy,b.cents)+"  ·  "+Plan.groups[b.cat]),6);
        }
    }
    void mine(){
        LinearLayout p=panel(body,6);
        p.addView(txt("SubTrack",24,accent,true));add(p,small("续期  /  本地订阅管理"),5);
        field(p,"订阅记录",plans.size()+" 项");field(p,"历史账单",bills.size()+" 笔");
        LinearLayout nav=panel(body,12);
        link(nav,"续费日历","查看每一天的续费与到期安排",()->open(CalendarActivity.class));
        link(nav,"设置与备份","提醒、深色模式、汇率、数据迁移",()->open(SettingsActivity.class));
        note("数据保存在此设备。续期不连接支付账户，暂停或删除记录不会取消平台会员。");
    }
}

