package lake

import org.apache.spark.sql.{DataFrame, SparkSession}

object Common {
  /** A local Spark session. With delta = true, Delta Lake is switched on: its SQL extension (MERGE, VACUUM, ...) and catalog.
    * The SQL-only programs use delta = false: on the course machine, Delta 4.4.1's extension stopped SQL parameters
    * (`:name` / `?`) from being bound on Spark 4.2.1, so we keep plain Spark where Delta isn't needed. */
  def session(name: String, delta: Boolean = true): SparkSession = {
    var b = SparkSession.builder().appName(name).master("local[2]")
    if (delta) b = b.config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
    val s = b
      .config("spark.sql.shuffle.partitions", "8")
      .config("spark.sql.session.timeZone", "UTC")             // timestamps are read and shown in UTC
      .config("spark.sql.warehouse.dir", new java.io.File("spark-warehouse").getAbsolutePath)  // where managed tables live
      .enableHiveSupport()                                     // table names survive between runs (metastore_db/)
      .getOrCreate()
    s.sparkContext.setLogLevel("ERROR"); s
  }
  def time[A](label: String)(body: => A): A = {
    val t0 = System.nanoTime(); val r = body; println(f"$label%-46s ${(System.nanoTime() - t0) / 1e9}%6.2f s"); r
  }
  /** Register the generated history tables as temporary views: customers, products, orders, order_lines. */
  def views(spark: SparkSession): Unit =
    Seq("customers", "products", "orders", "order_lines").foreach(t => spark.read.parquet(s"data/history/$t").createOrReplaceTempView(t))
  def sql(spark: SparkSession, q: String, n: Int = 20): DataFrame = { val df = spark.sql(q); df.show(n, truncate = false); df }
}
