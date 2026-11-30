# FORGE 6.6 — Cambios realizados

- Reemplazo de navegación inferior por cinco destinos persistentes SYSTEM / QUESTS / TRAINING / NUTRITION / STATUS.
- Ajuste visual a paleta oscura, azul eléctrico, cian y violeta con paneles y estados holográficos.
- Ventana interna de notificaciones con encabezado FORGE · SYSTEM y acciones ACEPTAR / CERRAR; notificaciones Android existentes preservadas.
- Registro diario de pasos con historial por fecha, meta configurable, entrada manual, sincronización con el sensor nativo disponible, gráfico semanal, promedio, récord y recompensa XP única por día.
- Sección Supplement Database con categorías y búsqueda local; MIS SUPLEMENTOS con alta, edición, pausa y eliminación. Sin catálogo ficticio de marcas, precios o formulaciones.
- Enlace de análisis de suplementos con el endpoint `/api/coach` existente de FORGE AI.
- Rutina fija de cinco días de hipertrofia con cinco series por ejercicio y variantes según equipo disponible; campos RIR, fallo muscular y descanso, más orientación de progresión.
- Exportación/importación de respaldo JSON de datos FORGE locales.
- Sincronización de `index.html` raíz y el recurso web empaquetado bajo Android.
- Versión del proyecto actualizada a 6.6.0 y documentación revisada.

## Verificaciones realizadas
- Sintaxis de scripts JavaScript inline: `node --check` (sin errores).
- Sin ejecución de Android Studio, Gradle, APK ni sincronización Android.
- No se validó ejecución funcional en un teléfono; la compilación y pruebas físicas quedan para la siguiente etapa.


# FORGE 6.7 — Nutrición, cámara y emblemas

- Panel de mantenimiento energético con fórmula Mifflin-St Jeor, peso actual editable y factor de actividad.
- Comparación del objetivo configurado frente al mantenimiento para explicar déficit, mantenimiento o superávit.
- Captura de fotografías de suplementos desde cámara/galería y análisis multimodal de etiqueta mediante nuevo endpoint `/api/analyze-supplement`.
- Emblemas con mayor profundidad visual y tratamiento holográfico sin cambiar el sistema de XP.
- Estilos y scripts locales ligeros; sin librerías visuales adicionales.

Nota: el panel energético muestra estimaciones y requiere completar/validar edad, altura, sexo y actividad del perfil. La IA solo transcribe información visible de la etiqueta; verificar siempre el envase.
