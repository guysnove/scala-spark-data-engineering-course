import importlib.util, os, re, sys
_here = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, _here)
CHAPTER = {"num": 29, "title": "Data Observability, Reliability, Cost, and Production Operations",
           "file": "Chapter_29_Data_Observability_Reliability_Cost_and_Production_Operations.mp4"}
SCENES = []
for _p in sorted((f[:-3] for f in os.listdir(_here) if re.match(r"part\d+\.py$", f)), key=lambda s: int(s[4:])):
    _s = importlib.util.spec_from_file_location(_p, os.path.join(_here, _p + ".py")); _m = importlib.util.module_from_spec(_s); _s.loader.exec_module(_m)
    SCENES += _m.SCENES
