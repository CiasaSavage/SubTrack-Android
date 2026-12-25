package cn.subtrack.app;

import android.content.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class Rates {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",0);}
    static long yuan(Context c,int code,long cents){
        if(code==0)return cents;
        double unit=Double.parseDouble(prefs(c).getString("rate"+code,"0"));
        return unit>0?Math.round(cents/unit):-1;
    }
    static String fetch(Context c) throws Exception {
        URL url=new URL("https://api.frankfurter.dev/v2/rates?base=CNY&quotes=USD,JPY,EUR,HKD,GBP");
        HttpURLConnection conn=(HttpURLConnection)url.openConnection();
        conn.setConnectTimeout(7500);conn.setReadTimeout(8000);
        try(BufferedReader r=new BufferedReader(new InputStreamReader(conn.getInputStream(),"UTF-8"))){
            StringBuilder body=new StringBuilder();
            String line;while((line=r.readLine())!=null)body.append(line);
            JSONArray a=new JSONArray(body.toString());
            SharedPreferences.Editor edit=prefs(c).edit();
            Set<Integer> seen=new HashSet<>();
            String date="9999-12-31";
            for(int k=0;k<a.length();k++){
                JSONObject obj=a.getJSONObject(k);
                int idx=Arrays.asList(Plan.currencies).indexOf(obj.getString("quote"));
                double rate=obj.getDouble("rate");
                if(idx>0&&rate>0&&Double.isFinite(rate)&&obj.getString("base").equals("CNY")){
                    edit.putString("rate"+idx,Double.toString(rate));seen.add(idx);
                    String d=obj.getString("date");Dates.parse(d);if(d.compareTo(date)<0)date=d;
                }
            }
            if(seen.size()!=5)throw new IOException("missing rates");
            edit.putString("rateDate",date).apply();return date;
        }finally{conn.disconnect();}
    }
}
