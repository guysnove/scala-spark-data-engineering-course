package apis

import org.apache.spark.storage.StorageLevel

/** Persisting an RDD: keep computed partitions for reuse. Each storage level trades memory, CPU and disk. */
object Persistence {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("persistence"); val sc = spark.sparkContext
    def parsed() = sc.textFile("data/sales").filter(!_.startsWith("id")).map(_.split(","))
      .map(a => (a(2), a(3), a(4).toInt, a(5).toDouble))                 // (store, product, quantity, price)

    val plain = parsed()
    Common.time("no persist: count #1")(plain.count())
    Common.time("no persist: count #2 (recomputed)")(plain.count())

    for ((name, level) <- Seq("MEMORY_ONLY" -> StorageLevel.MEMORY_ONLY, "MEMORY_ONLY_SER" -> StorageLevel.MEMORY_ONLY_SER,
                              "MEMORY_AND_DISK" -> StorageLevel.MEMORY_AND_DISK, "DISK_ONLY" -> StorageLevel.DISK_ONLY)) {
      val rdd = parsed().setName(name).persist(level)                     // cache() = persist(MEMORY_ONLY)
      Common.time(s"$name: count #1 (compute + store)")(rdd.count())
      Common.time(s"$name: count #2 (read stored)")(rdd.count())
      val info = sc.getRDDStorageInfo.find(_.id == rdd.id).get
      println(f"   cached partitions ${info.numCachedPartitions}/${info.numPartitions}, memory ${info.memSize / 1048576.0}%.1f MB, disk ${info.diskSize / 1048576.0}%.1f MB")
      rdd.unpersist(blocking = true)
    }
    spark.stop()
  }
}
