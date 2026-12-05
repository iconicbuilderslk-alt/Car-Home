package com.carhome.launcher;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Choose which app sits in each home-screen shortcut slot. */
public class EditShortcutsActivity extends Activity {

    private Palette p;
    private int sel;
    private List<AppInfo> apps = new ArrayList<AppInfo>();
    private AppListAdapter adapter;
    private LinearLayout slotsBox;
    private LinearLayout suggestBox;
    private TextView chooseTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        p = Palette.get(this);
        Ui.applyWindow(this, p);
        int count = Prefs.slotCount(this);
        sel = getIntent().getIntExtra(HomeActivity.EXTRA_SLOT, -1);
        if (sel < 0 || sel >= count) sel = firstEmpty(count);
        setContentView(Ui.frame(this, build(), p));
        fillSlots();
        List<AppInfo> cached = AppRepository.getCached();
        if (cached != null) {
            show(cached);
        } else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final List<AppInfo> list = AppRepository.getApps(getApplicationContext());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) show(list);
                        }
                    });
                }
            }, "carhome-edit").start();
        }
    }

    private int firstEmpty(int count) {
        for (int i = 0; i < count; i++) {
            if (AppRepository.labelOf(this, Prefs.slot(this, i)) == null && !Prefs.ALL_APPS.equals(Prefs.slot(this, i))) {
                return i;
            }
        }
        return 0;
    }

    private View build() {
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(16));

        LinearLayout head = Ui.row(this);
        head.addView(Ui.iconButton(this, p, R.drawable.ic_back, p.panel, p.text, 48, false, "Back",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finish();
                    }
                }));
        head.addView(Ui.text(this, "Edit shortcuts", 26, p.text, true), Ui.margins(Ui.lp(-2, -2), 14, 0, 0, 0));
        head.addView(Ui.space(this));
        head.addView(Ui.pill(this, p, 0, "Done", p.accent, p.onAccent, 48, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        }));
        root.addView(head, Ui.lp(-1, Ui.dp(52)));

        LinearLayout body = Ui.row(this);
        body.setGravity(Gravity.TOP);

        // Left: the slots
        LinearLayout left = Ui.col(this);
        left.setPadding(Ui.dp(18), Ui.dp(16), Ui.dp(18), Ui.dp(16));
        Ui.bg(left, Ui.round(p.panel, 22, p.line, 1));
        left.addView(Ui.text(this, "Home screen", 18, p.text, true));
        left.addView(Ui.text(this, "Tap a slot, then pick an app on the right", 14, p.sub, false),
                Ui.margins(Ui.lp(-2, -2), 0, 6, 0, 12));
        slotsBox = Ui.col(this);
        left.addView(slotsBox, Ui.lp(-1, -2));
        LinearLayout buttons = Ui.row(this);
        LinearLayout remove = Ui.pill(this, p, R.drawable.ic_close, "Remove", p.panel2, p.text, 48,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        assign("");
                    }
                });
        buttons.addView(remove, new LinearLayout.LayoutParams(0, Ui.dp(48), 1f));
        LinearLayout reset = Ui.pill(this, p, 0, "Reset all", p.panel2, p.text, 48, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.resetSlots(EditShortcutsActivity.this, apps);
                refresh();
            }
        });
        buttons.addView(reset, Ui.margins(new LinearLayout.LayoutParams(0, Ui.dp(48), 1f), 8, 0, 0, 0));
        left.addView(buttons, Ui.margins(Ui.lp(-1, -2), 0, 14, 0, 0));
        left.addView(Ui.text(this, "Each shortcut opens its app directly. Holding a shortcut on the home screen also brings you here.",
                13, p.sub, false), Ui.margins(Ui.lp(-1, -2), 0, 12, 0, 0));
        body.addView(left, Ui.lpDp(392, -2));

        // Right: the app picker
        LinearLayout right = Ui.col(this);
        right.setPadding(Ui.dp(18), Ui.dp(16), Ui.dp(18), Ui.dp(16));
        Ui.bg(right, Ui.round(p.panel, 22, p.line, 1));
        chooseTitle = Ui.text(this, "", 18, p.text, true);
        right.addView(chooseTitle);
        right.addView(Ui.text(this, "SUGGESTED", 12, p.accent, true), Ui.margins(Ui.lp(-2, -2), 0, 14, 0, 8));
        suggestBox = Ui.row(this);
        right.addView(suggestBox, Ui.lp(-1, Ui.dp(60)));

        LinearLayout searchRow = Ui.row(this);
        searchRow.addView(Ui.text(this, "ALL INSTALLED APPS", 12, p.accent, true), new LinearLayout.LayoutParams(0, -2, 1f));
        EditText search = searchBox(this, p);
        searchRow.addView(search, Ui.lpDp(260, 44));
        right.addView(searchRow, Ui.margins(Ui.lp(-1, -2), 0, 14, 0, 10));

        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(Ui.dp(8));
        grid.setVerticalSpacing(Ui.dp(8));
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        adapter = new AppListAdapter(this, p, AppListAdapter.ROWS, true);
        adapter.tagger = new AppListAdapter.Tagger() {
            @Override
            public String tag(AppInfo a) {
                int s = slotOf(a.key());
                return s >= 0 ? "Slot " + (s + 1) : null;
            }
        };
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                assign(adapter.getItem(position).key());
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                adapter.filter(s.toString());
            }
        });
        right.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1f));
        body.addView(right, Ui.margins(new LinearLayout.LayoutParams(0, -1, 1f), 12, 0, 0, 0));

        root.addView(body, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 12, 0, 0));
        return root;
    }

    static EditText searchBox(Activity a, Palette p) {
        EditText e = new EditText(a);
        e.setHint("Search apps");
        e.setSingleLine(true);
        e.setTextColor(p.text);
        e.setHintTextColor(p.sub);
        e.setTextSize(15);
        e.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        Ui.bg(e, Ui.round(p.bg, 12, p.line, 1));
        return e;
    }

    private void show(List<AppInfo> list) {
        apps = list;
        adapter.setApps(list);
        fillSuggestions();
    }

    private void assign(String key) {
        Prefs.setSlot(this, sel, key);
        refresh();
    }

    private void refresh() {
        fillSlots();
        fillSuggestions();
        adapter.notifyDataSetChanged();
    }

    private int slotOf(String key) {
        int n = Prefs.slotCount(this);
        for (int i = 0; i < n; i++) {
            if (Prefs.slot(this, i).equals(key)) return i;
        }
        return -1;
    }

    private void fillSlots() {
        slotsBox.removeAllViews();
        int n = Prefs.slotCount(this);
        LinearLayout row = null;
        for (int i = 0; i < n; i++) {
            if (i % 4 == 0) {
                row = Ui.row(this);
                slotsBox.addView(row, Ui.margins(Ui.lp(-1, Ui.dp(100)), 0, i == 0 ? 0 : 8, 0, 0));
            }
            final int slot = i;
            String key = Prefs.slot(this, i);
            boolean all = Prefs.ALL_APPS.equals(key);
            String label = all ? "All Apps" : AppRepository.labelOf(this, key);
            LinearLayout cell = Ui.col(this);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(Ui.dp(4), Ui.dp(6), Ui.dp(4), Ui.dp(6));
            boolean selected = i == sel;
            Ui.bg(cell, Ui.pressable(Ui.round(p.bg, 14, selected ? p.accent : p.line, selected ? 2 : 1),
                    Ui.round(p.pressed, 14), Ui.round(p.bg, 14, p.accent, 3)));
            ImageView icon;
            if (label == null) {
                icon = Ui.icon(this, R.drawable.ic_add, p.sub);
                icon.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
                Ui.bg(icon, Ui.dashed(p.line, 12));
            } else if (all) {
                icon = Ui.icon(this, R.drawable.ic_apps, p.accent);
                icon.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
            } else {
                icon = new ImageView(this);
                Drawable d = AppRepository.iconOf(this, key);
                if (d != null) icon.setImageDrawable(d);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }
            cell.addView(icon, Ui.lpDp(40, 40));
            TextView name = Ui.text(this, label == null ? "Empty" : label, 12, label == null ? p.sub : p.text, false);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            cell.addView(name, Ui.margins(Ui.lp(-1, -2), 0, 6, 0, 0));
            cell.setContentDescription("Slot " + (i + 1));
            Ui.clickable(cell, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sel = slot;
                    fillSlots();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i % 4 != 0) lp.leftMargin = Ui.dp(8);
            row.addView(cell, lp);
        }
        // keep rows even when the last row is short
        if (row != null) {
            for (int k = n % 4; k != 0 && k < 4; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                lp.leftMargin = Ui.dp(8);
                row.addView(new View(this), lp);
            }
        }
        chooseTitle.setText(L.t("Choose an app for slot") + " " + (sel + 1));
    }

    private void fillSuggestions() {
        suggestBox.removeAllViews();
        int added = 0;
        for (String pkg : AppRepository.SUGGESTED_PACKAGES) {
            if (added == 4) break;
            final AppInfo a = findPackage(pkg);
            if (a == null) continue;
            LinearLayout b = Ui.row(this);
            b.setPadding(Ui.dp(10), 0, Ui.dp(8), 0);
            Ui.bg(b, Ui.pressable(Ui.round(p.bg, 14, p.line, 1), Ui.round(p.pressed, 14), Ui.round(p.bg, 14, p.accent, 2)));
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(a.icon);
            b.addView(icon, Ui.lpDp(36, 36));
            LinearLayout words = Ui.col(this);
            words.addView(Ui.oneLine(Ui.text(this, Ui.keep(a.label), 14, p.text, true)));
            int s = slotOf(a.key());
            words.addView(Ui.oneLine(Ui.text(this, s >= 0 ? "On slot " + (s + 1) : "Tap to add", 12, p.sub, false)),
                    Ui.margins(Ui.lp(-2, -2), 0, 3, 0, 0));
            b.addView(words, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 10, 0, 0, 0));
            Ui.clickable(b, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    assign(a.key());
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            if (added > 0) lp.leftMargin = Ui.dp(8);
            suggestBox.addView(b, lp);
            added++;
        }
        if (added == 0) {
            suggestBox.addView(Ui.text(this, "Popular car apps you install will show here.", 14, p.sub, false));
        }
    }

    private AppInfo findPackage(String pkg) {
        for (AppInfo a : apps) {
            if (a.component != null && a.component.getPackageName().equals(pkg)) return a;
        }
        return null;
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
}
