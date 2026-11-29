package claims

import org.apache.spark.sql.SparkSession

object Common {
  def session(name: String): SparkSession = {
    val s = SparkSession.builder().appName(name).master("local[2]").getOrCreate(); s.sparkContext.setLogLevel("WARN"); s
  }
  def time[A](label: String)(body: => A): A = {
    val t0 = System.nanoTime(); val r = body; println(f"$label%-46s ${(System.nanoTime() - t0) / 1e9}%6.2f s"); r
  }
}
