package claims

import org.apache.spark.sql.functions._

/** The practical project: combine two claim systems, clean, validate, deduplicate,
  * and keep the latest valid record for each claim, enriched with member and provider data. */
object ClaimsPipeline {
  import Transforms._
  def main(args: Array[String]): Unit = {
    val spark = Common.session("claims-pipeline")
    val a = spark.read.option("header", "true").csv("data/claims_a").transform(fromSystemA)
    val b = spark.read.json("data/claims_b").transform(fromSystemB)
    val members   = spark.read.parquet("data/members")
    val providers = spark.read.option("header", "true").csv("data/providers")

    val combined = a.unionByName(b).select(Columns.map(col): _*).cache()  // same columns, matched by name
    val deduped  = combined.transform(dropDuplicateVersions).transform(withValidation).cache()
    val current  = deduped.transform(latestValid)
      .join(members, Seq("member_id"), "left")                           // keep claims even if the member is unknown
      .join(broadcast(providers), Seq("provider_id"), "left")
      .withColumn("member_known", col("plan").isNotNull)
      .cache()

    println(f"rows read:            A ${a.count()}%,9d   B ${b.count()}%,9d   combined ${combined.count()}%,d")
    println(f"after dropDuplicates: ${deduped.count()}%,9d  (removed ${combined.count() - deduped.count()}%,d exact or cross-system copies)")
    println("invalid versions by reason:")
    deduped.groupBy("invalid_reason").count().orderBy("invalid_reason").show()
    println(f"distinct claims: ${deduped.select("claim_id").distinct().count()}%,d; with a current valid record: ${current.count()}%,d")
    val noValid = deduped.select("claim_id").distinct().join(current, Seq("claim_id"), "left_anti")
    println(f"claims with no valid version at all (left_anti): ${noValid.count()}%,d, e.g. ${noValid.orderBy("claim_id").limit(3).collect().map(_.getString(0)).mkString(", ")}")
    current.groupBy("status").agg(count(lit(1)).as("claims"), sum("amount").as("amount")).orderBy("status").show()
    println(f"current claims whose member is unknown: ${current.filter(!col("member_known")).count()}%,d")
    current.filter(col("claim_id").isin("C00000013", "C00000097", "C00000100", "C00000105"))
      .select("claim_id", "version", "source", "status", "amount", "plan", "specialty").orderBy("claim_id").show()
    Common.time("write out/current_claims (Parquet, by service month)")(current
      .withColumn("service_month", date_format(col("service_date"), "yyyy-MM"))
      .repartition(col("service_month")).write.mode("overwrite").partitionBy("service_month").parquet("out/current_claims"))
    spark.stop()
  }
}
