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

    int bg = Color.rgb(8, 10, 22);
    int card = Color.rgb(19, 23, 43);
    int blue = Color.rgb(40, 120, 255);
    int purple = Color.rgb(145, 75, 255);

    LinearLayout root;
    FrameLayout content;
    WebView browser;
    EditText address;
    ArrayList<WebView> tabs = new ArrayList<>();
    int currentTab = 0;
    boolean inBrowser = false;

    TextView status;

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
        d.setCornerRadius(radius);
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
        root.setPadding(18, 20, 18, 15);
        root.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = column();

        TextView brand = text("MONTY AURA", 25, Color.WHITE);
        brand.setTypeface(null, Typeface.BOLD);
        page.addView(brand);

        TextView subtitle = text(
            "WORKSPACE  •  YOUR AI ENVIRONMENT",
            11, 0xFF8EA7D8
        );
        page.addView(subtitle);

        TextView line = text(
            "━━━━━━━━━━━━━━━━━━━━━━━━━━",
            13, blue
        );
        page.addView(line);

        TextView heading = text("Your Workspace", 23, Color.WHITE);
        heading.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams hp =
            new LinearLayout.LayoutParams(-1, -2);
        page.addView(heading, hp);

        status = text("● SYSTEM READY", 12, 0xFF50E6B0);
        page.addView(status);

        addSection(page, "INTERNET & BROWSER");

        addCard(page, "🌐", "M-AURA BROWSER",
            "Browse websites inside M-AURA",
            () -> openBrowser());

        addCard(page, "▣", "MULTIPLE TABS",
            "Manage your browser tabs",
            () -> openBrowser());

        addSection(page, "FILES & DOCUMENTS");

        addCard(page, "📁", "FILE MANAGER",
            "Open and select your files",
            () -> openFiles());

        addCard(page, "📄", "PDF & DOCUMENTS",
            "Select and open PDF documents",
            () -> openDocuments());

        addSection(page, "ARTIFICIAL INTELLIGENCE");

        addCard(page, "✦", "AI WORKSPACE",
            "Your intelligent work environment",
            () -> aiWorkspace());

        addCard(page, "🎙", "VOICE CONTROL",
            "Control Workspace using voice",
            () -> voiceControl());

        TextView footer = text(
            "M-AURA  •  PRODUCED BY MONTY",
            11, 0xFF7284AD
        );
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp =
            new LinearLayout.LayoutParams(-1, dp(60));
        page.addView(footer, fp);

        scroll.addView(page);
        root.addView(scroll,
            new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(root);
    }

    void addSection(LinearLayout page, String title) {
        TextView t = text(title, 12, 0xFF779CFF);
        t.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(44));

        page.addView(t, p);
    }

    void addCard(LinearLayout page, String icon,
                 String title, String description,
                 Runnable action) {

        LinearLayout box = row();
        box.setPadding(15, 12, 12, 12);
        box.setBackground(shape(card, 22));

        LinearLayout.LayoutParams bp =
            new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, 0, 0, dp(10));

        TextView symbol = text(icon, 27, Color.WHITE);
        symbol.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams ip =
            new LinearLayout.LayoutParams(dp(48), -2);
        box.addView(symbol, ip);

        LinearLayout details = column();

        TextView name = text(title, 14, Color.WHITE);
        name.setTypeface(null, Typeface.BOLD);

        TextView desc = text(description, 11, 0xFF9AAACB);

        details.addView(name);
        details.addView(desc);

        box.addView(details,
            new LinearLayout.LayoutParams(0, -2, 1));

        TextView arrow = text("›", 28, blue);
        box.addView(arrow);

        box.setOnClickListener(v -> action.run());

        page.addView(box, bp);
    }

    void openBrowser() {
        inBrowser = true;
        root.removeAllViews();

        LinearLayout layout = column();
        layout.setPadding(10, 10, 10, 10);
        layout.setBackgroundColor(bg);

        LinearLayout top = row();

        TextView back = text("‹", 30, Color.WHITE);
        top.addView(back,
            new LinearLayout.LayoutParams(dp(45), dp(48)));

        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(0xFF8291B0);
        address.setHint("Search or enter website");
        address.setTextSize(14);
        address.setPadding(12, 0, 12, 0);
        address.setBackground(shape(card, 15));

        top.addView(address,
            new LinearLayout.LayoutParams(0, dp(48), 1));

        TextView go = text("GO", 14, 0xFF75A9FF);
        go.setPadding(12, 0, 8, 0);
        top.addView(go);

        layout.addView(top);

        LinearLayout controls = row();

        TextView newTab = text("+ New Tab", 13, Color.WHITE);
        newTab.setPadding(12, 15, 12, 15);

        TextView tabsButton = text("Tabs", 13, Color.WHITE);
        tabsButton.setPadding(12, 15, 12, 15);

        controls.addView(newTab);
        controls.addView(tabsButton);

        layout.addView(controls);

        content = new FrameLayout(this);
        layout.addView(content,
            new LinearLayout.LayoutParams(-1, 0, 1));

        root.addView(layout,
            new LinearLayout.LayoutParams(-1, -1));

        newTab.setOnClickListener(v -> createTab(
            "https://example.com"));

        tabsButton.setOnClickListener(v -> showTabs());

        go.setOnClickListener(v -> loadAddress());

        back.setOnClickListener(v -> home());

        if (tabs.isEmpty()) createTab("https://example.com");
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
            Toast.makeText(this,
                "Maximum 6 tabs allowed",
                Toast.LENGTH_SHORT).show();
            return;
        }

        browser = new WebView(this);
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);

        browser.setWebViewClient(new WebViewClient());

        tabs.add(browser);
        currentTab = tabs.size() - 1;

        content.removeAllViews();
        content.addView(browser,
            new FrameLayout.LayoutParams(-1, -1));

        browser.loadUrl(url);
        address.setText(url);
    }

    void loadAddress() {
        String url = address.getText().toString().trim();

        if (url.isEmpty()) return;

        if (!url.contains(".") || url.contains(" ")) {
            url = "https://www.google.com/search?q="
                + Uri.encode(url);
        } else if (!url.startsWith("http://")
                && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        browser.loadUrl(url);
    }

    void showTabs() {
        String[] names = new String[tabs.size()];

        for (int i = 0; i < tabs.size(); i++) {
            names[i] = "Tab " + (i + 1);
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
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 103) {
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> r = data.getStringArrayListExtra(
                    android.speech.RecognizerIntent.EXTRA_RESULTS);
                if (r != null && !r.isEmpty()) runVoice(android.text.TextUtils.join(" ", r));
            }
            return;
        }

        if (resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();

            if (uri != null) {
                Intent open = new Intent(Intent.ACTION_VIEW);
                open.setDataAndType(uri, getContentResolver().getType(uri));
                open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                try {
                    startActivity(open);
                } catch (Exception e) {
                    Toast.makeText(this,
                        "No compatible app found",
                        Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    boolean has(String s, String... words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }

    void runVoice(String said) {
        Toast.makeText(this, "Suna: " + said, Toast.LENGTH_LONG).show(); String c = java.text.Normalizer.normalize(said.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD).replace(String.valueOf((char) 0x093c), "").replace('ऍ', 'ए').replaceAll("[ .]", "");
        if (has(c, "pdf", "पीडीएफ", "पीएफ", "pf", "document", "डॉक्यूमेंट")) openDocuments();
        else if (has(c, "file", "फाइल", "फ़ाइल")) openFiles();
        else if (has(c, "browser", "ब्राउज़र", "ब्राउजर", "tab", "टैब")) openBrowser();
        else Toast.makeText(this, "Samajh nahi aaya: " + said,
            Toast.LENGTH_LONG).show();
    }

    void aiWorkspace() {
        new AlertDialog.Builder(this)
            .setTitle("M-AURA AI WORKSPACE")
            .setMessage(
                "AI Workspace module is ready for integration.\n\n"
                + "Next stage: Connect TALK CLOUD and ACTION CLOUD."
            )
            .setPositiveButton("OK", null)
            .show();
    }

    void voiceControl() {
        Intent intent = new Intent(
            android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);

        intent.putExtra(
            android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);

        intent.putExtra(
            android.speech.RecognizerIntent.EXTRA_LANGUAGE,
            "hi-IN");

        try {
            startActivityForResult(intent, 103);
        } catch (Exception e) {
            Toast.makeText(this,
                "Voice service unavailable",
                Toast.LENGTH_SHORT).show();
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
