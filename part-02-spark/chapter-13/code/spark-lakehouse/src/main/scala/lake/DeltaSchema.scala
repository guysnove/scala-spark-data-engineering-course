package lake

import org.apache.spark.sql.functions._
import scala.util.Try

/** Schema enforcement (wrong data is rejected), schema evolution (on purpose), and constraints. */
object DeltaSchema {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("delta-schema")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    val customers = spark.read.parquet("data/history/customers")
    spark.sql("DROP TABLE IF EXISTS demo.customers_schema")
    customers.write.format("delta").saveAsTable("demo.customers_schema")
    def attempt(label: String)(body: => Unit): Unit =
      println(f"$label%-52s " + Try(body).fold(e => "REJECTED: " + e.getMessage.linesIterator.next().take(110), _ => "ok"))

    val newOnes = customers.limit(2).withColumn("customer_id", concat(lit("N"), col("customer_id")))
    attempt("1. append with an extra column loyalty_tier")(newOnes.withColumn("loyalty_tier", lit("GOLD")).write.format("delta").mode("append").saveAsTable("demo.customers_schema"))
    attempt("2. append with signup_date as text")(newOnes.withColumn("signup_date", lit("yesterday")).write.format("delta").mode("append").saveAsTable("demo.customers_schema"))
    attempt("3. same as 1, with mergeSchema = true")(newOnes.withColumn("loyalty_tier", lit("GOLD")).write.format("delta").mode("append").option("mergeSchema", "true").saveAsTable("demo.customers_schema"))
    spark.sql("SELECT customer_id, country, loyalty_tier FROM demo.customers_schema WHERE customer_id = 'C00001' OR customer_id LIKE 'N%'").show()

    attempt("4. ALTER TABLE ADD CONSTRAINT (CHECK)")(spark.sql("ALTER TABLE demo.customers_schema ADD CONSTRAINT known_segment CHECK (segment IN ('CONSUMER', 'BUSINESS'))"))
    attempt("5. insert a row that breaks the CHECK")(spark.sql("INSERT INTO demo.customers_schema VALUES ('C99999', 'Someone', 'UK', 'VIP', DATE'2026-11-01', NULL)"))
    attempt("6. ALTER COLUMN customer_id SET NOT NULL")(spark.sql("ALTER TABLE demo.customers_schema ALTER COLUMN customer_id SET NOT NULL"))
    attempt("7. insert a NULL customer_id")(spark.sql("INSERT INTO demo.customers_schema VALUES (NULL, 'Someone', 'UK', 'CONSUMER', DATE'2026-11-01', NULL)"))
    spark.sql("DROP TABLE IF EXISTS demo.consents")
    attempt("8. CREATE TABLE with customer_id NOT NULL")(spark.sql("CREATE TABLE demo.consents (customer_id STRING NOT NULL, opted_in BOOLEAN) USING DELTA"))
    attempt("9. insert a NULL customer_id there")(spark.sql("INSERT INTO demo.consents VALUES (NULL, true)"))
    attempt("10. ALTER TABLE ADD COLUMNS (email_opt_in)")(spark.sql("ALTER TABLE demo.customers_schema ADD COLUMNS (email_opt_in BOOLEAN COMMENT 'marketing consent')"))
    spark.sql("DESCRIBE demo.customers_schema").show(false)
    spark.sql("DESCRIBE HISTORY demo.customers_schema").select("version", "operation").show(false)
    spark.stop()
  }
}
