# Chapter 14 — Knowledge check (answers at the bottom)
1. A table keyed by (claim_id, line_no) stores procedure_description. Which normal form does this break? A) 1NF B) 2NF C) 3NF D) none
2. Why does a warehouse dimension need a surrogate key? A) business keys are too long B) Type 2 keeps several versions of the same business key C) Spark requires it D) for encryption
3. The first thing to declare when designing a fact table is… A) its partitions B) its grain C) its indexes D) its file format
4. A clinic's name had a typo. Which SCD type fixes it? A) Type 0 B) Type 1 C) Type 2 D) Type 3
5. PMPM for a quarter is… A) the average of the monthly PMPMs B) total paid ÷ total member months C) the sum of monthly PMPMs D) the median PMPM
6. Which fact table answers "how long from submission to payment?" A) transaction B) periodic snapshot C) accumulating snapshot D) factless
7. Compared with a star, a snowflake… A) has fewer joins B) normalises dimensions: less repetition, more joins C) has no fact table D) can't use surrogate keys
8. On this chapter's Delta tables, keys were enforced… A) by PRIMARY KEY constraints B) by FOREIGN KEY constraints C) by pipeline checks: uniqueness and orphan (anti-join) counts D) not at all

Answers: 1 B · 2 B · 3 B · 4 B · 5 B · 6 C · 7 B · 8 C
