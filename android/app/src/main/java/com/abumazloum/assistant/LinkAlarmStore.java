package com.abumazloum.assistant;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.util.Map;

/** Keeps pending alarms so they survive a phone restart. */
public class LinkAlarmStore {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("link_alarms", Context.MODE_PRIVATE);
    }

    public static void save(Context c, int id, String url, long at, String note) {
        try {
            JSONObject o = new JSONObject();
            o.put("url", url);
            o.put("at", at);
            o.put("note", note);
            prefs(c).edit().putString(String.valueOf(id), o.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static void remove(Context c, int id) {
        prefs(c).edit().remove(String.valueOf(id)).apply();
    }

    public static void rearmAll(Context c) {
        for (Map.Entry<String, ?> e : prefs(c).getAll().entrySet()) {
            try {
                JSONObject o = new JSONObject(String.valueOf(e.getValue()));
                int id = Integer.parseInt(e.getKey());
                long at = o.getLong("at");
                String url = o.getString("url");
                String note = o.optString("note", "");
                if (at < System.currentTimeMillis() - 60_000) {
                    remove(c, id);
                } else {
                    LinkAlarmReceiver.arm(c, id, url, Math.max(at, System.currentTimeMillis() + 2000), note);
                }
            } catch (Exception ignored) {
            }
        }
    }
}
