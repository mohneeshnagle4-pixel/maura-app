package com.montyaura.maura;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;

public class Workspace extends Activity {

    static final String START = "https://duckduckgo.com";
    int bg = Color.rgb(5, 12, 18);
    int card = Color.rgb(14, 29, 39);
    int teal = Color.rgb(0, 214, 190);
    int amber = Color.rgb(255, 176, 46);

    LinearLayout root;
    FrameLayout content;
    WebView browser;
    EditText address;
    ArrayList<WebView> tabs = new ArrayList<>();
    int currentTab = 0;
    boolean inBrowser = false;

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

    void home() {
        inBrowser = false;
        root = column();
        root.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = column();
        page.setPadding(dp(18), dp(22), dp(18), dp(18));

        TextView brand = text("M-AURA", 32, teal);
        brand.setTypeface(null, Typeface.BOLD);
        page.addView(brand);
        page.addView(text("MONTY AURA  •  WORKSPACE", 11, 0xFF7FA3A8));

        LinearLayout pilot = column();
        pilot.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable hero = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF0E3B43, 0xFF2A1E3F});
        hero.setCornerRadius(dp(28));
        hero.setStroke(dp(1), teal);
        pilot.setBackground(hero);

        TextView title = text("✦ AUTOPILOT", 18, amber);
        title.setTypeface(null, Typeface.BOLD);
        pilot.addView(title);
        pilot.addView(text("Kaam likhiye, Sky browser mein karega", 12, 0xFFB9D3D6));

        EditText goal = new EditText(this);
        goal.setHint("Jaise: YouTube par lofi song chalao");
        goal.setTextColor(Color.WHITE);
        goal.setHintTextColor(0xFF6F9096);
        goal.setTextSize(15);
        goal.setMinLines(2);
        goal.setGravity(Gravity.TOP);
        goal.setPadding(dp(14), dp(10), dp(14), dp(10));
        goal.setBackground(shape(bg, 16));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.setMargins(0, dp(12), 0, dp(10));
        pilot.addView(goal, gp);

        TextView start = text("▶  START", 15, bg);
        start.setTypeface(null, Typeface.BOLD);
        start.setGravity(Gravity.CENTER);
        start.setBackground(shape(amber, 16));
        start.setOnClickListener(v -> autopilot(goal.getText().toString()));
        pilot.addView(start, new LinearLayout.LayoutParams(-1, dp(48)));

        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
        pp.setMargins(0, dp(18), 0, dp(12));
        page.addView(pilot, pp);

        LinearLayout ai = row();
        tile(ai, "✦", "AI Assistant: PDF, code, document",
            () -> startActivity(new Intent(this, Assistant.class)));
        page.addView(ai);
        LinearLayout one = row();
        tile(one, "🌐", "Browser", () -> openBrowser());
        tile(one, "📁", "Files", () -> openFiles());
        page.addView(one);
        LinearLayout two = row();
        tile(two, "📄", "PDF", () -> openDocuments());
        tile(two, "🎙", "Voice", () -> voiceControl());
        page.addView(two);

        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    void tile(LinearLayout line, String icon, String name, Runnable action) {
        TextView t = text(icon + "\n" + name, 16, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(card, 24));
        t.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(100), 1);
        p.setMargins(dp(5), dp(5), dp(5), dp(5));
        line.addView(t, p);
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
        t.setOnClickListener(v -> action.run());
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
        address.setHintTextColor(0xFF6F9096);
        address.setHint("Search or enter website");
        address.setTextSize(14);
        address.setPadding(dp(12), 0, dp(12), 0);
        address.setBackground(shape(card, 16));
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
