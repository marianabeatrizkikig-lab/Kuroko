package br.com.zeronexus.optimizer;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView memoryValue, storageValue, batteryValue;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 15, 28));
        getWindow().setNavigationBarColor(Color.rgb(10, 15, 28));
        buildUi();
        refreshStats();
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setBackgroundColor(Color.rgb(10, 15, 28));

        TextView brand = text("ZERO", 30, Color.rgb(92, 220, 190), true);
        root.addView(brand);
        TextView subtitle = text("OPTIMIZER  •  CONTROLE DO DISPOSITIVO", 11, Color.LTGRAY, true);
        LinearLayout.LayoutParams sub = new LinearLayout.LayoutParams(-1, -2);
        sub.bottomMargin = dp(22);
        root.addView(subtitle, sub);

        memoryValue = addMetric("MEMÓRIA RAM", "Lendo...");
        storageValue = addMetric("ARMAZENAMENTO", "Lendo...");
        batteryValue = addMetric("BATERIA", "Lendo...");

        TextView actions = text("FERRAMENTAS DO ANDROID", 13, Color.WHITE, true);
        LinearLayout.LayoutParams ah = new LinearLayout.LayoutParams(-1, -2);
        ah.topMargin = dp(14); ah.bottomMargin = dp(10);
        root.addView(actions, ah);

        addButton("ANALISAR / LIMPAR ARMAZENAMENTO", v -> openStorage());
        addButton("GERENCIAR APLICATIVOS", v -> openAppSettings());
        addButton("CONFIGURAÇÕES DE BATERIA", v -> openBatterySettings());
        addButton("ATUALIZAR INDICADORES", v -> refreshStats());

        TextView note = text("O Android protege processos e dados do sistema. O ZERO abre as ferramentas oficiais para liberar espaço e ajustar apps; não encerra serviços essenciais nem apaga seus arquivos pessoais.", 12, Color.rgb(175, 185, 202), false);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(18);
        root.addView(note, np);

        setContentView(root);
    }

    private String addMetric(String label, String initial) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(13), dp(16), dp(13));
        card.setBackgroundColor(Color.rgb(24, 34, 52));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = dp(10);
        root.addView(card, cp);
        card.addView(text(label, 11, Color.rgb(153, 171, 195), true));
        TextView value = text(initial, 21, Color.WHITE, true);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, -2);
        vp.topMargin = dp(5);
        card.addView(value, vp);
        if (label.contains("RAM")) memoryValue = value;
        else if (label.contains("ARMAZENAMENTO")) storageValue = value;
        else batteryValue = value;
        return initial;
    }

    private void addButton(String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(35, 105, 100)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
        p.bottomMargin = dp(8);
        root.addView(b, p);
        b.setOnClickListener(listener);
    }

    private String size(long bytes) {
        if (bytes >= 1024L*1024*1024) return String.format(Locale.getDefault(), "%.1f GB", bytes/(1024.0*1024*1024));
        return String.format(Locale.getDefault(), "%.0f MB", bytes/(1024.0*1024));
    }

    private void refreshStats() {
        ActivityManager am = (ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        memoryValue.setText(size(mi.availMem) + " livres de " + size(mi.totalMem));

        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes();
        long free = fs.getAvailableBytes();
        storageValue.setText(size(total-free) + " usados • " + size(free) + " livres");

        BatteryManager bm = (BatteryManager)getSystemService(BATTERY_SERVICE);
        int level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        batteryValue.setText(level >= 0 ? level + "% de carga" : "Consulte as configurações");
    }

    private void openStorage() {
        try { startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }
    private void openAppSettings() {
        startActivity(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
    }
    private void openBatterySettings() {
        try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)); }
    }
}
