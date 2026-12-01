# FORGE 6.9.13 — Corrección del generador de entrenamiento

## Qué corrige
- Elimina una función duplicada que reemplazaba la rutina personalizada por una plantilla fija de cinco días y cinco series.
- La aplicación vuelve a usar `generatedPlan` devuelto por FORGE AI.
- El respaldo local respeta días y frecuencia, rota ejercicios, programa abdomen/core y no recomienda polea sin agarre confirmado.
- El test incluye rendimiento actual (por ejemplo, flexiones y dominadas) y envía peso, estatura y edad del perfil corporal.
- El backend valida frecuencia de core y rechaza ejercicios duplicados durante la semana.
- Al abrir esta versión, las rutinas antiguas guardadas se invalidan una vez para evitar que siga apareciendo la plantilla anterior. Hay que editar el test y generar una rutina nueva.

## Actualizar el backend de Render
1. Sube este proyecto a la rama `main` de GitHub.
2. En Render abre el servicio del backend de FORGE.
3. Si no tiene Auto-Deploy, pulsa **Manual Deploy → Deploy latest commit**.
4. Espera a que el servicio indique **Live** antes de probar la generación de rutinas.
5. No cambies ni publiques claves API en el repositorio. Mantén `GEMINI_API_KEY` como variable secreta en Render.

## Compilar Android en Windows
Desde `FORGE_V2_Android_proyecto`:

```cmd
npm ci
npm run build
npx cap sync android
cd android
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
gradlew.bat assembleRelease
```

APK de salida:
`android\app\build\outputs\apk\release\app-release.apk`

Verifica que el paquete siga siendo `com.forgefitness.app`, `versionCode=25`, `versionName=6.9.13` y que la firma coincida con la instalación anterior antes de actualizar el teléfono.

## Importante
La compilación Vite/Gradle y la prueba en un teléfono deben realizarse en el equipo Windows del propietario. No publiques el APK hasta probar la instalación como actualización y comprobar que conserva los datos.
