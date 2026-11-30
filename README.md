# FORGE 6.9.1 — Android, widget y actualizaciones OTA

Aplicación fitness/nutrición en español, frontend Vite, Capacitor 7, Android nativo y backend Express para funciones de IA.

## Identidad de la aplicación
- Nombre: `FORGE`
- `applicationId`: `com.forgefitness.app`
- Versión: `6.9.1`
- `versionCode`: `13`
- Frontend: `index.html`
- Proyecto Android: `android/`
- Backend IA: `ai-backend/`

## Preparar el entorno en Windows
Requisitos: Node.js 20 o superior, JDK compatible con Android Gradle Plugin y Android SDK instalado. Abre CMD en la carpeta `FORGE_V2_Android_proyecto` y ejecuta:

```cmd
npm ci
npm run build
npx cap sync android
cd android
gradlew.bat assembleDebug
```

La APK debug se genera en:

```text
android\app\build\outputs\apk\debug\app-debug.apk
```

Si Gradle no encuentra el SDK, abre `android/` en Android Studio y deja que configure `local.properties`, o crea `android/local.properties` con la ruta real de tu Android SDK. Ese archivo es local y no debe compartirse.

## Widget de FORGE
- Widget Android adaptable en horizontal y vertical.
- Distribución compacta y completa, ambas con calorías, hidratación, pasos, suplementos y botones rápidos de agua.
- Los datos se sincronizan desde FORGE mediante el plugin nativo `ForgeActivityPlugin`.
- Las acciones de agua y suplementos se guardan localmente y se reflejan en la aplicación al volver a abrirla.
- El proveedor está declarado en `AndroidManifest.xml` y su metadata en `res/xml/forge_widget_info.xml`.

## Actualizaciones OTA
El actualizador consulta la última GitHub Release pública de `JC-23-undead/Forge`.

Para publicar una actualización:
1. Incrementa `versionCode` y actualiza `versionName` en `android/app/build.gradle`.
2. Compila el APK de la nueva versión.
3. Crea una Release pública en GitHub con una etiqueta coherente, por ejemplo `v6.9.2`.
4. Adjunta el APK a esa Release.
5. Comprueba que el APK use `com.forgefitness.app` y la misma clave de firma que la instalación anterior.

Android siempre solicita confirmación al usuario para instalar la actualización; FORGE no instala APK silenciosamente. El APK actual de desarrollo mantiene la configuración de firma debug para permitir pruebas con instalaciones debug previas. **No distribuyas una APK firmada con debug para producción.** Para publicar al público, crea un keystore release propio, configúralo en `android/keystore.properties` y conserva una copia segura fuera del proyecto. No subas el keystore ni sus contraseñas a GitHub.

El `versionCode` de esta entrega pasa de 12 a 13, requisito para que Android acepte la actualización sobre una instalación con código 12.

## Backend FORGE AI
1. En `ai-backend/`, copia `.env.example` a `.env`.
2. Configura `GEMINI_API_KEY`, `GEMINI_MODEL` y `PORT`.
3. Despliega el backend y verifica `/health`.
4. No publiques `.env` ni incluyas claves privadas en el frontend.

## Archivos importantes
- `index.html`: fuente del frontend.
- `dist/`: salida generada por Vite.
- `android/app/src/main/assets/public/`: copia web empaquetada en Android.
- `ForgeWidgetProvider.java`: renderizado y acciones del widget.
- `ForgeActivityPlugin.java`: puente nativo de pasos, widget, actualizaciones y guardado de insignias.
- `ForgeUpdateReceiver.java`: recepción de descargas y apertura del instalador Android.
- `ForgeStepService.java`: servicio de conteo de pasos.

## Validación de esta revisión
- Se corrigió `MainActivity.onResume()` para que sea `public`, como exige `BridgeActivity`.
- Se corrigió el manejo de la URI OTA pendiente para no descartarla si Android no consigue abrir el instalador.
- Se incrementó la versión Android a `6.9.1` / `versionCode 13`.
- Se comprobaron los XML de recursos, los identificadores de las vistas del widget y la sintaxis de los scripts JavaScript inline.
- No se pudo ejecutar una compilación Android en este entorno porque no hay Android SDK configurado. La compilación final debe verificarse en tu Windows con los comandos anteriores.
