package io.github.nnafis007.easyphone;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Big photos of everyone who can be called with the chosen app. */
public class PeopleActivity extends BaseActivity {
    static final int PHONE = 0, WHATSAPP = 1, MESSENGER = 2;
    private int channel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        channel = getIntent().getIntExtra("channel", PHONE);
        LinearLayout root = ui.column();
        root.setBackgroundColor(Ui.BG);
        root.addView(ui.header(getString(R.string.who)));
        ScrollView scroll = new ScrollView(this);
        LinearLayout grid = ui.column();
        grid.setPadding(ui.dp(8), 0, ui.dp(8), ui.dp(16));
        scroll.addView(grid);
        root.addView(scroll, Ui.lp(Ui.MATCH, 0, 1));

        List<Store.Person> show = new ArrayList<>();
        for (Store.Person p : store.people()) {
            String way = channel == PHONE ? p.phone : channel == WHATSAPP ? p.whatsapp : p.messenger;
            if (!way.isEmpty()) show.add(p);
        }
        if (show.isEmpty()) {
            TextView t = ui.text(getString(R.string.no_people), 22, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(ui.dp(24), ui.dp(80), ui.dp(24), 0);
            grid.addView(t);
        }
        for (int i = 0; i < show.size(); i += 2) {
            LinearLayout row = ui.row();
            row.setGravity(Gravity.TOP);
            row.addView(card(show.get(i)), ui.lpm(0, Ui.WRAP, 1, 6, 6, 6, 6));
            View second = i + 1 < show.size() ? card(show.get(i + 1)) : new View(this);
            row.addView(second, ui.lpm(0, Ui.WRAP, 1, 6, 6, 6, 6));
            grid.addView(row);
        }
        setContentView(root);
    }

    private View card(final Store.Person p) {
        LinearLayout c = ui.column();
        c.setBackground(ui.button(Ui.WHITE, 24));
        c.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(12));
        c.addView(ui.face(store.picture(p.id), p.name, p.id, 18), Ui.lp(Ui.MATCH, Ui.WRAP, 0));
        TextView n = ui.text(p.name, 26, Ui.INK, true);
        n.setGravity(Gravity.CENTER);
        n.setMaxLines(2);
        n.setEllipsize(TextUtils.TruncateAt.END);
        n.setPadding(0, ui.dp(8), 0, 0);
        c.addView(n, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
        Ui.tap(c, new Runnable() {
            @Override public void run() {
                if (channel == PHONE) Calls.phone(PeopleActivity.this, p);
                else if (channel == MESSENGER) Calls.messenger(PeopleActivity.this, p);
                else startActivity(new Intent(PeopleActivity.this, PersonActivity.class).putExtra("id", p.id));
            }
        });
        return c;
    }
}
