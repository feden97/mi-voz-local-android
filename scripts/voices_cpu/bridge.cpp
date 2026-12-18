#include <jni.h>
#include <algorithm>
#include <cmath>
#include <memory>
#include <cstdio>
#include <stdexcept>
#include <string>
#include <vector>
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

    void check() const {
        ensure(!env->CallBooleanMethod(flag, get), "Generación cancelada");
    }
};

vector<float> cosy(const Call& call, const string& dir, vector<float>& ref,
                   const string& transcript, const string& line, const string& cache,
                   int steps, float speed, const string& instruction) {
    static const bool initialized = []{
        cosyvoice_runtime_params_t runtime{};
        runtime.backend_path = COSYVOICE_BACKEND_PATH_SKIP;
        return cosyvoice_init_runtime(&runtime,sizeof runtime);
    }();
    ensure(initialized, "No se pudo iniciar CosyVoice");
    call.check();
    auto speech = unique_ptr<cosyvoice_prompt_speech, decltype(&cosyvoice_prompt_speech_free)>(
        nullptr, cosyvoice_prompt_speech_free);
    if (ref.empty()) {
        speech.reset(cosyvoice_prompt_speech_load_from_file(cache.c_str()));
        if (!speech) return {}; // Kotlin retries with the original WAV.
    } else {
        auto frontend = own(cosyvoice_frontend_load_from_files(
            (dir+"speech_tokenizer_v3.int8.onnx").c_str(),(dir+"campplus.int8.onnx").c_str()),
            cosyvoice_frontend_free,"No se pudo iniciar el codificador de CosyVoice");
        vector<float> high(ref.size()*3/2);
        for (size_t i=0;i<high.size();++i) {
            size_t j=i*2/3;
            high[i]=ref[j]+(ref[min(j+1,ref.size()-1)]-ref[j])*float(i*2%3)/3.f;
        }
        call.check();
        speech = own(cosyvoice_frontend_prompt_speech_direct(frontend.get(),ref.data(),ref.size(),
            high.data(),high.size(),transcript.c_str()),cosyvoice_prompt_speech_free,"CosyVoice no pudo preparar la referencia");
        frontend.reset();
        call.check();
        const auto pending = cache + ".tmp";
        if (!cosyvoice_prompt_speech_save_to_file(speech.get(), pending.c_str()) ||
            std::rename(pending.c_str(), cache.c_str()) != 0) {
            std::remove(pending.c_str()); // A cache write failure must not prevent synthesis.
        }
    }
    cosyvoice_model_params_t params{};
    ensure(cosyvoice_init_default_model_params(&params,sizeof params), "Parámetros de CosyVoice incorrectos");
    params.seed=call.seed;
    params.sched_reserve_frames=0;
    params.n_workers=1;
    params.diffusion_steps=steps;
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
    const bool ok = instruction.empty()
        ? cosyvoice_tts_zero_shot(tts.get(),line.c_str(),speed,&output)
        : cosyvoice_tts_instruct(tts.get(),line.c_str(),instruction.c_str(),speed,&output);
    ensure(ok && output.data && output.length,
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
Java_com_qwen_tts_android_VoicesCpu_render(JNIEnv* env, jobject, jstring directory,
    jfloatArray samples, jstring transcript, jstring line, jint threads, jint seed, jobject flag,
    jstring cache, jint steps, jfloat speed, jstring instruction) {
    try {
        Call call{env,flag,env->GetMethodID(env->GetObjectClass(flag),"get","()Z"),
                  clamp(int(threads),1,8),uint32_t(seed)};
        ensure((steps==3 || steps==5) && speed>=0.75f && speed<=1.25f,"Ajustes de CosyVoice incorrectos");
        vector<float> ref;
        if (samples) {
            ref.resize(env->GetArrayLength(samples));
            ensure(ref.size()>=16000 && ref.size()<=482000,"Duración de referencia no compatible");
            env->GetFloatArrayRegion(samples,0,ref.size(),ref.data());
        }
        call.check();
        auto result=cosy(call,utf(env,directory)+"/",ref,utf(env,transcript),utf(env,line),
                         utf(env,cache),steps,speed,utf(env,instruction));
        if (!samples && result.empty()) return nullptr;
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
