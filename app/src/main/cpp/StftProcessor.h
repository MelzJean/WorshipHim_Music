#ifndef WORSHIPHIM_STFT_PROCESSOR_H
#define WORSHIPHIM_STFT_PROCESSOR_H

#include "kissfft/kiss_fftr.h"
#include <vector>

class StftProcessor {
public:
    StftProcessor(int nFft, int hopSize, int dimF, int dimT);
    ~StftProcessor();

    StftProcessor(const StftProcessor &) = delete;
    StftProcessor &operator=(const StftProcessor &) = delete;

    // Input: interleaved stereo PCM [L0, R0, L1, R1, ...] of length 2 * numFrames.
    // Output: packed [1, 4, dimF, dimT] tensor (4 * dimF * dimT floats).
    void forwardStereo(const float *interleavedPcm, int numFrames, float *outTensor);

    // Input: packed [1, 4, dimF, dimT] tensor (4 * dimF * dimT floats).
    // Output: interleaved stereo PCM of length 2 * numFrames.
    void inverseStereo(const float *inTensor, int numFrames, float *outInterleavedPcm);

    int nFft() const { return nFft_; }
    int hopSize() const { return hopSize_; }
    int dimF() const { return dimF_; }
    int dimT() const { return dimT_; }

private:
    int nFft_;
    int hopSize_;
    int dimF_;
    int dimT_;
    int nBins_;

    kiss_fftr_cfg fwdCfg_;
    kiss_fftr_cfg invCfg_;
    std::vector<float> window_;
    std::vector<float> timeBuf_;
    std::vector<kiss_fft_cpx> freqBuf_;
    std::vector<float> normBuf_;
    std::vector<float> leftAccum_;
    std::vector<float> rightAccum_;
};

#endif
