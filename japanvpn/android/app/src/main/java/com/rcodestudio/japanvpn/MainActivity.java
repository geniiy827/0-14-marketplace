package com.rcodestudio.japanvpn;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final int bg = Color.rgb(10, 11, 16);
    private final int panel = Color.rgb(21, 23, 32);
    private final int accent = Color.rgb(255, 65, 83);
    private LinearLayout list;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(12));
        root.setBackgroundColor(bg);

        TextView brand = text("JAPAN VPN", 13, accent, true);
        brand.setLetterSpacing(.18f);
        root.addView(brand);
        TextView title = text("Япония. Быстро. Просто.", 27, Color.WHITE, true);
        LinearLayout.LayoutParams titleLp = params(-1, -2); titleLp.topMargin = dp(10);
        root.addView(title, titleLp);
        TextView subtitle = text("Бесплатные публичные VPN Gate relay-серверы", 13, 0xff9da3b4, false);
        LinearLayout.LayoutParams subLp = params(-1, -2); subLp.topMargin = dp(6);
        root.addView(subtitle, subLp);

        status = text("Загружаю список серверов…", 13, 0xffc4c8d3, false);
        LinearLayout statusCard = card();
        statusCard.addView(status);
        LinearLayout.LayoutParams scp = params(-1, -2); scp.topMargin = dp(20);
        root.addView(statusCard, scp);

        TextView section = text("СЕРВЕРЫ ЯПОНИИ", 12, 0xff858b9b, true);
        LinearLayout.LayoutParams slp = params(-1, -2); slp.topMargin = dp(22); slp.bottomMargin = dp(10);
        root.addView(section, slp);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView note = text("Публичные узлы принадлежат добровольцам. Не используй их для банковских операций или чувствительных аккаунтов.", 11, 0xff858b9b, false);
        LinearLayout.LayoutParams np = params(-1, -2); np.topMargin = dp(12);
        root.addView(note, np);
        TextView connect = text("ПОДКЛЮЧЕНИЕ ПОКА НЕДОСТУПНО", 12, 0xff777d8e, true);
        connect.setGravity(Gravity.CENTER);
        connect.setPadding(0, dp(15), 0, dp(15));
        connect.setBackground(shape(panel, 14));
        LinearLayout.LayoutParams cp = params(-1, -2); cp.topMargin = dp(12);
        root.addView(connect, cp);
        setContentView(root);
        loadServers();
    }

    private void loadServers() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Server> servers = new ArrayList<>();
            String error = null;
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL("https://www.vpngate.net/api/iphone/").openConnection();
                c.setConnectTimeout(10000); c.setReadTimeout(12000);
                c.setRequestProperty("User-Agent", "JapanVPN/0.1");
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                    String line; boolean header = true;
                    while ((line = r.readLine()) != null) {
                        if (line.startsWith("*") || line.trim().isEmpty()) continue;
                        List<String> f = csv(line);
                        if (header) { header = false; continue; }
                        if (f.size() < 15 || !"JP".equalsIgnoreCase(f.get(6))) continue;
                        try {
                            Server s = new Server();
                            s.name = f.get(0); s.ip = f.get(1);
                            s.score = number(f.get(2)); s.ping = number(f.get(3));
                            s.speed = number(f.get(4)); s.sessions = number(f.get(7));
                            s.uptime = number(f.get(8));
                            servers.add(s);
                        } catch (Exception ignored) { }
                    }
                }
            } catch (Exception e) { error = e.getClass().getSimpleName(); }
            finally { if (c != null) c.disconnect(); }
            final String err = error;
            servers.sort(Comparator.comparingLong((Server s) -> s.ping <= 0 ? Long.MAX_VALUE : s.ping)
                    .thenComparing(Comparator.comparingLong((Server s) -> s.speed).reversed()));
            runOnUiThread(() -> {
                list.removeAllViews();
                if (servers.isEmpty()) {
                    status.setText("Не удалось получить live-каталог" + (err == null ? "" : " (" + err + ")") + ". Проверь соединение и обнови приложение позже.");
                    return;
                }
                status.setText("Найдено серверов Японии: " + servers.size() + " · данные обновлены сейчас");
                int shown = Math.min(servers.size(), 40);
                for (int i=0;i<shown;i++) addServer(servers.get(i), i+1);
            });
        });
    }

    private void addServer(Server s, int index) {
        LinearLayout box = card();
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = text((index == 1 ? "★  " : "") + s.name, 15, Color.WHITE, true);
        top.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView tag = text(s.ping > 0 ? s.ping + " ms" : "—", 12, accent, true);
        top.addView(tag);
        box.addView(top);
        TextView ip = text(s.ip, 12, 0xff9da3b4, false);
        LinearLayout.LayoutParams ipLp = params(-1, -2); ipLp.topMargin = dp(7); box.addView(ip, ipLp);
        TextView meta = text("VPN Gate · " + (s.speed > 0 ? String.format(java.util.Locale.US, "%.1f Mbps", s.speed / 1000000.0) : "скорость неизвестна") + " · " + s.sessions + " сессий", 11, 0xff858b9b, false);
        LinearLayout.LayoutParams mLp = params(-1, -2); mLp.topMargin = dp(5); box.addView(meta, mLp);
        LinearLayout.LayoutParams lp = params(-1, -2); lp.bottomMargin = dp(9); list.addView(box, lp);
    }

    private List<String> csv(String line) {
        List<String> out = new ArrayList<>(); StringBuilder b = new StringBuilder(); boolean q = false;
        for (int i=0;i<line.length();i++) { char ch=line.charAt(i);
            if (ch=='"') { if (q && i+1<line.length() && line.charAt(i+1)=='"') { b.append('"'); i++; } else q=!q; }
            else if (ch==',' && !q) { out.add(b.toString()); b.setLength(0); }
            else b.append(ch);
        }
        out.add(b.toString()); return out;
    }
    private long number(String s) { try { return Long.parseLong(s.trim()); } catch(Exception e) { return 0; } }
    private LinearLayout card() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(15),dp(14),dp(15),dp(14)); l.setBackground(shape(panel,15)); return l; }
    private GradientDrawable shape(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private TextView text(String s,int size,int color,boolean bold) { TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private LinearLayout.LayoutParams params(int w,int h) { return new LinearLayout.LayoutParams(w,h); }
    private int dp(int v) { return (int)(v*getResources().getDisplayMetrics().density+.5f); }
    private static final class Server { String name,ip; long score,ping,speed,sessions,uptime; }
}
