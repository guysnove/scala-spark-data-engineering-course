package solutions

import org.apache.spark.sql.SparkSession

/** Guided 3: 12 records in 6 slices, on 3 task slots. */
object MoreSlices {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("more slices").master("local[3]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    spark.sparkContext.parallelize(1 to 12, 6).mapPartitionsWithIndex { (p, it) =>
      Iterator(s"partition $p: ${it.mkString(", ")} on ${Thread.currentThread.getName.replace("Executor task launch worker for ", "")}")
    }.collect().foreach(println)
    spark.stop()
  }
}
