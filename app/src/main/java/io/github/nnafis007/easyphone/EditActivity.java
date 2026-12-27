package io.github.nnafis007.easyphone;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** Shared parts of the two edit forms. A new picture stays a draft until Save. */
abstract class EditActivity extends BaseActivity {
    static final int PICK_PICTURE = 1;
    LinearLayout form;
    File draft;
    private FrameLayout frame;

    void start(String title) {
        draft = new File(getCacheDir(), "draft.jpg");
        draft.delete();
        LinearLayout root = ui.column();
        root.addView(ui.header(title));
        ScrollView s = new ScrollView(this);
        form = ui.column();
        form.setPadding(ui.dp(18), 0, ui.dp(18), ui.dp(24));
        s.addView(form);
        root.addView(s, Ui.lp(Ui.MATCH, 0, 1));
        setContentView(root);
    }

    void picture(boolean wide, File saved) {
        frame = wide ? new Ui.WideFrame(this) : new Ui.SquareFrame(this);
        frame.setBackground(ui.box(Ui.MUTED, 18));
        frame.setClipToOutline(true);
        LinearLayout.LayoutParams p = Ui.lp(wide ? ui.dp(220) : ui.dp(140), Ui.WRAP, 0);
        p.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        form.addView(frame, p);
        showPicture(saved);
        button(R.string.choose_photo, Ui.WHITE, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(i, PICK_PICTURE);
                } catch (android.content.ActivityNotFoundException e) {
                    toast(R.string.cannot_open);
                }
            }
        });
    }

    void showPicture(File f) {
        frame.removeAllViews();
        if (!f.exists()) return;
        ImageView i = new ImageView(this);
        i.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(i, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        ui.load(f, i);
    }

    void takePicture(final Uri from) {
        new Thread(new Runnable() {
            @Override public void run() {
                final boolean ok = Pictures.copy(EditActivity.this, from, draft);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (ok) showPicture(draft); else toast(R.string.cannot_open);
                    }
                });
            }
        }).start();
    }

    void keepPicture(long id) {
        if (!draft.exists()) return;
        File to = store.picture(id);
        to.delete();
        if (!draft.renameTo(to)) toast(R.string.cannot_open);
    }

    EditText field(int label, String value, int inputType) {
        TextView t = ui.text(getString(label), 15, Ui.MUTED, true);
        t.setPadding(ui.dp(4), ui.dp(14), 0, 0);
        form.addView(t);
        EditText e = new EditText(this);
        e.setInputType(inputType);
        e.setTextSize(18);
        e.setText(value);
        form.addView(e, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
        return e;
    }

    void button(int label, int color, Runnable r) {
        form.addView(ui.wide(0, getString(label), color, 17, r), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 10, 0, 0));
    }

    void deleteButton(String name, final Runnable r) {
        final String q = getString(R.string.delete_q, name);
        button(R.string.delete, Ui.RED, new Runnable() {
            @Override public void run() {
                new AlertDialog.Builder(EditActivity.this).setMessage(q).setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { r.run(); finish(); }
                        }).show();
            }
        });
    }

    static String value(EditText e) { return e.getText().toString().trim(); }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == PICK_PICTURE && result == RESULT_OK && data != null && data.getData() != null) takePicture(data.getData());
    }
}
