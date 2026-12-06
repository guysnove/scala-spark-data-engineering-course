package cloud

import scala.util.Random

/** Chapter 30: a second source. A provider portal sends claims as JSON lines (one object per line), synthetic.
  * --day=2026-11-06 --rows=2000 --out=data/landing/portal. Besides ordinary new claims, three marked claims, one per test:
  *   C90000001  an INVALID record: negative amount
  *   C90000002  a LATE-ARRIVING record: care on 2026-08-15, sent on 2026-11-06
  *   C00000123  an UPDATED transaction: version 9 of a claim first loaded on 2026-11-01 (version 1: PAID, $1,140.86), corrected to $777.77 */
object MakePortal {
  def json(f: Seq[(String, String)]): String = f.map { case (k, v) => "\"" + k + "\":\"" + v + "\"" }.mkString("{", ",", "}")
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val day = a("day"); val n = a.get("rows").map(_.toInt).getOrElse(2000)
    val out = new java.io.File(a.get("out").getOrElse("data/landing/portal")); out.mkdirs()
    val f = new java.io.File(out, s"portal_$day.jsonl"); val w = new java.io.PrintWriter(f, "UTF-8"); val r = new Random(day.hashCode)
    def row(id: String, ver: Int, member: String, served: String, amount: String, status: String, at: String) =
      w.println(json(Seq("claim_id" -> id, "version" -> ver.toString, "member_id" -> member, "service_date" -> served, "amount" -> amount, "status" -> status, "updated_at" -> at)))
    for (i <- 0 until n) row(f"C9${r.nextInt(10)}%01d${100000 + i}%06d", 1, f"M${r.nextInt(20000)}%05d", java.time.LocalDate.parse(day).minusDays(1 + r.nextInt(40)).toString,
      f"${r.nextInt(250000) / 100.0}%.2f", Seq("SUBMITTED", "APPROVED", "PAID", "PAID")(r.nextInt(4)), f"$day ${r.nextInt(24)}%02d:${r.nextInt(60)}%02d:00")
    row("C90000001", 1, "M01234", "2026-10-20", "-150.00", "SUBMITTED", s"$day 09:15:00")
    row("C90000002", 1, "M04321", "2026-08-15", "4321.00", "PAID", s"$day 09:30:00")
    row("C00000123", 9, "M16511", "2026-09-22", "777.77", "PAID", s"$day 10:00:00")
    w.close(); println(f"${f.getName}%-24s ${n + 3}%,d records  ${f.length() / 1024}%d KB")
  }
}
