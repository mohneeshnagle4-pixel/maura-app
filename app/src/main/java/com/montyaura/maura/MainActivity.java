package com.montyaura.maura;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.*;
import android.speech.*;
import android.view.Gravity;
import android.webkit.*;
import android.widget.*;
import java.util.ArrayList;
import org.json.JSONObject;

public class MainActivity extends Activity implements RecognitionListener {
  WebView web;
  Button mic;
  SpeechRecognizer sr;
  boolean on = false;
  Handler h = new Handler(Looper.getMainLooper());
  Runnable again = new Runnable() { public void run() { hear(); } };

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebViewClient(new WebViewClient() {
      public void onPageFinished(WebView v, String url) {
        if (url.startsWith("file:")) js("document.getElementById('mic').style.display='none'");
      }
    });
    web.setWebChromeClient(new WebChromeClient());
    FrameLayout root = new FrameLayout(this);
    root.addView(web);
    mic = new Button(this);
    mic.setText("🎙");
    mic.setTextSize(24);
    int s = (int) (72 * getResources().getDisplayMetrics().density);
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(s, s, Gravity.BOTTOM | Gravity.RIGHT);
    p.setMargins(0, 0, s / 4, s / 4);
    root.addView(mic, p);
    mic.setOnClickListener(v -> toggle());
    setContentView(root);
    sr = SpeechRecognizer.createSpeechRecognizer(this);
    sr.setRecognitionListener(this);
    web.loadUrl("file:///android_asset/index.html");
  }

  void js(String code) { web.evaluateJavascript(code, null); }
  void msg(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

  void toggle() {
    if (on) { stop(); return; }
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
      return;
    }
    on = true;
    mic.setText("⏹");
    hear();
  }
  public void onRequestPermissionsResult(int c, String[] p, int[] r) {
    if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) toggle();
  }
  void stop() {
    on = false;
    h.removeCallbacks(again);
    sr.cancel();
    mic.setText("🎙");
    msg("Mic off");
  }
  void hear() {
    if (!on) return;
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
    sr.cancel();
    sr.startListening(i);
  }
  void next() { h.removeCallbacks(again); if (on) h.postDelayed(again, 700); }

  void command(String t) {
    String s = t.toLowerCase();
    boolean sh = s.length() < 20;
    msg(t);
    if (s.matches(".*(माइक|mic|मैक).*(बंद|band|off|ऑफ).*")) stop();
    else if (sh && s.matches(".*(वापस|पीछे|back|बैक).*")) { if (web.canGoBack()) web.goBack(); }
    else if (sh && s.matches(".*(होम|home).*")) web.loadUrl("file:///android_asset/index.html");
    else if (sh && s.matches(".*(नीचे|niche|down).*")) js("window.scrollBy(0,innerHeight*0.8)");
    else if (sh && s.matches(".*(ऊपर|upar).*")) js("window.scrollBy(0,-innerHeight*0.8)");
    else if (sh && s.matches(".*(शॉर्ट|short).*")) web.loadUrl("https://m.youtube.com/shorts");
    else if (sh && s.matches(".*(रील|reel).*")) web.loadUrl("https://www.instagram.com/reels/");
    else if (sh && s.matches(".*(यूट्यूब|youtube).*")) web.loadUrl("https://m.youtube.com");
    else if (web.getUrl().startsWith("file:")) js("go(" + JSONObject.quote(t) + ")");
    else web.loadUrl("https://duckduckgo.com/?q=" + android.net.Uri.encode(t));
  }

  public void onResults(Bundle b) {
    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (r != null && !r.isEmpty()) command(r.get(0));
    next();
  }
  public void onError(int e) {
    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) stop(); else next();
  }
  public void onReadyForSpeech(Bundle b) {}
  public void onBeginningOfSpeech() {}
  public void onRmsChanged(float v) {}
  public void onBufferReceived(byte[] b) {}
  public void onEndOfSpeech() {}
  public void onPartialResults(Bundle b) {}
  public void onEvent(int t, Bundle b) {}

  protected void onPause() { super.onPause(); if (on) stop(); }
  protected void onDestroy() { sr.destroy(); super.onDestroy(); }
  public void onBackPressed() {
    if (web.canGoBack()) web.goBack(); else super.onBackPressed();
  }
}
