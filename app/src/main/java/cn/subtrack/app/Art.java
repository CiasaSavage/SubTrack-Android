package cn.subtrack.app;

import android.graphics.*;
import android.view.*;
import java.util.*;

final class Art extends View {
    private final Screen s;
    private final int mode,fg;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    long[] values;
    Art(Screen s,int mode,int fg){super(s);this.s=s;this.mode=mode;this.fg=fg;}
    @Override protected void onMeasure(int width,int height){
        if(mode==4 && MeasureSpec.getMode(height)!=MeasureSpec.EXACTLY){
            setMeasuredDimension(MeasureSpec.getSize(width),0);
        }else super.onMeasure(width,height);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight();
        pen.setColor(fg);pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        if(mode<4){
            c.scale(w/24,h/24);pen.setStrokeWidth(1.9f);
            if(mode==0)for(int i=0;i<4;i++){
                int x=3+i%2*10,y=3+i/2*10;c.drawRoundRect(x,y,x+7,y+7,2,2,pen);
            }
            if(mode==1){
                c.drawRoundRect(3,6,21,21,3,3,pen);c.drawLine(6,2.5f,18,2.5f,pen);
                c.drawLine(7,11,16,11,pen);c.drawLine(7,15.5f,12,15.5f,pen);
            }
            if(mode==2){
                c.drawLine(5,20,5,13,pen);c.drawLine(12,20,12,4,pen);c.drawLine(19,20,19,9,pen);
            }
            if(mode==3){
                c.drawCircle(12,7,4,pen);c.drawArc(4,13,20,27,180,180,false,pen);
            }
        }else if(mode==4){
            pen.setStrokeWidth(s.dp(1));
            for(int i=0;i<11;i++){
                c.save();c.rotate(23+i*3,w*.84f,h*.35f);
                c.drawOval(w*.63f-i*s.dp(4),-h*.2f,w*1.3f,h*1.42f,pen);c.restore();
            }
        }else{
            pen.setStyle(Paint.Style.FILL);pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(s.dp(11));
            long max=1;for(long x:values)max=Math.max(max,x);
            for(int i=0;i<6;i++){
                float x=w*(i+.5f)/6,b=h-s.dp(25),top=b-(b-s.dp(22))*values[i]/max;
                pen.setColor(i==5?s.accent:s.color(s.dark?"#448F80":"#96D8C9"));
                c.drawRoundRect(x-w*.042f,top-s.dp(2),x+w*.042f,b,s.dp(6),s.dp(6),pen);
                pen.setColor(s.muted);c.drawText(Dates.month(Dates.today(),i-5).substring(5)+"月",x,h-s.dp(4),pen);
                if(values[i]>0)c.drawText(String.format(Locale.US,"%.0f",values[i]/100.0),x,top-s.dp(7),pen);
            }
        }
    }
}
