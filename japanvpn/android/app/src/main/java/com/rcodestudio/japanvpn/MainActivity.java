package com.rcodestudio.japanvpn;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.FileProvider;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final int bg=Color.rgb(10,11,16), panel=Color.rgb(21,23,32), accent=Color.rgb(255,65,83);
    private LinearLayout list; private TextView status;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(24),dp(20),dp(12)); root.setBackgroundColor(bg);
        TextView brand=text("JAPAN VPN",13,accent,true); brand.setLetterSpacing(.18f); root.addView(brand);
        TextView title=text("Япония. Быстро. Просто.",27,Color.WHITE,true); LinearLayout.LayoutParams tl=params(-1,-2); tl.topMargin=dp(10); root.addView(title,tl);
        TextView sub=text("Бесплатные публичные VPN Gate relay-серверы",13,0xff9da3b4,false); LinearLayout.LayoutParams sl=params(-1,-2); sl.topMargin=dp(6); root.addView(sub,sl);
        status=text("Загружаю список серверов…",13,0xffc4c8d3,false); LinearLayout sc=card(); sc.addView(status); LinearLayout.LayoutParams scl=params(-1,-2); scl.topMargin=dp(18); root.addView(sc,scl);
        TextView section=text("СЕРВЕРЫ ЯПОНИИ",12,0xff858b9b,true); LinearLayout.LayoutParams sec=params(-1,-2); sec.topMargin=dp(20); sec.bottomMargin=dp(9); root.addView(section,sec);
        ScrollView scroll=new ScrollView(this); list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); scroll.addView(list); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        TextView note=text("Нажми «Импортировать», чтобы передать профиль в OpenVPN-клиент. Публичные серверы управляются добровольцами: не используй их для банковских операций.",11,0xff858b9b,false); LinearLayout.LayoutParams nl=params(-1,-2); nl.topMargin=dp(10); root.addView(note,nl);
        setContentView(root); loadServers();
    }
    private void loadServers() {
        Executors.newSingleThreadExecutor().execute(()->{
            List<Server> servers=new ArrayList<>(); String error=null; HttpURLConnection c=null;
            try {
                c=(HttpURLConnection)new URL("https://www.vpngate.net/api/iphone/").openConnection(); c.setConnectTimeout(12000); c.setReadTimeout(15000); c.setRequestProperty("User-Agent","JapanVPN/0.2");
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
                    String line; boolean header=true;
                    while((line=r.readLine())!=null){
                        if(line.startsWith("*")||line.trim().isEmpty()) continue;
                        List<String> f=csv(line); if(header){header=false; continue;}
                        if(f.size()<15||!"JP".equalsIgnoreCase(f.get(6))) continue;
                        try { Server s=new Server(); s.name=f.get(0); s.ip=f.get(1); s.ping=num(f.get(3)); s.speed=num(f.get(4)); s.sessions=num(f.get(7)); s.config=f.get(14).trim(); if(!s.config.isEmpty()) servers.add(s); } catch(Exception ignored){}
                    }
                }
            } catch(Exception e){error=e.getClass().getSimpleName();} finally{if(c!=null)c.disconnect();}
            final String err=error; servers.sort(Comparator.comparingLong((Server s)->s.ping<=0?Long.MAX_VALUE:s.ping).thenComparing(Comparator.comparingLong((Server s)->s.speed).reversed()));
            runOnUiThread(()->{list.removeAllViews(); if(servers.isEmpty()){status.setText("Не удалось получить профили Японии"+(err==null?"":" ("+err+")")+"."); return;} status.setText("Доступно профилей Японии: "+servers.size()+" · обновлено сейчас"); for(int i=0;i<Math.min(servers.size(),50);i++) addServer(servers.get(i),i+1);});
        });
    }
    private void addServer(Server s,int index){
        LinearLayout box=card(); LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=text((index==1?"★  ":"")+s.name,15,Color.WHITE,true); top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(text(s.ping>0?s.ping+" ms":"—",12,accent,true)); box.addView(top);
        TextView details=text(s.ip+"\n"+(s.speed>0?String.format(java.util.Locale.US,"%.1f Mbps",s.speed/1000000.0):"скорость неизвестна")+" · "+s.sessions+" сессий",11,0xff9da3b4,false);
        LinearLayout.LayoutParams dl=params(-1,-2); dl.topMargin=dp(7); box.addView(details,dl);
        TextView importBtn=text("ИМПОРТИРОВАТЬ ПРОФИЛЬ OPENVPN",11,Color.WHITE,true); importBtn.setGravity(Gravity.CENTER); importBtn.setPadding(dp(10),dp(12),dp(10),dp(12)); importBtn.setBackground(shape(accent,10)); LinearLayout.LayoutParams bl=params(-1,-2); bl.topMargin=dp(12); box.addView(importBtn,bl); importBtn.setOnClickListener(v->exportProfile(s));
        LinearLayout.LayoutParams lp=params(-1,-2); lp.bottomMargin=dp(9); list.addView(box,lp);
    }
    private void exportProfile(Server s){
        try {
            byte[] decoded=android.util.Base64.decode(s.config,android.util.Base64.DEFAULT);
            String profile=new String(decoded,StandardCharsets.UTF_8);
            if(!profile.contains("client")||!profile.contains("remote")) throw new IllegalArgumentException("Некорректный профиль");
            File dir=new File(getCacheDir(),"profiles"); if(!dir.exists()&&!dir.mkdirs()) throw new IllegalStateException("Не удалось создать папку");
            File file=new File(dir,"Japan-"+s.name.replaceAll("[^A-Za-z0-9._-]","_")+".ovpn");
            try(FileOutputStream out=new FileOutputStream(file)){out.write(profile.getBytes(StandardCharsets.UTF_8));}
            Uri uri=FileProvider.getUriForFile(this,getPackageName()+".provider",file);
            Intent view=new Intent(Intent.ACTION_VIEW); view.setDataAndType(uri,"application/x-openvpn-profile"); view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try{startActivity(Intent.createChooser(view,"Импортировать профиль в VPN-клиент"));}
            catch(Exception noHandler){Intent send=new Intent(Intent.ACTION_SEND); send.setType("application/x-openvpn-profile"); send.putExtra(Intent.EXTRA_STREAM,uri); send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); startActivity(Intent.createChooser(send,"Открыть профиль в VPN-клиенте"));}
        } catch(Exception e){status.setText("Не удалось экспортировать профиль: "+e.getMessage());}
    }
    private List<String> csv(String line){List<String> out=new ArrayList<>();StringBuilder b=new StringBuilder();boolean q=false;for(int i=0;i<line.length();i++){char ch=line.charAt(i);if(ch=='"'){if(q&&i+1<line.length()&&line.charAt(i+1)=='"'){b.append('"');i++;}else q=!q;}else if(ch==','&&!q){out.add(b.toString());b.setLength(0);}else b.append(ch);}out.add(b.toString());return out;}
    private long num(String s){try{return Long.parseLong(s.trim());}catch(Exception e){return 0;}}
    private LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(15),dp(14),dp(15),dp(14));l.setBackground(shape(panel,15));return l;}
    private GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView text(String s,int z,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private LinearLayout.LayoutParams params(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    private int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+.5f);}
    private static final class Server{String name,ip,config;long ping,speed,sessions;}
}