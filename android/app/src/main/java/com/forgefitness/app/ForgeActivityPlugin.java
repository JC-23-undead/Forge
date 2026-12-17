package com.forgefitness.app;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.Settings;
import android.content.pm.PackageManager;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;
import android.util.Base64;

import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.OutputStream;

@CapacitorPlugin(name = "ForgeActivity", permissions = {
        @Permission(alias = "activityRecognition", strings = { Manifest.permission.ACTIVITY_RECOGNITION })
})
public class ForgeActivityPlugin extends Plugin {
    @PluginMethod
    public void startStepTracking(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && getPermissionState("activityRecognition") != PermissionState.GRANTED) {
            requestPermissionForAlias("activityRecognition", call, "activityPermissionResult");
            return;
        }
        startService(call);
    }

    @PermissionCallback
    private void activityPermissionResult(PluginCall call) {
        if (getPermissionState("activityRecognition") == PermissionState.GRANTED) startService(call);
        else call.reject("Necesitas permitir Actividad física para contar pasos.", "PERMISSION_DENIED");
    }

    private void startService(PluginCall call) {
        try {
            android.content.Context context = getContext();
            context.getSharedPreferences("forge_steps", 0).edit().putBoolean("enabled", true).apply();
            android.content.Intent intent = new android.content.Intent(context, ForgeStepService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent);
            else context.startService(intent);
            com.getcapacitor.JSObject started = new com.getcapacitor.JSObject();
            started.put("started", true);
            call.resolve(started);
        } catch (Exception e) { call.reject("No se pudo iniciar el contador: " + e.getMessage()); }
    }

    @PluginMethod
    public void ensureStepTracking(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && getPermissionState("activityRecognition") != PermissionState.GRANTED) {
            com.getcapacitor.JSObject result = new com.getcapacitor.JSObject();
            result.put("started", false);
            result.put("permissionGranted", false);
            call.resolve(result);
            return;
        }
        startService(call);
    }

    @PluginMethod
    public void stopStepTracking(PluginCall call) {
        try {
            android.content.Context context = getContext();
            context.getSharedPreferences("forge_steps", 0).edit().putBoolean("enabled", false).apply();
            context.stopService(new android.content.Intent(context, ForgeStepService.class));
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
            out.put("stopped", true);
            call.resolve(out);
        } catch (Exception e) { call.reject("No se pudo pausar el contador: " + e.getMessage()); }
    }

    @PluginMethod
    public void getSteps(PluginCall call) { call.resolve(readStepData()); }

    private com.getcapacitor.JSObject readStepData() {
        android.content.SharedPreferences p = getContext().getSharedPreferences("forge_steps", 0);
        com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
        String savedDate = p.getString("date", "");
        String currentDate = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
        // Never expose yesterday's count as today's activity. Keep the saved date
        // untouched so ForgeStepService can establish a fresh sensor baseline
        // on the first sensor event of the new day.
        out.put("count", currentDate.equals(savedDate) ? p.getInt("count", 0) : 0);
        out.put("date", savedDate);
        out.put("available", p.getBoolean("available", false));
        out.put("enabled", p.getBoolean("enabled", false));
        out.put("source", "phone");
        return out;
    }


    @PluginMethod
    public void setWidgetRank(PluginCall call) {
        try {
            android.content.SharedPreferences prefs = getContext().getSharedPreferences("forge_widget", 0);
            int level = Math.max(1, call.getInt("level", 1));
            String rankName = call.getString("rankName", "Chispa");
            String rankSigil = call.getString("rankSigil", "✧");
            prefs.edit().putInt("level", level)
                    .putString("rankName", rankName)
                    .putString("rankSigil", rankSigil).apply();
            ForgeWidgetProvider.updateAll(getContext());
            com.getcapacitor.JSObject result = new com.getcapacitor.JSObject();
            result.put("updated", true);
            call.resolve(result);
        } catch (Exception e) {
            call.reject("No se pudo actualizar el rango del widget: " + e.getMessage());
        }
    }

    @PluginMethod
    public void syncWidgetData(PluginCall call) {
        try {
            android.content.SharedPreferences prefs = getContext().getSharedPreferences("forge_widget", 0);
            String date = call.getString("date", "");
            int water = call.getInt("water", 0);
            if (!date.equals(prefs.getString("date", ""))) water = 0;
            else water = Math.max(water, prefs.getInt("water", 0));
            prefs.edit().putString("date", date)
                    .putInt("calories", call.getInt("calories", 0))
                    .putInt("calorieGoal", call.getInt("calorieGoal", 2000))
                    .putInt("water", water).putInt("waterGoal", call.getInt("waterGoal", 2000))
                    .putInt("steps", call.getInt("steps", 0))
                    .putInt("trainingGoal", call.getInt("trainingGoal", 3))
                    .putInt("trainingDone", call.getInt("trainingDone", 0)).apply();
            org.json.JSONArray supplements = call.getData().optJSONArray("supplements");
            if (supplements != null) prefs.edit().putString("supplements", supplements.toString()).apply();
            ForgeWidgetProvider.updateAll(getContext());
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
            out.put("updated", true); out.put("water", water);
            String takenDate = prefs.getString("takenDate", "");
            out.put("takenDate", takenDate);
            out.put("takenIds", new org.json.JSONArray(takenDate.equals(date) ? prefs.getString("takenIds", "[]") : "[]"));
            call.resolve(out);
        } catch (Exception e) { call.reject("No se pudo actualizar el widget: " + e.getMessage()); }
    }

    @PluginMethod
    public void resetWidgetWater(PluginCall call) {
        try {
            String date = call.getString("date", "");
            if (date.isEmpty()) {
                call.reject("No se recibió la fecha del reinicio.");
                return;
            }
            android.content.SharedPreferences prefs = getContext().getSharedPreferences("forge_widget", 0);
            // An explicit reset must override the previous max-water merge used for widget additions.
            prefs.edit().putString("date", date).putInt("water", 0).apply();
            ForgeWidgetProvider.updateAll(getContext());
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
            out.put("reset", true);
            out.put("date", date);
            out.put("water", 0);
            call.resolve(out);
        } catch (Exception e) {
            call.reject("No se pudo reiniciar la hidratación del widget: " + e.getMessage());
        }
    }

    @PluginMethod
    public void getWidgetData(PluginCall call) {
        try {
            android.content.SharedPreferences p = getContext().getSharedPreferences("forge_widget", 0);
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
            out.put("date", p.getString("date", ""));
            out.put("water", p.getInt("water", 0));

            String takenDate = p.getString("takenDate", "");
            String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .format(new java.util.Date());
            out.put("takenDate", takenDate);

            // A malformed or outdated preference must not crash the widget bridge.
            org.json.JSONArray takenIds;
            if (takenDate.equals(today)) {
                try {
                    takenIds = new org.json.JSONArray(p.getString("takenIds", "[]"));
                } catch (org.json.JSONException e) {
                    takenIds = new org.json.JSONArray();
                }
            } else {
                takenIds = new org.json.JSONArray();
            }
            out.put("takenIds", takenIds);
            call.resolve(out);
        } catch (Exception e) {
            call.reject("Error al leer los datos del widget: " + e.getMessage());
        }
    }


    // FORGE OTA updater: GitHub Releases is the public distribution channel.
    private static final String RELEASES_API = "https://api.github.com/repos/JC-23-undead/Forge/releases/latest";

    @PluginMethod
    public void checkForUpdate(PluginCall call) {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(RELEASES_API).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
                int status = connection.getResponseCode();
                if (status != 200) throw new Exception("GitHub respondió HTTP " + status + ". Publica una Release con un APK para habilitar actualizaciones.");
                java.io.InputStream input = connection.getInputStream();
                java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[4096]; int n;
                while ((n = input.read(buffer)) != -1) output.write(buffer, 0, n);
                input.close();
                JSONObject release = new JSONObject(output.toString("UTF-8"));
                String tag = release.optString("tag_name", "").replaceFirst("^[vV]", "");
                String apkUrl = "";
                org.json.JSONArray assets = release.optJSONArray("assets");
                if (assets != null) for (int i=0;i<assets.length();i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    String name = asset == null ? "" : asset.optString("name", "");
                    if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) { apkUrl = asset.optString("browser_download_url", ""); break; }
                }
                String current = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0).versionName;
                boolean newer = compareVersions(tag, current) > 0;
                com.getcapacitor.JSObject result = new com.getcapacitor.JSObject();
                result.put("available", newer && !apkUrl.isEmpty());
                result.put("version", tag);
                result.put("currentVersion", current);
                result.put("downloadUrl", apkUrl);
                result.put("notes", release.optString("body", "Nueva versión de FORGE."));
                result.put("releaseUrl", release.optString("html_url", ""));
                call.resolve(result);
            } catch (Exception e) { call.reject("No se pudo comprobar la actualización: " + e.getMessage()); }
            finally { if (connection != null) connection.disconnect(); }
        }).start();
    }

    private int compareVersions(String a, String b) {
        try {
            String[] x=a.split("\\."), y=b.split("\\.");
            for(int i=0;i<Math.max(x.length,y.length);i++) {
                int av=i<x.length?Integer.parseInt(x[i].replaceAll("[^0-9].*$", "")):0;
                int bv=i<y.length?Integer.parseInt(y[i].replaceAll("[^0-9].*$", "")):0;
                if(av!=bv)return Integer.compare(av,bv);
            }
        } catch(Exception ignored) { return a.compareToIgnoreCase(b); }
        return 0;
    }

    @PluginMethod
    public void requestInstallPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 26 && !getContext().getPackageManager().canRequestPackageInstalls()) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getContext().getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject(); out.put("granted", false); call.resolve(out);
        } else { com.getcapacitor.JSObject out = new com.getcapacitor.JSObject(); out.put("granted", true); call.resolve(out); }
    }

    @PluginMethod
    public void downloadUpdate(PluginCall call) {
        String url = call.getString("url", "");
        if (url.isEmpty() || !url.startsWith("https://github.com/")) { call.reject("Enlace de actualización no válido."); return; }
        if (Build.VERSION.SDK_INT >= 26 && !getContext().getPackageManager().canRequestPackageInstalls()) {
            call.reject("ACTIVA EL PERMISO PARA INSTALAR APLICACIONES DESDE FORGE.", "INSTALL_PERMISSION_REQUIRED"); return;
        }
        try {
            android.app.DownloadManager.Request request = new android.app.DownloadManager.Request(Uri.parse(url));
            request.setTitle("FORGE · Actualización");
            request.setDescription("Descargando nueva versión de FORGE…");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalFilesDir(getContext(), android.os.Environment.DIRECTORY_DOWNLOADS, "forge-update.apk");
            long id = ((android.app.DownloadManager)getContext().getSystemService(android.content.Context.DOWNLOAD_SERVICE)).enqueue(request);
            getContext().getSharedPreferences("forge_updater", 0).edit()
                    .putLong("download_id", id).putBoolean("install_started", false).remove("pending_uri").apply();
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject(); out.put("started", true); out.put("downloadId", id); call.resolve(out);
        } catch(Exception e) { call.reject("No se pudo iniciar la descarga: " + e.getMessage()); }
    }

    @PluginMethod
    public void getUpdateDownloadStatus(PluginCall call) {
        try {
            android.content.SharedPreferences prefs = getContext().getSharedPreferences("forge_updater", 0);
            long id = prefs.getLong("download_id", -1);
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
            if (id < 0) {
                out.put("status", "unknown");
                call.resolve(out);
                return;
            }
            android.app.DownloadManager dm = (android.app.DownloadManager) getContext().getSystemService(android.content.Context.DOWNLOAD_SERVICE);
            android.database.Cursor cursor = dm.query(new android.app.DownloadManager.Query().setFilterById(id));
            if (cursor == null) throw new Exception("No se pudo consultar la descarga.");
            try {
                if (!cursor.moveToFirst()) {
                    out.put("status", "unknown");
                } else {
                    int status = cursor.getInt(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS));
                    long total = cursor.getLong(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    long downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    out.put("totalBytes", total);
                    out.put("downloadedBytes", downloaded);
                    out.put("progress", total > 0 ? Math.min(100, (int) ((downloaded * 100L) / total)) : 0);
                    if (status == android.app.DownloadManager.STATUS_SUCCESSFUL) {
                        out.put("status", "successful");
                        Uri uri = dm.getUriForDownloadedFile(id);
                        if (uri == null) throw new Exception("Android no encontró el APK descargado.");
                        prefs.edit().putString("pending_uri", uri.toString()).apply();
                    } else if (status == android.app.DownloadManager.STATUS_FAILED) {
                        int reason = cursor.getInt(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_REASON));
                        out.put("status", "failed");
                        out.put("reason", reason);
                    } else if (status == android.app.DownloadManager.STATUS_PAUSED) {
                        out.put("status", "paused");
                    } else if (status == android.app.DownloadManager.STATUS_RUNNING) {
                        out.put("status", "running");
                    } else {
                        out.put("status", "pending");
                    }
                }
            } finally { cursor.close(); }
            call.resolve(out);
        } catch (Exception e) {
            call.reject("No se pudo comprobar la descarga: " + e.getMessage());
        }
    }

    @PluginMethod
    public void installDownloadedUpdate(PluginCall call) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !getContext().getPackageManager().canRequestPackageInstalls()) {
                call.reject("ACTIVA EL PERMISO PARA INSTALAR APLICACIONES DESDE FORGE.", "INSTALL_PERMISSION_REQUIRED");
                return;
            }
            boolean started = ForgeUpdateReceiver.tryInstallPending(getActivity());
            if (!started) {
                call.reject("El APK aún no está listo para instalarse.");
                return;
            }
            com.getcapacitor.JSObject out = new com.getcapacitor.JSObject();
            out.put("started", true);
            call.resolve(out);
        } catch (Exception e) {
            call.reject("No se pudo abrir el instalador de Android: " + e.getMessage());
        }
    }

    @PluginMethod
    public void saveBadge(PluginCall call) {
        String dataUrl = call.getString("dataUrl");
        String filename = call.getString("filename", "forge-insignia.png");
        if (dataUrl == null || !dataUrl.startsWith("data:image/png;base64,")) {
            call.reject("La imagen de la insignia no es válida."); return;
        }
        try {
            byte[] bytes = Base64.decode(dataUrl.substring(dataUrl.indexOf(',') + 1), Base64.DEFAULT);
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FORGE");
            Uri uri = getContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new Exception("Android no pudo crear el archivo.");
            try (OutputStream stream = getContext().getContentResolver().openOutputStream(uri)) {
                if (stream == null) throw new Exception("No se pudo abrir el archivo.");
                stream.write(bytes); stream.flush();
            }
            com.getcapacitor.JSObject result = new com.getcapacitor.JSObject();
            result.put("saved", true); result.put("uri", uri.toString()); result.put("filename", filename);
            call.resolve(result);
        } catch (Exception e) { call.reject("No se pudo guardar la insignia: " + e.getMessage()); }
    }
}

