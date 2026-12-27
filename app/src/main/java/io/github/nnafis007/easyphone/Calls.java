package io.github.nnafis007.easyphone;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

/** Starts calls in the phone, WhatsApp and Messenger apps. */
final class Calls {
    static final String WHATSAPP = "com.whatsapp", MESSENGER = "com.facebook.orca", YOUTUBE = "com.google.android.youtube";
    private static final String WA_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call";
    private static final String WA_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.video.call";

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

    static void whatsapp(BaseActivity a, Store.Person p, boolean video) {
        if (!installed(a, WHATSAPP)) {
            a.toast(a.getString(R.string.not_installed, a.getString(R.string.whatsapp)));
            return;
        }
        String type = video ? WA_VIDEO : WA_VOICE;
        long row = whatsappRow(a, p.whatsapp, type);
        if (row > 0) {
            Intent i = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(Uri.withAppendedPath(ContactsContract.Data.CONTENT_URI, String.valueOf(row)), type)
                    .setPackage(WHATSAPP);
            if (start(a, i)) return;
        }
        // Not synced yet, or WhatsApp changed: open the chat, where the call icons are.
        Intent chat = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + Links.international(p.whatsapp)))
                .setPackage(WHATSAPP);
        a.toast(start(a, chat) ? R.string.wa_fallback : R.string.cannot_open);
    }

    static boolean whatsappReady(Context c, String number) { return whatsappRow(c, number, WA_VOICE) > 0; }

    /** WhatsApp adds call entries to each phone contact that uses it. Returns the entry's id, or 0. */
    private static long whatsappRow(Context c, String number, String type) {
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return 0;
        long byNumber = 0;
        Cursor q = c.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                new String[]{ContactsContract.Data._ID, ContactsContract.Data.DATA1},
                ContactsContract.Data.MIMETYPE + "=?", new String[]{type}, null);
        if (q != null) {
            while (q.moveToNext()) {
                String jid = q.getString(1);
                if (jid != null && Links.sameNumber("+" + jid.split("@")[0].split(":")[0], number)) {
                    byNumber = q.getLong(0);
                    break;
                }
            }
            q.close();
        }
        if (byNumber > 0) return byNumber;

        // Fallback: find the contact by phone number. Used only if it has a single WhatsApp entry,
        // so a contact with two numbers can never ring the wrong one.
        long contact = 0;
        Uri lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode("+" + Links.international(number)));
        q = c.getContentResolver().query(lookup, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null);
        if (q != null) {
            if (q.moveToFirst()) contact = q.getLong(0);
            q.close();
        }
        if (contact == 0) return 0;
        long found = 0;
        q = c.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                new String[]{ContactsContract.Data._ID},
                ContactsContract.Data.CONTACT_ID + "=? AND " + ContactsContract.Data.MIMETYPE + "=?",
                new String[]{String.valueOf(contact), type}, null);
        if (q != null) {
            if (q.getCount() == 1 && q.moveToFirst()) found = q.getLong(0);
            q.close();
        }
        return found;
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
