package claims

import org.apache.spark.sql.functions._

/** Every kind of join, first on tiny tables you can check by eye, then on the real data. */
object Joins {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("joins")
    import spark.implicits._
    val claims  = Seq(("C1", "M1"), ("C2", "M2"), ("C3", "M9"), ("C4", null)).toDF("claim_id", "member_id")
    val members = Seq(("M1", "GOLD"), ("M2", "SILVER"), ("M3", "BRONZE")).toDF("member_id", "plan")
    for (how <- Seq("inner", "left", "right", "full", "left_semi", "left_anti")) {
      println(s"$how:"); claims.join(members, Seq("member_id"), how).orderBy("member_id").show()
    }
    // Duplicate keys multiply rows
    val twoPlans = Seq(("M1", "GOLD"), ("M1", "DENTAL")).toDF("member_id", "plan")
    println(s"claims with M1: 1; plans for M1: 2; joined rows: ${claims.filter($"member_id" === "M1").join(twoPlans, "member_id").count()}")
    // Null keys never match, not even each other
    val withNull = Seq((null: String, "x")).toDF("member_id", "v")
    println(s"null = null join: ${claims.filter($"member_id".isNull).join(withNull, "member_id").count()} rows; " +
            s"with <=> : ${claims.filter($"member_id".isNull).join(withNull, claims("member_id") <=> withNull("member_id")).count()} row")

    // On the real data: claims of system A against members and providers
    val a = spark.read.option("header", "true").csv("data/claims_a").transform(Transforms.fromSystemA)
    val mem = spark.read.parquet("data/members")
    val prov = spark.read.option("header", "true").csv("data/providers")
    Common.time("left join members + broadcast providers")(println(f"   rows: ${a.join(mem, Seq("member_id"), "left").join(broadcast(prov), Seq("provider_id"), "left").count()}%,d"))
    println(f"claims (versions) with an unknown member (left_anti): ${a.filter($"member_id".isNotNull).join(mem, Seq("member_id"), "left_anti").count()}%,d")
    println(f"members with at least one claim (left_semi):        ${mem.join(a, Seq("member_id"), "left_semi").count()}%,d of ${mem.count()}%,d")
    spark.stop()
  }
}
