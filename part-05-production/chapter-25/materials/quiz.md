# Chapter 25 — Knowledge check (answers at the bottom)
1. Why is the 'as of' date a parameter of validate()? A) speed B) so 'future date' tests give the same answer every day C) Spark requires it D) for logging
2. Why do all suites share one SparkSession? A) Spark allows only one B) starting Spark takes seconds; tests should take milliseconds C) for Delta D) for reports
3. Why did BUG-17 give different answers on different runs? A) a Delta bug B) the window's order wasn't total: two rows tied on version C) timezones D) nulls
4. Ordering by version only: which test did NOT catch it? A) the BUG-17 unit test B) the day-2 integration test C) the golden regression test D) none missed it
5. What does `-l pipe.Slow` do after `testOnly * --`? A) runs only Slow tests B) excludes tests tagged Slow C) logs slow tests D) lists tests
6. The producer adds a column. Which test fails? A) a unit test B) the regression test C) the contract test on the input header D) none: Spark ignores it
7. What makes re-running a day safe? A) a bigger cluster B) an idempotent MERGE on claim_id + version rules, gold overwritten C) deleting silver first D) retries
8. Our first ci.sh lost the fast tests' reports. Why? A) sbt crashed B) the second testOnly rewrote every suite's report, with zero tests C) the disk was full D) reports are optional

**Answers:** 1 B · 2 B · 3 B · 4 C · 5 B · 6 C · 7 B · 8 B
