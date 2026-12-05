package cloud

class ReplaceSpec extends SparkTestSuite {
  test("creates the table the first time, then replaces its rows, matching columns by name") {
    import spark.implicits._
    spark.sql("DROP TABLE IF EXISTS replace_spec")
    Replace(Seq(("M1", 1L)).toDF("member_id", "claims"), "replace_spec", "parquet")
    Replace(Seq((5L, "M2"), (7L, "M3")).toDF("claims", "member_id"), "replace_spec", "parquet")   // other column order
    assert(spark.table("replace_spec").as[(String, Long)].collect().sorted.toSeq == Seq(("M2", 5L), ("M3", 7L)))
    spark.sql("DROP TABLE replace_spec")
  }
}
