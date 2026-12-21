#include "StftProcessor.h"
#include <algorithm>
#include <cmath>
#include <cstring>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

StftProcessor::StftProcessor(int nFft, int hopSize, int dimF, int dimT)
    : nFft_(nFft),
      hopSize_(hopSize),
      dimF_(std::min(dimF, nFft / 2 + 1)),
      dimT_(dimT),
      nBins_(nFft / 2 + 1),
      fwdCfg_(kiss_fftr_alloc(nFft, 0, nullptr, nullptr)),
      invCfg_(kiss_fftr_alloc(nFft, 1, nullptr, nullptr)),
      window_(nFft),
      timeBuf_(nFft),
      freqBuf_(nBins_) {
    for (int i = 0; i < nFft_; ++i) {
        window_[i] = 0.5f * (1.0f - std::cos(2.0f * static_cast<float>(M_PI) * i / nFft_));
    }
}

StftProcessor::~StftProcessor() {
    if (fwdCfg_) kiss_fft_free(fwdCfg_);
    if (invCfg_) kiss_fft_free(invCfg_);
}

void StftProcessor::forwardStereo(const float *interleavedPcm, int numFrames, float *outTensor) {
    const int plane = dimF_ * dimT_;
    std::fill(outTensor, outTensor + 4 * plane, 0.0f);
    if (!fwdCfg_ || !interleavedPcm || numFrames <= 0) return;

    const int pad = nFft_ / 2;
    for (int ch = 0; ch < 2; ++ch) {
        float *realPlane = outTensor + (ch * 2) * plane;
        float *imagPlane = outTensor + (ch * 2 + 1) * plane;

        for (int t = 0; t < dimT_; ++t) {
            const int center = t * hopSize_;
            const int start = center - pad;
            for (int i = 0; i < nFft_; ++i) {
                const int idx = start + i;
                float sample = 0.0f;
                if (idx >= 0 && idx < numFrames) {
                    sample = interleavedPcm[idx * 2 + ch];
                }
                timeBuf_[i] = sample * window_[i];
            }

            kiss_fftr(fwdCfg_, timeBuf_.data(), freqBuf_.data());

            for (int f = 0; f < dimF_; ++f) {
                const int outIdx = f * dimT_ + t;
                realPlane[outIdx] = freqBuf_[f].r;
                imagPlane[outIdx] = freqBuf_[f].i;
            }
        }
    }
}

void StftProcessor::inverseStereo(const float *inTensor, int numFrames, float *outInterleavedPcm) {
    if (!invCfg_ || !inTensor || !outInterleavedPcm || numFrames <= 0) return;

    const int plane = dimF_ * dimT_;
    const int pad = nFft_ / 2;
    const float invScale = 1.0f / static_cast<float>(nFft_);

    leftAccum_.assign(numFrames, 0.0f);
    rightAccum_.assign(numFrames, 0.0f);
    normBuf_.assign(numFrames, 0.0f);

    for (int t = 0; t < dimT_; ++t) {
        const int start = t * hopSize_ - pad;
        for (int i = 0; i < nFft_; ++i) {
            const int idx = start + i;
            if (idx >= 0 && idx < numFrames) {
                normBuf_[idx] += window_[i] * window_[i];
            }
        }
    }

    for (int ch = 0; ch < 2; ++ch) {
        const float *realPlane = inTensor + (ch * 2) * plane;
        const float *imagPlane = inTensor + (ch * 2 + 1) * plane;
        float *accum = (ch == 0) ? leftAccum_.data() : rightAccum_.data();

        for (int t = 0; t < dimT_; ++t) {
            std::fill(freqBuf_.begin(), freqBuf_.end(), kiss_fft_cpx{0.0f, 0.0f});
            for (int f = 0; f < dimF_; ++f) {
                const int inIdx = f * dimT_ + t;
                freqBuf_[f].r = realPlane[inIdx];
                freqBuf_[f].i = imagPlane[inIdx];
            }
            freqBuf_[0].i = 0.0f;
            if (nFft_ % 2 == 0) freqBuf_[nBins_ - 1].i = 0.0f;

            kiss_fftri(invCfg_, freqBuf_.data(), timeBuf_.data());

            const int start = t * hopSize_ - pad;
            for (int i = 0; i < nFft_; ++i) {
                const int idx = start + i;
                if (idx >= 0 && idx < numFrames) {
                    accum[idx] += timeBuf_[i] * invScale * window_[i];
                }
            }
        }
    }

    for (int i = 0; i < numFrames; ++i) {
        const float denom = normBuf_[i] > 1e-6f ? normBuf_[i] : 1.0f;
        outInterleavedPcm[i * 2] = std::clamp(leftAccum_[i] / denom, -1.0f, 1.0f);
        outInterleavedPcm[i * 2 + 1] = std::clamp(rightAccum_[i] / denom, -1.0f, 1.0f);
    }
}
