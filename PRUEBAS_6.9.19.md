# Lista de pruebas FORGE 6.9.19

## Widget Android
- [ ] El widget aparece en el selector de widgets del launcher.
- [ ] Al colocarlo, se muestra la vista completa y no la vista de emergencia.
- [ ] El tamaño compacto muestra calorías, hidratación, pasos, entrenamientos y hasta dos tarjetas de suplementos.
- [ ] El tamaño amplio muestra las métricas y hasta tres tarjetas de suplementos.
- [ ] Los botones +250 ml y +500 ml actualizan el agua y sobreviven al abrir FORGE.
- [ ] Marcar un suplemento desde el widget actualiza su fecha de toma en FORGE.
- [ ] El progreso semanal de suplementos y entrenamientos coincide con los datos de la app.
- [ ] El widget abre FORGE al pulsar su encabezado.

## Regresión 6.9.18
- [ ] Análisis nutricional por texto con IA y desglose por alimento.
- [ ] Dictado de alimentos en español.
- [ ] Rutinas con cinco series por ejercicio.
- [ ] Registro de alimentos, agua, medidas, pasos y suplementos.
- [ ] Actualización OTA desde FORGE.

## Firma
- [ ] Verificar que `apksigner` muestra la huella SHA-256 original `cb5111ec86cfd4718087c41fe12166e61b47bedd34bbf98e8e650015a6ee254b`.
- [ ] La actualización se instala sobre la versión firmada original sin desinstalarla.
