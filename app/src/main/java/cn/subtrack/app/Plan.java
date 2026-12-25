package cn.subtrack.app;

import android.content.*;
import android.database.Cursor;
import java.util.*;
import java.math.*;

final class Plan {
    static final String[] groups={"影视娱乐","音乐","AI 服务","云存储","游戏","购物生活","办公工具","其他"};
    static final String[][] library={
        {"哔哩哔哩","腾讯视频","爱奇艺","优酷","Netflix"},
        {"网易云音乐","QQ 音乐","Spotify","Apple Music"},
        {"ChatGPT","Claude","Gemini","Midjourney"},
        {"百度网盘","夸克网盘","iCloud+","OneDrive"},
        {"Xbox Game Pass","PS Plus","原神月卡","明日方舟月卡"},
        {"京东 PLUS","淘宝 88VIP","美团会员"},
        {"WPS","Microsoft 365","Adobe Creative Cloud"},{}
    };
    static final String[] currencies={"CNY","USD","JPY","EUR","HKD","GBP"};
    static final String[] marks={"¥","US$","JP¥","€","HK$","£"};
    static final String[] colors={"#0A8274","#5964CA","#CE526A","#AD641D","#2F77AF","#8D54BB","#45556B","#A93F79"};
    long id, cents;
    String name="",badge="",first=Dates.today(),anchor=Dates.occurrence(first,0,1,1),note="";
    int cat,ccy,color,period,step=30,seq,lead=3;
    boolean active=true,trial,auto=true;
    String due(){return Dates.occurrence(anchor,period,step,seq);}
    String cycle(){return Dates.cycle(period,step);}
    String kind(){return trial?"试用到期":auto?"续费":"到期";}
    String money(){return money(ccy,cents);}
    static String money(int code,long n){
        return marks[code]+String.format(Locale.US,"%,.2f",n/100.0);
    }
    double annual(){return new double[]{12,1,4,365.0/7,365.0/step}[period];}
    String symbol(){
        if (!badge.isEmpty()) return badge;
        return name.isEmpty()?"+":name.substring(0,name.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT);
    }
    ContentValues values(){
        ContentValues v=new ContentValues();
        v.put("name",name);v.put("badge",badge);v.put("cat",cat);v.put("color",color);
        v.put("cents",cents);v.put("ccy",ccy);v.put("period",period);v.put("step",step);
        v.put("first",first);v.put("anchor",anchor);v.put("seq",seq);v.put("lead",lead);
        v.put("active",active?1:0);v.put("trial",trial?1:0);v.put("auto",auto?1:0);v.put("note",note);
        return v;
    }
    static Plan read(Cursor c){
        Plan p=new Plan();
        p.id=c.getLong(0);p.name=c.getString(1);p.badge=c.getString(2);p.cat=c.getInt(3);
        p.color=c.getInt(4);p.cents=c.getLong(5);p.ccy=c.getInt(6);p.period=c.getInt(7);
        p.step=c.getInt(8);p.first=c.getString(9);p.anchor=c.getString(10);
        p.seq=c.getInt(11);p.lead=c.getInt(12);p.active=c.getInt(13)==1;
        p.trial=c.getInt(14)==1;p.auto=c.getInt(15)==1;p.note=c.getString(16);
        return p;
    }
    void check(){
        if(name.trim().isEmpty()||name.length()>48||badge.length()>8||note.length()>500||
           cat<0||cat>=groups.length||ccy<0||ccy>=currencies.length||color<0||color>=colors.length||
           cents<1||cents>9999999999L||step<1||step>3650||period<0||period>4||
           seq<0||seq>100000||lead< -1||lead>365||Dates.gap(first,anchor)<0)
            throw new IllegalArgumentException("请核对金额、日期和周期");
        Dates.parse(due());
    }
}
