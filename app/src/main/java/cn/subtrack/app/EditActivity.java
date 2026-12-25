package cn.subtrack.app;
import android.app.DatePickerDialog;
import android.content.*;
import android.os.*;
import android.text.InputType;
import android.widget.*;
import java.util.*;
import java.math.BigDecimal;

public class EditActivity extends Screen {
    Plan p;
    EditText name,amount,badge,note,interval,lead;
    TextView category,cycle,currency,first,due,icon;
    androidx.appcompat.widget.SwitchCompat trial,auto,remind;
    boolean manual;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        long id=getIntent().getLongExtra("id",0);
        p=id==0?new Plan():Store.find(this,id);
        if(p==null){finish();return;}
        manual=id!=0;
        if(id==0){
            p.name=getIntent().getStringExtra("name");if(p.name==null)p.name="";
            p.cat=getIntent().getIntExtra("cat",7);p.color=getIntent().getIntExtra("color",0);
        }
        top(id==0?"新建订阅":"编辑订阅");
        LinearLayout r=row();add(body,r,8);
        icon=logo(p,48);r.addView(icon);gap(r,10);
        name=input("服务名称",p.name,48);flex(r,name);
        name.addTextChangedListener(new Watch(){public void afterTextChanged(android.text.Editable e){
            p.name=e.toString().trim();bindLogo(icon,p,48);
        }});
        label("每期金额");
        r=row();add(body,r,8);
        amount=input("0.00",id==0?"":BigDecimal.valueOf(p.cents,2).toPlainString(),11);
        amount.setInputType(8194);amount.setTextSize(21);flex(r,amount);gap(r,10);
        currency=pill(Plan.currencies[p.ccy]+"  ▾",false,()->pick("币种",Plan.currencies,p.ccy,i->{
            p.ccy=i;currency.setText(Plan.currencies[i]+"  ▾");
        }));r.addView(currency);
        LinearLayout opts=panel(body,14);pad(opts,14,4,14,4);
        category=choice(opts,"分类",Plan.groups[p.cat],()->pick("分类",Plan.groups,p.cat,i->{
            p.cat=i;category.setText(Plan.groups[i]);
        }));
        cycle=choice(opts,"计费周期",Dates.periods[p.period],()->pick("计费周期",Dates.periods,p.period,i->{
            p.period=i;cycle.setText(Dates.periods[i]);interval.setVisibility(i==4?android.view.View.VISIBLE:android.view.View.GONE);suggest();
        }));
        interval=number("自定义周期（天）",p.step);add(opts,interval,0);interval.setVisibility(p.period==4?android.view.View.VISIBLE:android.view.View.GONE);
        interval.addTextChangedListener(new Watch(){public void afterTextChanged(android.text.Editable e){suggest();}});
        first=choice(opts,"开始日期",p.first,()->date(true));
        due=choice(opts,"下次续费或到期",p.due(),()->date(false));
        note("开始日期仅用于推算周期。已付金额请在详情页确认。");
        LinearLayout switches=panel(body,12);pad(switches,14,4,14,6);
        auto=toggle(switches,"自动续费",p.auto);
        trial=toggle(switches,"免费试用中",p.trial);
        remind=toggle(switches,"到期提醒",p.lead>=0);
        LinearLayout leadRow=row();add(switches,leadRow,1);leadRow.addView(small("提前天数（0 为当天）"));
        gap(leadRow,10);lead=number("0–365",Math.max(0,p.lead));lead.setGravity(5|16);flex(leadRow,lead);
        leadRow.setVisibility(p.lead<0?android.view.View.GONE:android.view.View.VISIBLE);
        remind.setOnCheckedChangeListener((v,on)->leadRow.setVisibility(on?android.view.View.VISIBLE:android.view.View.GONE));
        label("自定义图标、底色与备注");
        badge=input("留空自动匹配图标，可填 ♪ 或缩写",p.badge,8);add(body,badge,8);
        badge.addTextChangedListener(new Watch(){public void afterTextChanged(android.text.Editable e){
            p.badge=e.toString().trim();bindLogo(icon,p,48);
        }});
        LinearLayout colors=row();add(body,colors,9);paintColors(colors);
        note=input("备注（选填）",p.note,500);note.setSingleLine(false);note.setMaxLines(5);add(body,note,12);
        bottom(id==0?"保存订阅":"保存修改",this::save);
    }
    void paintColors(LinearLayout bar){
        bar.removeAllViews();
        for(int i=0;i<8;i++){
            int c=i;TextView swatch=logo(i==p.color?"✓":"",i,32);swatch.setContentDescription("颜色 "+(i+1));
            LinearLayout slot=row();slot.setGravity(17);slot.addView(swatch);flex(bar,slot);
            click(slot,()->{p.color=c;bindLogo(icon,p,48);paintColors(bar);});
        }
    }
    void suggest(){
        if(manual||due==null)return;
        try{
            int days=Integer.parseInt(interval.getText().toString());
            if(days>0&&days<=3650)due.setText(Dates.occurrence(first.getText().toString(),p.period,days,1));
        }catch(Exception ignored){}
    }
    void date(boolean start){
        TextView field=start?first:due;
        Calendar c=Dates.parse(field.getText().toString());
        new DatePickerDialog(this,(v,y,m,d)->{
            field.setText(String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d));
            if(start)suggest();else manual=true;
        },c.get(1),c.get(2),c.get(5)).show();
    }
    androidx.appcompat.widget.SwitchCompat toggle(LinearLayout group,String text,boolean on){
        androidx.appcompat.widget.SwitchCompat s=new androidx.appcompat.widget.SwitchCompat(this);s.setText(text);s.setTextSize(15);s.setTextColor(ink);
        s.setChecked(on);s.setMinHeight(dp(46));add(group,s,0);return s;
    }
    EditText number(String hint,int n){
        EditText e=input(hint,""+n,4);e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setBackground(box(bg,12));return e;
    }
    TextView choice(LinearLayout group,String label,String value,Runnable r){
        LinearLayout line=row();add(group,line,0);pad(line,0,12,0,12);
        flex(line,txt(label,15,ink,false));TextView t=txt(value,15,accent,true);line.addView(t);
        gap(line,8);line.addView(txt("›",19,muted,false));click(line,r);return t;
    }
    void save(){
        if(p.name.isEmpty()){name.requestFocus();name.setError("请输入服务名称");return;}
        try{
            p.cents=new BigDecimal(amount.getText().toString()).movePointRight(2).longValueExact();
            if(p.cents<1||p.cents>9999999999L)throw new ArithmeticException();
        }catch(Exception e){amount.requestFocus();amount.setError("金额须大于 0，最多两位小数");return;}
        try{
            p.step=p.period==4?Integer.parseInt(interval.getText().toString()):30;
            p.lead=remind.isChecked()?Integer.parseInt(lead.getText().toString()):-1;
            if(p.step<1||p.step>3650||p.lead>365)throw new NumberFormatException();
        }catch(Exception e){toast("周期为 1 至 3650 天，提醒为 0 至 365 天");return;}
        p.first=first.getText().toString();
        String next=due.getText().toString();
        if(p.id==0||!next.equals(p.due())||
                p.first.compareTo(p.anchor)>0){p.anchor=next;p.seq=0;}
        p.trial=trial.isChecked();p.auto=auto.isChecked();p.note=note.getText().toString().trim();
        try{p.check();}catch(Exception e){toast("到期日期不能早于开始日期");return;}
        if(p.id==0)p.id=ContentUris.parseId(getContentResolver().insert(Store.URI,p.values()));
        else if(getContentResolver().update(Store.item(p.id),p.values(),null,null)!=1){toast("记录已不存在");return;}
        setResult(RESULT_OK,new Intent().putExtra("id",p.id));finish();
    }
}

