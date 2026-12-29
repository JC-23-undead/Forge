package com.forgefitness.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class ForgeWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_WATER = "com.forgefitness.app.WIDGET_WATER";
    public static final String ACTION_SUPPLEMENT = "com.forgefitness.app.WIDGET_SUPPLEMENT";
    public static final String EXTRA_ML = "ml";
    public static final String EXTRA_SUPPLEMENT_ID = "supplement_id";
    private static String today(){ return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

    public static void updateAll(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        ComponentName n=new ComponentName(c,ForgeWidgetProvider.class);
        int[] ids=m.getAppWidgetIds(n);
        for(int id:ids) update(c,m,id);
    }

    private static Bitmap ring(int percent, String center, int size){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888); Canvas c=new Canvas(b);
        float pad=size*.12f; RectF r=new RectF(pad,pad,size-pad,size-pad);
        Paint p=new Paint(3); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(size*.085f); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF29445F); c.drawArc(r,-90,360,false,p);
        p.setColor(0xFF55DDF8); c.drawArc(r,-90,Math.max(0,Math.min(100,percent))*3.6f,false,p);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFF0FAFF); p.setTextAlign(Paint.Align.CENTER); p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD)); p.setTextSize(size*.23f);
        c.drawText(center,size/2f,size*.55f,p);
        return b;
    }

    private static Bitmap weeklySupplementRing(JSONObject item, int size){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888); Canvas canvas=new Canvas(b);
        float center=size/2f, radius=size*.37f, stroke=size*.075f;
        RectF oval=new RectF(center-radius,center-radius,center+radius,center+radius);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(stroke); p.setStrokeCap(Paint.Cap.ROUND);
        Set<String> completed=new HashSet<>();
        JSONArray dates=item.optJSONArray("takenDates");
        if(dates!=null)for(int i=0;i<dates.length();i++)completed.add(dates.optString(i));
        Calendar monday=Calendar.getInstance();monday.set(Calendar.HOUR_OF_DAY,0);monday.set(Calendar.MINUTE,0);monday.set(Calendar.SECOND,0);monday.set(Calendar.MILLISECOND,0);
        int dow=monday.get(Calendar.DAY_OF_WEEK);int back=(dow+5)%7;monday.add(Calendar.DAY_OF_MONTH,-back);
        SimpleDateFormat fmt=new SimpleDateFormat("yyyy-MM-dd",Locale.US);
        float segment=360f/7f, gap=5f;
        String[] labels={"L","M","X","J","V","S","D"};
        for(int i=0;i<7;i++){
            Calendar day=(Calendar)monday.clone();day.add(Calendar.DAY_OF_MONTH,i);
            boolean done=completed.contains(fmt.format(day.getTime()));
            p.setColor(done?0xFF55DCCB:0xFF344154);
            canvas.drawArc(oval,-90+i*segment+gap/2f,segment-gap,false,p);
            double angle=Math.toRadians(-90+i*segment+segment/2f);
            float tx=center+(float)Math.cos(angle)*size*.475f, ty=center+(float)Math.sin(angle)*size*.475f;
            p.setStyle(Paint.Style.FILL);p.setColor(done?0xFFBFFFF3:0xFF8190A5);p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(size*.065f);
            canvas.drawText(labels[i],tx,ty+size*.022f,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);
        }
        // Minimal supplement jar in the center of the weekly ring.
        p.setStyle(Paint.Style.FILL);p.setColor(0xFFB8A6FF);
        float jarW=size*.30f,jarH=size*.34f,left=center-jarW/2f,top=center-jarH/2f+size*.025f;
        canvas.drawRoundRect(new RectF(center-jarW*.27f,top-size*.10f,center+jarW*.27f,top+size*.015f),size*.025f,size*.025f,p);
        p.setColor(0xFFE9E4FF);canvas.drawRoundRect(new RectF(left,top, left+jarW,top+jarH),size*.045f,size*.045f,p);
        p.setColor(0xFF6957A9);canvas.drawRoundRect(new RectF(left+jarW*.12f,top+jarH*.38f,left+jarW*.88f,top+jarH*.65f),size*.025f,size*.025f,p);
        p.setColor(0xFFFFFFFF);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(size*.075f);
        String supplementLabel=(item.optString("name","")+" "+item.optString("category","")).toLowerCase(Locale.ROOT).contains("creatina")?"CREA":"SUP";
        canvas.drawText(supplementLabel,center,top+jarH*.55f,p);
        return b;
    }

    private static Bitmap glass(int percent){
        int w=140,h=190; Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); Canvas c=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); float left=31,right=109,top=16,bottom=176;
        PathHolder glass=new PathHolder(left,top,right,bottom);
        // Soft shadow gives the glass depth without a heavy neon outline.
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(8); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(0x2236C9F4);
        c.drawPath(glass.path,p);
        c.save(); c.clipPath(glass.path);
        p.setStyle(Paint.Style.FILL); p.setColor(0x141C9FD8); c.drawRect(left,top,right,bottom,p);
        float pct=Math.max(0,Math.min(100,percent))/100f;
        float level=bottom-(bottom-top)*pct;
        if(pct>0){
            p.setColor(0xCC168EC5); c.drawRect(left,level,right,bottom,p);
            android.graphics.Path wave=new android.graphics.Path();
            wave.moveTo(left,level+3); wave.cubicTo(left+18,level-5,right-18,level+10,right,level+1);
            wave.lineTo(right,bottom); wave.lineTo(left,bottom); wave.close();
            p.setColor(0xCC35C8EF); c.drawPath(wave,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(0xAA9AF1FF);
            c.drawPath(wave,p);
        }
        c.restore();
        // Glass silhouette and rim.
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setColor(0xFF9CEBFA); c.drawPath(glass.path,p);
        p.setStrokeWidth(2); p.setColor(0xFFE2FAFF); c.drawArc(new RectF(left-1,top-5,right+1,top+8),0,180,false,p);
        p.setStrokeWidth(3); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(0xFFB9F4FF);
        c.drawLine(left+12,top+22,left+19,bottom-24,p);
        p.setStyle(Paint.Style.FILL); p.setColor(0x887DF0FF);
        c.drawCircle(right-15,Math.max(top+30,Math.min(bottom-25,level+24)),2.5f,p);
        c.drawCircle(right-23,Math.max(top+40,Math.min(bottom-18,level+43)),1.8f,p);
        return b;
    }
    private static class PathHolder {
        android.graphics.Path path=new android.graphics.Path();
        PathHolder(float l,float t,float r,float b){path.moveTo(l,t);path.lineTo(l+8,b-8);path.quadTo(l+10,b,r/2,b);path.quadTo(r-10,b,r-8,b-8);path.lineTo(r,t);}
    }

    private static Set<String> takenSet(String raw){
        Set<String> out=new HashSet<>(); try{JSONArray a=new JSONArray(raw);for(int i=0;i<a.length();i++)out.add(a.optString(i));}catch(Exception ignored){} return out;
    }

    private static void update(Context c,AppWidgetManager m,int id){
        try {
            updateRich(c,m,id);
        } catch (Throwable error) {
            android.util.Log.e("FORGE_WIDGET", "Fallo al construir el widget; se usará la vista segura", error);
            updateFallback(c,m,id);
        }
    }

    private static void updateFallback(Context c, AppWidgetManager m, int id) {
        try {
            android.content.SharedPreferences p=c.getSharedPreferences("forge_widget",0);
            android.content.SharedPreferences steps=c.getSharedPreferences("forge_steps",0);
            String date=today();
            int kcal=date.equals(p.getString("date",""))?p.getInt("calories",0):0;
            int water=date.equals(p.getString("date",""))?p.getInt("water",0):0;
            int count=date.equals(steps.getString("date",""))?steps.getInt("count",p.getInt("steps",0)):0;
            RemoteViews safe=new RemoteViews(c.getPackageName(),R.layout.forge_widget_fallback);
            safe.setTextViewText(R.id.widgetFallbackCalories,"Energía: "+kcal+" / "+Math.max(1,p.getInt("calorieGoal",2000))+" kcal");
            safe.setTextViewText(R.id.widgetFallbackWater,"Agua: "+water+" / "+Math.max(1,p.getInt("waterGoal",2000))+" ml");
            safe.setTextViewText(R.id.widgetFallbackSteps,"Pasos: "+count);
            Intent launch=c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            if(launch!=null){PendingIntent pi=PendingIntent.getActivity(c,102,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);safe.setOnClickPendingIntent(R.id.widgetFallbackTitle,pi);}
            m.updateAppWidget(id,safe);
        } catch (Throwable fallbackError) {
            android.util.Log.e("FORGE_WIDGET", "También falló la vista segura del widget", fallbackError);
        }
    }

    private static void updateRich(Context c,AppWidgetManager m,int id){
        android.content.SharedPreferences p=c.getSharedPreferences("forge_widget",0);
        String date=p.getString("date",""); boolean isToday=date.equals(today());
        int kcal=isToday?p.getInt("calories",0):0, goal=Math.max(1,p.getInt("calorieGoal",2000));
        int water=isToday?p.getInt("water",0):0, waterGoal=Math.max(1,p.getInt("waterGoal",2000));
        android.content.SharedPreferences steps=c.getSharedPreferences("forge_steps",0);
        int stepCount=today().equals(steps.getString("date",""))?steps.getInt("count",p.getInt("steps",0)):0;
        android.os.Bundle options=m.getAppWidgetOptions(id);
        int minWidth=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,280);
        int minHeight=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,285);
        // Compact mode keeps every metric, supplement row and quick action visible at smaller sizes.
        boolean compact=(minWidth<360 || minHeight<330);
        int layout=compact?R.layout.forge_widget_compact:R.layout.forge_widget;
        RemoteViews v=new RemoteViews(c.getPackageName(),layout);
        int calPct=Math.min(100,Math.round(kcal*100f/goal)), waterPct=Math.min(100,Math.round(water*100f/waterGoal));
        v.setImageViewBitmap(R.id.widgetCalorieRing,ring(calPct,calPct+"%",180));
        v.setImageViewBitmap(R.id.widgetWaterGlass,glass(waterPct));
        v.setTextViewText(R.id.widgetCalories,String.format(Locale.getDefault(),"%,d / %,d kcal",kcal,goal));
        v.setTextViewText(R.id.widgetWater,String.format(Locale.getDefault(),"%,d / %,d ml",water,waterGoal));
        v.setTextViewText(R.id.widgetStepsBig,String.format(Locale.getDefault(),"%,d",stepCount));
        v.setTextViewText(R.id.widgetSteps,"Meta 8.000 · "+Math.min(100,Math.round(stepCount*100f/8000))+"%");
        int forgeLevel=Math.max(1,p.getInt("level",1));
        String rankSigil=p.getString("rankSigil","✧");
        v.setTextViewText(R.id.widgetRankBadge,rankSigil+" NIV "+forgeLevel);

        v.setTextViewText(R.id.widgetTrainingProgress, p.getInt("trainingDone",0)+" / "+Math.max(1,p.getInt("trainingGoal",3))+" días");
        LinearLayoutPlaceholder.addSupplements(c,v,p,compact);
        Intent launch=c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if(launch!=null){PendingIntent pi=PendingIntent.getActivity(c,101,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);v.setOnClickPendingIntent(R.id.widgetHeader,pi);}
        for(int ml:new int[]{250,500}){Intent a=new Intent(c,ForgeWidgetProvider.class);a.setAction(ACTION_WATER);a.putExtra(EXTRA_ML,ml);PendingIntent pi=PendingIntent.getBroadcast(c,ml,a,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);v.setOnClickPendingIntent(ml==250?R.id.widgetAdd250:R.id.widgetAdd500,pi);}
        m.updateAppWidget(id,v);
    }

    // Isolated helper keeps RemoteViews construction compact while preserving per-supplement actions.
    private static class LinearLayoutPlaceholder {
        static void addSupplements(Context c,RemoteViews root,android.content.SharedPreferences prefs,boolean compact){
            root.removeAllViews(R.id.widgetSupplementList);
            String raw=prefs.getString("supplements","[]"); JSONArray list;
            try{list=new JSONArray(raw);}catch(Exception e){list=new JSONArray();}
            String date=today(); String takenDate=prefs.getString("takenDate","");
            Set<String> taken=takenDate.equals(date)?takenSet(prefs.getString("takenIds","[]")):new HashSet<>();
            int active=0,shown=0;
            for(int i=0;i<list.length();i++){
                JSONObject item=list.optJSONObject(i); if(item==null||!"Activo".equalsIgnoreCase(item.optString("status","Activo")))continue;
                active++; if(shown>=(compact?1:3))continue; shown++;
                String sid=item.optString("id",""); boolean done=taken.contains(sid);
                boolean creatine=(item.optString("name","")+" "+item.optString("category","")).toLowerCase(Locale.ROOT).contains("creatina");
                int rowLayout=creatine?(compact?R.layout.forge_widget_creatine_square_compact:R.layout.forge_widget_creatine_square):(compact?R.layout.forge_widget_supplement_row_inline:R.layout.forge_widget_supplement_row_compact);
                RemoteViews row=new RemoteViews(c.getPackageName(),rowLayout);
                row.setImageViewBitmap(R.id.widgetSupplementWeekRing,weeklySupplementRing(item,160));
                row.setTextViewText(R.id.widgetSupplementName,item.optString("name","Suplemento"));
                String dose=(item.optString("amount","")+" "+item.optString("unit","")).trim();
                String schedule=item.optString("schedule","");
                row.setTextViewText(R.id.widgetSupplementDose,(dose.isEmpty()?item.optString("frequency","Según registro"):dose)+(schedule.isEmpty()?"":" · "+schedule));
                row.setTextViewText(R.id.widgetSupplementAction,done?"✓ Tomada":"Tomar");
                Intent action=new Intent(c,ForgeWidgetProvider.class); action.setAction(ACTION_SUPPLEMENT); action.putExtra(EXTRA_SUPPLEMENT_ID,sid);
                PendingIntent pi=PendingIntent.getBroadcast(c,2000+i,action,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                row.setOnClickPendingIntent(R.id.widgetSupplementAction,pi);
                root.addView(R.id.widgetSupplementList,row); 
            }
            root.setTextViewText(R.id.widgetSuppCount,active+" ACTIVOS");
            root.setViewVisibility(R.id.widgetNoSupplements,active==0?android.view.View.VISIBLE:android.view.View.GONE);
        }
    }

    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)update(c,m,id);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){update(c,m,id);}
    @Override public void onReceive(Context c,Intent i){
        super.onReceive(c,i);
        if(ACTION_WATER.equals(i.getAction())){
            int ml=i.getIntExtra(EXTRA_ML,250); android.content.SharedPreferences p=c.getSharedPreferences("forge_widget",0); String date=today();
            int water=date.equals(p.getString("date",""))?p.getInt("water",0):0;
            p.edit().putString("date",date).putInt("water",water+ml).apply(); updateAll(c);
        } else if(ACTION_SUPPLEMENT.equals(i.getAction())){
            String sid=i.getStringExtra(EXTRA_SUPPLEMENT_ID); if(sid!=null&&!sid.isEmpty()){
                android.content.SharedPreferences p=c.getSharedPreferences("forge_widget",0); String date=today();
                Set<String> taken=p.getString("takenDate","").equals(date)?takenSet(p.getString("takenIds","[]")):new HashSet<>();
                taken.add(sid); JSONArray a=new JSONArray(); for(String x:taken)a.put(x);
                try {
                    JSONArray supplements=new JSONArray(p.getString("supplements","[]"));
                    for(int n=0;n<supplements.length();n++){
                        JSONObject item=supplements.optJSONObject(n);if(item==null||!sid.equals(item.optString("id")))continue;
                        JSONArray history=item.optJSONArray("takenDates");if(history==null)history=new JSONArray();
                        boolean exists=false;for(int j=0;j<history.length();j++)if(date.equals(history.optString(j)))exists=true;
                        if(!exists)history.put(date);item.put("takenDates",history);break;
                    }
                    p.edit().putString("supplements",supplements.toString()).apply();
                } catch(Exception ignored) {}
                p.edit().putString("takenDate",date).putString("takenIds",a.toString()).apply(); updateAll(c);
            }
        }
    }
}
