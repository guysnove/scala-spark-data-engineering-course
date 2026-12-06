"""Scene helpers for Chapter 28 (same scene API as Chapters 1-25)."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__))
RUNS = json.load(open(os.path.join(HERE, "shots", "runs.json"))) if os.path.exists(os.path.join(HERE, "shots", "runs.json")) else {"sh": {}}
BOXES = json.load(open(os.path.join(HERE, "shots", "boxes.json"))) if os.path.exists(os.path.join(HERE, "shots", "boxes.json")) else {}
OUTLAB = "Real output · Azure East US 2 · Databricks Runtime 18 LTS (Spark 4.1.0, Scala 2.13.16, JDK 21)"
LOCLAB = "Real output · local · sbt · Spark 4.1.0 (local) · Scala 2.13.16 · Java 21"
RECLAB = "Real output, recorded when it ran · Azure Databricks · Runtime 18 LTS"
SQLLAB = "Real output · Azure Databricks SQL warehouse (serverless) · Unity Catalog · claims_prod"

def SH(key): return RUNS["sh"][key]["out"]

def vs(section, title, shots, steps, boxes, label=None):
    """A real VS Code screenshot with callout boxes. boxes: {step_id: (box_key_from_capture, label)}."""
    img = os.path.join(HERE, "shots", shots["s1"] + ".png")
    bx = {k: (*BOXES[key], lab) for k, (key, lab) in boxes.items()} if all(key in BOXES for key, _ in boxes.values()) else {}
    return {"type": "vs", "section": section, "title": title, "img": img, "boxes": bx, "steps": steps}

def term(section, title, runkey, steps, label=None, cmd=None, width=96, rng=None):
    r = RUNS["sh"][runkey]; out = r["out"].split("\n")
    if rng:
        a, b = rng; part = out[a:b]
        if a: part = ["…"] + part
        if b is not None and b < len(out): part = part + ["…"]
        out = part
    lab = label or (RECLAB if r.get("recorded") else OUTLAB)
    return {"type": "term", "section": section, "title": title, "cmd": cmd or r["cmd"], "out": "\n".join(out), "label": lab, "width": width, "steps": steps}

def qz(n, q, opts, ans, expl, ask, reveal, total=8):
    return {"type": "quiz", "section": "Knowledge check", "title": "", "n": n, "total": total, "q": q, "opts": opts, "ans": ans, "expl": expl,
            "steps": [{"say": ask}, {"say": reveal, "show": ["ans", "ex"]}]}
GHLAB = "Real record · GitHub Actions run on github.com (status from GitHub's API; log written by the run to the log volume)"
EVLAB = "Real event, recorded when it happened (6 Dec 2026)"
