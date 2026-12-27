package in.theveter.deccancity;

import android.app.Activity;
import android.content.SharedPreferences;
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

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        immerse();
        preferences = getSharedPreferences("jubilee", MODE_PRIVATE);
        game = new WebView(this);
        game.setBackgroundColor(0xff071621);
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
                    if (response != null) return response;
                    return blocked(404);
                }
                String scheme = uri.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) return blocked(403);
                return null;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isLocal(request.getUrl());
            }
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (migrationPhase == 1 && LEGACY.equals(url)) readLegacy();
                else if (migrationPhase == 2 && MIGRATE.equals(url)) restoreLegacy();
            }
        });
        game.setWebChromeClient(new WebChromeClient());
        setContentView(game);
        if (preferences.getBoolean("local_origin_migrated", false)) openGame();
        else {
            // The v37 app used this file origin. Read only game checkpoints and
            // graphics settings, once, before switching to the secure origin.
            migrationPhase = 1;
            game.loadUrl(LEGACY);
            game.postDelayed(() -> { if (migrationPhase != 0) openGame(); }, 8000);
        }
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
        if (game != null) game.loadUrl(GAME);
    }

    private void immerse() {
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
        if (game != null && migrationPhase == 0 && isLocal(Uri.parse(game.getUrl() == null ? "" : game.getUrl()))) {
            game.evaluateJavascript("(function(){if(document.documentElement.classList.contains('title34')"
                + "&&document.getElementById('prefs34')?.hidden&&document.getElementById('reset34')?.hidden)"
                + "return false;window.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true}));return true;})()",
                result -> { if ("false".equals(result)) finish(); });
        } else finish();
    }
    @Override protected void onDestroy() {
        if (game != null) { game.stopLoading(); game.destroy(); game = null; }
        super.onDestroy();
    }
}
