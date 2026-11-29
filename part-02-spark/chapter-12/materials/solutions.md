# Chapter 12 — Solutions

These are real runs from 28 Nov 2026 (local[2]). The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `columnfunctions`, `joins` and `windows`.
- Duplicates first: identical copies get row numbers 1 and 2 in an arbitrary order (claim C00000011 in the `windows` output).
- Validation first: otherwise the latest version can be an invalid one (claim C00000097's version 2 has a negative amount).

## Guided 4 — `TopProviders.scala`
```
|specialty       |rank|provider_id|name        |paid     |
|Cardiology      |1   |P0011      |Provider 11 |545800.00|
|Cardiology      |2   |P0221      |Provider 221|545600.00|
|Cardiology      |3   |P0131      |Provider 131|545400.00|
... (3 per specialty, 5 specialties)
```
`dense_rank` gives tied providers the same rank and keeps the next rank without a gap.

## Independent A — `BigChanges.scala`
```
versions with a change over 50%: 4,639
|C00000097|      2|  198.93|-117.00|    -158.8|
|C00000485|      3| -505.00| 429.65|     185.1|
```
They are all versions with a planted negative amount, or the version right after one. Big changes are a useful data-quality signal.

## Independent B — `MemberMonthly.scala`
```
|member_id|month|   total|running_total|vs_previous_month|
|  M000008|    1|10967.60|     10967.60|             NULL|
|  M000008|    4| 9527.53|     20495.13|         -1440.07|
|  M000008|    8|11067.60|     31562.73|          1540.07|
```
Note: "previous month" here means the previous month that *has* claims (April follows January), because `lag` works on rows. To compare with the calendar month, use a range frame or join to a calendar.

## Independent C — `StatusNormalize.scala`
```
same result: true
|CLOSED|150000|
|  OPEN|756000|
UDF        0.81 s   built-in 0.50 s
UDF        0.76 s   built-in 0.40 s
```
The built-in version was about 1.6–1.9× faster. Catalyst can see inside it.
