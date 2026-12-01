#include <jni.h>
#include <thread>

#define BRIDGE_CORE_VERSION "bridgecore 0.1 (stage1: JNI iskeleti, cozucu Asama 4'te)"

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_bridgechallenge_app_nativecore_NativeCore_nativeVersion(JNIEnv *env, jobject /*thiz*/) {
    return env->NewStringUTF(BRIDGE_CORE_VERSION);
}

JNIEXPORT jint JNICALL
Java_com_bridgechallenge_app_nativecore_NativeCore_nativeCpuCores(JNIEnv * /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(std::thread::hardware_concurrency());
}

}  // extern "C"
