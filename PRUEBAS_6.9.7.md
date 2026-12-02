# Pruebas de FORGE 6.9.7

1. Registrar agua en FORGE (por ejemplo, 750 ml).
2. Usar Reiniciar consumo de hoy y confirmar: la app y el widget deben mostrar 0 ml.
3. Añadir 250 ml desde el widget: al volver a FORGE debe mostrar 250 ml.
4. Añadir 500 ml desde FORGE: app y widget deben mostrar 750 ml.
5. Dejar FORGE abierta mientras cambia la fecha local: el panel debe actualizarse al nuevo día sin tener que cerrar la aplicación. El agua del nuevo día debe comenzar en 0; los alimentos y demás registros históricos no deben borrarse.
6. Comprobar calorías y macros: solo deben sumar alimentos cuya fecha coincide con el día local actual.
7. Comprobar pasos: el panel debe mostrar el conteo solo si la fecha del registro coincide con hoy.
8. Comprobar suplementos: la toma de hoy debe reiniciarse por fecha sin borrar las fechas anteriores.
9. Buscar una actualización, descargar el APK y verificar que Android abre el instalador automáticamente cuando el sistema permite iniciar esa pantalla; si Android bloquea el inicio desde segundo plano, volver a FORGE debe reintentar la apertura.
10. Instalar sobre la versión existente sin desinstalar y verificar que se conservan los datos locales.

La revisión del código no sustituye las pruebas en el teléfono. La firma, la compilación final y el flujo real OTA deben comprobarse en el PC y Xiaomi del usuario.
