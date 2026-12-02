# Actualizar a FORGE 6.9.15

1. Descomprime el proyecto.
2. Abre CMD en la carpeta `FORGE_V2_Android_proyecto`.
3. Ejecuta los comandos habituales de compilación:

```bat
npm ci
npm run build
npx cap sync android
cd android
gradlew.bat assembleRelease
```

APK: `android\\app\\build\\outputs\\apk\\release\\app-release.apk`

La versión conserva `com.forgefitness.app` y los datos locales. Instala encima de la versión anterior; no desinstales FORGE.
