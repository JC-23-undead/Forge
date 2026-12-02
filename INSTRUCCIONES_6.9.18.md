# FORGE 6.9.18 — compilación y pruebas

1. Ejecutar `npm ci`.
2. Ejecutar `npm run build`.
3. Ejecutar `npx cap sync android`.
4. Entrar en `android` y ejecutar `gradlew.bat assembleRelease`.
5. Probar en Android: permiso de micrófono, dictado, análisis de texto, cinco series, widget en tamaño compacto y ampliado, sincronización de días semanales e icono del launcher.

El análisis por texto requiere que el backend desplegado incluya `POST /api/analyze-food-text`. Desplegar también la carpeta `ai-backend` en Render antes de probar esta función.
