#include <jni.h>
#include <algorithm>
#include <cmath>
#include <memory>
#include <mutex>
#include <stdexcept>
#include <string>
#include <vector>
#include <onnxruntime_cxx_api.h>
#include "llama.h"
#include "cosyvoice.h"
#include "cosyvoice-frontend.h"
#include "cosyvoice-lowlevel.h"

namespace {
using namespace std;
void ensure(bool condition, const char *reason) {
    if (!condition) throw runtime_error(reason);
}
template<class T, class D>
auto own(T* ptr, D destroy, const char *reason) {
    ensure(ptr != nullptr, reason);
    return unique_ptr<T, D>(ptr, destroy);
}

struct Call {
    JNIEnv *env;
    jobject flag;
    jmethodID get;
    int threads;
    uint32_t seed;
    float temperature;

    void check() const {
        ensure(!env->CallBooleanMethod(flag, get), "Generación cancelada");
    }
};

template<typename In, typename Out>
vector<Out> codec(const string &path, vector<In>& input, const Call& call) {
    call.check();
    static Ort::Env env(ORT_LOGGING_LEVEL_ERROR, "voice");
    Ort::SessionOptions options;
    options.SetIntraOpNumThreads(call.threads);
    options.SetInterOpNumThreads(1);
    options.DisableCpuMemArena();
    Ort::Session session(env, path.c_str(), options);
    auto info = Ort::MemoryInfo::CreateCpu(OrtArenaAllocator, OrtMemTypeDefault);
    int64_t shape[] = {1, 1, static_cast<int64_t>(input.size())};
    auto tensor = Ort::Value::CreateTensor<In>(info, input.data(), input.size(), shape, 3);
    Ort::AllocatorWithDefaultOptions allocator;
    auto in = session.GetInputNameAllocated(0, allocator);
    auto out = session.GetOutputNameAllocated(0, allocator);
    const char* inputs[] = {in.get()};
    const char* outputs[] = {out.get()};
    call.check();
    auto values = session.Run(Ort::RunOptions{nullptr}, inputs, &tensor, 1, outputs, 1);
    auto meta = values[0].GetTensorTypeAndShapeInfo();
    size_t n = meta.GetElementCount();
    if constexpr (is_same_v<Out, int32_t>) {
        if (meta.GetElementType() == ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64) {
            auto p = values[0].template GetTensorData<int64_t>();
            return vector<Out>(p, p+n);
        }
        ensure(meta.GetElementType() == ONNX_TENSOR_ELEMENT_DATA_TYPE_INT32, "Codificación no compatible");
    } else ensure(meta.GetElementType() == ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, "Decodificación no compatible");
    auto p = values[0].template GetTensorData<Out>();
    return vector<Out>(p, p+n);
}

vector<float> neu(const Call& call, const string &dir, vector<float>& ref,
                  const string& phones, const string& line) {
    ref.resize(ref.size()+320-ref.size()%320);
    auto codes = codec<float,int32_t>(dir+"distill_neucodec_encoder.onnx", ref, call);
    ensure(!codes.empty(), "Referencia sin códigos de voz");
    string prompt = "user: Convert the text to speech:<|TEXT_PROMPT_START|>"+phones+" "+line+
                    "<|TEXT_PROMPT_END|>\nassistant:<|SPEECH_GENERATION_START|>";
    for (auto code : codes) prompt += "<|speech_"+to_string(code)+"|>";
    codes.clear();
    {
        call.check();
        auto mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        auto model = own(llama_model_load_from_file((dir+"neutts-nano-spanish-Q8_0.gguf").c_str(),mp),
                         llama_model_free, "No se pudo abrir NeuTTS");
        auto vocab = llama_model_get_vocab(model.get());
        vector<llama_token> tokens(2048);
        int count = llama_tokenize(vocab, prompt.data(), prompt.size(), tokens.data(), tokens.size(), true, true);
        ensure(count > 0 && count <= 1650, "Usá una referencia más corta para NeuTTS");
        auto params = llama_context_default_params();
        params.n_ctx = 2048;
        params.n_batch = 256;
        params.n_ubatch = 256;
        params.n_threads = params.n_threads_batch = call.threads;
        auto ctx = own(llama_init_from_model(model.get(),params), llama_free, "No se pudo iniciar NeuTTS");
        auto chain = own(llama_sampler_chain_init(llama_sampler_chain_default_params()), llama_sampler_free, "Error de muestreo");
        llama_sampler_chain_add(chain.get(), llama_sampler_init_top_k(50));
        llama_sampler_chain_add(chain.get(), llama_sampler_init_top_p(.95f,1));
        llama_sampler_chain_add(chain.get(), llama_sampler_init_temp(call.temperature));
        llama_sampler_chain_add(chain.get(), llama_sampler_init_dist(call.seed));
        for (int i=0; i<count; i+=256) {
            call.check();
            ensure(!llama_decode(ctx.get(),llama_batch_get_one(tokens.data()+i,min(count-i,256))), "Falló la preparación de NeuTTS");
        }
        bool ended = false;
        for (int pos=count; pos<2048; ++pos) {
            call.check();
            auto token = llama_sampler_sample(chain.get(), ctx.get(), -1);
            char piece[100] = {};
            int n = llama_token_to_piece(vocab,token,piece,99,0,true);
            ensure(n>0 && n<100, "Token de NeuTTS no válido");
            if (llama_vocab_is_eog(vocab,token) || string(piece,n)=="<|SPEECH_GENERATION_END|>") {
                ended=true;
                break;
            }
            int code;
            ensure(sscanf(piece,"<|speech_%d|>",&code)==1 && code>=0 && code<65536, "NeuTTS se desvió del texto. Probá otra semilla.");
            codes.push_back(code);
            ensure(!llama_decode(ctx.get(),llama_batch_get_one(&token,1)), "Falló la síntesis de NeuTTS");
        }
        ensure(ended, "Se agotó el contexto de NeuTTS. Acortá la referencia o la frase.");
    }
    ensure(!codes.empty(), "NeuTTS no produjo audio");
    return codec<int32_t,float>(dir+"model.onnx", codes, call);
}

vector<float> cosy(const Call& call, const string& dir, vector<float>& ref,
                   const string& transcript, const string& line) {
    static const bool initialized = []{
        cosyvoice_runtime_params_t runtime{};
        runtime.backend_path = COSYVOICE_BACKEND_PATH_SKIP;
        return cosyvoice_init_runtime(&runtime,sizeof runtime);
    }();
    ensure(initialized, "No se pudo iniciar CosyVoice");
    auto frontend = own(cosyvoice_frontend_load_from_files(
        (dir+"speech_tokenizer_v3.int8.onnx").c_str(),(dir+"campplus.int8.onnx").c_str()),
        cosyvoice_frontend_free,"No se pudo iniciar el codificador de CosyVoice");
    vector<float> high(ref.size()*3/2);
    for (size_t i=0;i<high.size();++i) {
        size_t j=i*2/3;
        high[i]=ref[j]+(ref[min(j+1,ref.size()-1)]-ref[j])*float(i*2%3)/3.f;
    }
    call.check();
    auto speech = own(cosyvoice_frontend_prompt_speech_direct(frontend.get(),ref.data(),ref.size(),
        high.data(),high.size(),transcript.c_str()),cosyvoice_prompt_speech_free,"CosyVoice no pudo preparar la referencia");
    frontend.reset();
    call.check();
    cosyvoice_model_params_t params{};
    ensure(cosyvoice_init_default_model_params(&params,sizeof params), "Parámetros de CosyVoice incorrectos");
    params.seed=call.seed;
    params.sched_reserve_frames=0;
    params.n_workers=1;
    params.diffusion_steps=5;
    auto model = own(cosyvoice_load_model_ext((dir+"CosyVoice3-2512_Q4_K_M.gguf").c_str(),&params,
        sizeof params,nullptr,call.threads),cosyvoice_free,"No se pudo cargar CosyVoice");
    auto prompt = own(cosyvoice_prompt_init_from_prompt_speech(model.get(),speech.get()),
        cosyvoice_prompt_free,"CosyVoice no pudo preparar la voz");
    auto tts = own(cosyvoice_tts_context_new(model.get(),prompt.get()),cosyvoice_tts_context_free,
        "Error al preparar CosyVoice");
    cosyvoice_tts_context_set_text_normalization_enabled(tts.get(),false);
    call.check();
    auto progress = [](cosyvoice_stage_t, int32_t, uint32_t, void* arg) -> bool {
        const auto& current = *static_cast<const Call*>(arg);
        return !current.env->CallBooleanMethod(current.flag,current.get);
    };
    cosyvoice_set_stage_callback(model.get(),progress,const_cast<Call*>(&call));
    cosyvoice_generated_speech output{};
    ensure(cosyvoice_tts_zero_shot(tts.get(),line.c_str(),1.f,&output) && output.data && output.length,
           "CosyVoice no pudo generar esta frase");
    return vector<float>(output.data,output.data+output.length);
}

string utf(JNIEnv *env, jstring value) {
    const char* p = env->GetStringUTFChars(value,nullptr);
    ensure(p,"Texto no válido");
    string str(p);
    env->ReleaseStringUTFChars(value,p);
    return str;
}
}

extern "C" JNIEXPORT jfloatArray JNICALL
Java_com_qwen_tts_android_VoicesCpu_render(JNIEnv* env, jobject, jboolean spanish, jstring directory,
    jfloatArray samples, jstring transcript, jstring line, jint threads, jint seed, jfloat temperature, jobject flag) {
    try {
        Call call{env,flag,env->GetMethodID(env->GetObjectClass(flag),"get","()Z"),
                  clamp(int(threads),1,8),uint32_t(seed),temperature};
        vector<float> ref(env->GetArrayLength(samples));
        ensure(ref.size()>=16000 && ref.size()<=482000,"Duración de referencia no compatible");
        env->GetFloatArrayRegion(samples,0,ref.size(),ref.data());
        call.check();
        auto result=(spanish?neu:cosy)(call,utf(env,directory)+"/",ref,utf(env,transcript),utf(env,line));
        call.check();
        ensure(!result.empty() && all_of(result.begin(),result.end(),[](float x){return isfinite(x);}),
               "El motor no produjo audio válido");
        auto output=env->NewFloatArray(result.size());
        if (output) env->SetFloatArrayRegion(output,0,result.size(),result.data());
        return output;
    } catch(const exception& e) {
        if (!env->ExceptionCheck()) env->ThrowNew(env->FindClass("java/lang/IllegalStateException"),e.what());
    } catch(...) {
        env->ThrowNew(env->FindClass("java/lang/IllegalStateException"),"Error del motor de voz");
    }
    return nullptr;
}
