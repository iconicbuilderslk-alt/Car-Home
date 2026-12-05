package com.carhome.launcher;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Today's weather for the top bar, from Open-Meteo (free, no account needed).
 * Refreshed at most every 30 minutes, only when the weather switch is on.
 */
public final class Weather {

    public interface Listener {
        void onWeather();
    }

    public static double temp = Double.NaN;
    public static int code = -1;
    public static int rain = -1;   // today's highest chance of rain, %
    private static long updated;
    private static double lat;
    private static double lon;
    private static boolean haveLocation;
    private static boolean busy;
    private static final List<Listener> LISTENERS = new ArrayList<Listener>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Weather() {
    }

    public static void add(Listener l) {
        if (!LISTENERS.contains(l)) LISTENERS.add(l);
    }

    public static void remove(Listener l) {
        LISTENERS.remove(l);
    }

    public static boolean ready() {
        return !Double.isNaN(temp);
    }

    static void location(Location l) {
        if (l == null) return;
        lat = l.getLatitude();
        lon = l.getLongitude();
        haveLocation = true;
    }

    public static void refresh(Context c) {
        if (busy || !Prefs.on(c, Prefs.WEATHER)) return;
        if (ready() && SystemClock.elapsedRealtime() - updated < 30 * 60 * 1000L) return;
        if (!haveLocation && Speed.allowed(c)) {
            try {
                LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
                Location l = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (l == null) l = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                location(l);
            } catch (SecurityException | IllegalArgumentException | NullPointerException ignored) {
            }
        }
        if (!haveLocation) return;
        busy = true;
        final double la = lat;
        final double lo = lon;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL u = new URL(String.format(Locale.US,
                            "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f"
                                    + "&current=temperature_2m,weather_code&daily=precipitation_probability_max"
                                    + "&timezone=auto&forecast_days=1", la, lo));
                    HttpURLConnection con = (HttpURLConnection) u.openConnection();
                    con.setConnectTimeout(10000);
                    con.setReadTimeout(10000);
                    StringBuilder sb = new StringBuilder();
                    BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = in.readLine()) != null) sb.append(line);
                    in.close();
                    con.disconnect();
                    JSONObject j = new JSONObject(sb.toString());
                    JSONObject cur = j.getJSONObject("current");
                    temp = cur.getDouble("temperature_2m");
                    code = cur.getInt("weather_code");
                    rain = j.getJSONObject("daily").getJSONArray("precipitation_probability_max").optInt(0, -1);
                    updated = SystemClock.elapsedRealtime();
                } catch (Exception ignored) {
                    // offline: keep the last reading
                }
                busy = false;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        for (Listener l : new ArrayList<Listener>(LISTENERS)) l.onWeather();
                    }
                });
            }
        }, "carhome-weather").start();
    }

    public static int icon() {
        if (code <= 1) return R.drawable.ic_sun;
        if (code >= 95) return R.drawable.ic_storm;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return R.drawable.ic_rain;
        return R.drawable.ic_cloud;
    }

    public static String text() {
        if (!ready()) return "";
        String t = Math.round(temp) + "°";
        return rain >= 0 ? t + "   ☂ " + rain + "%" : t; // umbrella: today's chance of rain
    }
}
