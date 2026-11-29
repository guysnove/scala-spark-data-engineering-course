package solutions

import ingest._

/** Independent C: read a table over JDBC with 1 connection vs 4 parallel range queries on the key. */
object ParallelJdbc {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("parallel-jdbc", delta = false)
    def reader = spark.read.format("jdbc").option("url", Secrets.jdbcUrl).option("user", Secrets.get("DB_USER")).option("password", Secrets.get("DB_PASSWORD"))
      .option("dbtable", "payments").option("fetchsize", "5000")
    for (_ <- 1 to 2) {
      val one = reader.load(); Common.time(s"1 connection   (${one.rdd.getNumPartitions} partition)")(one.agg(org.apache.spark.sql.functions.sum("amount")).collect())
      val four = reader.option("partitionColumn", "payment_id").option("lowerBound", "1").option("upperBound", "24000").option("numPartitions", "4").load()
      Common.time(s"4 connections  (${four.rdd.getNumPartitions} partitions)")(four.agg(org.apache.spark.sql.functions.sum("amount")).collect())
    }
    val four = reader.option("partitionColumn", "payment_id").option("lowerBound", "1").option("upperBound", "24000").option("numPartitions", "4").load()
    println("rows per partition: " + four.rdd.mapPartitions(it => Iterator(it.size)).collect().mkString(", "))
    spark.stop()
  }
}
