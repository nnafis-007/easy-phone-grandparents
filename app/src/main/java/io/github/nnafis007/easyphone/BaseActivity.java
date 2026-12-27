package io.github.nnafis007.easyphone;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.Toast;

import java.util.Locale;

abstract class BaseActivity extends Activity {
    Store store;
    Ui ui;

    @Override protected void attachBaseContext(Context base) {
        String lang = new Store(base).language();
        if (!lang.isEmpty()) {
            Configuration c = new Configuration(base.getResources().getConfiguration());
            Locale.setDefault(new Locale(lang));  // the clock reads this one
            c.setLocale(Locale.getDefault());
            base = base.createConfigurationContext(c);
        }
        super.attachBaseContext(base);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        ui = new Ui(this);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    void toast(int res) { toast(getString(res)); }
}
