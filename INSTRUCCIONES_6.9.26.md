# FORGE 6.9.26 — instrucciones de compilación

1. Abre la carpeta del proyecto en Windows.
2. En una terminal, entra en la raíz (donde está `package.json`).
3. Instala dependencias y genera los recursos web:
   ```
   npm ci
   npm run build
   npx cap sync android
   ```
4. Abre `android` y compila desde una terminal:
   ```
   cd android
   gradlew.bat assembleRelease
   ```
5. APK esperado:
   `android\app\build\outputs\apk\release\app-release.apk`

## Firma
- Conserva el `keystore.properties` y el JKS original de FORGE en tu equipo.
- No compartas ni subas el JKS, contraseñas o `keystore.properties`.
- El proyecto no contiene una llave privada. La compilación release se detendrá si no encuentra la firma original configurada.
- Mantén el mismo certificado SHA-256 usado en las versiones anteriores para poder actualizar la app sin desinstalarla.

## Prueba recomendada en el teléfono
- Comprueba que la app abre y conserva los datos previos.
- En Perfil, activa las alertas de FORGE y pulsa «Probar notificación». Sal de la app para comprobarla.
- Revisa que el sistema Android permita notificaciones para FORGE y que no esté restringida por ahorro de batería.
- Verifica los avisos de pasos, agua y suplementos; no marques una toma si no la realizaste.
- Prueba una rutina de pesas y calistenia, incluyendo la apertura de la técnica.
- Revisa desayuno, almuerzo, cena y snacks.
- Comprueba el widget y el botón de toma del suplemento.

## Importante
Esta entrega contiene cambios de código y requiere compilar e instalar el APK para validar el comportamiento en el teléfono. Las notificaciones dependen también de los permisos y restricciones de batería del fabricante.
