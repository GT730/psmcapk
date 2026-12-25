package com.gt730.psmcpro;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.graphics.Color;
import android.view.Gravity;

import java.io.ByteArrayInputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String TAG = "PSMC-MAIN";
    private static final String BASE_ROUTE_PATH = "/";
    private WebView webView;
    private WebServer server;
    private final String[] baseURL = new String[1];

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        server = new WebServer(getApplicationContext());
        boolean started = server.start();
        if (!started || server.getPort() <= 0) {
            Log.e(TAG, "server failed to start, port=" + server.getPort());
            TextView err = new TextView(this);
            err.setText("本地服务启动失败\n请重新打开应用");
            err.setTextColor(Color.WHITE);
            err.setTextSize(18);
            err.setGravity(Gravity.CENTER);
            err.setBackgroundColor(Color.rgb(33, 33, 33));
            setContentView(err);
            return;
        }
        baseURL[0] = "http://127.0.0.1:" + server.getPort() + BASE_ROUTE_PATH;
        Log.i(TAG, "baseURL=" + baseURL[0]);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(true);
        if (Build.VERSION.SDK_INT >= 24) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        }
        CookieManager.getInstance().setAcceptCookie(true);

        webView.setBackgroundColor(0xFF212121);
        webView.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        webView.getSettings().setSupportMultipleWindows(true);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                // 兜底：网页若仍调用 window.open（GitHub/B站），从命中测试结果取真实链接交给系统浏览器。
                String url = null;
                WebView.HitTestResult hit = view.getHitTestResult();
                if (hit != null && hit.getType() == WebView.HitTestResult.SRC_ANCHOR_TYPE) {
                    url = hit.getExtra();
                }
                if (url != null && url.startsWith("http")) {
                    openInBrowser(url);
                }
                return true;
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectAndroidGuard(view);
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return null;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith(baseURL[0])) {
                    // 站内路由：交给 WebView 自身导航，避免重新加载打断 SPA。
                    if (!url.equals(view.getUrl())) {
                        view.loadUrl(url);
                    }
                    return true;
                }
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    // 所有站外链接（GitHub / 哔哩哔哩等）一律交给系统浏览器，不用 WebView 打开。
                    openInBrowser(url);
                    return true;
                }
                return true; // 其他自定义协议一律忽略，防止误跳
            }
        });

        Log.i(TAG, "loading " + baseURL[0]);
        webView.loadUrl(baseURL[0]);
    }

    private void injectAndroidGuard(final WebView view) {
        final String js = "if (window.__PSMC_ANDROID__) { } window.__PSMC_ANDROID__ = true;" +
                "if (window.__PSMC_ANDROID_LINKS__) { } window.__PSMC_ANDROID_LINKS__ = true;";
        view.evaluateJavascript(js, new ValueCallback<String>() {
            @Override public void onReceiveValue(String value) { }
        });
    }

    private void openInBrowser(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "no browser for " + url);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && server != null) {
            Log.i(TAG, "back -> moveTaskToBack");
            moveTaskToBack(true);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (server != null) {
            server.stop();
            server = null;
        }
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}