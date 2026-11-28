package solutions

import org.apache.spark.scheduler._
import org.apache.spark.sql.SparkSession

/** Independent B: average quantity per product, with groupByKey and with aggregateByKey. Same answer, different shuffle. */
object Average {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("average").getOrCreate()
    val sc = spark.sparkContext
    var shuffled = 0L
    sc.addSparkListener(new SparkListener {
      override def onStageCompleted(e: SparkListenerStageCompleted): Unit = shuffled += e.stageInfo.taskMetrics.shuffleWriteMetrics.bytesWritten
    })
    val pairs = sc.textFile("data/sales").filter(!_.startsWith("id"))
      .map { l => val a = l.split(","); (a(3), a(4).toInt) }.filter(_._2 > 0)       // (product, quantity)

    def run[A](name: String)(f: => Map[String, Double]) = {
      shuffled = 0; val t0 = System.nanoTime(); val r = f; Thread.sleep(500)
      println(f"$name%-15s ${(System.nanoTime() - t0) / 1e9 - 0.5}%5.1f s   shuffle write ${shuffled / 1024.0}%8.1f KB"); r
    }
    val a = run("groupByKey") { pairs.groupByKey().mapValues(q => q.sum.toDouble / q.size).collect().toMap }
    val b = run("aggregateByKey") {
      pairs.aggregateByKey((0L, 0L))((acc, q) => (acc._1 + q, acc._2 + 1), (x, y) => (x._1 + y._1, x._2 + y._2))
        .mapValues { case (s, n) => s.toDouble / n }.collect().toMap
    }
    println(f"same answer: ${a.keySet == b.keySet && a.forall { case (k, v) => math.abs(v - b(k)) < 1e-9 }}; P002 average ${a("P002")}%.3f")
    spark.stop()
  }
}
