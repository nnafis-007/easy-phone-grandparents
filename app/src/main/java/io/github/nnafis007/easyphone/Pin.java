package io.github.nnafis007.easyphone;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;

/** Keeps the family settings from being changed by accident. */
final class Pin {
    private Pin() {}

    static void ask(final BaseActivity a) {
        final String current = a.store.pin();
        if (current.isEmpty()) {
            choose(a, new Runnable() { @Override public void run() { open(a); } });
            return;
        }
        final EditText box = box(a);
        show(a, R.string.pin_enter, box, new Runnable() {
            @Override public void run() {
                if (Links.digits(box.getText().toString()).equals(current)) open(a);
                else a.toast(R.string.pin_wrong);
            }
        });
    }

    static void choose(final BaseActivity a, final Runnable then) {
        final EditText box = box(a);
        show(a, R.string.pin_new, box, new Runnable() {
            @Override public void run() {
                String p = Links.digits(box.getText().toString());
                if (p.length() < 4) { a.toast(R.string.pin_short); return; }
                a.store.setPin(p);
                a.toast(R.string.pin_saved);
                then.run();
            }
        });
    }

    private static void open(BaseActivity a) { a.startActivity(new Intent(a, AdminActivity.class)); }

    private static EditText box(BaseActivity a) {
        EditText e = new EditText(a);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(28);
        return e;
    }

    private static void show(BaseActivity a, int title, EditText box, final Runnable ok) {
        AlertDialog d = new AlertDialog.Builder(a).setTitle(title).setView(box)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface di, int w) { ok.run(); }
                }).create();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        box.requestFocus();
    }
}
