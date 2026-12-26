package com.sqube.dhruva;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Settings and saved places, in the app's private storage. */
final class Prefs {
    static final class Place {
        final String name;
        final double lat, lon;

        Place(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    final List<Place> places = new ArrayList<>();
    private final SharedPreferences box;

    Prefs(Context c) {
        box = c.getSharedPreferences("dhruva", Context.MODE_PRIVATE);
        places.addAll(read(box.getString("places", "[]")));
    }

    static List<Place> read(String json) {
        List<Place> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                double lat = o.getDouble("lat"), lon = o.getDouble("lon");
                if (Math.abs(lat) <= 90 && Math.abs(lon) <= 180) list.add(new Place(o.getString("name"), lat, lon));
            }
        } catch (JSONException e) {
            // A damaged list keeps what could be read.
        }
        return list;
    }

    static String write(List<Place> places) {
        JSONArray a = new JSONArray();
        try {
            for (Place p : places) a.put(new JSONObject().put("name", p.name).put("lat", p.lat).put("lon", p.lon));
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
        return a.toString();
    }

    void savePlaces() {
        box.edit().putString("places", write(places)).apply();
    }

    boolean on(String key) {
        boolean usual = key.equals("true_north") || key.equals("ticks");
        if (key.equals("feet")) usual = Locale.getDefault().getCountry().equals("US");
        return box.getBoolean(key, usual);
    }

    void set(String key, boolean on) {
        box.edit().putBoolean(key, on).apply();
    }

    int look() {
        return Math.max(0, Math.min(Look.ALL.length - 1, box.getInt("look", 0)));
    }

    void look(int which) {
        box.edit().putInt("look", which).apply();
    }

    /** The rough area, to about 1 km, so that true north works at once next time. NaN when unknown. */
    double[] area() {
        return new double[] {box.getFloat("lat", Float.NaN), box.getFloat("lon", Float.NaN)};
    }

    void area(double lat, double lon) {
        float a = Math.round(lat * 100) / 100f, b = Math.round(lon * 100) / 100f;
        if (a != box.getFloat("lat", Float.NaN) || b != box.getFloat("lon", Float.NaN)) box.edit().putFloat("lat", a).putFloat("lon", b).apply();
    }
}
