package cloud

import scala.util.Random

/** Synthetic claim files (no real members or claims): N rows per day for 3 days, in data/landing/.
  * Like real feeds: later versions of earlier claims, same-version re-sends, exact duplicate lines,
  * and about 1% of rows that break a rule (negative or unreadable amount, missing member, bad or future date, unknown status). */
object MakeData {
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val perDay = a.get("rows").map(_.toInt).getOrElse(300000)
    val out = new java.io.File(a.get("out").getOrElse("data/landing")); out.mkdirs()
    val rnd = new Random(26); val statuses = Seq("SUBMITTED", "APPROVED", "PAID", "PAID", "PAID", "DENIED")
    var next = 1
    // Chapter 29: --days=5 makes 2026-11-01 .. 2026-11-05 (the first three exactly as before: same seed, same order);
    // --only=2026-11-04 writes just that day's file; --cents=2026-11-04 writes that day's amounts the way a changed
    // upstream system might: in cents, without a decimal point (123450 for $1,234.50). Every value still parses.
    val days = (0 until a.get("days").map(_.toInt).getOrElse(3)).map(i => java.time.LocalDate.parse("2026-11-01").plusDays(i).toString)
    val only = a.get("only").map(_.split(',').toSet).getOrElse(days.toSet); val cents = a.get("cents").toSet
    val gzip = a.get("gzip").map(_.split(',').toSet).getOrElse(Set.empty[String])   // Chapter 30: --gzip=2026-11-06 writes claims_<day>.csv.gz
    for ((day, d) <- days.zipWithIndex) {
      val f = if (!only(day)) new java.io.File("/dev/null") else new java.io.File(out, s"claims_$day.csv${if (gzip(day)) ".gz" else ""}")
      val w = if (gzip(day)) new java.io.PrintWriter(new java.io.OutputStreamWriter(new java.util.zip.GZIPOutputStream(new java.io.FileOutputStream(f)), "UTF-8"))
              else new java.io.PrintWriter(f)
      w.println("claim_id,version,member_id,service_date,amount,status,updated_at")
      var n = 0
      while (n < perDay) {
        val existing = d > 0 && rnd.nextInt(4) == 0                          // a quarter of later days: updates to older claims
        val id = if (existing) 1 + rnd.nextInt(next - 1) else { next += 1; next - 1 }
        val version = if (existing) 2 + rnd.nextInt(2) else 1
        val served = java.time.LocalDate.parse(day).minusDays(1 + rnd.nextInt(75))   // care happens BEFORE the claim arrives
        var fields = Array(f"C$id%08d", version.toString, f"M${rnd.nextInt(20000)}%05d", served.toString,
          f"${rnd.nextInt(250000) / 100.0}%.2f", statuses(rnd.nextInt(statuses.size)), f"$day ${rnd.nextInt(24)}%02d:${rnd.nextInt(60)}%02d:00")
        rnd.nextInt(100) match {                                              // ~1% break exactly one rule
          case 0 => rnd.nextInt(6) match {
            case 0 => fields(4) = "-" + fields(4)
            case 1 => fields(4) = "n/a"
            case 2 => fields(2) = ""
            case 3 => fields(3) = "2026-13-01"
            case 4 => fields(3) = java.time.LocalDate.parse(day).plusDays(30).toString   // in the future: invalid
            case _ => fields(5) = "ON HOLD" }
          case 1 if rnd.nextInt(5) == 0 => fields(4) = "\"" + "%,.2f".format(fields(4).toDouble) + "\""   // "1,234.50": valid, quoted
          case _ =>
        }
        if (cents(day) && fields(4).matches("[0-9]+\\.[0-9]{2}")) fields(4) = fields(4).replace(".", "").replaceFirst("^0+(?=.)", "")
        val line = fields.mkString(",")
        w.println(line); n += 1
        if (rnd.nextInt(500) == 0 && n < perDay) { w.println(line); n += 1 }   // an exact duplicate line
      }
      w.close(); if (only(day)) println(f"${f.getName}%-24s $n%,d rows  ${f.length() / 1024 / 1024}%d MB${if (cents(day)) "  (amounts in cents)" else ""}")
    }
  }
}
