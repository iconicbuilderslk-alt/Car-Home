package com.carhome.launcher;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.PixelFormat;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;
import android.widget.LinearLayout;

/**
 * Floating Back and Home buttons over every app, on the driver side, in place of the
 * small Android navigation bar. Android only lets an app press Back for another app
 * through an accessibility service, so the user turns this on once in Accessibility.
 * It reads nothing on screen: it only notices which app is in front, to hide itself on Car Home.
 */
public class NavButtons extends AccessibilityService {

    private static final String POS = "navbtn_y";   // saved height on screen, 0..1000
    private View bar;
    private WindowManager.LayoutParams lp;
    private boolean visible;

    public static boolean enabled(Context c) {
        String list = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) return false;
        String me = new ComponentName(c, NavButtons.class).flattenToString();
        String shortMe = new ComponentName(c, NavButtons.class).flattenToShortString();
        for (String s : list.split(":")) {
            if (s.equalsIgnoreCase(me) || s.equalsIgnoreCase(shortMe)) return true;
        }
        return false;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Ui.init(this);
        L.init(this);
        build();
    }

    private void build() {
        Palette p = Palette.get(this, true);
        LinearLayout col = Ui.col(this);
        col.setPadding(Ui.dp(6), Ui.dp(8), Ui.dp(6), Ui.dp(8));
        Ui.bg(col, Ui.round(0xD9101620, 34, 0x40FFFFFF, 1));
        col.addView(button(R.drawable.ic_back, L.t("Back"), GLOBAL_ACTION_BACK, p), Ui.lpDp(64, 64));
        View gap = new View(this);
        col.addView(gap, Ui.lpDp(64, 8));
        col.addView(button(R.drawable.ic_home, L.t("Home"), GLOBAL_ACTION_HOME, p), Ui.lpDp(64, 64));
        bar = col;

        boolean right = !"left".equals(Prefs.get(this, Prefs.SIDE));
        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = (right ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP;
        lp.x = Ui.dp(6);
        lp.y = savedY();
    }

    private View button(int icon, String name, final int action, Palette p) {
        ImageView b = Ui.icon(this, icon, 0xFFFFFFFF);
        b.setPadding(Ui.dp(18), Ui.dp(18), Ui.dp(18), Ui.dp(18));
        Ui.bg(b, Ui.pressable(Ui.oval(0x26FFFFFF), Ui.oval(p.accent), Ui.oval(0x26FFFFFF)));
        b.setContentDescription(name);
        b.setOnTouchListener(new Drag(action));
        return b;
    }

    private int savedY() {
        int h = getResources().getDisplayMetrics().heightPixels;
        int pos = Prefs.number(this, POS, 500);
        return Math.max(0, (h - Ui.dp(160)) * pos / 1000);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pkg = e.getPackageName();
        if (pkg == null) return;
        String p = pkg.toString();
        if (p.equals("com.android.systemui") || p.contains("inputmethod") || p.contains("keyboard")) return;
        show(!p.equals(getPackageName())); // Car Home has its own buttons
    }

    private void show(boolean on) {
        if (bar == null || on == visible) return;
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        try {
            if (on) {
                wm.addView(bar, lp);
            } else {
                wm.removeView(bar);
            }
            visible = on;
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        show(false);
        super.onDestroy();
    }

    /** Tap = the button's action. Hold and drag = move the bar up or down. */
    private final class Drag implements View.OnTouchListener {
        private final int action;
        private float downY;
        private int startY;
        private boolean moved;

        Drag(int action) {
            this.action = action;
        }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY = e.getRawY();
                    startY = lp.y;
                    moved = false;
                    v.setPressed(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dy = e.getRawY() - downY;
                    if (Math.abs(dy) > Ui.dp(12)) moved = true;
                    if (moved) {
                        int h = getResources().getDisplayMetrics().heightPixels;
                        lp.y = Math.max(0, Math.min(h - bar.getHeight(), startY + (int) dy));
                        try {
                            ((WindowManager) getSystemService(WINDOW_SERVICE)).updateViewLayout(bar, lp);
                        } catch (Exception ignored) {
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    v.setPressed(false);
                    if (moved) {
                        int h = Math.max(1, getResources().getDisplayMetrics().heightPixels - bar.getHeight());
                        Prefs.setQuiet(NavButtons.this, POS, String.valueOf(lp.y * 1000 / h));
                    } else {
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                        performGlobalAction(action);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    return true;
                default:
                    return false;
            }
        }
    }
}
