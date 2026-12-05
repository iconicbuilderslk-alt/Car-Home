package com.carhome.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Every installed app. Tap to open; hold for "Add to home screen", "App info" or "Uninstall". */
public class AppDrawerActivity extends Activity {

    private Palette p;
    private AppListAdapter adapter;
    private TextView count;
    private int loadedVersion = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        p = Palette.get(this);
        Ui.applyWindow(this, p);

        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(12));
        LinearLayout head = Ui.row(this);
        head.addView(Ui.iconButton(this, p, R.drawable.ic_back, p.panel, p.text, 48, false, "Back",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finish();
                    }
                }));
        head.addView(Ui.text(this, "All apps", 26, p.text, true), Ui.margins(Ui.lp(-2, -2), 14, 0, 18, 0));
        final EditText search = EditShortcutsActivity.searchBox(this, p);
        head.addView(search, new LinearLayout.LayoutParams(0, Ui.dp(48), 1f));
        count = Ui.text(this, "", 14, p.sub, false);
        head.addView(count, Ui.margins(Ui.lp(-2, -2), 14, 0, 4, 0));
        root.addView(head, Ui.lp(-1, Ui.dp(52)));

        GridView grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(124));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(Ui.dp(10));
        grid.setHorizontalSpacing(Ui.dp(8));
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        if (p.glass) {
            Ui.bg(grid, Ui.round(p.panel, 22));
            grid.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
            grid.setClipToPadding(false);
        }
        adapter = new AppListAdapter(this, p, AppListAdapter.TILES, false);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                AppInfo a = adapter.getItem(position);
                if (AppRepository.launch(AppDrawerActivity.this, a.component)
                        && AppRepository.isNav(a.component.getPackageName())) {
                    DrivingOverlay.afterMapLaunch();
                }
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                options(adapter.getItem(position));
                return true;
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
                updateCount();
            }
        });
        root.addView(grid, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 12, 0, 0));
        setContentView(Ui.frame(this, root, p));
    }

    @Override
    protected void onResume() {
        super.onResume();
        DrivingOverlay.enterApp(this);
        if (loadedVersion != AppRepository.version) load();
    }

    @Override
    protected void onPause() {
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    private void load() {
        loadedVersion = AppRepository.version;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppInfo> apps = AppRepository.getApps(getApplicationContext());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        adapter.setApps(apps);
                        updateCount();
                    }
                });
            }
        }, "carhome-drawer").start();
    }

    private void updateCount() {
        count.setText(adapter.getCount() + " " + L.t("apps"));
    }

    private void options(final AppInfo a) {
        String[] items = {"Add to home screen", "App info", "Uninstall"};
        new AlertDialog.Builder(this)
                .setTitle(a.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String pkg = a.component.getPackageName();
                        if (which == 0) {
                            addToHome(a);
                        } else if (which == 1) {
                            start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
                        } else {
                            start(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)));
                        }
                    }
                })
                .show();
    }

    private void addToHome(AppInfo a) {
        int n = Prefs.slotCount(this);
        for (int i = 0; i < n; i++) {
            String key = Prefs.slot(this, i);
            if (!Prefs.ALL_APPS.equals(key) && AppRepository.labelOf(this, key) == null) {
                Prefs.setSlot(this, i, a.key());
                Toast.makeText(this, "Added to shortcut " + (i + 1), Toast.LENGTH_SHORT).show();
                return;
            }
        }
        Toast.makeText(this, "All shortcuts are full. Use Edit shortcuts to replace one.", Toast.LENGTH_LONG).show();
    }

    private void start(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }
}
