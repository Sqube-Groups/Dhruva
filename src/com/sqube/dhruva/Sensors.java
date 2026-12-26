package com.sqube.dhruva;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/** Reads the direction from the phone's own mix of magnet, motion and turn sensors. */
final class Sensors implements SensorEventListener {
    static final int GOOD = 0, FAIR = 1, POOR = 2;

    /** The rotation of the phone in the world; valid once ready. */
    final float[] matrix = new float[9];
    boolean ready;
    /** Strength of the magnetic field around the phone in microtesla. */
    double strength = Double.NaN;
    int quality = GOOD;

    private final SensorManager manager;
    private final Sensor direction, magnet, gravity;
    private final float[] vector = new float[4], down = new float[3], field = new float[3];

    Sensors(Context c) {
        manager = c.getSystemService(SensorManager.class);
        magnet = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        gravity = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor best = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        direction = best != null ? best : manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR);
    }

    /** Without a magnet sensor a phone can't know where north is. */
    boolean canWork() {
        return magnet != null && (direction != null || gravity != null);
    }

    void start() {
        ready = false;
        strength = Double.NaN;
        if (!canWork()) return;
        manager.registerListener(this, magnet, SensorManager.SENSOR_DELAY_GAME);
        manager.registerListener(this, direction != null ? direction : gravity, SensorManager.SENSOR_DELAY_GAME);
    }

    void stop() {
        manager.unregisterListener(this);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        int type = e.sensor.getType();
        if (type == Sensor.TYPE_MAGNETIC_FIELD) {
            double now = Math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]);
            strength = Double.isNaN(strength) ? now : strength + 0.05 * (now - strength);
            if (direction == null) mix(e.values, field);
        } else if (type == Sensor.TYPE_ACCELEROMETER) {
            mix(e.values, down);
            if (SensorManager.getRotationMatrix(matrix, null, down, field)) ready = true;
        } else {
            System.arraycopy(e.values, 0, vector, 0, Math.min(4, e.values.length)); // some phones fail on longer ones
            SensorManager.getRotationMatrixFromVector(matrix, vector);
            ready = true;
        }
    }

    private static void mix(float[] from, float[] to) {
        for (int i = 0; i < 3; i++) to[i] += 0.15f * (from[i] - to[i]);
    }

    @Override public void onAccuracyChanged(Sensor s, int accuracy) {
        if (s.getType() != Sensor.TYPE_MAGNETIC_FIELD) return;
        quality = accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH ? GOOD : accuracy == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM ? FAIR : POOR;
    }
}
