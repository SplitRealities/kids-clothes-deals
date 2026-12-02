package com.splitrealities.kidsclothesdeals;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

/** Shows the bundled deal page. The page downloads the latest deals.json from GitHub
 *  each time it opens and keeps the last list (and the watchlist) in local storage for offline use.
 *  Product photos are downloaded by the app itself, like a normal phone browser would (some store image
 *  servers refuse requests that come from inside an app's web view), and cached on the phone. */
public class MainActivity extends Activity {
    private WebView web;
    private static final String BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";
    private static final String[] PROXY_HOSTS = { "hannaandersson.com" };
    private static final long CACHE_MAX_AGE_MS = 14L * 24 * 60 * 60 * 1000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setSupportMultipleWindows(false);
        s.setUserAgentString(BROWSER_UA);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                String scheme = u.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                    return true; // store links open in the browser or store app
                }
                return false;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                if (!isImageRequest(req)) return null;
                return loadImage(stripMarker(req.getUrl().toString()));
            }
        });
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html");
    }

    private static String stripMarker(String url) {
        return url.replaceAll("([?&])kcdp=1(&|$)", "$1").replaceAll("[?&]$", "");
    }

    private static boolean isImageRequest(WebResourceRequest req) {
        if (!"GET".equalsIgnoreCase(req.getMethod())) return false;
        Uri u = req.getUrl();
        if (!"https".equals(u.getScheme())) return false;
        // The page asks for the app's own downloader by adding kcdp=1 when a normal load has failed.
        if ("1".equals(u.getQueryParameter("kcdp"))) return true;
        // Image servers known to refuse in-app requests start with the app's own downloader.
        String host = u.getHost() == null ? "" : u.getHost();
        for (String h : PROXY_HOSTS) if (host.equals(h) || host.endsWith("." + h)) return true;
        return false;
    }

    private WebResourceResponse loadImage(String url) {
        WebResourceResponse r = fetchImage(url);
        if (r == null) r = fetchImage(url); // one retry for a slow or dropped connection
        if (r != null) return r;
        File f = new File(getCacheDir(), "img-" + sha1(url));
        return stale(f, new File(getCacheDir(), "img-" + sha1(url) + ".type"));
    }

    private WebResourceResponse fetchImage(String url) {
        File f = new File(getCacheDir(), "img-" + sha1(url));
        File meta = new File(getCacheDir(), "img-" + sha1(url) + ".type");
        try {
            if (f.exists() && f.length() > 0 && System.currentTimeMillis() - f.lastModified() < CACHE_MAX_AGE_MS) {
                return respond(readType(meta), new FileInputStream(f));
            }
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(8000);
            c.setReadTimeout(12000);
            c.setRequestProperty("User-Agent", BROWSER_UA);
            c.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8");
            c.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) { c.disconnect(); return null; }
            String type = c.getContentType();
            if (type == null || !type.startsWith("image/")) type = "image/jpeg";
            type = type.split(";")[0].trim();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] b = new byte[16384]; int n;
                while ((n = in.read(b)) > 0) buf.write(b, 0, n);
            }
            c.disconnect();
            byte[] data = buf.toByteArray();
            try (FileOutputStream out = new FileOutputStream(f)) { out.write(data); }
            try (FileOutputStream out = new FileOutputStream(meta)) { out.write(type.getBytes("UTF-8")); }
            return respond(type, new ByteArrayInputStream(data));
        } catch (Exception e) {
            return null; // caller retries once, then falls back to an older cached copy if there is one
        }
    }

    private WebResourceResponse stale(File f, File meta) {
        try {
            if (f.exists() && f.length() > 0) return respond(readType(meta), new FileInputStream(f));
        } catch (Exception ignored) { }
        WebResourceResponse r = new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
        r.setStatusCodeAndReasonPhrase(404, "Not Found"); // lets the page show its placeholder icon
        return r;
    }

    private static WebResourceResponse respond(String type, InputStream in) {
        WebResourceResponse r = new WebResourceResponse(type, null, in);
        Map<String, String> h = new HashMap<>();
        h.put("Access-Control-Allow-Origin", "*");
        h.put("Cache-Control", "max-age=86400");
        r.setResponseHeaders(h);
        return r;
    }

    private static String readType(File meta) {
        try (FileInputStream in = new FileInputStream(meta)) {
            byte[] b = new byte[64]; int n = in.read(b);
            return n > 0 ? new String(b, 0, n, "UTF-8") : "image/jpeg";
        } catch (Exception e) { return "image/jpeg"; }
    }

    private static String sha1(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) { return Integer.toHexString(s.hashCode()); }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }

    @Override
    public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
