package com.forgefitness.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.content.pm.ServiceInfo;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ForgeStepService extends Service implements SensorEventListener {
    private static final String CHANNEL = "forge_phone_steps";
    private static final int NOTIFICATION_ID = 7201;
    private SensorManager sensorManager;
    private Sensor stepCounter;
    private Sensor stepDetector;
    private android.content.SharedPreferences prefs;

    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("forge_steps", MODE_PRIVATE);
        if (!prefs.getBoolean("enabled", false)) { stopSelf(); return; }
        createChannel();
        startAsForeground();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepCounter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        boolean available = stepCounter != null || stepDetector != null;
        prefs.edit().putBoolean("available", available).apply();
        if (stepCounter != null) sensorManager.registerListener(this, stepCounter, SensorManager.SENSOR_DELAY_NORMAL);
        else if (stepDetector != null) sensorManager.registerListener(this, stepDetector, SensorManager.SENSOR_DELAY_NORMAL);
        else { prefs.edit().putBoolean("enabled", false).apply(); stopForeground(true); stopSelf(); }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (prefs == null || !prefs.getBoolean("enabled", false)) { stopSelf(); return START_NOT_STICKY; }
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Contador de pasos FORGE", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Mantiene activo el contador de pasos del teléfono");
            channel.setShowBadge(false);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    private void startAsForeground() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
        PendingIntent pending = launch == null ? null : PendingIntent.getActivity(this, 7201, launch, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        builder.setSmallIcon(getApplicationInfo().icon).setContentTitle("FORGE · Pasos activos").setContentText("Seguimiento de pasos activado por ti").setOngoing(true).setOnlyAlertOnce(true);
        if (pending != null) builder.setContentIntent(pending);
        Notification notification = builder.build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
        else startForeground(NOTIFICATION_ID, notification);
    }

    @Override public void onSensorChanged(SensorEvent event) {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String savedDate = prefs.getString("date", "");
        android.content.SharedPreferences.Editor edit = prefs.edit();
        int count = prefs.getInt("count", 0);
        boolean newDay = !today.equals(savedDate);

        // Reset the daily baseline atomically. Do not reuse yesterday's sensor
        // baseline or segment count when the first event of a new day arrives.
        if (newDay) {
            count = 0;
            edit.putString("date", today).putInt("count", 0);
            if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
                float total = event.values[0];
                edit.putFloat("baseline", total)
                    .putFloat("lastTotal", total)
                    .putInt("segmentBaseCount", 0)
                    .apply();
                ForgeWidgetProvider.updateAll(this);
                updateNotification(0);
                return;
            }
        }

        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            float total = event.values[0];
            float last = prefs.getFloat("lastTotal", total);
            float baseline = prefs.getFloat("baseline", total);
            if (total < last) {
                // The device rebooted and the cumulative hardware counter restarted.
                baseline = total;
                edit.putFloat("baseline", baseline).putInt("segmentBaseCount", count);
            }
            int segmentBase = prefs.getInt("segmentBaseCount", 0);
            count = Math.max(count, segmentBase + Math.max(0, Math.round(total - baseline)));
            edit.putFloat("lastTotal", total).putInt("count", count);
        } else {
            count += Math.max(1, Math.round(event.values[0]));
            edit.putInt("count", count);
        }

        edit.putString("date", today).apply();
        ForgeWidgetProvider.updateAll(this);
        updateNotification(count);
    }

    private void updateNotification(int count) {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        builder.setSmallIcon(getApplicationInfo().icon).setContentTitle("FORGE · Pasos de hoy").setContentText(String.format(Locale.getDefault(), "Llevas %,d pasos · seguimiento activo", count)).setOngoing(true).setOnlyAlertOnce(true);
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID, builder.build());
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { if (sensorManager != null) sensorManager.unregisterListener(this); super.onDestroy(); }
}
