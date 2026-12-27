package io.github.nnafis007.easyphone;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

/** Starts calls in the phone, WhatsApp and Messenger apps. */
final class Calls {
    static final String WHATSAPP = "com.whatsapp", WHATSAPP_BUSINESS = "com.whatsapp.w4b";
    static final String MESSENGER = "com.facebook.orca", YOUTUBE = "com.google.android.youtube";

    private Calls() {}

    static boolean installed(Context c, String pkg) {
        return c.getPackageManager().getLaunchIntentForPackage(pkg) != null;
    }

    static boolean start(BaseActivity a, Intent i) {
        try {
            a.startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    static void phone(BaseActivity a, Store.Person p) {
        Uri tel = Uri.fromParts("tel", p.phone, null);
        boolean allowed = a.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        if (allowed && start(a, new Intent(Intent.ACTION_CALL, tel))) {
            a.toast(a.getString(R.string.calling, p.name));
        } else if (!start(a, new Intent(Intent.ACTION_DIAL, tel))) {
            a.toast(R.string.cannot_open);
        }
    }

    static boolean isWhatsapp(CharSequence pkg) {
        return pkg != null && (WHATSAPP.contentEquals(pkg) || WHATSAPP_BUSINESS.contentEquals(pkg));
    }

    /** The WhatsApp on this phone, or null. */
    static String whatsappPackage(Context c) {
        return installed(c, WHATSAPP) ? WHATSAPP : installed(c, WHATSAPP_BUSINESS) ? WHATSAPP_BUSINESS : null;
    }

    /** Opens the person's chat, where {@link CallHelper} presses the call button. */
    static void whatsapp(BaseActivity a, Store.Person p, boolean video) {
        String pkg = whatsappPackage(a);
        if (pkg == null) {
            a.toast(a.getString(R.string.not_installed, a.getString(R.string.whatsapp)));
            return;
        }
        boolean helper = CallHelper.enabled(a);
        if (helper) CallHelper.press(video);
        // Clearing WhatsApp's old screens means the last chat can't flash up and be called by mistake.
        Intent chat = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + Links.international(p.whatsapp)))
                .setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (!start(a, chat)) {
            CallHelper.cancel();
            a.toast(R.string.cannot_open);
        } else if (helper) {
            a.toast(a.getString(R.string.calling, p.name));
        } else {
            a.toast(R.string.wa_fallback);
        }
    }

    /** Messenger has no public way to start a call, so this opens the person's chat. */
    static void messenger(BaseActivity a, Store.Person p) {
        if (!installed(a, MESSENGER)) {
            a.toast(a.getString(R.string.not_installed, a.getString(R.string.messenger)));
            return;
        }
        Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://m.me/" + p.messenger)).setPackage(MESSENGER);
        boolean ok = start(a, web);
        if (!ok && p.messenger.matches("\\d+")) {
            ok = start(a, new Intent(Intent.ACTION_VIEW, Uri.parse("fb-messenger://user-thread/" + p.messenger)));
        }
        if (!ok) ok = start(a, a.getPackageManager().getLaunchIntentForPackage(MESSENGER));
        a.toast(ok ? R.string.ms_hint : R.string.cannot_open);
    }

    static void youtube(BaseActivity a, String url) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        if (!start(a, new Intent(i).setPackage(YOUTUBE)) && !start(a, i)) a.toast(R.string.cannot_open);
    }
}
