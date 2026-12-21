#include "StftProcessor.h"
#include <jni.h>
#include <cstdint>

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_casipong_worshiphim_music_core_audio_NativeStftProcessor_nativeCreate(
    JNIEnv *,
    jobject,
    jint nFft,
    jint hopSize,
    jint dimF,
    jint dimT
) {
    auto *processor = new StftProcessor(nFft, hopSize, dimF, dimT);
    return reinterpret_cast<jlong>(processor);
}

JNIEXPORT void JNICALL
Java_com_casipong_worshiphim_music_core_audio_NativeStftProcessor_nativeDestroy(
    JNIEnv *,
    jobject,
    jlong handle
) {
    auto *processor = reinterpret_cast<StftProcessor *>(handle);
    delete processor;
}

JNIEXPORT void JNICALL
Java_com_casipong_worshiphim_music_core_audio_NativeStftProcessor_nativeForwardStereo(
    JNIEnv *env,
    jobject,
    jlong handle,
    jfloatArray interleavedPcm,
    jint numFrames,
    jfloatArray outTensor
) {
    auto *processor = reinterpret_cast<StftProcessor *>(handle);
    if (!processor || !interleavedPcm || !outTensor) return;

    jfloat *pcmPtr = env->GetFloatArrayElements(interleavedPcm, nullptr);
    jfloat *tensorPtr = env->GetFloatArrayElements(outTensor, nullptr);
    if (pcmPtr && tensorPtr) {
        processor->forwardStereo(pcmPtr, numFrames, tensorPtr);
    }
    if (tensorPtr) env->ReleaseFloatArrayElements(outTensor, tensorPtr, 0);
    if (pcmPtr) env->ReleaseFloatArrayElements(interleavedPcm, pcmPtr, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_com_casipong_worshiphim_music_core_audio_NativeStftProcessor_nativeInverseStereo(
    JNIEnv *env,
    jobject,
    jlong handle,
    jfloatArray inTensor,
    jint numFrames,
    jfloatArray outInterleavedPcm
) {
    auto *processor = reinterpret_cast<StftProcessor *>(handle);
    if (!processor || !inTensor || !outInterleavedPcm) return;

    jfloat *tensorPtr = env->GetFloatArrayElements(inTensor, nullptr);
    jfloat *pcmPtr = env->GetFloatArrayElements(outInterleavedPcm, nullptr);
    if (tensorPtr && pcmPtr) {
        processor->inverseStereo(tensorPtr, numFrames, pcmPtr);
    }
    if (pcmPtr) env->ReleaseFloatArrayElements(outInterleavedPcm, pcmPtr, 0);
    if (tensorPtr) env->ReleaseFloatArrayElements(inTensor, tensorPtr, JNI_ABORT);
}

}
