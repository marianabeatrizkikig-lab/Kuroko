package br.com.zeronexus.alpharede;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextUtils;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String START_URL = "https://alpharede.com/5ICURQBKD65";
    private static final int MAX_STEPS = 120;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> visited = new LinkedHashSet<>();
    private EditText urlInput;
    private TextView status;
    private TextView history;
    private WebView web;
    private boolean autoMode = true;
    private int steps = 0;

    private final Runnable autoAdvance = new Runnable() {
        @Override public void run() {
            if (!autoMode || web == null || isFinishing()) return;
            if (steps >= MAX_STEPS) {
                setStatus("Limite de " + MAX_STEPS + " etapas atingido. Toque em Continuar para retomar.");
                autoMode = false;
                return;
            }
            web.evaluateJavascript(
                "(function() {" +
                " const norm=s=>(s||'').replace(/\\s+/g,' ').trim().toLowerCase();" +
                " const labels=['continue','continuar','get link','obter link','go to link','ir para o link','next','próximo','proximo','skip ad','pular anúncio','pular anuncio'];" +
                " const els=[...document.querySelectorAll('a,button,input[type=button],input[type=submit],[role=button]')];" +
                " for(const e of els) {" +
                "   const t=norm(e.innerText||e.value||e.getAttribute('aria-label'));" +
                "   const visible=!!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);" +
                "   if(visible && !e.disabled && labels.some(x=>t===x || t.includes(x))) {" +
                "     e.click(); return 'clicked:'+t;" +
                "   }" +
                " }" +
                " return 'waiting';" +
                "})()",
                value -> {
                    if (!autoMode) return;
                    if (value != null && value.contains("clicked")) {
                        steps++;
                        setStatus("Etapa automática " + steps + " — aguardando próxima página…");
                        handler.postDelayed(this, 3500);
                    } else {
                        setStatus("Aguardando a página. Se houver CAPTCHA ou confirmação, conclua na tela.");
                        handler.postDelayed(this, 5000);
                    }
                }
            );
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        web.loadUrl(START_URL);
    }

    private void buildUi() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(18, 18, 18, 10);
        outer.setBackgroundColor(Color.WHITE);
        TextView title = new TextView(this);
        title.setText("AlphaRede Auto Resolver");
        title.setTextSize(22);
        title.setTextColor(Color.rgb(20, 35, 55));
        title.setPadding(0, 0, 0, 12);
        outer.addView(title);

        urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setText(START_URL);
        urlInput.setTextSize(13);
        urlInput.setHint("Cole um link encurtado");
        outer.addView(urlInput, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout controls = new LinearLayout(this);
        Button start = new Button(this);
        start.setText("Iniciar");
        start.setOnClickListener(v -> startLink());
        controls.addView(start, new LinearLayout.LayoutParams(0, -2, 1));
        Button pause = new Button(this);
        pause.setText("Pausar");
        pause.setOnClickListener(v -> {
            autoMode = false;
            handler.removeCallbacks(autoAdvance);
            setStatus("Automação pausada.");
        });
        controls.addView(pause, new LinearLayout.LayoutParams(0, -2, 1));
        Button resume = new Button(this);
        resume.setText("Continuar");
        resume.setOnClickListener(v -> {
            autoMode = true;
            handler.removeCallbacks(autoAdvance);
            handler.postDelayed(autoAdvance, 500);
            setStatus("Automação ativada.");
        });
        controls.addView(resume, new LinearLayout.LayoutParams(0, -2, 1));
        outer.addView(controls);

        status = new TextView(this);
        status.setTextColor(Color.DKGRAY);
        status.setTextSize(13);
        status.setPadding(0, 5, 0, 8);
        outer.addView(status);
        TextView histTitle = new TextView(this);
        histTitle.setText("Histórico de páginas");
        histTitle.setTextColor(Color.BLACK);
        histTitle.setTextSize(14);
        outer.addView(histTitle);
        history = new TextView(this);
        history.setTextColor(Color.DKGRAY);
        history.setTextSize(11);
        ScrollView historyScroll = new ScrollView(this);
        historyScroll.addView(history);
        outer.addView(historyScroll, new LinearLayout.LayoutParams(-1, 90));

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setLoadsImagesAutomatically(true);
        web.getSettings().setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (visited.add(url)) history.append(url + "\n\n");
                setStatus("Página carregada: " + hostOf(url));
                if (autoMode) {
                    handler.removeCallbacks(autoAdvance);
                    handler.postDelayed(autoAdvance, 2200);
                }
            }
        });
        outer.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(outer);
        setStatus("Pronto para iniciar.");
    }

    private void startLink() {
        String value = urlInput.getText().toString().trim();
        if (TextUtils.isEmpty(value)) {
            Toast.makeText(this, "Cole um link primeiro.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!value.startsWith("https://") && !value.startsWith("http://")) value = "https://" + value;
        visited.clear();
        history.setText("");
        steps = 0;
        autoMode = true;
        handler.removeCallbacks(autoAdvance);
        web.loadUrl(value);
    }

    private String hostOf(String value) {
        try { return URI.create(value).getHost(); }
        catch (Exception e) { return value; }
    }
    private void setStatus(String value) {
        if (status != null) status.setText(value);
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (web != null) {
            web.stopLoading();
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
