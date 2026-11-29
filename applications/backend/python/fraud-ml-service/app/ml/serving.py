"""Governed model loading with bounded cache and artifact-path confinement."""
from __future__ import annotations
from collections import OrderedDict
from pathlib import Path
import os
import threading
from .model import load_model, predict

_ARTIFACT_ROOT = Path(os.getenv("FRAUD_ARTIFACT_ROOT", str(Path(__file__).resolve().parents[2] / "artifacts"))).resolve()
_CACHE_SIZE = max(1, int(os.getenv("FRAUD_MODEL_CACHE_SIZE", "4")))
_cache: OrderedDict[str, tuple[int, dict]] = OrderedDict()
_lock = threading.RLock()

def resolve_artifact(path: str) -> Path:
    candidate = Path(path)
    if not candidate.is_absolute():
        candidate = _ARTIFACT_ROOT / candidate
    resolved = candidate.resolve()
    if not resolved.is_relative_to(_ARTIFACT_ROOT):
        raise ValueError("model artifact must be inside the configured artifact root")
    if not resolved.is_file():
        raise FileNotFoundError("model artifact does not exist")
    return resolved

def get_bundle(version: str, path: str) -> dict:
    artifact = resolve_artifact(path)
    mtime = artifact.stat().st_mtime_ns
    key = f"{version}:{artifact}"
    with _lock:
        cached = _cache.get(key)
        if cached and cached[0] == mtime:
            _cache.move_to_end(key)
            return cached[1]
        bundle = load_model(artifact)
        # Governance metadata is authoritative for the served version.
        bundle = dict(bundle)
        bundle["model_version"] = version
        _cache[key] = (mtime, bundle)
        _cache.move_to_end(key)
        while len(_cache) > _CACHE_SIZE:
            _cache.popitem(last=False)
        return bundle

def score(version: str, path: str, record: dict) -> dict:
    return predict(record, get_bundle(version, path))

def clear_cache() -> None:
    with _lock:
        _cache.clear()
