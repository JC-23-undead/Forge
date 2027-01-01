# FORGE 6.9.28 — compilación

1. Restaura localmente `android/keystore.properties` y el JKS original. No subas esos archivos.
2. En la raíz: `npm install` y `npm run build`.
3. Ejecuta `npx cap sync android`.
4. En `android`: `gradlew.bat assembleRelease`.
5. APK: `android/app/build/outputs/apk/release/app-release.apk`.

Versión: 6.9.28 · versionCode 40 · package `com.forgefitness.app`.
