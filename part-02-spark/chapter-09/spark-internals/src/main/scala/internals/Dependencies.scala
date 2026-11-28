package internals

import org.apache.spark.sql.SparkSession

/** Narrow and wide dependencies, with the RDD API: where Spark must shuffle, and what it costs. */
object Dependencies {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("dependencies").getOrCreate()
    val sc = spark.sparkContext
    val report = new StageReport; sc.addSparkListener(report)

    val lines = sc.textFile("data/sales")
    val pairs = lines.filter(!_.startsWith("id"))
      .map { l => val a = l.split(","); (a(2), a(4).toInt) }          // (store, quantity)
    val sold  = pairs.filter(_._2 > 0)                                 // narrow: each partition on its own

    val totals  = sold.reduceByKey(_ + _)                              // wide: all values of a key must meet
    val grouped = sold.groupByKey().mapValues(_.sum)                   // wide too, but moves every value

    println(s"partitions: lines ${lines.getNumPartitions}, sold ${sold.getNumPartitions}, totals ${totals.getNumPartitions}")
    println(s"sold depends on    : ${sold.dependencies.map(_.getClass.getSimpleName).mkString}")
    println(s"totals depends on  : ${totals.dependencies.map(_.getClass.getSimpleName).mkString}")
    println("\nlineage of totals (each indentation step = a new stage):")
    println(totals.toDebugString)

    sc.setJobDescription("reduceByKey"); val a = totals.collect()
    sc.setJobDescription("groupByKey");  val b = grouped.collect()
    println(s"\nsame answer: ${a.toMap == b.toMap} (${a.length} stores)")
    Thread.sleep(500); report.print()
    spark.stop()
  }
}
