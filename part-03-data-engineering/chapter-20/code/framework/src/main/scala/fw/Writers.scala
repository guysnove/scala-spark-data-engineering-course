package fw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Reusable writers. Every mode is idempotent for a re-run of the same input: append is guarded by the file manifest
  * and watermarks (the input isn't read twice), overwrite replaces, merge compares a hash of the row. */
case class WriteResult(written: Long, inserted: Long, updated: Long)

object Writers {
  def write(spark: SparkSession, df: DataFrame, table: String, t: Target): WriteResult = {
    val exists = spark.catalog.tableExists(table)
    def create(x: DataFrame) = { val w = x.write.format("delta"); t.partitionBy.fold(w)(p => w.partitionBy(p)).saveAsTable(table) }
    t.mode match {
      case "append" =>
        if (exists) df.write.format("delta").mode("append").option("mergeSchema", "true").saveAsTable(table) else create(df)
        val n = df.count(); WriteResult(n, n, 0)
      case "overwrite" =>
        df.write.format("delta").mode("overwrite").option("overwriteSchema", "true").saveAsTable(table)
        val n = spark.table(table).count(); WriteResult(n, n, 0)
      case "merge" =>
        val hashed = df.withColumn("_row_hash", sha2(to_json(struct(df.columns.filterNot(_.startsWith("_")).sorted.map(col): _*)), 256))
        if (!exists) create(hashed.limit(0))
        spark.conf.set("spark.databricks.delta.schema.autoMerge.enabled", "true")
        hashed.createOrReplaceTempView("_fw_source")
        val on = t.keys.map(k => s"t.$k = s.$k").mkString(" AND ")
        val m = spark.sql(s"MERGE INTO $table t USING _fw_source s ON $on WHEN MATCHED AND t._row_hash <> s._row_hash THEN UPDATE SET * WHEN NOT MATCHED THEN INSERT *").first()
        val (i, u) = (m.getAs[Long]("num_inserted_rows"), m.getAs[Long]("num_updated_rows"))
        WriteResult(i + u, i, u)
    }
  }
}
