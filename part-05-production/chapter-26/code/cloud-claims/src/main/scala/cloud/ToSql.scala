package cloud

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Publishes gold to Azure SQL Database over JDBC, for applications that need a relational database, then reads it back
  * and reconciles. The password is never a parameter: the job cluster gets it from a Databricks secret scope
  * (spark_conf "spark.claims.sql.password" = "{{secrets/claims/sql-password}}"), and Databricks redacts it in logs. */
object ToSql {
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate()
    val url = s"jdbc:sqlserver://${a("server")}.database.windows.net:1433;database=${a("database")};encrypt=true;trustServerCertificate=false;loginTimeout=60" +
      (if (a.get("bulk").contains("false")) "" else ";useBulkCopyForBatchInsert=true")   // the driver sends batches as a bulk copy
    val props = new java.util.Properties()
    props.put("user", a("user")); props.put("password", spark.conf.get("spark.claims.sql.password"))
    props.put("driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver")

    val gold = spark.table(s"${a("catalog")}.gold.member_month")
    val t0 = System.currentTimeMillis()
    // measured in SqlBench (Chapter 26): bulk copy + 20,000-row batches + 4 connections wrote 68,370 rows in ~4 s;
    // Spark's defaults (1,000-row batches, one connection) took ~193 s
    gold.repartition(4).write.mode("overwrite").option("truncate", "true").option("batchsize", "20000")
      .jdbc(url, a("table"), props)
    val writeMs = System.currentTimeMillis() - t0
    val back = spark.read.jdbc(url, a("table"), props)
    val (n1, p1) = { val r = gold.agg(count("*"), sum("paid")).first(); (r.getLong(0), r.getDecimal(1)) }
    val (n2, p2) = { val r = back.agg(count("*"), sum("paid")).first(); (r.getLong(0), r.getDecimal(1)) }
    Log("event" -> "to_sql", "table" -> a("table"), "gold_rows" -> n1, "sql_rows" -> n2, "gold_paid" -> p1.toPlainString, "sql_paid" -> p2.toPlainString, "write_ms" -> writeMs, "bulk_copy" -> !a.get("bulk").contains("false"))
    require(n1 == n2 && p1.compareTo(p2) == 0, s"Azure SQL does not match gold: $n2 rows / $p2 vs $n1 / $p1")
  }
}
