package cn.subtrack.app;

import java.util.*;
import java.text.*;

final class Dates {
    static final String[] periods = {"每月","每年","每季度","每周","自定义天数"};
    static String format(Calendar c) {
        return String.format(Locale.US,"%04d-%02d-%02d",c.get(1),c.get(2)+1,c.get(5));
    }
    static String today() { return format(Calendar.getInstance()); }
    static Calendar parse(String day) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"),Locale.US);
        c.clear();
        c.setLenient(false);
        if (!day.matches("[12][0-9]{3}-[0-9]{2}-[0-9]{2}")) throw new IllegalArgumentException("日期格式不符");
        c.set(Integer.parseInt(day.substring(0,4)),Integer.parseInt(day.substring(5,7))-1,
              Integer.parseInt(day.substring(8)));
        c.getTimeInMillis();
        return c;
    }
    static int gap(String a, String b) {
        return (int)((parse(b).getTimeInMillis()-parse(a).getTimeInMillis())/86400000L);
    }
    static String add(String date,int days) {
        Calendar c=parse(date); c.add(Calendar.DATE,days); return format(c);
    }
    // Start every occurrence at the original anchor to avoid February drift.
    static String occurrence(String anchor,int period,int interval,int index) {
        Calendar c=parse(anchor);
        if (period<3) c.add(Calendar.MONTH,new int[]{1,12,3}[period]*index);
        else c.add(Calendar.DATE,(period==3?7:interval)*index);
        return format(c);
    }
    static String month(String day,int offset) {
        return occurrence(day.substring(0,7)+"-01",0,1,offset).substring(0,7);
    }
    static String when(String day) {
        int n=gap(today(),day);
        return n<0?"已过 "+(-n)+" 天":n==0?"今天":n==1?"明天":n+" 天后";
    }
    static String cycle(int p,int step) { return p==4?"每 "+step+" 天":periods[p]; }
}
