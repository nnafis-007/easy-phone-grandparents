package io.github.nnafis007.easyphone;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Since version 2.26, WhatsApp ignores other apps' requests to start a call. So Easy Phone opens the
 * person's chat, and this service presses the call button there.
 *
 * It does nothing until someone taps Call or Video call in Easy Phone, stops within seconds, and
 * Android only lets it see WhatsApp (see res/xml/call_helper.xml).
 */
public class CallHelper extends AccessibilityService {
    private static final long EVERY = 250, SETTLE = 700, GIVE_UP = 15000, CONFIRM_FOR = 5000;
    private static final int FIND = 0, MENU = 1, CONFIRM = 2;

    private static int wanted = CallButtons.NONE;  // NONE while idle
    private static long since;
    private static CallHelper running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable step = new Runnable() { @Override public void run() { step(); } };
    private int stage;
    private long stageSince, sameSince;
    private String chat;
    private boolean confirmed;

    static boolean enabled(Context c) {
        String on = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        ComponentName me = new ComponentName(c, CallHelper.class);
        if (on != null) for (String s : on.split(":")) if (me.equals(ComponentName.unflattenFromString(s))) return true;
        return false;
    }

    /** Call just before opening the chat. */
    static void press(boolean video) {
        wanted = video ? CallButtons.VIDEO : CallButtons.VOICE;
        since = SystemClock.elapsedRealtime();
        if (running != null) running.begin();
    }

    static void cancel() { wanted = CallButtons.NONE; }

    @Override protected void onServiceConnected() {
        running = this;
        readLive();
        if (wanted != CallButtons.NONE) begin();
    }

    /**
     * Android keeps a copy of the screen for services and refreshes it only for some events, which
     * would hide buttons that appear late. From Android 13 that copy can be switched off.
     * (Reflection, because the project also compiles against older SDKs.)
     */
    private void readLive() {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            AccessibilityService.class.getMethod("setCacheEnabled", boolean.class).invoke(this, false);
        } catch (ReflectiveOperationException e) {
            android.util.Log.w("CallHelper", "Screen copy still on", e);
        }
    }

    @Override public void onDestroy() {
        if (running == this) running = null;
        handler.removeCallbacks(step);
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    private void begin() {
        stage = FIND;
        chat = null;
        confirmed = false;
        handler.removeCallbacks(step);
        handler.postDelayed(step, EVERY);
    }

    private void step() {
        if (wanted == CallButtons.NONE) return;
        long now = SystemClock.elapsedRealtime();
        List<List<AccessibilityNodeInfo>> windows = whatsappWindows();
        for (List<AccessibilityNodeInfo> w : windows) for (AccessibilityNodeInfo n : w) {
            if (stage != FIND && CallButtons.isCallScreen(n.getViewIdResourceName())) { finish("OK", windows); return; }
        }
        if (stage == CONFIRM) {
            if (!confirmed) confirmed = pressConfirm(windows);
            if (now - stageSince > CONFIRM_FOR) { finish("Pressed the button, but saw no call screen", windows); return; }
        } else if (now - since > GIVE_UP) {
            finish(windows.isEmpty() ? "WhatsApp did not open" : stage == MENU ? "Call menu not recognised" : "Call button not found", windows);
            Toast.makeText(this, R.string.wa_fallback, Toast.LENGTH_LONG).show();
            return;
        } else if (stage == FIND) {
            pressHeader(windows, now);
        } else {
            pressMenu(windows, now);
        }
        handler.postDelayed(step, EVERY);
    }

    /** The call buttons sit in the bar at the top of the chat. */
    private void pressHeader(List<List<AccessibilityNodeInfo>> windows, long now) {
        for (List<AccessibilityNodeInfo> w : windows) {
            AccessibilityNodeInfo exact = null, either = null;
            String title = "";
            for (AccessibilityNodeInfo n : w) {
                if (!inTopBar(n)) continue;
                if (CallButtons.name(n.getViewIdResourceName()).equals("conversation_contact_name")) title = String.valueOf(n.getText());
                int kind = CallButtons.kind(n.getViewIdResourceName(), label(n));
                if (kind == wanted && exact == null) exact = n;
                if (kind == CallButtons.EITHER && either == null) either = n;
            }
            AccessibilityNodeInfo button = exact != null ? exact : either;
            if (button == null) continue;
            // Wait until the same chat has been showing for a moment, so a chat that is
            // just being replaced can never be the one that gets called.
            if (!title.equals(chat)) { chat = title; sameSince = now; }
            if (now - sameSince < SETTLE) return;
            if (click(button)) enter(exact != null ? CONFIRM : MENU, now);
            return;
        }
        chat = null;
    }

    private void pressMenu(List<List<AccessibilityNodeInfo>> windows, long now) {
        for (List<AccessibilityNodeInfo> w : windows) {
            // A menu normally has its own window. The chat's window also holds messages
            // such as "Voice call", so it is searched only if nothing else turned up.
            if (isChat(w) && now - stageSince < 1500) continue;
            for (AccessibilityNodeInfo n : w) {
                if (CallButtons.isMenuItem(wanted, label(n)) && click(n)) { enter(CONFIRM, now); return; }
            }
        }
    }

    /** WhatsApp can ask "Start voice call?". The person already chose to call, so answer it once. */
    private boolean pressConfirm(List<List<AccessibilityNodeInfo>> windows) {
        for (List<AccessibilityNodeInfo> w : windows) {
            if (isChat(w)) continue;
            for (AccessibilityNodeInfo n : w) if (!inTopBar(n) && CallButtons.isConfirm(label(n)) && click(n)) return true;
        }
        return false;
    }

    private void enter(int next, long now) {
        stage = next;
        stageSince = now;
    }

    private void finish(String result, List<List<AccessibilityNodeInfo>> windows) {
        StringBuilder b = new StringBuilder(result);
        b.append("\n").append(wanted == CallButtons.VIDEO ? "Video" : "Voice").append(" call, Android ").append(Build.VERSION.RELEASE);
        try {
            b.append(", WhatsApp ").append(getPackageManager().getPackageInfo(Calls.whatsappPackage(this), 0).versionName);
        } catch (android.content.pm.PackageManager.NameNotFoundException | NullPointerException e) {
            b.append(", WhatsApp version unknown");
        }
        if (!result.equals("OK")) {
            // Only buttons in the top bar and menus, never messages.
            int lines = 0;
            for (List<AccessibilityNodeInfo> w : windows) for (AccessibilityNodeInfo n : w) {
                if (!n.isClickable() || (isChat(w) && !inTopBar(n)) || lines++ >= 25) continue;
                b.append("\n• ").append(CallButtons.name(n.getViewIdResourceName())).append(" | ").append(n.getContentDescription());
            }
        }
        new Store(this).setCallReport(b.toString());
        wanted = CallButtons.NONE;
    }

    // ---- Reading the screen

    private List<List<AccessibilityNodeInfo>> whatsappWindows() {
        List<List<AccessibilityNodeInfo>> out = new ArrayList<>();
        for (AccessibilityWindowInfo w : getWindows()) {
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null || !Calls.isWhatsapp(root.getPackageName())) continue;
            List<AccessibilityNodeInfo> nodes = new ArrayList<>();
            collect(root, nodes);
            out.add(nodes);
        }
        return out;
    }

    private static void collect(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> into) {
        if (n == null || into.size() > 1500) return;
        if (n.isVisibleToUser()) into.add(n);
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), into);
    }

    private static CharSequence label(AccessibilityNodeInfo n) {
        CharSequence d = n.getContentDescription();
        return d != null && d.length() > 0 ? d : n.getText();
    }

    private static boolean isChat(List<AccessibilityNodeInfo> window) {
        for (AccessibilityNodeInfo n : window) {
            String id = CallButtons.name(n.getViewIdResourceName());
            if (id.equals("entry") || id.equals("conversation_contact_name")) return true;
        }
        return false;
    }

    private boolean inTopBar(AccessibilityNodeInfo n) {
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        return r.centerY() < 130 * getResources().getDisplayMetrics().density;
    }

    private static boolean click(AccessibilityNodeInfo n) {
        for (int up = 0; n != null && up < 4; up++, n = n.getParent()) {
            if (n.isClickable() && n.isEnabled()) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        return false;
    }
}
