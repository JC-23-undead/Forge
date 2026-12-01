# FORGE 6.9.12 – Entrenamiento personalizado con IA

## Cambios
- Rediseño de Entrenamiento con menos saturación visual.
- Series marcables directamente; peso y repeticiones en detalles opcionales.
- Esfuerzo explicado como “cuántas repeticiones más podrías hacer”.
- Test con frecuencia 2 o 3, días, objetivo, nivel y tiempo.
- Fotos de hasta cuatro implementos y notas del equipo.
- Nuevo endpoint de IA `/api/generate-workout`, con análisis de fotos y creación de plan semanal.
- Validación del reparto de frecuencia muscular en el backend.
- Guías de técnica y progresión para ejercicios generados por IA.
- Rutina local de respaldo si el backend de IA no está actualizado o no responde.

## Compilar APK en Windows
1. Extrae el ZIP.
2. Abre CMD en `FORGE_V2_Android_proyecto`.
3. Ejecuta `npm ci`.
4. Ejecuta `npm run build`.
5. Ejecuta `npx cap sync android`.
6. Entra a Android: `cd android`.
7. Configura Java 21 y Android SDK como en la versión anterior.
8. Ejecuta `gradlew.bat assembleRelease`.
9. El APK queda en `android\app\build\outputs\apk\release\app-release.apk`.

## Activar FORGE AI para rutinas
El backend de Render debe actualizarse con el archivo `ai-backend/server.js` de este ZIP. Si Render despliega desde GitHub, sube ese archivo al repositorio y espera a que termine el deploy. Comprueba `/health` y después prueba generar una rutina desde la app. Si no se despliega el backend nuevo, la app mostrará un aviso y usará la rutina local de respaldo.

## Compatibilidad
- Application ID: `com.forgefitness.app` (sin cambios).
- versionCode: `24`.
- versionName: `6.9.12`.
- Se mantiene la configuración de firma existente del proyecto; comprueba el SHA-1 del APK antes de publicarlo.
- No desinstales la versión anterior para actualizar.
