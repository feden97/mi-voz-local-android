# Mi Voz Local 0.3.25 · Control de temperatura en narraciones

Activá **Ajustes → Narración larga** para textos de varios fragmentos. El ajuste de hilos de CPU sigue siendo el máximo que elegiste. Las preescuchas y los textos de un solo fragmento conservan su comportamiento habitual.

## Durante la lectura

- Desde 37 °C de batería o con un aviso térmico leve de Android, la app usa hasta tres hilos de síntesis. Recupera la carga habitual cuando la batería vuelve a 36 °C o menos y se normaliza el aviso que haya activado la reducción.
- Desde 38 °C de batería o con un aviso térmico moderado o superior, la app espera antes de iniciar la siguiente tarea. Podés ver la pausa en Estudio y en la notificación de segundo plano.
- Para reanudar automáticamente se requieren al menos 15 segundos seguidos sin aviso moderado, con la batería a 37 °C o menos si hay lectura. Si desaparece la señal que provocó la pausa, la app espera una lectura válida.
- Si en cinco minutos no se confirma el enfriamiento, la app termina la sesión y conserva el trabajo pendiente. Cuando el teléfono se enfríe, elegí **Estudio → Reanudar**.

La app consulta las señales entre tareas, incluidas las revisiones y sus reintentos. Una operación nativa que ya empezó puede seguir ejecutándose hasta la siguiente comprobación. La temperatura indicada corresponde a la batería. Los umbrales son ajustes de la aplicación para dosificar el trabajo.

## Calidad y recuperación

Qwen 1.7B Q8 con códec F32 conserva el decodificador original. CosyVoice vuelve a cargar el modelo cuando cambia el número de hilos. La versión de entrega sigue usando CPU. Los ensayos internos de NPU se realizan por separado. La GPU está deshabilitada.

Si se interrumpe la revisión con Whisper después de obtener audio válido, la app conserva la toma y avisa si queda pendiente revisarla a mano. Si se interrumpe un reintento opcional, se conserva la mejor toma evaluada hasta ese momento. El registro privado indica las pausas, los hilos de síntesis por intento y los fragmentos recuperados.

Consultá también [cómo retomar una lectura y revisar el texto](NARRACION_0_3_24.md).
