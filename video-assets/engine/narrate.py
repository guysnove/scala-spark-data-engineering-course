"""Narration with Kokoro (open model, run locally): voice am_michael, the voice of Chapters 1-25 (identified 2026-12-04 by
speaker-embedding similarity 0.990 against Chapter 25's audio). Speed 0.88 and ~0.45 s between sentences match that audio.
Each sentence is synthesised once and cached by its text, so re-renders don't re-record unchanged lines."""
import hashlib, os, re, numpy as np, soundfile as sf
VOICE, SPEED, SR, GAP = "am_michael", 0.88, 24000, 0.45
MODEL_DIR = os.environ.get("KOKORO_DIR", "/home/claude/tts")
_k = None
def _kokoro():
    global _k
    if _k is None:
        from kokoro_onnx import Kokoro
        _k = Kokoro(f"{MODEL_DIR}/kokoro-v1.0.onnx", f"{MODEL_DIR}/voices-v1.0.bin")
    return _k

def sentences(text):
    parts = re.split(r'(?<=[.!?])\s+(?=[A-Z0-9"“‘(])', text.strip())
    return [p.strip() for p in parts if p.strip()]

def speakable(s):
    """Small pronunciation fixes; the subtitles keep the original text."""
    s = s.replace("…", "...").replace(" — ", ", ").replace("—", ", ")
    return s

def sentence_audio(s, cache):
    h = hashlib.sha1(f"{VOICE}|{SPEED}|{s}".encode()).hexdigest()[:16]; f = os.path.join(cache, h + ".wav")
    if not os.path.exists(f):
        a, sr = _kokoro().create(speakable(s), voice=VOICE, speed=SPEED, lang="en-us")
        assert sr == SR; sf.write(f, a, SR)
    a, _ = sf.read(f, dtype="float32"); return a

def step_audio(text, cache, tail=0.5):
    """Returns (audio, [(sentence, start_s, end_s), ...]) for one step's narration."""
    os.makedirs(cache, exist_ok=True)
    out, cues, t = [], [], 0.0
    for i, s in enumerate(sentences(text)):
        a = sentence_audio(s, cache)
        if i: out.append(np.zeros(int(GAP * SR), np.float32)); t += GAP
        cues.append((s, t, t + len(a) / SR)); out.append(a); t += len(a) / SR
    out.append(np.zeros(int(tail * SR), np.float32))
    return np.concatenate(out) if out else np.zeros(int(SR), np.float32), cues
