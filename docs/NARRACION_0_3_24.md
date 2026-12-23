# Narraciones reanudables · 0.3.24

En **Ajustes → Narración larga**, activá el modo para textos de varios fragmentos. La app guarda el progreso en el almacenamiento interno del teléfono. Las preescuchas y los textos que entran en un solo fragmento conservan el comportamiento habitual.

## Retomar una lectura

Si se interrumpe la generación, volvé a **Estudio** y elegí **Reanudar** en la tarjeta correspondiente. La tarjeta muestra el comienzo del texto, la voz, el modelo y la cantidad de fragmentos terminados. Se recuperan el texto de lectura, la división en fragmentos, el idioma, la semilla y los ajustes de generación del trabajo. Se comprueban la referencia, su transcripción y la integridad de cada WAV antes de reconstruir el audio. Si cambió la referencia o la transcripción, hay que restaurarla. El fragmento que se estaba calculando puede necesitar una nueva generación.

Al salir de forma controlada se puede conservar un audio parcial en el historial. La reanudación crea una entrada completa independiente. **Descartar** elimina los archivos temporales de la narración seleccionada. Las grabaciones que ya figuran en el historial se mantienen. Durante la generación hay que disponer de espacio para los fragmentos y para el WAV completo.

## Revisar en el teléfono

La revisión es opcional y requiere español seleccionado. La app usa el texto de lectura para comparar palabras, ignorando puntuación, diferencias de mayúsculas y tildes. Reconoce números enteros habituales en español. Para fechas, importes, siglas y direcciones conviene escribir cómo se deben pronunciar.

- **Sin revisión** evita la transcripción adicional.
- **Señalar diferencias** conserva la toma original. Los avisos indican el fragmento y su posición aproximada en el audio.
- **Corregir omisiones y repeticiones** permite hasta dos intentos adicionales con otras semillas si faltan dos palabras o más, aparecen dos o más palabras extra o se detecta una repetición contigua añadida. Se conserva la toma con menos diferencias. Si el reconocimiento no es concluyente, revisá los avisos en el resultado y el historial.

Whisper Base Q5 ocupa unos 60 MB y Whisper Large v3 Turbo Q5 unos 574 MB. La primera descarga requiere conexión si el archivo todavía no está instalado. El audio permanece en el teléfono. Los fragmentos mayores de 30 segundos se marcan para revisión manual. El reconocimiento puede equivocarse y no evalúa la entonación, el timbre ni el acento.

## Motor

La caché de Qwen con transcripción compara las entradas y reutiliza como máximo las primeras 75 filas idénticas. La última fila siempre se recalcula. Se mantiene el decodificador opcional ONNX v1 de la versión anterior. Solo se usa CPU.
