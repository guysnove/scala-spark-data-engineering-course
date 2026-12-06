# Chapter 30 Solutions

The code is in `code/solutions/src`; `code/solutions/run.sh` runs it against a copy of the project.
Result (6 Dec 2026, local Spark 4.1.0): **3 tests, all passing.**

- **A · `solutions.TpaSource`:** one `Source` entry with `options = Map("header" -> "true", "sep" -> "|")`. The header check splits on the source's `sep`. `Ingest.read` loads the file into the bronze shape with `source_system = tpa`, with no new reader.
- **B · `solutions.LateCheck`:** the rate is `late / rows`, with a WARNING above 30%. Day 6: 59,888 of 302,003 rows, or 19.8%, which is OK. 120,000 of 300,000 is a WARNING.
- **C · `solutions.PlanOn`:** a filter on `member_id`, plus `date BETWEEN valid_from AND valid_to`. M00032 was on MEDICAID on 2026-11-01 and on MEDICARE_ADVANTAGE on 2026-11-08; an unknown member returns no plan.
