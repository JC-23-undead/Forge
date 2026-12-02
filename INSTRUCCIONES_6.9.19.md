# FORGE 6.9.19 — corrección del widget sin perder funciones

## Qué cambia

Esta versión parte directamente del proyecto 6.9.18. El fallo del widget estaba en `HorizontalScrollView`, que Android no admite dentro de `RemoteViews`. Se sustituyó por `LinearLayout` horizontal compatible, manteniendo las tarjetas compactas de suplementos.

## Firma original — NO reemplazar

El ZIP del proyecto no contiene la clave privada. La clave original que se debe conservar está en el PC:

`C:\Users\Usuario\forge-release-key.jks`

Alias original: `forge`
Huella SHA-256 esperada: `cb5111ec86cfd4718087c41fe12166e61b47bedd34bbf98e8e650015a6ee254b`

No generar una clave nueva, no cambiar el alias y no instalar un APK firmado con `Android Debug`. La compilación release de este proyecto ya no usa automáticamente la firma debug cuando falta la firma original.

Si el proyecto local anterior ya tiene `android\keystore.properties`, consérvalo y cópialo a la carpeta `android` de este proyecto sin modificar sus contraseñas. Si no existe, usa `android\keystore.properties.example` como plantilla y completa las contraseñas originales; no compartas ese archivo.

## Compilar en Windows

Desde la carpeta del proyecto:

```cmd
npm ci
npm run android:sync
cd android
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
gradlew.bat assembleRelease
```

El APK se genera en:

`android\app\build\outputs\apk\release\app-release.apk`

## Verificar antes de instalar

Con Android SDK Build Tools instalado:

```cmd
"%LOCALAPPDATA%\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --print-certs "app\build\outputs\apk\release\app-release.apk"
```

Comprueba que SHA-256 sea exactamente la huella original indicada arriba. Si no coincide, no instales el APK: no podrá actualizar la instalación firmada originalmente.

## Pruebas del widget

Añade el widget desde el selector de widgets del launcher. Comprueba el tamaño compacto y amplio, los datos de calorías/agua/pasos, los botones +250/+500 ml, las tarjetas de suplementos, el marcado de toma y el progreso semanal.
