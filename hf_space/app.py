import glob
import os
import re
import shutil
import subprocess
import sys
import tempfile
import threading
import time
import gradio as gr
import spaces
from huggingface_hub import HfApi, hf_hub_download

MODEL_NAME = "model_bs_roformer_ep_317_sdr_12.9755.ckpt"
DATASET_REPO = "Melz97/worshiphim-stems"
MODEL_DIR = "/tmp/wh_models"
OUT_PREFIX = "wh_out_"
os.makedirs(MODEL_DIR, exist_ok=True)

# Pre-download weights once in a separate CPU-only subprocess so the main process never touches CUDA.
if not os.path.exists(os.path.join(MODEL_DIR, MODEL_NAME)):
    subprocess.run(
        [
            sys.executable, "-c",
            f"from audio_separator.separator import Separator; "
            f"Separator(model_file_dir={MODEL_DIR!r}).load_model(model_filename={MODEL_NAME!r})"
        ],
        env={**os.environ, "CUDA_VISIBLE_DEVICES": ""},
        check=True,
    )


def _extract_track_key(audio_path: str):
    m = re.match(r"^(yt-[A-Za-z0-9_-]{6,20})\b", os.path.basename(audio_path))
    return m.group(1) if m else None


def _cleanup_old_outputs(max_age_sec: int = 1800):
    now = time.time()
    pattern = os.path.join(tempfile.gettempdir(), f"{OUT_PREFIX}*")
    for path in glob.glob(pattern):
        try:
            if os.path.isdir(path) and (now - os.path.getmtime(path)) > max_age_sec:
                shutil.rmtree(path, ignore_errors=True)
        except Exception:
            pass


def _upload_to_shared_dataset(local_flac: str, track_key: str):
    token = os.environ.get("HF_CACHE_TOKEN", "").strip()
    if not token or not track_key:
        _cleanup_old_outputs()
        return
    try:
        HfApi(token=token).upload_file(
            path_or_fileobj=local_flac,
            path_in_repo=f"stems/{track_key}.flac",
            repo_id=DATASET_REPO,
            repo_type="dataset",
            commit_message=f"Cache Minus-One stem {track_key}",
        )
        print(f"[SharedCache] Uploaded stems/{track_key}.flac to {DATASET_REPO}")
    except Exception as exc:
        print(f"[SharedCache] Upload skipped for {track_key}: {exc}")
    finally:
        _cleanup_old_outputs()


def _estimate_gpu_duration(wav_in: str, wav_out_dir: str) -> int:
    # Tighter reservation matched to H200 batch_size=8 + TF32 speed so users aren't
    # blocked prematurely when ~20-35s of daily ZeroGPU quota remain.
    song_sec = os.path.getsize(wav_in) / (44100 * 2 * 4) if os.path.exists(wav_in) else 240
    return min(max(18, int(6 + song_sec / 14)), 48)


@spaces.GPU(duration=_estimate_gpu_duration)
def _run_gpu_separation(wav_in: str, wav_out_dir: str) -> str:
    import torch
    from audio_separator.separator import Separator

    if torch.cuda.is_available():
        torch.backends.cuda.matmul.allow_tf32 = True
        torch.backends.cudnn.allow_tf32 = True
        torch.backends.cudnn.benchmark = True

    sep = Separator(
        model_file_dir=MODEL_DIR,
        output_dir=wav_out_dir,
        output_format="WAV",
        output_single_stem="Instrumental",
        normalization_threshold=0.9,
        use_autocast=True,
        mdxc_params={
            "segment_size": 256,
            "override_model_segment_size": False,
            "batch_size": 8,
            "overlap": 2,
            "pitch_shift": 0,
        },
    )
    sep.load_model(model_filename=MODEL_NAME)
    outputs = sep.separate(wav_in)
    if not outputs:
        raise RuntimeError("No instrumental stem generated")

    out_path = outputs[0]
    return out_path if os.path.isabs(out_path) else os.path.join(wav_out_dir, out_path)


def separate_audio(audio_path: str):
    if not audio_path:
        return None

    track_key = _extract_track_key(audio_path)
    if track_key:
        try:
            cached = hf_hub_download(
                repo_id=DATASET_REPO,
                repo_type="dataset",
                filename=f"stems/{track_key}.flac",
            )
            if cached and os.path.isfile(cached):
                print(f"[SharedCache] Serving cached stems/{track_key}.flac (0 GPU)")
                return cached
        except Exception:
            pass

    with tempfile.TemporaryDirectory() as tmpdir:
        wav_in = os.path.join(tmpdir, "input.wav")
        decode = subprocess.run(
            [
                "ffmpeg", "-y", "-i", audio_path,
                "-vn", "-sn", "-dn",
                "-ar", "44100", "-ac", "2",
                "-c:a", "pcm_f32le",
                wav_in,
            ],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.PIPE,
            text=True,
        )
        if decode.returncode != 0:
            raise RuntimeError(f"ffmpeg decode failed: {decode.stderr[-300:]}")

        raw_stem_wav = _run_gpu_separation(wav_in, tmpdir)

        out_dir = tempfile.mkdtemp(prefix=OUT_PREFIX)
        final_flac = os.path.join(out_dir, "instrumental.flac")
        encode = subprocess.run(
            [
                "ffmpeg", "-y", "-i", raw_stem_wav,
                "-af", "dynaudnorm=f=500:g=31:p=0.90:m=1.8",
                "-c:a", "flac", "-sample_fmt", "s16", "-compression_level", "8",
                final_flac,
            ],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.PIPE,
            text=True,
        )
        if encode.returncode != 0:
            raise RuntimeError(f"ffmpeg FLAC encode failed: {encode.stderr[-300:]}")

        if track_key:
            threading.Thread(
                target=_upload_to_shared_dataset,
                args=(final_flac, track_key),
                daemon=True,
            ).start()
        else:
            _cleanup_old_outputs()

        return final_flac


demo = gr.Interface(
    fn=separate_audio,
    inputs=gr.Audio(type="filepath", label="Input Song"),
    outputs=gr.Audio(type="filepath", label="Instrumental (Minus-One)"),
    title="WorshipHim Minus-One",
    api_name="separate",
)

if __name__ == "__main__":
    demo.launch()
