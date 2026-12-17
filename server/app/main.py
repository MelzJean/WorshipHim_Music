import asyncio
import logging
import os
import re
import shutil
import subprocess
import uuid
from pathlib import Path
from typing import Optional

from audio_separator.separator import Separator
from fastapi import FastAPI, File, Form, Header, HTTPException, UploadFile
from fastapi.responses import FileResponse

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
logger = logging.getLogger("minus-one-server")

CACHE_DIR = Path(os.getenv("CACHE_DIR", "/app/cache"))
MODEL_DIR = Path(os.getenv("MODEL_DIR", "/app/models"))
TMP_DIR = Path(os.getenv("TMP_DIR", "/app/tmp"))
SEPARATOR_MODEL = os.getenv("SEPARATOR_MODEL", "UVR-MDX-NET-Inst_HQ_3.onnx")
API_KEY = os.getenv("API_KEY", "").strip()
MAX_CACHE_MB = int(os.getenv("MAX_CACHE_MB", "4096"))
MAX_CONCURRENT_JOBS = int(os.getenv("MAX_CONCURRENT_JOBS", "2"))

for directory in (CACHE_DIR, MODEL_DIR, TMP_DIR):
    directory.mkdir(parents=True, exist_ok=True)

app = FastAPI(title="WorshipHim AI Minus-One Server", version="1.0.0")
job_semaphore = asyncio.Semaphore(MAX_CONCURRENT_JOBS)
track_locks: dict[str, asyncio.Lock] = {}
track_locks_guard = asyncio.Lock()


def sanitize_track_id(track_id: str) -> str:
    cleaned = re.sub(r"[^A-Za-z0-9_.-]", "_", track_id.strip())
    if not cleaned:
        raise HTTPException(status_code=400, detail="Invalid track_id")
    return cleaned[:120]


def verify_api_key(x_api_key: Optional[str]) -> None:
    if API_KEY and (x_api_key or "").strip() != API_KEY:
        raise HTTPException(status_code=401, detail="Unauthorized: invalid X-API-Key")


async def get_track_lock(safe_id: str) -> asyncio.Lock:
    async with track_locks_guard:
        lock = track_locks.get(safe_id)
        if lock is None:
            lock = asyncio.Lock()
            track_locks[safe_id] = lock
        return lock


def enforce_cache_limit() -> None:
    max_bytes = MAX_CACHE_MB * 1024 * 1024
    files = sorted(CACHE_DIR.glob("*.m4a"), key=lambda p: p.stat().st_mtime)
    total = sum(f.stat().st_size for f in files)
    while total > max_bytes and files:
        oldest = files.pop(0)
        size = oldest.stat().st_size
        oldest.unlink(missing_ok=True)
        total -= size
        logger.info("Evicted cached instrumental: %s", oldest.name)


def run_separation(input_path: Path, work_dir: Path, output_m4a: Path) -> None:
    separator = Separator(
        output_dir=str(work_dir),
        model_file_dir=str(MODEL_DIR),
        output_format="WAV",
        output_single_stem="Instrumental",
    )
    separator.load_model(model_filename=SEPARATOR_MODEL)
    output_files = separator.separate(str(input_path))
    if not output_files:
        raise RuntimeError("audio-separator produced no output files")

    stem_path = Path(output_files[0])
    if not stem_path.is_absolute():
        stem_path = work_dir / stem_path
    if not stem_path.exists():
        raise RuntimeError(f"Expected stem file missing: {stem_path}")

    tmp_m4a = work_dir / "instrumental.m4a"
    subprocess.run(
        [
            "ffmpeg", "-y", "-i", str(stem_path),
            "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart",
            str(tmp_m4a),
        ],
        check=True,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
    )
    shutil.move(str(tmp_m4a), str(output_m4a))
    enforce_cache_limit()


@app.get("/health")
def health() -> dict:
    cached_count = len(list(CACHE_DIR.glob("*.m4a")))
    return {"status": "ok", "model": SEPARATOR_MODEL, "cached_tracks": cached_count}


@app.get("/api/v1/minus-one/{track_id}")
def get_cached_minus_one(track_id: str, x_api_key: Optional[str] = Header(default=None)):
    verify_api_key(x_api_key)
    safe_id = sanitize_track_id(track_id)
    cached = CACHE_DIR / f"{safe_id}.m4a"
    if not cached.exists():
        raise HTTPException(status_code=404, detail="Instrumental not cached")
    cached.touch(exist_ok=True)
    return FileResponse(cached, media_type="audio/mp4", filename=f"{safe_id}-minus-one.m4a")


@app.post("/api/v1/minus-one/separate")
async def separate_minus_one(
    track_id: str = Form(...),
    file: UploadFile = File(...),
    x_api_key: Optional[str] = Header(default=None),
):
    verify_api_key(x_api_key)
    safe_id = sanitize_track_id(track_id)
    cached = CACHE_DIR / f"{safe_id}.m4a"
    if cached.exists():
        cached.touch(exist_ok=True)
        return FileResponse(cached, media_type="audio/mp4", filename=f"{safe_id}-minus-one.m4a")

    lock = await get_track_lock(safe_id)
    async with lock:
        if cached.exists():
            return FileResponse(cached, media_type="audio/mp4", filename=f"{safe_id}-minus-one.m4a")

        work_dir = TMP_DIR / f"{safe_id}-{uuid.uuid4().hex[:8]}"
        work_dir.mkdir(parents=True, exist_ok=True)
        ext = Path(file.filename or "audio.m4a").suffix or ".m4a"
        input_path = work_dir / f"input{ext}"
        try:
            with input_path.open("wb") as out:
                while chunk := await file.read(1024 * 1024):
                    out.write(chunk)
            if input_path.stat().st_size == 0:
                raise HTTPException(status_code=400, detail="Uploaded audio file is empty")

            async with job_semaphore:
                logger.info("Separating vocals for track_id=%s using %s", safe_id, SEPARATOR_MODEL)
                await asyncio.to_thread(run_separation, input_path, work_dir, cached)
        except HTTPException:
            raise
        except Exception as exc:
            logger.exception("Separation failed for %s", safe_id)
            raise HTTPException(status_code=500, detail=f"Separation failed: {exc}") from exc
        finally:
            shutil.rmtree(work_dir, ignore_errors=True)

    return FileResponse(cached, media_type="audio/mp4", filename=f"{safe_id}-minus-one.m4a")
