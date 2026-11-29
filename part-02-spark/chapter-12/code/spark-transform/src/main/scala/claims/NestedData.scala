package claims

import org.apache.spark.sql.functions._

/** Arrays and structs: build them, look inside them, explode them, and transform them without exploding. */
object NestedData {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("nested-data")
    val b = spark.read.json("data/claims_b").filter(col("claimId").isin("C00000002", "C00000004", "C00000006"))
    b.printSchema()
    b.select("claimId", "ver", "diagnoses").show(truncate = false)

    b.select(col("claimId"), col("ver"),
        size(col("diagnoses")).as("n"), element_at(col("diagnoses"), 1).as("first"),
        array_contains(col("diagnoses"), "I10").as("has_I10"),
        transform(col("diagnoses"), d => split(d, "\\.").getItem(0)).as("categories"),      // higher-order: per element
        filter(col("diagnoses"), d => d.startsWith("E") || d.startsWith("I")).as("E_or_I"))
      .show(truncate = false)

    // explode: one row per element; posexplode adds the position
    b.filter(col("ver") === 1).select(col("claimId"), posexplode(col("diagnoses")).as(Seq("pos", "code"))).show()

    // structs: group related columns; reach inside with a dot
    val withStruct = b.select(col("claimId"), struct(col("memberId").as("member"), col("providerId").as("provider")).as("parties"), col("amount"))
    withStruct.printSchema()
    withStruct.select(col("claimId"), col("parties.provider"), col("amount")).show(3)

    // collect_list: the opposite of explode (rows -> an array)
    b.groupBy("claimId").agg(collect_list(col("status")).as("history"), max("ver").as("versions")).orderBy("claimId").show(truncate = false)

    // to_json / from_json: nested values to and from JSON text
    val asJson = withStruct.select(col("claimId"), to_json(col("parties")).as("json")).limit(1)
    asJson.show(truncate = false)
    asJson.select(from_json(col("json"), lit("member STRING, provider STRING")).as("parsed")).select("parsed.*").show()
    spark.stop()
  }
}
