package apis

import org.apache.spark.scheduler.{SparkListener, SparkListenerStageCompleted}
import org.apache.spark.sql.functions._
import java.nio.file.{Files, Paths}

/** The practical project: revenue per region, computed with five APIs. Same answer; compare time, shuffle and plans. */
object Compare {
  def main(args: Array[String]): Unit = {
    val format = args.headOption.getOrElse("csv")                       // csv or parquet
    val spark = Common.session(s"compare-$format"); val sc = spark.sparkContext
    import spark.implicits._
    var shuffled = 0L
    sc.addSparkListener(new SparkListener {
      override def onStageCompleted(e: SparkListenerStageCompleted): Unit = shuffled += e.stageInfo.taskMetrics.shuffleWriteMetrics.bytesWritten
    })
    val salesDF  = if (format == "parquet") spark.read.parquet("data/sales_parquet")
                   else spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales")
    val storesDF = spark.read.option("header", "true").schema(Common.StoresSchema).csv("data/stores")

    // 1. RDD API: functions on tuples; Spark sees only opaque code
    def rdd(): Map[String, Double] = {
      val regionOf = sc.broadcast(sc.textFile("data/stores").filter(!_.startsWith("store")).map(_.split(",")).map(a => a(0) -> a(1)).collect().toMap)
      val lines =                                                        // (store, quantity, price) for each sale
        if (format == "parquet") salesDF.rdd.map(r => (r.getString(2), r.getInt(4), r.getDouble(5)))   // RDD[Row] from Parquet
        else sc.textFile("data/sales").filter(!_.startsWith("id")).map(_.split(",")).map(a => (a(2), a(4).toInt, a(5).toDouble))
      lines.filter(_._2 > 0)
        .map { case (store, q, p) => (regionOf.value(store), q * p) }
        .reduceByKey(_ + _).collect().toMap
    }
    // 2. DataFrame API: column expressions; Catalyst can optimise everything (a def: a fresh query for every run)
    def df() = salesDF.filter(col("quantity") > 0).join(storesDF, "store")
      .groupBy("region").agg(sum(col("quantity") * col("price")).as("revenue"))
    // 3. Spark SQL: the same plan as the DataFrame
    salesDF.createOrReplaceTempView("sales"); storesDF.createOrReplaceTempView("stores")
    def sql() = spark.sql("""SELECT region, SUM(quantity * price) AS revenue
                          |FROM sales JOIN stores USING (store) WHERE quantity > 0 GROUP BY region""".stripMargin)
    // 4. Typed Dataset with lambdas: type-safe, but each lambda is a black box to the optimiser
    val salesDS = salesDF.as[Sale]; val storesDS = storesDF.as[Store]
    def dsTyped() = salesDS.filter(s => s.quantity > 0)
      .joinWith(storesDS, salesDS("store") === storesDS("store"))
      .map { case (s, st) => (st.region, s.quantity * s.price) }
      .groupByKey(_._1).mapValues(_._2).reduceGroups(_ + _)
    // 5. Typed Dataset with column expressions: types where they help, optimised like a DataFrame
    def dsCols() = salesDS.filter($"quantity" > 0).join(storesDS, "store")
      .groupBy($"region").agg(sum($"quantity" * $"price").as[Double].as("revenue"))

    val runs = Seq[(String, () => Map[String, Double])](
      "RDD"                    -> (() => rdd()),
      "DataFrame"              -> (() => df().collect().map(r => r.getString(0) -> r.getDouble(1)).toMap),
      "Spark SQL"              -> (() => sql().collect().map(r => r.getString(0) -> r.getDouble(1)).toMap),
      "Dataset (lambdas)"      -> (() => dsTyped().collect().toMap),
      "Dataset (columns)"      -> (() => dsCols().collect().map(r => r.getString(0) -> r.getDouble(1)).toMap))

    runs.foreach { case (_, f) => f() }                                  // warm-up: JIT, file cache
    println(f"${"API"}%-20s ${"run 1"}%7s ${"run 2"}%7s ${"run 3"}%7s ${"shuffle"}%10s  result")
    var reference: Map[String, Double] = null
    for ((name, f) <- runs) {
      var result: Map[String, Double] = null
      val times = (1 to 3).map { _ => shuffled = 0; val t0 = System.nanoTime(); result = f(); (System.nanoTime() - t0) / 1e9 }
      Thread.sleep(300)
      if (reference == null) reference = result
      val same = result.keySet == reference.keySet && result.forall { case (k, v) => math.abs(v - reference(k)) < 1e-3 }
      println(f"$name%-20s ${times(0)}%6.2fs ${times(1)}%6.2fs ${times(2)}%6.2fs ${shuffled / 1024.0}%8.1f KB  ${if (same) "same" else "DIFFERENT"}")
    }
    println(f"East revenue: ${reference("East")}%,.2f")

    Files.createDirectories(Paths.get(s"out/plans/$format"))
    for ((name, q) <- Seq("dataframe" -> df(), "sql" -> sql(), "dataset-lambdas" -> dsTyped(), "dataset-columns" -> dsCols())) {
      q.collect()                                                        // run it, so the plan file shows the final plan
      Files.writeString(Paths.get(s"out/plans/$format/$name.txt"), q.queryExecution.executedPlan.toString)
    }
    Files.writeString(Paths.get(s"out/plans/$format/dataframe-optimized.txt"), df().queryExecution.optimizedPlan.toString)
    println(s"plans written to out/plans/$format/")
    spark.stop()
  }
}
