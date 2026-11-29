package dq

import org.apache.spark.sql.functions._

/** Three kinds of duplicate: exact copies, the same key with different content, and the same claim sent twice under two keys. */
object Duplicates {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("duplicates", delta = false)
    val df = spark.read.option("primitivesAsString", "true").json("data/incoming/claims_2026-11-02")
    val n = df.count()
    val exact = n - df.dropDuplicates().count()
    val keys = df.groupBy("claim_id").agg(count(lit(1)).as("copies"), countDistinct(to_json(struct(df.columns.toSeq.map(col): _*))).as("versions"))
    println(f"rows $n%,d; exact duplicate rows $exact%,d; claim_ids with >1 row ${keys.filter("copies > 1").count()}%,d, of which with DIFFERENT content ${keys.filter("versions > 1").count()}%,d")
    println("-- an exact duplicate:")
    df.join(keys.filter("copies > 1").limit(1), "claim_id").select("claim_id", "member_id", "service_date", "billed", "status").show(false)
    println("-- the same claim under two different claim_ids? (same member, provider, date, diagnosis and amount)")
    val probable = df.dropDuplicates().groupBy("member_id", "provider_id", "service_date", "diagnosis_code", "billed")
      .agg(collect_set("claim_id").as("claim_ids")).filter(size(col("claim_ids")) > 1)
    println(f"probable duplicates across keys: ${probable.count()}%,d")
    probable.show(3, false)
    spark.stop()
  }
}
