#pragma once
#include <string>
namespace qwen3_tts {
// The app serializes synchronous JNI calls under nativeLock.
inline thread_local bool narration_cache = false;
inline thread_local int narration_rows = 0;
inline thread_local bool narration_used = false;
inline thread_local std::string narration_path;
}
