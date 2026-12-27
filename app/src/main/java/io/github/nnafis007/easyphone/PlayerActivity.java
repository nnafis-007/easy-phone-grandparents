package io.github.nnafis007.easyphone;

import android.annotation.SuppressLint;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Plays one chosen video or playlist, with no way to wander off to other videos. */
public class PlayerActivity extends BaseActivity {
    private WebView web;
    private View header;
    private LinearLayout buttons, playPause;
    private String url;
    private boolean playlist, playing, failed;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Store.Video v = store.video(getIntent().getLongExtra("id", 0));
        if (v == null) { finish(); return; }
        Links.Yt yt = Links.youtube(v.url);
        if (yt.kind != Links.VIDEO && yt.kind != Links.PLAYLIST) { finish(); return; }
        url = Links.cleanUrl(v.url);
        playlist = yt.kind == Links.PLAYLIST;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout root = ui.column();
        root.setBackgroundColor(Ui.BG);
        header = ui.header(v.title);
        root.addView(header);

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView w, String u) { return true; }  // stay on this video
        });
        web.addJavascriptInterface(new Bridge(), "App");
        root.addView(web, Ui.lp(Ui.MATCH, 0, 1));

        buttons = ui.column();
        playPause = ui.wide(R.drawable.ic_pause, getString(R.string.pause), Ui.GREEN, 28, new Runnable() {
            @Override public void run() {
                if (failed) Calls.youtube(PlayerActivity.this, url);
                else web.evaluateJavascript(playing ? "player.pauseVideo()" : "player.playVideo()", null);
            }
        });
        buttons.addView(playPause, ui.lpm(Ui.MATCH, ui.dp(100), 0, 16, 12, 16, 6));
        buttons.addView(ui.wide(R.drawable.ic_fullscreen, getString(R.string.big_screen), Ui.BLUE, 28, new Runnable() {
            @Override public void run() { setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); }
        }), ui.lpm(Ui.MATCH, ui.dp(100), 0, 16, 6, 16, 20));
        root.addView(buttons);
        setContentView(root);

        // YouTube identifies the embedding app by this address (its referrer rule for apps).
        String origin = "https://" + getPackageName();
        web.loadDataWithBaseURL(origin, page(yt, origin), "text/html", "utf-8", null);
    }

    private static String page(Links.Yt yt, String origin) {
        // yt.id only ever holds letters, digits, "_" and "-".
        String what = yt.kind == Links.PLAYLIST ? "" : "videoId:'" + yt.id + "',";
        String list = yt.kind == Links.PLAYLIST ? "listType:'playlist',list:'" + yt.id + "'," : "";
        return "<!doctype html><html><head><meta name=viewport content='width=device-width,initial-scale=1'>"
                + "<meta name=referrer content='strict-origin-when-cross-origin'>"
                + "<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{width:100%;height:100%}</style></head>"
                + "<body><div id=p></div><script>var player;"
                + "function onYouTubeIframeAPIReady(){player=new YT.Player('p',{width:'100%',height:'100%'," + what
                + "playerVars:{" + list + "autoplay:1,playsinline:1,rel:0,fs:0,iv_load_policy:3,origin:'" + origin + "',widget_referrer:'" + origin + "'},"
                + "events:{onReady:function(e){e.target.playVideo()},"
                + "onStateChange:function(e){App.state(e.data)},onError:function(e){App.error(e.data)}}})}"
                + "</script><script src='https://www.youtube.com/iframe_api' onerror='App.error(-1)'></script></body></html>";
    }

    private final class Bridge {
        @JavascriptInterface public void state(final int s) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (s == 1 || s == 2) {
                        playing = s == 1;
                        show(playing ? R.drawable.ic_pause : R.drawable.ic_play, playing ? R.string.pause : R.string.play);
                    } else if (s == 0 && !playlist) {
                        finish();  // leave before YouTube suggests other videos
                    }
                }
            });
        }

        @JavascriptInterface public void error(final int code) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (playlist && code != -1) return;  // the player skips to the next item itself
                    failed = true;
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    toast(R.string.video_blocked);
                    show(R.drawable.ic_play, R.string.open_youtube);
                }
            });
        }
    }

    private void show(int icon, int label) {
        ((ImageView) playPause.getChildAt(0)).setImageResource(icon);
        TextView t = (TextView) playPause.getChildAt(1);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        boolean wide = c.orientation == Configuration.ORIENTATION_LANDSCAPE;
        header.setVisibility(wide ? View.GONE : View.VISIBLE);
        buttons.setVisibility(wide ? View.GONE : View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(wide
                ? View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }

    @Override public void onBackPressed() {
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        if (web != null) {
            web.evaluateJavascript("window.player&&player.pauseVideo&&player.pauseVideo()", null);
            web.onPause();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
