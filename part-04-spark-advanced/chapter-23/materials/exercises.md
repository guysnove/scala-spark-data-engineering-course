# Chapter 23 — Exercises

Start the broker (`code/kafka/bin/start-kafka.sh`) and run the pipeline at least once (`stream.Pipeline available-now` in `code/streaming`). Solutions are in `code/solutions` (`sbt "runMain solutions.<Name>"`, run in `../streaming`).

## Guided 1 — Kafka (done together)
Create and describe the topic; produce 5,000 events; read three with the console consumer; run two consumers in one group and describe the group's offsets and lag.

## Guided 2 — Structured Streaming (done together)
Run `stream.FirstStream` and explain each micro-batch's offsets. Run `stream.Modes` and explain what each output mode emitted, and why.

## Guided 3 — The pipeline (done together)
Read `Pipeline.scala`: the rules, the three sinks and checkpoints, the listener. Run it with `available-now` and reconcile with `stream.Verify`.

## Guided 4 — Operate it (done together)
Produce more events; run `Pipeline crash 2`; inspect `checkpoints/*/offsets` and `commits`; recover; verify. Then run it live while a producer sends 50 events a second.

## Independent A — How late is late?
For every valid event, compute how far its event time is behind the latest event time that had reached Kafka before it (in arrival order). Report the median, the 99th percentile and the maximum, and how many events would have been dropped by the 10-minute watermark.

## Independent B — A Kafka sink
Publish the quarantined events to a new topic, `transactions_invalid`, keyed by reason, with a JSON value holding the reason, the raw event, and its partition and offset. Check the count against the quarantine, and read a few with the console consumer.

## Independent C — Sliding windows
Count transactions and spend per account in 10-minute windows that start every 5 minutes, in update mode, and print the three busiest (window, account) pairs for each micro-batch.
