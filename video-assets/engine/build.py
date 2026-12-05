"""Builds a chapter video: python3 build.py <chapter_dir> stills|full
  stills: one PNG per step into <chapter_dir>/build/stills (to check layout)
  full:   narration + frames + MP4 (1920x1080, 30 fps, H.264 + AAC 24 kHz mono) with chapter markers, and the SRT.
The chapter's script.py defines CHAPTER = {"num", "title", "file"} and SCENES (see slides.py for scene types)."""
import importlib.util, json, os, re, shutil, subprocess, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import slides, narrate

FPS, FADE = 30, 0.5

def load(chdir):
    spec = importlib.util.spec_from_file_location("script", os.path.join(chdir, "script.py")); m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
    return m.CHAPTER, m.SCENES

def parts_of(scenes):
    """Part numbers: one part per run of consecutive scenes with the same section (as in Chapters 1-25)."""
    out, n, prev = [], 0, None
    for sc in scenes:
        if sc.get("section") != prev: n += 1; prev = sc.get("section")
        out.append(n)
    return out, n

def render_steps(chdir, ch, scenes, outdir, only_last=False):
    """For each step: two PNGs, before (previous state) and after (new elements revealed). Returns [(before, after)] per step."""
    from playwright.sync_api import sync_playwright
    os.makedirs(outdir, exist_ok=True)
    parts, nparts = parts_of(scenes); res = []
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={"width": 1920, "height": 1080})
        for si, sc in enumerate(scenes):
            meta = {"num": ch["num"], "title": ch["title"], "part": parts[si], "parts": nparts}
            pg.set_content(slides.scene_html(sc, meta)); pg.evaluate("document.fonts.ready"); pg.wait_for_timeout(60)
            pg.evaluate(slides.FIT_JS)
            revealed_later = {i for st in sc["steps"] for i in st.get("show", [])}
            ids = pg.evaluate("[...new Set([...document.querySelectorAll('[data-id]')].map(e => e.dataset.id))]")
            hidden = [i for i in ids if i in revealed_later]
            def state(shown):
                pg.evaluate("""([hide, quizOk]) => {
                    for (const e of document.querySelectorAll('[data-id]')) e.classList.toggle('hid', hide.includes(e.dataset.id) && !(e.dataset.id === 'ans'));
                    for (const e of document.querySelectorAll('[data-id=ans]')) e.classList.toggle('ok', quizOk);
                    for (const e of document.querySelectorAll('.opt')) if (e.dataset.id !== 'ans') e.classList.remove('ok');
                }""", [[i for i in hidden if i not in shown], "ans" in shown])
            shown = set()
            prev = os.path.join(outdir, f"s{si:03d}_base.png"); state(shown); pg.screenshot(path=prev)
            for k, st in enumerate(sc["steps"]):
                shown |= set(st.get("show", []))
                cur = os.path.join(outdir, f"s{si:03d}_{k:02d}.png"); state(shown); pg.screenshot(path=cur)
                res.append({"scene": si, "step": k, "before": prev, "after": cur, "say": st["say"], "section": sc.get("section", ""), "part": parts[si]})
                prev = cur
        b.close()
    return res

def srt_time(t):
    h, r = divmod(t, 3600); m, s = divmod(r, 60); return f"{int(h):02d}:{int(m):02d}:{int(s):02d},{int(round((s - int(s)) * 1000)):03d}"

def wrap_cues(sentence, t0, t1, width=42):
    """Splits a sentence into subtitle cues of at most two lines, timed in proportion to their length."""
    words, lines, cur = sentence.split(), [], ""
    for w in words:
        if cur and len(cur) + 1 + len(w) > width: lines.append(cur); cur = w
        else: cur = (cur + " " + w).strip()
    if cur: lines.append(cur)
    chunks = ["\n".join(lines[i:i + 2]) for i in range(0, len(lines), 2)]
    total = sum(len(c) for c in chunks) or 1; out, t = [], t0
    for c in chunks:
        d = (t1 - t0) * len(c) / total; out.append((t, t + d, c)); t += d
    return out

def full(chdir):
    chdir = os.path.abspath(chdir); ch, scenes = load(chdir); bdir = os.path.join(chdir, "build"); fr = os.path.join(bdir, "frames"); os.makedirs(fr, exist_ok=True)
    steps = render_steps(chdir, ch, scenes, os.path.join(bdir, "stills"))
    cache = os.path.join(os.environ.get("NARRATION_CACHE", "/home/claude/narration-cache"))
    audio, cues, chapters, concat = [], [], [], []
    LEAD = 0.8; t = LEAD; audio.append(np.zeros(int(LEAD * narrate.SR), np.float32))
    last_part = None; nfade = int(FADE * FPS)
    for i, st in enumerate(steps):
        a, sc = narrate.step_audio(st["say"], cache); dur = len(a) / narrate.SR
        if i == 0: dur += LEAD
        if st["part"] != last_part: chapters.append((t - (LEAD if i == 0 else 0), st["section"])); last_part = st["part"]
        for s, s0, s1 in sc: cues += wrap_cues(s, t + s0, t + s1)
        audio.append(a)
        # frames: a fade from before -> after, then hold
        A = np.asarray(Image.open(st["before"]).convert("RGB"), np.float32); B = np.asarray(Image.open(st["after"]).convert("RGB"), np.float32)
        same = np.abs(A - B).mean() < 0.01
        if not same:
            for k in range(1, nfade + 1):
                x = k / nfade; x = x * x * (3 - 2 * x)
                f = os.path.join(fr, f"f{i:04d}_{k:02d}.png"); Image.fromarray((A * (1 - x) + B * x).astype(np.uint8)).save(f, compress_level=1)   # PNG like the stills: the concat demuxer needs one image format
                concat.append((f, 1 / FPS))
        hold = dur - (0 if same else nfade / FPS)
        concat.append((st["after"], max(hold, 1 / FPS)))
        t += len(a) / narrate.SR + (LEAD if i == 0 else 0)
    total = t
    import soundfile as sf
    wav = os.path.join(bdir, "narration.wav"); sf.write(wav, np.concatenate(audio), narrate.SR)
    lst = os.path.join(bdir, "frames.txt")
    with open(lst, "w") as f:
        for p, d in concat: f.write(f"file '{p}'\nduration {d:.6f}\n")
        f.write(f"file '{concat[-1][0]}'\n")
    meta = os.path.join(bdir, "chapters.txt")
    with open(meta, "w") as f:
        f.write(f";FFMETADATA1\ntitle=Chapter {ch['num']}: {ch['title']}\n")
        for k, (s, name) in enumerate(chapters):
            e = chapters[k + 1][0] if k + 1 < len(chapters) else total
            f.write(f"[CHAPTER]\nTIMEBASE=1/1000\nSTART={int(s * 1000)}\nEND={int(e * 1000)}\ntitle={name}\n")
    out = os.path.join(chdir, ch["file"])
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", lst, "-i", wav, "-i", meta, "-map", "0:v", "-map", "1:a",
                    "-map_metadata", "2", "-map_chapters", "2", "-vf", f"fps={FPS},format=yuv420p", "-c:v", "libx264", "-preset", "veryfast", "-crf", "20",
                    "-tune", "stillimage", "-c:a", "aac", "-b:a", "96k", "-ac", "1", "-ar", str(narrate.SR), "-movflags", "+faststart", "-shortest", out], check=True)
    with open(out[:-4] + ".srt", "w") as f:
        for n, (a, b, c) in enumerate(cues, 1): f.write(f"{n}\n{srt_time(a)} --> {srt_time(b)}\n{c}\n\n")
    print(f"{out}: {total / 60:.1f} min, {len(chapters)} chapter markers, {len(steps)} steps, {len(cues)} subtitle cues")

def stills(chdir):
    ch, scenes = load(chdir); out = os.path.join(chdir, "build", "stills"); shutil.rmtree(out, ignore_errors=True)
    st = render_steps(chdir, ch, scenes, out); print(f"{len(st)} steps rendered to {out}")

if __name__ == "__main__":
    {"stills": stills, "full": full}[sys.argv[2]](sys.argv[1])
