# Chapter 12 — Knowledge check (answers at the bottom)
1. In Spark 4 (ANSI on), `CAST('4.2' AS INT)`… A) returns 4 B) returns null C) fails the query D) returns 4.2
2. `explode` on a row whose array is empty… A) produces one row with null B) produces no rows for it C) fails D) keeps the array
3. Which join returns claims that have NO matching member? A) inner B) left C) left_semi D) left_anti
4. Joining to a table where a key appears twice… A) is ignored B) duplicates the matching rows C) fails D) averages the rows
5. Scores 90, 85, 85, 70: what does `rank()` give the 70? A) 3 B) 4 C) 2 D) 1
6. To keep the latest valid record per claim, you… A) `groupBy(claim_id).max(version)` B) filter invalid rows, then `row_number` over (claim_id ORDER BY version DESC), keep 1 C) `distinct()` D) `orderBy(version).limit(1)`
7. Why are UDFs often slower than built-in functions? A) they run on the driver B) they're opaque to the optimiser: no pushdown, no code generation, row-by-row conversion C) they can't handle strings D) they use Python
8. What makes a transformation easy to reuse and test? A) one long main method B) a function `DataFrame => DataFrame`, chained with `.transform` C) global variables D) printing results

Answers: 1 C · 2 B · 3 D · 4 B · 5 B · 6 B · 7 B · 8 B
