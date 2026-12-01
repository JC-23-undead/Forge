# FORGE 6.9.8

## Widgets
- Conserva el rediseño de agua y creatina de 6.9.8.
- El acceso de creatina muestra el texto corto «Tomar» y queda debajo del indicador semanal.
- El widget cambia entre disposición compacta y amplia según el tamaño informado por Android.
- Se conserva un tamaño mínimo para evitar que los controles se recorten; Android no permite garantizar que todos los elementos quepan en cualquier dimensión arbitrariamente pequeña.

## Actualizador OTA
- La descarga muestra el progreso dentro de FORGE.
- Al finalizar, FORGE consulta el estado del APK y abre automáticamente el instalador de Android cuando la aplicación está en primer plano.
- Si Android limita el inicio desde segundo plano, el APK pendiente se abre al volver a FORGE.
- La instalación sigue requiriendo la confirmación del usuario en Android.
- Se evita lanzar dos veces el instalador para la misma descarga.

## Identidad visual
- Nuevo icono de aplicación con emblema F metálico y acentos violeta/cian.

## Compatibilidad
- applicationId: com.forgefitness.app
- versionName: 6.9.8
- versionCode: 20
