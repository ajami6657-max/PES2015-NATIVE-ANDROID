#include <jni.h>
#include <string>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_ajami_pes2015_MainActivity_nativeEngineStatus(
    JNIEnv* env,
    jobject /* thiz */
) {
    const std::string status =
        "Native C++ engine library loaded successfully.\n"
        "Target ABI: arm64-v8a\n"
        "Game renderer and gameplay systems are not implemented yet.\n"
        "A legally obtained PES 2015 asset set or authorized source material "
        "is required before this can become a PES 2015 game.";
    return env->NewStringUTF(status.c_str());
}
