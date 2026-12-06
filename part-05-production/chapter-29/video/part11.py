from common import *

SK = "Case study: missing COVID-19 cases, 2020"

SCENES = [
{"type": "statement", "section": SK, "title": "Case study: Public Health England, October 2020",
 "text": "15,841 positive COVID-19 test results, from 25 September to 2 October 2020, were left out of England's reported daily cases.",
 "sub": "PHE's statement: a technical issue \"in the data load process that transfers COVID-19 positive lab results into reporting dashboards\". Widely reported (BBC and others): an old Excel file format (XLS, about 65,000 rows) silently cut off the rows beyond its limit.",
 "steps": [
  {"say": "A real data incident, in health care. In October twenty twenty, Public Health England announced that fifteen thousand eight hundred and forty one positive COVID nineteen test results, from the twenty fifth of September to the second of October, had been left out of England's reported daily cases.", "show": ["s"]},
  {"say": "Its statement described a technical issue in the data load process that moves positive lab results into reporting dashboards. The BBC and others reported the cause: the process used an old Excel file format, limited to about sixty five thousand rows, and rows beyond the limit were simply cut off, without an error. People still got their results; but contact tracing of their contacts was delayed.", "show": ["sub"]},
 ]},
{"type": "table", "section": SK, "title": "A silent truncation, and the checks that catch it", "cols": ["What happened", "The check that catches it"], "widths": [6.0, 6.4],
 "rows": [["rows beyond a limit were dropped, with no error", "reconciliation: rows in = rows loaded + rows rejected"],
          ["daily totals came out lower than reality", "volume: today against recent days"],
          ["found by people, days later", "a monitor that runs after every load"],
          ["a spreadsheet in the middle of the pipeline", "a load step with tests, versions, and a run log"]],
 "steps": [
  {"say": "This is the same family as our first incident: the process said it worked, and the data was wrong. Rows were dropped without an error. A reconciliation check, rows in against rows loaded plus rows rejected, fails on the very first truncated file. Our pipeline has had that since Chapter Twenty Five.", "show": ["r1"]},
  {"say": "A volume check compares today with recent days. A monitor that runs after every load finds it in seconds, not days. And replacing a hand built spreadsheet step with a tested, versioned load step removes the limit altogether. None of this is advanced. It's the discipline of this chapter, applied before the day it's needed.", "show": ["r2", "r3", "r4"]},
 ]},
]
