package solutions

import obs.{Check, Checks}
import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.functions._
import platform.Source

/** Exercise A: a third source. A third-party administrator (TPA) sends pipe-delimited files. Only configuration: the
  * readers, tracking, validation and bronze are generic. (Validation checks a CSV header split on commas, so the
  * source declares its delimiter and the check uses it: see validateHeader.) */
object TpaSource {
  val tpa = Source("tpa_psv", "tpa", "csv", "tpa", """tpa_(\d{4}-\d{2}-\d{2})(_[a-z0-9]+)?\.psv(\.gz)?""", Map("header" -> "true", "sep" -> "|"))
  def validateHeader(first: String, s: Source, expected: Seq[String]): Boolean =
    first.split(java.util.regex.Pattern.quote(s.options.getOrElse("sep", ","))).map(_.trim).toSeq == expected
}

/** Exercise B: alert on late arrivals. Normally about 20% of a day's claims had care more than 60 days earlier;
  * above 30%, something is held back upstream (a batch of old claims released at once). */
object LateCheck {
  def apply(late: Long, rows: Long, max: Double = 0.30): Check = {
    val r = if (rows == 0) 0.0 else late.toDouble / rows
    Check("late_arriving", Checks.Warning, f"${r * 100}%.1f%%", f"≤ ${max * 100}%.0f%%", r <= max, s"$late of $rows rows: care more than 60 days before arrival")
  }
}

/** Exercise C: which plan was the member on, on a given date? The point-in-time lookup, for one member. */
object PlanOn {
  def apply(plans: DataFrame, member: String, date: String): Option[String] =
    plans.filter(col("member_id") === member && lit(date).cast("date").between(col("valid_from"), col("valid_to")))
      .select("plan").collect().headOption.map(_.getString(0))
}
