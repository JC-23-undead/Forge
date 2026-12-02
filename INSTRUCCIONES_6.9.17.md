# FORGE 6.9.17 – compilación Android

## Cambios
- Widget semanal de entrenamiento con sesiones registradas, objetivo de 3 sesiones, barra de avance y días completados/en curso.
- Rediseño compacto de los controles de series (1 a 5).
- Dictado nativo Android para el registro de comidas: solicita el permiso de micrófono al pulsar el botón y reconoce español de Ecuador.
- El texto dictado sigue siendo editable antes de guardarlo.

## Compilar en Windows (CMD)
Desde `FORGE_V2_Android_proyecto`:

```cmd
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "PATH=%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%PATH%"
npm ci
npm run build
npx cap sync android
cd android
gradlew.bat assembleRelease
```

APK: `android\app\build\outputs\apk\release\app-release.apk`

No se cambia el identificador `com.forgefitness.app`; se conserva el almacenamiento local de la aplicación.
