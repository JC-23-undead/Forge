# FORGE 6.9.4 — corrección de carga del widget

- Se cambió el `initialLayout` del widget por una vista mínima que Android puede inflar antes de la primera actualización del proveedor.
- Se sustituyeron separadores `View` genéricos en las vistas RemoteViews por `TextView` simples.
- Se añadió una vista de respaldo y manejo de errores para que un fallo en la vista completa no deje el widget inutilizable.
- Se conserva el widget completo/compacto, acciones de agua y suplementos, y sincronización de datos.
- El contador de pasos del widget usa `forge_steps` y, como respaldo, el valor sincronizado en `forge_widget`.
- Se incrementó la versión a 6.9.4 (versionCode 16).

## Importante
La compilación y la prueba en un dispositivo Xiaomi deben ejecutarse localmente. La vista de respaldo evita que un fallo de construcción de la vista completa deje el widget sin una interfaz cargable; no se afirma que la prueba física ya se haya realizado.
