package solutions

/** Exercise C: no default day. With `default: ""` for the job parameter, a run started without a day gets "--day=";
  * this check makes it fail at once, before Spark starts, instead of loading some other day. */
object DayArg {
  private val Day = """\d{4}-\d{2}-\d{2}""".r
  def apply(a: cloud.Args): String = a.get("day") match {
    case Some(d @ Day()) => java.time.LocalDate.parse(d).toString     // also rejects 2026-13-01
    case other => throw new IllegalArgumentException(s"--day must be a date like 2026-11-05, got: ${other.getOrElse("(missing)")}")
  }
}
