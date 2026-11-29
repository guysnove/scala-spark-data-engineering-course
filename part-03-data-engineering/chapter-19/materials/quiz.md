# Chapter 19 — Knowledge check (answers at the bottom)
1. What does an orchestrator do that cron doesn't? A) run commands at a time B) run a graph of tasks with dependencies, retries and recorded state C) process data faster D) compile Scala
2. Where should the claims data be transformed? A) inside the DAG file, in Python B) in the Spark jobs the DAG starts C) in XCom D) in the Airflow database
3. Why must a workflow graph be acyclic? A) for speed B) with a cycle, no task in it could ever start first C) Airflow only supports trees D) to save memory
4. The run with logical date 2 Nov (06:00) processes… A) the 2 Nov file B) the 1 Nov file C) every file D) the latest file
5. Which errors deserve automatic retries? A) all of them B) transient ones: a busy service, a network blip C) wrong input data D) syntax errors
6. A sensor waits for a file that never arrives. Without a timeout… A) it fails at once B) it waits forever, holding up the run C) it skips D) Airflow invents the file
7. A task failed because a file was late; the file is now here. You… A) delete the run B) clear the failed task(s) so the run continues C) rewrite the DAG D) run every job by hand
8. Why does our DAG use a pool with one slot? A) to save money B) so only one Spark job runs at a time, across all runs and backfills C) to make tasks faster D) Airflow requires it

Answers: 1 B · 2 B · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
