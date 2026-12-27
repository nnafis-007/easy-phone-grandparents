package io.github.nnafis007.easyphone;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;

/** Plain list of installed apps, for the family helper. */
public class AppsActivity extends BaseActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        final PackageManager pm = getPackageManager();
        final List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        LinearLayout root = ui.column();
        root.addView(ui.header(getString(R.string.all_apps)));
        ListView list = new ListView(this);
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return apps.size(); }
            @Override public Object getItem(int i) { return apps.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View old, ViewGroup parent) {
                LinearLayout r = (LinearLayout) old;
                if (r == null) {
                    r = ui.row();
                    r.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(10));
                    r.addView(new ImageView(AppsActivity.this), ui.lpm(ui.dp(44), ui.dp(44), 0, 0, 0, 16, 0));
                    r.addView(ui.text("", 18, Ui.INK, false));
                }
                ((ImageView) r.getChildAt(0)).setImageDrawable(apps.get(i).loadIcon(pm));
                ((TextView) r.getChildAt(1)).setText(apps.get(i).loadLabel(pm));
                return r;
            }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> l, View v, int i, long id) {
                ResolveInfo r = apps.get(i);
                Intent open = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(r.activityInfo.packageName, r.activityInfo.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (!Calls.start(AppsActivity.this, open)) toast(R.string.cannot_open);
            }
        });
        root.addView(list, Ui.lp(Ui.MATCH, 0, 1));
        setContentView(root);
    }
}
