package com.carhome.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** First start: one screen with every permission, why it's needed, and an Allow button for each. */
public class SetupActivity extends Activity {

    public static final String EXTRA_FROM_SETTINGS = "from_settings";

    private Palette p;

    @Override
    protected void onResume() {
        super.onResume();
        DrivingOverlay.enterApp(this);
        build(); // something may have been allowed while the user was in system settings
    }

    @Override
    protected void onPause() {
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        build();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        build();
    }

    private void build() {
        Ui.init(this);
        L.init(this);
        p = Palette.get(this);
        Ui.applyWindow(this, p);
        boolean fromSettings = getIntent().getBooleanExtra(EXTRA_FROM_SETTINGS, false);

        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(24), Ui.dp(16), Ui.dp(24), Ui.dp(16));
        LinearLayout head = Ui.row(this);
        LinearLayout words = Ui.col(this);
        words.addView(Ui.text(this, fromSettings ? "Permissions" : "Welcome to Car Home", 28, p.text, true));
        words.addView(Ui.text(this, "Allow these so every feature works. You can change them later in Settings.",
                15, p.sub, false), Ui.margins(Ui.lp(-2, -2), 0, 4, 0, 0));
        head.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        int done = Perms.grantedCount(this);
        TextView count = Ui.text(this, done + " / " + Perms.ALL.length, 22, p.accent, true);
        head.addView(count);
        root.addView(head, Ui.lp(-1, -2));

        LinearLayout grid = Ui.col(this);
        LinearLayout row = null;
        for (int i = 0; i < Perms.ALL.length; i++) {
            if (i % 2 == 0) {
                row = Ui.row(this);
                row.setGravity(Gravity.TOP);
                grid.addView(row, Ui.margins(Ui.lp(-1, -2), 0, i == 0 ? 0 : 10, 0, 0));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(84), 1f);
            if (i % 2 == 1) lp.leftMargin = Ui.dp(10);
            row.addView(item(Perms.ALL[i]), lp);
        }
        if (Perms.ALL.length % 2 == 1 && row != null) {
            // The odd one out: a short note that the app needs nothing else
            LinearLayout info = Ui.col(this);
            info.setGravity(Gravity.CENTER_VERTICAL);
            info.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
            Ui.bg(info, Ui.dashed(p.line, 18));
            info.addView(Ui.text(this, "Not needed: storage, phone, contacts, camera", 14, p.text, true));
            info.addView(Ui.text(this, "Internet is used only for the weather", 13, p.sub, false),
                    Ui.margins(Ui.lp(-2, -2), 0, 4, 0, 0));
            row.addView(info, Ui.margins(new LinearLayout.LayoutParams(0, Ui.dp(84), 1f), 10, 0, 0, 0));
        }
        grid.addView(Ui.text(this, "Not needed: storage, phone, contacts, camera. Internet is used only for the weather.",
                13, p.sub, false), Ui.margins(Ui.lp(-2, -2), 4, 12, 0, 0));
        if (!Perms.granted(this, Perms.MEDIA) || !Perms.granted(this, Perms.BUTTONS)) {
            grid.addView(PlayerActivity.restrictedHelp(this, p), Ui.margins(Ui.lp(-1, -2), 0, 10, 0, 0));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid, new FrameLayout.LayoutParams(-1, -2));
        root.addView(scroll, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 16, 0, 12));

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        if (!fromSettings) {
            bar.addView(Ui.pill(this, p, 0, "Skip for now", p.panel, p.text, 52, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finishSetup();
                }
            }));
        }
        bar.addView(Ui.pill(this, p, R.drawable.ic_check, fromSettings ? "Done" : "Start Car Home", p.accent, p.onAccent, 52,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finishSetup();
                    }
                }), Ui.margins(Ui.lpDp(-2, 52), 12, 0, 0, 0));
        root.addView(bar, Ui.lp(-1, Ui.dp(56)));
        setContentView(Ui.frame(this, root, p));
    }

    private View item(final String id) {
        boolean ok = Perms.granted(this, id);
        LinearLayout r = Ui.row(this);
        r.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        Ui.bg(r, Ui.round(p.panel, 18, ok ? Ui.alpha(p.accent, 0x99) : p.line, ok ? 2 : 1));
        android.widget.ImageView ic = Ui.icon(this, Perms.icon(id), ok ? p.onAccent : p.accent);
        ic.setPadding(Ui.dp(11), Ui.dp(11), Ui.dp(11), Ui.dp(11));
        Ui.bg(ic, Ui.oval(ok ? p.accent : p.panel2));
        r.addView(ic, Ui.lpDp(48, 48));
        LinearLayout words = Ui.col(this);
        words.addView(Ui.oneLine(Ui.text(this, Perms.title(id), 16, p.text, true)));
        TextView why = Ui.text(this, Perms.reason(id), 13, p.sub, false);
        why.setMaxLines(2);
        words.addView(why, Ui.margins(Ui.lp(-2, -2), 0, 3, 0, 0));
        r.addView(words, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 12, 0, 10, 0));
        if (ok) {
            r.addView(Ui.text(this, "Allowed", 14, p.accent, true));
        } else {
            r.addView(Ui.pill(this, p, 0, "Allow", p.accent, p.onAccent, 44, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Perms.ask(SetupActivity.this, id);
                }
            }));
        }
        return r;
    }

    private void finishSetup() {
        Prefs.set(this, Prefs.SETUP_DONE, true);
        VideoLock.sync(this);
        finish();
    }
}
