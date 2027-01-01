package com.montyaura.maura;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.webkit.*;
import android.widget.*;
import java.util.*;

public class Workspace extends Activity {

    static final String START = "https://duckduckgo.com";
    int bg = 0xFF000000;
    int card = 0xE6111114;

    LinearLayout root;
    FrameLayout content;
    WebView browser;
    EditText address;
    ArrayList<WebView> tabs = new ArrayList<>();
    int currentTab = 0;
    int order = 0; // for one-by-one card animation
    boolean inBrowser = false;

    // Moving stars with a soft glow that drifts behind the home screen.
    static class Space extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[][] stars = new float[70][3];
        final long t0 = SystemClock.uptimeMillis();
        RadialGradient glow;

        Space(Context c) {
            super(c);
            Random r = new Random(7);
            for (float[] s : stars) {
                s[0] = r.nextFloat();
                s[1] = r.nextFloat();
                s[2] = 0.3f + r.nextFloat();
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            glow = new RadialGradient(0, 0, Math.max(1, w * 0.8f),
                new int[]{0x556D5BFF, 0x22FF4D8D, 0x00000000},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float w = getWidth(), h = getHeight();
            c.save();
            c.translate(w * (0.5f + 0.35f * (float) Math.sin(t * 0.3f)),
                        h * (0.2f + 0.08f * (float) Math.cos(t * 0.4f)));
            p.setShader(glow);
            p.setAlpha(255);
            c.drawCircle(0, 0, w * 0.8f, p);
            c.restore();
            p.setShader(null);
            p.setColor(0xFFFFFFFF);
            for (float[] s : stars) {
                float y = (s[1] + t * 0.012f * s[2]) % 1f;
                p.setAlpha((int) (90 + 80 * Math.sin(t * 2f * s[2] + s[0] * 10f)));
                c.drawCircle(s[0] * w, y * h, s[2] * 2f, p);
            }
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        home();
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    // Slide up and fade in, one after another.
    void enter(View v) {
        v.setAlpha(0f);
        v.setTranslationY(dp(40));
        v.animate().alpha(1f).translationY(0).setStartDelay(70L * order++)
            .setDuration(420).setInterpolator(new DecelerateInterpolator()).start();
    }

    // Shrinks a little while pressed.
    void tap(View v, Runnable action) {
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN)
                x.animate().scaleX(0.95f).scaleY(0.95f).setStartDelay(0).setDuration(90).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)
                x.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(160).start();
            return false;
        });
        v.setOnClickListener(x -> action.run());
    }

    void home() {
        inBrowser = false;
        order = 0;
        root = column();
        root.setBackgroundColor(bg);

        FrameLayout stack = new FrameLayout(this);
        stack.addView(new Space(this), new FrameLayout.LayoutParams(-1, -1));

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = column();
        page.setPadding(dp(16), dp(28), dp(16), dp(18));

        TextView brand = text("M-AURA", 36, Color.WHITE);
        brand.setTypeface(null, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        page.addView(brand);
        enter(brand);
        TextView sub = text("MONTY AURA  •  PRODUCED BY MONTY", 11, 0xFF8E8E99);
        sub.setGravity(Gravity.CENTER);
        page.addView(sub);
        enter(sub);

        LinearLayout bar = row();
        bar.setPadding(dp(16), dp(4), dp(6), dp(4));
        GradientDrawable pill = shape(card, 30);
        pill.setStroke(dp(1), 0xFF33333B);
        bar.setBackground(pill);
        EditText goal = new EditText(this);
        goal.setHint("M-AURA se kuch bhi karwao");
        goal.setTextColor(Color.WHITE);
        goal.setHintTextColor(0xFF6B6B75);
        goal.setTextSize(15);
        goal.setBackground(null);
        bar.addView(goal, new LinearLayout.LayoutParams(0, -2, 1));
        TextView go = text("↑", 22, Color.BLACK);
        go.setGravity(Gravity.CENTER);
        go.setBackground(shape(Color.WHITE, 22));
        tap(go, () -> autopilot(goal.getText().toString()));
        bar.addView(go, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, dp(24), 0, dp(16));
        page.addView(bar, bp);
        enter(bar);

        LinearLayout one = row();
        tile(one, "✦", "AI Assistant", () -> startActivity(new Intent(this, Assistant.class)));
        tile(one, "⚒", "App Maker", () -> startActivity(new Intent(this, AppMaker.class)));
        page.addView(one);
        LinearLayout two = row();
        tile(two, "📊", "YouTube Analyse", () -> {
            Toast.makeText(this, "Studio ka screenshot 📎 File se jodo, phir analyse dabao", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, Assistant.class));
        });
        tile(two, "🌐", "Browser", () -> openBrowser());
        page.addView(two);
        LinearLayout three = row();
        tile(three, "📁", "Files", () -> openFiles());
        tile(three, "🎙", "Voice", () -> voiceControl());
        page.addView(three);

        scroll.addView(page);
        stack.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.addView(stack, new LinearLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    void tile(LinearLayout line, String icon, String name, Runnable action) {
        TextView t = text(icon + "\n" + name, 15, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = shape(card, 24);
        d.setStroke(dp(1), 0xFF26262D);
        t.setBackground(d);
        tap(t, action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(104), 1);
        p.setMargins(dp(5), dp(5), dp(5), dp(5));
        line.addView(t, p);
        enter(t);
    }

    void autopilot(String goal) {
        if (goal.trim().isEmpty()) {
            Toast.makeText(this, "Pehle kaam likhiye", Toast.LENGTH_SHORT).show();
            return;
        }
        Sky.pending = goal.trim();
        finish();
    }

    void button(LinearLayout line, String label, Runnable action) {
        TextView t = text(label, 14, Color.WHITE);
        t.setPadding(dp(10), dp(12), dp(10), dp(12));
        tap(t, action);
        line.addView(t);
    }

    void openBrowser() {
        inBrowser = true;
        root.removeAllViews();

        LinearLayout layout = column();
        layout.setPadding(dp(6), dp(6), dp(6), dp(6));

        LinearLayout top = row();
        button(top, "⌂", () -> home());

        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(0xFF6B6B75);
        address.setHint("Search or enter website");
        address.setTextSize(14);
        address.setPadding(dp(12), 0, dp(12), 0);
        address.setBackground(shape(0xFF111114, 22));
        address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v, id, e) -> {
            loadAddress();
            return true;
        });
        top.addView(address, new LinearLayout.LayoutParams(0, dp(46), 1));
        button(top, "GO", () -> loadAddress());
        layout.addView(top);

        LinearLayout controls = row();
        button(controls, "◀", () -> { if (browser.canGoBack()) browser.goBack(); });
        button(controls, "▶", () -> { if (browser.canGoForward()) browser.goForward(); });
        button(controls, "⟳", () -> browser.reload());
        button(controls, "+ Tab", () -> createTab(START));
        button(controls, "✕ Tab", () -> closeTab());
        button(controls, "Tabs", () -> showTabs());
        layout.addView(controls);

        content = new FrameLayout(this);
        layout.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(layout, new LinearLayout.LayoutParams(-1, -1));
        order = 0;
        enter(layout);

        if (tabs.isEmpty()) createTab(START);
        else showTab(currentTab);
    }

    void showTab(int i) {
        currentTab = i;
        browser = tabs.get(i);
        if (browser.getParent() != null)
            ((ViewGroup) browser.getParent()).removeView(browser);
        content.removeAllViews();
        content.addView(browser, new FrameLayout.LayoutParams(-1, -1));
        address.setText(browser.getUrl());
    }

    void createTab(String url) {
        if (tabs.size() >= 6) {
            Toast.makeText(this, "Maximum 6 tabs allowed", Toast.LENGTH_SHORT).show();
            return;
        }
        WebView w = new WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String u) {
                if (v == browser && !address.hasFocus()) address.setText(u);
            }
        });
        tabs.add(w);
        showTab(tabs.size() - 1);
        w.loadUrl(url);
        address.setText(url);
    }

    void closeTab() {
        if (tabs.size() <= 1) {
            browser.loadUrl(START);
            return;
        }
        WebView w = tabs.remove(currentTab);
        content.removeAllViews();
        w.destroy();
        showTab(Math.max(0, currentTab - 1));
    }

    void loadAddress() {
        String url = address.getText().toString().trim();
        if (url.isEmpty()) return;
        if (!url.contains(".") || url.contains(" ")) {
            url = START + "/?q=" + Uri.encode(url);
        } else if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        address.clearFocus();
        browser.loadUrl(url);
    }

    void showTabs() {
        String[] names = new String[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            String t = tabs.get(i).getTitle();
            names[i] = (i + 1) + ". " + (t == null || t.isEmpty() ? "Tab" : t);
        }
        new AlertDialog.Builder(this)
            .setTitle("M-AURA TABS")
            .setItems(names, (dialog, which) -> showTab(which))
            .setNegativeButton("Close", null)
            .show();
    }

    void openFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, 101);
    }

    void openDocuments() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, 102);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == 103) {
            ArrayList<String> r = data.getStringArrayListExtra(
                android.speech.RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) runVoice(r.get(0));
            return;
        }

        Uri uri = data.getData();
        if (uri != null) {
            Intent open = new Intent(Intent.ACTION_VIEW);
            open.setDataAndType(uri, getContentResolver().getType(uri));
            open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(open);
            } catch (Exception e) {
                Toast.makeText(this, "No compatible app found", Toast.LENGTH_SHORT).show();
            }
        }
    }

    boolean has(String s, String... words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }

    void runVoice(String said) {
        Toast.makeText(this, "Suna: " + said, Toast.LENGTH_LONG).show();
        String c = java.text.Normalizer.normalize(said.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
            .replace(String.valueOf((char) 0x093c), "").replace('ऍ', 'ए').replaceAll("[ .]", "");
        // Long sentences are tasks for Autopilot; short ones are Workspace commands.
        boolean shortCmd = said.trim().split("\\s+").length <= 3;
        if (shortCmd && has(c, "pdf", "पीडीएफ", "पीएफ", "pf", "document", "डॉक्यूमेंट")) openDocuments();
        else if (shortCmd && has(c, "file", "फाइल")) openFiles();
        else if (shortCmd && has(c, "browser", "ब्राउजर", "tab", "टैब")) openBrowser();
        else if (shortCmd && has(c, "appmaker", "ऐपमेकर", "एपमेकर")) startActivity(new Intent(this, AppMaker.class));
        else autopilot(said);
    }

    void voiceControl() {
        Intent intent = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
            android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        try {
            startActivityForResult(intent, 103);
        } catch (Exception e) {
            Toast.makeText(this, "Voice service unavailable", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (!inBrowser) {
            finish();
        } else if (browser != null && browser.canGoBack()) {
            browser.goBack();
        } else {
            home();
        }
    }

    @Override
    protected void onDestroy() {
        for (WebView web : tabs) {
            web.destroy();
        }
        tabs.clear();
        super.onDestroy();
    }
}
