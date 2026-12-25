package com.montyaura.maura;

import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.content.Context;
import android.graphics.*;
import org.json.*;

class Sky {
  static final int MAX_STEPS = 30;
  static final String MODEL = "gemini-3.5-flash-lite";
  static final String SENS = "send|bhej|delete|hatao|publish|pay|buy|checkout|submit|confirm|sign ?in|log ?in|password|bank|purchase|order";
  static final String SNAP = "(function(){var out=[],n=0;var els=document.querySelectorAll('a,button,input,textarea,select,[role=button],[role=link],[role=tab],[contenteditable=true]');for(var i=0;i<els.length&&n<60;i++){var e=els[i];var r=e.getBoundingClientRect();if(r.width<4||r.height<4||e.offsetParent===null)continue;e.setAttribute('data-sky',String(n));var t=(e.innerText||e.value||e.placeholder||e.getAttribute('aria-label')||'').trim().replace(/\\s+/g,' ').slice(0,80);out.push({id:n,tag:e.tagName.toLowerCase(),text:t});n++;}return JSON.stringify({title:document.title,url:location.href,els:out});})()";

  final MainActivity m;
  final Handler h = new Handler(Looper.getMainLooper());
  WebView w;
  String goal = "";
  int steps = 0;
  boolean running = false;
  Button stopBtn;

  Sky(MainActivity a) { m = a; }

  SkyOrb orb;
  void showOrb() {
    if (orb != null) orb.setAlpha(1f);
    if (orb == null) {
      orb = new SkyOrb(m);
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(m.px(84), m.px(84), Gravity.BOTTOM | Gravity.LEFT);
      lp.setMargins(m.px(10), 0, 0, m.px(16));
      ((FrameLayout) m.holder.getParent()).addView(orb, lp);
    }
  }
  void hideOrb() {
    if (orb != null) orb.setAlpha(0.6f);
  }

  static class SkyOrb extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final long t0 = SystemClock.uptimeMillis();
    volatile boolean listening = false, busy = false;
    volatile float level = 0f, shown = 0f;
    static final int[] SIRI = {0xFF00E5FF, 0xFF7C4DFF, 0xFFFF2BD6, 0xFF00E5FF};
    SkyOrb(Context c) { super(c); }
    void setLevel(float rms) { level = Math.max(0f, Math.min(1f, (rms + 2f) / 12f)); }
    @Override protected void onDraw(Canvas c) {
      float t = (SystemClock.uptimeMillis() - t0) / 1000f;
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      float base = Math.min(getWidth(), getHeight()) * 0.2f;
      float target = listening ? level : busy ? 0.4f + 0.2f * (float) Math.sin(t * 4f) : 0.06f + 0.04f * (float) Math.sin(t * 1.5f);
      shown += (target - shown) * 0.25f;
      float spin = busy ? 220f : 50f;
      p.setStyle(Paint.Style.FILL);
      p.setShader(new RadialGradient(cx, cy, base * 2.4f, new int[]{0x6600E5FF, 0x227C4DFF, 0x00000000}, new float[]{0.2f, 0.6f, 1f}, Shader.TileMode.CLAMP));
      c.drawCircle(cx, cy, base * 2.4f, p);
      p.setShader(null);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeCap(Paint.Cap.ROUND);
      for (int k = 0; k < 3; k++) {
        float wave = 1f + (0.15f + 0.8f * shown) * 0.4f * (float) Math.sin(t * (3f + k * 1.3f) + k * 2f);
        float rr = base * (1.25f + 0.18f * k) * wave;
        SweepGradient sg = new SweepGradient(cx, cy, SIRI, null);
        Matrix mx = new Matrix();
        mx.setRotate(t * spin * (k % 2 == 0 ? 1f : -0.7f) + k * 40f, cx, cy);
        sg.setLocalMatrix(mx);
        p.setShader(sg);
        p.setStrokeWidth(base * (0.16f - 0.03f * k));
        c.drawCircle(cx, cy, rr, p);
      }
      p.setShader(null);
      p.setStyle(Paint.Style.FILL);
      p.setShader(new RadialGradient(cx - base * 0.3f, cy - base * 0.3f, base * 1.4f, new int[]{0xFFFFFFFF, 0xFF7C4DFF, 0xFF1A0B33}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
      c.drawCircle(cx, cy, base * (1f + 0.12f * shown), p);
      p.setShader(null);
      p.setColor(0xFFFFFFFF);
      p.setTextSize(base * 1.05f);
      p.setTextAlign(Paint.Align.CENTER);
      p.setFakeBoldText(true);
      c.drawText("S", cx, cy + base * 0.36f, p);
      postInvalidateOnAnimation();
    }
  }

  TextView live;
  void showLive(String t) {
    if (live == null) {
      live = new TextView(m);
      live.setTextColor(0xFFFFFFFF);
      live.setTextSize(14);
      live.setPadding(m.px(12), m.px(8), m.px(12), m.px(8));
      live.setBackground(m.glow(0xFF17265B, 0xFF1A0B33, m.px(16)));
      live.setElevation(m.px(10));
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
      lp.setMargins(m.px(8), m.px(6), m.px(120), 0);
      ((FrameLayout) m.holder.getParent()).addView(live, lp);
    }
    live.setText(t);
    showOrb();
    live.setVisibility(View.VISIBLE);
  }
  void hideLive() {
    hideOrb();
    if (live != null) { ((FrameLayout) m.holder.getParent()).removeView(live); live = null; }
  }

  void start(String g) {
    if (running) { m.msg("Sky pehle se chal raha hai"); return; }
    goal = g;
    steps = 0;
    running = true;
    if (orb != null) orb.busy = true;
    w = m.web();
    showStop();
    showLive("Sky shuru: " + g);
    step();
  }

  void stop() {
    if (!running) { m.msg("Sky chal nahi raha"); return; }
    finish("Ruk gaya (aapne STOP kiya)");
  }

  void finish(String msg) {
    running = false;
    if (orb != null) orb.busy = false;
    hideStop();
    hideLive();
    hideOrb();
    m.card("Sky: " + msg);
  }

  void step() {
    if (!running) return;
    if (steps >= MAX_STEPS) { finish(MAX_STEPS + " steps ho gaye, ruk gaya"); return; }
    w = m.web();
    showLive("Goal: " + goal + "\nStep " + steps + "/" + MAX_STEPS + ": soch raha hoon...");
    w.evaluateJavascript(SNAP, r -> {
      String snap;
      try { snap = new JSONArray("[" + r + "]").getString(0); }
      catch (Exception e) { finish("Page padh nahi paya"); return; }
      new Thread(() -> {
        String out = ask(snap);
        h.post(() -> act(out));
      }).start();
    });
  }

  String ask(String snap) {
    try {
      String prompt = "You control a phone web browser to reach a goal, one step at a time.\n"
        + "Goal: " + goal + "\n"
        + "Steps used: " + steps + " of " + MAX_STEPS + "\n"
        + "Page (elements have numeric id): " + snap + "\n"
        + "Reply with ONLY one JSON object, no markdown: "
        + "{\"action\":\"click|type|scroll|done\",\"id\":<number>,\"text\":\"<text for type, or up/down for scroll>\",\"say\":\"<short Hindi line for the user>\"}. "
        + "Use done when the goal is complete or cannot be reached, and put the result in say.";
      JSONObject part = new JSONObject().put("text", prompt);
      JSONObject body = new JSONObject()
        .put("contents", new JSONArray().put(new JSONObject().put("parts", new JSONArray().put(part))))
        .put("generationConfig", new JSONObject().put("maxOutputTokens", 200).put("temperature", 0.2));
      java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent").openConnection();
      c.setConnectTimeout(10000);
      c.setReadTimeout(20000);
      c.setDoOutput(true);
      c.setRequestProperty("Content-Type", "application/json");
      c.setRequestProperty("x-goog-api-key", m.key());
      c.getOutputStream().write(body.toString().getBytes("UTF-8"));
      if (c.getResponseCode() != 200) { final int rc2 = c.getResponseCode(); h.post(() -> m.msg("Gemini error " + rc2)); return null; }
      String res = new java.util.Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
      return new JSONObject(res).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim();
    } catch (Exception e) { return null; }
  }

  java.util.ArrayDeque<JSONObject> queue = new java.util.ArrayDeque<>();
  void act(String raw) {
    if (!running) return;
    if (!queue.isEmpty()) { runOne(queue.poll()); return; }
    if (raw == null) { finish("Gemini se jawab nahi aaya"); return; }
    try {
      int a = raw.indexOf('['), b = raw.lastIndexOf(']');
      if (a >= 0 && b > a) {
        JSONArray arr = new JSONArray(raw.substring(a, b + 1));
        for (int i = 0; i < arr.length(); i++) queue.add(arr.getJSONObject(i));
        if (!queue.isEmpty()) { runOne(queue.poll()); return; }
      }
    } catch (Exception e) {}
    runOne(parseOne(raw));
  }
  JSONObject parseOne(String raw) {
    try {
      int a = raw.indexOf('{'), b = raw.lastIndexOf('}');
      return new JSONObject(raw.substring(a, b + 1));
    } catch (Exception e) { return null; }
  }
  void runOne(JSONObject j) {
    if (j == null) { finish("Samajh nahi aaya, dobara koshish karein"); return; }
    String action = j.optString("action", "done");
    String say = j.optString("say", "");
    if (action.equals("done")) { finish(say.isEmpty() ? "Ho gaya" : say); return; }
    steps++;
    if (!say.isEmpty()) showLive("Goal: " + goal + "\nStep " + steps + "/" + MAX_STEPS + ": " + say);
    int id = j.optInt("id", -1);
    String text = j.optString("text", "");
    String js;
    if (action.equals("type")) js = typeJs(id, text);
    else if (action.equals("scroll")) js = scrollJs(text.equals("up") ? -1 : 1);
    else js = clickJs(id);
    w.evaluateJavascript(js, r -> {
      if (!running) return;
      String res = r == null ? "" : r.replace("\"", "");
      if (res.equals("SENSITIVE")) { finish("Ye step sensitive hai, aap khud kariye"); return; }
      h.postDelayed(this::step, res.equals("miss") ? 200 : 400);
    });
  }
    if (!running) return;
    if (raw == null) { finish("Gemini se jawab nahi aaya"); return; }
    JSONObject j;
    try {
      int a = raw.indexOf('{'), b = raw.lastIndexOf('}');
      j = new JSONObject(raw.substring(a, b + 1));
    } catch (Exception e) { finish("Samajh nahi aaya, dobara koshish karein"); return; }
    String action = j.optString("action", "done");
    String say = j.optString("say", "");
    if (action.equals("done")) { finish(say.isEmpty() ? "Ho gaya" : say); return; }
    steps++;
    showLive("Goal: " + goal + "\nStep " + steps + "/" + MAX_STEPS + ": " + say);
    int id = j.optInt("id", -1);
    String text = j.optString("text", "");
    String js;
    if (action.equals("type")) js = typeJs(id, text);
    else if (action.equals("scroll")) js = scrollJs(text.equals("up") ? -1 : 1);
    else js = clickJs(id);
    String hl = "(function(){var e=document.querySelector('[data-sky=\"" + id + "\"]');if(!e)return 'miss';e.scrollIntoView({behavior:'smooth',block:'center'});e.style.outline='3px solid #B026FF';e.style.boxShadow='0 0 18px #B026FF';return 'ok';})()";
    w.evaluateJavascript(hl, r0 -> h.postDelayed(() -> w.evaluateJavascript(js, r -> {
      if (!running) return;
      String res = r == null ? "" : r.replace("\"", "");
      if (res.equals("SENSITIVE")) { finish("Ye step sensitive hai (send, pay, login, password). Ye aap khud karein"); return; }
      h.postDelayed(this::step, res.equals("miss") ? 300 : 700);
    }), 900));
  }

  static String clickJs(int id) {
    return "(function(){var e=document.querySelector('[data-sky=\"" + id + "\"]');if(!e)return 'miss';"
      + "var t=(e.innerText||e.value||e.getAttribute('aria-label')||'').toLowerCase();"
      + "if(/" + SENS + "/i.test(t))return 'SENSITIVE';e.click();return 'ok';})()";
  }

  static String typeJs(int id, String text) {
    return "(function(){var e=document.querySelector('[data-sky=\"" + id + "\"]');if(!e)return 'miss';"
      + "if(e.type=='password')return 'SENSITIVE';"
      + "var t=(e.placeholder||e.getAttribute('aria-label')||'').toLowerCase();"
      + "if(/" + SENS + "/i.test(t))return 'SENSITIVE';"
      + "e.focus();document.execCommand('selectAll');document.execCommand('insertText',false," + JSONObject.quote(text) + ");return 'ok';})()";
  }

  static String scrollJs(int dir) {
    return "(function(){window.scrollBy(0," + dir + "*window.innerHeight*0.8);return 'ok';})()";
  }

  void openLink(int n) {
    w = m.web();
    w.evaluateJavascript(SNAP, r -> w.evaluateJavascript(clickJs(n), r2 -> {
      String res = r2 == null ? "" : r2.replace("\"", "");
      if (res.equals("SENSITIVE")) m.msg("Ye sensitive hai, aap khud kariye");
      else if (res.equals("miss")) m.msg("Link " + n + " nahi mila");
      else m.msg("Link " + n + " khul raha hai");
    }));
  }

  void listLinks() {
    w = m.web();
    w.evaluateJavascript(SNAP, r -> {
      try {
        String snap = new JSONArray("[" + r + "]").getString(0);
        JSONArray els = new JSONObject(snap).getJSONArray("els");
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < els.length() && shown < 20; i++) {
          JSONObject e = els.getJSONObject(i);
          String t2 = e.optString("text", "");
          if (t2.isEmpty()) continue;
          sb.append(e.getInt("id")).append(": ").append(t2.length() > 40 ? t2.substring(0, 40) : t2).append("\n");
          shown++;
        }
        m.card(shown == 0 ? "Is page par koi link nahi mila" : sb.toString() + "\nBolein: link NUMBER kholo");
      } catch (Exception e) { m.msg("Page padh nahi paya"); }
    });
  }

  void idleOrb() {
    orb = new SkyOrb(m);
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(m.px(84), m.px(84), Gravity.BOTTOM | Gravity.LEFT);
    lp.setMargins(m.px(10), 0, 0, m.px(16));
    ((FrameLayout) m.holder.getParent()).addView(orb, lp);
    orb.setOnClickListener(v -> tap());
    orb.setOnLongClickListener(v -> { m.askKey(); return true; });
    orb.setAlpha(0.6f);
  }
  void tap() {
    m.toggle();
  }

  void showStop() {
    if (stopBtn != null) return;
    stopBtn = new Button(m);
    stopBtn.setText("STOP");
    stopBtn.setTextColor(0xFFFFFFFF);
    stopBtn.setAllCaps(false);
    stopBtn.setStateListAnimator(null);
    stopBtn.setBackground(m.glow(0xFFD7263D, 0xFF8B1E3F, m.px(18)));
    stopBtn.setOnClickListener(v -> stop());
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(m.px(96), m.px(44), Gravity.TOP | Gravity.RIGHT);
    lp.setMargins(0, m.px(6), m.px(6), 0);
    ((FrameLayout) m.holder.getParent()).addView(stopBtn, lp);
  }

  void hideStop() {
    if (stopBtn != null) {
      ((FrameLayout) m.holder.getParent()).removeView(stopBtn);
      stopBtn = null;
    }
  }
}
