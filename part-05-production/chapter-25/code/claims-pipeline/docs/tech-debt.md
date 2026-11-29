# Technical debt register: claims pipeline

Debt we know about and chose to carry. Reviewed monthly; each item has an owner and a trigger for paying it down.

| id | debt | risk if left | trigger to fix | effort |
|----|------|--------------|----------------|--------|
| TD-1 | Gold is fully recomputed (overwrite) on every run | Run time grows with silver size | Silver above ~50M rows, or run time above 20 min | M: incremental gold by month |
| TD-2 | Bronze is append-only with no retention | Storage grows forever | Storage cost review, or a retention policy from compliance | S: VACUUM + retention setting |
| TD-3 | Validation rules are code, not configuration | Every rule change needs a release | More than one rule change a month | M: rules table + tests per rule |
| TD-4 | Quarantine has no reprocessing path | Fixed rows have to be re-sent by the producer | First request from the business to replay | M: replay job + test |
| TD-5 | The contract file is checked by our tests only | The producer can still break it | Second incident caused by a schema change | M: shared contract repo, checked in both CIs |
| TD-6 | Integration tests take about a minute each locally | Developers skip them | Suite above 10 min | S: share one lake per suite, smaller shuffle settings |
