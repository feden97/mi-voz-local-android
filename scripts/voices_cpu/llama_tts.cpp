// The same synthesis path is used on Android and by the offline desktop probe.
#include "llama.h"
#include "mtmd.h"
#include "mtmd-helper.h"
#include <algorithm>
#include <cmath>
#include <cstring>
#include <memory>
#include <stdexcept>
#include <string>
#include <vector>
#include <functional>
#include <cstdio>

namespace {
using namespace std;
void require_tts(bool ok, const char * message) {
    if (!ok) throw runtime_error(message);
}

vector<float> speak(const string & talker, const string & projector, const string & reference,
                    const string & transcript, const string & text, const string & language,
                    int threads, uint32_t seed, float temperature, const function<void()> & check) {
    static const bool initialized = [] {
        llama_backend_init();
        return true;
    }();
    (void) initialized;
    check();
    auto mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    unique_ptr<llama_model, decltype(&llama_model_free)> model(
        llama_model_load_from_file(talker.c_str(), mp), llama_model_free);
    require_tts(model != nullptr, "No se pudo cargar Qwen en llama.cpp.");
    check();
    auto cp = llama_context_default_params();
    cp.n_ctx = 2048;
    cp.n_batch = 128;
    cp.n_ubatch = 128;
    cp.n_threads = cp.n_threads_batch = clamp(threads, 1, 8);
    cp.embeddings = true;
    cp.pooling_type = LLAMA_POOLING_TYPE_NONE;
    cp.offload_kqv = false;
    unique_ptr<llama_context, decltype(&llama_free)> ctx(
        llama_init_from_model(model.get(), cp), llama_free);
    require_tts(ctx != nullptr, "No se pudo iniciar el contexto de Qwen.");
    auto params = mtmd_context_params_default();
    params.use_gpu = false;
    params.n_threads = cp.n_threads;
    mtmd::context_ptr audio(mtmd_init_from_file(projector.c_str(), model.get(), params));
    require_tts(audio && mtmd_gen_audio_get_info(audio.get()).type == MTMD_GEN_AUDIO_TYPE_QWEN3TTS,
                "El componente de audio de llama.cpp no es compatible.");
    check();
    auto ref = mtmd_helper_bitmap_init_from_file(audio.get(), reference.c_str(), false,
                                                  mtmd_helper_init_opt_default());
    mtmd::bitmap_ptr bitmap(ref.bitmap);
    require_tts(bitmap && !transcript.empty(), "Usá una referencia con transcripción.");
    mtmd_helper::gen_audio gen;
    gen.init(ctx.get(), audio.get());
    require_tts(gen.valid(), "No se pudo iniciar la voz de llama.cpp.");
    auto input = mtmd_helper_gen_audio_inp_default();
    input.prompt = text.c_str();
    input.prompt_len = text.size();
    input.lang = language.c_str();
    input.speaker_ref = bitmap.get();
    input.speaker_ref_text = transcript.c_str();
    input.seed = seed;
    input.top_k = 50;
    input.top_p = 1.f;
    input.out_type = MTMD_HELPER_GEN_AUDIO_OUTTYPE_PCM;
    require_tts(gen.set_input(&input) == 0, "No se pudo procesar la referencia en llama.cpp.");
    for (;;) {
        check();
        int ret = gen.step_prompt(llama_n_batch(ctx.get()));
        require_tts(ret >= 0, "Falló la preparación del texto de Qwen.");
        if (!ret) break;
    }
    const auto * vocab = llama_model_get_vocab(model.get());
    unique_ptr<llama_sampler, decltype(&llama_sampler_free)> sampler(
        llama_sampler_chain_init(llama_sampler_chain_default_params()), llama_sampler_free);
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_penalties(
        llama_vocab_n_tokens(vocab), 64, 1.05f, 0.f, 0.f));
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_top_k(50));
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_temp(temperature));
    llama_sampler_chain_add(sampler.get(), llama_sampler_init_dist(seed));
    const float * hidden = llama_get_embeddings_ith(ctx.get(), -1);
    bool stop = false;
    const int limit = gen.max_frames(512);
    for (int i = 0; !stop && i < limit; ++i) {
        check();
        require_tts(hidden && llama_get_logits_ith(ctx.get(), -1), "Qwen no produjo estados de voz.");
        const auto token = llama_sampler_sample(sampler.get(), ctx.get(), -1);
        const float * next = nullptr;
        require_tts(gen.step_gen(token, hidden, &next, &stop) == 0, "Error de síntesis en llama.cpp.");
        if (!next) break;
        hidden = next;
    }
    require_tts(stop, "La toma superó el límite del motor. Probá una frase más corta.");
    check();
    int32_t rate = 0;
    const char * pcm = nullptr;
    size_t bytes = 0;
    int64_t count = 0;
    require_tts(gen.get_output(&rate, &pcm, &bytes, &count) == 0 && rate == 24000 && pcm &&
                count > 0 && count <= 24000 * 45 && bytes == size_t(count) * sizeof(float),
                "La salida de llama.cpp no es audio de 24 kHz válido.");
    check();
    vector<float> result(count);
    memcpy(result.data(), pcm, bytes);
    require_tts(all_of(result.begin(), result.end(), [](float x){ return isfinite(x); }),
                "La salida de llama.cpp contiene muestras inválidas.");
    return result;
}
}

#ifdef __ANDROID__
#include <jni.h>
namespace {
string bytes(JNIEnv * env, jbyteArray value) {
    string s(env->GetArrayLength(value), 0);
    env->GetByteArrayRegion(value, 0, s.size(), reinterpret_cast<jbyte *>(s.data()));
    return s;
}
}
extern "C" JNIEXPORT jfloatArray JNICALL
Java_com_qwen_tts_android_LlamaTts_render(JNIEnv * env, jobject, jbyteArray model, jbyteArray projector,
    jbyteArray reference, jbyteArray transcript, jbyteArray text, jbyteArray language, jint threads,
    jint seed, jfloat temperature, jobject cancelled) {
    try {
        auto get = env->GetMethodID(env->GetObjectClass(cancelled), "get", "()Z");
        const auto result = speak(bytes(env,model), bytes(env,projector), bytes(env,reference),
            bytes(env,transcript), bytes(env,text), bytes(env,language), threads, seed, temperature, [&] {
                require_tts(!env->CallBooleanMethod(cancelled, get), "Generación cancelada");
            });
        auto output = env->NewFloatArray(result.size());
        if (output) env->SetFloatArrayRegion(output, 0, result.size(), result.data());
        return output;
    } catch (const exception & e) {
        if (!env->ExceptionCheck()) env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), e.what());
    } catch (...) {
        env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), "Error del motor llama.cpp");
    }
    return nullptr;
}
#else
#include <fstream>
#include <chrono>
int main(int argc, char ** argv) {
    if (argc != 8) return 2; // model, projector, reference.wav, transcript.txt, text.txt, seed, output.f32
    try {
        auto read = [](const char * path) {
            ifstream input(path, ios::binary);
            string s((istreambuf_iterator<char>(input)), {});
            while (!s.empty() && isspace((unsigned char)s.back())) s.pop_back();
            require_tts(!s.empty(), "Missing input");
            return s;
        };
        auto start = chrono::steady_clock::now();
        auto result = speak(argv[1],argv[2],argv[3],read(argv[4]),read(argv[5]),"es",3,
                            stoul(argv[6]),0.9f,[]{});
        ofstream output(argv[7], ios::binary);
        output.write((char *)result.data(), sizeof(float)*result.size());
        printf("audio %.2f s, total %.2f s\n", result.size()/24000.,
               chrono::duration<double>(chrono::steady_clock::now()-start).count());
        return output ? 0 : 3;
    } catch (const exception & e) { fprintf(stderr,"%s\n",e.what()); return 1; }
}
#endif
