package com.bridgechallenge.app.nativecore

/** C++ (NDK) cekirdegine JNI koprusu. Fizik cozucu Asama 4'te buraya eklenecek. */
object NativeCore {
    val isLoaded: Boolean = try {
        System.loadLibrary("bridgecore")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun version(): String = if (isLoaded) nativeVersion() else "native cekirdek yuklenemedi"
    fun cpuCores(): Int = if (isLoaded) nativeCpuCores() else Runtime.getRuntime().availableProcessors()

    private external fun nativeVersion(): String
    private external fun nativeCpuCores(): Int
}
