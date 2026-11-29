package solutions

import etl._

/** Independent B: late-arriving data. Which rows arrived in a later batch than their business date, and which gold dates
  * did each batch make the pipeline recompute? */
object LateArrivals {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("late-arrivals")
    spark.sql("""SELECT _batch_date AS arrived_in_batch, CAST(event_date AS STRING) AS event_date, count(*) AS rows,
                |       datediff(to_date(_batch_date), event_date) AS days_late
                |FROM silver.dispensing WHERE CAST(event_date AS STRING) <> _batch_date GROUP BY _batch_date, event_date ORDER BY 1""".stripMargin).show(false)
    spark.sql("""SELECT batch_date, max_by(affected_dates, finished_at) AS gold_dates_recomputed
                |FROM ops.step_runs WHERE step = 'silver_dispensing' AND status = 'SUCCEEDED' GROUP BY 1 ORDER BY 1""".stripMargin).show(false)
    spark.stop()
  }
}
