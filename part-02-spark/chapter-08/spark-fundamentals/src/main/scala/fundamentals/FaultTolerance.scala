package fundamentals

import org.apache.spark.TaskContext
import org.apache.spark.sql.SparkSession

/** A task fails on its first attempt; Spark re-runs it from its lineage and the job still succeeds. */
object FaultTolerance {
  def main(args: Array[String]): Unit = {
    // local[2,3]: 2 task slots, and each task may be attempted up to 3 times
    val spark = SparkSession.builder().appName("fault tolerance").master("local[2,3]").getOrCreate()
    spark.sparkContext.setLogLevel("ERROR")
    val data = spark.sparkContext.parallelize(1 to 1000, 4)

    val total = data.mapPartitionsWithIndex { (p, it) =>
      val ctx = TaskContext.get
      if (p == 2 && ctx.attemptNumber == 0) {
        System.err.println(s"  !! simulated machine failure in partition $p (attempt ${ctx.attemptNumber})")
        throw new RuntimeException("simulated executor failure")
      }
      System.err.println(s"  partition $p done (attempt ${ctx.attemptNumber})")
      Iterator(it.sum)
    }.sum()

    println(s"total = ${total.toLong} (expected ${(1 to 1000).sum})")
    spark.stop()
  }
}
