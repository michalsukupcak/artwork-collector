package io.github.michalsukupcak.artworkcollector;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shows the live site full screen. The site's service worker keeps what was seen for offline use. */
public class MainActivity extends Activity {
    private static final String HOME = "https://michalsukupcak.github.io/artwork-collector/";
    private static final long REFRESH_AFTER_MS = 6 * 60 * 60 * 1000L;

    private WebView web;
    private View offline;
    private boolean failed;
    private long leftAt;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.background));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        web.setWebViewClient(new Client());

        offline = offlineView();
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getColor(R.color.background));
        root.addView(web);
        root.addView(offline);
        root.setOnApplyWindowInsetsListener((v, insets) -> pad(v, insets));
        setContentView(root);

        if (state == null || web.restoreState(state) == null) web.loadUrl(HOME);
    }

    /** Keeps the page clear of the system bars, the camera cutout and the keyboard. */
    @SuppressWarnings("deprecation")
    private static WindowInsets pad(View v, WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        }
        v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
        return insets.consumeSystemWindowInsets();
    }

    private View offlineView() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(getColor(R.color.background));
        int gap = Math.round(24 * getResources().getDisplayMetrics().density);
        box.setPadding(gap, gap, gap, gap);
        TextView text = new TextView(this);
        text.setText(R.string.offline);
        text.setTextColor(getColor(R.color.ink));
        text.setTextSize(16);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 0, 0, gap);
        Button retry = new Button(this);
        retry.setText(R.string.retry);
        retry.setOnClickListener(v -> reload());
        LinearLayout.LayoutParams wrap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        box.addView(text, new LinearLayout.LayoutParams(wrap));
        box.addView(retry, wrap);
        box.setVisibility(View.GONE);
        return box;
    }

    // targetSdk 36 would skip this; the manifest turns the old back handling on.
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    // Reset here and not in onPageStarted, which can come after the error it belongs to.
    private void reload() {
        failed = false;
        web.reload();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onStop() {
        super.onStop();
        leftAt = SystemClock.elapsedRealtime();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // The page reads the collection once, so pick up new works after a long break.
        if (leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > REFRESH_AFTER_MS) reload();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if (url.toString().startsWith(HOME)) return false;
            if ("https".equals(url.getScheme())) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE));
                } catch (ActivityNotFoundException e) {
                    // No browser installed: stay on the page.
                }
            }
            return true;
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame()) {
                failed = true;
                offline.setVisibility(View.VISIBLE);
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            if (!failed) offline.setVisibility(View.GONE);
        }
    }
}
