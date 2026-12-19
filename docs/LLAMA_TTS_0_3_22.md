# Qwen 1.7B con llama.cpp en Android

## Probar en la app

1. En Estudio, elegir **Qwen 1.7B Q4 · llama.cpp · experimental**. Los dos archivos verificados suman 1.876.259.424 bytes. El espacio es adicional al de los modelos anteriores.
2. Elegir una voz con transcripción exacta e idioma español. Empezar con una frase corta. El motor es local y usa CPU.
3. Generar la misma frase con Qwen 1.7B Base Q4_K_M y códec BF16 del motor habitual. Mantener texto de lectura, idioma, referencia, hilos, temperatura y semilla. La misma semilla ayuda a repetir cada configuración, aunque los motores muestrean de forma diferente.
4. En Historial, abrir el menú de una toma y elegir **Comparar a ciegas**. Elegir la segunda, escuchar A y B y revelar los modelos. Los volúmenes son los originales. Si el texto de lectura coincide, la segunda toma se ofrece entre las primeras.
5. Antes de recomendar un cambio de motor, comparar varias semillas y textos, alternar el orden y medir el tiempo por segundo de audio. Comprobar el inicio, la dicción, la estabilidad en textos de varios fragmentos, el uso de memoria y la cancelación.

## Integración

El ejecutable de escritorio y la biblioteca JNI comparten la función de síntesis de `scripts/voices_cpu/llama_tts.cpp`. La biblioteca privada se enlaza con MTMD, llama y GGML estáticos. El objetivo `llama_tts_cpu` oculta los símbolos de las dependencias para evitar conflictos con los otros motores. El modelo se descarga por separado y se verifica antes de usarlo. Las dos implementaciones de Qwen usan archivos incompatibles.

La revisión del [paquete de audio con codificador](https://huggingface.co/super-libre/Qwen3-TTS-12Hz-1.7B-Base-GGUF/tree/5d51923072c335defc0c3ba0139d5f84d575bc9b) es importante. Con el proyector BF16 de 669.081.472 bytes de ggml-org, el motor devolvió solo el timbre. Con el componente de 840.288.032 bytes se obtuvieron los códigos de referencia para ICL. El límite es de 30 segundos incluyendo el silencio adicional. La preparación omite el añadido si se superaría ese límite. La referencia original se conserva.

El límite de texto es de 160 caracteres por fragmento. Se liberan los modelos al terminar cada fragmento. La cancelación se comprueba entre etapas y cuadros de generación. Una operación nativa en curso puede tardar en terminar. El contexto es de 2.048 posiciones con lotes de 128. El tamaño del lote redujo la reserva de cómputo del modelo de lenguaje en la prueba de escritorio. Esa reserva solo representa una parte de la memoria del motor.

## Validación

Compilar con `scripts/build_android.ps1`. El verificador comprueba la presencia del puente JNI, el aislamiento de GGML y la ausencia de dependencias de GPU. En escritorio se puede compilar el mismo archivo C++ con MTMD de la revisión fijada por `scripts/prepare_voices_cpu.py`. Recibe en orden el modelo, el proyector, la referencia WAV ya preparada, dos archivos UTF-8 con la transcripción y el texto, la semilla y la ruta de salida PCM float32 mono de 24 kHz. El banco usa español, temperatura 0,9 y tres hilos.

La síntesis de escritorio valida el recorrido de audio. Quedan pendientes las mediciones en hardware Android. No se activa la reproducción progresiva. Con bloques de ocho cuadros, la generación tardó más que la duración del audio de cada bloque.
