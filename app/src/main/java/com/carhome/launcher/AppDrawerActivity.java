package com.carhome.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Shows every installed app. Normal mode: tap to open, long-press for
 * "Add to dock / App info / Uninstall". Pick mode: returns the chosen app to the caller.
 */
public class AppDrawerActivity extends Activity {

    public static final String EXTRA_PICK = "pick";
    public static final String EXTRA_RESULT = "component";

    private boolean pickMode;
    private AppAdapter adapter;
    private EditText search;
    private TextView count;
    private View progress;
    private boolean receiverRegistered;

    private final BroadcastReceiver appsChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drawer);

        pickMode = getIntent().getBooleanExtra(EXTRA_PICK, false);

        TextView title = (TextView) findViewById(R.id.drawerTitle);
        title.setText(pickMode ? R.string.drawer_pick_title : R.string.drawer_title);
        search = (EditText) findViewById(R.id.search);
        count = (TextView) findViewById(R.id.count);
        progress = findViewById(R.id.progress);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        GridView grid = (GridView) findViewById(R.id.grid);
        adapter = new AppAdapter(this);
        grid.setAdapter(adapter);

        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                AppInfo app = adapter.getItem(position);
                if (pickMode) {
                    Intent result = new Intent();
                    result.putExtra(EXTRA_RESULT, app.key());
                    setResult(RESULT_OK, result);
                    finish();
                } else {
                    AppRepository.launch(AppDrawerActivity.this, app.component);
                }
            }
        });

        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (!pickMode) {
                    showOptions(adapter.getItem(position));
                }
                return true;
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                adapter.filter(s.toString());
                updateCount();
            }
        });

        // Show instantly if the background service already loaded the list
        List<AppInfo> cached = AppRepository.getCached();
        if (cached != null) {
            showApps(cached);
        } else {
            loadApps();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(appsChanged, new IntentFilter(LauncherService.ACTION_APPS_CHANGED));
        receiverRegistered = true;
    }

    @Override
    protected void onPause() {
        if (receiverRegistered) {
            try {
                unregisterReceiver(appsChanged);
            } catch (Exception ignored) {
            }
            receiverRegistered = false;
        }
        super.onPause();
    }

    private void loadApps() {
        progress.setVisibility(View.VISIBLE);
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppInfo> apps = AppRepository.getApps(app);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) {
                            showApps(apps);
                        }
                    }
                });
            }
        }, "carhome-drawer").start();
    }

    private void showApps(List<AppInfo> apps) {
        adapter.setApps(apps);
        adapter.filter(search.getText().toString());
        progress.setVisibility(View.GONE);
        updateCount();
    }

    private void updateCount() {
        count.setText(getString(R.string.count_fmt, adapter.getCount(), adapter.totalCount()));
    }

    private void showOptions(final AppInfo app) {
        String[] items = {
                getString(R.string.opt_add_dock),
                getString(R.string.opt_app_info),
                getString(R.string.opt_uninstall)
        };
        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setIcon(app.icon)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String pkg = app.component.getPackageName();
                        if (which == 0) {
                            boolean added = Prefs.addToDock(AppDrawerActivity.this, app.key());
                            Toast.makeText(AppDrawerActivity.this,
                                    added ? R.string.added_dock : R.string.already_dock,
                                    Toast.LENGTH_SHORT).show();
                        } else if (which == 1) {
                            start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + pkg)));
                        } else {
                            start(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)));
                        }
                    }
                })
                .show();
    }

    private void start(Intent intent) {
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }
}
