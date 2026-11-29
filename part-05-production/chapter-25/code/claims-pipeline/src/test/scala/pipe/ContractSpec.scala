package pipe

import org.apache.spark.sql.functions._

/** Schema and contract tests. Input: the producer's sample files must match the agreed contract. Output: silver and gold
  * must keep the shape consumers rely on. A failure here means "talk to the other team", not "fix the test". */
class ContractSpec extends SparkTestSuite {
  val contract = scala.io.Source.fromResource("contracts/claims_v1.json").mkString
  val contractColumns = "\"columns\": \\[([^\\]]*)\\]".r.findFirstMatchIn(contract).get.group(1).split(",").map(_.trim.replace("\"", "")).toSeq

  test("the input contract and the code agree on the columns") { assert(Schemas.raw.fieldNames.toSeq == contractColumns) }

  test("every sample file from the producer has exactly the contracted header") {
    val dir = getClass.getResource("/fixtures").getPath
    for (f <- new java.io.File(dir).listFiles().filter(_.getName.endsWith(".csv"))) {
      val header = scala.io.Source.fromFile(f).getLines().next().split(",").toSeq
      assert(header == contractColumns, s"${f.getName}: header $header")
    }
  }

  test("silver output has the contracted schema: names and types, in order") {
    val s = Transform.toSilver(Transform.parse(rawRows(Seq("C1", "1", "M1", "2026-10-03", "1", "PAID", "2026-11-01 08:00:00"))))
    assertSchema(s.schema, Schemas.silver)
  }

  test("gold output has the contracted schema") {
    val s = Transform.toSilver(Transform.parse(rawRows(Seq("C1", "1", "M1", "2026-10-03", "1", "PAID", "2026-11-01 08:00:00"))))
    assertSchema(Transform.gold(s).schema, Schemas.gold)
  }
}

/** Property-style tests: instead of one hand-written example, many generated datasets (fixed seeds, so failures are
  * reproducible), each checked against properties that must always hold. */
class PropertySpec extends SparkTestSuite {
  def randomClaims(seed: Int) = {
    val r = new scala.util.Random(seed)
    val rows = (1 to 40).map { _ =>
      Seq(s"C${r.nextInt(8)}", s"${1 + r.nextInt(3)}", s"M${r.nextInt(3)}", "2026-10-0" + (1 + r.nextInt(9)),
        if (r.nextInt(10) == 0) "-1" else s"${r.nextInt(500)}.00", Schemas.statuses(r.nextInt(4)), s"2026-11-01 0${r.nextInt(10)}:00:00")
    }
    Transform.parse(rawRows(rows: _*))
  }

  for (seed <- 1 to 12) test(s"properties of latest() hold for generated data, seed $seed") {
    val in = randomClaims(seed); val out = Transform.latest(in)
    assert(out.count() == in.select("claim_id").distinct().count(), "one row per claim")
    assertSameRows(Transform.latest(out), out)                                         // idempotent
    val maxVersion = in.groupBy("claim_id").agg(max("version").as("v"))
    assert(out.join(maxVersion, "claim_id").filter(col("version") =!= col("v")).isEmpty, "always the highest version")
  }
}

/** Data quality tests: assertions about a whole output, the same checks a pipeline can run on every load. */
class QualitySpec extends SparkTestSuite {
  test("after a full run on the fixtures, silver satisfies every quality rule", Slow) {
    val lake = tempDir("quality")
    Pipeline.run(spark, getClass.getResource("/fixtures").getPath, lake, "2026-11-01", "2026-11-02")
    val s = spark.read.format("delta").load(s"$lake/silver")
    assert(s.filter(col("claim_id").isNull || col("member_id").isNull || col("amount").isNull).isEmpty, "no null keys or amounts")
    assert(s.filter(col("amount") < 0).isEmpty, "no negative amounts")
    assert(s.groupBy("claim_id").count().filter(col("count") > 1).isEmpty, "claim_id is unique")
    assert(s.filter(!col("status").isin(Schemas.statuses: _*)).isEmpty, "known statuses only")
  }
}
