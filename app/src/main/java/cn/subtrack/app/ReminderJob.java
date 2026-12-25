package cn.subtrack.app;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import androidx.core.app.*;

public class ReminderJob extends JobService {
    static final String CHANNEL="renewal";
    static void schedule(Context c){
        JobScheduler js=(JobScheduler)c.getSystemService(JOB_SCHEDULER_SERVICE);
        if(js.getPendingJob(701)==null)
            js.schedule(new JobInfo.Builder(701,new ComponentName(c,ReminderJob.class))
                .setPeriodic(6*3600000L).setPersisted(true).build());
    }
    static boolean allowed(Context c){
        if(!NotificationManagerCompat.from(c).areNotificationsEnabled())return false;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel ch=c.getSystemService(NotificationManager.class).getNotificationChannel(CHANNEL);
            if(ch!=null&&ch.getImportance()==NotificationManager.IMPORTANCE_NONE)return false;
        }
        return true;
    }
    static int scan(Context c){
        if(!allowed(c)||!Rates.prefs(c).getBoolean("notify",true))return -1;
        int count=0;
        for(Plan p:Store.all(c)){
            if(!p.active||p.lead<0||Dates.gap(Dates.today(),p.due())>p.lead)continue;
            Bundle state=new Bundle();state.putString("due",p.due());
            if(!c.getContentResolver().call(Store.URI,"alert",""+p.id,state).getBoolean("ok"))continue;
            post(c,p);count++;
        }
        Rates.prefs(c).edit().putString("scan",new java.text.SimpleDateFormat("MM-dd HH:mm",
            java.util.Locale.CHINA).format(new java.util.Date())+" · "+count+" 条新提醒").apply();
        return count;
    }
    static void post(Context c,Plan p){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(
            new NotificationChannel(CHANNEL,"订阅到期",NotificationManager.IMPORTANCE_DEFAULT));
        Intent i=new Intent(c,DetailActivity.class).putExtra("id",p.id);
        PendingIntent go=PendingIntent.getActivity(c,(int)p.id,i,
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify((int)p.id,new NotificationCompat.Builder(c,CHANNEL)
            .setSmallIcon(R.drawable.ic_bell).setContentTitle(p.name+" · "+p.kind()+"提醒")
            .setContentText(p.due()+"   "+p.money()+"   "+Dates.when(p.due()))
            .setContentIntent(go).setAutoCancel(true).build());
    }
    @Override public boolean onStartJob(JobParameters params){
        new Thread(()->{
            try{scan(this);}
            finally{jobFinished(params,false);}
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){return true;}
}
