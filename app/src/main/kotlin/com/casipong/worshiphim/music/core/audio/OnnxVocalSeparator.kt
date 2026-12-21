package com.casipong.worshiphim.music.core.audio

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer

data class MdxNetSpec(
    val inputName: String,
    val nFft: Int,
    val hopLength: Int,
    val dimF: Int,
    val dimT: Int
) {
    val chunkFrames: Int
        get() = (dimT - 1) * hopLength
}

class OnnxVocalSeparator(
    private val modelManager: MinusOneModelManager
) {
    private val sessionMutex = Mutex()

    @Volatile
    private var ortEnv: OrtEnvironment? = null

    @Volatile
    private var ortSession: OrtSession? = null

    @Volatile
    private var stftProcessor: NativeStftProcessor? = null

    @Volatile
    private var activeSpec: MdxNetSpec? = null

    suspend fun getSpec(): MdxNetSpec = withContext(Dispatchers.Default) {
        ensureLoaded()
        checkNotNull(activeSpec) { "MDX-NET model spec unavailable" }
    }

    suspend fun separateChunk(stereoPcm: FloatArray): FloatArray = withContext(Dispatchers.Default) {
        require(stereoPcm.size % 2 == 0) { "Stereo PCM must have even float count (L/R interleaved)" }
        val numFrames = stereoPcm.size / 2
        if (numFrames == 0) return@withContext FloatArray(0)

        sessionMutex.withLock {
            val (env, session, stft, spec) = ensureLoadedLocked()
            val t0 = System.currentTimeMillis()
            val tensorBuf = stft.forwardStereo(stereoPcm, numFrames)
            val t1 = System.currentTimeMillis()
            val shape = longArrayOf(1L, 4L, spec.dimF.toLong(), spec.dimT.toLong())
            val outputSpectrogram = FloatArray(stft.tensorFloatCount)

            OnnxTensor.createTensor(env, FloatBuffer.wrap(tensorBuf), shape).use { inputTensor ->
                session.run(mapOf(spec.inputName to inputTensor)).use { results ->
                    val outTensor = results[0] as? OnnxTensor
                        ?: error("Unexpected ONNX output type")
                    val fb = outTensor.floatBuffer
                    fb.rewind()
                    val count = minOf(fb.remaining(), outputSpectrogram.size)
                    fb.get(outputSpectrogram, 0, count)
                }
            }
            val t2 = System.currentTimeMillis()
            val outPcm = stft.inverseStereo(outputSpectrogram, numFrames)
            val t3 = System.currentTimeMillis()
            Log.i("MinusOne", "Timing: stft=${t1 - t0}ms ort=${t2 - t1}ms istft=${t3 - t2}ms")
            outPcm
        }
    }

    suspend fun release() = withContext(Dispatchers.Default) {
        sessionMutex.withLock {
            runCatching { stftProcessor?.close() }
            stftProcessor = null
            runCatching { ortSession?.close() }
            ortSession = null
            runCatching { ortEnv?.close() }
            ortEnv = null
            activeSpec = null
        }
    }

    private suspend fun ensureLoaded() {
        if (ortSession != null && stftProcessor != null && activeSpec != null) return
        sessionMutex.withLock { ensureLoadedLocked() }
    }

    private fun ensureLoadedLocked(): LoadedSession {
        val existingEnv = ortEnv
        val existingSession = ortSession
        val existingStft = stftProcessor
        val existingSpec = activeSpec
        if (existingEnv != null && existingSession != null && existingStft != null && existingSpec != null) {
            return LoadedSession(existingEnv, existingSession, existingStft, existingSpec)
        }

        val modelFile = resolveVerifiedModelFile()
        val env = existingEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(4, 6)
        val session = createOptimalSession(env, modelFile, threads)
        val spec = inspectModelSpec(session)
        val stft = NativeStftProcessor(
            nFft = spec.nFft,
            hopSize = spec.hopLength,
            dimF = spec.dimF,
            dimT = spec.dimT
        )

        ortSession = session
        stftProcessor = stft
        activeSpec = spec
        return LoadedSession(env, session, stft, spec)
    }

    private fun createOptimalSession(env: OrtEnvironment, modelFile: File, threads: Int): OrtSession {
        return OrtSession.SessionOptions().use { opts ->
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            runCatching { opts.addConfigEntry("session.set_denormal_as_zero", "1") }
            val xnnpackAdded = runCatching {
                opts.addXnnpack(mapOf("intra_op_num_threads" to threads.toString()))
            }.onFailure {
                Log.w("MinusOne", "XNNPACK unavailable: ${it.message}")
            }.isSuccess
            if (xnnpackAdded) {
                opts.setIntraOpNumThreads(1)
                runCatching { opts.addConfigEntry("session.intra_op.allow_spinning", "0") }
            } else {
                opts.setIntraOpNumThreads(threads)
                runCatching { opts.addConfigEntry("session.intra_op.allow_spinning", "1") }
            }
            Log.i("MinusOne", "ORT session active: xnnpack=$xnnpackAdded threads=$threads")
            env.createSession(modelFile.absolutePath, opts)
        }
    }

    private fun resolveVerifiedModelFile(): File {
        val ready = (modelManager.modelState.value as? MinusOneModelState.Ready)?.modelFile
        if (ready != null && ready.isFile) return ready
        error("Minus-One ONNX model is not downloaded yet")
    }

    private fun inspectModelSpec(session: OrtSession): MdxNetSpec {
        val entry = session.inputInfo.entries.firstOrNull()
            ?: error("ONNX model has no inputs")
        val tensorInfo = entry.value.info as? TensorInfo
            ?: error("ONNX input is not a TensorInfo")
        val shape = tensorInfo.shape
        val dimF = shape.getOrNull(2)?.takeIf { it > 0L }?.toInt() ?: DEFAULT_DIM_F
        val dimT = shape.getOrNull(3)?.takeIf { it > 0L }?.toInt() ?: DEFAULT_DIM_T
        val nFft = dimF * 2
        return MdxNetSpec(
            inputName = entry.key,
            nFft = nFft,
            hopLength = DEFAULT_HOP_LENGTH,
            dimF = dimF,
            dimT = dimT
        )
    }

    private data class LoadedSession(
        val env: OrtEnvironment,
        val session: OrtSession,
        val stft: NativeStftProcessor,
        val spec: MdxNetSpec
    )

    companion object {
        private const val INTRA_OP_THREADS = 4
        private const val DEFAULT_HOP_LENGTH = 1024
        private const val DEFAULT_DIM_F = 2048
        private const val DEFAULT_DIM_T = 256
    }
}
