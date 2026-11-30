# FORGE 6.9.1 — correcciones de estabilidad

## Android y widget
- Se corrige la visibilidad de `MainActivity.onResume()` para que respete la API pública de `BridgeActivity` y compile correctamente.
- El proveedor del widget conserva los diseños completo y compacto y sus acciones nativas.
- El receptor OTA conserva la URI pendiente si Android no logra abrir el instalador, para permitir reintentar al volver a la app.

## Actualización OTA
- Se incrementa `versionCode` de 12 a 13 y `versionName` a `6.9.1`. Android exige un `versionCode` superior al instalado para aceptar una actualización.
- La APK de actualización debe compilarse con la misma clave de firma que la instalación existente. Para pruebas de instalaciones debug, conserva el mismo `debug.keystore`.
- Para distribución pública, configura una clave de firma release propia y privada en `android/keystore.properties`; no publiques esa clave ni sus contraseñas.

## Compilación limpia
Desde la carpeta del proyecto:

```cmd
npm ci
npm run build
npx cap sync android
cd android
gradlew.bat assembleDebug
```

La APK debug queda en `android\app\build\outputs\apk\debug\app-debug.apk`.

Antes de publicar una Release en GitHub, verifica que el APK tenga `versionCode` mayor que la versión instalada, el mismo `applicationId` (`com.forgefitness.app`) y la misma firma.
