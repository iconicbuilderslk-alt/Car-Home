package com.carhome.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PorterDuff;
import android.os.Build;
import android.os.Handler;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The "Now playing" card. One class draws all four versions:
 * PANEL (Theme 1, driver side), CENTRE (Theme 2), OVERLAY (driving mode over a map) and FULL (full screen).
 * Pinch out or drag the corner to go full screen; pinch in or drag the corner to come back.
 */
public final class MediaPanel implements MediaState.Listener {

    public static final int PANEL = 0;
    public static final int CENTRE = 1;
    public static final int OVERLAY = 2;
    public static final int FULL = 3;

    public interface Host {
        void onExpand();

        void onShrink();

        void onSwap();

        void onHome();

        void onClose();
    }

    /** Empty Host, so callers only fill in what they need. */
    public static class SimpleHost implements Host {
        @Override
        public void onExpand() {
        }

        @Override
        public void onShrink() {
        }

        @Override
        public void onSwap() {
        }

        @Override
        public void onHome() {
        }

        @Override
        public void onClose() {
        }
    }

    public final GestureFrame view;

    private final Context c;
    private final Palette p;
    private final int style;
    private final Host host;
    private ImageView art;
    private ImageView play;
    private TextView title;
    private TextView artist;
    private TextView source;
    private TextView access;
    private TextView times;
    private LinearLayout bar;
    private View fill;
    private View rest;
    private final Handler handler = new Handler();
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            if (MediaState.playing) handler.postDelayed(this, 1000);
        }
    };

    public MediaPanel(Context context, Palette palette, int style, boolean gripLeft, Host host) {
        this.c = context;
        this.p = palette;
        this.style = style;
        this.host = host;
        view = new GestureFrame(context);
        view.listener = new GestureFrame.PinchListener() {
            @Override
            public void onPinch(float scale) {
                if (MediaPanel.this.style == FULL) {
                    if (scale < 0.8f) MediaPanel.this.host.onShrink();
                } else if (scale > 1.25f) {
                    MediaPanel.this.host.onExpand();
                }
            }
        };
        View content;
        if (style == CENTRE) {
            content = buildCentre();
        } else if (style == FULL) {
            content = buildFull();
        } else {
            content = buildPanel();
        }
        view.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        if (style != OVERLAY) {
            view.addView(grip(), new FrameLayout.LayoutParams(Ui.dp(30), Ui.dp(30),
                    Gravity.BOTTOM | (gripLeft ? Gravity.LEFT : Gravity.RIGHT)));
        }
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                MediaState.add(MediaPanel.this);
                onMediaChanged();
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                MediaState.remove(MediaPanel.this);
                handler.removeCallbacks(ticker);
            }
        });
    }

    // ------------------------------------------------------------------ layouts

    private View buildPanel() {
        LinearLayout col = Ui.col(c);
        if (style != FULL) Ui.bg(view, Ui.round(p.panel, 26, p.line, 1));
        col.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(14));

        LinearLayout head = Ui.row(c);
        LinearLayout labels = Ui.col(c);
        labels.addView(Ui.text(c, "NOW PLAYING", 11, p.accent, true));
        source = Ui.oneLine(Ui.text(c, "", 12, p.sub, false));
        choosable(source);
        labels.addView(source, Ui.margins(Ui.lp(-2, -2), 0, 3, 0, 0));
        head.addView(labels, new LinearLayout.LayoutParams(0, -2, 1f));
        if (style == PANEL) {
            head.addView(Ui.iconButton(c, p, R.drawable.ic_swap, p.panel2, p.text, 44, false,
                    "Move to the other side", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            host.onSwap();
                        }
                    }));
        }
        View expand = Ui.iconButton(c, p, R.drawable.ic_expand, p.panel2, p.text, 44, false, "Full screen",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        host.onExpand();
                    }
                });
        head.addView(expand, Ui.margins(Ui.lpDp(44, 44), 6, 0, 0, 0));
        if (style == OVERLAY) {
            head.addView(Ui.iconButton(c, p, R.drawable.ic_close, p.panel2, p.text, 44, false, "Hide",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            host.onClose();
                        }
                    }), Ui.margins(Ui.lpDp(44, 44), 6, 0, 0, 0));
        }
        col.addView(head, Ui.lp(-1, Ui.dp(46)));

        art = new ImageView(c);
        Ui.bg(art, Ui.round(p.panel2, 20));
        clip(art);
        col.addView(art, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 8, 0, 10));

        title = Ui.oneLine(Ui.text(c, "", 19, p.text, true));
        col.addView(title);
        artist = Ui.oneLine(Ui.text(c, "", 14, p.sub, false));
        col.addView(artist, Ui.margins(Ui.lp(-1, -2), 0, 4, 0, 0));
        col.addView(progressBar(4), Ui.margins(Ui.lp(-1, Ui.dp(4)), 0, 10, 0, 0));
        access = accessChip();
        col.addView(access, Ui.margins(Ui.lpDp(-1, 40), 0, 10, 0, 0));
        col.addView(controls(54, 70, 14), Ui.margins(Ui.lp(-1, -2), 0, 12, 0, 0));

        if (style == OVERLAY) {
            LinearLayout home = Ui.pill(c, p, R.drawable.ic_home, "Home", p.panel2, p.text, 48,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            host.onHome();
                        }
                    });
            col.addView(home, Ui.margins(Ui.lpDp(-1, 48), 0, 12, 0, 0));
        }
        return col;
    }

    private View buildCentre() {
        LinearLayout col = Ui.col(c);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.bg(view, Ui.round(p.panel, 30));
        col.setPadding(Ui.dp(18), Ui.dp(12), Ui.dp(18), Ui.dp(16));

        LinearLayout head = Ui.row(c);
        source = Ui.oneLine(Ui.text(c, "", 13, p.sub, false));
        choosable(source);
        source.setPadding(Ui.dp(12), 0, Ui.dp(12), 0);
        source.setGravity(Gravity.CENTER_VERTICAL);
        Ui.bg(source, Ui.round(p.panel2, 16));
        head.addView(source, Ui.lpDp(-2, 32));
        head.addView(Ui.space(c));
        head.addView(Ui.iconButton(c, p, R.drawable.ic_expand, p.panel2, p.text, 44, true, "Full screen",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        host.onExpand();
                    }
                }));
        col.addView(head, Ui.lp(-1, Ui.dp(46)));

        FrameLayout ring = new FrameLayout(c);
        android.graphics.drawable.GradientDrawable ringBg = Ui.oval(p.bg);
        ringBg.setStroke(Ui.dp(5), p.accent);
        Ui.bg(ring, ringBg);
        int pad = Ui.dp(12);
        ring.setPadding(pad, pad, pad, pad);
        art = new ImageView(c);
        Ui.bg(art, Ui.oval(p.panel2));
        clip(art);
        ring.addView(art, new FrameLayout.LayoutParams(-1, -1));
        col.addView(ring, Ui.margins(Ui.lpDp(184, 184), 0, 4, 0, 10));

        title = Ui.oneLine(Ui.text(c, "", 24, p.text, true));
        title.setGravity(Gravity.CENTER);
        col.addView(title, Ui.lp(-1, -2));
        artist = Ui.oneLine(Ui.text(c, "", 15, p.sub, false));
        artist.setGravity(Gravity.CENTER);
        col.addView(artist, Ui.margins(Ui.lp(-1, -2), 0, 4, 0, 0));
        access = accessChip();
        col.addView(access, Ui.margins(Ui.lpDp(-2, 40), 0, 8, 0, 0));
        col.addView(new View(c), new LinearLayout.LayoutParams(1, 0, 1f));
        col.addView(controls(60, 80, 26), Ui.lp(-1, -2));
        return col;
    }

    private View buildFull() {
        LinearLayout col = Ui.col(c);
        if (!p.glass) Ui.bg(view, Ui.round(p.bg, 0));
        col.setPadding(Ui.dp(24), Ui.dp(18), Ui.dp(24), Ui.dp(14));

        LinearLayout head = Ui.row(c);
        head.addView(Ui.pill(c, p, R.drawable.ic_shrink, "Back to panel", p.panel, p.text, 52,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        host.onShrink();
                    }
                }));
        head.addView(Ui.space(c));
        source = Ui.oneLine(Ui.text(c, "", 14, p.sub, false));
        choosable(source);
        source.setGravity(Gravity.CENTER_VERTICAL);
        source.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        Ui.bg(source, Ui.round(p.panel, 18, p.line, 1));
        head.addView(source, Ui.lpDp(-2, 36));
        col.addView(head, Ui.lp(-1, Ui.dp(52)));

        LinearLayout body = Ui.row(c);
        art = new ImageView(c);
        Ui.bg(art, Ui.round(p.panel, 28, p.line, 1));
        clip(art);
        body.addView(art, Ui.margins(Ui.lpDp(320, 320), 0, 0, 36, 0));
        LinearLayout info = Ui.col(c);
        info.addView(Ui.text(c, "NOW PLAYING", 13, p.accent, true));
        title = Ui.text(c, "", 38, p.text, true);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(title, Ui.margins(Ui.lp(-1, -2), 0, 8, 0, 0));
        artist = Ui.oneLine(Ui.text(c, "", 20, p.sub, false));
        info.addView(artist, Ui.margins(Ui.lp(-1, -2), 0, 8, 0, 0));
        info.addView(progressBar(6), Ui.margins(Ui.lp(-1, Ui.dp(6)), 0, 26, 0, 0));
        times = Ui.text(c, "", 14, p.sub, false);
        info.addView(times, Ui.margins(Ui.lp(-1, -2), 0, 8, 0, 0));
        access = accessChip();
        info.addView(access, Ui.margins(Ui.lpDp(-2, 40), 0, 10, 0, 0));
        LinearLayout ctl = controls(76, 100, 22);
        ctl.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        ctl.addView(Ui.iconButton(c, p, R.drawable.ic_vol_down, p.panel, p.text, 56, true, "Volume down",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.volume(c, false);
                    }
                }), Ui.margins(Ui.lpDp(56, 56), 34, 0, 0, 0));
        ctl.addView(Ui.iconButton(c, p, R.drawable.ic_vol_up, p.panel, p.text, 56, true, "Volume up",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.volume(c, true);
                    }
                }), Ui.margins(Ui.lpDp(56, 56), 12, 0, 0, 0));
        info.addView(ctl, Ui.margins(Ui.lp(-1, -2), 0, 24, 0, 0));
        body.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(body, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 12, 0, 12));

        TextView hint = Ui.text(c, "Pinch, or drag the corner, to go back to the panel", 14, p.sub, false);
        hint.setGravity(Gravity.CENTER);
        col.addView(hint, Ui.lp(-1, -2));
        return col;
    }

    private LinearLayout controls(float small, float big, float gapDp) {
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER);
        row.addView(Ui.iconButton(c, p, R.drawable.ic_prev, p.panel2, p.text, small, true, "Previous",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.previous(c);
                    }
                }));
        play = Ui.iconButton(c, p, R.drawable.ic_play, p.accent, p.onAccent, big, true, "Play or pause",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.playPause(c);
                    }
                });
        row.addView(play, Ui.margins(Ui.lpDp(big, big), gapDp, 0, gapDp, 0));
        row.addView(Ui.iconButton(c, p, R.drawable.ic_next, p.panel2, p.text, small, true, "Next",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.next(c);
                    }
                }));
        return row;
    }

    private LinearLayout progressBar(float heightDp) {
        bar = Ui.row(c);
        fill = new View(c);
        Ui.bg(fill, Ui.round(p.accent, heightDp / 2));
        rest = new View(c);
        Ui.bg(rest, Ui.round(p.line, heightDp / 2));
        bar.addView(fill, new LinearLayout.LayoutParams(0, -1, 0f));
        bar.addView(rest, new LinearLayout.LayoutParams(0, -1, 1f));
        return bar;
    }

    /** The "from VLC" label opens the player chooser. */
    private void choosable(TextView t) {
        t.setContentDescription(L.t("Choose music player"));
        Ui.clickable(t, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PlayerActivity.open(c, PlayerActivity.MODE_PICK);
            }
        });
    }

    private TextView accessChip() {
        // Readable on light and dark highlight colours alike
        int ink = Ui.luminance(p.accent) > 0.45f ? 0xFF07131F : 0xFFFFFFFF;
        TextView t = Ui.text(c, "Show song names", 16, ink, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        Ui.bg(t, Ui.pressableRound(p, p.accent, 12));
        Ui.clickable(t, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MediaControl.explainAccess(c);
            }
        });
        return t;
    }

    private View grip() {
        ImageView g = Ui.icon(c, R.drawable.ic_grip, p.sub);
        g.setPadding(Ui.dp(4), Ui.dp(4), Ui.dp(4), Ui.dp(4));
        g.setContentDescription(style == FULL ? "Drag to shrink" : "Drag to make full screen");
        g.setOnTouchListener(new View.OnTouchListener() {
            float x0;
            float y0;
            boolean fired;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x0 = e.getRawX();
                        y0 = e.getRawY();
                        fired = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float d = (float) Math.hypot(e.getRawX() - x0, e.getRawY() - y0);
                        if (!fired && d > Ui.dp(60)) {
                            fired = true;
                            if (style == FULL) {
                                host.onShrink();
                            } else {
                                host.onExpand();
                            }
                        }
                        return true;
                    default:
                        return true;
                }
            }
        });
        return g;
    }

    private static void clip(View v) {
        if (Build.VERSION.SDK_INT >= 21) v.setClipToOutline(true);
    }

    // ------------------------------------------------------------------ updates

    @Override
    public void onMediaChanged() {
        boolean has = MediaState.active && (MediaState.title != null || MediaState.playing);
        boolean canSee = MediaControl.hasAccess(c);
        title.setText(has ? (MediaState.title != null ? MediaState.title : L.t("Playing")) : L.t("Nothing playing"));
        artist.setText(has ? (MediaState.artist != null ? MediaState.artist : "")
                : (canSee || Build.VERSION.SDK_INT < 21 ? "Start music or a video in any app" : "Media access is off"));
        String from = has && MediaState.source != null ? MediaState.source : null;
        if (from == null) {
            // Nothing seen playing: name the chosen player, so the user knows what Play will start
            String chosen = Prefs.get(c, Prefs.PLAYER);
            if (chosen.length() > 0) from = AppRepository.appName(c, chosen);
        }
        if (style == CENTRE || style == FULL) {
            source.setText((from != null ? L.t("Playing from") + " " + from : L.t("Choose music player")) + "  ▾");
        } else {
            source.setText((from != null ? L.t("from") + " " + from : L.t("Choose music player")) + "  ▾");
        }
        access.setVisibility(!canSee && Build.VERSION.SDK_INT >= 21 ? View.VISIBLE : View.GONE);

        Bitmap b = has ? MediaState.art : null;
        if (b != null) {
            art.clearColorFilter();
            art.setImageBitmap(b);
            art.setScaleType(ImageView.ScaleType.CENTER_CROP);
            art.setPadding(0, 0, 0, 0);
        } else {
            art.setImageResource(R.drawable.ic_music);
            art.setColorFilter(Ui.blend(p.panel2, p.sub, 0.5f), PorterDuff.Mode.SRC_IN);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int pad = Ui.dp(style == FULL ? 90 : 28);
            art.setPadding(pad, pad, pad, pad);
        }
        play.setImageResource(MediaState.playing ? R.drawable.ic_pause : R.drawable.ic_play);
        handler.removeCallbacks(ticker);
        updateProgress();
        if (MediaState.playing) handler.postDelayed(ticker, 1000);
    }

    private void updateProgress() {
        if (bar == null) return;
        float f = MediaState.progress();
        if (f < 0) {
            bar.setVisibility(View.INVISIBLE);
            if (times != null) times.setText("");
            return;
        }
        bar.setVisibility(View.VISIBLE);
        ((LinearLayout.LayoutParams) fill.getLayoutParams()).weight = f;
        ((LinearLayout.LayoutParams) rest.getLayoutParams()).weight = 1f - f;
        bar.requestLayout();
        if (times != null) {
            times.setText(MediaState.time(MediaState.currentPosition()) + "  /  " + MediaState.time(MediaState.duration));
        }
    }

    // ------------------------------------------------------------------ pinch support

    /** A FrameLayout that notices two-finger pinches without stealing taps from its buttons. */
    public static class GestureFrame extends FrameLayout {

        public interface PinchListener {
            void onPinch(float scale);
        }

        PinchListener listener;
        private float total = 1f;
        private final ScaleGestureDetector detector;

        public GestureFrame(Context context) {
            super(context);
            detector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScaleBegin(ScaleGestureDetector d) {
                    total = 1f;
                    return true;
                }

                @Override
                public boolean onScale(ScaleGestureDetector d) {
                    total *= d.getScaleFactor();
                    return true;
                }

                @Override
                public void onScaleEnd(ScaleGestureDetector d) {
                    if (listener != null) listener.onPinch(total);
                }
            });
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            detector.onTouchEvent(ev);
            return ev.getPointerCount() > 1 || detector.isInProgress();
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            detector.onTouchEvent(ev);
            return true;
        }
    }
}
