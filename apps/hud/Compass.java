package com.majkeylab.airwave;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

/** Magnetic north. The Snow2 sensor board is tilted ten degrees inside the housing. */
final class Compass implements SensorEventListener {
    private static final String[] POINTS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private final SensorManager sensors;
    private final float[] gravity = new float[3], field = new float[3], angles = new float[3];
    private final float[] board = new float[9], head = new float[9];
    private long motionAt, fieldAt, computedAt;
    private float heading = Float.NaN;

    Compass(SensorManager sensors) { this.sensors = sensors; }

    void start() {
        Sensor acceleration = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor magnetic = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (acceleration != null && magnetic != null) {
            sensors.registerListener(this, acceleration, SensorManager.SENSOR_DELAY_NORMAL);
            sensors.registerListener(this, magnetic, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    void stop() {
        sensors.unregisterListener(this);
        motionAt = fieldAt = computedAt = 0;
        heading = Float.NaN;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override public void onSensorChanged(SensorEvent event) {
        long now = SystemClock.elapsedRealtime();
        boolean isField = event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD;
        float[] axis = isField ? field : gravity;
        if (isField) fieldAt = now; else motionAt = now;
        float[] raw = event.values;
        // Snow2 (lean_jet) HeadingService maps both sensors to (-Y, X, Z)
        // and reverses magnetic Z before compensating for the enclosure tilt.
        float z = isField ? -raw[2] : raw[2];
        axis[0] = -raw[1];
        axis[1] = raw[0] * 0.984808f + z * 0.173648f;
        axis[2] = z * 0.984808f - raw[0] * 0.173648f;
        if (motionAt == 0 || fieldAt == 0 || Math.abs(motionAt - fieldAt) > 800 ||
                now - computedAt < 120) return;
        if (!SensorManager.getRotationMatrix(board, null, gravity, field) ||
                !SensorManager.remapCoordinateSystem(board, SensorManager.AXIS_MINUS_Z,
                        SensorManager.AXIS_MINUS_Y, head)) return;
        float next = (float) Math.toDegrees(SensorManager.getOrientation(head, angles)[0]);
        // Filter on the shortest arc, including crossings of magnetic north.
        if (Float.isNaN(heading) || now - computedAt > 1500) heading = next;
        else {
            float delta = (next - heading + 540) % 360 - 180;
            // This unit jitters by several degrees at rest. Follow deliberate turns faster.
            heading += delta * (Math.abs(delta) < 14 ? .14f : .65f);
        }
        heading = (heading + 360) % 360;
        computedAt = now;
    }

    int degrees() {
        return Float.isNaN(heading) || SystemClock.elapsedRealtime() - computedAt > 1500
                ? -1 : Math.round(heading) % 360;
    }

    static String label(int degrees) {
        return degrees < 0 ? "Compass --" : degrees + "° " + POINTS[((degrees + 22) / 45) % 8];
    }
}
