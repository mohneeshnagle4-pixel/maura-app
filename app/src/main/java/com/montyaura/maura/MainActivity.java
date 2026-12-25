package com.montyaura.maura;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.speech.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.ArrayList;
import org.json.JSONObject;

public class MainActivity extends Activity implements RecognitionListener {
  static final String HOME = "file:///android_asset/index.html";
  ArrayList<WebView> tabs = new ArrayList<>();
  int cur = 0;
  LinearLayout bar;
  FrameLayout holder;
  Button mic;
  SpeechRecognizer sr;
  boolean on = false, confirm = false;
  Handler h = new Handler(Looper.getMainLooper());
  Runnable again = () -> hear();

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    HorizontalScrollView sc = new HorizontalScrollView(this);
    bar = new LinearLayout(this);
    sc.setBackgroundColor(0xFF0B1024);
    sc.setHorizontalScrollBarEnabled(false);
    sc.addView(bar);
    LinearLayout nav = new LinearLayout(this);
    nav.setOrientation(LinearLayout.HORIZONTAL);
    nav.setGravity(Gravity.CENTER_VERTICAL);
    nav.setBackgroundColor(0xFF0B1024);
    nav.setPadding(px(6), px(4), px(6), px(4));
    String[][] nb = {{"◀", "back"}, {"▶", "fwd"}, {"⟳", "reload"}};
    for (String[] b2 : nb) {
      Button nbtn = new Button(this);
      nbtn.setText(b2[0]);
      nbtn.setTextColor(0xFFFFFFFF);
      nbtn.setTextSize(16);
      nbtn.setAllCaps(false);
      nbtn.setStateListAnimator(null);
      nbtn.setPadding(0, 0, 0, 0);
      nbtn.setBackground(glow(0xFF18233E, 0xFF101426, px(18)));
      nbtn.setOnClickListener(v -> {
        if (b2[1].equals("back")) { if (web().canGoBack()) web().goBack(); }
        else if (b2[1].equals("fwd")) { if (web().canGoForward()) web().goForward(); }
        else web().reload();
      });
      nav.addView(nbtn, new LinearLayout.LayoutParams(px(40), px(40)));
    }
    Button gb = new Button(this);
    gb.setText("⊞");
    gb.setTextColor(0xFFFFFFFF);
    gb.setTextSize(16);
    gb.setAllCaps(false);
    gb.setStateListAnimator(null);
    gb.setPadding(0, 0, 0, 0);
    gb.setBackground(glow(0xFF18233E, 0xFF101426, px(18)));
    gb.setOnClickListener(v -> toggleGrid());
    nav.addView(gb, new LinearLayout.LayoutParams(px(40), px(40)));
    Button mb = new Button(this);
    mb.setText("⤢");
    mb.setTextColor(0xFFFFFFFF);
    mb.setTextSize(16);
    mb.setAllCaps(false);
    mb.setStateListAnimator(null);
    mb.setPadding(0, 0, 0, 0);
    mb.setBackground(glow(0xFF18233E, 0xFF101426, px(18)));
    mb.setOnClickListener(v -> toggleMax());
    nav.addView(mb, new LinearLayout.LayoutParams(px(40), px(40)));
    urlBar = new EditText(this);
    urlBar.setHint("URL ya search likhiye");
    urlBar.setSingleLine(true);
    urlBar.setTextColor(0xFFFFFFFF);
    urlBar.setHintTextColor(0xFF8890B0);
    urlBar.setTextSize(14);
    urlBar.setPadding(px(12), 0, px(12), 0);
    urlBar.setBackground(glow(0xFF18233E, 0xFF101426, px(18)));
    urlBar.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
    urlBar.setOnEditorActionListener((tv, actionId, ev) -> {
      go(urlBar.getText().toString());
      return true;
    });
    nav.addView(urlBar, new LinearLayout.LayoutParams(0, px(40), 1));
    root.addView(nav);
    root.addView(sc);
    FrameLayout area = new FrameLayout(this);
    holder = new FrameLayout(this);
    area.addView(holder);
    mic = new Button(this);
    mic.setText("");
    int s = (int) (68 * getResources().getDisplayMetrics().density);
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(s, s, Gravity.BOTTOM | Gravity.RIGHT);
    p.setMargins(0, 0, s / 4, s / 4);
    area.addView(mic, p);
    mic.setVisibility(View.GONE);
    sky().idleOrb();
    mic.setOnLongClickListener(v -> { askKey(); return true; });
    mic.setTextSize(24);
    mic.setStateListAnimator(null);
    mic.setElevation(20);
    breathe();
    root.setBackgroundColor(0xFF080B19);
    root.addView(area, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(root);
    sr = SpeechRecognizer.createSpeechRecognizer(this);
    sr.setRecognitionListener(this);
    newTab(HOME);
  }

  Talk talk;
  void openTalk() {
    if (talk != null) { talk.dlg.show(); return; }
    if (on) stop();
    if (key().isEmpty()) { askKey(); return; }
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
      return;
    }
    talk = new Talk(this);
  }
  EditText urlBar;
  WebView web() { return tabs.get(cur); }
  void go(String in) {
    String t = in.trim();
    if (t.isEmpty()) return;
    String u;
    if (t.startsWith("http://") || t.startsWith("https://")) u = t;
    else if (t.contains(".") && !t.contains(" ")) u = "https://" + t;
    else { search(t); hideKeyboard(); return; }
    web().loadUrl(u);
    hideKeyboard();
  }
  void hideKeyboard() {
    android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
    if (imm != null && urlBar != null) imm.hideSoftInputFromWindow(urlBar.getWindowToken(), 0);
    if (urlBar != null) urlBar.clearFocus();
  }
  int px2(int v) { return px(v); }
  void newTab(String url) {
    WebView w = new WebView(this);
    w.setOnTouchListener((v, e) -> {
      if (grid && e.getAction() == MotionEvent.ACTION_DOWN) {
        cur = tabs.indexOf(v);
        arrange(true);
        if (urlBar != null) { String cu = String.valueOf(web().getUrl()); urlBar.setText(cu.startsWith("file:") ? "" : cu); }
        drawBar(false);
      }
      return false;
    });
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.getSettings().setMediaPlaybackRequiresUserGesture(false);
    w.setWebViewClient(new WebViewClient() {
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        String x = r.getUrl().toString();
        return !(x.startsWith("http") || x.startsWith("file:"));
      }
      public void onPageFinished(WebView v, String u) {
        if (!u.startsWith("file:")) {
          if (isDesk(v)) v.evaluateJavascript("var m=document.querySelector('meta[name=viewport]');if(m)m.content='width=1280'", null);
          return;
        }
        v.evaluateJavascript("document.getElementById('mic').style.display='none';document.querySelectorAll('body>div').forEach(function(d){if(d.style.position=='fixed')d.style.display='none'});document.body.style.paddingTop='24px';", null);
        if (tabs.size() > 1) v.evaluateJavascript("var p=document.getElementById('sp');if(p)p.remove()", null);
      }
    });
    w.setWebChromeClient(new WebChromeClient() {
      public void onReceivedTitle(WebView v, String t) { v.setTag(t); drawBar(false); }
      public void onProgressChanged(WebView v, int p) { if (v == web() && urlBar != null && !urlBar.hasFocus()) { String cu = String.valueOf(v.getUrl()); urlBar.setText(cu.startsWith("file:") ? "" : cu); } }
    });
    tabs.add(w);
    holder.addView(w, new FrameLayout.LayoutParams(-1, -1));
    w.loadUrl(url);
    show(tabs.size() - 1);
    View nt = bar.getChildAt(cur);
    nt.setTranslationX(300);
    nt.animate().translationX(0).setDuration(400);
  }
  android.animation.ObjectAnimator beat;
  android.graphics.drawable.GradientDrawable glow(int a, int b, float radius) {
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{a, b});
    g.setCornerRadius(radius);
    g.setStroke(4, 0xFFB026FF);
    return g;
  }
  void pulse(boolean go) {
    if (beat != null) beat.cancel();
    mic.setScaleX(1f);
    mic.setScaleY(1f);
    mic.setBackground(go ? glow(0xFFFF2BD6, 0xFF8B42FF, 999f) : glow(0xFF247CFF, 0xFF8B42FF, 999f));
    if (!go) return;
    beat = android.animation.ObjectAnimator.ofPropertyValuesHolder(mic, android.animation.PropertyValuesHolder.ofFloat("scaleX", 1f, 1.18f), android.animation.PropertyValuesHolder.ofFloat("scaleY", 1f, 1.18f));
    beat.setDuration(600);
    beat.setRepeatCount(-1);
    beat.setRepeatMode(2);
    beat.start();
  }
  void breathe() {
    if (beat != null) beat.cancel();
    mic.setScaleX(1f);
    mic.setScaleY(1f);
    mic.setBackground(glow(0xFF247CFF, 0xFF8B42FF, 999f));
    beat = android.animation.ObjectAnimator.ofPropertyValuesHolder(mic, android.animation.PropertyValuesHolder.ofFloat("scaleX", 1f, 1.1f), android.animation.PropertyValuesHolder.ofFloat("scaleY", 1f, 1.1f));
    beat.setDuration(1400);
    beat.setRepeatCount(-1);
    beat.setRepeatMode(2);
    beat.start();
  }
  static final int MAX = 10;
  int px(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  String title(int i) {
    WebView w = tabs.get(i);
    String u = String.valueOf(w.getUrl());
    String t = (String) w.getTag();
    if (u.startsWith("file:") || t == null || t.isEmpty()) t = "Home";
    return t.length() > 14 ? t.substring(0, 13) + "…" : t;
  }
  boolean grid = false;
  void toggleGrid() {
    grid = !grid;
    show(cur);
    msg(grid ? "4 tab grid ON" : "Grid OFF");
  }
  void layoutGrid() {
    if (!grid || holder.getWidth() == 0) return;
    int W = holder.getWidth(), H = holder.getHeight(), gap = px(3);
    int g = (cur / 4) * 4;
    for (int i = 0; i < tabs.size(); i++) {
      WebView w = tabs.get(i);
      int slot = i - g;
      boolean in = slot >= 0 && slot < 4;
      w.setVisibility(in ? View.VISIBLE : View.GONE);
      if (!in) continue;
      int col = slot % 2, row = slot / 2;
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(W / 2 - gap, H / 2 - gap);
      lp.leftMargin = col * (W / 2) + (col == 0 ? 0 : gap);
      lp.topMargin = row * (H / 2) + (row == 0 ? 0 : gap);
      w.setLayoutParams(lp);
    }
  }
  java.util.HashSet<WebView> mini = new java.util.HashSet<>();
  WebView maxi = null;
  void minimize(int k) {
    WebView w = tabs.get(k);
    if (mini.contains(w)) { mini.remove(w); show(k); return; }
    if (tabs.size() - mini.size() <= 1) { msg("Kam se kam ek tab khula rahega"); return; }
    mini.add(w);
    if (w == maxi) maxi = null;
    if (k == cur) for (int i = 0; i < tabs.size(); i++) if (!mini.contains(tabs.get(i))) { cur = i; break; }
    arrange(true);
    drawBar(false);
  }
  void toggleMax() {
    maxi = maxi == web() ? null : web();
    arrange(true);
    msg(maxi != null ? "Maximize" : "Normal");
  }
  void glide(WebView w, float x, float y, float sx, float sy, float a, boolean vis, boolean anim) {
    w.animate().cancel();
    w.setPivotX(0f);
    w.setPivotY(0f);
    if (vis) w.setVisibility(View.VISIBLE);
    if (!anim) {
      w.setTranslationX(x);
      w.setTranslationY(y);
      w.setScaleX(sx);
      w.setScaleY(sy);
      w.setAlpha(a);
      if (!vis) w.setVisibility(View.GONE);
      return;
    }
    w.animate().translationX(x).translationY(y).scaleX(sx).scaleY(sy).alpha(a)
      .setDuration(300)
      .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
      .withEndAction(() -> { if (!vis) w.setVisibility(View.GONE); })
      .start();
  }
  void arrange(boolean anim) {
    int W = holder.getWidth(), H = holder.getHeight();
    if (W == 0 || H == 0) { holder.post(() -> arrange(false)); return; }
    ArrayList<WebView> vis = new ArrayList<>();
    for (WebView w : tabs) if (!mini.contains(w)) vis.add(w);
    int g = (Math.max(0, vis.indexOf(web())) / 4) * 4;
    int gap = px(4), cw = (W - gap) / 2, ch = (H - gap) / 2;
    for (WebView w : tabs) {
      int slot = vis.indexOf(w) - g;
      boolean in = grid && !mini.contains(w) && slot >= 0 && slot < 4;
      boolean vs;
      float x = 0, y = 0, sx = 0.6f, sy = 0.6f, a = 0f;
      if (maxi != null) {
        vs = w == maxi;
        sx = 1f; sy = 1f; a = 1f;
      } else if (grid) {
        vs = in;
        if (in) {
          int col = slot % 2, row = slot / 2;
          x = col * (cw + gap);
          y = row * (ch + gap);
          sx = cw / (float) W;
          sy = ch / (float) H;
          a = w == web() ? 1f : 0.8f;
        }
      } else {
        vs = w == web();
        if (vs) { sx = 1f; sy = 1f; a = 1f; }
      }
      glide(w, x, y, sx, sy, a, vs, anim);
    }
  }
  void show(int n) {
    cur = n;
    if (urlBar != null) { String cu = String.valueOf(web().getUrl()); urlBar.setText(cu.startsWith("file:") ? "" : cu); }
    arrange(true);
    drawBar(true);
  }
  void drawBar(boolean anim) {
    bar.removeAllViews();
    bar.setPadding(px(8), px(6), px(8), px(6));
    bar.setGravity(Gravity.CENTER_VERTICAL);
    for (int i = 0; i < tabs.size(); i++) {
      final int k = i;
      boolean act = i == cur;
      LinearLayout pill = new LinearLayout(this);
      pill.setOrientation(LinearLayout.HORIZONTAL);
      pill.setGravity(Gravity.CENTER_VERTICAL);
      pill.setPadding(px(14), px(8), px(6), px(8));
      pill.setBackground(act ? glow(0xFF7C2BFF, 0xFFB026FF, px(22)) : glow(0xFF18233E, 0xFF101426, px(22)));
      pill.setElevation(act ? px(6) : 0);
      TextView t = new TextView(this);
      t.setText((mini.contains(tabs.get(i)) ? "▁ " : "") + title(i));
      if (mini.contains(tabs.get(i))) t.setAlpha(0.5f);
      t.setTextColor(act ? 0xFFFFFFFF : 0xFFAAB4D6);
      t.setTextSize(14);
      t.setSingleLine(true);
      pill.addView(t);
      TextView x = new TextView(this);
      x.setText("✕");
      x.setTextColor(0xFFFFFFFF);
      x.setTextSize(13);
      x.setPadding(px(10), px(2), px(8), px(2));
      x.setOnClickListener(v -> close(k));
      pill.addView(x);
      pill.setOnClickListener(v -> show(k));
      pill.setOnLongClickListener(v -> { minimize(k); return true; });
      LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-2, -2);
      q.setMargins(px(3), 0, px(3), 0);
      bar.addView(pill, q);
      if (act && anim) {
        pill.setScaleX(0.9f);
        pill.setScaleY(0.9f);
        pill.animate().scaleX(1f).scaleY(1f).setDuration(220);
      }
    }
    Button add = new Button(this);
    add.setText("+");
    add.setTextColor(0xFFFFFFFF);
    add.setTextSize(20);
    add.setAllCaps(false);
    add.setStateListAnimator(null);
    add.setPadding(0, 0, 0, 0);
    add.setBackground(glow(0xFF247CFF, 0xFF8B42FF, 999f));
    add.setOnClickListener(v -> { if (tabs.size() < MAX) newTab(HOME); else msg("Itne hi tab khul sakte hain"); });
    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(px(40), px(40));
    ap.setMargins(px(6), 0, px(6), 0);
    bar.addView(add, ap);
    Button dk = new Button(this);
    dk.setText("🖥");
    dk.setTextSize(16);
    dk.setStateListAnimator(null);
    dk.setPadding(0, 0, 0, 0);
    dk.setBackground(isDesk(web()) ? glow(0xFFFF2BD6, 0xFF8B42FF, 999f) : glow(0xFF18233E, 0xFF101426, 999f));
    dk.setOnClickListener(v -> desktop());
    LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(px(40), px(40));
    dp.setMargins(0, 0, px(6), 0);
    bar.addView(dk, dp);
  }
  String deskUa() {
    return WebSettings.getDefaultUserAgent(this).replaceFirst("\\([^)]*\\)", "(X11; Linux x86_64)").replace("Version/4.0 ", "").replace("Mobile ", "");
  }
  boolean isDesk(WebView w) { return deskUa().equals(w.getSettings().getUserAgentString()); }
  void desktop() {
    WebView w = web();
    boolean go = !isDesk(w);
    WebSettings st = w.getSettings();
    st.setUserAgentString(go ? deskUa() : null);
    st.setUseWideViewPort(go);
    st.setLoadWithOverviewMode(go);
    st.setBuiltInZoomControls(true);
    st.setDisplayZoomControls(false);
    String u = String.valueOf(w.getUrl());
    if (go && u.contains("//m.youtube.com")) w.loadUrl(u.replace("//m.youtube.com", "//www.youtube.com"));
    else w.reload();
    drawBar(false);
    msg(go ? "Desktop mode ON" : "Desktop mode OFF");
  }
  void close(int n) {
    if (tabs.size() == 1) { web().loadUrl(HOME); return; }
    WebView w = tabs.remove(n);
    mini.remove(w);
    if (w == maxi) maxi = null;
    holder.removeView(w);
    w.destroy();
    show(n < cur ? cur - 1 : Math.min(cur, tabs.size() - 1));
  }

  void js(String c) { web().evaluateJavascript(c, null); }
  void msg(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
  boolean has(String s, String... keys) {
    for (String k : keys) if (s.contains(k)) return true;
    return false;
  }
  int num(String s) {
    String[][] n = {{"1","एक","वन","one"},{"2","दो","टू","two"},{"3","तीन","थ्री","three"},{"4","चार","फोर","four"},{"5","पांच","फाइव","five"}};
    for (String x : s.split(" "))
      for (int i = 0; i < n.length; i++)
        for (String y : n[i]) if (x.equals(y)) return i + 1;
    return 0;
  }
  void swipe(float from, float to) {
    WebView w = web();
    float x = w.getWidth() / 2f, a = w.getHeight() * from, b = w.getHeight() * to;
    long t = SystemClock.uptimeMillis();
    for (int i = 0; i <= 10; i++) {
      int act = i == 0 ? MotionEvent.ACTION_DOWN : i == 10 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE;
      MotionEvent e = MotionEvent.obtain(t, t + i * 16, act, x, a + (b - a) * i / 10, 0);
      w.dispatchTouchEvent(e);
      e.recycle();
    }
  }
  void type(String text) {
    js("(function(){var e=document.activeElement;if(!e||!e.matches('input,textarea,[contenteditable=true]'))e=document.querySelector('textarea,[contenteditable=true],input[type=text],input[type=search],input:not([type])');if(!e||e.type=='password')return;e.focus();document.execCommand('insertText',false," + JSONObject.quote(text) + ")})()");
  }
  void click(String name) {
    js("(function(n){var a=document.querySelectorAll('a,button,[role=button],[role=tab],[role=link],input[type=submit]');for(var i=0;i<a.length;i++){var e=a[i],t=(e.innerText||e.getAttribute('aria-label')||e.value||'').toLowerCase();if(e.offsetParent&&t.indexOf(n)>-1){e.click();return}}})(" + JSONObject.quote(name) + ")");
  }
  void search(String q) { web().loadUrl("https://www.google.com/search?q=" + android.net.Uri.encode(q)); }

  Sky sky;
  Sky sky() { if (sky == null) sky = new Sky(this); return sky; }
  boolean fromAi = false;
  String key() { return getSharedPreferences("m", 0).getString("k", ""); }
  void askKey() {
    if (on) stop();
    EditText e = new EditText(this);
    e.setInputType(129);
    new android.app.AlertDialog.Builder(this).setTitle("Gemini API key").setView(e)
      .setPositiveButton("Save", (d, w) -> getSharedPreferences("m", 0).edit().putString("k", e.getText().toString().trim()).apply()).show();
  }
  ScrollView box;
  ProgressBar ring;
  void hideCard() { if (box != null) { ((FrameLayout) holder.getParent()).removeView(box); box = null; } }
  void hideLoad() { if (ring != null) { ((FrameLayout) holder.getParent()).removeView(ring); ring = null; } }
  void loading() {
    hideLoad();
    ring = new ProgressBar(this);
    ring.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xFF8B42FF));
    ((FrameLayout) holder.getParent()).addView(ring, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
  }
  void card(String text) {
    hideCard();
    float d = getResources().getDisplayMetrics().density;
    int pad = (int) (20 * d);
    TextView tv = new TextView(this);
    tv.setText("✦ M-AURA\n\n" + text + "\n\n(tap karke band karein)");
    tv.setTextColor(0xFFFFFFFF);
    tv.setTextSize(18);
    tv.setPadding(pad, pad, pad, pad);
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFF17265B, 0xFF1A0B33});
    g.setCornerRadius(22 * d);
    g.setStroke((int) (2 * d), 0xFF8B42FF);
    box = new ScrollView(this);
    box.setBackground(g);
    box.setElevation(16 * d);
    box.addView(tv);
    tv.setOnClickListener(v -> hideCard());
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
    lp.setMargins(pad, pad, pad, (int) (100 * d));
    ((FrameLayout) holder.getParent()).addView(box, lp);
    box.setAlpha(0f);
    box.animate().alpha(1f).setDuration(500);
  }
  void ai(String said) {
    String k = key();
    loading();
    new Thread(() -> {
      try {
        String q = "Turn this Hindi/Hinglish voice request into ONE browser command. Reply with the command only. Allowed: youtube, shorts, insta, reel, google, home, back, forward, refresh, niche, upar, next, previous, play, pause, zoom in, zoom out, copy, paste, mic band, naya tab, tab N, tab N band, yt WORDS (search inside YouTube), search WORDS (web search), WORDS dabao (click a button), likho TEXT, send, none. N is a digit. If it is a question asking for information, reply instead with ANSWER: followed by a short answer in simple Hindi, under 80 words. For live things like news, weather, prices or scores, use search WORDS. Request: " + said;
        JSONObject part = new JSONObject().put("text", q);
        JSONObject content = new JSONObject().put("parts", new org.json.JSONArray().put(part));
        JSONObject body = new JSONObject().put("contents", new org.json.JSONArray().put(content));
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent").openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("x-goog-api-key", k);
        c.getOutputStream().write(body.toString().getBytes("UTF-8"));
        int code = c.getResponseCode();
        if (code != 200) { h.post(() -> { hideLoad(); msg("Gemini error " + code); }); return; }
        String res = new java.util.Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
        String out = new JSONObject(res).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim();
        h.post(() -> { hideLoad(); if (confirm) return; if (out.startsWith("ANSWER:")) { card(out.substring(7).trim()); return; } fromAi = true; command(out); fromAi = false; });
      } catch (Exception e) { h.post(() -> { hideLoad(); msg("Gemini se jawab nahi aaya"); }); }
    }).start();
  }

  void command(String t) {
    String s = t.toLowerCase().trim().replace("कर दो", "करो").replace("हटा दो", "हटाओ");
    msg(t);
    hideCard();
    if (confirm) {
      confirm = false;
      if (has(s, "हां", "हाँ", "haan", "yes", "यस"))
        js("(function(){var a=document.querySelectorAll('button,[role=button]');for(var i=0;i<a.length;i++){var e=a[i],x=(e.getAttribute('aria-label')||e.innerText||'').trim().toLowerCase();if(x=='send'||x=='भेजें'){e.click();return}}})()");
      else msg("Nahi bheja");
      return;
    }
    if (sky != null && sky.running && has(s, "रुको", "रोको", "ruko", "band", "बंद", "stop", "स्टॉप")) { sky.stop(); return; }
    if ((has(s, "माइक", "mic", "मैक") && has(s, "बंद", "band", "off", "ऑफ")) || s.equals("बंद करो") || s.equals("रुको") || s.equals("stop") || s.equals("स्टॉप")) { stop(); return; }
    if (has(s, "sky band", "sky stop", "sky ruko")) { sky().stop(); return; }
    if (s.startsWith("sky ")) { sky().start(t.substring(4)); return; }
    if (s.startsWith("links") || s.startsWith("लिंक्स")) { sky().listLinks(); return; }
    if (s.startsWith("link ") || s.startsWith("लिंक ")) {
      String d = s.replaceAll("\\D", "");
      if (!d.isEmpty()) { sky().openLink(Integer.parseInt(d)); return; }
    }
    if (localCmd(s, t)) return;
    if (s.equals("none")) { msg("Samajh nahi aaya"); return; }
    if (s.startsWith("yt ")) { web().loadUrl("https://m.youtube.com/results?search_query=" + android.net.Uri.encode(s.substring(3))); return; }
    if (s.length() < 28 && has(s, "desktop", "डेस्कटॉप") && has(s, "mode", "मोड")) { desktop(); return; }
    boolean writing = s.startsWith("लिखो ") || s.startsWith("likho ") || s.startsWith("टाइप करो ") || s.startsWith("type ");
    if (!fromAi && !writing && !key().isEmpty() && s.split("\\s+").length > 3) { sky().start(t); return; }
    for (String k : new String[]{"लिखो ", "likho ", "टाइप करो ", "type "})
      if (s.startsWith(k)) { type(s.substring(k.length())); return; }
    for (String k : new String[]{"सर्च करो ", "सर्च ", "search ", "खोजो "})
      if (s.startsWith(k)) { search(s.substring(k.length())); return; }
    for (String k : new String[]{" सर्च करो", " खोजो", " search"})
      if (s.endsWith(k)) { search(s.substring(0, s.length() - k.length())); return; }
    for (String k : new String[]{" पर क्लिक करो", " दबाओ", " dabao", " click"})
      if (s.endsWith(k)) { click(s.substring(0, s.length() - k.length())); return; }
    boolean home = String.valueOf(web().getUrl()).startsWith("file:");
    if (s.length() < 28) {
      boolean tab = has(s, "टैब", "टेब", "tab", "तब ");
      boolean shut = has(s, "बंद", "band", "close", "हटाओ", "hatao", "क्लोज");
      int n = num(s);
      if (tab && shut) { close(n > 0 && n <= tabs.size() ? n - 1 : cur); return; }
      if (tab && has(s, "नया", "नए", "नई", "new", "naya", "न्यू")) { if (tabs.size() < MAX) newTab(HOME); return; }
      if (tab && n > 0) { if (n <= tabs.size()) show(n - 1); else msg("Tab " + n + " nahi hai"); return; }
      if (has(s, "ग्रिड", "grid")) { toggleGrid(); return; }
      if (has(s, "मिनिमाइज", "minimize", "छोटी विंडो")) { minimize(cur); return; }
      if (has(s, "मैक्सिमाइज", "maximize", "फुल स्क्रीन")) { toggleMax(); return; }
      if (has(s, "वापस", "पीछे", "back", "बैक")) { if (web().canGoBack()) web().goBack(); return; }
      if (has(s, "आगे", "forward")) { if (web().canGoForward()) web().goForward(); return; }
      if (has(s, "रिफ्रेश", "refresh", "रीलोड")) { web().reload(); return; }
      if (has(s, "होम", "home")) { web().loadUrl(HOME); return; }
      if (has(s, "नीचे", "niche", "down")) { swipe(0.7f, 0.3f); return; }
      if (has(s, "ऊपर", "upar")) { swipe(0.3f, 0.7f); return; }
      if (has(s, "अगला", "next", "नेक्स्ट")) { swipe(0.85f, 0.1f); return; }
      if (has(s, "पिछला", "previous")) { swipe(0.15f, 0.9f); return; }
      if (has(s, "शॉर्ट", "short")) { web().loadUrl("https://m.youtube.com/shorts"); return; }
      if (has(s, "रील", "reel")) { web().loadUrl("https://www.instagram.com/reels/"); return; }
      if (has(s, "यूट्यूब", "youtube")) { web().loadUrl("https://m.youtube.com"); return; }
      if (has(s, "इंस्टा", "insta")) { web().loadUrl("https://www.instagram.com"); return; }
      if (has(s, "गूगल", "google")) { web().loadUrl("https://www.google.com"); return; }
      if (has(s, "पॉज", "pause")) { js("var v=document.querySelector('video');if(v)v.pause()"); return; }
      if (has(s, "चलाओ", "play", "प्ले")) { js("var v=document.querySelector('video');if(v){v.muted=false;v.play()}"); return; }
      if (has(s, "बड़ा", "zoom in")) { web().zoomBy(1.25f); return; }
      if (has(s, "छोटा", "zoom out")) { web().zoomBy(0.8f); return; }
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (has(s, "कॉपी", "copy")) {
        web().evaluateJavascript("String(getSelection())||location.href", r -> {
          try { cm.setPrimaryClip(ClipData.newPlainText("m", new org.json.JSONArray("[" + r + "]").getString(0))); msg("Copy ho gaya"); } catch (Exception e) {}
        });
        return;
      }
      if (has(s, "पेस्ट", "paste")) {
        if (cm.hasPrimaryClip()) type(String.valueOf(cm.getPrimaryClip().getItemAt(0).getText()));
        return;
      }
      if (has(s, "भेजो", "send", "सेंड")) { confirm = true; msg("Bhejun? Haan boliye"); return; }
      if (home && has(s, "पढ़ाई", "padhai", "study")) { js("setMode('padhai')"); return; }
      if (home && has(s, "चिल", "chill")) { js("setMode('chill')"); return; }
    }
    if (!fromAi && !key().isEmpty()) sky().start(t); else search(t);
  }

  TextView siriBar;
  void bar2(boolean show) {
    if (!show) {
      if (siriBar != null) { ((FrameLayout) holder.getParent()).removeView(siriBar); siriBar = null; }
      return;
    }
    if (siriBar != null) return;
    siriBar = new TextView(this);
    siriBar.setTextColor(0xFFFFFFFF);
    siriBar.setTextSize(16);
    siriBar.setPadding(px(18), px(14), px(18), px(14));
    siriBar.setBackground(glow(0xFF17265B, 0xFF1A0B33, px(26)));
    siriBar.setElevation(px(14));
    siriBar.setText("Bolein...");
    siriBar.setTranslationY(px(200));
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
    lp.setMargins(px(10), 0, px(10), px(100));
    ((FrameLayout) holder.getParent()).addView(siriBar, lp);
    siriBar.animate().translationY(0).setDuration(250);
  }
  void bar2Text(String t) { if (siriBar != null) siriBar.setText(t); }

  boolean localCmd(String s, String t) {
    if (s.length() > 34) return false;
    if (has(s, "सर्च", "search", "खोजो", "dabao", "दबाओ", "likho", "लिखो")) return false;
    String[][] sites = {
      {"youtube,यूट्यूब", "https://m.youtube.com"},
      {"google,गूगल", "https://www.google.com"},
      {"instagram,इंस्टा", "https://www.instagram.com"},
      {"facebook,फेसबुक", "https://m.facebook.com"},
      {"wikipedia,विकिपीडिया", "https://www.wikipedia.org"},
      {"gmail,जीमेल", "https://mail.google.com"},
      {"maps,मैप्स", "https://maps.google.com"},
      {"amazon,अमेज़न,अमेजन", "https://www.amazon.in"},
      {"flipkart,फ्लिपकार्ट", "https://www.flipkart.com"}
    };
    for (String[] site : sites)
      for (String k : site[0].split(","))
        if (s.contains(k)) { web().loadUrl(site[1]); msg(k + " khul raha hai"); return true; }
    if (has(s, "वापस", "पीछे", "back", "बैक")) { if (web().canGoBack()) web().goBack(); return true; }
    if (has(s, "आगे", "forward")) { if (web().canGoForward()) web().goForward(); return true; }
    if (has(s, "रिफ्रेश", "refresh", "रीलोड", "reload")) { web().reload(); return true; }
    if (has(s, "नया टैब", "naya tab", "new tab", "नई टैब")) { if (tabs.size() < MAX) newTab(HOME); return true; }
    if (has(s, "टैब बंद", "tab band", "close tab")) { close(cur); return true; }
    if (has(s, "समय", "time", "टाइम")) { msg(new java.text.SimpleDateFormat("hh:mm a", java.util.Locale.ENGLISH).format(new java.util.Date())); return true; }
    if (has(s, "तारीख", "date", "डेट")) { msg(new java.text.SimpleDateFormat("dd MMMM yyyy", java.util.Locale.ENGLISH).format(new java.util.Date())); return true; }
    if (has(s, "बैटरी", "battery")) {
      Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
      if (bi != null) {
        int lv = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        msg("Battery " + (lv * 100 / sc) + "%");
      }
      return true;
    }
    return false;
  }

  void toggle() {
    bar2(!on);
    if (on) { stop(); return; }
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
      return;
    }
    on = true;
    setSkyOrb(true);
    mic.setText("⏹");
    pulse(true);
    hear();
  }
  public void onRequestPermissionsResult(int c, String[] p, int[] r) {
    if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) openTalk();
  }
  void setSkyOrb(boolean v) { if (sky != null && sky.orb != null) { sky.orb.listening = v; sky.orb.invalidate(); } }
  void stop() {
    bar2(false);
    on = false;
    setSkyOrb(false);
    confirm = false;
    h.removeCallbacks(again);
    sr.cancel();
    mic.setText("");
    breathe();
    msg("Mic off");
  }
  void hear() {
    if (!on) return;
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);\n    i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);\n    i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);\n    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
    sr.cancel();
    sr.startListening(i);
  }
  void next() { h.removeCallbacks(again); if (on) h.postDelayed(again, 250); }
  public void onResults(Bundle b) {
    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (r != null && !r.isEmpty()) command(r.get(0));
    next();
  }
  public void onError(int e) { if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) stop(); else next(); }
  public void onReadyForSpeech(Bundle b) {}
  public void onBeginningOfSpeech() {}
  public void onRmsChanged(float v) { if (sky != null && sky.orb != null) sky.orb.setLevel(v); }
  public void onBufferReceived(byte[] b) {}
  public void onEndOfSpeech() {}
  public void onPartialResults(Bundle b) {
    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (r != null && !r.isEmpty()) bar2Text(r.get(0));
  }
  public void onEvent(int t, Bundle b) {}
  protected void onActivityResult(int rc, int res, Intent d) {
    super.onActivityResult(rc, res, d);
    msg("Voice result: rc=" + rc + " res=" + res);
    if (rc == 77 && res == RESULT_OK && d != null) {
      ArrayList<String> r = d.getStringArrayListExtra(SpeechRecognizer.RESULTS_RECOGNITION);
      if (r != null && !r.isEmpty()) sky().start(r.get(0));
    }
  }
  protected void onPause() { super.onPause(); if (talk != null) talk.end(); if (on) stop(); if (sky != null && sky.running) sky.finish("App band hua"); }
  protected void onDestroy() { sr.destroy(); super.onDestroy(); }
  public void onBackPressed() { if (web().canGoBack()) web().goBack(); else super.onBackPressed(); }
}
