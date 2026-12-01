# FORGE 6.9.12 · Entrenamiento personalizado

- Rediseño de la pantalla de entrenamiento para reducir saturación visual.
- Registro de series más directo; carga y repeticiones quedan en detalles opcionales.
- Explicación de esfuerzo/RIR en lenguaje sencillo.
- Test ampliado con frecuencia muscular 2 o 3 veces por semana.
- Subida de hasta cuatro fotos de implementos y notas del equipo disponible.
- Nuevo endpoint `/api/generate-workout` para analizar el equipo con Gemini y generar una rutina de hipertrofia personalizada.
- Rutinas locales de respaldo con distribuciones según días y frecuencia cuando la IA no está disponible.
- Mayor variedad de ejercicios, incluyendo flexiones y variantes; extensiones de tríceps en polea solo cuando existe un agarre adecuado confirmado.
- Se conservan los perfiles, historial, registro de series, descansos, XP y almacenamiento local.

## Requisito de despliegue

Para activar la generación con IA, actualizar el servicio de Render con el nuevo `ai-backend/server.js`. Si el backend todavía no se ha desplegado, la aplicación utilizará una rutina local de respaldo y mostrará el estado correspondiente.
