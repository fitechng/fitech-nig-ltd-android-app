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
    private static final int NAVY = Color.rgb(16, 22, 48);
    private static final int BLUE = Color.rgb(25, 150, 205);
    private static final int GREEN = Color.rgb(40, 190, 150);
    private static final int BG = Color.rgb(20, 27, 55);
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
        header.setPadding(18, 15, 18, 12);
        header.setBackgroundColor(BG);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.fitech_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(48, 48);
        lp.rightMargin = 12;
        header.addView(logo, lp);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.addView(text("FITECH", 22, Color.WHITE, true));
        brand.addView(text("Connecting Technology, Creating Possibilities", 9, GREEN, false));
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        TextView site = text("WEBSITE ↗", 10, Color.WHITE, true);
        site.setPadding(10, 9, 10, 9);
        site.setBackground(rounded(Color.rgb(42, 53, 86), 20));
        site.setOnClickListener(v -> showWebsite());
        header.addView(site);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 10, 16, 18);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        // Polished icon-led bottom navigation, following the supplied app concept.
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(5, 7, 5, 7);
        nav.setBackgroundColor(Color.rgb(13, 18, 40));
        navButton(nav, "⌂\nHome", this::showHome);
        navButton(nav, "▤\nArticles", this::showArticles);
        navButton(nav, "✦\nFitech AI", this::showAI);
        navButton(nav, "▣\nServices", this::showServices);
        navButton(nav, "◎\nAbout", this::showAbout);
        navButton(nav, "♙\nContact", this::showContact);
        root.addView(nav, new LinearLayout.LayoutParams(-1, -2));
    }

    private void navButton(LinearLayout bar, String name, Runnable action) {
        TextView b = text(name, 10, Color.rgb(190, 202, 222), true);
        b.setGravity(Gravity.CENTER);
        b.setLineSpacing(3, 1f);
        b.setPadding(2, 6, 2, 5);
        b.setOnClickListener(v -> action.run());
        bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void showHome() {
        frame("Fitech Insights");
        TextView searchLabel = text("Discover ideas shaping tomorrow", 23, Color.WHITE, true);
        content.addView(searchLabel);
        TextView intro = text("Technology, AI and cybersecurity insights from Fitech Nig Ltd.", 13, Color.rgb(190, 202, 222), false);
        intro.setPadding(0, 6, 0, 15);
        content.addView(intro);

        TextView aiCard = text("✦  MEET FITTECH AI  →\\nChat with Fitech’s intelligent assistant for technology guidance and service enquiries.", 14, Color.WHITE, true);
        aiCard.setLineSpacing(5, 1f);
        aiCard.setPadding(16, 16, 16, 16);
        aiCard.setBackground(rounded(Color.rgb(25, 105, 125), 18));
        aiCard.setOnClickListener(v -> showAI());
        LinearLayout.LayoutParams aiParams = new LinearLayout.LayoutParams(-1, -2);
        aiParams.bottomMargin = 16;
        content.addView(aiCard, aiParams);

        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setHint("⌕  Search AGI, ASI, blog...");
        searchBox.setTextColor(Color.WHITE);
        searchBox.setHintTextColor(Color.rgb(175, 185, 205));
        searchBox.setPadding(15, 8, 15, 8);
        searchBox.setBackground(rounded(Color.rgb(42, 51, 81), 25));
        searchBox.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        content.addView(searchBox, new LinearLayout.LayoutParams(-1, 48));
        searchBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { renderPosts(); }
            public void afterTextChanged(android.text.Editable e) {}
        });

        TextView featuredLabel = text("Featured", 19, Color.WHITE, true);
        featuredLabel.setPadding(0, 22, 0, 10);
        content.addView(featuredLabel);
        if (!posts.isEmpty()) addFeaturedCard(posts.get(0));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 20, 0, 10);
        row.addView(text("Latest articles", 18, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = text("↻ Refresh", 12, GREEN, true);
        refresh.setOnClickListener(v -> loadPosts());
        row.addView(refresh);
        content.addView(row);

        loadingMessage = text(posts.isEmpty() ? "Loading Fitech articles…" : "", 13, Color.rgb(190, 202, 222), false);
        loadingMessage.setPadding(0, 10, 0, 10);
        content.addView(loadingMessage);
        if (posts.isEmpty()) loadPosts(); else renderPosts();
    }

    private void showAI() {
        frame("Fitech AI Assistant");
        TextView heading = text("Meet Fitech AI", 24, Color.WHITE, true);
        content.addView(heading);
        TextView description = text("Your intelligent Fitech assistant for technology questions, service information and enquiries.", 13, Color.rgb(195, 207, 226), false);
        description.setPadding(0, 6, 0, 14);
        content.addView(description);
        WebView web = createWebView();
        web.setBackgroundColor(BG);
        content.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        web.loadUrl("https://fitech-ai.fitechbot1.workers.dev/");
    }

    private void showArticles() {
        showHome();
    }

    private void addFeaturedCard(JSONObject post) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(0, 0, 0, 12);
        card.setBackground(rounded(Color.rgb(35, 43, 72), 18));
        card.setClipToOutline(true);
        String imageUrl = post.optString("imageUrl", "");
        if (!imageUrl.isEmpty()) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(image, new LinearLayout.LayoutParams(-1, 175));
            loadImage(imageUrl, image);
        }
        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(14, 12, 14, 4);
        TextView tag = text("FEATURED", 10, GREEN, true);
        details.addView(tag);
        details.addView(text(plain(post.optString("titleText", "Featured article")), 18, Color.WHITE, true));
        TextView excerpt = text(plain(post.optString("excerptText", "")), 12, Color.rgb(205, 213, 228), false);
        excerpt.setMaxLines(3);
        excerpt.setPadding(0, 7, 0, 8);
        details.addView(excerpt);
        details.addView(text("READ ARTICLE  →", 11, GREEN, true));
        card.addView(details);
        card.setOnClickListener(v -> openArticle(post.optString("articleUrl", SITE)));
        content.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    private void loadImage(String address, ImageView target) {
        worker.execute(() -> {
            try {
                java.net.URL url = new java.net.URL(address);
                java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(connection.getInputStream());
                connection.disconnect();
                if (bitmap != null) runOnUiThread(() -> target.setImageBitmap(bitmap));
            } catch (Exception ignored) {}
        });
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
                    if (loadingMessage != null) showHome();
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
        int firstCard = posts.isEmpty() ? 5 : 6;
        while (content.getChildCount() > firstCard) content.removeViewAt(firstCard);
        String query = searchBox == null ? "" : searchBox.getText().toString().trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (int i = 0; i < posts.size(); i++) {
            JSONObject post = posts.get(i);
            if (i == 0 && query.isEmpty() && activeFilter.equals("All")) continue;
            String title = post.optString("titleText", "Untitled article");
            String excerpt = post.optString("excerptText", "");
            String category = post.optString("categoryText", "");
            String combined = (title + " " + excerpt + " " + category).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !combined.contains(query)) continue;
            if (!activeFilter.equals("All") && !combined.contains(activeFilter.toLowerCase(Locale.ROOT))) continue;
            addPostCard(post, title, excerpt);
            shown++;
        }
        if (shown == 0 && posts.isEmpty()) {
            TextView empty = text("No articles are available right now. Pull Refresh to try again.", 13, Color.rgb(190, 202, 222), false);
            empty.setPadding(0, 18, 0, 10);
            content.addView(empty);
        } else if (shown == 0) {
            TextView empty = text("No matching articles. Try another search.", 13, Color.rgb(190, 202, 222), false);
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
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setPadding(12, 12, 12, 12);
        card.setBackground(rounded(Color.rgb(35, 43, 72), 16));
        card.setClipToOutline(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = 11;
        String imageUrl = post.optString("imageUrl", "");
        if (!imageUrl.isEmpty()) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(image, new LinearLayout.LayoutParams(104, 92));
            loadImage(imageUrl, image);
        }
        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(imageUrl.isEmpty() ? 0 : 12, 0, 0, 0);
        TextView date = text(post.optString("dateText", "").length() >= 10 ? post.optString("dateText").substring(0,10) : "", 10, GREEN, true);
        details.addView(date);
        TextView heading = text(plain(title), 15, Color.WHITE, true);
        heading.setMaxLines(3);
        details.addView(heading);
        TextView summary = text(plain(excerpt), 11, Color.rgb(195, 205, 222), false);
        summary.setMaxLines(2);
        summary.setPadding(0, 5, 0, 5);
        if (!excerpt.trim().isEmpty()) details.addView(summary);
        details.addView(text("READ ARTICLE  →", 10, GREEN, true));
        card.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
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

    private void showServices() {
        frame("Services");
        content.addView(text("What We Offer", 25, Color.WHITE, true));
        TextView intro = text("End-to-end technology solutions for businesses and organisations.", 13, Color.rgb(185, 201, 224), false);
        intro.setPadding(0, 6, 0, 18);
        content.addView(intro);
        String[][] items = {
            {"▣", "Web Design", "Modern, responsive websites and digital platforms built for growth."},
            {"◉", "AI Solutions", "Practical AI integration, automation and data-driven solutions."},
            {"▤", "Networking", "Reliable network infrastructure, Wi-Fi and connectivity."},
            {"◈", "CCTV & Security", "Security installations and smart surveillance solutions."}
        };
        for (String[] item : items) {
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(15, 15, 15, 15);
            card.setBackground(rounded(Color.rgb(244, 247, 252), 16));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.bottomMargin = 12;
            TextView icon = text(item[0], 24, BLUE, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(rounded(Color.rgb(218, 241, 240), 40));
            card.addView(icon, new LinearLayout.LayoutParams(52, 52));
            LinearLayout words = new LinearLayout(this);
            words.setOrientation(LinearLayout.VERTICAL);
            words.setPadding(13, 0, 0, 0);
            words.addView(text(item[1], 16, NAVY, true));
            words.addView(text(item[2], 12, Color.DKGRAY, false));
            card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            content.addView(card, cp);
        }
        Button quote = new Button(this);
        quote.setText("Request a consultation  →");
        quote.setOnClickListener(v -> showContact());
        content.addView(quote);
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