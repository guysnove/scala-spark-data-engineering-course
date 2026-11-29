# Chapter 20 — Knowledge check (answers at the bottom)
1. In this framework, what is configuration and what is code? A) everything is code B) what to load, map, validate and write is config; how is code C) everything is config D) only SQL is config
2. Why validate the whole specification before running? A) it's faster B) to find every configuration error before any dataset writes data C) Spark requires it D) to save memory
3. Where does the database password come from? A) the pipeline JSON B) the environment JSON C) an environment variable filled from a secret store D) the README
4. Policies fails. What happens to payments, which depends on it? A) it runs anyway B) it is SKIPPED C) it fails too D) the whole run is rolled back
5. Why is the watermark committed only after the write? A) for speed B) so a failed run re-reads the same input next time C) Delta requires it D) to save storage
6. Reprocessing payments inserted 0 and updated 0. Why? A) it failed B) the merge compares row hashes: identical input changes nothing C) the files were skipped D) Delta was read-only
7. How did the masking transform get into the pipeline? A) by editing the framework B) a class implementing Transform, named in the spec C) a SQL view D) a fork
8. What does an ADR record? A) test results B) one decision: its context, the decision, and its consequences C) the data catalog D) run logs

**Answers:** 1 B · 2 B · 3 C · 4 B · 5 B · 6 B · 7 B · 8 B
