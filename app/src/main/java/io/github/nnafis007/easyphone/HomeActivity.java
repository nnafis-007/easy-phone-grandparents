package io.github.nnafis007.easyphone;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The home screen: calls, videos, settings. Swipe between pages or use the tabs; swipe up for all apps. */
public class HomeActivity extends BaseActivity {
    private static final int CALLS = 0, VIDEOS = 1, SETTINGS = 2;
    private int page = CALLS;
    private String shownLanguage;
    private FrameLayout body;
    private final LinearLayout[] tabs = new LinearLayout[3];
    private final List<View> sliders = new ArrayList<>();

    private float downX, downY;
    private boolean canSwipe, canOpenApps, swiped;
    private View bar;

    private CameraManager cameras;
    private String torchCamera;
    private boolean torchOn;
    private TextView torchState, wifiState;
    private final CameraManager.TorchCallback torchWatcher = new CameraManager.TorchCallback() {
        @Override public void onTorchModeChanged(String id, boolean on) {
            if (!id.equals(torchCamera)) return;
            torchOn = on;
            if (torchState != null) torchState.setText(on ? R.string.on : R.string.off);
        }
    };
    private ConnectivityManager net;
    private final ConnectivityManager.NetworkCallback netWatcher = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { refresh(); }
        @Override public void onLost(Network n) { refresh(); }
        private void refresh() {
            runOnUiThread(new Runnable() { @Override public void run() { showWifi(); } });
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        shownLanguage = store.language();
        if (state != null) page = state.getInt("page", CALLS);
        cameras = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        net = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        findTorch();

        LinearLayout root = ui.column();
        root.setBackgroundColor(Ui.BG);
        LinearLayout top = ui.row();
        top.setPadding(ui.dp(20), ui.dp(10), ui.dp(20), ui.dp(6));
        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm");
        time.setFormat24Hour("H:mm");
        style(time, 44);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE\nd MMMM");
        date.setFormat24Hour("EEEE\nd MMMM");
        style(date, 19);
        date.setGravity(Gravity.END);
        top.addView(time, Ui.lp(Ui.WRAP, Ui.WRAP, 0));
        top.addView(date, Ui.lp(0, Ui.WRAP, 1));
        root.addView(top);

        body = new FrameLayout(this);
        root.addView(body, Ui.lp(Ui.MATCH, 0, 1));

        LinearLayout bar = ui.row();
        this.bar = bar;
        bar.setBackgroundColor(Ui.WHITE);
        bar.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6));
        int[] names = {R.string.tab_call, R.string.tab_video, R.string.tab_settings};
        int[] icons = {R.drawable.ic_phone, R.drawable.ic_play, R.drawable.ic_sun};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            LinearLayout t = ui.column();
            t.setGravity(Gravity.CENTER);
            t.addView(ui.icon(icons[i]), Ui.lp(ui.dp(32), ui.dp(32), 0));
            TextView label = ui.text(getString(names[i]), 18, Ui.INK, true);
            label.setMaxLines(1);
            t.addView(label, Ui.lp(Ui.WRAP, Ui.WRAP, 0));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { go(n); }
            });
            tabs[i] = t;
            bar.addView(t, ui.lpm(0, ui.dp(76), 1, 4, 0, 4, 0));
        }
        root.addView(bar);
        setContentView(root);
    }

    private void style(TextView t, float sp) {
        t.setTextSize(sp);
        t.setTextColor(Ui.INK);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        page = CALLS;  // the phone's Home button always leads back to calling
    }

    @Override protected void onResume() {
        super.onResume();
        if (!shownLanguage.equals(store.language())) { recreate(); return; }
        go(page);
    }

    @Override protected void onStart() {
        super.onStart();
        if (torchCamera != null) cameras.registerTorchCallback(torchWatcher, new Handler(Looper.getMainLooper()));
        net.registerNetworkCallback(new android.net.NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), netWatcher);
    }

    @Override protected void onStop() {
        super.onStop();
        if (torchCamera != null) cameras.unregisterTorchCallback(torchWatcher);
        net.unregisterNetworkCallback(netWatcher);
    }

    /** A home screen has nowhere to go back to. */
    @Override public void onBackPressed() { go(CALLS); }

    private void go(int n) {
        page = n;
        sliders.clear();
        torchState = null;
        wifiState = null;
        body.removeAllViews();
        body.addView(n == CALLS ? callPage() : n == VIDEOS ? videoPage() : settingsPage(),
                new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        for (int i = 0; i < 3; i++) {
            boolean on = i == n;
            tabs[i].setBackground(ui.button(on ? Ui.INK : Ui.WHITE, 18));
            ((ImageView) tabs[i].getChildAt(0)).setColorFilter(on ? Ui.WHITE : Ui.INK);
            ((TextView) tabs[i].getChildAt(1)).setTextColor(on ? Ui.WHITE : Ui.INK);
            tabs[i].setSelected(on);
        }
    }

    /**
     * Sideways swipes change page, unless they start on a slider. Swiping up opens all apps: from
     * anywhere on the call page, and from the tabs on the other two, which scroll.
     */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX();
                downY = e.getRawY();
                swiped = false;
                canSwipe = true;
                for (View s : sliders) {
                    Rect r = new Rect();
                    if (s.getGlobalVisibleRect(r) && r.contains((int) downX, (int) downY)) canSwipe = false;
                }
                int[] at = new int[2];
                bar.getLocationOnScreen(at);
                canOpenApps = page == CALLS || downY >= at[1];
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (canOpenApps && !swiped && -dy > ui.dp(80) && -dy > 2 * Math.abs(dx)) {
                    takeOver(e);
                    startActivity(new Intent(this, AppsActivity.class));
                    overridePendingTransition(R.anim.drawer_in, R.anim.stay);
                } else if (canSwipe && !swiped && Math.abs(dx) > ui.dp(80) && Math.abs(dx) > 2 * Math.abs(dy)) {
                    takeOver(e);
                    int next = page + (dx < 0 ? 1 : -1);
                    if (next >= CALLS && next <= SETTINGS) go(next);
                }
                break;
        }
        return swiped || super.dispatchTouchEvent(e);
    }

    /** From here on the finger is swiping, so whatever it first touched must not count as tapped. */
    private void takeOver(MotionEvent e) {
        swiped = true;
        MotionEvent cancel = MotionEvent.obtain(e);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
    }

    // ---- Page 1: calls

    private View callPage() {
        LinearLayout l = ui.column();
        l.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(8));
        LinearLayout r1 = ui.row(), r2 = ui.row();
        r1.addView(square(ui.icon(R.drawable.ic_phone), getString(R.string.phone), Ui.BLUE, people(PeopleActivity.PHONE)), half());
        r1.addView(square(chatIcon(Calls.whatsappPackage(this)), getString(R.string.whatsapp), Ui.GREEN, people(PeopleActivity.WHATSAPP)), half());
        r2.addView(slot(0, Ui.PURPLE), half());
        r2.addView(slot(1, Ui.AMBER), half());
        l.addView(r1, Ui.lp(Ui.MATCH, 0, 1));
        l.addView(r2, Ui.lp(Ui.MATCH, 0, 1));
        return l;
    }

    /** The app's own icon if it is installed. */
    private ImageView chatIcon(String pkg) {
        ImageView i = ui.icon(R.drawable.ic_chat);
        try {
            if (pkg != null) i.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
        } catch (PackageManager.NameNotFoundException ignored) {
            // Keeps the plain icon.
        }
        return i;
    }

    /** Photos of the people on Messenger, or the app itself while nobody has a Messenger name saved. */
    private Runnable messenger() {
        for (Store.Person p : store.people()) if (!p.messenger.isEmpty()) return people(PeopleActivity.MESSENGER);
        return new Runnable() {
            @Override public void run() {
                Intent i = getPackageManager().getLaunchIntentForPackage(Calls.MESSENGER);
                if (i == null) toast(getString(R.string.not_installed, getString(R.string.messenger)));
                else Calls.start(HomeActivity.this, i);
            }
        };
    }

    private Runnable people(final int channel) {
        return new Runnable() {
            @Override public void run() {
                startActivity(new Intent(HomeActivity.this, PeopleActivity.class).putExtra("channel", channel));
            }
        };
    }

    /** One of the two squares that can be changed in Family settings. */
    private View slot(int n, int color) {
        String what = store.slot(n);
        final ComponentName app = ComponentName.unflattenFromString(what);
        if (app != null) {
            try {
                PackageManager pm = getPackageManager();
                ImageView i = new ImageView(this);
                i.setImageDrawable(pm.getActivityIcon(app));
                String name = String.valueOf(pm.getActivityInfo(app, 0).loadLabel(pm));
                return square(i, name, color, opener(AppsActivity.open(app)));
            } catch (PackageManager.NameNotFoundException e) {
                what = Store.usual(n);  // the app was removed
            }
        }
        switch (what) {
            case "messenger":
                return square(chatIcon(Calls.MESSENGER), getString(R.string.messenger), color, messenger());
            case "contacts":
                return square(ui.icon(R.drawable.ic_contacts), getString(R.string.contacts), color,
                        opener(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)));
            case "camera":
                return square(ui.icon(R.drawable.ic_camera), getString(R.string.camera), color,
                        opener(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
            default:
                return square(ui.icon(R.drawable.ic_gear), getString(R.string.phone_settings), color,
                        opener(new Intent(Settings.ACTION_SETTINGS)));
        }
    }

    private Runnable opener(final Intent i) {
        return new Runnable() {
            @Override public void run() {
                if (!Calls.start(HomeActivity.this, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) toast(R.string.cannot_open);
            }
        };
    }

    private View square(ImageView icon, String name, int color, Runnable r) {
        LinearLayout t = ui.column();
        t.setGravity(Gravity.CENTER);
        t.setBackground(ui.button(color, 28));
        t.setPadding(ui.dp(8), ui.dp(12), ui.dp(8), ui.dp(12));
        t.addView(icon, ui.lpm(ui.dp(96), ui.dp(96), 0, 0, 0, 0, 10));
        TextView n = ui.text(name, 25, Ui.WHITE, true);
        n.setGravity(Gravity.CENTER);
        n.setMaxLines(2);
        n.setEllipsize(TextUtils.TruncateAt.END);
        // The longest word has to fit on a line; a two-word name may wrap.
        String longest = "";
        for (String w : name.split(" ")) if (w.length() > longest.length()) longest = w;
        ui.fit(n, longest, getResources().getDisplayMetrics().widthPixels / 2 - ui.dp(36));
        t.addView(n);
        Ui.tap(t, r);
        return t;
    }

    // ---- Page 2: videos

    private View videoPage() {
        ScrollView s = new ScrollView(this);
        LinearLayout l = ui.column();
        l.setPadding(ui.dp(9), ui.dp(2), ui.dp(9), ui.dp(10));
        s.addView(l);
        List<Store.Video> videos = store.videos();
        if (videos.isEmpty()) {
            TextView t = ui.text(getString(R.string.no_videos), 22, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(ui.dp(16), ui.dp(80), ui.dp(16), 0);
            l.addView(t);
        }
        // Two across, three down: six fill the page, and any more are reached by scrolling.
        int page = body.getHeight() > 0 ? body.getHeight() : getResources().getDisplayMetrics().heightPixels * 65 / 100;
        int height = Math.max(ui.dp(150), (page - ui.dp(12)) / 3 - ui.dp(10));
        for (int i = 0; i < videos.size(); i += 2) {
            LinearLayout r = ui.row();
            r.addView(video(videos.get(i)), ui.lpm(0, Ui.MATCH, 1, 5, 5, 5, 5));
            r.addView(i + 1 < videos.size() ? video(videos.get(i + 1)) : new View(this), ui.lpm(0, Ui.MATCH, 1, 5, 5, 5, 5));
            l.addView(r, Ui.lp(Ui.MATCH, height + ui.dp(10), 0));
        }
        return s;
    }

    private View video(final Store.Video v) {
        LinearLayout c = ui.column();
        c.setBackground(ui.button(Ui.WHITE, 20));
        c.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(8));
        FrameLayout pic = new FrameLayout(this);
        pic.setBackground(ui.box(Ui.INK, 15));
        pic.setClipToOutline(true);
        if (store.picture(v.id).exists()) {
            ImageView i = new ImageView(this);
            i.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pic.addView(i, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
            ui.load(store.picture(v.id), i, true);
        }
        ImageView play = ui.icon(R.drawable.ic_play);
        play.setBackground(ui.box(0xD9C22A20, 24));
        play.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
        pic.addView(play, new FrameLayout.LayoutParams(ui.dp(48), ui.dp(48), Gravity.CENTER));
        c.addView(pic, Ui.lp(Ui.MATCH, 0, 1));
        TextView t = ui.text(v.title, 18, Ui.INK, true);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(ui.dp(4), ui.dp(6), ui.dp(4), 0);
        c.addView(t, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
        Ui.tap(c, new Runnable() {
            @Override public void run() {
                if (Links.youtube(v.url).kind == Links.OTHER) Calls.youtube(HomeActivity.this, Links.cleanUrl(v.url));
                else startActivity(new Intent(HomeActivity.this, PlayerActivity.class).putExtra("id", v.id));
            }
        });
        return c;
    }

    // ---- Page 3: settings

    private View settingsPage() {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        LinearLayout l = ui.column();
        l.setPadding(ui.dp(14), ui.dp(4), ui.dp(14), ui.dp(8));
        s.addView(l);
        l.addView(brightness(), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 6, 0, 6));
        l.addView(sound(), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 6, 0, 6));

        LinearLayout r1 = ui.row(), r2 = ui.row();
        wifiState = ui.text("", 16, Ui.WHITE, false);
        r1.addView(tile(R.drawable.ic_wifi, getString(R.string.wifi), wifiState, Ui.BLUE, new Runnable() {
            @Override public void run() { openWifi(); }
        }), half());
        torchState = ui.text(getString(torchOn ? R.string.on : R.string.off), 16, Ui.WHITE, false);
        r1.addView(tile(R.drawable.ic_torch, getString(R.string.torch), torchState, Ui.AMBER, new Runnable() {
            @Override public void run() { toggleTorch(); }
        }), half());
        r2.addView(tile(R.drawable.ic_bell, getString(R.string.loud), ui.text(getString(R.string.loud_sub), 16, Ui.WHITE, false),
                Ui.PURPLE, new Runnable() {
            @Override public void run() { ringLoudly(); }
        }), half());
        final Store.Person helper = store.person(store.helpId());
        String who = helper == null ? "" : getString(R.string.help_call, helper.name);
        r2.addView(tile(R.drawable.ic_phone, getString(R.string.help), ui.text(who, 16, Ui.WHITE, false),
                Ui.RED, new Runnable() {
            @Override public void run() {
                if (helper == null || helper.phone.isEmpty()) toast(R.string.help_unset);
                else Calls.phone(HomeActivity.this, helper);
            }
        }), half());
        l.addView(r1, Ui.lp(Ui.MATCH, 0, 1));
        l.addView(r2, Ui.lp(Ui.MATCH, 0, 1));
        showWifi();

        TextView family = ui.text(getString(R.string.family), 16, Ui.MUTED, false);
        family.setGravity(Gravity.CENTER);
        family.setPadding(0, ui.dp(12), 0, ui.dp(12));
        family.setBackground(ui.button(Ui.BG, 12));
        Ui.tap(family, new Runnable() {
            @Override public void run() { Pin.ask(HomeActivity.this); }
        });
        l.addView(family, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
        return s;
    }

    private LinearLayout.LayoutParams half() {
        return ui.lpm(0, Ui.MATCH, 1, 5, 5, 5, 5);
    }

    private View tile(int icon, String name, TextView sub, int color, Runnable r) {
        LinearLayout t = ui.column();
        t.setGravity(Gravity.CENTER);
        t.setMinimumHeight(ui.dp(136));
        t.setPadding(ui.dp(8), ui.dp(10), ui.dp(8), ui.dp(10));
        t.setBackground(ui.button(color, 24));
        t.addView(ui.icon(icon), Ui.lp(ui.dp(60), ui.dp(60), 0));
        TextView n = ui.text(name, 18, Ui.WHITE, true);
        n.setGravity(Gravity.CENTER);
        t.addView(n);
        sub.setGravity(Gravity.CENTER);
        sub.setMaxLines(1);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(sub);
        Ui.tap(t, r);
        return t;
    }

    private View sliderCard(int icon, int name, SeekBar bar) {
        LinearLayout c = ui.column();
        c.setBackground(ui.box(Ui.WHITE, 24));
        c.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12));
        LinearLayout h = ui.row();
        h.addView(ui.icon(icon), ui.lpm(ui.dp(44), ui.dp(44), 0, 0, 0, 12, 0));
        h.addView(ui.text(getString(name), 18, Ui.INK, true));
        c.addView(h);
        ui.bigSlider(bar);
        bar.setContentDescription(getString(name));
        c.addView(bar, Ui.lp(Ui.MATCH, ui.dp(56), 0));
        sliders.add(bar);
        return c;
    }

    private View brightness() {
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        int now = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
        final boolean allowed = Settings.System.canWrite(this);
        bar.setProgress((int) Math.round(Math.sqrt(Math.max(0, now - 20) / 235.0) * 100));
        View card = sliderCard(R.drawable.ic_sun, R.string.brightness, bar);
        if (!allowed) {
            bar.setEnabled(false);
            sliders.remove(bar);
            LinearLayout c = (LinearLayout) card;
            c.addView(ui.text(getString(R.string.allow_brightness), 16, Ui.BLUE, true));
            Ui.tap(c, new Runnable() {
                @Override public void run() { AdminActivity.askBrightness(HomeActivity.this); }
            });
            return card;
        }
        bar.setOnSeekBarChangeListener(new Slide() {
            @Override void moved(int value) {
                // Never fully dark, and finer steps at the dim end, where eyes notice them.
                int v = 20 + (int) Math.round(235 * (value / 100.0) * (value / 100.0));
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, v);
            }
        });
        return card;
    }

    /** One slider for ringing, calls and videos. Ringing never reaches silent. */
    private View sound() {
        final AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(100 * audio.getStreamVolume(AudioManager.STREAM_MUSIC) / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        bar.setOnSeekBarChangeListener(new Slide() {
            @Override void moved(int value) {
                int[] streams = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_VOICE_CALL};
                for (int st : streams) {
                    int v = Math.round(audio.getStreamMaxVolume(st) * value / 100f);
                    if (st != AudioManager.STREAM_MUSIC) v = Math.max(1, v);
                    setVolume(audio, st, v, 0);
                }
            }
            @Override public void onStopTrackingTouch(SeekBar b) {
                // A click at the new level, so they can hear what they chose.
                audio.playSoundEffect(AudioManager.FX_KEY_CLICK, b.getProgress() / 100f);
            }
        });
        return sliderCard(R.drawable.ic_sound, R.string.sound, bar);
    }

    private static void setVolume(AudioManager audio, int stream, int v, int flags) {
        try {
            audio.setStreamVolume(stream, v, flags);
        } catch (SecurityException ignored) {
            // Do Not Disturb is on; "Ring loudly" deals with that.
        }
    }

    private abstract static class Slide implements SeekBar.OnSeekBarChangeListener {
        abstract void moved(int value);
        @Override public void onProgressChanged(SeekBar b, int value, boolean byUser) { if (byUser) moved(value); }
        @Override public void onStartTrackingTouch(SeekBar b) {}
        @Override public void onStopTrackingTouch(SeekBar b) {}
    }

    private void ringLoudly() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        int filter = nm.getCurrentInterruptionFilter();
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
            toast(R.string.dnd);
            if (!Calls.start(this, new Intent("android.settings.ZEN_MODE_SETTINGS"))) {
                Calls.start(this, new Intent(Settings.ACTION_SOUND_SETTINGS));
            }
            return;
        }
        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        try {
            audio.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        } catch (SecurityException e) {
            Calls.start(this, new Intent(Settings.ACTION_SOUND_SETTINGS));
            return;
        }
        setVolume(audio, AudioManager.STREAM_RING, audio.getStreamMaxVolume(AudioManager.STREAM_RING), AudioManager.FLAG_PLAY_SOUND);
        toast(R.string.loud_done);
    }

    private void openWifi() {
        // Android 10+ does not let apps switch Wi-Fi themselves; this slides up the system's own switch.
        if (Build.VERSION.SDK_INT >= 29 && Calls.start(this, new Intent("android.settings.panel.action.WIFI"))) return;
        if (!Calls.start(this, new Intent(Settings.ACTION_WIFI_SETTINGS))) toast(R.string.cannot_open);
    }

    private void showWifi() {
        if (wifiState == null) return;
        boolean on = false;
        Network n = net.getActiveNetwork();
        NetworkCapabilities c = n == null ? null : net.getNetworkCapabilities(n);
        if (c != null) on = c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        wifiState.setText(on ? R.string.connected : R.string.not_connected);
    }

    private void findTorch() {
        try {
            for (String id : cameras.getCameraIdList()) {
                Boolean flash = cameras.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(flash)) { torchCamera = id; return; }
            }
        } catch (CameraAccessException | IllegalArgumentException ignored) {
            torchCamera = null;
        }
    }

    private void toggleTorch() {
        if (torchCamera == null) { toast(R.string.no_torch); return; }
        try {
            cameras.setTorchMode(torchCamera, !torchOn);
        } catch (CameraAccessException | IllegalArgumentException e) {
            toast(R.string.cannot_open);
        }
    }
}
