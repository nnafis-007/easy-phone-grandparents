package io.github.nnafis007.easyphone;

import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class EditVideoActivity extends EditActivity {
    private Store.Video video;
    private EditText link, title;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        video = store.video(getIntent().getLongExtra("id", 0));
        boolean isNew = video == null;
        if (isNew) {
            video = new Store.Video();
            video.id = System.currentTimeMillis();
        }
        start(getString(isNew ? R.string.add_video : R.string.tab_video));
        link = field(R.string.link, video.url, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        button(R.string.fetch, Ui.BLUE, new Runnable() { @Override public void run() { fetch(); } });
        title = field(R.string.title, video.title, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form.addView(new android.view.View(this), Ui.lp(1, ui.dp(12), 0));
        picture(true, store.picture(video.id));
        button(R.string.save, Ui.GREEN, new Runnable() { @Override public void run() { save(); } });
        if (!isNew) deleteButton(video.title, new Runnable() {
            @Override public void run() { store.deleteVideo(video.id); }
        });
    }

    private void save() {
        if (Links.youtube(value(link)).kind == Links.NONE) { toast(R.string.bad_link); return; }
        if (value(title).isEmpty()) { toast(R.string.need_title); return; }
        video.url = Links.cleanUrl(value(link));
        video.title = value(title);
        store.save(video);
        keepPicture(video.id);
        finish();
    }

    /** YouTube's public oEmbed address gives the title and thumbnail without an account. */
    private void fetch() {
        final Links.Yt yt = Links.youtube(value(link));
        if (yt.kind == Links.NONE) { toast(R.string.bad_link); return; }
        if (yt.kind == Links.OTHER) { toast(R.string.fetch_fail); return; }
        final String page = yt.kind == Links.VIDEO ? "https://www.youtube.com/watch?v=" + yt.id
                : "https://www.youtube.com/playlist?list=" + yt.id;
        new Thread(new Runnable() {
            @Override public void run() {
                String name = null;
                boolean pic = false;
                try {
                    JSONObject o = new JSONObject(text("https://www.youtube.com/oembed?format=json&url=" + Uri.encode(page)));
                    name = o.getString("title");
                    pic = Pictures.shrink(open(o.getString("thumbnail_url")), EditVideoActivity.this, draft);
                } catch (IOException | JSONException ignored) {
                    // Reported below.
                }
                final String found = name;
                final boolean gotPic = pic;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (found == null) { toast(R.string.fetch_fail); return; }
                        title.setText(found);
                        if (gotPic) showPicture(draft);
                    }
                });
            }
        }).start();
    }

    private static InputStream open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        return c.getInputStream();
    }

    private static String text(String url) throws IOException {
        InputStream in = open(url);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
