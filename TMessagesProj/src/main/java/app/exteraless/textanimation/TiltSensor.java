package app.exteraless.textanimation;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.View;

final class TiltSensor {
    private final Settings settings;
    private SensorEventListener tiltListener;
    private SensorManager tiltSensorManager;
    boolean tiltRegistered = false;
    volatile float tiltX = 0.0f;
    volatile float tiltY = 1.0f;

    TiltSensor(Settings settings) {
        this.settings = settings;
    }

    void ensure(View view) {
        if (!this.settings.tiltWindEnabled || this.tiltRegistered || view == null) {
            return;
        }
        try {
            Context context = view.getContext();
            Context applicationContext = context == null ? null : context.getApplicationContext();
            if (applicationContext != null) {
                context = applicationContext;
            }
            if (context == null) {
                return;
            }
            Object systemService = context.getSystemService("sensor");
            if (!(systemService instanceof SensorManager)) {
                return;
            }
            SensorManager sensorManager = (SensorManager) systemService;
            Sensor defaultSensor = sensorManager.getDefaultSensor(9);
            if (defaultSensor == null) {
                defaultSensor = sensorManager.getDefaultSensor(1);
            }
            if (defaultSensor == null) {
                return;
            }
            SensorEventListener sensorEventListener = new SensorEventListener() { // from class: com.textanimation.TiltSensor.1
                @Override // android.hardware.SensorEventListener
                public void onSensorChanged(SensorEvent sensorEvent) {
                    TiltSensor.this.update(sensorEvent);
                }

                @Override // android.hardware.SensorEventListener
                public void onAccuracyChanged(Sensor sensor, int i) {
                }
            };
            sensorManager.registerListener(sensorEventListener, defaultSensor, 2);
            this.tiltSensorManager = sensorManager;
            this.tiltListener = sensorEventListener;
            this.tiltRegistered = true;
        } catch (Throwable th) {
            AnimLog.report("tilt sensor", th);
        }
    }

    public void update(SensorEvent sensorEvent) {
        if (sensorEvent != null) {
            try {
                if (sensorEvent.values != null && sensorEvent.values.length >= 2) {
                    float fMax = Math.max(-1.0f, Math.min(1.0f, (-sensorEvent.values[0]) / 9.80665f));
                    float fMax2 = Math.max(-1.0f, Math.min(1.0f, sensorEvent.values[1] / 9.80665f));
                    float fMin = Math.min(1.0f, ((float) Math.sqrt((fMax * fMax) + (fMax2 * fMax2))) / 0.35f);
                    this.tiltX += ((fMax * fMin) - this.tiltX) * 0.25f;
                    this.tiltY += (((fMax2 * fMin) + (1.0f - fMin)) - this.tiltY) * 0.25f;
                }
            } catch (Throwable th) {
                AnimLog.report("update", th);
            }
        }
    }

    void release() {
        SensorEventListener sensorEventListener;
        try {
            SensorManager sensorManager = this.tiltSensorManager;
            if (sensorManager != null && (sensorEventListener = this.tiltListener) != null) {
                sensorManager.unregisterListener(sensorEventListener);
            }
        } catch (Throwable th) {
            try {
                AnimLog.report("release", th);
            } finally {
                this.tiltSensorManager = null;
                this.tiltListener = null;
                this.tiltRegistered = false;
                this.tiltX = 0.0f;
                this.tiltY = 1.0f;
            }
        }
    }
}
