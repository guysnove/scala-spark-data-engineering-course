import importlib.util, os, re, sys
_here = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, _here)
CHAPTER = {"num": 26, "title": "Azure Databricks, ADLS Gen2, and Enterprise Cloud Data Platforms",
           "file": "Chapter_26_Azure_Databricks_ADLS_Gen2_and_Enterprise_Cloud_Data_Platforms.mp4"}
SCENES = []
for _p in sorted((f[:-3] for f in os.listdir(_here) if re.match(r"part\d+\.py$", f)), key=lambda s: int(s[4:])):
    _s = importlib.util.spec_from_file_location(_p, os.path.join(_here, _p + ".py")); _m = importlib.util.module_from_spec(_s); _s.loader.exec_module(_m)
    SCENES += _m.SCENES
