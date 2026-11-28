package retail

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

// Chapter 1: the same job with 1 worker thread, then with 2. Spark splits the input into PARTITIONS
// and gives each one to a TASK; with more cores, more tasks run at the same time.
//   runMain retail.ParallelDemo data 1      runMain retail.ParallelDemo data 2
object ParallelDemo {
  def main(args: Array[String]): Unit = {
    val data = args(0); val cores = args(1).toInt
    val spark = SparkSession.builder().appName(s"Parallel demo, $cores core(s)").master(s"local[$cores]")
      .config("spark.sql.files.maxPartitionBytes", "8m")      // small pieces, so there is work to share out
      .getOrCreate()
    val sales = spark.read.option("header", "true").csv(s"$data/landing/*.csv")
    println(s"Input split into ${sales.rdd.getNumPartitions} partitions; working with $cores core(s)")
    for (run <- 1 to 3) {                                    // three runs: the first one also warms up the JVM
      val start = System.nanoTime()
      val perStore = sales.filter(col("store_id").isNotNull)
        .withColumn("fingerprint", sha2(concat_ws("|", col("*")), 512))     // real CPU work for every row
        .groupBy("store_id").agg(sum(col("quantity").try_cast("int")).as("items"), countDistinct("fingerprint").as("unique"))
        .collect()
      println(f"run $run: ${perStore.length} stores summed in ${(System.nanoTime() - start) / 1e9}%.2f s")
    }
    if (args.contains("--keep-ui")) { println("Spark UI: http://localhost:4040 (press Enter to stop)"); scala.io.StdIn.readLine() }
    spark.stop()
  }
}
