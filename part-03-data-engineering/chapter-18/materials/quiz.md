# Chapter 18 — Knowledge check (answers at the bottom)
1. Why are incremental loads cheaper than full loads? A) they skip validation B) their cost follows the size of the change, not of the table C) they don't use Delta D) they run less often
2. Which change capture method cannot see deletes? A) snapshot diff B) log-based CDC C) high watermark on updated_at D) a table change feed
3. The same change (same lsn) arrives twice. You should… A) apply both B) keep one: the lsn identifies the change C) keep the later file's D) reject the batch
4. Two of a transaction's three events have arrived. You should… A) apply the two B) hold them until the third arrives C) drop them D) apply all three later, guessing the third
5. A late update (lsn 24102) arrives after lsn 33674 was applied. The current table should… A) apply it B) skip it: a newer change is already there C) delete the claim D) fail
6. …and the history table should… A) ignore it B) insert it between the versions and correct their validity C) replace the current version D) delete older versions
7. Why keep deleted claims as tombstones? A) to save space B) so a late, older change can't bring a deleted claim back C) Delta can't delete rows D) for performance
8. A batch crashed after writing silver but before recording progress. You should… A) restore from backup B) run the same batch again C) edit silver by hand D) skip the batch

Answers: 1 B · 2 C · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
