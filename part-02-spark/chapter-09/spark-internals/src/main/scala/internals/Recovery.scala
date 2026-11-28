package internals

import org.apache.spark.TaskContext
import org.apache.spark.sql.SparkSession

/** An executor crashes in the middle of a job. Spark uses lineage to recompute what was lost. */
object Recovery {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("recovery").getOrCreate()
    val sc = spark.sparkContext
    sc.addSparkListener(new Trace)
    sc.parallelize(1 to 2, 2).count()                                  // warm up: executors register

    val counts = sc.parallelize(1 to 400000, 4)
      .map(n => (n % 10, 1L))                                          // stage 0: map side writes shuffle files
      .reduceByKey(_ + _, 4)                                           // stage 1: reduce side reads them
      .mapPartitions { it =>
        val ctx = TaskContext.get
        Thread.sleep(3000)
        if (ctx.partitionId == 1 && ctx.attemptNumber == 0 && ctx.stageAttemptNumber == 0)   // SIMULATED CRASH: the JVM dies,
          Runtime.getRuntime.halt(1)                                    // with the shuffle files this executor held
        it
      }
    val result = counts.collect().sortBy(_._1)
    println(s"result: ${result.map(_._2).sum} values in ${result.length} keys: ${result.take(3).mkString(", ")} ...")
    spark.stop()
  }
}
