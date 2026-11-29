package pipe

import org.apache.spark.sql.{DataFrame, Row, SparkSession}
import org.apache.spark.sql.types.StructType
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.Tag

/** Tests tagged Slow touch files and Delta tables: run them all with `sbt test`, skip them with
  * `sbt "testOnly -- -l pipe.Slow"`. */
object Slow extends Tag("pipe.Slow")

/** The shared fixture: one local SparkSession for the whole test run (starting Spark takes seconds; tests should take
  * milliseconds), small shuffles, UI off, Delta on. Plus helpers to build DataFrames and compare them. */
trait SparkTestSuite extends AnyFunSuite with BeforeAndAfterAll {
  lazy val spark: SparkSession = SparkTestSuite.spark
  import SparkTestSuite._

  /** A DataFrame from rows given as text, with the raw (all-string) schema of the claims files. */
  def rawRows(rows: Seq[String]*): DataFrame = {
    val withFile = rows.map(r => Row.fromSeq(r.padTo(7, null) :+ "test.csv"))
    spark.createDataFrame(spark.sparkContext.parallelize(withFile), Schemas.raw.add("source_file", "string"))
  }

  /** Compare two DataFrames as sets of rows (order ignored), with a readable diff when they differ. */
  def assertSameRows(actual: DataFrame, expected: DataFrame): Unit = {
    val (a, e) = (actual.collect().map(_.toString).sorted.toSeq, expected.collect().map(_.toString).sorted.toSeq)
    if (a != e) fail(s"DataFrames differ.\n  missing:    ${e.diff(a).mkString(", ")}\n  unexpected: ${a.diff(e).mkString(", ")}")
  }
  def assertSchema(actual: StructType, expected: StructType): Unit =
    assert(actual.map(f => (f.name, f.dataType)) == expected.map(f => (f.name, f.dataType)), s"\n  actual:   ${actual.simpleString}\n  expected: ${expected.simpleString}")

  def tempDir(prefix: String): String = java.nio.file.Files.createTempDirectory(prefix).toString
}

object SparkTestSuite {
  lazy val spark: SparkSession = {
    val s = SparkSession.builder().appName("tests").master("local[2]")
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .config("spark.sql.shuffle.partitions", "2")                     // tiny data: 200 partitions would only add overhead
      .config("spark.sql.session.timeZone", "UTC")
      .config("spark.databricks.delta.snapshotPartitions", "2")         // Delta's own log reads: same reason
      .config("spark.ui.enabled", "false").getOrCreate()
    s.sparkContext.setLogLevel("ERROR"); s
  }
}
