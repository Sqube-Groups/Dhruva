package com.sqube.dhruva;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.OnNmeaMessageListener;
import android.location.altitude.AltitudeConverter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The phone's place while the compass is open. Uses only Android itself, and never the internet. */
final class Locator implements LocationListener {
    Location here;
    /** Height above the sea in metres, NaN when unknown. */
    double height = Double.NaN;

    private final Context context;
    private final LocationManager manager;
    private final Runnable changed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final OnNmeaMessageListener sentences = (text, time) -> {
        double h = Text.seaLevel(text);
        if (!Double.isNaN(h)) height(h);
    };
    private ExecutorService worker;
    private AltitudeConverter converter;
    private boolean running;

    Locator(Context c, Runnable changed) {
        context = c;
        this.changed = changed;
        manager = c.getSystemService(LocationManager.class);
    }

    boolean allowed() {
        return context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    boolean exact() {
        return context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    boolean switchedOn() {
        return manager != null && (Build.VERSION.SDK_INT >= 28 ? manager.isLocationEnabled()
                : manager.isProviderEnabled(LocationManager.GPS_PROVIDER) || manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
    }

    @SuppressLint("MissingPermission") void start() {
        if (running || manager == null || !allowed()) return;
        running = true;
        String[] names = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, Build.VERSION.SDK_INT >= 31 ? LocationManager.FUSED_PROVIDER : null};
        for (String name : names) {
            if (name == null || !manager.getAllProviders().contains(name) || name.equals(LocationManager.GPS_PROVIDER) && !exact()) continue;
            Location last = manager.getLastKnownLocation(name);
            if (last != null && age(last) < 120) take(last);
            manager.requestLocationUpdates(name, 1000, 0, this, Looper.getMainLooper());
        }
        if (exact()) manager.addNmeaListener(sentences, main);
        if (Build.VERSION.SDK_INT >= 34) {
            worker = Executors.newSingleThreadExecutor();
            if (converter == null) converter = new AltitudeConverter();
        }
    }

    void stop() {
        if (!running) return;
        running = false;
        manager.removeUpdates(this);
        manager.removeNmeaListener(sentences);
        if (worker != null) worker.shutdownNow();
        worker = null;
    }

    private static double age(Location l) {
        return (SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos()) / 1e9;
    }

    /** Keeps the best place: a rough one never replaces a fresh, exact one. */
    private void take(Location l) {
        if (here != null && age(here) < 10 && l.getAccuracy() > here.getAccuracy() * 1.5f) return;
        here = l;
        changed.run();
    }

    @Override public void onLocationChanged(Location l) {
        take(l);
        if (Build.VERSION.SDK_INT < 34 || worker == null || !l.hasAltitude()) return;
        Location copy = new Location(l);
        worker.execute(() -> {
            if (Build.VERSION.SDK_INT < 34) return;
            try {
                if (!copy.hasMslAltitude()) converter.addMslAltitudeToLocation(context, copy);
                if (copy.hasMslAltitude()) main.post(() -> height(copy.getMslAltitudeMeters()));
            } catch (IOException | IllegalArgumentException e) {
                // The satellites' own sentence still gives the height.
            }
        });
    }

    private void height(double metres) {
        height = Double.isNaN(height) || Math.abs(metres - height) > 30 ? metres : height + 0.2 * (metres - height);
        changed.run();
    }

    // Android 8 to 10 call these, and crash when they are missing.
    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override public void onProviderEnabled(String provider) {
        changed.run();
    }

    @Override public void onProviderDisabled(String provider) {
        changed.run();
    }
}
