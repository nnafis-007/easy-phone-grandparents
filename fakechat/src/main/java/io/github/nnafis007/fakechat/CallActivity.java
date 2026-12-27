package io.github.nnafis007.fakechat;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

public class CallActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView t = new TextView(this);
        t.setId(R.id.end_call_button);
        t.setText("TEST STAND-IN\n" + getIntent().getStringExtra("what"));
        t.setTextSize(28);
        t.setGravity(Gravity.CENTER);
        setContentView(t);
    }
}
