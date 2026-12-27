package in.theveter.deccancity;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.webkit.ConsoleMessage;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String ORIGIN = "https://" + HOST + "/assets/";
    private static final String GAME = ORIGIN + "game/index.html";
    private static final String LEGACY = "file:///android_asset/index.html";
    private static final String MIGRATE = ORIGIN + "migrate.html";
    private static final String KEY = "veter.deccancity13.checkpoint";
    private WebView game;
    private SharedPreferences preferences;
    private JSONObject legacySave;
    private int migrationPhase;
    private String launchMode = "compatible";
    private boolean destroyed;
    private static final String TAG = "DECCAN_BOOT";
    private int bootGeneration;
    private boolean lobbyReady, engineReady, engineLoading;
    private boolean recovering;
    private boolean previouslyInstalled() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.lastUpdateTime > info.firstInstallTime;
        } catch (Exception e) { return false; }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("jubilee", MODE_PRIVATE);
        // Paint the native screen first. No WebView or GL code runs on launch.
        showLauncher(null);
        immerse();
        Log.i(TAG, "Native launcher ready");
    }

    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }
    private Button launchButton(String label, String mode, int color) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        b.setMinHeight(dp(48));
        b.setOnClickListener(v -> startWebView(mode));
        return b;
    }
    private void showLauncher(String reason) {
        if (destroyed) return;
        closeWebView();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setBackgroundColor(0xff071621);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER);
        body.setPadding(dp(24),dp(12),dp(24),dp(12));
        scroll.addView(body, new ScrollView.LayoutParams(-1,-2));
        TextView title = text("DECCAN CITY", 30, 0xfff5c16c);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        body.addView(title);
        body.addView(text("Jubilee Edition · Android 43",14,0xffcfdee5));
        if (reason != null) {
            TextView note = text(reason,14,0xffffd49b);
            note.setPadding(0,dp(6),0,dp(6));
            body.addView(note,new LinearLayout.LayoutParams(-1,-2));
        } else {
            body.addView(text("Choose a graphics mode to start.",14,0xffcfdee5));
        }
        int width = Math.min(dp(376), Math.max(dp(250),getResources().getDisplayMetrics().widthPixels-dp(48)));
        body.addView(launchButton("Play · Compatibility 3D","compatible",0xff24655d),new LinearLayout.LayoutParams(width,dp(52)));
        body.addView(launchButton("Play · Standard 3D","standard",0xff33475c),new LinearLayout.LayoutParams(width,dp(52)));
        body.addView(launchButton("Play · Lightweight map","lite",0xff24655d),new LinearLayout.LayoutParams(width,dp(52)));
        body.addView(launchButton("Play · Safe 2D","safe",0xff33475c),new LinearLayout.LayoutParams(width,dp(52)));
        body.addView(text("Compatibility mode avoids WebGL. Your saved games are kept.",12,0xffa6bfca));
        setContentView(scroll);
    }

    private void startWebView(String mode) {
        if (destroyed) return;
        closeWebView();
        launchMode = mode;
        lobbyReady = false; engineReady = false; engineLoading = false;
        recovering = false;
        try {
            createWebView();
        } catch (RuntimeException | LinkageError e) {
            Log.e(TAG,"WebView initialization failed",e);
            showLauncher("Android WebView could not start. Update Android System WebView / Chrome, then retry. ("+e.getClass().getSimpleName()+")");
        }
    }

    private void createWebView() {
        final int generation = ++bootGeneration;
        game = new WebView(this);
        game.setBackgroundColor(0xff071621);
        if ("safe".equals(launchMode)) game.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        WebSettings settings = game.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportMultipleWindows(false);
        // All game files are compiled into the APK. A secure local origin permits
        // ES modules, textures, GLTF fetches and storage without remote access.
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
            .build();
        game.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (isLocal(uri)) {
                    WebResourceResponse response = loader.shouldInterceptRequest(uri);
                    if (response != null) {
                        // ES module imports reject a generic or incorrect MIME type.
                        String path = uri.getPath();
                        if (path.endsWith(".js") || path.endsWith(".mjs")) {
                            response.setMimeType("application/javascript"); response.setEncoding("UTF-8");
                        } else if (path.endsWith(".css")) {
                            response.setMimeType("text/css"); response.setEncoding("UTF-8");
                        } else if (path.endsWith(".html")) {
                            response.setMimeType("text/html"); response.setEncoding("UTF-8");
                        }
                        return response;
                    }
                    return blocked(404);
                }
                String scheme = uri.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) return blocked(403);
                return null;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isLocal(request.getUrl()) && !(migrationPhase == 1 && LEGACY.equals(request.getUrl().toString()));
            }
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (view != game) return;
                if (migrationPhase == 1 && LEGACY.equals(url)) readLegacy();
                else if (migrationPhase == 2 && MIGRATE.equals(url)) restoreLegacy();
            }
            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                Log.e(TAG,"WebView renderer stopped; crashed="+detail.didCrash());
                // A dead renderer cannot be reused. Return true so Android does
                // not terminate the Activity or the whole app.
                if (view != game) return true;
                String next = "standard".equals(launchMode) ? "compatible" : "safe";
                boolean last = "safe".equals(launchMode);
                disposeDead(view);
                showLauncher(last ? "The graphics process stopped. Update Android System WebView / Chrome and retry." :
                    "The graphics process stopped. Your saves are kept. Try "+("safe".equals(next)?"Safe 2D.":"Compatibility 3D."));
                return true;
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError error) {
                if (req.isForMainFrame() && (req.getUrl().toString().startsWith(GAME) || req.getUrl().toString().startsWith(ORIGIN+"game/lite.html"))) {
                    Log.e(TAG,"Game page error: "+error.getErrorCode());
                    recoverLater(view,"The local game could not load. Try Compatibility 3D or Safe 2D.");
                }
            }
        });
        game.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage message) {
                if ("DECCAN_LOBBY_READY".equals(message.message())) { lobbyReady = true; Log.i(TAG, "Game lobby ready: "+launchMode); }
                if ("DECCAN_ENGINE_LOADING".equals(message.message()) && !engineLoading && !engineReady) {
                    engineLoading = true;
                    final WebView loadingView = game;
                    if (loadingView != null) loadingView.postDelayed(() -> {
                        if (game == loadingView && generation == bootGeneration && !engineReady)
                            recoverLater(loadingView,"3D engine timed out. Try Lightweight map, which does not load 3D.");
                    }, 30000);
                }
                if ("DECCAN_GAME_READY".equals(message.message())) { engineReady = true; engineLoading = false; Log.i(TAG, "Game engine ready: "+launchMode); }
                if (message.message().startsWith("DECCAN_BOOT_FAILED"))
                    recoverLater(game,"Game startup failed. Try Lightweight map or update Android System WebView.");
                return super.onConsoleMessage(message);
            }
        });
        setContentView(game);
        if (preferences.getBoolean("local_origin_migrated", false) || !previouslyInstalled()) {
            preferences.edit().putBoolean("local_origin_migrated",true).apply();
            openGame();
        }
        else {
            // The v37 app used this file origin. Read only game checkpoints and
            // graphics settings, once, before switching to the secure origin.
            migrationPhase = 1;
            game.loadUrl(LEGACY);
            game.postDelayed(() -> { if (generation == bootGeneration && migrationPhase != 0) openGame(); }, 5000);
        }
        game.postDelayed(() -> {
            if (generation == bootGeneration && game != null && !lobbyReady)
                recoverLater(game,"Game loading timed out. Try Lightweight map or update Android System WebView.");
        }, 20000);
    }

    private void recoverLater(WebView view, String reason) {
        if (view == null || view != game || recovering) return;
        recovering = true;
        view.post(() -> { if (game == view && !destroyed) showLauncher(reason); });
    }
    private void disposeDead(WebView dead) {
        ++bootGeneration;
        if (game == dead) game = null;
        migrationPhase = 0;
        if (dead.getParent() instanceof ViewGroup) ((ViewGroup)dead.getParent()).removeView(dead);
        try { dead.destroy(); } catch (RuntimeException ignored) {}
    }
    private void closeWebView() {
        if (game == null) return;
        WebView old = game;
        game = null; ++bootGeneration; migrationPhase = 0; legacySave = null;
        if (old.getParent() instanceof ViewGroup) ((ViewGroup)old.getParent()).removeView(old);
        try { old.stopLoading(); old.destroy(); } catch (RuntimeException ignored) {}
    }

    private static boolean isLocal(Uri uri) {
        return "https".equals(uri.getScheme()) && HOST.equals(uri.getHost())
            && (uri.getPort() == -1 || uri.getPort() == 443)
            && uri.getPath() != null && uri.getPath().startsWith("/assets/");
    }

    private static WebResourceResponse blocked(int status) {
        return new WebResourceResponse("text/plain", "UTF-8", status,
            status == 404 ? "Not Found" : "Forbidden", Collections.emptyMap(),
            new ByteArrayInputStream("Offline app asset unavailable".getBytes(StandardCharsets.UTF_8)));
    }

    private void readLegacy() {
        migrationPhase = 3;
        String script = "(function(){try{var out={};for(var i=0;i<localStorage.length;i++){"
            + "var k=localStorage.key(i);if(k==='"
            + KEY + "'||k.startsWith('" + KEY + ".city28.')||k==='deccan.gpu.graphics'||k==='deccan.cpu.graphics')"
            + "out[k]=localStorage.getItem(k);}return JSON.stringify(out);}catch(e){return '';}})()";
        game.evaluateJavascript(script, raw -> {
            if (game == null || migrationPhase != 3) return;
            try {
                Object data = new JSONTokener(raw).nextValue();
                if (!(data instanceof String) || ((String)data).isEmpty()) { openGame(); return; }
                legacySave = new JSONObject((String)data);
                if (legacySave.length() == 0) {
                    preferences.edit().putBoolean("local_origin_migrated", true).apply();
                    openGame();
                } else {
                    migrationPhase = 2;
                    game.loadUrl(MIGRATE);
                }
            } catch (Exception e) { openGame(); }
        });
    }

    private void restoreLegacy() {
        migrationPhase = 3;
        String script = "(function(){try{var old=JSON.parse(" + JSONObject.quote(legacySave.toString()) + ");"
            + "for(var k in old){if(localStorage.getItem(k)===null)localStorage.setItem(k,old[k]);}"
            + "var checkpoint=localStorage.getItem('" + KEY + "');"
            + "if(checkpoint&&localStorage.getItem('" + KEY + ".city28.auto')===null){"
            + "try{if(JSON.parse(checkpoint).version===1)localStorage.setItem('" + KEY + ".city28.auto',checkpoint);}catch(e){}}"
            + "return true;}catch(e){return false;}})()";
        game.evaluateJavascript(script, result -> {
            if (game == null || migrationPhase != 3) return;
            if ("true".equals(result)) preferences.edit().putBoolean("local_origin_migrated", true).apply();
            legacySave = null;
            openGame();
        });
    }

    private void openGame() {
        migrationPhase = 0;
        if (game != null) {
            String query = "standard".equals(launchMode) ? "?android=1" :
                "?android=1&renderer=cpu&compat=1" + ("safe".equals(launchMode) ? "&safe=1" : "");
            game.loadUrl("lite".equals(launchMode) ? ORIGIN+"game/lite.html?android=1" : GAME+query);
        }
    }

    private void immerse() {
        try {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } catch (RuntimeException e) { Log.w(TAG,"Fullscreen not available",e); }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immerse();
    }
    @Override protected void onPause() {
        if (game != null) { game.onPause(); game.pauseTimers(); }
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        if (game != null) { game.resumeTimers(); game.onResume(); }
        immerse();
    }
    @Override public void onBackPressed() {
        if (game != null && game.getUrl() != null && game.getUrl().contains("/game/lite.html")) { showLauncher(null); return; }
        if (game != null && migrationPhase == 0 && isLocal(Uri.parse(game.getUrl() == null ? "" : game.getUrl()))) {
            game.evaluateJavascript("(function(){if(document.documentElement.classList.contains('title34')"
                + "&&document.getElementById('prefs34')?.hidden&&document.getElementById('reset34')?.hidden&&document.getElementById('backupPanel41')?.hidden)"
                + "return false;window.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true}));return true;})()",
                result -> { if ("false".equals(result)) showLauncher(null); });
        } else finish();
    }
    @Override protected void onDestroy() {
        destroyed = true; closeWebView();
        super.onDestroy();
    }
}
