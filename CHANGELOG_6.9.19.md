# FORGE 6.9.19

- Corrige el widget Android: se elimina `HorizontalScrollView`, que no es compatible con `RemoteViews` y provocaba que el widget completo cayera en la vista de emergencia.
- Conserva las tarjetas horizontales de suplementos usando únicamente contenedores compatibles con widgets Android.
- Muestra hasta dos tarjetas en el tamaño compacto y hasta tres en el tamaño amplio.
- Mantiene calorías, hidratación, botones +250/+500 ml, pasos, progreso semanal de entrenamientos y acciones para marcar suplementos.
- La compilación release ahora exige el keystore configurado y nunca recurre silenciosamente a la firma debug.
- Se conservan las funciones y recursos de la base FORGE 6.9.18.
