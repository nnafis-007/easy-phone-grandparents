package io.github.nnafis007.easyphone;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** All installed apps. Opens from the home screen, or returns the chosen app when picking one. */
public class AppsActivity extends BaseActivity {
    private static final class App {
        ComponentName name;
        String label;
        Drawable icon;
    }

    private static List<App> apps = new ArrayList<>();  // kept so the drawer opens at once next time
    private boolean picking;
    private GridView grid;
    private float downX, downY;
    private boolean atTop;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        picking = getIntent().getBooleanExtra("pick", false);
        LinearLayout root = ui.column();
        root.setBackgroundColor(Ui.BG);
        root.addView(ui.header(getString(picking ? R.string.choose_app : R.string.apps)));
        grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(ui.dp(8));
        grid.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(16));
        grid.setClipToPadding(false);
        grid.setAdapter(cells);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> l, View v, int i, long id) { choose(apps.get(i)); }
        });
        root.addView(grid, Ui.lp(Ui.MATCH, 0, 1));
        setContentView(root);
        load();
    }

    private void choose(App a) {
        if (picking) {
            setResult(RESULT_OK, new Intent().putExtra("app", a.name.flattenToString()));
            finish();
        } else if (!Calls.start(this, open(a.name))) {
            toast(R.string.cannot_open);
        }
    }

    static Intent open(ComponentName c) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(c)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }

    private void load() {
        final Context c = getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                PackageManager pm = c.getPackageManager();
                final List<App> found = new ArrayList<>();
                for (ResolveInfo r : pm.queryIntentActivities(
                        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
                    if (r.activityInfo.packageName.equals(c.getPackageName())) continue;
                    App a = new App();
                    a.name = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
                    a.label = String.valueOf(r.loadLabel(pm));
                    a.icon = r.loadIcon(pm);
                    found.add(a);
                }
                final Collator order = Collator.getInstance();
                Collections.sort(found, new Comparator<App>() {
                    @Override public int compare(App x, App y) { return order.compare(x.label, y.label); }
                });
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        apps = found;
                        cells.notifyDataSetChanged();
                    }
                });
            }
        }).start();
    }

    private final BaseAdapter cells = new BaseAdapter() {
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int i) { return apps.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View old, ViewGroup parent) {
            LinearLayout cell = (LinearLayout) old;
            if (cell == null) {
                cell = ui.column();
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(ui.dp(2), ui.dp(8), ui.dp(2), ui.dp(4));
                cell.addView(new ImageView(AppsActivity.this), Ui.lp(ui.dp(58), ui.dp(58), 0));
                TextView t = ui.text("", 14, Ui.INK, false);
                t.setGravity(Gravity.CENTER);
                t.setLines(2);
                t.setEllipsize(TextUtils.TruncateAt.END);
                t.setPadding(0, ui.dp(4), 0, 0);
                cell.addView(t, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            }
            ((ImageView) cell.getChildAt(0)).setImageDrawable(apps.get(i).icon);
            ((TextView) cell.getChildAt(1)).setText(apps.get(i).label);
            return cell;
        }
    };

    /** Pulling down from the top of the list closes the drawer. */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX();
            downY = e.getRawY();
            atTop = !grid.canScrollVertically(-1);
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP && atTop) {
            float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
            if (dy > ui.dp(110) && dy > 2 * Math.abs(dx)) {
                e.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(e);
                finish();
                return true;
            }
        }
        return super.dispatchTouchEvent(e);
    }

    @Override public void finish() {
        super.finish();
        overridePendingTransition(R.anim.stay, R.anim.drawer_out);
    }
}
