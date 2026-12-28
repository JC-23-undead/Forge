# FORGE 6.9.24 · compilación

1. Conserva en tu PC `android/keystore.properties` y tu archivo JKS original.
2. Configura `android/local.properties` con la ruta de tu Android SDK.
3. Usa Java 21.
4. Desde `android`, ejecuta `gradlew.bat assembleRelease`.
5. Verifica el APK con `apksigner verify --print-certs`. La huella debe coincidir con la de tu certificado original.

No subas el JKS, `keystore.properties` ni `local.properties` a GitHub.
