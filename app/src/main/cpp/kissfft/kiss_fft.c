#include "kiss_fft.h"
#include <string.h>

#define MAXFACTORS 32

struct kiss_fft_state {
    int nfft;
    int inverse;
    int factors[2 * MAXFACTORS];
    kiss_fft_cpx twiddles[1];
};

static inline void kf_add(kiss_fft_cpx *res, kiss_fft_cpx a, kiss_fft_cpx b) {
    res->r = a.r + b.r;
    res->i = a.i + b.i;
}

static inline void kf_sub(kiss_fft_cpx *res, kiss_fft_cpx a, kiss_fft_cpx b) {
    res->r = a.r - b.r;
    res->i = a.i - b.i;
}

static inline void kf_mul(kiss_fft_cpx *res, kiss_fft_cpx a, kiss_fft_cpx b) {
    res->r = a.r * b.r - a.i * b.i;
    res->i = a.r * b.i + a.i * b.r;
}

static void kf_bfly2(kiss_fft_cpx *Fout, size_t fstride, kiss_fft_cfg st, int m) {
    kiss_fft_cpx *Fout2 = Fout + m;
    kiss_fft_cpx *tw1 = st->twiddles;
    for (int i = 0; i < m; ++i) {
        kiss_fft_cpx t;
        kf_mul(&t, *Fout2, *tw1);
        tw1 += fstride;
        kf_sub(Fout2, *Fout, t);
        kf_add(Fout, *Fout, t);
        ++Fout2;
        ++Fout;
    }
}

static void kf_bfly4(kiss_fft_cpx *Fout, size_t fstride, kiss_fft_cfg st, size_t m) {
    kiss_fft_cpx *tw1 = st->twiddles, *tw2 = st->twiddles, *tw3 = st->twiddles;
    const size_t m2 = 2 * m, m3 = 3 * m;
    for (size_t i = 0; i < m; ++i) {
        kiss_fft_cpx s0, s1, s2, s3, s4, s5;
        kf_mul(&s0, Fout[m], *tw1);
        kf_mul(&s1, Fout[m2], *tw2);
        kf_mul(&s2, Fout[m3], *tw3);
        kf_sub(&s5, Fout[0], s1);
        kf_add(&Fout[0], Fout[0], s1);
        kf_add(&s3, s0, s2);
        kf_sub(&s4, s0, s2);
        kf_sub(&Fout[m2], Fout[0], s3);
        tw1 += fstride; tw2 += fstride * 2; tw3 += fstride * 3;
        kf_add(&Fout[0], Fout[0], s3);
        if (st->inverse) {
            Fout[m].r = s5.r - s4.i;  Fout[m].i = s5.i + s4.r;
            Fout[m3].r = s5.r + s4.i; Fout[m3].i = s5.i - s4.r;
        } else {
            Fout[m].r = s5.r + s4.i;  Fout[m].i = s5.i - s4.r;
            Fout[m3].r = s5.r - s4.i; Fout[m3].i = s5.i + s4.r;
        }
        ++Fout;
    }
}

static void kf_bfly3(kiss_fft_cpx *Fout, size_t fstride, kiss_fft_cfg st, size_t m) {
    const size_t m2 = 2 * m;
    kiss_fft_cpx *tw1 = st->twiddles, *tw2 = st->twiddles;
    const kiss_fft_cpx epi3 = st->twiddles[fstride * m];
    for (size_t i = 0; i < m; ++i) {
        kiss_fft_cpx s0, s1, s2, s3;
        kf_mul(&s1, Fout[m], *tw1);
        kf_mul(&s2, Fout[m2], *tw2);
        kf_add(&s3, s1, s2);
        kf_sub(&s0, s1, s2);
        tw1 += fstride; tw2 += fstride * 2;
        Fout[m].r = Fout[0].r - 0.5f * s3.r;
        Fout[m].i = Fout[0].i - 0.5f * s3.i;
        s0.r *= epi3.i; s0.i *= epi3.i;
        kf_add(&Fout[0], Fout[0], s3);
        Fout[m2].r = Fout[m].r + s0.i;
        Fout[m2].i = Fout[m].i - s0.r;
        Fout[m].r -= s0.i;
        Fout[m].i += s0.r;
        ++Fout;
    }
}

static void kf_bfly5(kiss_fft_cpx *Fout, size_t fstride, kiss_fft_cfg st, int m) {
    kiss_fft_cpx *Fout0 = Fout, *Fout1 = Fout0 + m, *Fout2 = Fout0 + 2 * m;
    kiss_fft_cpx *Fout3 = Fout0 + 3 * m, *Fout4 = Fout0 + 4 * m;
    kiss_fft_cpx *tw = st->twiddles;
    const kiss_fft_cpx ya = tw[fstride * m], yb = tw[fstride * 2 * m];
    for (int u = 0; u < m; ++u) {
        kiss_fft_cpx s0 = Fout0[u], s1, s2, s3, s4, s5, s6, s7, s8, s9, s10, s11, s12;
        kf_mul(&s1, Fout1[u], tw[u * fstride]);
        kf_mul(&s2, Fout2[u], tw[2 * u * fstride]);
        kf_mul(&s3, Fout3[u], tw[3 * u * fstride]);
        kf_mul(&s4, Fout4[u], tw[4 * u * fstride]);
        kf_add(&s7, s1, s4); kf_sub(&s10, s1, s4);
        kf_add(&s8, s2, s3); kf_sub(&s9, s2, s3);
        Fout0[u].r += s7.r + s8.r; Fout0[u].i += s7.i + s8.i;
        s5.r = s0.r + s7.r * ya.r + s8.r * yb.r; s5.i = s0.i + s7.i * ya.r + s8.i * yb.r;
        s6.r = s10.i * ya.i + s9.i * yb.i; s6.i = -(s10.r * ya.i + s9.r * yb.i);
        kf_sub(&Fout1[u], s5, s6); kf_add(&Fout4[u], s5, s6);
        s11.r = s0.r + s7.r * yb.r + s8.r * ya.r; s11.i = s0.i + s7.i * yb.r + s8.i * ya.r;
        s12.r = -s10.i * yb.i + s9.i * ya.i; s12.i = s10.r * yb.i - s9.r * ya.i;
        kf_add(&Fout2[u], s11, s12); kf_sub(&Fout3[u], s11, s12);
    }
}

static void kf_bfly_generic(kiss_fft_cpx *Fout, size_t fstride, kiss_fft_cfg st, int m, int p) {
    kiss_fft_cpx *scratch = (kiss_fft_cpx *)malloc(sizeof(kiss_fft_cpx) * p);
    if (!scratch) return;
    for (int u = 0; u < m; ++u) {
        int k = u;
        for (int q1 = 0; q1 < p; ++q1) { scratch[q1] = Fout[k]; k += m; }
        k = u;
        for (int q1 = 0; q1 < p; ++q1) {
            int twidx = 0;
            Fout[k] = scratch[0];
            for (int q = 1; q < p; ++q) {
                twidx += (int)(fstride * k);
                if (twidx >= st->nfft) twidx -= st->nfft;
                kiss_fft_cpx t;
                kf_mul(&t, scratch[q], st->twiddles[twidx]);
                kf_add(&Fout[k], Fout[k], t);
            }
            k += m;
        }
    }
    free(scratch);
}

static void kf_work(kiss_fft_cpx *Fout, const kiss_fft_cpx *f, size_t fstride, int in_stride, int *factors, kiss_fft_cfg st) {
    kiss_fft_cpx *Fout_beg = Fout;
    const int p = *factors++;
    const int m = *factors++;
    kiss_fft_cpx *Fout_end = Fout + p * m;
    if (m == 1) {
        do { *Fout = *f; f += fstride * in_stride; } while (++Fout != Fout_end);
    } else {
        do { kf_work(Fout, f, fstride * p, in_stride, factors, st); f += fstride * in_stride; } while ((Fout += m) != Fout_end);
    }
    Fout = Fout_beg;
    switch (p) {
        case 2: kf_bfly2(Fout, fstride, st, m); break;
        case 3: kf_bfly3(Fout, fstride, st, m); break;
        case 4: kf_bfly4(Fout, fstride, st, m); break;
        case 5: kf_bfly5(Fout, fstride, st, m); break;
        default: kf_bfly_generic(Fout, fstride, st, m, p); break;
    }
}

static void kf_factor(int n, int *facbuf) {
    int p = 4;
    double floor_sqrt = floor(sqrt((double)n));
    do {
        while (n % p) {
            switch (p) { case 4: p = 2; break; case 2: p = 3; break; default: p += 2; break; }
            if (p > floor_sqrt) p = n;
        }
        n /= p;
        *facbuf++ = p;
        *facbuf++ = n;
    } while (n > 1);
}

kiss_fft_cfg kiss_fft_alloc(int nfft, int inverse_fft, void *mem, size_t *lenmem) {
    const size_t memneeded = sizeof(struct kiss_fft_state) + sizeof(kiss_fft_cpx) * (nfft - 1);
    if (lenmem == NULL) mem = malloc(memneeded);
    else { if (*lenmem >= memneeded) mem = mem; else mem = NULL; *lenmem = memneeded; }
    if (!mem) return NULL;
    kiss_fft_cfg st = (kiss_fft_cfg)mem;
    st->nfft = nfft;
    st->inverse = inverse_fft;
    for (int i = 0; i < nfft; ++i) {
        double phase = -2.0 * M_PI * i / nfft;
        if (inverse_fft) phase = -phase;
        st->twiddles[i].r = (float)cos(phase);
        st->twiddles[i].i = (float)sin(phase);
    }
    kf_factor(nfft, st->factors);
    return st;
}

void kiss_fft(kiss_fft_cfg cfg, const kiss_fft_cpx *fin, kiss_fft_cpx *fout) {
    if (fin == fout) {
        kiss_fft_cpx *tmp = (kiss_fft_cpx *)malloc(sizeof(kiss_fft_cpx) * cfg->nfft);
        if (!tmp) return;
        kf_work(tmp, fin, 1, 1, cfg->factors, cfg);
        memcpy(fout, tmp, sizeof(kiss_fft_cpx) * cfg->nfft);
        free(tmp);
    } else {
        kf_work(fout, fin, 1, 1, cfg->factors, cfg);
    }
}

int kiss_fft_nfft(kiss_fft_cfg cfg) { return cfg ? cfg->nfft : 0; }

void kiss_fft_free(void *cfg) { free(cfg); }
