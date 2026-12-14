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
    // WordPress.com REST endpoint; the standard wp-json endpoint is used as a fallback.
    private static final String API = "https://public-api.wordpress.com/rest/v1.1/sites/fitechng.wordpress.com/posts/?number=30";
    private static final String FALLBACK_API = SITE + "/wp-json/wp/v2/posts?per_page=30&_embed";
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
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(18, 12, 18, 12);
        header.setBackgroundColor(Color.WHITE);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.fitech_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(54, 54);
        logoParams.rightMargin = 12;
        header.addView(logo, logoParams);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.addView(text("FITECH NIG LTD", 19, NAVY, true));
        TextView tagline = text("Smart Technology. Reliable Solutions.", 11, Color.rgb(68, 133, 83), false);
        tagline.setPadding(0, 3, 0, 0);
        brand.addView(tagline);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(header);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(8, 3, 8, 3);
        nav.setBackgroundColor(NAVY);
        navButton(nav, "Home", this::showHome);
        navButton(nav, "Website", this::showWebsite);
        navButton(nav, "About", this::showAbout);
        navButton(nav, "Contact", this::showContact);
        root.addView(nav, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 18, 16, 24);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void navButton(LinearLayout bar, String name, Runnable action) {
        TextView b = text(name, 13, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(8, 13, 8, 13);
        b.setOnClickListener(v -> action.run());
        bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void showHome() {
        frame("Technology articles, ideas and insights");
        content.addView(text("Explore Fitech Insights", 22, NAVY, true));
        TextView intro = text("Practical ideas on technology, cybersecurity, artificial intelligence and digital solutions.", 14, Color.DKGRAY, false);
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
        refresh.setOnClickListener(v -> loadPosts());
        row.addView(refresh);
        content.addView(row);

        loadingMessage = text(posts.isEmpty() ? "Connecting to Fitech Blog…" : "", 14, Color.DKGRAY, false);
        loadingMessage.setPadding(0, 16, 0, 10);
        content.addView(loadingMessage);
        if (posts.isEmpty()) loadPosts(); else renderPosts();
    }

    private String request(String address) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestMethod("GET");
            c.setConnectTimeout(20000);
            c.setReadTimeout(20000);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) FitechBlog/1.1");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            BufferedReader reader = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            return body.toString();
        } finally {
            c.disconnect();
        }
    }

    private ArrayList<JSONObject> parsePosts(String body) throws Exception {
        ArrayList<JSONObject> result = new ArrayList<>();
        Object rootJson = new org.json.JSONTokener(body).nextValue();
        JSONArray list;
        boolean wpCom = false;
        if (rootJson instanceof JSONArray) {
            list = (JSONArray) rootJson;
        } else {
            JSONObject object = (JSONObject) rootJson;
            list = object.optJSONArray("posts");
            wpCom = true;
            if (list == null) throw new Exception("WordPress response did not contain posts");
        }
        for (int i = 0; i < list.length(); i++) {
            JSONObject raw = list.getJSONObject(i);
            JSONObject post = new JSONObject();
            if (wpCom) {
                post.put("titleText", raw.optString("title", "Untitled article"));
                post.put("excerptText", raw.optString("excerpt", ""));
                post.put("articleUrl", raw.optString("URL", SITE));
                post.put("dateText", raw.optString("date", ""));
                post.put("imageUrl", raw.optString("featured_image", ""));
                JSONObject cats = raw.optJSONObject("categories");
                String categoryNames = cats == null ? "" : cats.toString();
                post.put("categoryText", categoryNames);
            } else {
                post.put("titleText", clean(raw.optJSONObject("title"), "rendered"));
                post.put("excerptText", clean(raw.optJSONObject("excerpt"), "rendered"));
                post.put("articleUrl", raw.optString("link", SITE));
                post.put("dateText", raw.optString("date", ""));
                JSONObject embedded = raw.optJSONObject("_embedded");
                String image = "";
                if (embedded != null) {
                    JSONArray media = embedded.optJSONArray("wp:featuredmedia");
                    if (media != null && media.length() > 0) image = media.getJSONObject(0).optString("source_url", "");
                }
                post.put("imageUrl", image);
                post.put("categoryText", raw.optString("categories", ""));
            }
            result.add(post);
        }
        return result;
    }

    private void loadPosts() {
        if (loadingMessage != null) loadingMessage.setText("Connecting to Fitech Blog…");
        worker.execute(() -> {
            try {
                String body;
                ArrayList<JSONObject> fresh;
                try {
                    body = request(API);
                    fresh = parsePosts(body);
                } catch (Exception firstError) {
                    body = request(FALLBACK_API);
                    fresh = parsePosts(body);
                }
                final ArrayList<JSONObject> loadedPosts = fresh;
                runOnUiThread(() -> {
                    posts.clear();
                    posts.addAll(loadedPosts);
                    if (loadingMessage != null) renderPosts();
                });
            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (loadingMessage != null) {
                        loadingMessage.setText("We couldn't connect to the blog right now. Tap Refresh to try again, or open Website.");
                    }
                });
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
            String title = post.optString("titleText", "Untitled article");
            String excerpt = post.optString("excerptText", "");
            String category = post.optString("categoryText", "");
            String combined = (title + " " + excerpt + " " + category).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !combined.contains(query)) continue;
            if (!activeFilter.equals("All") && !combined.contains(activeFilter.toLowerCase(Locale.ROOT))) continue;
            addPostCard(post, title, excerpt);
            shown++;
        }
        if (shown == 0) {
            TextView empty = text(posts.isEmpty() ? "No published posts were returned. Please use Refresh to retry." : "No matching articles. Try another search or category.", 14, Color.DKGRAY, false);
            empty.setPadding(0, 18, 0, 10);
            content.addView(empty);
        }
    }

    private String clean(JSONObject object, String key) {
        if (object == null) return "";
        return android.text.Html.fromHtml(object.optString(key, ""), android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }

    private String plain(String value) {
        return android.text.Html.fromHtml(value == null ? "" : value, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }

    private void addPostCard(JSONObject post, String title, String excerpt) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 15, 16, 15);
        card.setBackground(rounded(Color.WHITE, 18));
        card.setElevation(2);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = 12;
        String date = post.optString("dateText", "");
        if (date.length() >= 10) date = date.substring(0, 10);
        if (!date.isEmpty()) {
            TextView dateView = text(date, 11, BLUE, true);
            dateView.setPadding(0, 0, 0, 6);
            card.addView(dateView);
        }
        TextView heading = text(plain(title), 17, NAVY, true);
        TextView summary = text(plain(excerpt), 13, Color.DKGRAY, false);
        summary.setMaxLines(4);
        summary.setPadding(0, 8, 0, 10);
        TextView read = text("READ ARTICLE  →", 12, BLUE, true);
        card.addView(heading);
        if (!excerpt.trim().isEmpty()) card.addView(summary);
        card.addView(read);
        card.setOnClickListener(v -> openArticle(post.optString("articleUrl", SITE)));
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