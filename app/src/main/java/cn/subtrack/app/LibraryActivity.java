package cn.subtrack.app;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.widget.*;
import java.util.Locale;

public class LibraryActivity extends Screen {
    LinearLayout results;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);top("添加订阅");
        EditText search=input("搜索会员或服务名称","",60);add(body,search,4);
        add(body,button("＋  自定义订阅",()->edit("",7,0)),12);
        results=col();add(body,results,0);
        search.addTextChangedListener(new Watch(){
            public void afterTextChanged(Editable e){show(e.toString().trim().toLowerCase(Locale.ROOT));}
        });
        show("");
    }
    void show(String q){
        results.removeAllViews();
        for(int i=0;i<Plan.library.length;i++){
            LinearLayout group=null;
            for(int k=0;k<Plan.library[i].length;k++){
                String name=Plan.library[i][k];
                if(!name.toLowerCase(Locale.ROOT).contains(q))continue;
                if(group==null){
                    add(results,txt(Plan.groups[i],17,ink,true),20);group=panel(results,9);pad(group,14,4,14,4);
                }
                int cat=i, c=(i*3+k+1)%8;
                LinearLayout r=row();add(group,r,0);pad(r,0,9,0,9);
                Plan preview=new Plan();preview.name=name;preview.color=c;
                r.addView(logo(preview,38));gap(r,12);flex(r,title(name));
                r.addView(txt("＋",20,accent,false));click(r,()->edit(name,cat,c));
            }
        }
        if(results.getChildCount()==0)empty(results,"没有匹配的模板","可以自定义名称、图标和周期");
    }
    void edit(String name,int cat,int color){
        startActivityForResult(new Intent(this,EditActivity.class)
            .putExtra("name",name).putExtra("cat",cat).putExtra("color",color),11);
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==11&&result==RESULT_OK){setResult(result,data);finish();}
    }
}
