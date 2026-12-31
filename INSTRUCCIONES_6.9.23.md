# FORGE 6.9.23 — instrucciones de actualización

Esta carpeta contiene el código fuente de FORGE 6.9.23.
Se conserva el identificador `com.forgefitness.app`; la versión Android es `versionCode 35`.

## 1. Mantener la clave original

No copies el archivo `.jks` al proyecto ni lo compartas. Déjalo en:

`C:\Users\Usuario\forge-release-key-6919.jks`

Dentro de la carpeta `android`, crea un archivo llamado `keystore.properties` con este contenido y sustituye los dos marcadores de contraseña por las contraseñas reales que ya tienes:

```properties
storeFile=C:/Users/Usuario/forge-release-key-6919.jks
storePassword=TU_CONTRASENA_REAL
keyAlias=forge6919
keyPassword=TU_CONTRASENA_REAL
```

Si la contraseña de la clave privada es distinta de la contraseña del almacén, coloca cada una en su campo correspondiente. No subas `keystore.properties` a GitHub.

## 2. Instalar dependencias y preparar Android

Abre CMD en la carpeta raíz `Forge-master` y ejecuta:

```bat
npm ci
npm run build
npx cap sync android
```

## 3. Generar APK firmado

```bat
cd android
gradlew.bat assembleRelease
```

El APK se genera en:

`android\app\build\outputs\apk\release\app-release.apk`

## 4. Verificar la firma antes de instalar

Usa Android Build Tools 34.0.0:

```bat
"%LOCALAPPDATA%\Android\Sdk\build-tools\34.0.0\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
```

Compara la huella SHA-256 con la firma original conocida de FORGE:

`def2990c97394b625f41cc52eeb52f537af3e5b7f623f9b378e937cee87ceb90`

Solo instala el APK si la verificación confirma la misma firma. Para actualizar la aplicación instalada, utiliza `adb install -r` o el instalador de Android; no desinstales FORGE.

## Cambios de esta versión

- Interfaz móvil más compacta en Inicio, Entrenamiento y Nutrición.
- Selección automática de la sesión según el día de la semana al abrir Entrenamiento.
- Menos variantes repetidas de remo y progresiones de flexiones para el pecho.
- Bloque de abdomen/core rotativo y de baja carga en cada sesión, incluido trabajo suave el día de recuperación.
- Widget con fila de suplementos más discreta.
- La lectura nativa de pasos ya no expone como pasos de hoy el valor guardado con fecha anterior.

## Importante sobre las pruebas

El código JavaScript y los XML se validaron estáticamente. En este entorno no se pudo completar `npm ci` porque la descarga de dependencias no terminó; por tanto, este ZIP todavía no incluye un APK compilado ni una prueba física del sensor en el teléfono. Realiza la compilación y la prueba del contador en tu Android antes de publicar la versión.
