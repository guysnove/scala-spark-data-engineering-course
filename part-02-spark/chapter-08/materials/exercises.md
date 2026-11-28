# Chapter 8 — Exercises

Work in `code/spark-fundamentals` (run `sbt "runMain fundamentals.Generate"` first). Solutions: `code/solutions`, `solutions.md`.

## Guided 1 — Partitions become files
Write 1,000,000 rows with `spark.range(0, 1000000, 1, parts)` for `parts` = 4 and 16 to `data/parts-4` and `data/parts-16`. Count the `part-` files and their average size. Predict first.

## Guided 2 — Read the Spark UI yourself
`sbt "runMain fundamentals.Distributed local[2] 120"` and open http://localhost:4040 while it waits. Find: the number of jobs; the stage with the most input; its tasks and their locality level; its shuffle write. Explain why the shuffle write is so small.

## Guided 3 — More slices than slots
`parallelize(1 to 12, 6)` on `local[3]`: print each partition's records and its task. How many tasks? How many run at once? Repeat with `local[1]`.

## Guided 4 — How many failures can a job survive?
With `master("local[2,3]")`, make partition 2 fail on its first 2 attempts, then on its first 3. What happens each time? Find "failed 3 times" in the message.

## Independent A — Do the arithmetic
Print how long it takes just to read 1, 10 and 100 TB at 500 MB/s per machine with 1, 10, 100 and 1,000 machines.

## Independent B — Top accounts
With a DataFrame, the 5 accounts with the highest total amount in the 6,000,000-row dataset, with their counts.

## Independent C — Two sizes
Generate 1,000,000 rows; time `SingleMachine stream` and `Distributed local[2]`. Compare with the 6,000,000-row results. Which grows faster, and why?
