package opt

import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.functions._

/** Checkpointing: an iterative job whose plan grows with every iteration, and how checkpoint() cuts the lineage. */
object Lineage {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("lineage")
    spark.sparkContext.setCheckpointDir("data/checkpoints")
    val start = spark.read.parquet(Common.members).select(col("member_id"), lit(100.0).as("score"))
    // 200 rounds of a small "update": each round adds a level to the plan
    def round(df: DataFrame, i: Int): DataFrame =
      df.withColumn("score", round_(col("score") * 1.01 + (pmod(hash(col("member_id"), lit(i)), lit(3)) - 1)))
    def round_(c: org.apache.spark.sql.Column) = org.apache.spark.sql.functions.round(c, 4)
    for (mode <- Seq("no checkpoint", "checkpoint every 25", "localCheckpoint every 25")) {
      var df = start; val t0 = System.nanoTime(); val marks = scala.collection.mutable.ArrayBuffer[String]()
      for (i <- 1 to 200) {
        df = round(df, i)
        if (i % 25 == 0) {
          if (mode.startsWith("checkpoint")) df = df.checkpoint()                 // written to data/checkpoints, lineage cut
          if (mode.startsWith("local")) df = df.localCheckpoint()                // kept on the executors, lineage cut (not fault tolerant)
          val fresh = df.select("*")                                            // a new query: analysed and optimised from scratch
          val p0 = System.nanoTime(); fresh.queryExecution.executedPlan; val planMs = (System.nanoTime() - p0) / 1e6
          val nodes = fresh.queryExecution.analyzed.collect { case n => n }.size   // plan operators before optimisation
          marks += f"i=$i%2d nodes=$nodes%3d plan=${planMs}%5.0f ms"
        }
      }
      val total = df.agg(sum("score")).first().getDouble(0)
      println(f"$mode%-26s ${(System.nanoTime() - t0) / 1e9}%5.1f s  total score ${total}%.2f")
      marks.grouped(4).foreach(g => println("   " + g.mkString("   ")))
    }
    spark.stop()
  }
}
