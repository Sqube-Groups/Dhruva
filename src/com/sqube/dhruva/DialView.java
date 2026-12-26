package com.sqube.dhruva;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.View;
import android.widget.FrameLayout;
import java.util.function.Consumer;

/**
 * The dial, in three layers: a still plate that catches the light, a rose that turns, and what moves on top.
 * Plate and rose are drawn once and kept as pictures, which saves battery.
 */
final class DialView extends FrameLayout {
    private static final String[] LETTERS = {"N", "E", "S", "W"};

    private final Look look;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring = new RectF();
    private final Path path = new Path();
    private final View rose;
    private double heading, right, top, lock = Double.NaN, target = Double.NaN, sun = Double.NaN;
    private boolean level, working;
    private float cx, cy, r;

    DialView(Context c, Look look) {
        super(c);
        this.look = look;
        line.setStyle(Paint.Style.STROKE);
        text.setTextAlign(Paint.Align.CENTER);
        layer(this::plate);
        rose = layer(this::rose);
        setClickable(true);
        setFocusable(true);
    }

    private View layer(Consumer<Canvas> draw) {
        View v = new View(getContext()) {
            @Override protected void onDraw(Canvas c) {
                if (r > 0) draw.accept(c);
            }
        };
        v.setLayerType(LAYER_TYPE_HARDWARE, null);
        addView(v);
        return v;
    }

    void pose(double heading, double right, double top, boolean level) {
        if (working && Math.abs(Angle.turn(this.heading, heading)) < 0.04 && Math.abs(this.right - right) < 0.05 && Math.abs(this.top - top) < 0.05 && this.level == level) return;
        this.heading = heading;
        this.right = right;
        this.top = top;
        this.level = level;
        working = true;
        rose.setRotation((float) -heading);
        invalidate();
    }

    /** Directions to mark on the dial, NaN for none. */
    void marks(double lock, double target, double sun) {
        if (same(this.lock, lock) && same(this.target, target) && same(this.sun, sun)) return;
        this.lock = lock;
        this.target = target;
        this.sun = sun;
        invalidate();
    }

    private static boolean same(double a, double b) {
        return Double.compare(a, b) == 0 || Math.abs(a - b) < 0.02;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        cx = w / 2f;
        cy = h / 2f;
        r = Math.min(w, h) / 2f;
        ring.set(cx - r * 0.7525f, cy - r * 0.7525f, cx + r * 0.7525f, cy + r * 0.7525f);
    }

    /** The body of the compass, lit from the top left. */
    private void plate(Canvas c) {
        int s = look.shine, m = look.metal;
        fill.setShader(new SweepGradient(cx, cy, new int[] {m, m, s, m, s, m, m}, new float[] {0, 0.12f, 0.36f, 0.5f, 0.64f, 0.8f, 1}));
        c.drawCircle(cx, cy, r * 0.995f, fill);
        fill.setShader(new RadialGradient(cx - r * 0.25f, cy - r * 0.35f, r * 1.35f, look.plate, look.edge, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r * 0.965f, fill);
        fill.setShader(null);
        line.setColor(0x30000000);
        line.setStrokeWidth(r * 0.012f);
        c.drawCircle(cx, cy, r * 0.96f, line); // a soft edge where the plate meets the metal
    }

    private void rose(Canvas c) {
        for (int i = 4; i < 8; i++) point(c, i * 90 + 45, 0.30f, false);
        for (int i = 0; i < 4; i++) point(c, i * 90, 0.45f, i == 0);

        line.setStrokeCap(Paint.Cap.BUTT);
        text.setTypeface(Look.font(getContext(), 400));
        text.setTextSize(r * 0.082f);
        for (int d = 0; d < 360; d++) {
            boolean big = d % 30 == 0, half = d % 5 == 0;
            line.setColor(big ? look.large : half ? look.middle : look.small);
            line.setStrokeWidth(r * (big ? 0.015f : half ? 0.0085f : 0.0055f));
            c.drawLine(cx, cy - r * 0.79f, cx, cy - r * (half ? 0.715f : 0.745f), line);
            if (d == 0) {
                pointer(c, 0.925f, 0.825f, 0.055f, look.north);
            } else if (big) {
                text.setColor(look.middle);
                c.drawText(String.valueOf(d), cx, cy - r * 0.84f, text);
            }
            c.rotate(1, cx, cy);
        }
    }

    /** One point of the star, with a light and a dark side. */
    private void point(Canvas c, int at, float tip, boolean north) {
        c.save();
        c.rotate(at, cx, cy);
        for (int side = -1; side <= 1; side += 2) {
            path.rewind();
            path.moveTo(cx, cy);
            path.lineTo(cx, cy - r * tip);
            path.lineTo(cx + side * r * tip * 0.2f, cy - r * tip * 0.2f);
            path.close();
            fill.setColor(north ? (side < 0 ? look.north : mix(look.north, 0xFF000000, 0.28f)) : side < 0 ? look.starLight : look.starDark);
            c.drawPath(path, fill);
        }
        c.restore();
    }

    private static int mix(int a, int b, float part) {
        int out = 0xFF;
        for (int s = 16; s >= 0; s -= 8) out = out << 8 | Math.round((a >> s & 255) * (1 - part) + (b >> s & 255) * part);
        return out;
    }

    @Override protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        if (r <= 0) return;
        c.save();
        c.rotate((float) -heading, cx, cy);
        text.setTypeface(Look.font(getContext(), 600));
        text.setTextSize(r * 0.15f);
        for (int i = 0; i < 4; i++) upright(c, LETTERS[i], i * 90, 0.545f, i == 0 ? look.north : look.large);

        line.setStrokeCap(Paint.Cap.BUTT);
        if (!Double.isNaN(lock)) {
            double off = Angle.turn(lock, heading);
            line.setStrokeWidth(r * 0.075f);
            line.setColor((Math.abs(off) < 2 ? look.mark : look.north) & 0xA0FFFFFF);
            c.drawArc(ring, (float) lock - 90, (float) off, false, line);
            c.save();
            c.rotate((float) lock, cx, cy);
            line.setStrokeWidth(r * 0.022f);
            line.setColor(look.mark);
            c.drawLine(cx, cy - r * 0.7f, cx, cy - r * 0.81f, line);
            c.restore();
        }
        line.setStrokeCap(Paint.Cap.ROUND);
        if (!Double.isNaN(sun)) {
            c.save();
            c.rotate((float) sun, cx, cy);
            float y = cy - r * 0.66f;
            int gold = look == Look.NIGHT ? 0xFFFFC531 : 0xFFD07A00;
            fill.setColor(gold);
            c.drawCircle(cx, y, r * 0.026f, fill);
            line.setColor(gold);
            line.setStrokeWidth(r * 0.01f);
            for (int i = 0; i < 8; i++) {
                c.drawLine(cx, y - r * 0.04f, cx, y - r * 0.054f, line);
                c.rotate(45, cx, y);
            }
            c.restore();
        }
        if (!Double.isNaN(target)) {
            c.save();
            c.rotate((float) target, cx, cy);
            pointer(c, 0.71f, 0.635f, 0.055f, look.mark);
            c.restore();
        }
        c.restore();

        // The fixed line that shows the heading.
        line.setColor(look.large);
        line.setStrokeWidth(r * 0.022f);
        c.drawLine(cx, cy - r * 0.82f, cx, cy - r * 0.67f, line);

        // The level: when the phone lies flat, the moving circle sits inside the fixed one.
        double tilt = Math.hypot(right, top);
        float seen = (float) Math.max(0, Math.min(1, (50 - tilt) / 15));
        int colour = level ? look.mark : look.large;
        fill.setColor(look.edge);
        fill.setAlpha(200);
        c.drawCircle(cx, cy, r * 0.115f, fill);
        if (working && seen > 0) {
            float pull = tilt < 0.01 ? 0 : (float) (Math.min(1, tilt / 40) / tilt) * r * 0.3f;
            fill.setColor(colour);
            fill.setAlpha((int) (seen * (level ? 190 : 105)));
            c.drawCircle(cx + (float) right * pull, cy - (float) top * pull, r * 0.095f, fill);
        }
        line.setColor(colour);
        line.setStrokeWidth(r * 0.01f);
        c.drawCircle(cx, cy, r * 0.115f, line);
        c.drawLine(cx - r * 0.035f, cy, cx + r * 0.035f, cy, line);
        c.drawLine(cx, cy - r * 0.035f, cx, cy + r * 0.035f, line);
    }

    /** A triangle with its tip at one radius and its base at another. */
    private void pointer(Canvas c, float tip, float base, float half, int colour) {
        path.rewind();
        path.moveTo(cx, cy - r * tip);
        path.lineTo(cx - r * half, cy - r * base);
        path.lineTo(cx + r * half, cy - r * base);
        path.close();
        fill.setColor(colour);
        c.drawPath(path, fill);
    }

    /** Letters stay upright while the dial turns. */
    private void upright(Canvas c, String s, int at, float radius, int colour) {
        c.save();
        c.rotate(at, cx, cy);
        c.rotate((float) heading - at, cx, cy - r * radius);
        text.setColor(colour);
        c.drawText(s, cx, cy - r * radius - (text.ascent() + text.descent()) / 2, text);
        c.restore();
    }
}
