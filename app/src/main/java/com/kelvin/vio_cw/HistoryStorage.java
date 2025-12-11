package com.kelvin.vio_cw;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class HistoryStorage {
    private static final String PREF_NAME = "history_data";

    public static void save(Context ctx, String label, float conf, float latency, float safe, float viol) {
        try {
            SharedPreferences pref = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(pref.getString("records", "[]"));

            JSONObject obj = new JSONObject();
            obj.put("label", label);
            obj.put("confidence", conf);
            obj.put("latency", latency);
            obj.put("safe", safe);
            obj.put("violence", viol);
            obj.put("time", System.currentTimeMillis());

            arr.put(obj);
            pref.edit().putString("records", arr.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    public static JSONArray load(Context ctx) {
        SharedPreferences pref = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        try {
            return new JSONArray(pref.getString("records", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public static void clear(Context ctx) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().remove("records").apply();
    }
}
