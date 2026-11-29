package claims

import org.apache.spark.sql.functions._

/** UDFs: your own Scala function as a column expression. Convenient, but a black box to the optimiser. */
object Udfs {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("udfs")
    val a = spark.read.option("header", "true").csv("data/claims_a").cache()
    a.count()

    // The same cleaning as a UDF and with built-in functions
    val parseMoney = udf((s: String) => if (s == null) None else scala.util.Try(BigDecimal(s.replaceAll("[$,]", ""))).toOption)
    val viaUdf     = a.select(col("claim_id"), parseMoney(col("billed")).as("amount"))
    val viaBuiltin = a.select(col("claim_id"), Transforms.money("billed").as("amount"))
    println(s"same result: ${viaUdf.filter(col("amount") > 100).count() == viaBuiltin.filter(col("amount") > 100).count()}")
    for (_ <- 1 to 2) {                                                  // run twice: the second run is warm
      Common.time("UDF:      sum of amounts")(viaUdf.agg(sum("amount")).collect())
      Common.time("built-in: sum of amounts")(viaBuiltin.agg(sum("amount")).collect())
    }
    // In the plan, a UDF is an opaque call; built-ins are expressions Spark understands (and can generate code for)
    println(viaUdf.filter(col("amount") > 100).queryExecution.optimizedPlan.toString.split("\n").find(_.contains("Filter")).getOrElse("").trim.take(110))
    println(viaBuiltin.filter(col("amount") > 100).queryExecution.optimizedPlan.toString.split("\n").find(_.contains("Filter")).getOrElse("").trim.take(110))

    // UDFs can be registered for SQL too
    spark.udf.register("initials", (s: String) => s.split(" ").map(_.head).mkString)
    spark.sql("SELECT initials('Provider General Practice') AS i").show()
    spark.stop()
  }
}
