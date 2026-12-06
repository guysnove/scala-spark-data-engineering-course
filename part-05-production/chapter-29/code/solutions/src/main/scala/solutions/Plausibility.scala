package solutions

import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.functions._

/** Exercise A: a plausibility rule. One claim line above an agreed maximum is far more likely a format error (cents,
  * a missing decimal point) than a real claim, so it is quarantined with its own reason instead of loaded.
  * Applied after Transform.validate: it only adds an issue, so every other rule and the quarantine logic stay as they are. */
object Plausibility {
  val MaxAmount = BigDecimal(100000)
  def flag(validated: DataFrame, max: BigDecimal = MaxAmount): DataFrame =
    validated.withColumn("issues", when(col("amount") > lit(max.bigDecimal), array_union(col("issues"), array(lit("amount above maximum"))))
      .otherwise(col("issues")))
}
