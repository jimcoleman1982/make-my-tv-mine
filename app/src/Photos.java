package org.makemytvmine.preview;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Read only picker-returned image URIs. No files, thumbnails or grants are persisted. */
final class Photos {
    private static final long INTERVAL_MS = 10_000;
    private final Activity host;
    private final FrameLayout parent;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable advance = () -> move(1);
    private ImageView screen;
    private ExecutorService decoder;
    private List<Uri> order;
    private int index, session;
    private boolean paused, loading;

    Photos(Activity host, FrameLayout parent) {
        this.host = host;
        this.parent = parent;
    }

    boolean active() { return screen != null; }

    void open(Intent data) {
        close();
        LinkedHashSet<Uri> chosen = new LinkedHashSet<>();
        add(chosen, data.getData());
        ClipData clips = data.getClipData();
        if (clips != null) {
            for (int i = 0; i < clips.getItemCount(); i++) add(chosen, clips.getItemAt(i).getUri());
        }
        if (chosen.isEmpty()) {
            toast("This picker did not return any readable images");
            return;
        }
        order = new ArrayList<>(chosen);
        Collections.shuffle(order);
        decoder = Executors.newSingleThreadExecutor();
        screen = new ImageView(host);
        screen.setBackgroundColor(Color.BLACK);
        screen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        parent.addView(screen, new FrameLayout.LayoutParams(-1, -1));
        index = -1;
        paused = loading = false;
        screen.setKeepScreenOn(true);
        toast("OK pauses • Arrows change photos • Back exits");
        move(1);
    }

    private static void add(LinkedHashSet<Uri> chosen, Uri value) {
        if (value != null && ContentResolver.SCHEME_CONTENT.equals(value.getScheme())) chosen.add(value);
    }

    void close() {
        session++;
        main.removeCallbacks(advance);
        if (decoder != null) decoder.shutdownNow();
        if (screen != null) {
            screen.setImageDrawable(null);
            parent.removeView(screen);
        }
        screen = null;
        order = null;
        decoder = null;
    }

    private void toast(String text) {
        Toast.makeText(host, text, Toast.LENGTH_SHORT).show();
    }

    boolean handle(KeyEvent event) {
        int key = event.getKeyCode();
        if (key != KeyEvent.KEYCODE_DPAD_CENTER && key != KeyEvent.KEYCODE_ENTER &&
                key != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE &&
                key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT &&
                key != KeyEvent.KEYCODE_DPAD_DOWN && key != KeyEvent.KEYCODE_DPAD_UP) return false;
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) return true;
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            move(key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
        } else if (key != KeyEvent.KEYCODE_DPAD_DOWN && key != KeyEvent.KEYCODE_DPAD_UP) {
            paused = !paused;
            screen.setKeepScreenOn(!paused);
            schedule();
            toast(paused ? "Paused" : "Playing");
        }
        return true;
    }

    private void schedule() {
        main.removeCallbacks(advance);
        if (!paused && !loading && order.size() > 1) main.postDelayed(advance, INTERVAL_MS);
    }

    private void move(int step) {
        if (!active() || loading) return;
        main.removeCallbacks(advance);
        loading = true;
        int job = session;
        int start = index;
        List<Uri> items = order;
        decoder.execute(() -> {
            int cursor = start;
            for (int i = 0; i < items.size(); i++) {
                if (Thread.currentThread().isInterrupted()) return;
                cursor = Math.floorMod(cursor + step, items.size());
                Bitmap photo = decode(items.get(cursor));
                if (photo == null) continue;
                final int position = cursor;
                main.post(() -> {
                    if (session != job || !active()) return;
                    loading = false;
                    index = position;
                    screen.setImageBitmap(photo);
                    schedule();
                });
                return;
            }
            main.post(() -> {
                if (session == job) {
                    close();
                    toast("The TV could not open those images");
                }
            });
        });
    }

    private Bitmap decode(Uri uri) {
        ContentResolver resolver = host.getContentResolver();
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            try (InputStream input = resolver.openInputStream(uri)) {
                BitmapFactory.decodeStream(input, null, options);
            }
            int longest = Math.max(options.outWidth, options.outHeight);
            if (longest < 1) return null;
            options.inSampleSize = 1;
            while (longest / options.inSampleSize > 2048) options.inSampleSize *= 2;
            options.inJustDecodeBounds = false;
            Bitmap image;
            try (InputStream input = resolver.openInputStream(uri)) {
                image = BitmapFactory.decodeStream(input, null, options);
            }
            if (image == null) return null;
            try (InputStream input = resolver.openInputStream(uri)) {
                int orientation = new ExifInterface(input).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                Matrix turn = new Matrix();
                switch (orientation) {
                    case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: turn.setScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_ROTATE_180: turn.setRotate(180); break;
                    case ExifInterface.ORIENTATION_FLIP_VERTICAL: turn.setScale(1, -1); break;
                    case ExifInterface.ORIENTATION_TRANSPOSE: turn.setRotate(90); turn.postScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_ROTATE_90: turn.setRotate(90); break;
                    case ExifInterface.ORIENTATION_TRANSVERSE: turn.setRotate(270); turn.postScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_ROTATE_270: turn.setRotate(270); break;
                    default: return image;
                }
                return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), turn, true);
            } catch (IOException | RuntimeException ignored) {
                // A provider can return a usable image without EXIF.
            }
            return image;
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }
}
