package com.forgefitness.app;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

public class ForgeUpdateReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context context, Intent intent) {
  if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) return;
  long id=intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1);
  long expected=context.getSharedPreferences("forge_updater",0).getLong("download_id",-2);
  if(id<0 || id!=expected) return;
  DownloadManager dm=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);
  Uri uri=dm.getUriForDownloadedFile(id); if(uri==null) return;
  context.getSharedPreferences("forge_updater",0).edit().putString("pending_uri",uri.toString()).apply();
  if(Build.VERSION.SDK_INT>=26 && !context.getPackageManager().canRequestPackageInstalls()) {
   Intent settings=new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+context.getPackageName())); settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(settings); return;
  }
  tryInstallPending(context);
 }
 public static void tryInstallPending(Context context) {
  String raw=context.getSharedPreferences("forge_updater",0).getString("pending_uri","");
  if(raw.isEmpty()) return;
  if(Build.VERSION.SDK_INT>=26 && !context.getPackageManager().canRequestPackageInstalls()) return;
  Intent install = new Intent(Intent.ACTION_VIEW);
  install.setDataAndType(Uri.parse(raw), "application/vnd.android.package-archive");
  install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
  try {
   context.startActivity(install);
   context.getSharedPreferences("forge_updater", 0).edit().remove("pending_uri").apply();
  } catch (Exception error) {
   android.util.Log.e("FORGE_UPDATER", "No se pudo abrir el instalador de Android", error);
  }
 }
}
