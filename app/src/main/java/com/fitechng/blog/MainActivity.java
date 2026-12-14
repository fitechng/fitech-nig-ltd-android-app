package com.fitechng.blog;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String SITE = "https://fitechng.wordpress.com";
    private static final String API = SITE + "/wp-json/wp/v2/posts?per_page=30&_embed";
    private static final int NAVY = Color.rgb(11, 31, 58);
    private static final int BLUE = Color.rgb(23, 105, 210);
    private static final int GREEN = Color.rgb(170, 220, 120);
    private static final int BG = Color.rgb(245, 248, 252);
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ArrayList<JSONObject> posts = new ArrayList<>();
    private LinearLayout root, content;
    private EditText searchBox;
    private TextView loadingMessage;
    private String activeFilter = "All";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showHome();
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private void frame(String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(20, 17, 20, 17);
        header.setBackgroundColor(NAVY);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.fitech_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(64, 64);
        logoParams.gravity = Gravity.CENTER_HORIZONTAL;
        logoParams.bottomMargin = 8;
        header.addView(logo, logoParams);
        header.addView(text("FITECH NIG LTD", 21, Color.WHITE, true));
        TextView tagline = text("Smart Technology. Reliable Solutions. Better Business.", 11, GREEN, false);
        tagline.setPadding(0, 4, 0, 0);
        header.addView(tagline);
        TextView sub = text(subtitle, 13, Color.WHITE, false);
        sub.setPadding(0, 9, 0, 0);
        header.addView(sub);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 16, 16, 20);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setBackgroundColor(Color.WHITE);
        nav.setElevation(8);
        navButton(nav, "Home", this::showHome);
        navButton(nav, "Website", this::showWebsite);
        navButton(nav, "About", this::showAbout);
        navButton(nav, "Contact", this::showContact);
        root.addView(nav);
    }

    private void navButton(LinearLayout bar, String name, Runnable action) {
        TextView b = text(name, 12, BLUE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(3, 16, 3, 16);
        b.setOnClickListener(v -> action.run());
        bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void showHome() {
        frame("Technology articles, ideas and insights");
        content.addView(text("Explore Fitech Insights", 22, NAVY, true));
        TextView intro = text("Read practical ideas on technology, cybersecurity, artificial intelligence and digital solutions.", 14, Color.DKGRAY, false);
        intro.setPadding(0, 6, 0, 14);
        content.addView(intro);

        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setHint("Search articles...");
        searchBox.setPadding(14, 8, 14, 8);
        searchBox.setBackground(rounded(Color.WHITE, 18));
        searchBox.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        content.addView(searchBox, new LinearLayout.LayoutParams(-1, 50));
        searchBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { renderPosts(); }
            public void afterTextChanged(android.text.Editable e) {}
        });

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setPadding(0, 12, 0, 12);
        String[] topics = {"All", "AI", "Cybersecurity", "Technology"};
        for (String topic : topics) {
            TextView chip = text(topic, 12, NAVY, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(13, 9, 13, 9);
            chip.setBackground(rounded(topic.equals(activeFilter) ? GREEN : Color.WHITE, 30));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = 7;
            chip.setOnClickListener(v -> { activeFilter = topic; showHome(); });
            filters.addView(chip, cp);
        }
        content.addView(filters);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text("Latest articles", 18, NAVY, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = text("↻ Refresh", 13, BLUE, true);
        refresh.setOnClickListener(v -> loadPosts(true));
        row.addView(refresh);
        content.addView(row);

        loadingMessage = text("Loading articles from WordPress…", 14, Color.DKGRAY, false);
        loadingMessage.setPadding(0, 16, 0, 10);
        content.addView(loadingMessage);
        if (posts.isEmpty()) loadPosts(false); else renderPosts();
    }

    private void loadPosts(boolean force) {
        if (loadingMessage != null) loadingMessage.setText("Loading articles from WordPress…");
        worker.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(API).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("User-Agent", "FitechBlogAndroid/1.0");
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new Exception("WordPress returned HTTP " + code);
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONArray array = new JSONArray(body.toString());
                ArrayList<JSONObject> fresh = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) fresh.add(array.getJSONObject(i));
                runOnUiThread(() -> {
                    posts.clear();
                    posts.addAll(fresh);
                    if (loadingMessage != null) renderPosts();
                });
            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (loadingMessage != null) loadingMessage.setText("We couldn't load the articles. Please check your internet connection or use the Website tab.");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void renderPosts() {
        if (content == null || loadingMessage == null) return;
        content.removeView(loadingMessage);
        int firstCard = 5;
        while (content.getChildCount() > firstCard) content.removeViewAt(firstCard);
        String query = searchBox == null ? "" : searchBox.getText().toString().trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (JSONObject post : posts) {
            String title = clean(post.optJSONObject("title"), "rendered");
            String excerpt = clean(post.optJSONObject("excerpt"), "rendered");
            String combined = (title + " " + excerpt).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !combined.contains(query)) continue;
            if (!activeFilter.equals("All") && !combined.contains(activeFilter.toLowerCase(Locale.ROOT))) continue;
            addPostCard(post, title, excerpt);
            shown++;
        }
        if (shown == 0) {
            TextView empty = text(posts.isEmpty() ? "No published posts were returned by the WordPress site yet." : "No matching articles. Try another search.", 14, Color.DKGRAY, false);
            empty.setPadding(0, 18, 0, 10);
            content.addView(empty);
        }
    }

    private String clean(JSONObject object, String key) {
        if (object == null) return "";
        return android.text.Html.fromHtml(object.optString(key, ""), android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }

    private void addPostCard(JSONObject post, String title, String excerpt) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 15, 16, 15);
        card.setBackground(rounded(Color.WHITE, 18));
        card.setElevation(2);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = 12;
        TextView heading = text(title, 17, NAVY, true);
        TextView summary = text(excerpt, 13, Color.DKGRAY, false);
        summary.setMaxLines(3);
        summary.setPadding(0, 8, 0, 10);
        TextView read = text("READ ARTICLE  →", 12, BLUE, true);
        card.addView(heading);
        card.addView(summary);
        card.addView(read);
        card.setOnClickListener(v -> openArticle(post.optString("link", SITE)));
        content.addView(card, params);
    }

    private void openArticle(String url) {
        frame("Fitech blog article");
        WebView web = createWebView();
        content.addView(web, new LinearLayout.LayoutParams(-1, 650));
        web.loadUrl(url);
    }

    private WebView createWebView() {
        WebView web = new WebView(this);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        return web;
    }

    private void showWebsite() {
        frame("Explore our full website");
        WebView web = createWebView();
        content.addView(web, new LinearLayout.LayoutParams(-1, 700));
        web.loadUrl(SITE);
    }

    private void showAbout() {
        frame("About Fitech Nig Ltd");
        content.addView(text("Future Intelligent Technology", 21, NAVY, true));
        TextView body = text("Fitech Nig Ltd focuses on practical technology solutions, including computer programming, website development and networking. Our goal is to help people and organisations make effective use of technology.", 15, Color.DKGRAY, false);
        body.setPadding(0, 12, 0, 0);
        content.addView(body);
    }

    private void showContact() {
        frame("Get in touch");
        content.addView(text("Contact Fitech Nig Ltd", 21, NAVY, true));
        content.addView(text("Email: fitechbot1@gmail.com", 15, Color.DKGRAY, false));
        content.addView(text("Phone / WhatsApp: 08065271872", 15, Color.DKGRAY, false));
        Button email = new Button(this);
        email.setText("Send an email");
        email.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:fitechbot1@gmail.com"));
            if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
            else Toast.makeText(this, "No email app is available on this device.", Toast.LENGTH_SHORT).show();
        });
        content.addView(email);
        Button share = new Button(this);
        share.setText("Share Fitech website");
        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, "Visit Fitech Nig Ltd: " + SITE);
            startActivity(Intent.createChooser(intent, "Share Fitech"));
        });
        content.addView(share);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        worker.shutdownNow();
    }
}