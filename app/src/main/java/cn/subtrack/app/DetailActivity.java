package cn.subtrack.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;

public class DetailActivity extends Screen {
    Plan p;
    @Override protected void onCreate(Bundle b){super.onCreate(b);show();}
    void show(){
        p=Store.find(this,getIntent().getLongExtra("id",-1));
        if(p==null){toast("该订阅已删除");finish();return;}
        reset();top("订阅详情");
        head.addView(pill("编辑",false,()->startActivityForResult(
            new Intent(this,EditActivity.class).putExtra("id",p.id),12)));
        LinearLayout hero=panel(body,8);hero.setGravity(17);pad(hero,15,20,15,20);
        hero.addView(logo(p,56));gap(hero,10);hero.addView(title(p.name),-2,-2);
        gap(hero,6);hero.addView(txt(p.money(),30,ink,true),-2,-2);gap(hero,6);
        hero.addView(txt(p.active?Dates.when(p.due())+" · "+p.kind():"已暂停",15,accent,true),-2,-2);
        LinearLayout facts=panel(body,12);pad(facts,16,5,16,15);
        field(facts,"类别",Plan.groups[p.cat]);field(facts,"计费周期",p.cycle());
        field(facts,"开始日期",p.first);field(facts,p.kind()+"日期",p.due());
        field(facts,"自动续费",p.auto?"已开启":"已关闭");
        field(facts,"到期提醒",p.lead<0?"已关闭":p.lead==0?"当天":"提前 "+p.lead+" 天");
        if(!p.note.isEmpty())field(facts,"备注",p.note);
        LinearLayout ops=row();add(body,ops,12);
        flex(ops,pill(p.active?"暂停订阅":"恢复订阅",false,this::toggle));gap(ops,10);
        TextView remove=pill("删除订阅",false,()->confirm("删除「"+p.name+"」？",
            "将停止提醒并移除此订阅，已确认的历史账单仍保留在统计中。","删除",this::remove));
        remove.setTextColor(warn);remove.setBackground(box(card,13));flex(ops,remove);
        label("扣费记录");int count=0;
        for(Store.Bill b:Store.history(this))if(b.plan==p.id){
            LinearLayout item=panel(body,8);field(item,b.paid+" 确认",Plan.money(b.ccy,b.cents));count++;
        }
        if(count==0)note("确认付款后会在这里记录原币金额和日期。");
        if(p.active)bottom(p.trial?"确认试用转付费":"确认本期已付款",this::pay);
        else {foot.setPadding(0,0,0,0);foot.setBackgroundColor(bg);}
    }
    void remove(){
        getContentResolver().delete(Store.item(p.id),null,null);
        getSystemService(NotificationManager.class).cancel((int)p.id);finish();
    }
    void toggle(){
        p.active=!p.active;
        getContentResolver().update(Store.item(p.id),p.values(),null,null);
        if(!p.active)getSystemService(NotificationManager.class).cancel((int)p.id);
        show();
    }
    void pay(){
        if(Rates.yuan(this,p.ccy,p.cents)<0){
            confirm("需要汇率","先更新或手动设置汇率，再记录该笔人民币折算金额。","前往设置",()->open(SettingsActivity.class));return;
        }
        String next=Dates.occurrence(p.anchor,p.period,p.step,p.seq+1);
        confirm("记录 "+p.money()+" 付款？","按今天记账，下次日期调整为 "+next+"。仅记录已发生的付款，不会发起扣费。","确认记录",()->{
            Bundle b=new Bundle();b.putString("due",p.due());
            boolean ok=getContentResolver().call(Store.URI,"pay",""+p.id,b).getBoolean("ok");
            toast(ok?"已记录付款":"此期已记录或数据有变，请核对");show();
        });
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==12&&result==RESULT_OK){show();toast("修改已保存");}
    }
}
