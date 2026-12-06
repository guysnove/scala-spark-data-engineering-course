package obs

import cloud.SparkTestSuite
import org.apache.spark.sql.functions._

/** The listener on a local Spark session: stages are attributed to the step that ran them, and the numbers
  * are real enough to set a performance budget a test can enforce. */
class StageMetricsSpec extends SparkTestSuite {
  private def measured[T](f: => T): StageMetrics = {
    val m = new StageMetrics; spark.sparkContext.addSparkListener(m)
    try { f; m.awaitQuiet(); m } finally { spark.sparkContext.removeSparkListener(m); spark.sparkContext.setJobDescription(null) }
  }
  private def claims = spark.range(0, 20000).select((col("id") % 500).as("member"), (col("id") % 97).cast("double").as("amount"))

  test("every stage is labelled with the step (job description) that caused it") {
    val m = measured {
      spark.sparkContext.setJobDescription("count"); claims.count()
      spark.sparkContext.setJobDescription("aggregate"); claims.groupBy("member").agg(sum("amount")).collect()
    }
    assert(m.rows.map(_.phase).toSet == Set("count", "aggregate"))
    assert(m.rows.forall(r => r.tasks > 0 && r.failedTasks == 0))
    val agg = m.rows.filter(_.phase == "aggregate")
    assert(agg.map(_.shuffleWriteBytes).sum > 0, "a groupBy shuffles")
  }

  test("performance budget: the aggregate stays within 2 shuffle stages and no spill") {
    val m = measured { spark.sparkContext.setJobDescription("aggregate"); claims.groupBy("member").agg(sum("amount")).collect() }
    val shuffles = m.rows.count(_.shuffleWriteBytes > 0)
    assert(shuffles <= 2, s"$shuffles shuffle stages"); assert(m.rows.map(_.spillDiskBytes).sum == 0)
  }

  test("a regression the budget catches: an extra repartition adds a shuffle stage") {
    def shuffleStages(f: => Unit) = measured { spark.sparkContext.setJobDescription("x"); f }.rows.count(_.shuffleWriteBytes > 0)
    val before = shuffleStages(claims.groupBy("member").agg(sum("amount")).collect())
    val after = shuffleStages(claims.repartition(16).groupBy("member").agg(sum("amount")).collect())
    assert(after == before + 1, s"before $before, after $after")
  }
}
