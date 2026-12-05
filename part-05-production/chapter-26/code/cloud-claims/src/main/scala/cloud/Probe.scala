package cloud

import org.apache.spark.sql.SparkSession

/** What is really on the cluster? Versions of everything the JAR depends on, read at run time, not assumed.
  * Output: printed (driver log) and written to <catalog>.ops.environment. */
object Probe {
  private def tryOr(f: => String): String = try f catch { case _: Throwable => "unavailable" }

  def facts(spark: SparkSession): Seq[(String, String)] = {
    val conf = (k: String) => spark.conf.getOption(k).getOrElse("unset")
    val jdbc = tryOr { val d = Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver").getDeclaredConstructor().newInstance().asInstanceOf[java.sql.Driver]; s"${d.getMajorVersion}.${d.getMinorVersion}" }
    val who = spark.sql("SELECT current_user() AS u, current_catalog() AS c").first()
    Seq(
      "databricks_runtime" -> conf("spark.databricks.clusterUsageTags.sparkVersion"),
      "spark" -> spark.version,
      "scala" -> scala.util.Properties.versionNumberString,
      "java" -> s"${System.getProperty("java.version")} (${System.getProperty("java.vendor")})",
      "delta" -> "bundled with the runtime (no delta-spark JAR in our build)",
      "mssql_jdbc_driver" -> jdbc,
      "node_type" -> conf("spark.databricks.clusterUsageTags.clusterNodeType"),
      "cores_available" -> spark.sparkContext.defaultParallelism.toString,
      "driver_memory_max" -> s"${Runtime.getRuntime.maxMemory() / (1024 * 1024)} MB",
      "spark.master" -> spark.sparkContext.master,
      "current_user" -> who.getString(0),
      "current_catalog" -> who.getString(1))
  }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate()
    val f = facts(spark)
    f.foreach { case (k, v) => println(f"$k%-20s $v") }
    import spark.implicits._
    f.toDF("item", "value").withColumn("checked_at", org.apache.spark.sql.functions.current_timestamp())
      .write.format("delta").mode("overwrite").saveAsTable(s"${a("catalog")}.ops.environment")
  }
}
