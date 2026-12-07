package com.carhome.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers to build the screens in code, so every colour can follow the wallpaper. */
public final class Ui {

    private static float density = 1f;
    private static float textScale = 1f;

    private Ui() {
    }

    public static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        textScale = Prefs.textScale(c);
    }

    public static int dp(float v) {
        return Math.round(v * density);
    }

    // ------------------------------------------------------------------ colours & shapes

    public static int blend(int from, int to, float t) {
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.rgb(r, g, b);
    }

    public static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }

    public static GradientDrawable round(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    public static GradientDrawable round(int color, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable d = round(color, radiusDp);
        d.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return d;
    }

    public static GradientDrawable dashed(int stroke, float radiusDp) {
        GradientDrawable d = round(Color.TRANSPARENT, radiusDp);
        d.setStroke(dp(2), stroke, dp(8), dp(6));
        return d;
    }

    public static GradientDrawable oval(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    /** Background that lights up when pressed and shows a ring when focused (rotary knobs, D-pad). */
    public static Drawable pressable(Drawable normal, Drawable pressed, Drawable focused) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{android.R.attr.state_focused}, focused);
        s.addState(new int[]{}, normal);
        return s;
    }

    public static Drawable pressableRound(Palette p, int color, float radiusDp) {
        return pressable(round(color, radiusDp), round(p.pressed, radiusDp),
                round(color, radiusDp, p.accent, 3));
    }

    public static Drawable pressableOval(Palette p, int color) {
        GradientDrawable focus = oval(color);
        focus.setStroke(dp(3), p.accent);
        return pressable(oval(color), oval(p.pressed), focus);
    }

    @SuppressWarnings("deprecation")
    public static void bg(View v, Drawable d) {
        if (Build.VERSION.SDK_INT >= 16) {
            v.setBackground(d);
        } else {
            v.setBackgroundDrawable(d);
        }
    }

    // ------------------------------------------------------------------ views

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        // Fixed English wording is shown in the chosen language; names and song titles stay as they are
        t.setText(s instanceof String ? L.t((String) s) : s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * textScale);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** Brightness of a colour, 0 (black) to 1 (white). */
    public static float luminance(int c) {
        return (0.2126f * ((c >> 16) & 0xFF) + 0.7152f * ((c >> 8) & 0xFF) + 0.0722f * (c & 0xFF)) / 255f;
    }

    /** Marks a name (app, song, place) so it is never run through the translations. */
    public static CharSequence keep(String s) {
        return s == null ? "" : new android.text.SpannableString(s);
    }

    /** Typeface for the clock styles: bold, thin, digital (analog uses its own face on the standby clock). */
    public static Typeface clockFace(String style) {
        if ("thin".equals(style)) return Typeface.create("sans-serif-thin", Typeface.NORMAL);
        if ("digital".equals(style)) return Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        if ("analog".equals(style)) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        return Typeface.create("sans-serif-black", Typeface.NORMAL);
    }

    public static TextView oneLine(TextView t) {
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    public static ImageView icon(Context c, int res, int color) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        i.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return i;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpDp(float wDp, float hDp) {
        return new LinearLayout.LayoutParams(wDp < 0 ? (int) wDp : dp(wDp), hDp < 0 ? (int) hDp : dp(hDp));
    }

    public static LinearLayout.LayoutParams weight(float w, boolean horizontal) {
        return horizontal ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, w)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, w);
    }

    public static <T extends ViewGroup.MarginLayoutParams> T margins(T lp, float l, float t, float r, float b) {
        lp.setMargins(dp(l), dp(t), dp(r), dp(b));
        return lp;
    }

    public static View space(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    /** A square or round button holding one icon. */
    public static ImageView iconButton(Context c, Palette p, int res, int bgColor, int fgColor,
                                       float sizeDp, boolean round, String label, View.OnClickListener click) {
        ImageView b = icon(c, res, fgColor);
        int pad = dp(sizeDp * 0.25f);
        b.setPadding(pad, pad, pad, pad);
        bg(b, round ? pressableOval(p, bgColor) : pressableRound(p, bgColor, sizeDp * 0.28f));
        b.setLayoutParams(lpDp(sizeDp, sizeDp));
        b.setContentDescription(label);
        clickable(b, click);
        return b;
    }

    /** A rounded button with an optional icon and a word. */
    public static LinearLayout pill(Context c, Palette p, int iconRes, String label, int bgColor, int fgColor,
                                    float heightDp, View.OnClickListener click) {
        LinearLayout b = row(c);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), 0, dp(16), 0);
        bg(b, pressableRound(p, bgColor, heightDp / 2.6f));
        if (iconRes != 0) {
            ImageView i = icon(c, iconRes, fgColor);
            LinearLayout.LayoutParams ilp = lpDp(20, 20);
            ilp.rightMargin = dp(8);
            b.addView(i, ilp);
        }
        b.addView(text(c, label, 15, fgColor, true));
        b.setLayoutParams(lpDp(-2, heightDp));
        b.setContentDescription(label);
        clickable(b, click);
        return b;
    }

    public static void clickable(View v, View.OnClickListener click) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(click);
    }

    /**
     * Puts a screen on its wallpaper. The picture (or colour) fills the whole display;
     * the screen itself keeps clear of the status and navigation bars.
     */
    public static FrameLayout frame(Context c, View content, Palette p) {
        FrameLayout f = new FrameLayout(c);
        f.setBackgroundColor(p.bg);
        ViewGroup.LayoutParams fill = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        if (p.wallpaperRes != 0) {
            ImageView picture = new ImageView(c);
            picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            picture.setImageBitmap(Wallpapers.full(c, p.wallpaperRes));
            f.addView(picture, new FrameLayout.LayoutParams(fill));
            View scrim = new View(c);
            boolean dim = Palette.isNight() && Prefs.on(c, Prefs.DIM);
            scrim.setBackgroundColor(alpha(0xFF000000, dim ? Math.max(p.scrim, 0x8C) : p.scrim)); // keeps text readable
            f.addView(scrim, new FrameLayout.LayoutParams(fill));
        }
        f.addView(frame(c, content, Color.TRANSPARENT), new FrameLayout.LayoutParams(fill));
        return f;
    }

    /** Wraps a screen so it keeps clear of the status and navigation bars. */
    public static FrameLayout frame(Context c, View content, int bgColor) {
        FrameLayout f = new FrameLayout(c);
        f.setFitsSystemWindows(true);
        f.setBackgroundColor(bgColor);
        f.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        return f;
    }

    // ------------------------------------------------------------------ window

    @SuppressWarnings("deprecation")
    public static void applyWindow(Activity a, Palette p) {
        a.setRequestedOrientation(Prefs.on(a, Prefs.LAND)
                ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        Window w = a.getWindow();
        w.getDecorView().setBackgroundColor(p.bg);
        if (Build.VERSION.SDK_INT >= 21 && Build.VERSION.SDK_INT < 35) {
            w.setStatusBarColor(p.bg);
            w.setNavigationBarColor(p.bg);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (p.light) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            w.getDecorView().setSystemUiVisibility(flags);
        }
        // Car head units have their own Back / Home keys, and Car Home has floating ones:
        // the small Android navigation bar is hidden (a swipe from the edge brings it back for a moment)
        hideNav(w, Prefs.on(a, Prefs.HIDE_NAV), false);

    }

    /**
     * Hides the navigation bar (and with all=true the status bar too). A swipe from the edge
     * shows them for a moment. Android 11+ uses the new API; older Android the immersive flags.
     */
    @SuppressWarnings("deprecation")
    public static void hideNav(Window w, boolean hide, boolean all) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController ic = w.getInsetsController();
            if (ic == null) return;
            int types = all ? android.view.WindowInsets.Type.systemBars() : android.view.WindowInsets.Type.navigationBars();
            if (hide) {
                ic.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                ic.hide(types);
            } else {
                ic.show(types);
            }
            return;
        }
        View d = w.getDecorView();
        int f = d.getSystemUiVisibility() & ~(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        if (hide) {
            f |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            if (all) f |= View.SYSTEM_UI_FLAG_FULLSCREEN;
        }
        d.setSystemUiVisibility(f);
    }
}
