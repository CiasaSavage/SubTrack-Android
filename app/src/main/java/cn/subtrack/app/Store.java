package cn.subtrack.app;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.net.Uri;
import android.os.Bundle;
import java.util.*;
import org.json.*;

public class Store extends ContentProvider {
    static final Uri URI=Uri.parse("content://cn.subtrack.app.data/plans");
    static final String CHANGE="cn.subtrack.app.CHANGED";
    static final String[] SQL={
        "CREATE TABLE plans (_id INTEGER PRIMARY KEY AUTOINCREMENT,"+
        "name TEXT NOT NULL,badge TEXT,cat INTEGER,color INTEGER,"+
        "cents INTEGER NOT NULL CHECK(cents>0),ccy INTEGER,period INTEGER,"+
        "step INTEGER,first TEXT,anchor TEXT,seq INTEGER,lead INTEGER,"+
        "active INTEGER,trial INTEGER,auto INTEGER,note TEXT)",
        "CREATE TABLE bills (_id INTEGER PRIMARY KEY AUTOINCREMENT,"+
        "plan INTEGER REFERENCES plans(_id) ON DELETE SET NULL,"+
        "name TEXT,cat INTEGER,day TEXT,paid TEXT,cents INTEGER,ccy INTEGER,"+
        "yuan INTEGER,UNIQUE(plan,day))",
        "CREATE TABLE alerts (plan INTEGER PRIMARY KEY REFERENCES plans(_id) "+
        "ON DELETE CASCADE,due TEXT NOT NULL)"
    };
    private SQLiteOpenHelper helper;
    @Override public boolean onCreate(){
        helper=new SQLiteOpenHelper(getContext(),"subtrack.db",null,1){
            public void onConfigure(SQLiteDatabase db){db.setForeignKeyConstraintsEnabled(true);}
            public void onCreate(SQLiteDatabase db){for(String s:SQL) db.execSQL(s);}
            public void onUpgrade(SQLiteDatabase db,int a,int b){throw new IllegalStateException();}
        };
        return true;
    }
    static Uri item(long id){return ContentUris.withAppendedId(URI,id);}
    static Uri bills(){return Uri.parse("content://cn.subtrack.app.data/bills");}
    private void changed(){
        Context c=getContext();
        c.getContentResolver().notifyChange(URI,null);
        c.sendBroadcast(new Intent(CHANGE).setPackage(c.getPackageName()));
    }
    @Override public String getType(Uri u){return "vnd.android.cursor."+
        (u.getPathSegments().size()>1?"item":"dir")+"/vnd.subtrack.record";}
    @Override public Cursor query(Uri u,String[] cols,String sel,String[] args,String sort){
        boolean bill=u.equals(bills());
        String where=null;
        String[] bind=null;
        if(!bill&&!u.equals(URI)){where="_id=?";bind=new String[]{""+ContentUris.parseId(u)};}
        Cursor c=helper.getReadableDatabase().query(bill?"bills":"plans",null,where,bind,
            null,null,"_id DESC");
        c.setNotificationUri(getContext().getContentResolver(),URI);
        return c;
    }
    @Override public Uri insert(Uri u,ContentValues v){
        long id=helper.getWritableDatabase().insertOrThrow("plans",null,v);
        changed();return item(id);
    }
    @Override public int update(Uri u,ContentValues v,String q,String[] a){
        SQLiteDatabase db=helper.getWritableDatabase();
        String[] id={""+ContentUris.parseId(u)};
        int n=db.update("plans",v,"_id=?",id);
        if(n>0){db.delete("alerts","plan=?",id);changed();}
        return n;
    }
    @Override public int delete(Uri u,String q,String[] a){
        int n=helper.getWritableDatabase().delete("plans","_id=?",new String[]{""+ContentUris.parseId(u)});
        if(n>0)changed();return n;
    }
    static ArrayList<Plan> all(Context c){
        ArrayList<Plan> list=new ArrayList<>();
        try(Cursor rows=c.getContentResolver().query(URI,null,null,null,null)){
            while(rows.moveToNext())list.add(Plan.read(rows));
        }
        list.sort(Comparator.comparing((Plan p)->!p.active).thenComparing(Plan::due));
        return list;
    }
    static Plan find(Context c,long id){
        try(Cursor rows=c.getContentResolver().query(item(id),null,null,null,null)){
            return rows.moveToFirst()?Plan.read(rows):null;
        }
    }
    static class Bill {
        long plan,cents,yuan;
        String name,day,paid;
        int cat,ccy;
        Bill(Cursor r){
            plan=r.getLong(1);name=r.getString(2);cat=r.getInt(3);day=r.getString(4);
            paid=r.getString(5);cents=r.getLong(6);ccy=r.getInt(7);yuan=r.getLong(8);
        }
    }
    static List<Bill> history(Context c){
        List<Bill> result=new ArrayList<>();
        try(Cursor r=c.getContentResolver().query(bills(),null,null,null,null)){
            while(r.moveToNext())result.add(new Bill(r));
        }
        return result;
    }
    private boolean pay(SQLiteDatabase db,long id,String expected){
        String[] key={""+id};
        try(Cursor r=db.query("plans",null,"_id=?",key,null,null,null)){
            if(!r.moveToFirst())return false;
            Plan p=Plan.read(r);
            if(!p.active||!expected.equals(p.due()))return false;
            db.execSQL("INSERT INTO bills(plan,name,cat,day,paid,cents,ccy,yuan) VALUES(?,?,?,?,?,?,?,?)",
                new Object[]{id,p.name,p.cat,p.due(),Dates.today(),p.cents,p.ccy,
                    Rates.yuan(getContext(),p.ccy,p.cents)});
            p.seq++;p.trial=false;p.check();
            db.update("plans",p.values(),"_id=?",key);
            db.delete("alerts","plan=?",key);
            return true;
        }
    }
    @Override public Bundle call(String method,String arg,Bundle extras){
        Bundle out=new Bundle();
        SQLiteDatabase db=helper.getWritableDatabase();
        db.beginTransaction();
        try{
            if("export".equals(method))out.putString("json",exportData(db));
            else if("restore".equals(method))restore(db,new JSONObject(arg));
            else if("pay".equals(method)){
                if(!pay(db,Long.parseLong(arg),extras.getString("due")))return out;
            }else if("alert".equals(method)){
                long id=Long.parseLong(arg);
                String date=extras.getString("due");
                if(DatabaseUtils.longForQuery(db,"SELECT count(*) FROM alerts WHERE plan=? AND due=?",
                        new String[]{arg,date})>0)return out;
                db.execSQL("INSERT OR REPLACE INTO alerts VALUES(?,?)",new Object[]{id,date});
            }else return out;
            db.setTransactionSuccessful();out.putBoolean("ok",true);
        }catch(Exception e){android.util.Log.w("SubTrack",method+" failed",e);}
        finally{db.endTransaction();}
        if(out.getBoolean("ok")&&("pay".equals(method)||"restore".equals(method)))changed();
        return out;
    }
    private String exportData(SQLiteDatabase db)throws Exception{
        JSONObject obj=new JSONObject().put("format","SubTrack1");
        for(String table:new String[]{"plans","bills"}){
            JSONArray arr=new JSONArray();
            try(Cursor r=db.query(table,null,null,null,null,null,"_id")){
                while(r.moveToNext()){
                    JSONObject row=new JSONObject();
                    for(int i=0;i<r.getColumnCount();i++)
                        row.put(r.getColumnName(i),r.isNull(i)?JSONObject.NULL:r.getString(i));
                    arr.put(row);
                }
            }
            obj.put(table,arr);
        }
        return obj.toString();
    }
    private void restore(SQLiteDatabase db,JSONObject obj)throws Exception{
        if(!"SubTrack1".equals(obj.getString("format")))throw new JSONException("format");
        db.delete("bills",null,null);db.delete("plans",null,null);
        for(String table:new String[]{"plans","bills"}){
            JSONArray data=obj.getJSONArray(table);
            try(Cursor schema=db.rawQuery("SELECT * FROM "+table+" LIMIT 0",null)){
                for(int i=0;i<data.length();i++){
                    JSONObject row=data.getJSONObject(i);ContentValues v=new ContentValues();
                    for(String k:schema.getColumnNames()){
                        if(table.equals("bills")&&k.equals("plan")&&row.isNull(k))v.putNull(k);
                        else v.put(k,row.getString(k));
                    }
                    if(row.getLong("_id")<=0)throw new JSONException("id");
                    db.insertOrThrow(table,null,v);
                }
            }
        }
        try(Cursor r=db.rawQuery("SELECT * FROM plans",null)){
            while(r.moveToNext())Plan.read(r).check();
        }
        try(Cursor r=db.rawQuery("SELECT * FROM bills",null)){
            while(r.moveToNext()){
                Bill b=new Bill(r);Dates.parse(b.day);Dates.parse(b.paid);
                if(b.ccy<0||b.ccy>=Plan.currencies.length||b.cat<0||b.cat>=Plan.groups.length
                    ||b.cents<1||b.yuan<0) throw new JSONException("bill");
            }
        }
    }
}
