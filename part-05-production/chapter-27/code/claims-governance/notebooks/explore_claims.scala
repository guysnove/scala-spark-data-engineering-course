// Databricks notebook source
// MAGIC %md
// MAGIC # Explore the claims tables (notebook)
// MAGIC The same tables the compiled pipeline writes, explored interactively. Notebooks are for **exploring and explaining**;
// MAGIC the pipeline itself stays a **compiled, tested JAR** (versioned, reviewed, the same code in every environment).
// MAGIC The catalog comes from a widget, so the notebook works against dev or prod.

// COMMAND ----------

dbutils.widgets.text("catalog", "claims_dev")
val catalog = dbutils.widgets.get("catalog")
spark.sql(s"USE CATALOG $catalog")
println(s"catalog: $catalog   spark: ${spark.version}   scala: ${scala.util.Properties.versionNumberString}")

// COMMAND ----------

// MAGIC %md ## What did each run do?

// COMMAND ----------

display(spark.sql("SELECT day, read, valid, quarantined, silver_rows, gold_rows, round(total_ms/1000.0, 1) AS seconds FROM ops.run_log ORDER BY finished_at"))

// COMMAND ----------

// MAGIC %md ## Why were rows quarantined?

// COMMAND ----------

display(spark.sql("""SELECT issue, count(*) AS rows FROM silver.claims_quarantine LATERAL VIEW explode(issues) AS issue
                     GROUP BY issue ORDER BY rows DESC"""))

// COMMAND ----------

// MAGIC %md ## Paid per month (gold)

// COMMAND ----------

display(spark.sql("""SELECT month, sum(claims) AS claims, round(sum(paid), 2) AS paid FROM gold.member_month
                     GROUP BY month ORDER BY month"""))
