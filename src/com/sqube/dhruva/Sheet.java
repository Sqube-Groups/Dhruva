package com.sqube.dhruva;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.function.Consumer;

/** A page that slides up from the bottom, and the few parts it is made of. */
final class Sheet extends Dialog {
    final LinearLayout list;

    Sheet(Activity a, String title, boolean red) {
        super(a, R.style.Sheet);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(list);
        GradientDrawable back = new GradientDrawable();
        back.setColor(Look.now.sheet);
        float c = dp(24);
        back.setCornerRadii(new float[] {c, c, c, c, 0, 0, 0, 0});
        scroll.setBackground(back);
        scroll.setClipToOutline(true);
        scroll.setOnApplyWindowInsetsListener((v, in) -> {
            int bottom = android.os.Build.VERSION.SDK_INT >= 30 ? in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime()).bottom : in.getSystemWindowInsetBottom();
            list.setPadding(dp(20), dp(22), dp(20), dp(16) + bottom);
            return in;
        });
        TextView head = text(a, title, 22, Look.now.text);
        head.setTypeface(Look.font(a, 600));
        if (android.os.Build.VERSION.SDK_INT >= 28) head.setAccessibilityHeading(true);
        head.setPadding(0, 0, 0, dp(10));
        list.addView(head);
        setContentView(scroll);
        if (red) MainActivity.redden(scroll, true);
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (android.os.Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
        w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels, dp(560)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    int dp(float v) {
        return Math.round(v * getContext().getResources().getDisplayMetrics().density);
    }

    static TextView text(android.content.Context c, String s, int sp, int colour) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(colour);
        t.setTypeface(Look.font(c, 400));
        t.setFontFeatureSettings("tnum");
        return t;
    }

    static RippleDrawable press(GradientDrawable shape) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(shape == null ? 24 : shape.getCornerRadius());
        return new RippleDrawable(ColorStateList.valueOf(Look.now.soft & 0x40FFFFFF), shape, mask);
    }

    TextView note(String s) {
        TextView t = text(getContext(), s, 15, Look.now.soft);
        t.setLineSpacing(0, 1.15f);
        t.setPadding(0, dp(4), 0, dp(10));
        list.addView(t);
        return t;
    }

    /** One line with a smaller line under it. */
    LinearLayout row(String name, String more, Runnable tap) {
        LinearLayout box = new LinearLayout(getContext()), words = new LinearLayout(getContext());
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setMinimumHeight(dp(60));
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(0, dp(8), dp(12), dp(8));
        words.addView(text(getContext(), name, 17, Look.now.text));
        if (more != null) words.addView(text(getContext(), more, 14, Look.now.soft));
        box.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (tap != null) {
            box.setBackground(press(null));
            box.setOnClickListener(v -> tap.run());
        }
        list.addView(box);
        return box;
    }

    void toggle(String name, String more, boolean on, Consumer<Boolean> changed) {
        Switch s = new Switch(getContext());
        LinearLayout box = row(name, more, s::toggle);
        s.setChecked(on);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[] {Look.now.accent, Look.now.light ? 0xFFFFFFFF : 0xFFC9C9CE}));
        s.setTrackTintList(new ColorStateList(states, new int[] {Look.now.accent & 0x80FFFFFF, Look.now.soft & 0x80FFFFFF}));
        s.setContentDescription(name);
        s.setOnCheckedChangeListener((v, now) -> changed.accept(now));
        box.addView(s);
    }

    TextView button(String name, boolean strong, Runnable tap) {
        TextView t = text(getContext(), name, 17, strong ? Look.now.onAccent : Look.now.text);
        t.setTypeface(Look.font(getContext(), 600));
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(52));
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(strong ? Look.now.accent : Look.now.soft & 0x2EFFFFFF);
        shape.setCornerRadius(dp(16));
        t.setBackground(press(shape));
        t.setOnClickListener(v -> tap.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(10);
        list.addView(t, p);
        return t;
    }

    static void gap(View v, int left, int top, int right, int bottom) {
        ((ViewGroup.MarginLayoutParams) v.getLayoutParams()).setMargins(left, top, right, bottom);
    }
}
