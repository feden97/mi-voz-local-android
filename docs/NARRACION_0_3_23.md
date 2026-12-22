# Narración larga en CPU · 0.3.23

Activá **Ajustes → Narración larga**. Se aplica cuando el texto ocupa más de un fragmento. La preescucha y los textos de un solo fragmento siguen el recorrido habitual.

- Qwen con transcripción compara las entradas del generador fila por fila. Solo conserva el prefijo idéntico en la caché de atención y vuelve a calcular la última fila. El motor se libera al terminar.
- Qwen 1.7B Base Q4_K_M con códec BF16 admite un decodificador ONNX local opcional. La app verifica el archivo antes de usarlo. Para fragmentos con más de 280 cuadros, incluido el contexto, usa BF16. Si falla la sesión ONNX, reintenta la decodificación con BF16 y sigue con ese códec hasta terminar el trabajo. Los eventos del registro indican qué ruta se usó.
- CosyVoice 3 conserva el modelo entre fragmentos del mismo trabajo. Cada fragmento reinicia el muestreo, el ruido y la fase inicial de HiFT con su propia semilla. Al terminar o cancelar se libera el modelo.
- Antes de cada fragmento se consulta el estado térmico de Android. Desde el nivel moderado se pausa hasta que baje. Tras cinco minutos seguidos de pausa se detiene el trabajo y se conservan los fragmentos completos. La cancelación durante una llamada ONNX puede tardar hasta el final de esa decodificación.

## Decodificador local opcional

Los pesos se mantienen fuera de la APK y del repositorio. Para reproducir el archivo v1 se utiliza el tokenizer oficial Qwen3-TTS-Tokenizer-12Hz, revisión 7dd38ad4e9bad454aae9cd937d0cd577604fe229. Se necesitan config.json y model.safetensors. El exportador requiere Python 3.12, PyTorch 2.9.1+cpu, transformers 4.57.3, qwen-tts 0.1.1, onnx 1.20.1 y onnxruntime 1.26.0. El runtime de Android es 1.24.3.

```powershell
python scripts/code2wav_probe/probe.py export --dynamic --frames 80 --seeds 42 --tokenizer build/tokenizer --out build/decoder
Get-FileHash build/decoder/code2wav.onnx
```

La versión v1 acepta exactamente 456660007 bytes con SHA-256 `5d43e730ce1dba36175b55fb4cc739d1ab76c952098b9a3decbaa6699cdb0989`. La exportación puede cambiar con el entorno. Si el hash difiere, mantené BF16. Si coincide, transferí el archivo de forma local y elegí **Importar ONNX v1** en Ajustes.
