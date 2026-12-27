package io.github.nnafis007.easyphone;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;

/** Small helpers so every screen shares the same big, high-contrast look. */
final class Ui {
    static final int BG = 0xFFEDF1F5, INK = 0xFF101C2B, MUTED = 0xFF4A5868, WHITE = Color.WHITE;
    static final int BLUE = 0xFF1F5FBF, GREEN = 0xFF17734A, PURPLE = 0xFF6338B5, RED = 0xFFC22A20, AMBER = 0xFF9A5B00;
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int[] FACES = {BLUE, GREEN, PURPLE, RED, AMBER};

    private final Activity a;
    private final float density;

    Ui(Activity a) {
        this.a = a;
        density = a.getResources().getDisplayMetrics().density;
    }

    int dp(float v) { return Math.round(v * density); }

    Drawable box(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    Drawable button(int color, float radius) {
        int wave = color == WHITE || color == BG ? 0x22000000 : 0x55FFFFFF;
        return new RippleDrawable(ColorStateList.valueOf(wave), box(color, radius), null);
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    TextView text(CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    ImageView icon(int res) {
        ImageView i = new ImageView(a);
        i.setImageResource(res);
        return i;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) { return new LinearLayout.LayoutParams(w, h, weight); }

    LinearLayout.LayoutParams lpm(int w, int h, float weight, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    /** Runs once per tap; shaky double taps are ignored. */
    static void tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() {
            long last;
            @Override public void onClick(View view) {
                long now = android.os.SystemClock.elapsedRealtime();
                if (now - last < 900) return;
                last = now;
                r.run();
            }
        });
    }

    /** Shrinks text until its longest word fits, for phones set to very large fonts. */
    void fit(TextView t, String longest, int widthPx) {
        float size = t.getTextSize();
        while (size > dp(14) && t.getPaint().measureText(longest) > widthPx) {
            size -= 2;
            t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    /** A thick track and a large round handle. */
    void bigSlider(SeekBar bar) {
        LayerDrawable track = new LayerDrawable(new Drawable[]{
                box(0xFFC9D3DE, 8), new ClipDrawable(box(BLUE, 8), Gravity.START, ClipDrawable.HORIZONTAL)});
        track.setId(0, android.R.id.background);
        track.setId(1, android.R.id.progress);
        for (int i = 0; i < 2; i++) {
            track.setLayerHeight(i, dp(16));
            track.setLayerGravity(i, Gravity.CENTER_VERTICAL | Gravity.FILL_HORIZONTAL);
        }
        int level = bar.getProgress();
        bar.setProgressDrawable(track);
        GradientDrawable handle = new GradientDrawable();
        handle.setShape(GradientDrawable.OVAL);
        handle.setColor(BLUE);
        handle.setStroke(dp(4), WHITE);
        handle.setSize(dp(44), dp(44));
        bar.setThumb(handle);
        bar.setThumbOffset(dp(4));
        bar.setSplitTrack(false);
        bar.setPadding(dp(22), 0, dp(22), 0);
        // The new drawables only pick up the level when it changes.
        bar.setProgress(level == 0 ? 1 : 0);
        bar.setProgress(level);
    }

    /** Icon beside text on a solid colour. */
    LinearLayout wide(int iconRes, String label, int color, float sp, Runnable r) {
        LinearLayout l = row();
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(16), dp(12), dp(16), dp(12));
        l.setBackground(button(color, 20));
        int fg = color == WHITE ? INK : WHITE;
        if (iconRes != 0) {
            ImageView i = icon(iconRes);
            if (color == WHITE) i.setColorFilter(INK);
            l.addView(i, lpm(dp(sp * 1.6f), dp(sp * 1.6f), 0, 0, 0, 12, 0));
        }
        l.addView(text(label, sp, fg, true));
        tap(l, r);
        return l;
    }

    /** Top bar with one large Back button. */
    View header(String title) {
        LinearLayout h = row();
        h.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout back = wide(R.drawable.ic_back, a.getString(R.string.back), INK, 20, new Runnable() {
            @Override public void run() { a.finish(); }
        });
        h.addView(back, lp(WRAP, dp(60), 0));
        TextView t = text(title, 22, INK, true);
        t.setPadding(dp(14), 0, 0, 0);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        h.addView(t, lp(0, WRAP, 1));
        return h;
    }

    /** Photo, or a coloured square with the first letter of the name. */
    FrameLayout face(File picture, String name, long id, float radius) {
        SquareFrame f = new SquareFrame(a);
        f.setBackground(box(FACES[(int) Math.abs(id % FACES.length)], radius));
        f.setClipToOutline(true);
        if (picture.exists()) {
            ImageView i = new ImageView(a);
            i.setScaleType(ImageView.ScaleType.CENTER_CROP);
            f.addView(i, new FrameLayout.LayoutParams(MATCH, MATCH));
            load(picture, i);
        } else {
            String s = name.trim();
            TextView t = text(s.isEmpty() ? "?" : s.substring(0, s.offsetByCodePoints(0, 1)).toUpperCase(), 56, WHITE, true);
            t.setGravity(Gravity.CENTER);
            f.addView(t, new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        return f;
    }

    void load(File file, ImageView into) { load(file, into, false); }

    /** @param trim cuts off the black bars YouTube adds to make its 480x360 thumbnails 4:3 */
    void load(final File file, final ImageView into, final boolean trim) {
        new Thread(new Runnable() {
            @Override public void run() {
                Bitmap raw = BitmapFactory.decodeFile(file.getPath());
                final Bitmap b = trim && raw != null && raw.getWidth() == 480 && raw.getHeight() == 360
                        ? Bitmap.createBitmap(raw, 0, 45, 480, 270) : raw;
                into.post(new Runnable() {
                    @Override public void run() { if (b != null) into.setImageBitmap(b); }
                });
            }
        }).start();
    }

    static final class SquareFrame extends FrameLayout {
        SquareFrame(Context c) { super(c); }
        @Override protected void onMeasure(int w, int h) { super.onMeasure(w, w); }
    }

    static final class WideFrame extends FrameLayout {
        WideFrame(Context c) { super(c); }
        @Override protected void onMeasure(int w, int h) {
            int px = MeasureSpec.getSize(w);
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(px * 9 / 16, MeasureSpec.EXACTLY));
        }
    }
}
