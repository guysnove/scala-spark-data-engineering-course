package cloud

import org.apache.spark.sql.SparkSession

/** Why is the JDBC publish slow? Measure instead of guessing.
  *  1. the network: the time of 20 tiny round trips (SELECT 1) from the cluster to Azure SQL;
  *  2. the same gold data written three ways, to scratch tables: Spark's defaults; bigger batches as bulk copy;
  *     bulk copy from 4 parallel connections. Each variant is timed and its row count checked. */
object SqlBench {
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate()
    val base = s"jdbc:sqlserver://${a("server")}.database.windows.net:1433;database=${a("database")};encrypt=true;trustServerCertificate=false;loginTimeout=60"
    def props = { val p = new java.util.Properties(); p.put("user", a("user")); p.put("password", spark.conf.get("spark.claims.sql.password"))
                  p.put("driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver"); p }

    val c = java.sql.DriverManager.getConnection(base, props); val st = c.createStatement()
    st.executeQuery("SELECT 1").close()                                          // warm up (and wake the database if paused)
    val rtt = (1 to 20).map { _ => val t0 = System.nanoTime(); st.executeQuery("SELECT 1").close(); (System.nanoTime() - t0) / 1e6 }.sorted
    Log("event" -> "round_trip", "median_ms" -> f"${rtt(10)}%.1f", "min_ms" -> f"${rtt.head}%.1f", "max_ms" -> f"${rtt.last}%.1f")
    c.close()

    val gold = spark.table(s"${a("catalog")}.gold.member_month").cache(); val n = gold.count()
    // order and variants from --variants (default: all), so one factor at a time can be compared
    val all = Map("defaults" -> ("", 1000, 1), "defaults_x4" -> ("", 1000, 4), "bulk_5000_x1" -> (";useBulkCopyForBatchInsert=true", 5000, 1),
                  "bulk_20000_x1" -> (";useBulkCopyForBatchInsert=true", 20000, 1), "bulk_20000_x4" -> (";useBulkCopyForBatchInsert=true", 20000, 4))
    val variants = a.get("variants").getOrElse("defaults,bulk_5000_x1,bulk_20000_x4").split(",").toSeq.map(v => (v, all(v)._1, all(v)._2, all(v)._3))
    for ((name, extra, batch, parts) <- variants) {
      val t0 = System.currentTimeMillis()
      gold.repartition(parts).write.mode("overwrite").option("batchsize", batch.toString).jdbc(base + extra, s"dbo.bench_$name", props)
      val ms = System.currentTimeMillis() - t0
      val back = spark.read.jdbc(base, s"(SELECT COUNT(*) AS n FROM dbo.bench_$name) q", props).first().getInt(0)
      Log("event" -> "jdbc_write", "variant" -> name, "batchsize" -> batch, "connections" -> parts, "rows" -> n, "rows_in_sql" -> back,
        "ms" -> ms, "rows_per_s" -> (n * 1000 / math.max(ms, 1)))
    }
  }
}
