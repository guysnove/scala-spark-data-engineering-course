package apis

import org.apache.spark.storage.StorageLevel

/** Three persisted datasets, kept alive so we can look at the Spark UI's Storage tab (http://localhost:4040/storage/). */
object StorageTab {
  def main(args: Array[String]): Unit = {
    val hold = args.headOption.map(_.toInt).getOrElse(60)
    val spark = Common.session("storage-tab"); val sc = spark.sparkContext
    def parsed() = sc.textFile("data/sales").filter(!_.startsWith("id")).map(_.split(","))
      .map(a => (a(2), a(3), a(4).toInt, a(5).toDouble))
    val df = spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales")
    df.cache().count()                                                  // a DataFrame: binary rows, columnar cache
    parsed().setName("sales tuples (MEMORY_ONLY_SER)").persist(StorageLevel.MEMORY_ONLY_SER).count()
    parsed().setName("sales tuples (MEMORY_ONLY)").persist(StorageLevel.MEMORY_ONLY).count()
    for (i <- sc.getRDDStorageInfo)
      println(f"${i.name.take(40)}%-40s ${i.storageLevel.description}%-38s ${i.numCachedPartitions}/${i.numPartitions} partitions  ${i.memSize / 1048576.0}%6.1f MB")
    println(s"Storage tab: ${sc.uiWebUrl.getOrElse("-")}/storage/ for $hold s"); Thread.sleep(hold * 1000L)
    spark.stop()
  }
}
