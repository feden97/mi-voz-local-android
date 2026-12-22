#include <jni.h>
#include "narration_config.h"
using namespace qwen3_tts;

extern "C" JNIEXPORT void JNICALL
Java_com_qwen_tts_android_Narration_configure(JNIEnv *env, jobject, jboolean cache, jstring path) {
    narration_cache = cache;
    narration_path.clear();
    narration_used = false;
    narration_rows = 0;
    if (path) {
        const char *value = env->GetStringUTFChars(path, nullptr);
        if (value) {
            narration_path = value;
            env->ReleaseStringUTFChars(path, value);
        }
    }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_qwen_tts_android_Narration_usedOnnx(JNIEnv *, jobject) {
    return narration_used;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_qwen_tts_android_Narration_reusedRows(JNIEnv *, jobject) {
    return narration_rows;
}
