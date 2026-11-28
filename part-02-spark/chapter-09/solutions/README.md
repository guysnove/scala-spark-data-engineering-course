# Chapter 9 solutions

`sbt package`, then run them from `../spark-internals` so `data/` is found:
`$SPARK_HOME/bin/spark-submit --master spark://localhost:7077 --properties-file spark.conf --class solutions.<Name> ../solutions/target/scala-2.13/ch09-solutions_2.13-1.0.jar`

Names: `JobsStagesTasks` (Guided 1), `PerExecutor` (Independent A), `Average` (B), `Skew` (C).
