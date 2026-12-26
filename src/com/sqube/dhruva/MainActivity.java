package com.sqube.dhruva;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** The one screen of the app: dial, heading, place. */
public final class MainActivity extends Activity implements Choreographer.FrameCallback {
    private final Angle.Pose pose = new Angle.Pose();
    private final Angle.Needle needle = new Angle.Needle();
    private final Angle.Ticks ticks = new Angle.Ticks(5);
    private Prefs prefs;
    private Sensors sensors;
    private Locator locator;
    private Magnetic model;
    private Magnetic.Field field;

    private FrameLayout root;
    private DialView dial;
    private NumberView number;
    private TextView status, guide, place, more, north, height, slope, magnet;
    private LinearLayout goal;
    private TextView goalText;
    private Sheet sheet;

    private double right, top, heading, lock = Double.NaN, sun = Double.NaN;
    private Prefs.Place target;
    private double targetWay = Double.NaN;
    private float targetFar;
    private int shown = -1, quarters;
    private long lastFrame, lastTick, slow, strangeSince, askedAt;
    private boolean level, onCourse, running, opened;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = new Prefs(this);
        sensors = new Sensors(this);
        locator = new Locator(this, this::placeChanged);
        try {
            model = new Magnetic(getAssets().open("WMM2025.COF"));
        } catch (IOException e) {
            throw new IllegalStateException(e); // part of the app
        }
        if (saved != null) {
            lock = saved.getDouble("lock", Double.NaN);
            int at = saved.getInt("target", -1);
            if (at >= 0 && at < prefs.places.size()) target = prefs.places.get(at);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        build();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putDouble("lock", lock);
        out.putInt("target", prefs.places.indexOf(target));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!sensors.canWork()) return;
        needle.reset();
        sensors.start();
        locator.start();
        running = true;
        lastFrame = 0;
        slow = 0;
        placeChanged();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override protected void onPause() {
        super.onPause();
        running = false;
        Choreographer.getInstance().removeFrameCallback(this);
        sensors.stop();
        locator.stop();
    }

    @Override protected void onDestroy() {
        if (sheet != null) sheet.dismiss();
        super.onDestroy();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (sheet != null) sheet.dismiss();
        build();
    }

    // ---- the screen

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView line(LinearLayout to, int sp, int colour) {
        TextView t = Sheet.text(this, "", sp, colour);
        t.setGravity(Gravity.CENTER);
        to.addView(t);
        return t;
    }

    private ImageButton icon(int picture, String name, Runnable tap) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(picture);
        b.setContentDescription(name);
        b.setImageTintList(android.content.res.ColorStateList.valueOf(Look.now.text));
        b.setBackground(Sheet.press(null));
        b.setOnClickListener(v -> tap.run());
        return b;
    }

    /** A card with a small heading, for one number. */
    private TextView tile(LinearLayout to, String name, Runnable tap) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(4), dp(10), dp(4), dp(10));
        box.setBackground(card());
        if (tap != null) box.setOnClickListener(v -> tap.run());
        TextView value = line(box, 20, Look.now.text);
        value.setTypeface(Look.font(this, 500));
        line(box, 13, Look.now.soft).setText(name);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        if (to.getChildCount() > 0) p.leftMargin = dp(8);
        to.addView(box, p);
        return value;
    }

    private android.graphics.drawable.Drawable card() {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Look.now.card);
        shape.setCornerRadius(dp(18));
        return Sheet.press(shape);
    }

    private void build() {
        shown = -1;
        int want = prefs.look();
        Look.now = prefs.on("red") ? Look.NIGHT : Look.ALL[want];
        bars(Look.now.light);
        getWindow().getDecorView().setBackgroundColor(Look.now.back);
        root = new FrameLayout(this);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            }
            return in;
        });
        setContentView(root);
        redden(root, prefs.on("red"));
        if (!sensors.canWork()) {
            TextView sorry = Sheet.text(this, "This phone has no magnetic sensor, so it can't work as a compass.\n\nOther compass apps can't show north on it either.", 19, Look.now.text);
            sorry.setGravity(Gravity.CENTER);
            sorry.setPadding(dp(32), 0, dp(32), 0);
            root.addView(sorry);
            return;
        }

        LinearLayout page = new LinearLayout(this), bar = new LinearLayout(this), info = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(4), dp(8), 0);
        bar.addView(icon(R.drawable.ic_places, "Places", this::places), dp(48), dp(48));
        status = Sheet.text(this, "", 15, Look.now.soft);
        status.setGravity(Gravity.CENTER);
        status.setMinHeight(dp(48));
        status.setOnClickListener(v -> accuracy());
        bar.addView(status, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(icon(R.drawable.ic_settings, "Settings", this::settings), dp(48), dp(48));
        page.addView(bar);

        dial = new DialView(this, Look.now);
        dial.setContentDescription("Compass. Tap to hold this direction.");
        dial.setOnClickListener(v -> toggleLock());

        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(16), 0, dp(16), dp(12));
        number = new NumberView(this);
        info.addView(number);
        north = line(info, 15, Look.now.soft);
        north.setMinHeight(dp(40));
        north.setBackground(Sheet.press(null));
        north.setOnClickListener(v -> northTapped());
        guide = line(info, 17, Look.now.soft);
        guide.setMinHeight(dp(28));

        goal = new LinearLayout(this);
        goal.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Look.now.accent & 0x33FFFFFF);
        pill.setCornerRadius(dp(18));
        goal.setBackground(pill);
        goal.setPadding(dp(16), 0, 0, 0);
        goalText = Sheet.text(this, "", 17, Look.now.text);
        goal.addView(goalText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        goal.addView(icon(R.drawable.ic_close, "Stop pointing", () -> aim(null)), dp(48), dp(48));
        info.addView(goal, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Sheet.gap(goal, 0, dp(8), 0, dp(4));

        LinearLayout spot = new LinearLayout(this);
        spot.setOrientation(LinearLayout.VERTICAL);
        spot.setGravity(Gravity.CENTER);
        spot.setMinimumHeight(dp(64));
        spot.setPadding(dp(12), dp(10), dp(12), dp(10));
        spot.setBackground(card());
        spot.setOnClickListener(v -> placeTapped());
        place = line(spot, 18, Look.now.text);
        place.setTypeface(Look.font(this, 500));
        more = line(spot, 13, Look.now.soft);
        info.addView(spot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Sheet.gap(spot, 0, dp(12), 0, dp(8));

        LinearLayout tiles = new LinearLayout(this);
        height = tile(tiles, "Above sea", () -> { if (locator.here == null) askForPlace(); });
        slope = tile(tiles, "Slope", null);
        magnet = tile(tiles, "Magnetism", this::accuracy);
        info.addView(tiles);

        ScrollView below = new ScrollView(this); // only scrolls with very large text
        below.addView(info);
        below.setVerticalScrollBarEnabled(false);
        below.setFillViewport(true);
        info.setGravity(Gravity.CENTER);
        Configuration c = getResources().getConfiguration();
        boolean wide = c.screenWidthDp > c.screenHeightDp;
        LinearLayout middle = new LinearLayout(this);
        middle.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        middle.setGravity(Gravity.CENTER);
        if (wide) {
            middle.addView(dial, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
            middle.addView(below, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        } else {
            int side = Math.min(dp(c.screenWidthDp - 24), dp(c.screenHeightDp * 0.52f));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(side, side);
            p.topMargin = p.bottomMargin = dp(8);
            middle.addView(dial, p);
            middle.addView(below, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        }
        page.addView(middle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(page);
        if (!opened) {
            opened = true;
            dial.setScaleX(0.9f);
            dial.setScaleY(0.9f);
            dial.setAlpha(0);
            dial.animate().scaleX(1).scaleY(1).alpha(1).setDuration(450).setInterpolator(new android.view.animation.DecelerateInterpolator(2));
        }
        placeChanged();
    }

    @SuppressWarnings("deprecation") private void bars(boolean light) {
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        View v = getWindow().getDecorView();
        v.setSystemUiVisibility(light ? v.getSystemUiVisibility() | flags : v.getSystemUiVisibility() & ~flags);
        if (Build.VERSION.SDK_INT < 35) {
            getWindow().setStatusBarColor(Look.now.back);
            getWindow().setNavigationBarColor(Look.now.back);
        }
    }

    /** Red light keeps eyes used to the dark. */
    static void redden(View v, boolean on) {
        if (!on) {
            v.setLayerType(View.LAYER_TYPE_NONE, null);
            return;
        }
        Paint p = new Paint();
        p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[] {
                0.35f, 0.4f, 0.15f, 0, 0,  0, 0, 0, 0, 0,  0, 0, 0, 0, 0,  0, 0, 0, 1, 0})));
        v.setLayerType(View.LAYER_TYPE_HARDWARE, p);
    }

    // ---- every frame

    @Override public void doFrame(long nanos) {
        if (!running) return;
        Choreographer.getInstance().postFrameCallback(this);
        double dt = lastFrame == 0 ? 0.016 : (nanos - lastFrame) / 1e9;
        lastFrame = nanos;
        long now = SystemClock.elapsedRealtime();
        if (now - slow > 500) {
            slow = now;
            slowly(now);
        }
        if (!sensors.ready) return;

        Angle.pose(sensors.matrix, quarters, pose);
        heading = needle.step(pose.heading + shift(), dt);
        double pull = 1 - Math.exp(-dt * 12);
        right += pull * (pose.right - right);
        top += pull * (pose.top - top);
        double tilt = Math.hypot(right, top);
        boolean flat = pose.faceUp && tilt < (level ? 1.5 : 1);
        if (flat && !level) bump();
        level = flat;
        dial.pose(heading, right, top, level);

        if (prefs.on("ticks")) {
            int mark = ticks.pass(heading);
            if (mark >= 0 && now - lastTick > 28) {
                lastTick = now;
                if (mark % 90 == 0) bump();
                else dial.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
        }
        int steady = Angle.steady(shown, heading);
        if (steady != shown) {
            shown = steady;
            number.show(steady);
        }
        set(slope, Math.round(Math.hypot(right, top)) + "°");
        guide();
    }

    private void bump() {
        if (prefs.on("ticks")) dial.performHapticFeedback(Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
    }

    private static void set(TextView t, String s) {
        if (!s.contentEquals(t.getText())) t.setText(s);
    }

    private static String side(double turn) {
        long d = Math.round(Math.abs(turn));
        return d < 2 ? "straight ahead" : d > 170 ? "behind you" : d + "° to the " + (turn > 0 ? "right" : "left");
    }

    private void guide() {
        if (Double.isNaN(lock)) {
            set(guide, "Tap the dial to hold a direction");
            guide.setTextColor(Look.now.soft);
        } else {
            double turn = Angle.turn(heading, lock);
            boolean good = Math.abs(turn) < 2;
            if (good && !onCourse) bump();
            onCourse = good;
            set(guide, "Holding " + (int) Angle.wrap(Math.round(lock)) + "° · " + (good ? "on course" : side(turn)));
            guide.setTextColor(good ? Look.now.accent : Look.now.off);
        }
        if (target != null) {
            String where;
            if (locator.here == null) where = "waiting for your location";
            else if (targetFar < Math.max(8, locator.here.getAccuracy())) where = "you are here";
            else where = Text.distance(targetFar, prefs.on("feet")) + " · " + side(Angle.turn(heading, targetWay));
            set(goalText, target.name + " · " + where);
        }
    }

    private void toggleLock() {
        lock = Double.isNaN(lock) && sensors.ready ? heading : Double.NaN;
        onCourse = true;
        dial.setContentDescription(Double.isNaN(lock) ? "Compass. Tap to hold this direction." : "Compass, holding a direction. Tap to let go.");
        bump();
        marks();
    }

    private void aim(Prefs.Place p) {
        target = p;
        placeChanged();
    }

    private void marks() {
        boolean near = target != null && locator.here != null && targetFar < Math.max(8, locator.here.getAccuracy());
        dial.marks(lock, target == null || near ? Double.NaN : targetWay, sun);
    }

    /** What has to be added to magnetic north for the north that is shown. */
    private double shift() {
        return trueNorth() ? field.declination : 0;
    }

    private boolean trueNorth() {
        return field != null && prefs.on("true_north");
    }

    /** Twice a second: things that change slowly. */
    private void slowly(long now) {
        quarters = quarterTurns();
        double low = field == null ? 20 : field.strength * 0.7, high = field == null ? 70 : field.strength * 1.3;
        boolean strange = !Double.isNaN(sensors.strength) && (sensors.strength < low || sensors.strength > high);
        if (!strange) strangeSince = 0;
        else if (strangeSince == 0) strangeSince = now;
        if (!sensors.ready) say("Starting", Look.now.soft);
        else if (sensors.quality == Sensors.POOR) say("Move the phone in a figure 8", Look.now.warn);
        else if (strange && now - strangeSince > 1000) say("Metal or magnet nearby", Look.now.warn);
        else say(sensors.quality == Sensors.GOOD ? "Good accuracy" : "Fair accuracy", Look.now.soft);

        set(magnet, Double.isNaN(sensors.strength) ? "–" : Math.round(sensors.strength) + " µT");
        double[] at = at();
        sun = Double.NaN;
        if (prefs.on("sun") && at != null) {
            Sun s = Sun.at(at[0], at[1], System.currentTimeMillis());
            if (s.height > -0.8) sun = Angle.wrap(s.direction - (trueNorth() ? 0 : field.declination));
        }
        marks();
    }

    @SuppressWarnings("deprecation") private int quarterTurns() {
        return getWindowManager().getDefaultDisplay().getRotation();
    }

    private void say(String s, int colour) {
        set(status, s);
        status.setTextColor(colour);
    }

    /** The current place, or the rough area from last time. Null when unknown. */
    private double[] at() {
        if (locator.here != null) return new double[] {locator.here.getLatitude(), locator.here.getLongitude()};
        double[] a = prefs.area();
        return Double.isNaN(a[0]) ? null : a;
    }

    private void placeChanged() {
        if (dial == null) return;
        Location l = locator.here;
        double[] at = at();
        if (l != null) prefs.area(l.getLatitude(), l.getLongitude());
        double before = shift();
        if (at != null) field = model.at(at[0], at[1], Double.isNaN(locator.height) ? 0 : locator.height / 1000, Magnetic.year(System.currentTimeMillis()));
        moveLock(before);

        if (!locator.allowed()) place.setText("Show my location");
        else if (!locator.switchedOn() && l == null) place.setText("Turn on phone location");
        else if (l == null) place.setText("Finding your location…");
        else set(place, Text.place(l.getLatitude(), l.getLongitude(), prefs.on("minutes")));
        boolean feet = prefs.on("feet");
        set(more, l != null ? "Within " + Text.distance(l.getAccuracy(), feet) + " · tap to save or share"
                : locator.allowed() ? "Outdoors is fastest" : "For true north, height and saved places");
        set(height, Double.isNaN(locator.height) ? "–" : Text.height(locator.height, feet));
        if (trueNorth()) set(north, "True north");
        else set(north, prefs.on("true_north") ? "Magnetic north" : "Magnetic north");

        goal.setVisibility(target == null ? View.GONE : View.VISIBLE);
        if (target != null && l != null) {
            float[] way = new float[2];
            Location.distanceBetween(l.getLatitude(), l.getLongitude(), target.lat, target.lon, way);
            targetFar = way[0];
            targetWay = Angle.wrap(way[1] - (trueNorth() ? 0 : field.declination));
        } else {
            targetWay = Double.NaN;
        }
        marks();
    }

    /** A held direction stays where it was in the world when the kind of north changes. */
    private void moveLock(double before) {
        double by = shift() - before;
        if (by == 0) return;
        if (!Double.isNaN(lock)) lock = Angle.wrap(lock + by);
        needle.reset();
    }

    // ---- taps

    private void northTapped() {
        if (field == null) {
            askForPlace();
            return;
        }
        north(!prefs.on("true_north"));
    }

    private void north(boolean real) {
        double before = shift();
        prefs.set("true_north", real);
        moveLock(before);
        placeChanged();
    }

    private void placeTapped() {
        Location l = locator.here;
        if (l == null) {
            askForPlace();
            return;
        }
        String shownText = Text.place(l.getLatitude(), l.getLongitude(), prefs.on("minutes")), plain = Text.plain(l.getLatitude(), l.getLongitude());
        Sheet s = open("Your location");
        s.note(shownText);
        s.button("Save this place", true, () -> { s.dismiss(); edit(null); });
        s.button("Copy", false, () -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Location", plain));
            if (Build.VERSION.SDK_INT < 33) toast("Copied");
            s.dismiss();
        });
        s.button("Share", false, () -> {
            s.dismiss();
            go(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, plain), null), "");
        });
        s.button("Open in a map app", false, () -> {
            s.dismiss();
            go(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + plain + "?q=" + plain)), "No map app found");
        });
        s.show();
    }

    private void go(Intent i, String missing) {
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            toast(missing);
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void askForPlace() {
        if (!locator.allowed()) {
            askedAt = SystemClock.elapsedRealtime();
            requestPermissions(new String[] {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
        } else if (!locator.switchedOn()) {
            go(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), "");
        } else {
            toast("Still looking. Outdoors is fastest.");
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (locator.allowed()) {
            if (running) locator.start();
            placeChanged();
        } else if (results.length > 0 && SystemClock.elapsedRealtime() - askedAt < 400) {
            // Android answered by itself, because it was refused before. Only the settings page can change it now.
            Sheet s = open("Location is off for Dhruva");
            s.note("The compass works without it. Location adds true north, your coordinates, height and saved places. It never leaves your phone.");
            s.button("Open settings", true, () -> {
                s.dismiss();
                go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)), "");
            });
            s.show();
        }
    }

    // ---- pages

    private Sheet open(String title) {
        if (sheet != null) sheet.dismiss();
        return sheet = new Sheet(this, title, prefs.on("red"));
    }

    private void accuracy() {
        Sheet s = open("Accuracy");
        s.note(sensors.quality == Sensors.POOR ? "The magnetic sensor needs a moment to adjust. Move the phone in a figure 8 a few times."
                : sensors.quality == Sensors.FAIR ? "The sensor works, but could be better. Move the phone in a figure 8 a few times." : "The phone reports that its magnetic sensor is well adjusted.");
        s.row("Magnetic field here", Double.isNaN(sensors.strength) ? "Not measured yet" : String.format(Locale.US, "%.0f µT", sensors.strength)
                + (field == null ? "" : String.format(Locale.US, " · should be about %.0f µT", field.strength)), null);
        if (field != null) s.row("True and magnetic north differ by", String.format(Locale.US, "%.1f° %s", Math.abs(field.declination), field.declination < 0 ? "west" : "east"), null);
        s.note("Magnets, cars, steel tables, speakers and some phone cases pull every compass off, on any phone. Take off a magnetic case and step away from metal.");
        s.show();
    }

    private void settings() {
        Sheet s = open("Settings");
        looks(s);
        s.toggle("True north", "As on maps. Off shows magnetic north.", prefs.on("true_north"), this::north);
        s.toggle("Ticks you can feel", "Every 5°, and stronger at N, E, S and W", prefs.on("ticks"), on -> prefs.set("ticks", on));
        s.toggle("Show the Sun", "Turn until the Sun mark is at the top. The real Sun should be there.", prefs.on("sun"), on -> prefs.set("sun", on));
        s.toggle("Red night screen", "Keeps your eyes used to the dark", prefs.on("red"), on -> {
            prefs.set("red", on);
            again();
        });
        s.toggle("Feet and miles", null, prefs.on("feet"), on -> { prefs.set("feet", on); placeChanged(); });
        s.toggle("Degrees, minutes, seconds", "For coordinates", prefs.on("minutes"), on -> { prefs.set("minutes", on); placeChanged(); });
        s.row("Privacy policy", null, this::privacy);
        s.note("Dhruva " + BuildConfig.VERSION_NAME + " · Made by Sqube\nMagnetic model: WMM2025 by NOAA and the British Geological Survey").setTextSize(14);
        s.show();
    }

    /** Three small dials to choose from. */
    private void looks(Sheet s) {
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < Look.ALL.length; i++) {
            Look l = Look.ALL[i];
            int at = i;
            boolean on = i == prefs.look();
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setPadding(dp(8), dp(12), dp(8), dp(8));
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(l.back);
            shape.setCornerRadius(dp(18));
            shape.setStroke(dp(on ? 2 : 1), on ? Look.now.accent : Look.now.soft & 0x60FFFFFF);
            box.setBackground(Sheet.press(shape));
            DialView small = new DialView(this, l);
            small.setClickable(false);
            small.setFocusable(false);
            small.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            small.pose(330, 0, 0, false);
            box.addView(small, dp(76), dp(76));
            TextView name = Sheet.text(this, l.name, 15, l.text);
            name.setPadding(0, dp(6), 0, 0);
            name.setGravity(Gravity.CENTER);
            box.addView(name);
            box.setContentDescription(l.name + " look" + (on ? ", chosen" : ""));
            box.setOnClickListener(v -> {
                prefs.look(at);
                prefs.set("red", false);
                again();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) p.leftMargin = dp(10);
            row.addView(box, p);
        }
        s.list.addView(row);
        Sheet.gap(row, 0, dp(4), 0, dp(10));
    }

    /** Draws everything in the new look, and keeps the settings open. */
    private void again() {
        sheet.getWindow().setWindowAnimations(0);
        build();
        settings();
        sheet.getWindow().setWindowAnimations(0);
    }

    private void privacy() {
        Sheet s = open("Privacy policy");
        try (InputStream in = getAssets().open("privacy.txt")) {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] part = new byte[4096];
            for (int n; (n = in.read(part)) > 0; ) all.write(part, 0, n);
            String text = all.toString("UTF-8");
            s.note(text.substring(text.indexOf('\n') + 1).trim()).setTextIsSelectable(true);
        } catch (IOException e) {
            throw new IllegalStateException(e); // part of the app
        }
        s.show();
    }

    private void places() {
        Sheet s = open("Places");
        if (prefs.places.isEmpty()) s.note("Save where you parked, your camp or your hotel. The compass then points back to it, without internet.");
        for (Prefs.Place p : prefs.places) {
            String more = Text.place(p.lat, p.lon, prefs.on("minutes"));
            if (locator.here != null) {
                float[] far = new float[1];
                Location.distanceBetween(locator.here.getLatitude(), locator.here.getLongitude(), p.lat, p.lon, far);
                more = Text.distance(far[0], prefs.on("feet")) + " away";
            }
            LinearLayout row = s.row(p.name, more, () -> {
                s.dismiss();
                aim(p);
                if (locator.here == null) askForPlace();
            });
            TextView change = Sheet.text(this, "Edit", 16, Look.now.accent);
            change.setGravity(Gravity.CENTER);
            change.setMinWidth(dp(56));
            change.setMinHeight(dp(48));
            change.setContentDescription("Edit " + p.name);
            change.setBackground(Sheet.press(null));
            change.setOnClickListener(v -> { s.dismiss(); edit(p); });
            row.addView(change);
        }
        s.button(locator.here == null ? "Add a place" : "Save this place", true, () -> { s.dismiss(); edit(null); });
        s.show();
    }

    private EditText field(Sheet s, String hint, String value, int type) {
        s.list.addView(Sheet.text(this, hint, 14, Look.now.soft));
        EditText e = new EditText(this);
        e.setTextSize(18);
        e.setTextColor(Look.now.text);
        e.setTypeface(Look.font(this, 400));
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Look.now.accent));
        e.setSingleLine(true);
        e.setInputType(type);
        e.setText(value);
        e.setMinHeight(dp(52));
        e.setContentDescription(hint);
        s.list.addView(e);
        return e;
    }

    /** A new place starts with the current location; other coordinates can be typed or pasted. */
    private void edit(Prefs.Place old) {
        Location l = locator.here;
        Sheet s = open(old == null ? "New place" : "Edit place");
        EditText name = field(s, "Name", old == null ? "" : old.name, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText where = field(s, "Coordinates", old != null ? Text.plain(old.lat, old.lon) : l == null ? "" : Text.plain(l.getLatitude(), l.getLongitude()), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (old == null && l == null) s.note("For example 12.9716, 77.5946");
        if (old == null && l != null && l.getAccuracy() > 30) s.note("Your location is only known to within " + Text.distance(l.getAccuracy(), prefs.on("feet")) + ". Wait outdoors for a better one if you need to find this place again.");
        s.button("Save", true, () -> {
            double[] at = Text.parse(where.getText().toString());
            if (at == null) {
                where.setError("Use numbers like 12.9716, 77.5946");
                return;
            }
            String typed = name.getText().toString().trim();
            Prefs.Place p = new Prefs.Place(typed.isEmpty() ? "Place " + (prefs.places.size() + 1) : typed, at[0], at[1]);
            int i = prefs.places.indexOf(old);
            if (i >= 0) prefs.places.set(i, p);
            else prefs.places.add(0, p);
            prefs.savePlaces();
            if (old == null || target == old) aim(old == null ? target : p);
            s.dismiss();
            places();
        });
        if (old != null) s.button("Delete", false, () -> new AlertDialog.Builder(this).setMessage("Delete " + old.name + "?")
                .setNegativeButton("Keep", null).setPositiveButton("Delete", (d, w) -> {
                    prefs.places.remove(old);
                    prefs.savePlaces();
                    if (target == old) aim(null);
                    s.dismiss();
                    places();
                }).show());
        s.show();
        if (old == null) name.requestFocus();
    }
}
