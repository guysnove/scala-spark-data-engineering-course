package fundamentals

import org.apache.spark.TaskContext
import org.apache.spark.sql.SparkSession

/** Who processes what? Each partition is handled by one task, on one executor thread. */
object Partitions {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("partitions").master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    val sc = spark.sparkContext

    val accounts = sc.parallelize(1 to 12, numSlices = 4)          // 12 records split into 4 partitions
    val report = accounts.mapPartitionsWithIndex { (p, records) =>
      val thread = Thread.currentThread.getName.replace("Executor task launch worker for ", "")
      Iterator(f"partition $p: records ${records.mkString(", ")}%-14s task ${TaskContext.get.taskAttemptId}%2d on $thread")
    }.collect()
    report.foreach(println)

    val doubled = accounts.map(_ * 2).filter(_ % 3 == 0)            // transformations: nothing runs yet
    println("lineage (how Spark could rebuild the result):")
    println(doubled.toDebugString)
    println(s"result: ${doubled.collect().mkString(", ")}")         // an action: now it runs
    spark.stop()
  }
}
