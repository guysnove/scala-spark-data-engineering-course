package apis

import org.apache.spark.{HashPartitioner, Partitioner}

/** A partitioner decides which partition each key goes to. Same partitioner on both sides = no shuffle for the join. */
class RegionPartitioner(regionOf: Map[String, String]) extends Partitioner {
  private val regions = regionOf.values.toSeq.distinct.sorted
  override def numPartitions: Int = regions.size
  override def getPartition(key: Any): Int = regions.indexOf(regionOf(key.toString))
}

object Partitioning {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("partitioning"); val sc = spark.sparkContext
    val sales = sc.textFile("data/sales").filter(!_.startsWith("id")).map(_.split(","))
      .map(a => (a(2), a(4).toInt * a(5).toDouble))                      // (store, revenue)
    println(s"textFile: ${sales.getNumPartitions} partitions, partitioner ${sales.partitioner}")

    val hashed = sales.partitionBy(new HashPartitioner(4)).cache()
    println(s"partitionBy(Hash 4): ${hashed.getNumPartitions} partitions, partitioner ${hashed.partitioner.map(_.getClass.getSimpleName)}")
    println(s"  records per partition: ${hashed.glom().map(_.length).collect().mkString(", ")}")

    val totals = hashed.reduceByKey(_ + _)                               // already partitioned by key: NO shuffle
    println("reduceByKey after partitionBy (its parent is already partitioned by key, so no new shuffle):")
    println(totals.toDebugString)

    val regionOf = sc.textFile("data/stores").filter(!_.startsWith("store")).map(_.split(",")).map(a => a(0) -> a(1)).collect().toMap
    val byRegion = sales.partitionBy(new RegionPartitioner(regionOf))
    println(s"custom RegionPartitioner: ${byRegion.getNumPartitions} partitions, records per partition: ${byRegion.glom().map(_.length).collect().mkString(", ")}")
    println(s"  partition 0 holds stores: ${byRegion.glom().first().map(_._1).distinct.sorted.mkString(",")}")

    println(s"repartition(12): ${sales.repartition(12).getNumPartitions} partitions (full shuffle)")
    println(s"coalesce(2): ${sales.coalesce(2).getNumPartitions} partitions (merges, no shuffle)")
    println(s"coalesce(12): ${sales.coalesce(12).getNumPartitions} partitions (coalesce can't increase without shuffle = true)")
    spark.stop()
  }
}
