# FORGE 6.9.7 — Android, widget y actualizaciones OTA

Aplicación fitness/nutrición en español, frontend Vite, Capacitor 7, Android nativo y backend Express para funciones de IA.

## Identidad de la aplicación
- Nombre: `FORGE`
- `applicationId`: `com.forgefitness.app`
- Versión: `6.9.7`
- `versionCode`: `19`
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
- Cada suplemento muestra un anillo semanal; al marcar una toma, se ilumina el día correspondiente.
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

El `versionCode` de esta entrega es 19, superior al código 18 de FORGE 6.9.6. Mantén la misma clave de firma para actualizar instalaciones existentes.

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

## Cambios de FORGE 6.9.7
- El reinicio manual de hidratación sincroniza el cero con el widget Android para impedir que reaparezca el valor anterior.
- La aplicación detecta el cambio de fecha local mientras permanece abierta y refresca los indicadores diarios.
- El receptor OTA usa la acción de instalación de paquetes de Android y otorga acceso de lectura al APK al instalador.
- Se conserva la sincronización de agua añadida desde el widget.

## Cambios de FORGE 6.9.6
- El contador de pasos se activa y pausa manualmente; ya no inicia automáticamente.
- Las rutinas consideran objetivo, prioridades musculares, días, duración, nivel y equipo de cada perfil.
- La pantalla de ejercicios reduce texto; técnica y registro de carga quedan plegados. El descanso tiene cuenta regresiva visible y se activa al completar una serie.
- Se corrigió el formato de envío de fotos de comida a `/api/analyze-food`: Base64 y MIME type se envían como campos separados.
- El registro de suplementos es más corto y muestra el seguimiento semanal.
- El widget incluye el anillo de siete días para cada suplemento visible.

## Validación de esta revisión
- Sintaxis de los scripts JavaScript inline comprobada con Node.js.
- XML de recursos Android parseados correctamente y sin IDs HTML duplicados.
- Versiones verificadas: `6.9.6` / `versionCode 18`.
- La compilación Android y las pruebas funcionales deben ejecutarse en Windows con el Android SDK, la clave de firma local y el backend de IA disponible.
