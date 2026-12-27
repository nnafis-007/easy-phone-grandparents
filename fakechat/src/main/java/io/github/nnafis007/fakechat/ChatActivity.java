package io.github.nnafis007.fakechat;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

/** Draws a chat whose call buttons depend on the last digit of the number. */
public class ChatActivity extends Activity {
    private String number;
    private LinearLayout bar;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Uri u = getIntent().getData();
        number = u == null ? "" : u.getLastPathSegment();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        bar = new LinearLayout(this);
        root.addView(bar, -1, dp(56));
        // Decoys: messages about calls, which must never be pressed.
        for (String s : new String[]{"Voice call", "Missed voice call", "Video call", "Call"}) {
            TextView t = new TextView(this);
            t.setText(s);
            t.setTextSize(24);
            t.setPadding(40, 60, 40, 60);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Log.i("FAKECHAT", "WRONG pressed a message"); }
            });
            root.addView(t);
        }
        EditText e = new EditText(this);
        e.setId(R.id.entry);
        root.addView(e);
        setContentView(root);
        new Handler().postDelayed(new Runnable() { @Override public void run() { buttons(); } }, 1500);
    }

    private void buttons() {
        TextView name = new TextView(this);
        name.setId(R.id.conversation_contact_name);
        name.setText(number);
        bar.addView(name, new LinearLayout.LayoutParams(0, -1, 1));
        char kind = number.isEmpty() ? '0' : number.charAt(number.length() - 1);
        if (kind == '1') {          // ids, no labels, asks first
            button(R.id.video_call, null, ask(true));
            button(R.id.voice_call, null, ask(false));
        } else if (kind == '2') {   // Bangla labels, no ids, calls at once
            button(0, "ভিডিও কল", call(true));
            button(0, "ভয়েস কল", call(false));
        } else if (kind == '3') {   // one button with a menu
            button(0, "Call", new Runnable() { @Override public void run() { menu(); } });
        }                           // anything else: no call buttons at all
        button(0, "More options", new Runnable() { @Override public void run() { Log.i("FAKECHAT", "WRONG pressed More"); } });
    }

    private void button(int id, String label, final Runnable r) {
        View v = new View(this);
        if (id != 0) v.setId(id);
        v.setContentDescription(label);
        v.setBackgroundColor(0xFF888888);
        v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { r.run(); } });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(48), dp(48));
        p.setMargins(8, 8, 8, 8);
        bar.addView(v, p);
    }

    private void menu() {
        PopupMenu m = new PopupMenu(this, bar.getChildAt(1));
        m.getMenu().add("Voice call");
        m.getMenu().add("Video call");
        m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(MenuItem i) { call(i.getTitle().toString().startsWith("Video")).run(); return true; }
        });
        m.show();
    }

    private Runnable ask(final boolean video) {
        return new Runnable() {
            @Override public void run() {
                new AlertDialog.Builder(ChatActivity.this).setMessage(video ? "Start video call?" : "Start voice call?")
                        .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { Log.i("FAKECHAT", "WRONG pressed Cancel"); }
                        })
                        .setPositiveButton("Call", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { call(video).run(); }
                        }).show();
            }
        };
    }

    private Runnable call(final boolean video) {
        return new Runnable() {
            @Override public void run() {
                Log.i("FAKECHAT", "CALL " + (video ? "video " : "voice ") + number);
                startActivity(new Intent(ChatActivity.this, CallActivity.class).putExtra("what", (video ? "Video" : "Voice") + " call to " + number));
            }
        };
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
