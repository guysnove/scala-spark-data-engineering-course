from common import *

SV = "Test 9: a slow Spark operation"

SCENES = [
vs(SV, "The slow version, as first written", {"s1": "c_udf"}, [
  {"say": "Test nine: a slow Spark operation. This is how amount and date parsing is often written first: Scala functions wrapped as user defined functions, with a regular expression and a date parser built for every row. It works. Is it slow? Measure it.", "show": ["s1", "b1"]},
 ], {"b1": ("pf_udf", "a UDF per row")}),
term(SV, "What the optimizer sees", "plans", [
  {"say": "First, the plans. With the U D F, Spark's plan shows just U D F of amount: a black box. The optimizer can't look inside, reorder it, push it down, or generate code for it. With built in expressions, the plan shows every step, try cast, regular expression replace, trim, and Spark generates code for all of it.", "show": ["l1"]},
 ], label=LOCLAB, width=124),
term(SV, "Measured: five experiments, one change each", "perf", [
  {"say": "Then the measurements: one and a half million rows, five days of claims, on local Spark four point one with four cores. Each pair runs the same work twice, changing one thing, and reports the second, warm run. The U D F: two point one seconds; built in: one point three. About forty percent faster, just by using Spark's own functions.", "show": ["l1"]},
  {"say": "The join: sort merge, two and a half seconds, with its slowest task over half a second; broadcast, one point nine, slowest task seventy milliseconds. Shuffle partitions: Spark's default of two hundred took nine point seven seconds; eight partitions, two point one. For a small job on one machine, two hundred tiny tasks cost more than the work itself. That's why our job clusters set eight."},
  {"say": "Skew: one member with forty percent of the claims. With adaptive execution's skew handling switched on, nothing improved, and the plan says why: no partition was big enough to split. An honest negative result: at this size, skew doesn't hurt. And caching: three questions about the same data took five point seven seconds recomputing from the CSV, and under one second from the cache."},
 ], label=LOCLAB, width=150),
{"type": "table", "section": SV, "title": "What we changed, and why", "cols": ["Finding", "Change", "Where"], "widths": [4.6, 4.6, 3.2],
 "rows": [["UDFs: opaque, slower", "built-in expressions only", "Transform (since Ch 25)"],
          ["200 shuffle partitions on 1 node", "8 partitions", "the job cluster's Spark conf"],
          ["small dimension joined by shuffle", "broadcast the plan table", "Gold.paidByPlanMonth"],
          ["the same input read 3 times", "cache once, unpersist after", "the pipeline's validate step"],
          ["skew: no effect at this size", "nothing; measure again at 10×", "the capacity plan"]],
 "steps": [
  {"say": "What the measurements decided. Built in expressions only, which the pipeline has used since Chapter Twenty Five. Eight shuffle partitions on the one node job cluster. Broadcast the plan table. Cache the validated data the pipeline reads several times, and release it after.", "show": ["r1", "r2", "r3", "r4"]},
  {"say": "And for skew, nothing: we don't add complexity to fix a problem we measured and didn't find. We'll measure again when the data grows.", "show": ["r5"]},
 ]},
]
