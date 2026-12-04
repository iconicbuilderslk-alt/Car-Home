package com.carhome.launcher;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Grid adapter for the app drawer, with search filtering. */
public class AppAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private List<AppInfo> all = new ArrayList<AppInfo>();
    private List<AppInfo> shown = new ArrayList<AppInfo>();

    public AppAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void setApps(List<AppInfo> apps) {
        all = apps == null ? new ArrayList<AppInfo>() : apps;
    }

    public void filter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        if (q.length() == 0) {
            shown = new ArrayList<AppInfo>(all);
        } else {
            List<AppInfo> out = new ArrayList<AppInfo>();
            for (AppInfo a : all) {
                if (a.label.toLowerCase(Locale.getDefault()).contains(q)
                        || a.component.getPackageName().toLowerCase(Locale.US).contains(q)) {
                    out.add(a);
                }
            }
            shown = out;
        }
        notifyDataSetChanged();
    }

    public int totalCount() {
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
            convertView = inflater.inflate(R.layout.item_app, parent, false);
            h = new Holder();
            h.icon = (ImageView) convertView.findViewById(R.id.appIcon);
            h.label = (TextView) convertView.findViewById(R.id.appLabel);
            convertView.setTag(h);
        } else {
            h = (Holder) convertView.getTag();
        }
        AppInfo app = shown.get(position);
        h.icon.setImageDrawable(app.icon);
        h.label.setText(app.label);
        return convertView;
    }

    private static class Holder {
        ImageView icon;
        TextView label;
    }
}
