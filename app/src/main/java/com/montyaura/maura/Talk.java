package com.montyaura.maura;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.media.AudioManager;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import org.json.*;

class Talk implements RecognitionListener {
  static final String MODEL = "gemini-3.5-flash-lite";

  // Glowing circle (like voice mode): breathes when idle, pulses with your voice
  static class Orb extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    int mode = 0; // 0 idle, 1 listening, 2 thinking, 3 speaking
    float level = 0, shown = 0;
    final long t0 = SystemClock.uptimeMillis();
    Orb(Context c) { super(c); }
    void setLevel(float rms) { level = Math.max(0f, Math.min(1f, (rms + 2f) / 12f)); }
    @Override protected void onDraw(Canvas c) {
      float t = (SystemClock.uptimeMillis() - t0) / 1000f;
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      float base = Math.min(getWidth(), getHeight()) * 0.18f;
      float target;
      if (mode == 1) target = level;
      else if (mode == 3) target = 0.35f + 0.35f * (float) Math.abs(Math.sin(t * 5));
      else if (mode == 2) target = 0.3f + 0.2f * (float) Math.sin(t * 3);
      else target = 0.12f + 0.1f * (float) Math.sin(t * 1.5);
      shown += (target - shown) * 0.2f;
      int col = mode == 2 ? 0xFFB026FF : mode == 3 ? 0xFF8B42FF : 0xFF247CFF;
      int rgb = col & 0x00FFFFFF;
      float r = base * (1f + 0.35f * shown);
      float glow = r * 1.9f;
      p.setShader(new RadialGradient(cx, cy, glow,
          new int[]{rgb | 0x99000000, rgb | 0x33000000, 0x00000000},
          new float[]{0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
      c.drawCircle(cx, cy, glow, p);
      p.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f,
          new int[]{0xFFFFFFFF, col, 0xFF3B1AA8},
          new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
      c.drawCircle(cx, cy, r, p);
      p.setShader(null);
      if (mode == 2) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.08f);
        p.setColor(0xFFD9A37E);
        RectF ring = new RectF(cx - r * 1.5f, cy - r * 1.5f, cx + r * 1.5f, cy + r * 1.5f);
        float spin = (t * 300f) % 360f;
        c.drawArc(ring, spin, 100f, false, p);
        c.drawArc(ring, spin + 180f, 100f, false, p);
      }
      postInvalidateOnAnimation();
    }
  }

  final MainActivity m;
  final Handler h = new Handler(Looper.getMainLooper());
  final Runnable again = () -> listen();
  final AudioManager am;
  Dialog dlg;
  SpeechRecognizer sr;
  TextToSpeech tts;
  TextView status;
  Orb orb;
  LinearLayout chat;
  ScrollView scroll;
  JSONArray history = new JSONArray();
  boolean busy = false, closed = false, ttsReady = false;
  int turn = 0;

  int dp(int v) { return (int) (v * m.getResources().getDisplayMetrics().density); }

  void mute(boolean on) {
    // Do not mute STREAM_MUSIC: Android TTS uses this audio stream.
  }

  Talk(MainActivity a) {
    m = a;
    am = (AudioManager) m.getSystemService(Context.AUDIO_SERVICE);
    LinearLayout root = new LinearLayout(m);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(0xFF1F1E1D);
    root.setPadding(dp(16), dp(16), dp(16), dp(16));

    orb = new Orb(m);
    orb.setOnClickListener(v -> interrupt());
    root.addView(orb, new LinearLayout.LayoutParams(-1, dp(240)));

    status = new TextView(m);
    status.setTextColor(0xFFB4B2A9);
    status.setTextSize(16);
    status.setGravity(Gravity.CENTER);
    status.setPadding(dp(8), 0, dp(8), dp(8));
    root.addView(status, new LinearLayout.LayoutParams(-1, -2));

    scroll = new ScrollView(m);
    chat = new LinearLayout(m);
    chat.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(chat);
    scroll.setVisibility(View.INVISIBLE);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

    LinearLayout row = new LinearLayout(m);
    EditText input = new EditText(m);
    input.setHint("Claude jaisa kuch poochiye...");
    input.setTextColor(0xFFECECEC);
    input.setHintTextColor(0xFF8A8982);
    input.setBackground(box(0xFF30302E, dp(24)));
    input.setPadding(dp(16), dp(10), dp(16), dp(10));
    row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
    Button send = new Button(m);
    send.setText("↑");
    send.setTextColor(0xFF1F1E1D);
    send.setTextSize(18);
    send.setBackground(box(0xFFD9A37E, dp(40)));
    send.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
    send.setOnClickListener(v -> {
      String t = input.getText().toString().trim();
      if (t.isEmpty() || busy) return;
      input.setText("");
      interrupt();
      ask(t);
    });
    row.addView(send);
    row.setPadding(0, dp(8), 0, dp(4));
    root.addView(row);

    Button endBtn = new Button(m);
    endBtn.setText("Call band");
    endBtn.setTextColor(0xFFECECEC);
    endBtn.setBackground(box(0xFF3A2A2A, dp(20)));
    endBtn.setOnClickListener(v -> end());
    root.addView(endBtn, new LinearLayout.LayoutParams(-1, dp(52)));

    dlg = new Dialog(m, android.R.style.Theme_DeviceDefault_NoActionBar);
    dlg.setContentView(root);
    dlg.setOnDismissListener(v -> end());
    dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    dlg.show();

    sr = SpeechRecognizer.createSpeechRecognizer(m);
    sr.setRecognitionListener(this);
    tts = new TextToSpeech(m, code -> {
      if (code == TextToSpeech.SUCCESS) {
        int lang = tts.setLanguage(new java.util.Locale("hi", "IN"));
        ttsReady = lang != TextToSpeech.LANG_MISSING_DATA
                && lang != TextToSpeech.LANG_NOT_SUPPORTED;
        tts.setSpeechRate(1.05f);
        if (ttsReady) h.post(() -> {
          if (!closed && !busy) listen();
        });
        else m.msg("Hindi voice available nahi hai");
      } else m.msg("Awaaz engine nahi chala");
    });
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      public void onStart(String id) {}
      public void onDone(String id) { h.post(() -> resume(120)); }
      public void onError(String id) { h.post(() -> resume(120)); }
    });
    listen();
  }

  android.graphics.drawable.GradientDrawable box(int c, float r) {
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
    g.setColor(c);
    g.setCornerRadius(r);
    return g;
  }

  void listen() {
    h.removeCallbacks(again);
    if (closed || busy || tts == null || !ttsReady || tts.isSpeaking()) return;
    orb.mode = 1;
    status.setText("Sun raha hoon...");
    mute(true); // no start/stop beep
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
    i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
    i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
    i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L);
    i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L);
    sr.cancel();
    sr.startListening(i);
  }
  void resume(int ms) {
    h.removeCallbacks(again);
    if (!closed) h.postDelayed(again, ms);
  }
  void interrupt() {
    if (busy) return;
    tts.stop();
    sr.cancel();
    resume(150);
  }

  void bubble(String text, boolean mine) {
    scroll.setVisibility(View.VISIBLE);
    TextView t = new TextView(m);
    t.setText(text);
    t.setTextColor(0xFFECECEC);
    t.setTextSize(16);
    t.setLineSpacing(0, 1.25f);
    if (mine) {
      t.setPadding(dp(14), dp(9), dp(14), dp(9));
      t.setBackground(box(0xFF30302E, dp(18)));
    } else {
      t.setPadding(dp(2), dp(6), dp(2), dp(6));
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(mine ? -2 : -1, -2);
    p.gravity = mine ? Gravity.RIGHT : Gravity.LEFT;
    p.setMargins(0, dp(10), 0, 0);
    chat.addView(t, p);
    scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
  }

  void ask(String said) {
    bubble(said, true);
    busy = true;
    h.removeCallbacks(again);
    sr.cancel();
    mute(false);
    orb.mode = 2;
    status.setText("Soch raha hoon...");
    final int mine = ++turn;
    String k = m.key();
    new Thread(() -> {
      String out = null, err = "Jawab nahi aaya, internet check karein";
      try {
        JSONObject user = new JSONObject().put("role", "user").put("parts", new JSONArray().put(new JSONObject().put("text", said)));
        JSONArray all = new JSONArray();
        for (int i = Math.max(0, history.length() - 12); i < history.length(); i++) all.put(history.get(i));
        all.put(user);
        JSONObject rules = new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", "You are M-AURA, a voice assistant on a call, controlling a phone browser. If the user asks you to DO something in the browser, reply with ONLY: CMD: followed by exactly one command. Allowed commands: youtube, shorts, insta, reel, google, home, back, forward, refresh, niche, upar, next, previous, play, pause, zoom in, zoom out, copy, paste, naya tab, tab N, tab N band, yt WORDS (search inside YouTube), search WORDS (web search), WORDS dabao (click a button), likho TEXT, send. N is a digit. Use CMD only when the request is clear. If the words are unclear or incomplete, do not guess; ask the user to repeat. Otherwise just talk: reply in simple Hindi or Hinglish, matching the user, in at most 3 short sentences. No markdown or emoji. For live news, weather, prices or scores use CMD: search WORDS.")));
        JSONObject cfg = new JSONObject().put("maxOutputTokens", 160).put("temperature", 0.6);
        JSONObject body = new JSONObject().put("system_instruction", rules).put("contents", all).put("generationConfig", cfg);
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent").openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("x-goog-api-key", k);
        c.getOutputStream().write(body.toString().getBytes("UTF-8"));
        int code = c.getResponseCode();
        if (code != 200) err = "Gemini error " + code;
        else {
          String res = new java.util.Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
          out = new JSONObject(res).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim();
          history.put(user);
          history.put(new JSONObject().put("role", "model").put("parts", new JSONArray().put(new JSONObject().put("text", out))));
        }
      } catch (Exception e) {
        err = "Error: " + e.getClass().getSimpleName();
      }
      final String reply = out, problem = err;
      h.post(() -> {
        if (closed || mine != turn) return;
        busy = false;
        String text = reply != null ? reply : problem;
        if (reply != null && reply.startsWith("CMD:")) { runCmd(reply.substring(4).trim()); return; }
        bubble(text, false);
        orb.mode = 3;
        status.setText("Bol raha hoon (rokne ke liye circle tap karein)");
        mute(false);
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "a") != TextToSpeech.SUCCESS) resume(120);
      });
    }).start();
  }

  void runCmd(String c) {
    bubble("▶ " + c, false);
    orb.mode = 3;
    mute(false);
    dlg.hide(); // work shows live on the real screen
    m.fromAi = true;
    m.command(c);
    m.fromAi = false;
    if (closed) return;
    if (tts.speak("Theek hai.", TextToSpeech.QUEUE_FLUSH, null, "a") != TextToSpeech.SUCCESS) resume(120);
  }

  void end() {
    if (closed) return;
    closed = true;
    h.removeCallbacks(again);
    mute(false);
    sr.destroy();
    tts.stop();
    tts.shutdown();
    dlg.dismiss();
    m.talk = null;
  }

  static String quick(String said) {
    String s = java.text.Normalizer.normalize(said.toLowerCase(), java.text.Normalizer.Form.NFD)
        .replace(String.valueOf((char) 0x093c), "");
    String skip = " खोलो खोलें खोलूं खोलूँ खोल दो दे कर करो ओपन open kholo kholen khol do karo please प्लीज जरा ";
    StringBuilder k = new StringBuilder();
    for (String w : s.split("[ .,!?।]+"))
      if (!w.isEmpty() && !skip.contains(" " + w + " ")) k.append(w);
    switch (k.toString()) {
      case "youtube": case "यूट्यूब": case "यूटयूब": return "youtube";
      case "google": case "गूगल": return "google";
      case "instagram": case "insta": case "इंस्टाग्राम": case "इंस्टा": return "insta";
      case "home": case "होम": return "home";
      case "back": case "पीछे": case "वापस": return "back";
      case "niche": case "नीचे": return "niche";
      case "upar": case "ऊपर": return "upar";
      default: return null;
    }
  }

  public void onResults(Bundle b) {
    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (closed || busy || r == null || r.isEmpty()) { resume(150); return; }
    String t = r.get(0), l = t.toLowerCase();
    if (l.contains("कॉल बंद") || l.contains("call band") || l.contains("call बंद")) { end(); return; }
    m.msg("Suna: " + t);
    String sk = t.replaceFirst("(?i)^(sky|स्काई|स्काय)\\s+", "");
    if (!sk.equals(t)) { dlg.hide(); m.sky().start(sk); return; }
    if (l.startsWith("link") || l.startsWith("लिंक")) { m.command(t); resume(150); return; }
    if (m.confirm) { m.command(t); resume(150); return; }
    String q = quick(l);
    if (q != null) { bubble(t, true); runCmd(q); return; }
    ask(t);
  }
  public void onPartialResults(Bundle b) {
    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (!closed && !busy && r != null && !r.isEmpty()) status.setText(r.get(0));
  }
  public void onError(int e) {
    if (closed) return;
    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) end();
    else if (!busy) resume(e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 1000 : 300);
  }
  public void onRmsChanged(float v) { orb.setLevel(v); }
  public void onReadyForSpeech(Bundle b) {}
  public void onBeginningOfSpeech() {}
  public void onBufferReceived(byte[] b) {}
  public void onEndOfSpeech() {}
  public void onEvent(int t, Bundle b) {}
}
