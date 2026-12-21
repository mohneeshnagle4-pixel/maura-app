package com.montyaura.maura;
import android.app.Dialog;
import android.content.Intent;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import org.json.*;

class Talk implements RecognitionListener {
  final MainActivity m;
  final Handler h = new Handler(Looper.getMainLooper());
  final Runnable again = () -> listen();
  Dialog dlg;
  SpeechRecognizer sr;
  TextToSpeech tts;
  TextView status;
  LinearLayout chat;
  ScrollView scroll;
  JSONArray history = new JSONArray();
  boolean busy = false, closed = false;
  int turn = 0;

  int dp(int v) { return (int) (v * m.getResources().getDisplayMetrics().density); }

  Talk(MainActivity a) {
    m = a;
    LinearLayout root = new LinearLayout(m);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(0xFF080B19);
    root.setPadding(dp(16), dp(16), dp(16), dp(16));
    status = new TextView(m);
    status.setTextColor(0xFFFFFFFF);
    status.setTextSize(20);
    status.setGravity(Gravity.CENTER);
    status.setBackground(m.glow(0xFF247CFF, 0xFF8B42FF, dp(40)));
    status.setOnClickListener(v -> interrupt());
    root.addView(status, new LinearLayout.LayoutParams(-1, dp(120)));
    scroll = new ScrollView(m);
    chat = new LinearLayout(m);
    chat.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(chat);
    scroll.setVisibility(View.INVISIBLE);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout row = new LinearLayout(m);
    EditText input = new EditText(m);
    input.setHint("Yahan type karein");
    input.setTextColor(0xFFFFFFFF);
    input.setHintTextColor(0xFF8890B0);
    row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
    Button send = new Button(m);
    send.setText("➤");
    send.setOnClickListener(v -> {
      String t = input.getText().toString().trim();
      if (t.isEmpty() || busy) return;
      input.setText("");
      interrupt();
      ask(t);
    });
    row.addView(send);
    root.addView(row);
    Button endBtn = new Button(m);
    endBtn.setText("Call band");
    endBtn.setTextColor(0xFFFFFFFF);
    endBtn.setBackground(m.glow(0xFFD7263D, 0xFF8B1E3F, dp(40)));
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
      if (code == TextToSpeech.SUCCESS) tts.setLanguage(new java.util.Locale("hi", "IN"));
      else m.msg("Awaaz engine nahi chala");
    });
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      public void onStart(String id) {}
      public void onDone(String id) { h.post(() -> resume()); }
      public void onError(String id) { h.post(() -> resume()); }
    });
    listen();
  }

  void listen() {
    h.removeCallbacks(again);
    if (closed || busy || tts.isSpeaking()) return;
    status.setText("🎙 Sun raha hoon...");
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
    sr.cancel();
    sr.startListening(i);
  }
  void resume() {
    h.removeCallbacks(again);
    if (!closed) h.postDelayed(again, 400);
  }
  void interrupt() {
    if (busy) return;
    tts.stop();
    sr.cancel();
    resume();
  }

  void bubble(String text, boolean mine) {
    scroll.setVisibility(View.VISIBLE);
    TextView t = new TextView(m);
    t.setText(text);
    t.setTextColor(0xFFFFFFFF);
    t.setTextSize(17);
    t.setPadding(dp(14), dp(10), dp(14), dp(10));
    t.setBackground(m.glow(mine ? 0xFF7C2BFF : 0xFF18233E, mine ? 0xFFB026FF : 0xFF101426, dp(18)));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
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
    status.setText("✦ Soch raha hoon...");
    final int mine = ++turn;
    String k = m.key();
    new Thread(() -> {
      String out = null, err = "Jawab nahi aaya, internet check karein";
      try {
        JSONObject user = new JSONObject().put("role", "user").put("parts", new JSONArray().put(new JSONObject().put("text", said)));
        JSONArray all = new JSONArray();
        for (int i = Math.max(0, history.length() - 12); i < history.length(); i++) all.put(history.get(i));
        all.put(user);
        JSONObject rules = new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", "You are M-AURA, a voice assistant on a call. Reply in simple Hindi or Hinglish, matching the user, in at most 3 short sentences. No markdown or emoji. You cannot do phone actions or see live news, weather or prices here; say so instead of pretending.")));
        JSONObject body = new JSONObject().put("system_instruction", rules).put("contents", all);
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent").openConnection();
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
      } catch (Exception e) {}
      final String reply = out, problem = err;
      h.post(() -> {
        if (closed || mine != turn) return;
        busy = false;
        String text = reply != null ? reply : problem;
        bubble(text, false);
        status.setText("🔊 Bol raha hoon (rokne ke liye tap)");
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "a") != TextToSpeech.SUCCESS) resume();
      });
    }).start();
  }

  void end() {
    if (closed) return;
    closed = true;
    h.removeCallbacks(again);
    sr.destroy();
    tts.stop();
    tts.shutdown();
    dlg.dismiss();
    m.talk = null;
  }

  public void onResults(Bundle b) {
    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (closed || busy || r == null || r.isEmpty()) { resume(); return; }
    String t = r.get(0), l = t.toLowerCase();
    if (l.contains("कॉल बंद") || l.contains("call band") || l.contains("call बंद")) { end(); return; }
    ask(t);
  }
  public void onError(int e) {
    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) end();
    else if (!busy) resume();
  }
  public void onReadyForSpeech(Bundle b) {}
  public void onBeginningOfSpeech() {}
  public void onRmsChanged(float v) {}
  public void onBufferReceived(byte[] b) {}
  public void onEndOfSpeech() {}
  public void onPartialResults(Bundle b) {}
  public void onEvent(int t, Bundle b) {}
}
