package io.github.nnafis007.easyphone;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** PIN-protected area for whoever looks after the phone. */
public class AdminActivity extends BaseActivity {
    private static final int PICK_APP = 10;
    /** In the order of Store.BUILT_IN. */
    private static final int[] BUILT_IN_NAMES = {R.string.messenger, R.string.contacts, R.string.camera, R.string.phone_settings};
    private LinearLayout list;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = ui.column();
        root.addView(ui.header(getString(R.string.family)));
        ScrollView s = new ScrollView(this);
        list = ui.column();
        list.setPadding(ui.dp(14), 0, ui.dp(14), ui.dp(24));
        s.addView(list);
        root.addView(s, Ui.lp(Ui.MATCH, 0, 1));
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        list.removeAllViews();
        head(R.string.setup);
        final boolean calls = checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
        item(getString(R.string.set_calls), status(calls), new Runnable() {
            @Override public void run() {
                if (!calls) requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS}, 1);
            }
        });
        item(getString(R.string.set_bright), status(Settings.System.canWrite(this)), new Runnable() {
            @Override public void run() { askBrightness(AdminActivity.this); }
        });
        item(getString(R.string.set_home), status(isHome()), new Runnable() {
            @Override public void run() {
                if (!Calls.start(AdminActivity.this, new Intent(Settings.ACTION_HOME_SETTINGS))) {
                    Calls.start(AdminActivity.this, new Intent(Settings.ACTION_SETTINGS));
                }
            }
        });

        item(getString(R.string.set_helper), status(CallHelper.enabled(this)), new Runnable() {
            @Override public void run() { explainHelper(); }
        });

        head(R.string.squares);
        for (int n = 0; n < 2; n++) {
            final int slot = n;
            item(getString(n == 0 ? R.string.square_left : R.string.square_right), slotName(n), new Runnable() {
                @Override public void run() { chooseSlot(slot); }
            });
        }

        head(R.string.people);
        List<Store.Person> people = store.people();
        for (int i = 0; i < people.size(); i++) {
            final Store.Person p = people.get(i);
            List<String> ways = new ArrayList<>();
            if (!p.phone.isEmpty()) ways.add(getString(R.string.phone));
            if (!p.whatsapp.isEmpty()) ways.add(getString(R.string.whatsapp));
            if (!p.messenger.isEmpty() && store.messengerShown()) ways.add(getString(R.string.messenger));
            entry(p.id, p.name, TextUtils.join(", ", ways), i > 0, EditPersonActivity.class, new Runnable() {
                @Override public void run() { store.movePersonUp(p.id); build(); }
            });
        }
        add(R.string.add_person, EditPersonActivity.class);

        head(R.string.videos);
        List<Store.Video> videos = store.videos();
        for (int i = 0; i < videos.size(); i++) {
            final Store.Video v = videos.get(i);
            entry(v.id, v.title, "", i > 0, EditVideoActivity.class, new Runnable() {
                @Override public void run() { store.moveVideoUp(v.id); build(); }
            });
        }
        add(R.string.add_video, EditVideoActivity.class);

        head(R.string.more);
        Store.Person help = store.person(store.helpId());
        item(getString(R.string.help_person), help == null ? getString(R.string.nobody) : help.name, new Runnable() {
            @Override public void run() { chooseHelper(); }
        });
        String l = store.language();
        item(getString(R.string.language), l.equals("bn") ? "বাংলা" : l.equals("en") ? "English" : getString(R.string.lang_auto), new Runnable() {
            @Override public void run() { chooseLanguage(); }
        });
        item(getString(R.string.pin_change), "", new Runnable() {
            @Override public void run() {
                Pin.choose(AdminActivity.this, new Runnable() { @Override public void run() {} });
            }
        });
        final String report = store.callReport();
        if (!report.isEmpty()) item(getString(R.string.call_report), report.split("\n")[0], new Runnable() {
            @Override public void run() {
                new AlertDialog.Builder(AdminActivity.this).setTitle(R.string.call_report).setMessage(report)
                        .setPositiveButton(R.string.ok, null).show();
            }
        });
        item(getString(R.string.android_settings), "", new Runnable() {
            @Override public void run() { Calls.start(AdminActivity.this, new Intent(Settings.ACTION_SETTINGS)); }
        });
    }

    private String status(boolean ok) { return ok ? "✓ " + getString(R.string.done) : getString(R.string.todo); }

    private boolean isHome() {
        ResolveInfo r = getPackageManager().resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && getPackageName().equals(r.activityInfo.packageName);
    }

    static void askBrightness(BaseActivity a) {
        Calls.start(a, new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + a.getPackageName())));
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        for (int i = 0; i < names.length; i++) {
            // Refused for good: Android no longer shows the question, so open the app's own settings page.
            if (results[i] != PackageManager.PERMISSION_GRANTED && !shouldShowRequestPermissionRationale(names[i])) {
                appInfo();
                return;
            }
        }
    }

    private void head(int text) {
        TextView t = ui.text(getString(text), 20, Ui.INK, true);
        t.setPadding(ui.dp(4), ui.dp(20), 0, ui.dp(6));
        list.addView(t);
    }

    private void item(String name, String value, Runnable r) {
        LinearLayout l = ui.column();
        l.setBackground(ui.button(Ui.WHITE, 14));
        l.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12));
        l.addView(ui.text(name, 17, Ui.INK, false));
        if (!value.isEmpty()) l.addView(ui.text(value, 15, value.startsWith("✓") ? Ui.GREEN : Ui.BLUE, true));
        Ui.tap(l, r);
        list.addView(l, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 3, 0, 3));
    }

    private void entry(final long id, String name, String sub, boolean canMove, final Class<?> editor, Runnable up) {
        LinearLayout l = ui.row();
        l.setBackground(ui.button(Ui.WHITE, 14));
        l.setPadding(ui.dp(10), ui.dp(8), ui.dp(6), ui.dp(8));
        FrameLayout face = ui.face(store.picture(id), "", id, 10);
        if (!store.picture(id).exists()) face.removeAllViews();
        l.addView(face, ui.lpm(ui.dp(48), Ui.WRAP, 0, 0, 0, 12, 0));
        LinearLayout t = ui.column();
        TextView n = ui.text(name, 17, Ui.INK, true);
        n.setMaxLines(2);
        t.addView(n);
        if (!sub.isEmpty()) t.addView(ui.text(sub, 14, Ui.MUTED, false));
        l.addView(t, Ui.lp(0, Ui.WRAP, 1));
        if (canMove) {
            TextView u = ui.text("↑", 24, Ui.BLUE, true);
            u.setContentDescription(getString(R.string.up));
            u.setGravity(android.view.Gravity.CENTER);
            u.setBackground(ui.button(Ui.WHITE, 24));
            Ui.tap(u, up);
            l.addView(u, Ui.lp(ui.dp(48), ui.dp(48), 0));
        }
        Ui.tap(l, new Runnable() {
            @Override public void run() { startActivity(new Intent(AdminActivity.this, editor).putExtra("id", id)); }
        });
        list.addView(l, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 3, 0, 3));
    }

    private void add(int label, final Class<?> editor) {
        View b = ui.wide(0, "+  " + getString(label), Ui.BLUE, 17, new Runnable() {
            @Override public void run() { startActivity(new Intent(AdminActivity.this, editor)); }
        });
        list.addView(b, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 6, 0, 3));
    }

    private void explainHelper() {
        new AlertDialog.Builder(this).setTitle(R.string.set_helper).setMessage(R.string.helper_steps)
                .setPositiveButton(R.string.helper_open, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Calls.start(AdminActivity.this, new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    }
                })
                .setNeutralButton(R.string.helper_blocked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { appInfo(); }
                })
                .setNegativeButton(R.string.cancel, null).show();
    }

    private void appInfo() {
        Calls.start(this, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }

    private String slotName(int n) {
        String what = store.slot(n);
        ComponentName app = ComponentName.unflattenFromString(what);
        if (app != null) {
            try {
                return String.valueOf(getPackageManager().getActivityInfo(app, 0).loadLabel(getPackageManager()));
            } catch (PackageManager.NameNotFoundException e) {
                what = Store.usual(n);  // the app was removed
            }
        }
        for (int i = 0; i < Store.BUILT_IN.length; i++) if (Store.BUILT_IN[i].equals(what)) return getString(BUILT_IN_NAMES[i]);
        return what;
    }

    private void chooseSlot(final int n) {
        final int other = BUILT_IN_NAMES.length;
        String[] names = new String[other + 1];
        for (int i = 0; i < other; i++) names[i] = getString(BUILT_IN_NAMES[i]);
        names[other] = getString(R.string.other_app);
        new AlertDialog.Builder(this).setTitle(n == 0 ? R.string.square_left : R.string.square_right)
                .setItems(names,
                        new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int i) {
                        if (i == other) {
                            startActivityForResult(new Intent(AdminActivity.this, AppsActivity.class).putExtra("pick", true), PICK_APP + n);
                        } else {
                            store.setSlot(n, Store.BUILT_IN[i]);
                            build();
                        }
                    }
                }).show();
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code >= PICK_APP && result == RESULT_OK && data != null) store.setSlot(code - PICK_APP, data.getStringExtra("app"));
    }

    private void chooseHelper() {
        final List<Store.Person> can = new ArrayList<>();
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.nobody));
        for (Store.Person p : store.people()) if (!p.phone.isEmpty()) { can.add(p); names.add(p.name); }
        new AlertDialog.Builder(this).setTitle(R.string.help_person)
                .setItems(names.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int i) {
                        store.setHelpId(i == 0 ? 0 : can.get(i - 1).id);
                        build();
                    }
                }).show();
    }

    private void chooseLanguage() {
        final String[] codes = {"", "bn", "en"};
        new AlertDialog.Builder(this).setTitle(R.string.language)
                .setItems(new String[]{getString(R.string.lang_auto), "বাংলা", "English"}, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int i) {
                        store.setLanguage(codes[i]);
                        recreate();
                    }
                }).show();
    }
}
