# Chapter 12 Workbook — Advanced Spark Transformations, Joins and Window Functions

- **Video:** `Chapter_12_Advanced_Spark_Transformations_Joins_and_Window_Functions.mp4`
- **Code:** `code/spark-transform` (run with `sbt "runMain claims.<Name>"`); start with `MakeClaims`. Tests: `sbt test`.
- **Versions:** Spark 4.2.1 (ANSI mode on, the Spark 4 default), ScalaTest 3.2.19, Scala 2.13.18, Java 21. Scala API only.
- **Data:** synthetic claims-like data made by `MakeClaims`. No real people, members, providers or diagnoses.

## Learning objectives
- Column transformations: strings, dates, timestamps, safe casting.
- Conditional expressions (`when`, `coalesce`, `CASE`).
- Arrays, structs, `explode`, higher-order functions, JSON columns.
- Null handling and duplicate removal.
- Grouping and aggregation (`rollup`, `pivot`, approximate counts).
- Joins: inner, left, right, full, semi, anti; join strategies; join traps.
- Window functions: `row_number`, `rank`, `dense_rank`, `lag`, `lead`, running totals, rows vs range frames.
- UDFs and their cost; reusable, tested transformations.

## Cheat sheet
| Task | Use |
|---|---|
| Parse text that may be bad | `try_cast`, `try_to_date` / `to_date(col, pattern)` (fails in ANSI mode if unparseable) |
| First non-null value | `coalesce(a, b, lit("UNKNOWN"))` |
| Avoid division by zero | `x / nullif(y, 0)` |
| Array functions | `size`, `element_at` (1-based), `array_contains`, `transform`, `filter`, `explode` / `explode_outer` / `posexplode` |
| Rows back into an array | `collect_list` (order not guaranteed after a shuffle) |
| Remove exact copies | `distinct()` |
| One row per key, any copy | `dropDuplicates(keys)` |
| One row per key, a chosen copy | `row_number()` over a window, keep 1 |
| Enrich without losing rows | left join |
| Find orphans / test existence | `left_anti` / `left_semi` |
| Null-safe equality | `<=>` (`eqNullSafe`) |
| "Last N days" | `rangeBetween` on a day number, not `rowsBetween` |
| Ties in top-N | `row_number` (no ties), `rank` (skips), `dense_rank` (no gaps) |

## Real results from the course machine
The course machine has 2 cores and was shared with video rendering while these runs were made; timings vary.

| Measurement | Result |
|---|---|
| `CAST('4.2' AS INT)` with ANSI on | the query failed; `try_cast` gave null |
| System A aggregations | 906,000 rows; SUBMITTED 456,000 rows but 450,000 distinct claims |
| `approx_count_distinct(member_id)` | 3,458 (exact 3,752) |
| Duplicate key join / null key join | 1 claim → 2 rows / 0 rows (`<=>`: 1 row) |
| Left joins to members + broadcast providers | 906,000 in, 906,000 out; 86 orphan versions; 3,750 of 5,000 members have claims |
| Eligibility join (equality + date range) | 456,000 in and out; 35,118 with no plan; 2.37 s |
| Range-only join, 20,000 claims × 10,000 periods | 100,000,000 rows (broadcast nested loop) |
| Rows vs range frame on 17 March | 7 rows vs 4 days of data: sums 3,746,180 vs 2,140,180 |
| UDF vs built-in (sum of parsed amounts) | 1.96 vs 1.28 s, warm 1.50 vs 0.73 s |
| `sbt test` | 3 tests, all passed |
| ClaimsPipeline | A 906,000 + B 600,000 = 1,506,000 → 1,200,000 after dedup; invalid: 46,153 missing member, 4,124 bad amount, 116 bad date; 584,398 current + 15,602 with no valid version = 600,000; 58 unknown members; write 13.17 s, 10 month folders |

## Troubleshooting
| You see | Fix |
|---|---|
| `CAST_INVALID_INPUT` | bad text in a cast under ANSI mode: use `try_cast`, then validate the nulls |
| `CANNOT_PARSE_TIMESTAMP` / date errors | give `to_date` the right pattern, or use `try_to_date` |
| Row counts grow after a join | duplicate keys on the joined side: check uniqueness first |
| Rows disappear after a join | inner join where you needed left; null keys never match |
| Join takes forever / huge output | no equality condition: add the key (see the nested loop join in the plan) |
| A different duplicate survives each run | `dropDuplicates` doesn't define which row: use a window |
| Running total jumps around | the window's `orderBy` isn't unique: add a tie-breaker column |
| `InaccessibleObjectException` | the `--add-opens` list in `build.sbt` (also for `Test / javaOptions`) |
