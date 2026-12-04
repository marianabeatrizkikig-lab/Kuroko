package br.com.zeronexus.alpharede;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextUtils;
import android.view.View;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final String START_URL = "https://encurtalink.online/Proxy58";
    private static final int MAX_STEPS = 40;
    private static final int BG = Color.rgb(7, 13, 27);
    private static final int PANEL = Color.rgb(16, 27, 47);
    private static final int GREEN = Color.rgb(43, 224, 126);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> visited = new LinkedHashSet<>();
    private EditText urlInput;
    private TextView status, history, stepCount;
    private WebView web;
    private boolean autoMode = true;
    private boolean actionClickedOnPage = false;
    private boolean awaitingNavigation = false;
    private int steps = 0;
    private int actionAttempts = 0;
    private String lastPageUrl = null;
    private int lastDetectedStage = 0;

    private final Runnable autoAdvance = new Runnable() {
        @Override public void run() {
            if (!autoMode || web == null || isFinishing()) return;
            if (steps >= MAX_STEPS) {
                setStatus("Limite de segurança atingido. Toque em Continuar para retomar.");
                autoMode = false;
                return;
            }
            if (awaitingNavigation) {
                setStatus("Botão acionado. Aguardando a página de destino… Se nada acontecer, toque no botão da página.");
                return;
            }
            String script =
                "(function(){" +
                "const norm=s=>(s||'').normalize('NFD').replace(/[\\u0300-\\u036f]/g,'').replace(/\\s+/g,' ').trim().toLowerCase();" +
                "const labels=['continue','continuar','get link','obter link','go to link','ir para o link','next','proximo','proxima','prosseguir','acessar link','clique para continuar','clique aqui para prosseguir','continue to link','unlock link','liberar link','desbloquear link','continuar para o link'];" +
                "function scan(w,depth){" +
                "if(depth>3)return '';let d;try{d=w.document;if(!d||!d.body)return '';}catch(e){return '';}" +
                "const body=norm(d.body.innerText||d.body.textContent||'');" +
                "const host=(w.location.hostname||'').toLowerCase();"+
                "const casinoWords=/(cassino|casino|slots|roleta|apostas esportivas|sportsbook|jogue agora|bonus.{0,20}deposito)/.test(body);"+
                "if(casinoWords&&!/(encurtalink\\.online|alpharede\\.com)/.test(host))return 'casino';"+
                "const humanChallenge=/captcha|recaptcha|hcaptcha|cloudflare|verify you are human|verifique que voce e humano|confirme que voce e humano|nao sou um robo|marque a caixa/.test(body);" +
                "const nodes=d.querySelectorAll('a,button,input[type=button],input[type=submit],[role=button],[onclick]');" +
                "for(const e of nodes){" +
                "let t=norm((e.innerText||e.textContent||'')+' '+(e.value||'')+' '+(e.getAttribute('aria-label')||'')+' '+(e.title||''));" +
                "if(!t){const im=e.querySelector('img');if(im)t=norm(im.alt||im.title||'');}" +
                "const href=norm(e.getAttribute('href')||e.getAttribute('data-href')||'');" +
                "const visible=!!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);" +
                "const disabled=!!e.disabled||e.getAttribute('aria-disabled')==='true';" +
                "const ad=/doubleclick|googlesyndication|popunder|tracking|\\b(ad|ads|advertisement)\\b/.test(href);" +
                "const match=labels.some(x=>t===x||t.includes(x));" +
                "if(visible&&!disabled&&!ad&&match){" +
"const before=location.href;const a=e.closest('a[href]');const raw=(a?a.getAttribute('href'):e.getAttribute('href'))||e.getAttribute('data-href')||'';" +
"try{if(e.form&&(e.type==='submit'||e.getAttribute('type')==='submit'))e.form.requestSubmit(e);else{e.dispatchEvent(new MouseEvent('mouseover',{bubbles:true}));e.dispatchEvent(new MouseEvent('mousedown',{bubbles:true,view:window}));e.dispatchEvent(new MouseEvent('mouseup',{bubbles:true,view:window}));e.click();}}catch(err){try{e.click();}catch(ignore){}}" +
"if(raw&&!/^\\s*(javascript:|#|data:)/i.test(raw)){setTimeout(()=>{try{if(location.href===before){const dest=new URL(raw,location.href);if(/^https?:$/.test(dest.protocol))location.assign(dest.href);}}catch(ignore){}},1400);}" +
"return 'clicked:'+t;}" +
                "}" +
                "const frames=d.querySelectorAll('iframe');for(const fr of frames){try{const r=scan(fr.contentWindow,depth+1);if(r)return r;}catch(e){}}" +
                "try{const y=Math.max(280,Math.floor((w.innerHeight||600)*0.72));w.scrollBy(0,y);const els=d.querySelectorAll('body,main,article,[class*=content],[class*=container],div');for(const el of els){if(el.scrollHeight>el.clientHeight+120&&el.clientHeight>100){const st=getComputedStyle(el);if(/auto|scroll/.test(st.overflowY))el.scrollTop=Math.min(el.scrollTop+y,el.scrollHeight);}}}catch(e){}"+
                "return humanChallenge?'human':'';" +
                "}" +
                "const found=scan(window,0)||'waiting';const m=bodyStage();return (m?'stage:'+m+'|':'')+found;function bodyStage(){try{const s=norm(document.body.innerText||'');const x=s.match(/(?:etapa|step)?\\s*(\\d{1,2})\\s*\\/\\s*(\\d{1,2})/);return x?x[1]:'';}catch(e){return '';}}})()";
            web.evaluateJavascript(script, value -> {
                if (!autoMode) return;
                if (value != null) {
                    Matcher stageMatcher = Pattern.compile("stage:(\\d+)").matcher(value);
                    if (stageMatcher.find()) {
                        try { int detected = Integer.parseInt(stageMatcher.group(1)); if (detected > lastDetectedStage) { lastDetectedStage = detected; steps = Math.max(steps, detected - 1); updateSteps(); } } catch (Exception ignored) {}
                    }
                }
                if (value != null && value.contains("ad_required")) {
                    setStatus("Esta etapa exige uma ação manual no próprio site. Após concluir, o FARM continuará procurando o botão de prosseguir.");
                    handler.postDelayed(this, 2500);
                } else if (value != null && value.contains("casino")) {
                    setStatus("Página de cassino/anúncio detectada. Voltando automaticamente ao encurtador…");
                    if (web.canGoBack()) {
                        web.goBack();
                        handler.postDelayed(this, 2200);
                    } else {
                        autoMode = false;
                        setStatus("Página suspeita detectada, mas não há etapa anterior no histórico.");
                    }
                } else if (value != null && value.contains("human")) {
                    setStatus("EncurtaNet: marque o CAPTCHA do Cloudflare na página. Depois da validação, o FARM retomará a procura pelo botão CONTINUE.");
                    handler.postDelayed(this, 2500);
                } else if (value != null && value.contains("clicked")) {
                    actionClickedOnPage = true;
                    awaitingNavigation = true;
                    setStatus("Botão encontrado e acionado. Confirmando a abertura do próximo link…");
                    actionAttempts++;
                    handler.postDelayed(() -> {
                        if (awaitingNavigation && autoMode) {
                            awaitingNavigation = false;
                            if (actionAttempts < 3) {
                                setStatus("O botão não avançou. Tentando novamente de forma automática…");
                                handler.postDelayed(this, 900);
                            } else {
                                autoMode = false;
                                setStatus("O site não aceitou o acionamento automático. Pode exigir interação humana ou validação.");
                            }
                        }
                    }, 7000);
                } else {
                    setStatus("Procurando o botão de continuação. Se a página exigir uma ação, faça-a abaixo.");
                    handler.postDelayed(this, 3500);
                }
            });
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        web.loadUrl(START_URL);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button actionButton(String label, int color, int textColor) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTextColor(textColor);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackground(rounded(color, 24));
        b.setPadding(8, 4, 8, 4);
        return b;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 12, 16, 8);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(2, 4, 2, 12);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.farm_hero);
        mark.setBackground(rounded(PANEL, 48));
        mark.setPadding(5, 5, 5, 5);
        header.addView(mark, new LinearLayout.LayoutParams(48, 48));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(12, 0, 0, 0);
        names.addView(text("FARM", 23, Color.WHITE, true));
        names.addView(text("LINK ASSISTANT  •  NAVEGAÇÃO", 9, GREEN, true));
        header.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(header);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(16, 14, 16, 14);
        hero.setBackground(rounded(PANEL, 20));
        TextView heroTitle = text("Continue de onde parou", 17, Color.WHITE, true);
        hero.addView(heroTitle);
        TextView heroSub = text("O FARM identifica botões comuns de continuação e acompanha cada etapa.", 12, Color.rgb(174, 190, 211), false);
        heroSub.setPadding(0, 5, 0, 0);
        hero.addView(heroSub);
        LinearLayout statRow = new LinearLayout(this);
        statRow.setGravity(Gravity.CENTER_VERTICAL);
        statRow.setPadding(0, 10, 0, 0);
        stepCount = text("ETAPAS: 0", 11, GREEN, true);
        statRow.addView(stepCount);
        TextView privacy = text("  •  CAPTCHA manual", 10, Color.rgb(174, 190, 211), false);
        statRow.addView(privacy);
        hero.addView(statRow);
        root.addView(hero);

        urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setText(START_URL);
        urlInput.setTextSize(13);
        urlInput.setTextColor(Color.WHITE);
        urlInput.setHintTextColor(Color.rgb(133, 151, 177));
        urlInput.setHint("Cole aqui o link");
        urlInput.setPadding(14, 4, 14, 4);
        urlInput.setBackground(rounded(PANEL, 14));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, 52);
        inputParams.setMargins(0, 12, 0, 8);
        root.addView(urlInput, inputParams);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        Button start = actionButton("Iniciar", GREEN, Color.rgb(4, 20, 14));
        start.setOnClickListener(v -> startLink());
        controls.addView(start, new LinearLayout.LayoutParams(0, 48, 1));
        Button pause = actionButton("Pausar", Color.rgb(38, 53, 76), Color.WHITE);
        pause.setOnClickListener(v -> {
            autoMode = false;
            handler.removeCallbacks(autoAdvance);
            setStatus("Automação pausada.");
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 48, 1);
        p.setMargins(7, 0, 7, 0);
        controls.addView(pause, p);
        Button resume = actionButton("Retomar", Color.rgb(38, 53, 76), Color.WHITE);
        resume.setOnClickListener(v -> {
            autoMode = true;
            actionClickedOnPage = false;
            handler.removeCallbacks(autoAdvance);
            handler.postDelayed(autoAdvance, 500);
            setStatus("Automação retomada.");
        });
        controls.addView(resume, new LinearLayout.LayoutParams(0, 48, 1));
        LinearLayout.LayoutParams controlParams = new LinearLayout.LayoutParams(-1, -2);
        controlParams.setMargins(0, 0, 0, 10);
        root.addView(controls, controlParams);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(12, 9, 12, 9);
        statusCard.setBackground(rounded(Color.rgb(12, 37, 38), 12));
        status = text("Preparando navegador…", 11, Color.rgb(192, 225, 215), false);
        statusCard.addView(status);
        root.addView(statusCard);

        TextView histTitle = text("HISTÓRICO DE NAVEGAÇÃO", 10, Color.rgb(143, 164, 191), true);
        histTitle.setPadding(2, 10, 0, 5);
        root.addView(histTitle);
        history = text("As páginas visitadas aparecerão aqui.", 10, Color.rgb(154, 172, 197), false);
        ScrollView historyScroll = new ScrollView(this);
        historyScroll.setBackground(rounded(PANEL, 10));
        historyScroll.setPadding(9, 7, 9, 7);
        historyScroll.addView(history);
        root.addView(historyScroll, new LinearLayout.LayoutParams(-1, 62));

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        web.getSettings().setSupportMultipleWindows(true);
        web.getSettings().setLoadsImagesAutomatically(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(true);
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(web, true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                final WebView popup = new WebView(MainActivity.this);
                popup.getSettings().setJavaScriptEnabled(true);
                popup.getSettings().setDomStorageEnabled(true);
                popup.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
                popup.getSettings().setSupportMultipleWindows(true);
                CookieManager.getInstance().setAcceptThirdPartyCookies(popup, true);
                popup.setWebViewClient(new WebViewClient() {
                    private boolean forwarded = false;
                    private void forward(String url) {
                        if (forwarded || url == null || url.equals("about:blank")) return;
                        forwarded = true;
                        web.post(() -> web.loadUrl(url));
                        handler.postDelayed(() -> {
                            try { root.removeView(popup); popup.stopLoading(); popup.destroy(); } catch (Exception ignored) {}
                        }, 250);
                    }
                    @Override public boolean shouldOverrideUrlLoading(WebView child, WebResourceRequest request) {
                        forward(request.getUrl().toString());
                        return true;
                    }
                    @Override public boolean shouldOverrideUrlLoading(WebView child, String url) {
                        forward(url);
                        return true;
                    }
                    @Override public void onPageStarted(WebView child, String url, android.graphics.Bitmap favicon) {
                        forward(url);
                    }
                });
                root.addView(popup, new LinearLayout.LayoutParams(1, 1));
                popup.setVisibility(View.INVISIBLE);
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popup);
                resultMsg.sendToTarget();
                return true;
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                if (lastPageUrl != null && !lastPageUrl.equals(url)) {
                    steps++;
                    updateSteps();
                }
                lastPageUrl = url;
                awaitingNavigation = false;
                actionClickedOnPage = false;
                actionAttempts = 0;
                setStatus("Abrindo " + hostOf(url) + "…");
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (visited.add(url)) {
                    if (history.getText().toString().startsWith("As páginas")) history.setText("");
                    history.append("• " + hostOf(url) + "\n");
                }
                setStatus("Página pronta: " + hostOf(url));
                view.evaluateJavascript("(function(){try{window.open=function(u){if(u){window.location.href=u;}return window;};document.addEventListener('click',function(ev){var a=ev.target&&ev.target.closest?ev.target.closest('a[target=_blank]'):null;if(a){a.removeAttribute('target');}},true);}catch(e){}})();", null);
                if (autoMode) {
                    handler.removeCallbacks(autoAdvance);
                    handler.postDelayed(autoAdvance, 1800);
                }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) setStatus("Falha ao carregar. Verifique a conexão e tente novamente.");
            }
        });

        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        setStatus("Pronto para iniciar.");
    }

    private void startLink() {
        String value = urlInput.getText().toString().trim();
        if (TextUtils.isEmpty(value)) {
            Toast.makeText(this, "Cole um link primeiro.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!value.matches("(?i)^https?://.*")) value = "https://" + value;
        try {
            URI uri = URI.create(value);
            if (uri.getHost() == null) throw new IllegalArgumentException();
        } catch (Exception e) {
            Toast.makeText(this, "Endereço inválido.", Toast.LENGTH_SHORT).show();
            return;
        }
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(urlInput.getWindowToken(), 0);
        visited.clear();
        history.setText("");
        steps = 0;
        updateSteps();
        actionClickedOnPage = false;
        awaitingNavigation = false;
        actionAttempts = 0;
        lastPageUrl = null;
        lastDetectedStage = 0;
        autoMode = true;
        handler.removeCallbacks(autoAdvance);
        web.loadUrl(value);
        setStatus("Iniciando navegação automática…");
    }

    private void updateSteps() {
        if (stepCount != null) stepCount.setText("ETAPAS: " + steps);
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
