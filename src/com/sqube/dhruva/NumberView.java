package com.sqube.dhruva;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.View;

/** The large heading. A text field would lay out the whole page again at every degree. */
final class NumberView extends View {
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG), small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float gap;
    private String number = "", wind = "";

    NumberView(Context c) {
        super(c);
        big.setTypeface(Look.font(c, 250));
        small.setTypeface(Look.font(c, 300));
        big.setFontFeatureSettings("tnum");
        big.setColor(Look.now.text);
        small.setColor(Look.now.text);
        big.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 80, getResources().getDisplayMetrics()));
        small.setTextSize(big.getTextSize() * 0.45f);
        gap = big.getTextSize() * 0.12f;
    }

    void show(int degrees) {
        number = degrees + "°";
        wind = Text.wind(degrees);
        setContentDescription(degrees + " degrees, " + Text.windWord(degrees));
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(big.getTextSize() * 1.05f));
    }

    @Override protected void onDraw(Canvas c) {
        float all = big.measureText(number) + gap + small.measureText(wind), x = (getWidth() - all) / 2, y = big.getTextSize() * 0.88f;
        c.drawText(number, x, y, big);
        c.drawText(wind, x + all - small.measureText(wind), y, small);
    }
}
