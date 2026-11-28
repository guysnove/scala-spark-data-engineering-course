package solutions

import org.apache.spark.TaskContext
import org.apache.spark.sql.SparkSession
import scala.util.Try

/** Guided 4: with 3 attempts allowed, failing twice still succeeds; failing 3 times aborts the job. */
object Retries {
  def run(failures: Int): String = {
    val spark = SparkSession.builder().appName(s"fail $failures").master("local[2,3]").getOrCreate()
    spark.sparkContext.setLogLevel("OFF")
    val r = Try(spark.sparkContext.parallelize(1 to 1000, 4).mapPartitionsWithIndex { (p, it) =>
      if (p == 2 && TaskContext.get.attemptNumber < failures) throw new RuntimeException(s"simulated failure, attempt ${TaskContext.get.attemptNumber}")
      Iterator(it.sum)
    }.sum().toLong)
    spark.stop()
    r.fold(e => s"failing $failures time(s): JOB FAILED - ${e.getMessage.linesIterator.next().take(110)}", t => s"failing $failures time(s): total = $t")
  }
  def main(args: Array[String]): Unit = List(2, 3).foreach(n => println(run(n)))
}
