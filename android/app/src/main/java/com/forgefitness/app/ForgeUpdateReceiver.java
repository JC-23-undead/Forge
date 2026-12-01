package com.forgefitness.app;

import android.app.DownloadManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class ForgeUpdateReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "forge_update_install";
    private static final int NOTIFICATION_ID = 69010;

    @Override public void onReceive(Context context, Intent intent) {
        if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) return;
        long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
        android.content.SharedPreferences prefs = context.getSharedPreferences("forge_updater", 0);
        long expected = prefs.getLong("download_id", -2);
        if (id < 0 || id != expected) return;

        DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        Uri uri = dm == null ? null : dm.getUriForDownloadedFile(id);
        if (uri == null) {
            Log.e("FORGE_UPDATER", "Descarga completada, pero no se pudo obtener el URI del APK.");
            return;
        }
        prefs.edit().putString("pending_uri", uri.toString()).putBoolean("install_started", false).apply();

        // If FORGE is visible, its foreground JS flow / MainActivity can open the installer.
        // A background receiver must not launch an Activity directly on Android 10+.
        if (MainActivity.isForgeVisible()) {
            if (Build.VERSION.SDK_INT >= 26 && !context.getPackageManager().canRequestPackageInstalls()) {
                showPermissionNotification(context);
            } else {
                tryInstallPending(context);
            }
        } else {
            showInstallNotification(context);
        }
    }

    private static Intent buildInstallIntent(Context context, Uri apkUri) {
        Intent install = new Intent(Intent.ACTION_INSTALL_PACKAGE);
        install.setDataAndType(apkUri, "application/vnd.android.package-archive");
        install.setClipData(ClipData.newRawUri("FORGE update", apkUri));
        install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return install;
    }

    private static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Actualizaciones de FORGE", NotificationManager.IMPORTANCE_HIGH));
            }
        }
    }

    private static void showInstallNotification(Context context) {
        String raw = context.getSharedPreferences("forge_updater", 0).getString("pending_uri", "");
        if (raw.isEmpty()) return;
        Uri apkUri = Uri.parse(raw);
        ensureChannel(context);
        Intent install = buildInstallIntent(context, apkUri);
        PendingIntent pending = PendingIntent.getActivity(context, NOTIFICATION_ID, install,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(context.getApplicationInfo().icon)
                .setContentTitle("FORGE · Actualización lista")
                .setContentText("Toca aquí para abrir el instalador de Android")
                .setStyle(new NotificationCompat.BigTextStyle().bigText("La actualización de FORGE ya se descargó. Toca esta notificación para abrir directamente el instalador y confirma la instalación."))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            try { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build()); }
            catch (SecurityException e) { Log.e("FORGE_UPDATER", "Permiso de notificaciones no concedido", e); }
        } else {
            Log.w("FORGE_UPDATER", "Permiso de notificaciones no concedido; abre FORGE para continuar la instalación.");
        }
    }

    private static void showPermissionNotification(Context context) {
        ensureChannel(context);
        Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.getPackageName()));
        PendingIntent pending = PendingIntent.getActivity(context, NOTIFICATION_ID + 1, settings,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(context.getApplicationInfo().icon)
                .setContentTitle("FORGE · Permiso necesario")
                .setContentText("Permite a FORGE instalar actualizaciones y vuelve a la aplicación")
                .setContentIntent(pending).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH);
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            try { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build()); }
            catch (SecurityException e) { Log.e("FORGE_UPDATER", "No se pudo mostrar la notificación de permiso", e); }
        }
    }

    public static boolean tryInstallPending(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences("forge_updater", 0);
        if (prefs.getBoolean("install_started", false)) return true;
        String raw = prefs.getString("pending_uri", "");
        if (raw.isEmpty()) return false;
        if (Build.VERSION.SDK_INT >= 26 && !context.getPackageManager().canRequestPackageInstalls()) return false;
        Uri apkUri = Uri.parse(raw);
        try {
            context.startActivity(buildInstallIntent(context, apkUri));
            prefs.edit().remove("pending_uri").putBoolean("install_started", true).apply();
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID);
            return true;
        } catch (Exception error) {
            Log.e("FORGE_UPDATER", "No se pudo abrir el instalador de Android", error);
            return false;
        }
    }
}
