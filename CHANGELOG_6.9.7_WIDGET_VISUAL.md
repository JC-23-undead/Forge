# FORGE 6.9.7 — Ajustes del widget

## Cambios incluidos
- El acceso para registrar la creatina ahora aparece justo debajo del anillo semanal de creatina.
- Los accesos de agua de 250 ml y 500 ml se movieron debajo del vaso y del indicador de hidratación.
- Se retiró la fila QUICK ACTION de la parte inferior para evitar botones aislados en una esquina.
- Se actualizaron los fondos, bordes y proporciones de los botones de agua y creatina.
- Se redibujó el vaso con contorno más limpio, reflejo, nivel de agua y superficie ondulada.
- Los diseños grande y compacto incluyen los mismos accesos y mantienen sus IDs de acción.

## Comportamiento conservado
- El botón de agua sigue enviando la acción WIDGET_WATER con 250 o 500 ml.
- El botón de creatina sigue usando WIDGET_SUPPLEMENT y el ID único del suplemento.
- Las tomas se guardan por fecha y el conjunto de IDs evita duplicar una toma diaria.
- El widget muestra el estado TOMADA después de registrar la toma.

## Alcance de validación
- XML de recursos: parseo correcto.
- IDs de acciones: presentes una sola vez en los layouts grande y compacto.
- Referencias a los layouts nuevos: verificadas en el código del proveedor.
- Compilación Vite/Gradle y prueba en dispositivo: pendientes; el entorno de revisión no dispone de Android SDK y la instalación npm no terminó correctamente.
