package cn.subtrack.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends Screen {
    boolean busy;
    @Override protected void onCreate(Bundle b){super.onCreate(b);}
    @Override protected void onResume(){super.onResume();show();}
    void show(){
        reset();top("设置与备份");
        LinearLayout prefs=panel(body,4);
        androidx.appcompat.widget.SwitchCompat mode=new androidx.appcompat.widget.SwitchCompat(this);mode.setText("深色模式");mode.setTextSize(16);mode.setTextColor(ink);
        mode.setChecked(dark);mode.setMinHeight(dp(43));add(prefs,mode,0);
        mode.setOnCheckedChangeListener((v,on)->{pref.edit().putBoolean("dark",on).apply();recreate();});
        androidx.appcompat.widget.SwitchCompat notify=new androidx.appcompat.widget.SwitchCompat(this);notify.setText("到期提醒");notify.setTextSize(16);notify.setTextColor(ink);
        notify.setChecked(pref.getBoolean("notify",true));notify.setMinHeight(dp(43));add(prefs,notify,0);
        notify.setOnCheckedChangeListener((v,on)->{
            pref.edit().putBoolean("notify",on).apply();
            if(on&&!ReminderJob.allowed(this))permission();
        });
        if(!ReminderJob.allowed(this))link(prefs,"开启系统通知","需要系统授权才能展示到期通知",this::permission);
        link(prefs,"立即检查到期项目",pref.getString("scan","每 6 小时计划检查，系统可能延后"),()->{
            int n=ReminderJob.scan(this);toast(n<0?"请开启提醒和系统通知":"本次新增 "+n+" 条提醒");show();
        });
        label("货币换算");
        LinearLayout money=panel(body,8);
        link(money,"更新参考汇率",busy?"正在请求…":"Frankfurter · "+pref.getString("rateDate","尚未更新"),this::fetch);
        link(money,"查看或手动设置","以人民币汇总，历史账单保留原折算值",this::rates);
        label("本地数据");
        LinearLayout storage=panel(body,8);
        link(storage,"导出备份","保存订阅和账单到 JSON 文件",()->startActivityForResult(
            new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json")
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"SubTrack-"+Dates.today()+".json"),31));
        link(storage,"恢复备份","用备份替换本机订阅与账单",()->startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),32));
        note("备份包含备注和金额，请妥善保管。偏好、汇率与通知状态不随文件迁移。");
        label("关于续期");
        note("SubTrack 1.1    ·    本地记录工具\n仅在更新汇率时联网，发送币种代码。\n参考汇率来源  Frankfurter  /  frankfurter.dev");
    }
    void permission(){
        if(Build.VERSION.SDK_INT>=33&&!pref.getBoolean("asked",false)){
            pref.edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},21);
        }else startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:"+getPackageName())));
    }
    void fetch(){
        if(busy)return;
        busy=true;show();
        new Thread(()->{
            String result;
            try{result="已更新至 "+Rates.fetch(getApplicationContext());}
            catch(Exception e){result="网络暂不可用，保留原值，可手动设置";}
            String msg=result;runOnUiThread(()->{busy=false;if(!isDestroyed()){toast(msg);show();}});
        }).start();
    }
    void rates(){
        LinearLayout panel=col();pad(panel,20,8,20,8);
        panel.addView(small("填写 1 元人民币可兑换的外币数，空白项不参与折算。"));
        EditText[] fields=new EditText[6];
        for(int i=1;i<=5;i++){
            LinearLayout r=row();add(panel,r,6);r.addView(title(Plan.currencies[i]));gap(r,16);
            fields[i]=input("未设置",pref.getString("rate"+i,""),20);fields[i].setInputType(8194);flex(r,fields[i]);
        }
        ScrollView sv=new ScrollView(this);sv.addView(panel);
        androidx.appcompat.app.AlertDialog d=new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("手动汇率").setView(sv).setNegativeButton("取消",null).setPositiveButton("保存",null).show();
        d.getButton(-1).setOnClickListener(v->{
            SharedPreferences.Editor ed=pref.edit();
            for(int i=1;i<=5;i++){
                String raw=fields[i].getText().toString();
                if(raw.isEmpty()){ed.remove("rate"+i);continue;}
                try{
                    double n=Double.parseDouble(raw);
                    if(!(n>=0.0001&&n<=100000))throw new NumberFormatException();
                    ed.putString("rate"+i,raw);
                }catch(Exception e){fields[i].setError("请输入有效的正数");return;}
            }
            ed.putString("rateDate","手动设置").apply();d.dismiss();show();
        });
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri u=data.getData();
        if(req==31)transfer(u,false);
        else if(req==32)confirm("替换当前数据？","恢复将覆盖全部订阅和账单。格式错误时保留原数据。","恢复",()->transfer(u,true));
    }
    void transfer(Uri u,boolean restore){
        new Thread(()->{
            boolean ok=false;
            try{
                ContentResolver cr=getContentResolver();
                if(restore){
                    ByteArrayOutputStream data=new ByteArrayOutputStream();
                    try(InputStream stream=cr.openInputStream(u)){
                        byte[] buf=new byte[8192];int n;
                        while((n=stream.read(buf))!=-1){
                            if(data.size()+n>8*1024*1024)throw new IOException();
                            data.write(buf,0,n);
                        }
                    }
                    ok=cr.call(Store.URI,"restore",data.toString("UTF-8"),null).getBoolean("ok");
                    if(ok)getSystemService(NotificationManager.class).cancelAll();
                }else{
                    String json=cr.call(Store.URI,"export",null,null).getString("json");
                    try(OutputStream stream=cr.openOutputStream(u,"wt")){
                        stream.write(json.getBytes(StandardCharsets.UTF_8));
                    }
                    ok=true;
                }
            }catch(Exception ignored){}
            boolean success=ok;runOnUiThread(()->toast(success?(restore?"已恢复备份":"已导出备份"):"操作失败，请检查文件和权限"));
        }).start();
    }
}
