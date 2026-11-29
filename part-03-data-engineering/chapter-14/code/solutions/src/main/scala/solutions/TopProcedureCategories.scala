package solutions

import dw.Common

/** Guided 4: in 2026, the top 2 procedure categories by paid amount in each region, from the star schema. */
object TopProcedureCategories {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("top-procedure-categories")
    spark.sql("""SELECT m.region, pr.category, sum(f.paid) AS paid,
                |       rank() OVER (PARTITION BY m.region ORDER BY sum(f.paid) DESC) AS rnk
                |FROM dw.fact_claim_line f
                |JOIN dw.dim_member m     USING (member_sk)
                |JOIN dw.dim_procedure pr USING (procedure_sk)
                |JOIN dw.dim_date d       ON d.date_key = f.service_date_key
                |WHERE d.year = 2026
                |GROUP BY m.region, pr.category
                |QUALIFY rnk <= 2
                |ORDER BY m.region, rnk""".stripMargin).show(false)
    spark.stop()
  }
}
