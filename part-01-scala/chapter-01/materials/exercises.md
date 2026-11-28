# Chapter 1 — Exercises

Try every exercise before opening `solutions.md`. The code is in `code/` (also in the course repository under `part-01-scala/chapter-01`).
Commands are run from the folder named in each exercise. Install the tools first (Chapter 2), or simply follow along with the video for now.

---

## Guided exercise 1 — Change a program, break it, read the error
Folder: `code/hello`
1. Open the `hello` folder in VS Code. Open a terminal (*Terminal → New Terminal*) and run `sbt run`. Find the line `3 orders at 25 each: 75`.
2. In `src/main/scala/Hello.scala`, change `orders` to `7` and `pricePerOrder` to `12`. **Predict** the output, then run `sbt run`.
   Notice that the message still says "3 orders at 25 each". Fix the text too, and run again.
3. Break it on purpose: delete the closing `"` in the `println` line. Run `sbt compile`. Write down: the file, the line, the column, and the message.
4. Put the `"` back. Run `sbt compile`, then `javap -c 'target/scala-2.13/classes/Hello$.class'` and find the `imul` instruction (integer multiply).

## Guided exercise 2 — Find the broken rows yourself (data profiling)
Folder: `code/retail-pipeline`
1. Generate the data: `sbt "runMain retail.GenerateData data"`.
2. Run `bash profile.sh` (or type its five commands one by one — open the file to see them).
3. Write down the five numbers. The generator breaks about 1 sale in 1,000 with an impossible time, 3 in 1,000 with a negative quantity, 2 in 1,000 with a missing store, and sends about 2 in 1,000 twice. Do your counts roughly match these rates?
4. Bonus: run `bash profile.sh data/landing/sales_2026-11-15.csv` for the last day.

## Guided exercise 3 — Run the pipeline and the parallel demo
Folder: `code/retail-pipeline`
1. `sbt "runMain retail.RetailPipeline data"`. Check: arrived − set aside − clean = ? This is the number of duplicates removed.
2. Open `data/lake` in VS Code's explorer. Find the four tables and each `_delta_log` folder. Open `00000000000000000000.json` and find `"numOutputRows"`.
3. Run `sbt "runMain retail.ParallelDemo data 1"` and then with all your cores, e.g. `... data 4` (Linux/macOS: `nproc` or `sysctl -n hw.ncpu`; Windows: Task Manager → Performance → CPU → Logical processors).
4. Fill in the table and write one sentence explaining why the speed-up isn't perfect.

| cores | run 2 (s) | run 3 (s) | speed-up vs 1 core |
|---|---|---|---|
| 1 | | | 1.0 |
| (all) | | | |

5. Optional: add `--keep-ui` at the end of the RetailPipeline command, open http://localhost:4040 while it waits, and find a stage's event timeline. Press Enter in the terminal to finish.

## Guided exercise 4 — Ask your own question in SQL
Folder: `code/database`
1. Create the database: `sqlite3 shop.db < make_shop_db.sql` (it reads the CSV files from `../retail-pipeline/data`, so run guided exercise 2 first).
2. Write `revenue_by_category.sql`: like `revenue_by_region.sql`, but join `sales` with `products` and group by `category`. Also show the number of items (`SUM(quantity)`).
3. Which category earned most on 9 November? Which sold the most items?
4. Ask the same question in Spark: copy `SqlDemo.scala` to `SqlByCategory.scala`, rename the object, read `products.csv` instead of `stores.csv`, and change the query. Run it after the pipeline. Compare the totals with SQLite and explain the difference.

---

## Independent exercise A — Make the SQL report trustworthy
`revenue_by_region.sql` on the raw 9 November data gave totals that were too high. Write `revenue_by_region_clean.sql` so it ignores duplicated sales, impossible times, missing stores and non-positive quantities — until its numbers match the Spark pipeline's gold table **to the penny**:

| region | sales | revenue |
|---|---|---|
| London | 36,381 | 763,321.15 |
| North | 36,003 | 756,574.54 |
| Scotland | 18,162 | 381,782.73 |
| South West | 36,479 | 763,848.35 |
| Wales | 18,012 | 374,745.07 |

Hints if you are stuck (try first!): duplicated sales are identical lines; SQLite's `datetime()` returns NULL for text it cannot read as a date and time.

## Independent exercise B — Design a pipeline on paper
*PulseFit* (invented) runs 40 gyms. Data:
- turnstile check-ins: JSON events, one per member entry, sent continuously;
- memberships: a table in the company's PostgreSQL database (member id, gym, start date, plan, status);
- class bookings: a CSV file each night.

Questions the business asks: (1) the busiest hours per gym, per day of the week; (2) members who stopped coming (no visit in the last 30 days, membership still active).

Write one page (or draw a diagram) covering: the sources and how each is ingested; bronze, silver and gold tables (name, one row = ?, main columns); batch or streaming for each question, and why; at least five data quality rules and what goes to quarantine; how you would check the results are right; and what personal data is involved and how you would protect it.

## Independent exercise C — Keep the evidence
In the video, the quarantine table showed `sold_at` as NULL for impossible times: the original text (`25:61`) was lost, because the pipeline replaced the column with its converted value.
Change `RetailPipeline.scala` so quarantined rows keep the raw text of `sold_at` and `quantity` (for example in `sold_at_raw` and `quantity_raw`), while the silver table stays exactly as before. Re-run the pipeline and change `Peek.scala` to show the raw values. Check that clean/set-aside counts and the gold totals did not change.
