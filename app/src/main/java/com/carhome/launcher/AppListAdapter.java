package com.carhome.launcher;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** App list for the "All apps" grid (TILES) and the shortcut picker (ROWS), with search. */
public class AppListAdapter extends BaseAdapter {

    public static final int ROWS = 0;
    public static final int TILES = 1;

    /** Optional small tag shown on a row, e.g. "Slot 3". */
    public interface Tagger {
        String tag(AppInfo app);
    }

    private final Context c;
    private final Palette p;
    private final int mode;
    private final AppInfo allApps;
    private List<AppInfo> all = new ArrayList<AppInfo>();
    private List<AppInfo> shown = new ArrayList<AppInfo>();
    private String query = "";
    public Tagger tagger;

    public AppListAdapter(Context c, Palette p, int mode, boolean withAllAppsItem) {
        this.c = c;
        this.p = p;
        this.mode = mode;
        this.allApps = withAllAppsItem ? new AppInfo("All Apps (app list)", null, null) : null;
    }

    public void setApps(List<AppInfo> apps) {
        all = apps == null ? new ArrayList<AppInfo>() : apps;
        filter(query);
    }

    public void filter(String q) {
        query = q == null ? "" : q.trim().toLowerCase(Locale.getDefault());
        List<AppInfo> out = new ArrayList<AppInfo>();
        if (allApps != null && query.length() == 0) out.add(allApps);
        for (AppInfo a : all) {
            if (query.length() == 0 || a.label.toLowerCase(Locale.getDefault()).contains(query)
                    || a.component.getPackageName().toLowerCase(Locale.US).contains(query)) {
                out.add(a);
            }
        }
        shown = out;
        notifyDataSetChanged();
    }

    public int total() {
        return all.size();
    }

    @Override
    public int getCount() {
        return shown.size();
    }

    @Override
    public AppInfo getItem(int position) {
        return shown.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder h;
        if (convertView == null) {
            h = new Holder();
            convertView = mode == TILES ? makeTile(h) : makeRow(h);
            convertView.setTag(h);
        } else {
            h = (Holder) convertView.getTag();
        }
        AppInfo a = shown.get(position);
        h.label.setText(a.label);
        if (a.component == null) {
            h.icon.setImageResource(R.drawable.ic_apps);
            h.icon.setColorFilter(p.accent, android.graphics.PorterDuff.Mode.SRC_IN);
        } else {
            h.icon.clearColorFilter();
            h.icon.setImageDrawable(a.icon);
        }
        if (h.tag != null) {
            String t = tagger == null ? null : tagger.tag(a);
            h.tag.setText(t == null ? "" : t);
        }
        return convertView;
    }

    private View makeRow(Holder h) {
        LinearLayout r = Ui.row(c);
        r.setPadding(Ui.dp(10), 0, Ui.dp(10), 0);
        Ui.bg(r, Ui.pressable(Ui.round(p.bg, 12, p.line, 1), Ui.round(p.pressed, 12),
                Ui.round(p.bg, 12, p.accent, 2)));
        r.setLayoutParams(new AbsListView.LayoutParams(-1, Ui.dp(54)));
        h.icon = new ImageView(c);
        h.icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        r.addView(h.icon, Ui.lpDp(34, 34));
        h.label = Ui.oneLine(Ui.text(c, "", 14, p.text, false));
        r.addView(h.label, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 10, 0, 6, 0));
        h.tag = Ui.text(c, "", 11, p.accent, true);
        r.addView(h.tag);
        return r;
    }

    private View makeTile(Holder h) {
        LinearLayout t = Ui.col(c);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(Ui.dp(8), Ui.dp(10), Ui.dp(8), Ui.dp(8));
        Ui.bg(t, Ui.pressable(Ui.round(0, 16), Ui.round(p.pressed, 16), Ui.round(p.panel, 16, p.accent, 2)));
        t.setLayoutParams(new AbsListView.LayoutParams(-1, Ui.dp(124)));
        h.icon = new ImageView(c);
        h.icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        t.addView(h.icon, Ui.lpDp(64, 64));
        h.label = Ui.text(c, "", 14, p.text, false);
        h.label.setGravity(Gravity.CENTER);
        h.label.setMaxLines(2);
        h.label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(h.label, Ui.margins(Ui.lp(-1, -2), 0, 8, 0, 0));
        return t;
    }

    private static class Holder {
        ImageView icon;
        TextView label;
        TextView tag;
    }
}
