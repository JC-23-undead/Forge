# FORGE 6.8 — Widget System Window

- Rediseño nativo del widget Android con panel oscuro tipo System Window, bordes azul/cian y jerarquía visual mejorada.
- Indicador circular de calorías dibujado como bitmap y vaso de agua con nivel visual dinámico.
- Resumen de pasos con contador destacado.
- Lista dinámica de hasta tres suplementos activos, con acción para marcarlos como tomados desde el widget.
- La toma se guarda por fecha en preferencias nativas y se sincroniza con `takenDates` del registro local al abrir/actualizar FORGE.
- Acciones rápidas de +250 ml y +500 ml; el agua añadida desde el widget se devuelve al estado local al sincronizar.
- Corregida la descripción del proveedor del widget mediante un recurso string.

La compilación Android no pudo ejecutarse en este entorno porque Gradle Wrapper necesita descargar Gradle 8.11.1 y no hay acceso de red. Se validaron los XML, la sintaxis de los scripts JavaScript y la integridad del ZIP.
