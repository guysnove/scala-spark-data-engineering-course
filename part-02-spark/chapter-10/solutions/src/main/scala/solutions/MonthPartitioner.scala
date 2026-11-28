package solutions

import org.apache.spark.Partitioner

/** Independent A: a partitioner that puts each month's sales in its own partition. */
class MonthPartitioner extends Partitioner {
  override def numPartitions: Int = 12
  override def getPartition(key: Any): Int = key.asInstanceOf[String].substring(5, 7).toInt - 1   // "2026-03-14" -> 2
}

object MonthPartitionerApp {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("month-partitioner"); val sc = spark.sparkContext
    val byDate = sc.textFile(s"${Common.Data}/sales").filter(!_.startsWith("id")).map(_.split(",")).map(a => (a(1), a(4).toInt))
    val byMonth = byDate.partitionBy(new MonthPartitioner)
    val sizes = byMonth.mapPartitionsWithIndex((i, it) => Iterator((i + 1, it.size))).collect()
    sizes.foreach { case (m, n) => println(f"month $m%2d: $n%,9d sales") }
    val ok = byMonth.mapPartitionsWithIndex((i, it) => it.map(kv => kv._1.substring(5, 7).toInt == i + 1)).collect().forall(identity)
    println(s"every record is in its month's partition: $ok")
    spark.stop()
  }
}
