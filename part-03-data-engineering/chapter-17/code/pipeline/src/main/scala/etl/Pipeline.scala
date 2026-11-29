package etl

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** The orchestrator. Reads conf/pipeline.json, orders the steps by their dependencies, and runs them for a batch date or
  * a range of dates (a backfill). Records every step run (ops.step_runs) and what it read and wrote (ops.lineage).
  *   sbt "runMain etl.Pipeline plan"
  *   sbt "runMain etl.Pipeline run 2026-11-01"              steps already SUCCEEDED for a date are not run again
  *   sbt "runMain etl.Pipeline run 2026-11-02:2026-11-05"   a range of batch dates
  *   sbt "runMain etl.Pipeline run 2026-11-04 --force"      reprocess: run every step again
  *   sbt "runMain etl.Pipeline status | report | lineage"
  * FAIL_STEP=step@date makes that step fail, to practise recovery. */
object Pipeline {
  def main(args: Array[String]): Unit = {
    val conf = Config.load()
    args.toList match {
      case "plan" :: Nil => plan(conf)
      case cmd :: rest =>
        val spark = Common.session("pipeline")
        Seq("bronze", "silver", "gold", "ops").foreach(db => spark.sql(s"CREATE DATABASE IF NOT EXISTS $db"))
        cmd match {
          case "run" => val ok = run(spark, conf, dates(rest.head), rest.contains("--force")); if (!ok) { spark.stop(); sys.exit(1) }
          case "status" => status(spark)
          case "report" => report(spark)
          case "lineage" => lineage(spark, conf)
        }
        spark.stop()
      case Nil => println("usage: plan | run <date>[:<date>] [--force] | status | report | lineage")
    }
  }

  def dates(spec: String): Seq[String] = spec.split(":") match {
    case Array(d) => Seq(d)
    case Array(a, b) => Iterator.iterate(java.time.LocalDate.parse(a))(_.plusDays(1)).takeWhile(!_.isAfter(java.time.LocalDate.parse(b))).map(_.toString).toSeq
  }

  def plan(conf: PipelineConf): Unit = {
    println(s"pipeline ${conf.name} (owner ${conf.owner}): ${conf.steps.size} steps, in the file in this order: ${conf.steps.map(_.name).mkString(", ")}")
    for ((level, i) <- Config.levels(conf.steps).zipWithIndex) {
      println(s"level $i  (can run in parallel)")
      for (n <- level; s = conf.step(n))
        println(f"   ${s.name}%-24s ${s.layer}%-7s -> ${s.target}%-24s after: ${if (s.depends.isEmpty) "-" else s.depends.mkString(", ")}")
    }
  }

  case class Record(runId: String, batchDate: String, step: String, layer: String, status: String, rowsIn: Long, rowsOut: Long,
                    seconds: Double, affectedDates: String, message: String)

  def succeeded(spark: SparkSession, date: String, step: String): Boolean =
    spark.catalog.tableExists("ops.step_runs") &&
      !spark.table("ops.step_runs").filter(col("batch_date") === date && col("step") === step && col("status") === "SUCCEEDED").isEmpty

  /** The dates the latest successful run of `step` for this batch date changed. Read from the record, so a gold step that
    * runs later (after a failure, in another run) still knows what to recompute. */
  def affectedDates(spark: SparkSession, date: String, step: String): Seq[String] =
    spark.table("ops.step_runs").filter(col("batch_date") === date && col("step") === step && col("status") === "SUCCEEDED")
      .orderBy(desc("finished_at")).select("affected_dates").head(1).headOption.map(_.getString(0)).filter(_.nonEmpty).map(_.split(",").toSeq).getOrElse(Nil)

  def run(spark: SparkSession, conf: PipelineConf, batchDates: Seq[String], force: Boolean): Boolean = {
    import spark.implicits._
    val runId = "run-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    val order = Config.levels(conf.steps).flatten
    val failAt = sys.env.get("FAIL_STEP")
    println(s"$runId: ${batchDates.size} batch date(s), ${order.size} steps each${if (force) ", --force" else ""}")
    var allOk = true
    for (date <- batchDates) {
      val outcome = scala.collection.mutable.Map.empty[String, String]
      for (name <- order; s = conf.step(name)) {
        val t0 = System.nanoTime()
        val blockedBy = s.depends.filter(d => outcome.get(d).exists(st => st == "FAILED" || st == "BLOCKED"))
        val rec: Record =
          if (blockedBy.nonEmpty) Record(runId, date, name, s.layer, "BLOCKED", 0, 0, 0, "", s"upstream failed: ${blockedBy.mkString(", ")}")
          else if (!force && succeeded(spark, date, name)) Record(runId, date, name, s.layer, "ALREADY DONE", 0, 0, 0, "", "succeeded in an earlier run")
          else try {
            if (failAt.contains(s"$name@$date")) throw new RuntimeException("injected failure (FAIL_STEP)")
            val step = Class.forName(s.className).getDeclaredConstructor().newInstance().asInstanceOf[Step]
            val r = step.run(spark, StepContext(runId, date, s, conf))
            Seq((runId, date, name, (s.depends.map(conf.step(_).target) ++ s.params.get("path").map(p => s"${conf.landing}/${p.replace("${date}", date)}")).mkString(", "), s.target))
              .toDF("run_id", "batch_date", "step", "inputs", "output").write.format("delta").mode("append").saveAsTable("ops.lineage")
            Record(runId, date, name, s.layer, "SUCCEEDED", r.rowsIn, r.rowsOut, (System.nanoTime() - t0) / 1e9, r.affectedDates.mkString(","), r.note)
          } catch { case e: Exception =>
            Record(runId, date, name, s.layer, "FAILED", 0, 0, (System.nanoTime() - t0) / 1e9, "", s"${e.getClass.getSimpleName}: ${e.getMessage.linesIterator.next().take(120)}")
          }
        outcome(name) = rec.status
        if (rec.status == "FAILED") allOk = false
        Seq(rec).toDF().withColumnRenamed("runId", "run_id").withColumnRenamed("batchDate", "batch_date").withColumnRenamed("rowsIn", "rows_in")
          .withColumnRenamed("rowsOut", "rows_out").withColumnRenamed("affectedDates", "affected_dates").withColumn("finished_at", current_timestamp())
          .write.format("delta").mode("append").saveAsTable("ops.step_runs")
        println(f"$date  ${name}%-24s ${rec.status}%-12s ${if (rec.status == "SUCCEEDED") f"${rec.rowsIn}%,7d -> ${rec.rowsOut}%,7d  ${rec.seconds}%5.1f s" else ""}%-28s ${rec.message}")
      }
    }
    println(if (allOk) "run finished: all steps succeeded or were already done" else "run finished WITH FAILURES: fix the cause, then run the same command again")
    allOk
  }

  def status(spark: SparkSession): Unit = {
    println("-- the latest status of every step for every batch date")
    spark.sql("""SELECT batch_date, max_by(status, finished_at) FILTER (WHERE step = 'bronze_dispensing') AS bronze,
                |  max_by(status, finished_at) FILTER (WHERE step = 'silver_dispensing') AS silver,
                |  max_by(status, finished_at) FILTER (WHERE step = 'gold_daily_store_sales') AS gold_store,
                |  max_by(status, finished_at) FILTER (WHERE step = 'gold_category_daily') AS gold_category,
                |  count(DISTINCT run_id) AS runs
                |FROM ops.step_runs WHERE status <> 'ALREADY DONE' GROUP BY batch_date ORDER BY batch_date""".stripMargin).show(false)
  }

  def report(spark: SparkSession): Unit = {
    println("-- rows per layer")
    spark.sql("""SELECT 'bronze.dispensing' AS table, count(*) AS rows FROM bronze.dispensing UNION ALL
                |SELECT 'silver.dispensing', count(*) FROM silver.dispensing UNION ALL
                |SELECT 'gold.daily_store_sales', count(*) FROM gold.daily_store_sales UNION ALL
                |SELECT 'gold.category_daily', count(*) FROM gold.category_daily""".stripMargin).show(false)
    println("-- revenue per day: gold vs recomputed from silver (they must agree)")
    spark.sql("""SELECT g.event_date, g.revenue AS gold_revenue, s.revenue AS silver_revenue, g.revenue = s.revenue AS agree
                |FROM (SELECT event_date, sum(revenue) AS revenue FROM gold.daily_store_sales GROUP BY 1) g
                |FULL JOIN (SELECT CAST(event_date AS STRING) AS event_date, sum(amount) AS revenue FROM silver.dispensing WHERE status = 'OK' GROUP BY 1) s
                |  USING (event_date) ORDER BY 1""".stripMargin).show(false)
  }

  def lineage(spark: SparkSession, conf: PipelineConf): Unit = {
    println("-- table lineage, from what each step actually read and wrote (ops.lineage)")
    spark.sql("SELECT DISTINCT step, regexp_replace(inputs, '2026-11-[0-9]{2}', '<date>') AS inputs, output FROM ops.lineage ORDER BY output, step").show(false)
    println("-- column lineage for gold.daily_store_sales.revenue, from the configuration and the mapping")
    val gold = conf.step("gold_daily_store_sales")
    println(s"gold.daily_store_sales.revenue  =  ${gold.lineage("revenue")}")
    val m = steps.SilverDispensing.mapping(spark, conf.step("silver_dispensing").params("mapping")).find(_._1 == "amount").get
    println(s"silver.dispensing.amount        =  ${m._3}   (${m._2})")
    println(s"bronze.dispensing.QTY, PRICE    =  columns of ${conf.landing}/${conf.step("bronze_dispensing").params("path")}, as text")
  }
}
