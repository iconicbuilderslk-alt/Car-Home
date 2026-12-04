package com.carhome.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The car home screen: clock, six big tiles and a dock of favourite apps. */
public class HomeActivity extends Activity {

    private static final int REQ_PICK_TILE = 100;
    private static final String STATE_PENDING = "pendingTile";

    // Tile ids (also used as preference keys)
    private static final String T_NAV = "nav";
    private static final String T_MUSIC = "music";
    private static final String T_PHONE = "phone";
    private static final String T_RADIO = "radio";
    private static final String T_SETTINGS = "settings";
    private static final String T_APPS = "apps";

    // Apps tried in order when a tile has not been set by the user yet
    private static final String[] NAV_APPS = {
            "com.google.android.apps.maps", "com.waze", "com.google.android.apps.mapslite",
            "com.here.app.maps", "com.sygic.aura", "app.organicmaps", "net.osmand",
            "com.mapswithme.maps.pro", "cz.aponia.bor3"
    };
    private static final String[] MUSIC_APPS = {
            "com.spotify.music", "com.google.android.apps.youtube.music", "com.google.android.music",
            "com.microntek.music", "com.syu.music", "com.android.music", "com.maxmpz.audioplayer",
            "com.sec.android.app.music", "com.miui.player"
    };
    private static final String[] PHONE_APPS = {
            "com.microntek.bluetooth", "com.syu.bt", "com.android.bluetooth.hfp"
    };
    private static final String[] RADIO_APPS = {
            "com.microntek.radio", "com.syu.radio", "com.android.fmradio", "com.android.radio",
            "com.caf.fmradio", "com.fihtdc.fmradio", "com.sec.android.app.fm"
    };

    private TextView tvTime;
    private TextView tvAmPm;
    private TextView tvDate;
    private TextView tvBattery;
    private LinearLayout dock;
    private String pendingTile;
    private boolean receiversRegistered;

    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                updateBattery(intent);
            } else if (LauncherService.ACTION_APPS_CHANGED.equals(action)) {
                refreshDock();
                refreshTiles();
            } else {
                updateClock();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        if (savedInstanceState != null) {
            pendingTile = savedInstanceState.getString(STATE_PENDING);
        }

        tvTime = (TextView) findViewById(R.id.tvTime);
        tvAmPm = (TextView) findViewById(R.id.tvAmPm);
        tvDate = (TextView) findViewById(R.id.tvDate);
        tvBattery = (TextView) findViewById(R.id.tvBattery);
        dock = (LinearLayout) findViewById(R.id.dock);

        bindTile(R.id.tileNav, T_NAV, R.drawable.ic_nav, R.string.tile_nav);
        bindTile(R.id.tileMusic, T_MUSIC, R.drawable.ic_music, R.string.tile_music);
        bindTile(R.id.tilePhone, T_PHONE, R.drawable.ic_phone, R.string.tile_phone);
        bindTile(R.id.tileRadio, T_RADIO, R.drawable.ic_radio, R.string.tile_radio);
        bindTile(R.id.tileSettings, T_SETTINGS, R.drawable.ic_settings, R.string.tile_settings);
        bindTile(R.id.tileApps, T_APPS, R.drawable.ic_apps, R.string.tile_apps);

        View clockPanel = findViewById(R.id.clockPanel);
        clockPanel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tryStart(new Intent(Settings.ACTION_DATE_SETTINGS));
            }
        });

        LauncherService.start(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PENDING, pendingTile);
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(LauncherService.ACTION_APPS_CHANGED);
        Intent sticky = registerReceiver(systemReceiver, f);
        receiversRegistered = true;
        if (sticky != null && Intent.ACTION_BATTERY_CHANGED.equals(sticky.getAction())) {
            updateBattery(sticky);
        }
        updateClock();
        refreshTiles();
        refreshDock();
        LauncherService.start(this);
    }

    @Override
    protected void onPause() {
        if (receiversRegistered) {
            try {
                unregisterReceiver(systemReceiver);
            } catch (Exception ignored) {
            }
            receiversRegistered = false;
        }
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        // This is the home screen: Back does nothing.
    }

    // ---------------------------------------------------------------- clock & battery

    private void updateClock() {
        Date now = new Date();
        Locale loc = Locale.getDefault();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(this);
        tvTime.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", loc).format(now));
        if (h24) {
            tvAmPm.setVisibility(View.GONE);
        } else {
            tvAmPm.setVisibility(View.VISIBLE);
            tvAmPm.setText(new SimpleDateFormat("a", loc).format(now));
        }
        tvDate.setText(new SimpleDateFormat("EEEE, d MMMM yyyy", loc).format(now));
    }

    private void updateBattery(Intent intent) {
        boolean present = intent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true);
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        if (!present || level < 0 || scale <= 0) {
            tvBattery.setVisibility(View.GONE); // most head units have no battery
            return;
        }
        int pct = Math.round(level * 100f / scale);
        String text = getString(R.string.battery_fmt, pct);
        if (plugged != 0) {
            text += " · " + getString(R.string.charging);
        }
        tvBattery.setText(text);
        tvBattery.setVisibility(View.VISIBLE);
    }

    // ---------------------------------------------------------------- tiles

    private void bindTile(int viewId, final String tileId, int iconRes, int titleRes) {
        View tile = findViewById(viewId);
        ((ImageView) tile.findViewById(R.id.tileIcon)).setImageResource(iconRes);
        ((TextView) tile.findViewById(R.id.tileTitle)).setText(titleRes);
        tile.setTag(tileId);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onTileClick(tileId);
            }
        });
        tile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                onTileLongClick(tileId);
                return true;
            }
        });
    }

    private void refreshTiles() {
        setTileSub(R.id.tileNav, T_NAV);
        setTileSub(R.id.tileMusic, T_MUSIC);
        setTileSub(R.id.tilePhone, T_PHONE);
        setTileSub(R.id.tileRadio, T_RADIO);
        setTileSub(R.id.tileSettings, T_SETTINGS);
        ((TextView) findViewById(R.id.tileApps).findViewById(R.id.tileSub)).setText(R.string.tile_apps_sub);
    }

    private void setTileSub(int viewId, String tileId) {
        TextView sub = (TextView) findViewById(viewId).findViewById(R.id.tileSub);
        String label = AppRepository.labelOf(this, Prefs.getTile(this, tileId));
        sub.setText(label != null ? label : getString(R.string.tile_default_sub));
    }

    private void onTileClick(String tileId) {
        if (T_APPS.equals(tileId)) {
            openDrawer();
            return;
        }
        String key = Prefs.getTile(this, tileId);
        if (key != null && AppRepository.labelOf(this, key) != null) {
            if (AppRepository.launch(this, ComponentName.unflattenFromString(key))) {
                return;
            }
        }
        boolean ok = false;
        if (T_NAV.equals(tileId)) {
            ok = AppRepository.launchFirstInstalled(this, NAV_APPS)
                    || tryStart(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")));
        } else if (T_MUSIC.equals(tileId)) {
            ok = AppRepository.launchFirstInstalled(this, MUSIC_APPS);
            if (!ok && Build.VERSION.SDK_INT >= 15) {
                ok = tryStart(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));
            }
        } else if (T_PHONE.equals(tileId)) {
            ok = AppRepository.launchFirstInstalled(this, PHONE_APPS)
                    || tryStart(new Intent(Intent.ACTION_DIAL));
        } else if (T_RADIO.equals(tileId)) {
            ok = AppRepository.launchFirstInstalled(this, RADIO_APPS);
        } else if (T_SETTINGS.equals(tileId)) {
            ok = tryStart(new Intent(Settings.ACTION_SETTINGS));
        }
        if (!ok) {
            Toast.makeText(this, R.string.choose_app_hint, Toast.LENGTH_LONG).show();
            pickAppForTile(tileId);
        }
    }

    private void onTileLongClick(final String tileId) {
        if (T_APPS.equals(tileId)) {
            openDrawer();
            return;
        }
        String[] items = {getString(R.string.choose_app), getString(R.string.reset_default)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.tile_options)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            pickAppForTile(tileId);
                        } else {
                            Prefs.setTile(HomeActivity.this, tileId, null);
                            refreshTiles();
                        }
                    }
                })
                .show();
    }

    private void pickAppForTile(String tileId) {
        pendingTile = tileId;
        Intent i = new Intent(this, AppDrawerActivity.class);
        i.putExtra(AppDrawerActivity.EXTRA_PICK, true);
        startActivityForResult(i, REQ_PICK_TILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_TILE && resultCode == RESULT_OK && data != null && pendingTile != null) {
            String key = data.getStringExtra(AppDrawerActivity.EXTRA_RESULT);
            if (key != null) {
                Prefs.setTile(this, pendingTile, key);
            }
            pendingTile = null;
            refreshTiles();
        }
    }

    private boolean tryStart(Intent intent) {
        if (intent == null) {
            return false;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void openDrawer() {
        startActivity(new Intent(this, AppDrawerActivity.class));
    }

    // ---------------------------------------------------------------- dock

    private void refreshDock() {
        dock.removeAllViews();
        PackageManager pm = getPackageManager();
        LayoutInflater inflater = getLayoutInflater();
        List<String> keys = Prefs.getDock(this);
        List<String> stillInstalled = new ArrayList<String>();

        for (final String key : keys) {
            final ComponentName cn = ComponentName.unflattenFromString(key);
            if (cn == null) {
                continue;
            }
            ActivityInfo ai;
            try {
                ai = pm.getActivityInfo(cn, 0);
            } catch (Exception e) {
                continue; // uninstalled
            }
            stillInstalled.add(key);
            final String label = String.valueOf(ai.loadLabel(pm));
            View item = inflater.inflate(R.layout.item_dock, dock, false);
            ((ImageView) item.findViewById(R.id.dockIcon)).setImageDrawable(ai.loadIcon(pm));
            ((TextView) item.findViewById(R.id.dockLabel)).setText(label);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    AppRepository.launch(HomeActivity.this, cn);
                }
            });
            item.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmRemoveFromDock(key, label);
                    return true;
                }
            });
            dock.addView(item);
        }
        if (stillInstalled.size() != keys.size()) {
            Prefs.setDock(this, stillInstalled);
        }

        View add = inflater.inflate(R.layout.item_dock, dock, false);
        ((ImageView) add.findViewById(R.id.dockIcon)).setImageResource(R.drawable.ic_add);
        ((TextView) add.findViewById(R.id.dockLabel)).setText(R.string.dock_add);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(HomeActivity.this, R.string.dock_add_hint, Toast.LENGTH_LONG).show();
                openDrawer();
            }
        });
        dock.addView(add);
    }

    private void confirmRemoveFromDock(final String key, String label) {
        new AlertDialog.Builder(this)
                .setTitle(label)
                .setMessage(R.string.dock_remove_q)
                .setPositiveButton(R.string.remove, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.removeFromDock(HomeActivity.this, key);
                        refreshDock();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
