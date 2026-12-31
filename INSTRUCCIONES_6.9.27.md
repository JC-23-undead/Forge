# FORGE 6.9.27 — instrucciones de compilación

## Requisitos
- Node.js LTS y npm.
- Android Studio / Android SDK y JDK compatible con el proyecto.
- El archivo JKS original de FORGE y su configuración privada local.

## Preparar el proyecto en Windows
1. Extrae `FORGE_6.9.27_FUENTE.zip` en una carpeta nueva.
2. Abre CMD dentro de `Forge-master` y ejecuta:

```bat
npm install
npm run build
npx cap sync android
```

3. Antes de compilar release, restaura tu archivo privado `android\keystore.properties` desde tu copia local segura anterior. Debe apuntar al JKS original de FORGE. No lo compartas por chat ni lo subas a GitHub.
4. Entra a Android y compila:

```bat
cd android
gradlew.bat assembleRelease
```

El APK, si la compilación termina correctamente, queda en:
`android\app\build\outputs\apk\release\app-release.apk`

## Seguridad de firma
Este ZIP no contiene `keystore.properties`, contraseñas, JKS ni `local.properties`. El proyecto conserva la validación para impedir que una versión release se firme silenciosamente con la clave debug. No generes una clave nueva: usa únicamente la firma original que ya tienes.

## Versión
- `versionName`: 6.9.27
- `versionCode`: 39
- `applicationId`: `com.forgefitness.app`
