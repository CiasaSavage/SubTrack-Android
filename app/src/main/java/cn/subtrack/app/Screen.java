package cn.subtrack.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.util.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.*;
import java.util.*;

abstract class Screen extends AppCompatActivity {
    int bg,card,ink,muted,accent,tint,line,warn;
    boolean dark;
    LinearLayout head,body,foot,root;
    ScrollView scroll;
    SharedPreferences pref;
    @Override protected void onCreate(Bundle state){
        pref=Rates.prefs(this);
        dark=pref.getBoolean("dark",false);
        getDelegate().setLocalNightMode(dark?AppCompatDelegate.MODE_NIGHT_YES:AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(state);
        bg=color(dark?"#101B1D":"#F5F7F8");card=color(dark?"#1B292C":"#FFFFFF");
        ink=color(dark?"#E8F0EF":"#152F33");muted=color(dark?"#A1B5B8":"#64767D");
        accent=color(dark?"#72DFCA":"#007864");tint=color(dark?"#153F3B":"#DDF4EF");
        line=color(dark?"#2D4044":"#E5ECEC");warn=color(dark?"#FFAD99":"#B5422F");
        setContentView(R.layout.screen);
        root=findViewById(R.id.root);head=findViewById(R.id.header);
        body=findViewById(R.id.body);foot=findViewById(R.id.footer);scroll=findViewById(R.id.scroll);
        root.setBackgroundColor(bg);pad(body,18,2,18,24);pad(head,18,14,18,12);
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        WindowInsetsControllerCompat ic=WindowCompat.getInsetsController(getWindow(),root);
        ic.setAppearanceLightStatusBars(!dark);ic.setAppearanceLightNavigationBars(!dark);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(!dark&&Build.VERSION.SDK_INT<26?ink:bg);
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            androidx.core.graphics.Insets b=insets.getInsets(WindowInsetsCompat.Type.systemBars()
                |WindowInsetsCompat.Type.displayCutout()|WindowInsetsCompat.Type.ime());
            int edge=Math.max(0,(v.getWidth()-dp(620))/2);
            v.setPadding(b.left+edge,b.top,b.right+edge,b.bottom);return insets;
        });
    }
    int color(String hex){return Color.parseColor(hex);}
    int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
    void pad(View v,int a,int b,int c,int d){v.setPadding(dp(a),dp(b),dp(c),dp(d));}
    GradientDrawable box(int fill,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));return g;
    }
    void click(View v,Runnable run){
        v.setClickable(true);v.setFocusable(true);
        v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x24009980),null,box(-1,14)));
        v.setOnClickListener(x->run.run());
    }
    LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    LinearLayout col(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);return c;}
    void add(LinearLayout p,View v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);p.addView(v,lp);
    }
    void flex(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void gap(LinearLayout p,int n){p.addView(new Space(this),dp(n),dp(n));}
    TextView txt(String s,float size,int col,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(col);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1);
        return t;
    }
    TextView title(String s){return txt(s,16,ink,true);}
    TextView small(String s){return txt(s,13,muted,false);}
    TextView pill(String s,boolean active,Runnable r){
        TextView t=txt(s,14,active?Color.WHITE:accent,true);
        t.setBackground(box(active?color("#007864"):tint,13));t.setGravity(Gravity.CENTER);
        pad(t,14,10,14,10);t.setMinHeight(dp(42));if(r!=null)click(t,r);return t;
    }
    TextView button(String s,Runnable r){
        TextView b=pill(s,true,r);b.setTextSize(16);b.setMinHeight(dp(50));return b;
    }
    LinearLayout panel(LinearLayout to,int top){
        LinearLayout p=col();p.setBackground(box(card,19));pad(p,15,13,15,13);add(to,p,top);return p;
    }
    void label(String s){add(body,txt(s,17,ink,true),18);}
    void note(String s){add(body,small(s),8);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void top(String name){
        head.removeAllViews();
        TextView back=txt("‹",36,accent,false);back.setContentDescription("返回");click(back,this::finish);
        head.addView(back,dp(38),dp(46));flex(head,txt(name,22,ink,true));
    }
    void bottom(String s,Runnable r){
        pad(foot,18,8,18,10);foot.setBackgroundColor(card);flex(foot,button(s,r));
    }
    void open(Class<?> cls){startActivity(new Intent(this,cls));}
    void detail(long id){startActivity(new Intent(this,DetailActivity.class).putExtra("id",id));}
    TextView logo(String s,int idx,int size){
        TextView v=txt(s,size*.42f,Color.WHITE,true);v.setGravity(Gravity.CENTER);
        v.setBackground(box(color(Plan.colors[idx]),size/3));v.setSingleLine();
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));return v;
    }
    TextView logo(Plan plan,int size){
        TextView view=logo("",plan.color,size);
        bindLogo(view,plan,size);
        return view;
    }
    void bindLogo(TextView view,Plan plan,int size){
        int id=BrandIcons.resolve(plan.name,plan.badge);
        view.setText(id==0?plan.symbol():"");
        GradientDrawable tile=box(id==0?color(Plan.colors[plan.color]):Color.WHITE,size/4);
        if(id==0){
            view.setBackground(tile);
        }else{
            Drawable art=androidx.appcompat.content.res.AppCompatResources.getDrawable(this,id);
            if(id==R.drawable.brand_midjourney)art=new InsetDrawable(art,dp(size/7));
            LayerDrawable layers=new LayerDrawable(new Drawable[]{tile,art});
            layers.setLayerGravity(1,Gravity.FILL);
            view.setBackground(layers);
        }
        view.setClipToOutline(true);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void field(LinearLayout p,String k,String value){
        LinearLayout r=row();add(p,r,10);r.addView(small(k));gap(r,12);
        TextView t=txt(value,14,ink,true);t.setGravity(Gravity.END);flex(r,t);
    }
    void link(LinearLayout p,String text,String desc,Runnable action){
        LinearLayout r=row();pad(r,1,12,1,12);add(p,r,0);LinearLayout left=col();flex(r,left);
        left.addView(title(text));if(!desc.isEmpty())add(left,small(desc),5);
        gap(r,10);r.addView(txt("›",23,muted,false));click(r,action);
    }
    void confirm(String title,String message,String yes,Runnable r){
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setNegativeButton("取消",null).setPositiveButton(yes,(d,w)->r.run()).show();
    }
    EditText input(String hint,String value,int limit){
        EditText e=new EditText(this);e.setHint(hint);e.setHintTextColor(muted);e.setText(value);
        e.setSingleLine(true);e.setTextSize(16);e.setTextColor(ink);
        e.setBackground(box(card,14));pad(e,13,12,13,12);e.setMinHeight(dp(48));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});return e;
    }
    void pick(String title,String[] options,int checked,java.util.function.IntConsumer choose){
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(options,checked,(d,i)->{d.dismiss();choose.accept(i);}).show();
    }
    void reset(){body.removeAllViews();head.removeAllViews();foot.removeAllViews();}
    void empty(LinearLayout holder,String name,String msg){
        LinearLayout p=panel(holder,12);p.setGravity(Gravity.CENTER);pad(p,18,25,18,25);
        p.addView(title(name));TextView t=small(msg);t.setGravity(Gravity.CENTER);add(p,t,8);
    }
    void planRow(LinearLayout r,Plan p,String info){
        r.removeAllViews();r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);
        pad(r,13,14,13,14);r.setBackground(box(card,17));r.addView(logo(p,43));gap(r,12);
        LinearLayout left=col();flex(r,left);
        TextView n=title(p.name);n.setMaxLines(2);n.setEllipsize(TextUtils.TruncateAt.END);left.addView(n);
        add(left,small(info),5);gap(r,4);
        LinearLayout right=col();right.setGravity(Gravity.END);r.addView(right);
        TextView amt=title(p.money());amt.setMaxWidth(dp(145));amt.setGravity(Gravity.END);right.addView(amt,-2,-2);
        TextView sub=txt(!p.active?"已暂停":p.trial?"试用中":p.cycle(),12,p.trial?accent:muted,false);
        gap(right,5);right.addView(sub,-2,-2);click(r,()->detail(p.id));
    }
    void planCard(LinearLayout to,Plan p,String info){LinearLayout r=row();add(to,r,9);planRow(r,p,info);}
    void chips(LinearLayout to,String[] texts,int selected,java.util.function.IntConsumer onTap){
        HorizontalScrollView h=new HorizontalScrollView(this);h.setHorizontalScrollBarEnabled(false);
        LinearLayout bar=row();h.addView(bar);add(to,h,10);
        for(int i=0;i<texts.length;i++){
            int index=i;TextView v=pill(texts[i],i==selected,()->onTap.accept(index));
            if(i!=selected){v.setTextColor(muted);v.setBackground(box(card,12));}
            pad(v,14,7,14,7);v.setMinHeight(dp(37));bar.addView(v);gap(bar,8);
            if(i==selected)h.post(()->h.scrollTo(Math.max(0,v.getLeft()-dp(85)),0));
        }
    }
    static abstract class Watch implements TextWatcher{
        public void beforeTextChanged(CharSequence s,int a,int b,int c){}
        public void onTextChanged(CharSequence s,int a,int b,int c){}
    }
}
