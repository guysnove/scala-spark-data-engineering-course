package opt

import org.apache.spark.sql.functions._
import org.apache.spark.storage.StorageLevel

case class Claim(claim_id: String, member_id: String, provider_id: String, amount: java.math.BigDecimal, category: String)

/** Memory, caching, serialization and garbage collection: how big the same data is in each storage form,
  * and what reusing it costs with and without a cache. Run with the serializer to use: java (default) or kryo. */
object Memory {
  def main(args: Array[String]): Unit = {
    val ser = args.headOption.getOrElse("java")
    val spark = Common.session("memory-" + ser, if (ser == "kryo") Map("spark.serializer" -> "org.apache.spark.serializer.KryoSerializer",
      "spark.kryo.registrator" -> "opt.Registrator") else Map())
    import spark.implicits._
    val sc = spark.sparkContext
    val mm = sc.getExecutorMemoryStatus.head._2
    println(f"serializer: ${sc.getConf.get("spark.serializer", "org.apache.spark.serializer.JavaSerializer").split('.').last}; " +
      f"storage memory available: ${Common.mb(mm._1)} (heap ${Common.mb(Runtime.getRuntime.maxMemory)})")
    val claims = spark.read.parquet(Common.claims).select("claim_id", "member_id", "provider_id", "amount", "category")

    def stored(label: String)(persist: => Unit): Unit = {
      persist
      val infos = sc.getRDDStorageInfo
      val (memSize, diskSize) = (infos.map(_.memSize).sum, infos.map(_.diskSize).sum)
      println(f"$label%-44s in memory ${Common.mb(memSize)}%10s   on disk ${Common.mb(diskSize)}%9s")
      spark.catalog.clearCache(); sc.getPersistentRDDs.values.foreach(_.unpersist(blocking = true))
    }
    println("-- the same 3,000,000 rows (5 columns), stored different ways; Parquet on disk: see make-data")
    stored("DataFrame cache() (columnar, compressed)") { claims.cache().count() }
    stored("DataFrame persist(DISK_ONLY)") { claims.persist(StorageLevel.DISK_ONLY).count() }
    stored("RDD of case classes, MEMORY_ONLY (objects)") { claims.as[Claim].rdd.persist(StorageLevel.MEMORY_ONLY).count() }
    stored(s"RDD of case classes, MEMORY_ONLY_SER ($ser)") { claims.as[Claim].rdd.persist(StorageLevel.MEMORY_ONLY_SER).count() }

    println("-- reusing a result three times: recompute vs cache")
    val heavy = claims.groupBy("member_id", "category").agg(sum("amount").as("paid"), count("*").as("n"))
    Metrics.header()
    for (cache <- Seq(false, true)) {
      val (_, r) = Metrics.measure(spark, if (cache) "cached, then 3 actions" else "no cache, 3 actions") {
        val d = if (cache) heavy.cache() else heavy
        d.agg(sum("paid")).collect(); d.filter(col("n") > 2).count(); d.groupBy("category").count().collect()
      }
      Metrics.line(r); spark.catalog.clearCache()
    }
    println("-- garbage collection: a job that keeps 3 million objects alive vs one that streams them")
    val (_, r1) = Metrics.measure(spark, "RDD of objects, cached, counted twice") {
      val rdd = claims.as[Claim].rdd.persist(StorageLevel.MEMORY_ONLY); rdd.count(); rdd.map(_.amount.doubleValue).sum(); rdd.unpersist(true)
    }
    val (_, r2) = Metrics.measure(spark, "DataFrame, no cache, same two actions") {
      claims.count(); claims.agg(sum("amount")).collect()
    }
    Metrics.header(); Metrics.line(r1); Metrics.line(r2)
    spark.stop()
  }
}

/** Kryo is faster and more compact when it knows the classes in advance: registering them avoids writing class names. */
class Registrator extends org.apache.spark.serializer.KryoRegistrator {
  def registerClasses(k: com.esotericsoftware.kryo.Kryo): Unit = { k.register(classOf[Claim]); k.register(classOf[java.math.BigDecimal]) }
}
