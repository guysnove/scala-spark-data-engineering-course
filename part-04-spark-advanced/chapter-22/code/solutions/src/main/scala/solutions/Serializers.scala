package solutions

import opt.{ClaimRow, Common, Metrics}
import org.apache.spark.sql.functions._

/** Independent C: Java vs Kryo serialization in a shuffle of objects. The serializer is fixed when Spark starts,
  * so run twice: runMain solutions.Serializers java / runMain solutions.Serializers kryo */
object Serializers {
  def main(args: Array[String]): Unit = {
    val ser = args.head
    val spark = Common.session("serializers-" + ser, if (ser == "kryo") Map("spark.serializer" -> "org.apache.spark.serializer.KryoSerializer",
      "spark.kryo.classesToRegister" -> "opt.ClaimRow,java.math.BigDecimal,java.sql.Date") else Map())
    import spark.implicits._
    spark.conf.set("spark.sql.adaptive.enabled", "false")
    val rdd = spark.read.parquet(Common.claims).drop("notes").withColumn("notes", lit("")).as[ClaimRow].rdd
    Metrics.header()
    for (i <- 1 to 2) {                                                                   // run 1 warms up the JVM
      val (n, r) = Metrics.measure(spark, s"$ser: groupBy member (objects), run $i") {
        rdd.map(c => (c.member_id, c)).groupByKey(8).mapValues(_.size).count()
      }
      Metrics.line(r)
    }
    spark.stop()
  }
}
