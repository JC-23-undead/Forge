# FORGE 6.9.7

## Correcciones
- El reinicio manual de hidratación ahora sincroniza el valor cero con el almacenamiento nativo del widget Android.
- Se evita que la sincronización del widget restaure el consumo anterior después de reiniciar el agua del día.
- La aplicación detecta el cambio de fecha local mientras está abierta y vuelve a renderizar los indicadores diarios; el widget se sincroniza con el nuevo día.
- Se conserva el comportamiento de suma de agua desde el widget: sus incrementos se siguen fusionando con el registro de FORGE cuando no existe un reinicio explícito.
- Se actualiza la versión a 6.9.7 (`versionCode` 19).

## OTA
- El receptor de descarga usa la acción de instalación de paquetes de Android y concede explícitamente acceso de lectura al APK.
- El receptor intenta abrir el instalador al completarse la descarga y conserva el URI pendiente para reintentar al volver a primer plano.
- Android puede bloquear la apertura de pantallas desde segundo plano; en ese caso se debe volver a FORGE para que el reintento abra el instalador. Android siempre requiere confirmar la instalación.

## Validación pendiente en dispositivo
- Reiniciar agua desde FORGE y comprobar que app y widget muestran 0 ml.
- Añadir 250/500 ml desde el widget y comprobar que FORGE recupera el nuevo total.
- Cerrar FORGE, cruzar medianoche y comprobar que el nuevo día comienza en 0 ml sin borrar el historial de comidas, medidas ni entrenamientos.
- Descargar una actualización de prueba y comprobar el comportamiento del instalador en el Xiaomi.
