package io.github.nnafis007.easyphone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Copies chosen pictures into the app, shrunk and turned the right way up. Call off the main thread. */
final class Pictures {
    private Pictures() {}

    static boolean copy(Context c, Uri from, File to) {
        try {
            return shrink(c.getContentResolver().openInputStream(from), c, to);
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    static boolean shrink(InputStream in, Context c, File to) throws IOException {
        if (in == null) return false;
        File raw = File.createTempFile("pic", null, c.getCacheDir());
        try {
            OutputStream out = new FileOutputStream(raw);
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            out.close();

            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(raw.getPath(), o);
            int big = Math.max(o.outWidth, o.outHeight);
            if (big <= 0) return false;
            o.inJustDecodeBounds = false;
            o.inSampleSize = 1;
            while (big / (o.inSampleSize * 2) >= 800) o.inSampleSize *= 2;
            Bitmap b = BitmapFactory.decodeFile(raw.getPath(), o);
            if (b == null) return false;

            int turn = 0;
            try {
                int e = new ExifInterface(raw.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                turn = e == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : e == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                        : e == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            } catch (IOException ignored) {
                // Not every format carries a rotation.
            }
            float scale = Math.min(1f, 1000f / Math.max(b.getWidth(), b.getHeight()));
            Matrix m = new Matrix();
            m.postScale(scale, scale);
            m.postRotate(turn);
            b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            OutputStream jpg = new FileOutputStream(to);
            boolean ok = b.compress(Bitmap.CompressFormat.JPEG, 88, jpg);
            jpg.close();
            return ok;
        } finally {
            in.close();
            raw.delete();
        }
    }
}
