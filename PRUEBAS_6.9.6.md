# Pruebas recomendadas · FORGE 6.9.6

## Cambios
- Pasos: el servicio ya no se inicia automáticamente. En Mi perfil se activa y pausa manualmente.
- Rutinas: se generan según objetivo, días, tiempo, nivel, equipo y prioridades elegidas para cada perfil.
- Ejercicios: interfaz reducida; técnica y registro de carga quedan plegados. Marcar una serie inicia el descanso visible; la última serie no inicia un descanso innecesario.
- Suplementos: formulario simplificado, registro de toma diaria y seguimiento de siete días.
- Widget: cada suplemento tiene un envase estilizado dentro de un anillo semanal; al marcar TOMAR, el día se ilumina.
- Foto de comida: se corrigió el contrato del envío; el backend recibe Base64 como cadena y `mimeType` como campo separado.

## Pruebas en el teléfono
1. Instalar 6.9.6 sobre 6.9.5 sin desinstalar.
2. Confirmar que el contador de pasos inicia PAUSADO; activarlo y luego pausarlo. Verificar que la notificación persistente desaparezca al pausarlo.
3. Crear dos perfiles con objetivos diferentes (por ejemplo, Espalda en V y Tonificar), días/tiempo distintos; comparar los ejercicios generados.
4. Marcar una serie y confirmar que aparece la cuenta regresiva; marcar la última serie y confirmar que no queda un descanso innecesario.
5. Añadir creatina, marcar TOMÉ HOY en la app y luego desde el widget; comprobar que el segmento del día cambia de color y se conserva al cerrar/abrir FORGE.
6. Tomar una foto de comida y analizarla; verificar que aparecen estimación y macros y que permite registrar el alimento.
7. Revisar que rutinas, alimentos, peso, medidas y suplementos anteriores siguen guardados.

## Alcance de verificación
Se validaron sintaxis JavaScript, estructura XML, IDs HTML sin duplicados, versiones de paquete y configuración del widget. La compilación Android y las pruebas funcionales finales deben ejecutarse en el PC/telefono del proyecto porque requieren el Android SDK, la clave de firma local y el backend de IA activo.
