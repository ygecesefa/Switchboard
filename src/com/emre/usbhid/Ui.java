package com.emre.usbhid;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.Button;

/** Switch 2 ana menüsü esinli açık tema: gri zemin, beyaz yuvarlak kartlar, yuvarlak düğmeler. */
public final class Ui {
    private Ui() {}

    public static final int BG = Color.parseColor("#EBEBEB");
    public static final int CARD = Color.WHITE;
    public static final int INK = Color.parseColor("#3A3A3C");
    public static final int INK2 = Color.parseColor("#8E8E93");
    public static final int SOFT = Color.parseColor("#F2F2F4");
    public static final int ACCENT = Color.parseColor("#2E6FD8");
    public static final int ACCENT2 = Color.parseColor("#35B6E8");
    public static final int OK = Color.parseColor("#2E9D5B");
    public static final int ERR = Color.parseColor("#D6453D");
    private static final int RIPPLE = Color.parseColor("#3335B6E8");

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static GradientDrawable rect(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    /** Beyaz kart (hafif gölgeli). */
    public static void card(View v) {
        Context c = v.getContext();
        v.setBackground(rect(CARD, dp(c, 18)));
        v.setElevation(dp(c, 1.5f));
    }

    private static Drawable pressable(Drawable normal, Drawable mask) {
        return new RippleDrawable(ColorStateList.valueOf(RIPPLE), normal, mask);
    }

    /** Hap şeklinde düğme; seçiliyken mavi-camgöbeği kenar (Switch 2 seçim çerçevesi gibi). */
    public static void pill(Button b, int fill, int text) {
        Context c = b.getContext();
        float r = dp(c, 24);
        GradientDrawable sel = rect(fill, r);
        sel.setStroke(dp(c, 2.5f), ACCENT2);
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_focused}, sel);
        st.addState(new int[]{-android.R.attr.state_enabled}, rect(SOFT, r));
        st.addState(new int[]{}, rect(fill, r));
        b.setBackground(pressable(st, rect(Color.BLACK, r)));
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{Color.parseColor("#B8B8BC"), text}));
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setElevation(fill == CARD ? dp(c, 1.5f) : 0);
    }

    /** Yuvarlak (daire) simge düğmesi. */
    public static void circle(View b, int fill) {
        Context c = b.getContext();
        GradientDrawable sel = oval(fill);
        sel.setStroke(dp(c, 2.5f), ACCENT2);
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_focused}, sel);
        st.addState(new int[]{}, oval(fill));
        b.setBackground(pressable(st, oval(Color.BLACK)));
        b.setStateListAnimator(null);
        b.setElevation(dp(c, 1.5f));
    }

    /** Ana eylem: mavi geçişli hap. */
    public static void primary(Button b) {
        Context c = b.getContext();
        float r = dp(c, 28);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{ACCENT, ACCENT2});
        g.setCornerRadius(r);
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{-android.R.attr.state_enabled}, rect(Color.parseColor("#C9D6EA"), r));
        st.addState(new int[]{}, g);
        b.setBackground(pressable(st, rect(Color.BLACK, r)));
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setElevation(dp(c, 2));
    }
}
