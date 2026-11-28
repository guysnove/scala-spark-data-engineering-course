package internals

import org.apache.spark.sql.SparkSession

/** What a Spark application is made of: one SparkSession, one SparkContext, one driver, some executors. */
object Anatomy {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("anatomy").getOrCreate()   // the entry point (no master here: spark-submit decides)
    val sc    = spark.sparkContext                                         // the lower-level connection to the cluster

    sc.parallelize(1 to 100, 4).count()        // run one tiny job, so executors have registered
    println(s"Spark version       : ${spark.version}")
    println(s"application id      : ${sc.applicationId}")
    println(s"master              : ${sc.master}")
    println(s"deploy mode         : ${sc.deployMode}")
    println(s"driver runs on      : ${sc.getConf.get("spark.driver.host")}")
    println(s"default parallelism : ${sc.defaultParallelism}")
    println(s"driver process id   : ${ProcessHandle.current.pid}")
    val where = sc.parallelize(1 to 8, 8).map { _ =>                     // ask each task where it is running
      (org.apache.spark.SparkEnv.get.executorId, ProcessHandle.current.pid)
    }.distinct().collect().sortBy(_._1)
    for ((id, pid) <- where) println(s"executor $id runs in process $pid")
    println(s"same SparkContext?  : ${spark.sparkContext eq SparkSession.builder().getOrCreate().sparkContext}")
    spark.stop()
  }
}
