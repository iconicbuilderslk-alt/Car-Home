package com.carhome.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * A small card over whatever is on screen:
 * MODE_PICK   "Play music with…" — the installed players; the choice is remembered.
 * MODE_ACCESS explains Android's "Notification access" before opening it, because the
 *             system wording sounds like Car Home wants your messages.
 */
public class PlayerActivity extends Activity {

    public static final String MODE_PICK = "pick";
    public static final String MODE_ACCESS = "access";
    private static final String EXTRA_MODE = "mode";

    private Palette p;
    private LinearLayout card;

    public static void open(Context c, String mode) {
        Intent i = new Intent(c, PlayerActivity.class).putExtra(EXTRA_MODE, mode);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        L.init(this);
        p = Palette.get(this, true);
        getWindow().setBackgroundDrawable(new ColorDrawable(0xA6000000));

        FrameLayout root = new FrameLayout(this);
        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        card = Ui.col(this);
        card.setPadding(Ui.dp(22), Ui.dp(18), Ui.dp(22), Ui.dp(18));
        Ui.bg(card, Ui.round(Ui.blend(p.bg, p.panel2, 0.5f) | 0xFF000000, 26, p.line, 1));
        card.setClickable(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(520), -2, Gravity.CENTER);
        lp.setMargins(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(16));
        root.addView(card, lp);
        setContentView(root);

        if (MODE_ACCESS.equals(getIntent().getStringExtra(EXTRA_MODE))) {
            access();
        } else {
            pick();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        DrivingOverlay.enterApp(this);
    }

    @Override
    protected void onPause() {
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    // ------------------------------------------------------------------ choose a player

    private void pick() {
        card.addView(Ui.text(this, "Play music with", 22, p.text, true));
        card.addView(Ui.text(this, "Play on the home screen starts this app. You can change it here any time.",
                14, p.sub, false), Ui.margins(Ui.lp(-1, -2), 0, 4, 0, 12));
        final LinearLayout list = Ui.col(this);
        final TextView wait = Ui.text(this, "Looking for music apps…", 15, p.sub, false);
        list.addView(wait);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
        int maxH = (int) (getResources().getDisplayMetrics().heightPixels * 0.55f);
        card.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        final int limit = maxH;
        new AsyncTask<Void, Void, List<Players.Player>>() {
            @Override
            protected List<Players.Player> doInBackground(Void... v) {
                return Players.find(PlayerActivity.this);
            }

            @Override
            protected void onPostExecute(List<Players.Player> players) {
                if (isFinishing()) return;
                list.removeView(wait);
                if (players.isEmpty()) {
                    list.addView(Ui.text(PlayerActivity.this, "No music app found. Install one from the Play Store.",
                            15, p.sub, false));
                }
                String chosen = Prefs.get(PlayerActivity.this, Prefs.PLAYER);
                for (Players.Player pl : players) {
                    list.addView(row(pl, pl.pkg.equals(chosen)), Ui.margins(Ui.lp(-1, Ui.dp(60)), 0, 0, 0, 8));
                }
                View sv = (View) list.getParent();
                sv.measure(View.MeasureSpec.makeMeasureSpec(Ui.dp(476), View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                if (sv.getMeasuredHeight() > limit) {
                    sv.getLayoutParams().height = limit;
                    sv.requestLayout();
                }
            }
        }.execute();

        if (!MediaControl.hasAccess(this)) {
            LinearLayout tip = Ui.row(this);
            tip.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(10), Ui.dp(10));
            Ui.bg(tip, Ui.round(p.panel, 16, p.line, 1));
            tip.addView(Ui.text(this, "Show the song name and pause from Car Home: allow media access",
                    14, p.text, false), new LinearLayout.LayoutParams(0, -2, 1f));
            tip.addView(Ui.pill(this, p, 0, "Allow", p.accent, p.onAccent, 44, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    card.removeAllViews();
                    access();
                }
            }), Ui.margins(Ui.lpDp(-2, 44), 10, 0, 0, 0));
            card.addView(tip, Ui.margins(Ui.lp(-1, -2), 0, 6, 0, 0));
        }
    }

    private View row(final Players.Player pl, boolean on) {
        LinearLayout r = Ui.row(this);
        r.setPadding(Ui.dp(12), 0, Ui.dp(14), 0);
        Ui.bg(r, Ui.pressable(Ui.round(on ? Ui.alpha(p.accent, 0x40) : p.panel, 16, on ? p.accent : p.line, on ? 2 : 1),
                Ui.round(p.pressed, 16), Ui.round(p.panel, 16, p.accent, 3)));
        ImageView ic = new ImageView(this);
        try {
            ic.setImageDrawable(getPackageManager().getApplicationIcon(pl.pkg));
        } catch (Exception ignored) {
        }
        r.addView(ic, Ui.lpDp(40, 40));
        r.addView(Ui.oneLine(Ui.text(this, Ui.keep(pl.name), 17, p.text, true)),
                Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 14, 0, 0, 0));
        if (on) r.addView(Ui.icon(this, R.drawable.ic_check, p.accent), Ui.lpDp(26, 26));
        r.setContentDescription(pl.name);
        Ui.clickable(r, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.set(PlayerActivity.this, Prefs.PLAYER, pl.pkg);
                finish();
                Players.start(PlayerActivity.this, pl.pkg);
            }
        });
        return r;
    }

    /**
     * Android 13+ greys out Notification access and Accessibility for apps installed from an APK
     * file (not from the Play Store) until "Allow restricted settings" is chosen in App info.
     */
    static View restrictedHelp(final Activity a, Palette p) {
        LinearLayout box = Ui.row(a);
        box.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        Ui.bg(box, Ui.round(p.panel, 16, p.line, 1));
        box.addView(Ui.text(a, "Switch is grey? Open App info, tap ⋮ at the top right, choose “Allow restricted settings”, then try again.",
                13, p.text, false), new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(Ui.pill(a, p, 0, "App info", p.panel2, p.text, 44, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + a.getPackageName())));
                } catch (Exception ignored) {
                }
            }
        }), Ui.margins(Ui.lpDp(-2, 44), 10, 0, 0, 0));
        return box;
    }

    // ------------------------------------------------------------------ explain media access

    private void access() {
        LinearLayout head = Ui.row(this);
        ImageView ic = Ui.icon(this, R.drawable.ic_music, p.onAccent);
        ic.setPadding(Ui.dp(11), Ui.dp(11), Ui.dp(11), Ui.dp(11));
        Ui.bg(ic, Ui.oval(p.accent));
        head.addView(ic, Ui.lpDp(48, 48));
        head.addView(Ui.text(this, "Show song names from every app", 21, p.text, true),
                Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 14, 0, 0, 0));
        card.addView(head);
        card.addView(Ui.text(this, "Android will ask you to allow “Notification access” for Car Home. "
                        + "It is the only way Android lets a home screen see the song name and use play, pause and skip "
                        + "for apps like VLC or Spotify.", 15, p.text, false),
                Ui.margins(Ui.lp(-1, -2), 0, 14, 0, 0));
        card.addView(Ui.text(this, "Car Home does not read, keep or send your messages.", 15, p.accent, true),
                Ui.margins(Ui.lp(-1, -2), 0, 10, 0, 0));
        card.addView(Ui.text(this, "On the next screen, turn on Car Home and come back.", 14, p.sub, false),
                Ui.margins(Ui.lp(-1, -2), 0, 10, 0, 0));
        card.addView(restrictedHelp(this, p), Ui.margins(Ui.lp(-1, -2), 0, 12, 0, 0));
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        bar.addView(Ui.pill(this, p, 0, "Not now", p.panel, p.text, 48, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        }));
        bar.addView(Ui.pill(this, p, 0, "Continue", p.accent, p.onAccent, 48, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
                MediaControl.askAccess(PlayerActivity.this);
            }
        }), Ui.margins(Ui.lpDp(-2, 48), 10, 0, 0, 0));
        card.addView(bar, Ui.margins(Ui.lp(-1, -2), 0, 18, 0, 0));
    }
}
