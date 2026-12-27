package io.github.nnafis007.easyphone;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One person, with a voice and a video button for WhatsApp. */
public class PersonActivity extends BaseActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        final Store.Person p = store.person(getIntent().getLongExtra("id", 0));
        if (p == null) { finish(); return; }
        LinearLayout root = ui.column();
        root.setBackgroundColor(Ui.BG);
        root.addView(ui.header(""));

        LinearLayout mid = ui.column();
        mid.setGravity(Gravity.CENTER);
        int side = Math.min(getResources().getDisplayMetrics().widthPixels * 6 / 10,
                getResources().getDisplayMetrics().heightPixels * 35 / 100);
        View face = ui.face(store.picture(p.id), p.name, p.id, 28);
        mid.addView(face, Ui.lp(side, Ui.WRAP, 0));
        TextView n = ui.text(p.name, 34, Ui.INK, true);
        n.setGravity(Gravity.CENTER);
        n.setMaxLines(2);
        n.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), 0);
        mid.addView(n);
        root.addView(mid, Ui.lp(Ui.MATCH, 0, 1));

        root.addView(ui.wide(R.drawable.ic_phone, getString(R.string.voice_call), Ui.GREEN, 28, new Runnable() {
            @Override public void run() { Calls.whatsapp(PersonActivity.this, p, false); }
        }), ui.lpm(Ui.MATCH, ui.dp(100), 0, 16, 8, 16, 8));
        root.addView(ui.wide(R.drawable.ic_video, getString(R.string.video_call), Ui.BLUE, 28, new Runnable() {
            @Override public void run() { Calls.whatsapp(PersonActivity.this, p, true); }
        }), ui.lpm(Ui.MATCH, ui.dp(100), 0, 16, 8, 16, 20));
        setContentView(root);
    }
}
