# FORGE 6.9.25 · compilación

1. Usa el JKS original y conserva `android/keystore.properties` únicamente en tu PC.
2. Verifica que `android/local.properties` apunte a tu Android SDK.
3. Desde `android`, ejecuta `gradlew.bat assembleRelease`.
4. Verifica la firma con `apksigner verify --print-certs`. Debe coincidir con el certificado usado en FORGE 6.9.23/6.9.24.
5. Publica el APK generado como activo de la versión `v6.9.25` en GitHub Releases.

No subas el JKS, `keystore.properties` ni `local.properties` a GitHub.
