package com.montyaura.maura;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.ArrayList;
import org.json.*;

// Describe an app, get a working web app (HTML), preview it and save it.
public class AppMaker extends Activity {
    EditText input;
    TextView make;
    WebView preview;
    String html = "";
    boolean busy = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));

        input = new EditText(this);
        input.setHint("Kaisa app chahiye? Jaise: calculator, to-do list");
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF6B6B75);
        root.addView(input);

        LinearLayout row = new LinearLayout(this);
        tool(row, "🎙 Bolo", () -> voice());
        make = tool(row, "✦ BANAO / BADLO", () -> build(input.getText().toString().trim()));
        tool(row, "Save", () -> save());
        root.addView(row);

        preview = new WebView(this);
        preview.getSettings().setJavaScriptEnabled(true);
        preview.getSettings().setAllowFileAccess(false);
        preview.getSettings().setAllowContentAccess(false);
        preview.setWebViewClient(new WebViewClient());
        root.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override
    protected void onDestroy() {
        preview.destroy();
        super.onDestroy();
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    TextView tool(LinearLayout line, String name, Runnable action) {
        TextView t = new TextView(this);
        t.setText(name);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(15);
        t.setPadding(dp(10), dp(12), dp(14), dp(12));
        t.setOnClickListener(v -> action.run());
        line.addView(t);
        return t;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    void voice() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        try {
            startActivityForResult(i, 1);
        } catch (Exception e) {
            toast("Voice service unavailable");
        }
    }

    void save() {
        if (html.isEmpty()) { toast("Pehle app banao"); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/html");
        i.putExtra(Intent.EXTRA_TITLE, "my-app.html");
        startActivityForResult(i, 2);
    }

    @Override
    protected void onActivityResult(int rc, int res, Intent data) {
        super.onActivityResult(rc, res, data);
        if (res != RESULT_OK || data == null) return;
        if (rc == 1) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) {
                input.setText(r.get(0));
                build(r.get(0));
            }
        } else if (rc == 2 && data.getData() != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                out.write(html.getBytes("UTF-8"));
                toast("Save ho gaya");
            } catch (Exception e) {
                toast("Save nahi hua");
            }
        }
    }

    void build(String wish) {
        if (wish.isEmpty() || busy) return;
        String key = getSharedPreferences("m", 0).getString("k", "");
        if (key.isEmpty()) { toast("Pehle main screen par S orb dabaye rakh kar API key daalo"); return; }
        busy = true;
        make.setText("Ban raha hai...");
        final String old = html;
        new Thread(() -> {
            String out = null, err = "App nahi ban paya, internet check karein";
            try {
                String prompt = "Make a complete single-file mobile web app with inline CSS and JavaScript, no external files, "
                    + "dark theme with smooth animations. Request: " + wish
                    + (old.isEmpty() ? "" : "\nChange this existing app as requested:\n" + old)
                    + "\nReply with ONLY the HTML document.";
                JSONObject body = new JSONObject()
                    .put("contents", new JSONArray().put(new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", prompt)))))
                    .put("generationConfig", new JSONObject().put("maxOutputTokens", 8000));
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/" + Sky.MODEL + ":generateContent").openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(90000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("x-goog-api-key", key);
                c.getOutputStream().write(body.toString().getBytes("UTF-8"));
                if (c.getResponseCode() != 200) err = "Gemini error " + c.getResponseCode();
                else {
                    String res = new java.util.Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
                    String text = new JSONObject(res).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
                    int a = text.indexOf("<!"), z = text.lastIndexOf("</html>");
                    if (a < 0) a = text.indexOf("<html");
                    if (a >= 0 && z > a) out = text.substring(a, z + 7);
                    else err = "App adhoora bana, chhota app maango";
                }
            } catch (Exception e) {}
            final String done = out, problem = err;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                busy = false;
                make.setText("✦ BANAO / BADLO");
                if (done == null) { toast(problem); return; }
                html = done;
                input.setText("");
                preview.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
            });
        }).start();
    }
}
