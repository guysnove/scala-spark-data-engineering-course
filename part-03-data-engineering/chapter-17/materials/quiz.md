# Chapter 17 — Knowledge check (answers at the bottom)
1. ELT differs from ETL mainly because it… A) is always faster B) loads raw data first and transforms inside the platform C) never uses SQL D) can't handle files
2. Which layer keeps data exactly as delivered? A) bronze B) silver C) gold D) ops
3. A step is idempotent when… A) it runs fast B) running it twice has the same effect as running it once C) it never fails D) it uses MERGE
4. Silver fails for 3 Nov in a backfill. The gold steps for 3 Nov should be… A) run anyway B) BLOCKED C) deleted D) retried forever
5. Rows dispensed on 3 Nov arrive in the 6 Nov file. Gold should recompute… A) 6 Nov only B) 3 Nov and 6 Nov C) every date D) nothing
6. Re-delivered 4 Nov data changed 70 rows. Silver's MERGE should… A) insert 6,171 rows B) update the 70 changed rows only C) delete the day D) do nothing
7. A source-to-target mapping is… A) a network diagram B) per target column: type, source and rule C) a backup D) a schedule
8. A risk of configuration-driven pipelines is… A) they can't be tested B) errors move from compile time to run time C) they can't use Spark D) they need streaming

Answers: 1 B · 2 A · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
