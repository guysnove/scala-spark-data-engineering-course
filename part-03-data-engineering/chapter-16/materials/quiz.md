# Chapter 16 — Knowledge check (answers at the bottom)
1. Data quality is best defined as… A) zero errors B) fitness for the purpose consumers need C) a schema D) fast pipelines
2. `member_id` is null in 1.9% of rows. Which dimension? A) accuracy B) timeliness C) completeness D) uniqueness
3. A row fails an error-severity rule. It should… A) be deleted B) be fixed silently C) go to quarantine with its raw text and the failed rule names D) be loaded anyway
4. Input 20,032 = valid 19,735 + invalid 265 + duplicates 32. This is… A) profiling B) reconciliation C) a contract D) deduplication
5. Which contract change is compatible? A) rename a field B) change a type C) add an optional field D) add a required field
6. Batch 2's valid rate is 0.876 and `fail_below` is 0.97. The gate should… A) publish it B) hold the batch and raise an error alert C) delete it D) lower the threshold
7. The same claim is sent again under a new `claim_id`. Which check finds it? A) a primary key check B) matching on identifying attributes C) a schema check D) a type check
8. Why was the whole of batch 3 rejected? A) too many bad rows B) it broke the contract's schema C) it was late D) duplicates

Answers: 1 B · 2 C · 3 C · 4 B · 5 C · 6 B · 7 B · 8 B
