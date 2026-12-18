# Mi Voz Local 0.3.19

## Usar los modelos nuevos

En Estudio, abrí Modelo y elegí NeuTTS Nano Spanish o CosyVoice 3. En una instalación nueva, descargá el modelo que quieras probar. Cada uno necesita su propio paquete. Los pesos quedan en el almacenamiento privado del teléfono. La APK no los incluye.

Elegí una voz autorizada con transcripción. Para agregarla o corregirla, abrí Opciones de generación. Probá primero una frase corta en español. Los modelos alternativos necesitan la referencia de audio y el texto completo de esa referencia. El ajuste Solo timbre sigue disponible para Qwen.

- **NeuTTS Nano Spanish Q8** usa una referencia de hasta 16 segundos. Se recomiendan 6 a 10 segundos limpios. La aplicación convierte el texto español en fonemas mediante reglas locales aproximadas. Para nombres, importes y siglas conviene revisar la lectura y escribir los números en palabras. El tamaño del contexto también limita las transcripciones largas.
- **CosyVoice 3 0.5B Q4_K_M** usa el idioma del texto y su propio muestreo. La implementación usa cinco pasos de difusión, sin control de temperatura ni instrucciones de emoción nativas en esta versión. La síntesis puede tardar bastante. Las expresiones del editor siguen siendo ajustes posteriores del audio.

Los dos generan a 24 kHz con CPU y dividen textos largos en fragmentos de hasta 160 caracteres. La preparación de la voz y la carga se repiten por fragmento para limitar la memoria retenida. La cancelación se procesa entre operaciones. El tiempo de una frase corta incluye preparación, por lo que no permite predecir la velocidad de un texto largo. Qwen conserva su ruta habitual y su límite de 350 caracteres.

## Compilar

Ejecutá `scripts/build_android.ps1`. Para compilar directamente con Gradle, ejecutá antes `python scripts/prepare_native.py`, `python scripts/prepare_asr.py` y `python scripts/prepare_voices_cpu.py`. Tras limpiar el directorio de compilación, repetí la preparación. El último script descarga las fuentes fijadas y ONNX Runtime para ARM64, verifica el AAR y prepara las bibliotecas en el directorio generado de la app. No descarga voces ni pesos.

La biblioteca nativa de estos dos modelos enlaza GGML de llama.cpp estáticamente y oculta sus símbolos para aislarlos de Qwen y Whisper. Los tipos internos de los dos tokenizadores se renombran al compilar para evitar colisiones. No se inicializa ningún proveedor gráfico. La comprobación `scripts/verify_apk.py --expect-voices-cpu` requiere las bibliotecas y la entrada JNI.

## Componentes y procedencia

- [NeuTTS Nano Spanish](https://huggingface.co/neuphonic/neutts-nano-spanish-q8-gguf) y [decodificador INT8](https://huggingface.co/neuphonic/neucodec-onnx-decoder-int8). Los archivos de las copias públicas de aoiandroid fijadas en el catálogo coinciden en tamaño y SHA-256 con los publicados por Neuphonic. Consultá la licencia del modelo antes de usarlo.
- [Codificador DistillNeuCodec en ONNX](https://huggingface.co/KevinAHM/distill-neucodec-onnx) y [llama.cpp](https://github.com/ggml-org/llama.cpp).
- [CosyVoice 3](https://huggingface.co/FunAudioLLM/Fun-CosyVoice3-0.5B-2512), [conversión GGUF y frontend INT8](https://huggingface.co/Lourdle/Fun-CosyVoice3-0.5B-2512-GGUF) y [cosyvoice.cpp](https://github.com/Lourdle/cosyvoice.cpp).
- [ONNX Runtime](https://github.com/microsoft/onnxruntime) y [PCRE2](https://github.com/PCRE2Project/pcre2). Avisos incluidos en los recursos de la APK.
