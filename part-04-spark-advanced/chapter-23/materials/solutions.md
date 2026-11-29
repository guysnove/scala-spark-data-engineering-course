# Chapter 23 — Solutions

Real runs, 29 Nov 2026. Full output: `verification/solutions_run.log`.

## Independent A — `solutions/LateReport.scala`
A window over arrival order (`kafka_time`) computes the running maximum event time. Of 15,681 valid events: median 0 s behind, p99 497 s, max 599 s; 442 arrived more than a minute behind; **0** more than 10 minutes, so the watermark dropped nothing. (Event times are synthetic, so arrival order, not wall-clock delay, is the meaningful measure.)

## Independent B — `solutions/QuarantineToKafka.scala`
Read all 16,000 events, published **319** invalid ones to `transactions_invalid` — exactly the quarantine's count. The console consumer shows keys `invalid amount`, `malformed`, `missing account`. Note: the Kafka sink is at-least-once; consumers should de-duplicate (e.g. by source partition and offset).

## Independent C — `solutions/Sliding.scala`
10-minute windows every 5 minutes (each event in two windows), update mode: batch 0 updated 485 (window, account) rows, busiest A0046 with 20 transactions in both overlapping windows; later batches move through 10:05–10:30; the last batch only advanced the watermark.
