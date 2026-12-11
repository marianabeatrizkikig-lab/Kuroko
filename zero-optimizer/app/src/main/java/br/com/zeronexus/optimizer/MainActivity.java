package br.com.zeronexus.optimizer;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.Locale;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
  static final int BG=0xFF05030B, CARD=0xFF111020, PURPLE=0xFF9B70FF, CYAN=0xFF28DDF4, WHITE=0xFFF5F2FF, MUTED=0xFFAAA4BC;
  LinearLayout page; TextView ram,storage,battery,temp,shizuku,profile;
  String active="Equilíbrio"; String pending="balanced"; final int REQ=71;\n  final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(new ComponentName("br.com.zeronexus.optimizer",PrivilegedService.class.getName())).tag("zero_optimizer").version(1).daemon(false);\n  final ServiceConnection connection=new ServiceConnection(){public void onServiceConnected(ComponentName n,IBinder b){Parcel d=Parcel.obtain(),r=Parcel.obtain();try{d.writeInterfaceToken("br.com.zeronexus.optimizer.PRIVILEGED");d.writeString(pending);if(!b.transact(1,d,r,0))throw new IllegalStateException("Serviço Shizuku não respondeu");r.readException();int code=r.readInt();String out=r.readString();toast(code==0?"Ajuste aplicado.": "Falha no comando ("+code+"): "+out);}catch(Throwable e){toast("Erro no serviço: "+e.getMessage());}finally{d.recycle();r.recycle();try{Shizuku.unbindUserService(args,connection,true);}catch(Throwable ignored){}}}public void onServiceDisconnected(ComponentName n){updateShizuku();}};
  final Shizuku.OnRequestPermissionResultListener permissionListener=(code,result)->{ updateShizuku(); toast(result==PackageManager.PERMISSION_GRANTED?"Shizuku autorizado.":"Permissão Shizuku negada."); };
  @Override public void onCreate(Bundle state){
    super.onCreate(state); getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
    try { drawUI(); refresh(); } catch(Throwable e){ fallback(e); }
  }
  int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
  GradientDrawable bg(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
  TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
  LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  void gap(LinearLayout l,int h){l.addView(new android.view.View(this),new LinearLayout.LayoutParams(1,dp(h)));}
  void drawUI(){
    ScrollView scroll=new ScrollView(this); page=col();page.setPadding(dp(18),dp(22),dp(18),dp(28));page.setBackgroundColor(BG);scroll.addView(page);setContentView(scroll);
    LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
    ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.void_launcher);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);head.addView(logo,new LinearLayout.LayoutParams(dp(58),dp(58)));
    LinearLayout names=col();names.setPadding(dp(12),0,0,0);names.addView(text("ZERO OPTIMIZER",21,WHITE,true));names.addView(text("DEVICE CARE  /  ANDROID CONTROL",9,CYAN,true));head.addView(names);page.addView(head);gap(page,20);
    LinearLayout hero=col();hero.setPadding(dp(18),dp(18),dp(18),dp(18));hero.setBackground(bg(CARD,0xFF38265A));
    hero.addView(text("PAINEL DO DISPOSITIVO",10,CYAN,true));gap(hero,7);hero.addView(text("Desempenho sob controle.",22,WHITE,true));gap(hero,5);hero.addView(text("Diagnóstico e ajustes seguros para o seu Android.",12,MUTED,false));gap(hero,16);
    LinearLayout row=new LinearLayout(this);row.addView(metric("RAM DISPONÍVEL","--",0),new LinearLayout.LayoutParams(0,-2,1));row.addView(metric("ARMAZENAMENTO","--",1),new LinearLayout.LayoutParams(0,-2,1));hero.addView(row);page.addView(hero);gap(page,10);
    LinearLayout stats=new LinearLayout(this);stats.addView(metric("BATERIA","--",2),new LinearLayout.LayoutParams(0,-2,1));stats.addView(metric("TEMP. BATERIA","--",3),new LinearLayout.LayoutParams(0,-2,1));page.addView(stats);gap(page,22);
    page.addView(text("PERFIS DE USO",12,WHITE,true));gap(page,9);
    mode("Performance","Animações reduzidas; sem overclock ou alteração de clocks.");
    mode("Equilíbrio","Configuração visual padrão para uso diário.");
    mode("Economia de bateria","Solicita o modo de economia do Android.");
    gap(page,14);page.addView(text("FERRAMENTAS",12,WHITE,true));gap(page,9);
    action("Diagnóstico de memória","Ver memória livre e pressão de RAM",()->refresh());
    action("Manutenção de aplicativos","Solicitar otimização de compilação do Android",()->runShizuku("maintenance"));
    action("Armazenamento","Abrir painel nativo de armazenamento",()->open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
    action("Gerenciar aplicativos","Ver uso e atividade dos aplicativos",()->open(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
    action("Configurações de bateria","Abrir controles de energia do Android",()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS));
    gap(page,12);shizuku=text("SHIZUKU: verificando…",11,MUTED,true);page.addView(shizuku);gap(page,6);profile=text("PERFIL SELECIONADO: EQUILÍBRIO",10,CYAN,true);page.addView(profile);gap(page,14);
    page.addView(text("ZERO OPTIMIZER não encerra processos essenciais nem promete liberar toda a RAM. O Android gerencia memória automaticamente. Os ajustes dependem da versão do sistema, fabricante e autorização Shizuku.",10,MUTED,false));
    try{Shizuku.addRequestPermissionResultListener(permissionListener);}catch(Throwable ignored){} updateShizuku();
  }
  LinearLayout metric(String label,String value,int which){LinearLayout c=col();c.setPadding(dp(12),dp(12),dp(12),dp(12));c.setBackground(bg(CARD,0));c.addView(text(label,9,MUTED,true));TextView v=text(value,16,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(7);c.addView(v,p);if(which==0)ram=v;if(which==1)storage=v;if(which==2)battery=v;if(which==3)temp=v;return c;}
  void mode(String name,String desc){LinearLayout c=col();c.setPadding(dp(14),dp(13),dp(14),dp(13));c.setBackground(bg(CARD,0xFF28203D));c.addView(text(name,14,WHITE,true));c.addView(text(desc,10,MUTED,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);page.addView(c,p);c.setOnClickListener(v->{active=name;profile.setText("PERFIL SELECIONADO: "+name.toUpperCase(Locale.ROOT));runShizuku(name.equals("Performance")?"performance":name.startsWith("Economia")?"battery":"balanced");});}
  void action(String title,String desc,Runnable run){LinearLayout c=col();c.setPadding(dp(14),dp(13),dp(14),dp(13));c.setBackground(bg(CARD,0xFF28203D));c.addView(text(title,12,WHITE,true));c.addView(text(desc,10,MUTED,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);page.addView(c,p);c.setOnClickListener(v->run.run());}
  String size(long b){return b>=1073741824L?String.format(Locale.getDefault(),"%.1f GB",b/1073741824d):String.format(Locale.getDefault(),"%.0f MB",b/1048576d);}
  void refresh(){try{if(ram==null)return;ActivityManager a=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();a.getMemoryInfo(m);ram.setText(size(m.availMem)+" livres");StatFs fs=new StatFs(Environment.getDataDirectory().getPath());storage.setText(size(fs.getAvailableBytes())+" livres");Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=i==null?-1:i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);int scale=i==null?100:i.getIntExtra(BatteryManager.EXTRA_SCALE,100);battery.setText(level>=0?(level*100/Math.max(1,scale))+"%":"N/D");int t=i==null?-1:i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);temp.setText(t>0?String.format(Locale.getDefault(),"%.1f °C",t/10f):"N/D");}catch(Throwable e){if(ram!=null){ram.setText("N/D");storage.setText("N/D");battery.setText("N/D");temp.setText("N/D");}}}
  void updateShizuku(){try{boolean ok=Shizuku.pingBinder();shizuku.setText("SHIZUKU: "+(ok?(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED?"CONECTADO / AUTORIZADO":"CONECTADO / AUTORIZAÇÃO PENDENTE"):"NÃO CONECTADO"));}catch(Throwable e){if(shizuku!=null)shizuku.setText("SHIZUKU: INDISPONÍVEL");}}
  void runShizuku(String cmd){try{if(!Shizuku.pingBinder()){toast("Inicie o Shizuku primeiro.");return;}if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){Shizuku.requestPermission(REQ);toast("Autorize o ZERO OPTIMIZER no Shizuku.");return;}pending=cmd;Shizuku.bindUserService(args,connection);}catch(Throwable e){toast("Shizuku indisponível: "+e.getMessage());}}
  void open(String action){try{startActivity(new Intent(action));}catch(Throwable e){startActivity(new Intent(Settings.ACTION_SETTINGS));}}
  void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
  void fallback(Throwable e){LinearLayout l=col();l.setPadding(dp(24),dp(32),dp(24),dp(24));l.setBackgroundColor(BG);l.addView(text("ZERO OPTIMIZER",22,CYAN,true));gap(l,16);l.addView(text("Falha ao montar a interface",16,WHITE,true));gap(l,8);l.addView(text(e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()),12,MUTED,false));setContentView(l);}
  @Override protected void onResume(){super.onResume();refresh();updateShizuku();}
  @Override protected void onDestroy(){try{Shizuku.removeRequestPermissionResultListener(permissionListener);}catch(Throwable ignored){}super.onDestroy();}
}