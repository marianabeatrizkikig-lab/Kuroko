package br.com.zeronexus.optimizer;

import android.app.*;
import android.app.ActivityManager.MemoryInfo;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
  final int BG=0xFF05070B, PANEL=0xFF101722, PANEL2=0xFF151F2D, CYAN=0xFF32E6D1, PURPLE=0xFF9B7BFF, MUTED=0xFF91A0B5, WHITE=0xFFF3F7FC;
  LinearLayout root, content, modes;
  TextView ram, storage, battery, temp, shizukuStatus, modeStatus;
  String activeMode="Equilíbrio";
  final int REQ=71;
  final Shizuku.UserServiceArgs serviceArgs = new Shizuku.UserServiceArgs(new ComponentName("br.com.zeronexus.optimizer", PrivilegedService.class.getName())).tag("void-adb-black").version(1).daemon(false);
  final ServiceConnection serviceConnection = new ServiceConnection(){
    @Override public void onServiceConnected(ComponentName name, android.os.IBinder binder){
      try {
        android.os.Parcel data=android.os.Parcel.obtain(), reply=android.os.Parcel.obtain();
        data.writeInterfaceToken("br.com.zeronexus.optimizer.PRIVILEGED");
        data.writeString(pendingCommand);
        binder.transact(1,data,reply,0);
        reply.readException();
        int code=reply.readInt();
        toast(code==0?pendingSuccessMessage:"O Android recusou o comando. Nenhuma alteração foi confirmada.");
        data.recycle(); reply.recycle();
      } catch(Exception e){toast("Falha Shizuku: "+e.getMessage());}
      finally { Shizuku.unbindUserService(serviceArgs,serviceConnection,true); }
    }
    @Override public void onServiceDisconnected(ComponentName name){ updateShizuku(); }
  };
  String pendingCommand="";
  String pendingSuccessMessage="Ajustes aplicados.";
  final Shizuku.OnRequestPermissionResultListener permissionListener=(requestCode, grantResult)->{
    if(requestCode==REQ){ updateShizuku(); if(grantResult==PackageManager.PERMISSION_GRANTED) toast("Shizuku autorizado."); else toast("Permissão Shizuku negada.");}
  };

  @Override public void onCreate(Bundle b){
    super.onCreate(b);
    getWindow().setStatusBarColor(BG);
    getWindow().setNavigationBarColor(BG);
    try {
      Shizuku.addRequestPermissionResultListener(permissionListener);
      build();
      refresh();
      updateShizuku();
    } catch (Throwable error) {
      showStartupError(error);
    }
  }
  void showStartupError(Throwable error){
    LinearLayout fallback=col(); fallback.setPadding(dp(24),dp(36),dp(24),dp(24)); fallback.setBackgroundColor(BG);
    fallback.addView(txt("VOID ADB BLACK",22,CYAN,true));
    gap(fallback,18);
    fallback.addView(txt("Falha ao iniciar a interface",18,WHITE,true));
    gap(fallback,8);
    fallback.addView(txt(error.getClass().getSimpleName()+": "+String.valueOf(error.getMessage()),12,MUTED,false));
    gap(fallback,18);
    fallback.addView(txt("Envie uma captura desta tela para identificar o erro. O app não vai pedir para limpar o cache como solução.",12,WHITE,false));
    setContentView(fallback);
  }
  int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
  GradientDrawable shape(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
  TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
  LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
  void gap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
  void build(){
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=col();root.setPadding(dp(18),dp(22),dp(18),dp(28));root.setBackgroundColor(BG);scroll.addView(root);setContentView(scroll);
    LinearLayout top=row();TextView logo=txt("V",30,CYAN,true);logo.setGravity(Gravity.CENTER);logo.setBackground(shape(PANEL2,CYAN));top.addView(logo,new LinearLayout.LayoutParams(dp(52),dp(52)));
    LinearLayout brand=col();brand.setPadding(dp(12),0,0,0);brand.addView(txt("VOID ADB",22,WHITE,true));brand.addView(txt("BLACK EDITION  /  DEVICE CONTROL",9,MUTED,true));top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
    TextView live=txt("● LIVE",10,CYAN,true);top.addView(live);root.addView(top);gap(root,20);
    LinearLayout hero=col();hero.setPadding(dp(18),dp(18),dp(18),dp(18));hero.setBackground(shape(0xFF101A27,0xFF1D3545));
    ImageView heroArt=new ImageView(this); heroArt.setImageResource(R.drawable.hero_art); heroArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
    LinearLayout.LayoutParams artParams=new LinearLayout.LayoutParams(-1,dp(142)); artParams.bottomMargin=dp(14); hero.addView(heroArt,artParams);
    hero.addView(txt("SYSTEM OVERVIEW",10,CYAN,true));gap(hero,6);hero.addView(txt("Seu Android. Sob controle.",21,WHITE,true));gap(hero,4);hero.addView(txt("Painel local de desempenho e ajustes seguros.",12,MUTED,false));gap(hero,15);
    LinearLayout stats=row(); stats.addView(metric("RAM DISPONÍVEL","Lendo...",true),new LinearLayout.LayoutParams(0,-2,1));View sep=new View(this);stats.addView(sep,new LinearLayout.LayoutParams(dp(8),1));stats.addView(metric("ARMAZENAMENTO","Lendo...",false),new LinearLayout.LayoutParams(0,-2,1));hero.addView(stats);root.addView(hero);gap(root,14);
    LinearLayout small=row();small.addView(metric("BATERIA","--",false),new LinearLayout.LayoutParams(0,-2,1));View sp=new View(this);small.addView(sp,new LinearLayout.LayoutParams(dp(8),1));small.addView(metric("TEMP. BATERIA","--",false),new LinearLayout.LayoutParams(0,-2,1));root.addView(small);gap(root,22);
    root.addView(txt("MODOS DE OPERAÇÃO",12,WHITE,true));gap(root,10);
    modes=col();String[] names={"Equilíbrio","Performance","Economia","Jogos","Controle térmico"};String[] desc={"Uso diário estável","Animações mais rápidas","Interface econômica","Resposta visual ágil","Evita carga extra desnecessária"};
    for(int i=0;i<names.length;i++){final String n=names[i];LinearLayout item=row();item.setPadding(dp(14),dp(12),dp(14),dp(12));item.setBackground(shape(PANEL,0xFF202B39));LinearLayout words=col();words.addView(txt(n,14,WHITE,true));words.addView(txt(desc[i],10,MUTED,false));item.addView(words,new LinearLayout.LayoutParams(0,-2,1));TextView select=txt("APLICAR  ›",10,CYAN,true);item.addView(select);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);modes.addView(item,p);item.setOnClickListener(v->applyMode(n));}
    root.addView(modes);gap(root,14);
    root.addView(txt("FERRAMENTAS",12,WHITE,true));gap(root,10);
    action("MANUTENÇÃO INTELIGENTE","Solicitar otimização de apps pelo serviço do Android",this::runMaintenance);
    action("OTIMIZAÇÃO VISUAL","Ajustar escalas de animação via Shizuku",()->applyMode(activeMode));
    action("ARMAZENAMENTO","Abrir análise e limpeza do Android",()->open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
    action("APLICATIVOS","Gerenciar apps e atividade em segundo plano",()->open(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
    action("BATERIA","Abrir configurações de energia",()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS));
    action("ATUALIZAR PAINEL","Ler RAM, armazenamento e bateria novamente",this::refresh);
    gap(root,10);shizukuStatus=txt("SHIZUKU: verificando...",11,MUTED,true);root.addView(shizukuStatus);gap(root,6);modeStatus=txt("PERFIL ATIVO: EQUILÍBRIO",10,CYAN,true);root.addView(modeStatus);gap(root,14);
    root.addView(txt("Aviso: o Android gerencia RAM automaticamente. O app não encerra processos essenciais, não apaga dados pessoais e não altera frequências de CPU/GPU. A temperatura é monitorada pela leitura da bateria quando disponível.",10,MUTED,false));
  }
  View metric(String label,String value,boolean large){LinearLayout c=col();c.setPadding(dp(12),dp(12),dp(12),dp(12));c.setBackground(shape(PANEL2,0));c.addView(txt(label,9,MUTED,true));TextView v=txt(value,large?17:18,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);c.addView(v,p);if(label.startsWith("RAM"))ram=v;else if(label.startsWith("ARMAZ"))storage=v;else if(label.startsWith("BATER"))battery=v;else if(label.startsWith("TEMP"))temp=v;return c;}
  void action(String title,String subtitle,Runnable r){LinearLayout a=row();a.setPadding(dp(14),dp(13),dp(14),dp(13));a.setBackground(shape(PANEL,0xFF202B39));LinearLayout words=col();words.addView(txt(title,12,WHITE,true));words.addView(txt(subtitle,10,MUTED,false));a.addView(words,new LinearLayout.LayoutParams(0,-2,1));a.addView(txt("›",23,CYAN,true));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);root.addView(a,p);a.setOnClickListener(v->r.run());}
  String size(long b){return b>=1073741824L?String.format(Locale.getDefault(),"%.1f GB",b/1073741824d):String.format(Locale.getDefault(),"%.0f MB",b/1048576d);}
  void refresh(){
    try {
      if(ram==null||storage==null||battery==null||temp==null) return;
      ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
      if(am!=null){MemoryInfo mi=new MemoryInfo();am.getMemoryInfo(mi);ram.setText(size(mi.availMem)+" livres / "+size(mi.totalMem));}
      StatFs fs=new StatFs(Environment.getDataDirectory().getPath());
      storage.setText(size(fs.getTotalBytes()-fs.getAvailableBytes())+" usados");
      BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
      int level=bm==null?-1:bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
      battery.setText(level>=0?level+"%":"N/D");
      Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
      int t=i==null?-1:i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);
      temp.setText(t>0?String.format(Locale.getDefault(),"%.1f °C",t/10f):"N/D");
    } catch(Throwable e){ if(ram!=null)ram.setText("N/D"); if(storage!=null)storage.setText("N/D"); if(battery!=null)battery.setText("N/D"); if(temp!=null)temp.setText("N/D"); }
  }
  void updateShizuku(){
    try { boolean alive=Shizuku.pingBinder(); if(shizukuStatus!=null)shizukuStatus.setText("SHIZUKU: "+(alive?(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED?"CONECTADO / AUTORIZADO":"CONECTADO / AUTORIZAÇÃO PENDENTE"):"NÃO CONECTADO")); }
    catch(Throwable e){if(shizukuStatus!=null)shizukuStatus.setText("SHIZUKU: INDISPONÍVEL");}
  }
  void runMaintenance(){
    if(!Shizuku.pingBinder()){toast("Inicie o Shizuku e tente novamente.");updateShizuku();return;}
    if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){Shizuku.requestPermission(REQ);toast("Autorize o VOID ADB BLACK no Shizuku.");return;}
    pendingCommand="cmd package bg-dexopt-job";
    pendingSuccessMessage="Solicitação de manutenção enviada ao Android.";
    try{Shizuku.bindUserService(serviceArgs,serviceConnection);}
    catch(Exception e){toast("Não foi possível iniciar o serviço Shizuku: "+e.getMessage());}
  }
  void applyMode(String mode){activeMode=mode;modeStatus.setText("PERFIL ATIVO: "+mode.toUpperCase(Locale.ROOT));if(!Shizuku.pingBinder()){toast("Inicie o Shizuku e tente novamente.");updateShizuku();return;}if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){Shizuku.requestPermission(REQ);toast("Autorize o ZERO no Shizuku.");return;}
    String scale=mode.equals("Performance")||mode.equals("Jogos")?"0.5":mode.equals("Economia")?"0.5":"1.0";
    if(mode.equals("Controle térmico")){toast("Perfil térmico: monitoramento ativo; nenhum clock será forçado.");return;}
    String cmd="settings put global window_animation_scale "+scale+"; settings put global transition_animation_scale "+scale+"; settings put global animator_duration_scale "+scale;
    pendingCommand=cmd; pendingSuccessMessage="Perfil "+mode+" aplicado."; try{Shizuku.bindUserService(serviceArgs,serviceConnection);}catch(Exception e){toast("Não foi possível iniciar serviço Shizuku: "+e.getMessage());}updateShizuku();}
  void open(String action){try{startActivity(new Intent(action));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}}
  void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
  @Override protected void onResume(){super.onResume();refresh();updateShizuku();}
  @Override protected void onDestroy(){Shizuku.removeRequestPermissionResultListener(permissionListener);super.onDestroy();}
}