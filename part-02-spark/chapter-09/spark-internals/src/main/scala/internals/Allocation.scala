package internals

import org.apache.spark.sql.SparkSession

/** Dynamic allocation: executors are requested when tasks wait, and released when they sit idle. */
object Allocation {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("allocation").getOrCreate()
    val sc = spark.sparkContext
    sc.addSparkListener(new Trace)
    def burst(n: Int) = sc.parallelize(1 to n, n).map { i => Thread.sleep(3000); i }.count()

    println("burst 1: 6 tasks"); burst(6)
    println("idle for 25 s");    Thread.sleep(25000)
    println("burst 2: 6 tasks"); burst(6)
    Thread.sleep(1000); spark.stop()
  }
}
