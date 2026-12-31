package org.makemytvmine.preview;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A TV app that opens other installed TV apps. Android still owns the Home key. */
public final class Home extends Activity {
    private static final int WHITE = 0xfff5fbff, MINT = 0xffa7f5d8;
    private static final int PICK_PHOTOS = 31, GRID = -1, PAGE_SIZE = 10;
    private final Map<String, Entry> apps = new LinkedHashMap<>();
    private final List<List<View>> rows = new ArrayList<>();
    private List<String> slots;
    private SharedPreferences preferences;
    private FrameLayout root, grid;
    private TextView heading;
    private Photos photos;
    private float scale;
    private boolean editing;
    private int page = GRID, selected = -1;

    private static final class Entry {
        final String key, label;
        final ResolveInfo launch;

        Entry(ResolveInfo info, String name) {
            key = info.activityInfo.packageName;
            label = name;
            launch = info;
        }
    }

    private int px(float value) {
        return Math.round(value * scale);
    }

    private void place(FrameLayout parent, View view, int x, int y, int w, int h) {
        FrameLayout.LayoutParams frame = new FrameLayout.LayoutParams(px(w), px(h));
        frame.leftMargin = px(x);
        frame.topMargin = px(y);
        parent.addView(view, frame);
    }

    private void style(TextView view, int size, int color, int gravity) {
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setTextColor(color);
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * scale);
        view.setSingleLine();
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setGravity(gravity | Gravity.CENTER_VERTICAL);
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        preferences = getSharedPreferences("favorites", MODE_PRIVATE);
        android.util.DisplayMetrics display = getResources().getDisplayMetrics();
        scale = Math.min(display.widthPixels / 960f, display.heightPixels / 540f);

        root = new FrameLayout(this);
        root.setBackgroundColor(0xff081624);
        setContentView(root);
        FrameLayout stage = new FrameLayout(this);
        stage.setBackground(new Sky());
        root.addView(stage, new FrameLayout.LayoutParams(px(960), px(540), Gravity.CENTER));

        heading = new TextView(this);
        style(heading, 28, WHITE, Gravity.LEFT);
        place(stage, heading, 50, 28, 548, 44);
        TextClock clock = new TextClock(this);
        style(clock, 19, WHITE, Gravity.RIGHT);
        clock.setFormat12Hour("EEE, MMM d     h:mm a");
        clock.setFormat24Hour("EEE, MMM d     HH:mm");
        place(stage, clock, 610, 30, 300, 40);

        grid = new FrameLayout(this);
        grid.setClipChildren(false);
        place(stage, grid, 0, 0, 960, 540);
        photos = new Photos(this, root);
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }

    @Override protected void onResume() {
        super.onResume();
        if (photos.active()) return;
        int focus = 0, i = 0;
        for (List<View> row : rows) for (View v : row) {
            if (v.hasFocus()) focus = i;
            i++;
        }
        discover();
        render(focus);
    }

    @Override protected void onStop() {
        photos.close();
        super.onStop();
    }

    @Override protected void onDestroy() {
        photos.close();
        super.onDestroy();
    }

    private void discover() {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<Entry> installed = new ArrayList<>();
        for (ResolveInfo result : getPackageManager().queryIntentActivities(query, 0)) {
            ActivityInfo activity = result.activityInfo;
            if (activity == null || !activity.exported || !activity.enabled ||
                    activity.packageName.equals(getPackageName())) continue;
            CharSequence label = result.loadLabel(getPackageManager());
            installed.add(new Entry(result, label == null ? activity.packageName : label.toString()));
        }
        installed.sort((a, b) -> a.label.compareToIgnoreCase(b.label));
        apps.clear();
        for (Entry entry : installed) apps.putIfAbsent(entry.key, entry);

        List<String> saved = new ArrayList<>();
        for (int i = 0; i < Favorites.COUNT; i++) saved.add(preferences.getString("slot" + i, ""));
        slots = Favorites.restore(apps.keySet(), saved);
    }

    private void choose(Entry entry) {
        if (selected >= 0) {
            Favorites.choose(slots, selected, entry.key);
            SharedPreferences.Editor preference = preferences.edit();
            for (int i = 0; i < slots.size(); i++) preference.putString("slot" + i, slots.get(i));
            preference.apply();
            int focus = selected;
            selected = page = GRID;
            render(focus);
            return;
        }
        open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                .setClassName(entry.key, entry.launch.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (RuntimeException unavailable) {
            Toast.makeText(this, "Unavailable on this TV", Toast.LENGTH_SHORT).show();
        }
    }

    private void pick(int slot) {
        if (apps.isEmpty()) {
            Toast.makeText(this, "No other TV apps were found", Toast.LENGTH_SHORT).show();
            return;
        }
        selected = slot;
        page = 0;
        render(0);
    }

    private void render(int focus) {
        rows.clear();
        grid.removeAllViews();
        if (page == GRID) favorites();
        else allApps();
        connect(focus);
    }

    private void favorites() {
        heading.setText(editing ? "Choose a favorite to change" : "Home");
        for (int i = 0; i < 6; i++) {
            if (i % 3 == 0) rows.add(new ArrayList<>());
            int x = 50 + (i % 3) * 294, y = 95 + (i / 3) * 170;
            final int index = i;
            if (i == 5) {
                tile(editing ? "Done" : "All apps", null, x, y, 272, 153, () -> {
                    if (editing) {
                        editing = false;
                        render(0);
                    } else {
                        page = 0;
                        render(0);
                    }
                });
            } else {
                Entry entry = apps.get(slots.get(i));
                tile(entry == null ? "+ Add app" : entry.label, entry, x, y, 272, 153, () -> {
                    if (editing || entry == null) pick(index);
                    else choose(entry);
                });
            }
        }
        if (!editing) {
            rows.add(new ArrayList<>());
            tile("Edit favorites", null, 175, 446, 194, 47, () -> {
                editing = true;
                render(0);
            });
            tile("Photos", null, 383, 446, 194, 47, this::pickPhotos);
            tile("Settings", null, 591, 446, 194, 47, () -> open(new Intent(Settings.ACTION_SETTINGS)));
        }
    }

    private void allApps() {
        List<Entry> list = new ArrayList<>(apps.values());
        int pages = Math.max(1, (list.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.min(page, pages - 1);
        String label = selected < 0 ? "All apps" : "Pick an app for slot " + (selected + 1);
        heading.setText(label + "     " + (page + 1) + " / " + pages);
        int offset = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && offset + i < list.size(); i++) {
            if (i % 5 == 0) rows.add(new ArrayList<>());
            Entry e = list.get(offset + i);
            tile(e.label, e, 50 + (i % 5) * 174, 117 + (i / 5) * 125, 164, 92, () -> choose(e));
        }
        if (list.isEmpty()) {
            TextView empty = new TextView(this);
            style(empty, 19, WHITE, Gravity.CENTER);
            empty.setText("No other TV apps were found");
            place(grid, empty, 50, 160, 860, 64);
        }
        rows.add(new ArrayList<>());
        if (page > 0) tile("Previous", null, 175, 405, 194, 47, () -> {
            page--;
            render(0);
        });
        tile("Back", null, 383, 405, 194, 47, this::onBackPressed);
        if (page + 1 < pages) tile("Next", null, 591, 405, 194, 47, () -> {
            page++;
            render(0);
        });
    }

    private void tile(String label, Entry entry, int x, int y, int w, int h, Runnable click) {
        FrameLayout tile = new FrameLayout(this);
        tile.setId(View.generateViewId());
        tile.setFocusable(true);
        tile.setContentDescription(label);
        tile.setOnClickListener(v -> click.run());
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(px(10));
        shape.setColor(entry == null ? 0xff204056 : 0xff203247);
        tile.setBackground(shape);
        tile.setClipToOutline(true);

        Drawable banner = null;
        if (entry != null) {
            // Use assets provided by the installed app. A missing banner falls back to text.
            try {
                ActivityInfo info = entry.launch.activityInfo;
                banner = info.loadBanner(getPackageManager());
                if (banner == null) banner = info.applicationInfo.loadBanner(getPackageManager());
            } catch (RuntimeException ignored) {}
        }
        if (banner == null) {
            TextView text = new TextView(this);
            style(text, h < 60 ? 17 : w < 200 ? 18 : 24, WHITE, Gravity.CENTER);
            text.setPadding(px(9), 0, px(9), 0);
            text.setText(label);
            tile.addView(text);
        } else {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setImageDrawable(banner);
            tile.addView(image);
        }

        GradientDrawable outline = new GradientDrawable();
        outline.setCornerRadius(px(10));
        outline.setColor(Color.TRANSPARENT);
        outline.setStroke(px(1), 0x38ffffff);
        tile.setForeground(outline);
        tile.setOnFocusChangeListener((v, focused) -> {
            outline.setStroke(px(focused ? 4 : 1), focused ? MINT : 0x38ffffff);
            float zoom = focused ? 1.035f : 1;
            v.animate().scaleX(zoom).scaleY(zoom).setDuration(100).start();
        });
        rows.get(rows.size() - 1).add(tile);
        place(grid, tile, x, y, w, h);
    }

    private void connect(int focus) {
        // Explicit neighbors keep every row reachable on an incomplete final page.
        View initial = rows.get(0).get(0);
        for (int i = 0; i < rows.size(); i++) {
            List<View> row = rows.get(i);
            List<View> up = rows.get(Math.max(0, i - 1));
            List<View> down = rows.get(Math.min(i + 1, rows.size() - 1));
            for (int j = 0; j < row.size(); j++) {
                View view = row.get(j);
                if (focus-- == 0) initial = view;
                view.setNextFocusLeftId(row.get(Math.max(0, j - 1)).getId());
                view.setNextFocusRightId(row.get(Math.min(j + 1, row.size() - 1)).getId());
                view.setNextFocusUpId(up.get(Favorites.column(j, row.size(), up.size())).getId());
                view.setNextFocusDownId(down.get(Favorites.column(j, row.size(), down.size())).getId());
            }
        }
        initial.requestFocus();
    }

    @Override public void onBackPressed() {
        if (photos.active()) {
            photos.close();
            render(7);
        } else if (page >= 0) {
            int focus = selected < 0 ? 5 : selected;
            page = selected = GRID;
            render(focus);
        } else if (editing) {
            editing = false;
            render(6);
        } else {
            finish();
        }
    }

    private void pickPhotos() {
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
                .addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        try {
            startActivityForResult(pick, PICK_PHOTOS);
        } catch (RuntimeException noPicker) {
            Toast.makeText(this, "No image picker available on this TV", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == PICK_PHOTOS && result == RESULT_OK && data != null) photos.open(data);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (photos.active() && photos.handle(event)) return true;
        return super.dispatchKeyEvent(event);
    }
}
