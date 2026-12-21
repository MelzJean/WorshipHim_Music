package com.casipong.worshiphim.music.core.audio

import java.io.Closeable

class NativeStftProcessor(
    val nFft: Int,
    val hopSize: Int,
    val dimF: Int,
    val dimT: Int
) : Closeable {

    private var nativeHandle: Long = nativeCreate(nFft, hopSize, dimF, dimT)

    val tensorFloatCount: Int
        get() = 4 * dimF * dimT

    fun forwardStereo(
        interleavedPcm: FloatArray,
        numFrames: Int,
        outTensor: FloatArray = FloatArray(tensorFloatCount)
    ): FloatArray {
        val handle = nativeHandle
        check(handle != 0L) { "NativeStftProcessor has been closed" }
        require(interleavedPcm.size >= numFrames * 2) { "PCM buffer smaller than 2 * numFrames" }
        require(outTensor.size >= tensorFloatCount) { "Tensor buffer smaller than 4 * dimF * dimT" }
        nativeForwardStereo(handle, interleavedPcm, numFrames, outTensor)
        return outTensor
    }

    fun inverseStereo(
        inTensor: FloatArray,
        numFrames: Int,
        outInterleavedPcm: FloatArray = FloatArray(numFrames * 2)
    ): FloatArray {
        val handle = nativeHandle
        check(handle != 0L) { "NativeStftProcessor has been closed" }
        require(inTensor.size >= tensorFloatCount) { "Tensor buffer smaller than 4 * dimF * dimT" }
        require(outInterleavedPcm.size >= numFrames * 2) { "PCM buffer smaller than 2 * numFrames" }
        nativeInverseStereo(handle, inTensor, numFrames, outInterleavedPcm)
        return outInterleavedPcm
    }

    override fun close() {
        val handle = nativeHandle
        if (handle != 0L) {
            nativeHandle = 0L
            nativeDestroy(handle)
        }
    }

    private external fun nativeCreate(nFft: Int, hopSize: Int, dimF: Int, dimT: Int): Long
    private external fun nativeDestroy(handle: Long)
    private external fun nativeForwardStereo(
        handle: Long,
        interleavedPcm: FloatArray,
        numFrames: Int,
        outTensor: FloatArray
    )
    private external fun nativeInverseStereo(
        handle: Long,
        inTensor: FloatArray,
        numFrames: Int,
        outInterleavedPcm: FloatArray
    )

    companion object {
        init {
            System.loadLibrary("worshiphim_dsp")
        }
    }
}
