package com.carhome.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * App languages. Text is written in English in the code and looked up in res/raw/lang_xx.txt
 * (one line per text: English, a tab, then the translation). Missing lines stay in English.
 */
public final class L {

    public static final String[] IDS = {"auto", "en", "si", "hi", "ms", "id"};
    public static final String[] NAMES = {"Automatic (phone language)", "English", "සිංහල · Sinhala",
            "हिन्दी · Hindi", "Bahasa Melayu · Malay", "Bahasa Indonesia · Indonesian"};

    private static Map<String, String> map;
    private static String loaded = "";

    private L() {
    }

    /** The language in use: en, si, hi, ms or id. */
    public static String current(Context c) {
        String want = Prefs.get(c, Prefs.LANG);
        if ("auto".equals(want)) {
            want = Locale.getDefault().getLanguage();
            if ("in".equals(want)) want = "id";
        }
        if ("si".equals(want) || "hi".equals(want) || "ms".equals(want) || "id".equals(want)) return want;
        return "en";
    }

    public static void init(Context c) {
        String want = current(c);
        if (want.equals(loaded)) return;
        loaded = want;
        map = null;
        int res;
        switch (want) {
            case "si":
                res = R.raw.lang_si;
                break;
            case "hi":
                res = R.raw.lang_hi;
                break;
            case "ms":
                res = R.raw.lang_ms;
                break;
            case "id":
                res = R.raw.lang_id;
                break;
            default:
                return;
        }
        Map<String, String> m = new HashMap<String, String>();
        try {
            InputStream in = c.getResources().openRawResource(res);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab > 0 && tab < line.length() - 1) {
                    m.put(line.substring(0, tab), line.substring(tab + 1));
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
        map = m;
    }

    /** Translates one piece of English text into the chosen language. */
    public static String t(String english) {
        if (map == null || english == null) return english;
        String v = map.get(english);
        return v != null ? v : english;
    }
}
