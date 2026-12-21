#include "kiss_fftr.h"

struct kiss_fftr_state {
    kiss_fft_cfg substate;
    kiss_fft_cpx *tmpbuf;
    kiss_fft_cpx *super_twiddles;
};

kiss_fftr_cfg kiss_fftr_alloc(int nfft, int inverse_fft, void *mem, size_t *lenmem) {
    if (nfft & 1) return NULL;
    const int ncfft = nfft / 2;
    size_t subsize = 0;
    kiss_fft_alloc(ncfft, inverse_fft, NULL, &subsize);
    const size_t memneeded = sizeof(struct kiss_fftr_state) + subsize
        + sizeof(kiss_fft_cpx) * (ncfft * 3 / 2);

    if (lenmem == NULL) mem = malloc(memneeded);
    else { if (*lenmem < memneeded) mem = NULL; *lenmem = memneeded; }
    if (!mem) return NULL;

    kiss_fftr_cfg st = (kiss_fftr_cfg)mem;
    char *ptr = (char *)(st + 1);
    st->substate = kiss_fft_alloc(ncfft, inverse_fft, ptr, &subsize);
    ptr += subsize;
    st->tmpbuf = (kiss_fft_cpx *)ptr;
    st->super_twiddles = st->tmpbuf + ncfft;

    for (int i = 0; i < ncfft / 2; ++i) {
        double phase = -M_PI * ((double)(i + 1) / ncfft + 0.5);
        if (inverse_fft) phase = -phase;
        st->super_twiddles[i].r = (float)cos(phase);
        st->super_twiddles[i].i = (float)sin(phase);
    }
    return st;
}

void kiss_fftr(kiss_fftr_cfg st, const kiss_fft_scalar *timedata, kiss_fft_cpx *freqdata) {
    const int ncfft = kiss_fft_nfft(st->substate);
    kiss_fft(st->substate, (const kiss_fft_cpx *)timedata, st->tmpbuf);

    kiss_fft_cpx tdc = st->tmpbuf[0];
    freqdata[0].r = tdc.r + tdc.i;
    freqdata[0].i = 0;
    freqdata[ncfft].r = tdc.r - tdc.i;
    freqdata[ncfft].i = 0;

    for (int k = 1; k <= ncfft / 2; ++k) {
        kiss_fft_cpx fpk = st->tmpbuf[k];
        kiss_fft_cpx fpnk = { st->tmpbuf[ncfft - k].r, -st->tmpbuf[ncfft - k].i };
        kiss_fft_cpx f1k = { fpk.r + fpnk.r, fpk.i + fpnk.i };
        kiss_fft_cpx f2k = { fpk.r - fpnk.r, fpk.i - fpnk.i };
        kiss_fft_cpx tw = {
            f2k.r * st->super_twiddles[k - 1].r - f2k.i * st->super_twiddles[k - 1].i,
            f2k.r * st->super_twiddles[k - 1].i + f2k.i * st->super_twiddles[k - 1].r
        };
        freqdata[k].r = 0.5f * (f1k.r + tw.r);
        freqdata[k].i = 0.5f * (f1k.i + tw.i);
        freqdata[ncfft - k].r = 0.5f * (f1k.r - tw.r);
        freqdata[ncfft - k].i = 0.5f * (tw.i - f1k.i);
    }
}

void kiss_fftri(kiss_fftr_cfg st, const kiss_fft_cpx *freqdata, kiss_fft_scalar *timedata) {
    const int ncfft = kiss_fft_nfft(st->substate);
    st->tmpbuf[0].r = freqdata[0].r + freqdata[ncfft].r;
    st->tmpbuf[0].i = freqdata[0].r - freqdata[ncfft].r;

    for (int k = 1; k <= ncfft / 2; ++k) {
        kiss_fft_cpx fk = freqdata[k];
        kiss_fft_cpx fnkc = { freqdata[ncfft - k].r, -freqdata[ncfft - k].i };
        kiss_fft_cpx fek = { fk.r + fnkc.r, fk.i + fnkc.i };
        kiss_fft_cpx tmp = { fk.r - fnkc.r, fk.i - fnkc.i };
        kiss_fft_cpx fok = {
            tmp.r * st->super_twiddles[k - 1].r - tmp.i * st->super_twiddles[k - 1].i,
            tmp.r * st->super_twiddles[k - 1].i + tmp.i * st->super_twiddles[k - 1].r
        };
        st->tmpbuf[k].r = fek.r + fok.r;
        st->tmpbuf[k].i = fek.i + fok.i;
        st->tmpbuf[ncfft - k].r = fek.r - fok.r;
        st->tmpbuf[ncfft - k].i = fok.i - fek.i;
    }
    kiss_fft(st->substate, st->tmpbuf, (kiss_fft_cpx *)timedata);
}
