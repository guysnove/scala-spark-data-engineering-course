package fw.demo

import java.sql.DriverManager
import scala.util.Random

/** Synthetic sources for the demo (no real people): an insurer's policy database (H2, embedded), daily payment files
  * (CSV) and claim event files (JSON lines). `MakeSources` creates day 1; `NextDay 2026-11-0N` adds a day's changes.
  * Planted: invalid payments (negative amounts, unknown policies, impossible dates) and duplicate claim events. */
object Sources {
  val url = "jdbc:h2:./data/source/insurer"
  def conn() = DriverManager.getConnection(url, sys.env("DB_USER"), sys.env("DB_PASSWORD"))
  val products = Seq("HOME", "MOTOR", "TRAVEL", "LIFE")

  def payments(day: String, rnd: Random, policies: Int): Unit = {
    val f = new java.io.File(s"data/landing/payments/payments_$day.csv"); f.getParentFile.mkdirs()
    val w = new java.io.PrintWriter(f); w.println("PAYMENT_ID,POLICY_REF,AMOUNT,PAID_ON,METHOD")
    val (y, m, d) = (day.take(4), day.slice(5, 7), day.takeRight(2))
    for (i <- 1 to 3000) {
      val k = rnd.nextInt(1000)
      val policy = if (k == 0) "PX99999" else f"P${rnd.nextInt(policies) + 1}%05d"                      // 0.1% unknown policy
      val amount = if (k == 1) "-25.00" else f"${20 + rnd.nextInt(30000) / 100.0}%.2f"                 // 0.1% negative
      val date = if (k == 2) "31/02/2026" else s"$d/$m/$y"                                               // 0.1% impossible date
      w.println(f"PAY-${day.replace("-", "")}-$i%05d,$policy,$amount,$date,${Seq("card", "direct_debit", "transfer")(rnd.nextInt(3))}")
    }
    w.close()
  }

  def events(day: String, rnd: Random, policies: Int): Unit = {
    val f = new java.io.File(s"data/landing/claim_events/events_$day.json"); f.getParentFile.mkdirs()
    val w = new java.io.PrintWriter(f)
    val lines = (1 to 800).map { i =>
      val p = "%05d".format(rnd.nextInt(policies) + 1); val h = "%02d".format(8 + rnd.nextInt(10))
      s"""{"event_id":"E-${day.replace("-", "")}-$i","claim_id":"C${rnd.nextInt(2000) + 1}","policy_id":"P$p","type":"${Seq("OPENED", "ASSESSED", "PAID", "CLOSED")(rnd.nextInt(4))}","amount":${rnd.nextInt(500000) / 100.0},"at":"${day}T$h:00:00Z"}"""
    }
    (lines ++ rnd.shuffle(lines).take(16)).foreach(w.println)                                           // 2% delivered twice
    w.close()
  }
}

object MakeSources {
  def main(args: Array[String]): Unit = {
    new java.io.File("data/source").mkdirs()
    val c = Sources.conn(); val st = c.createStatement()
    st.execute("DROP TABLE IF EXISTS POLICIES")
    st.execute("CREATE TABLE POLICIES (POLICY_ID VARCHAR(10) PRIMARY KEY, CUSTOMER VARCHAR(40), PRODUCT VARCHAR(10), MONTHLY_PREMIUM DECIMAL(10,2), STATUS VARCHAR(10), UPDATED_AT TIMESTAMP)")
    val ps = c.prepareStatement("INSERT INTO POLICIES VALUES (?, ?, ?, ?, ?, TIMESTAMP '2026-11-01 08:00:00')")
    val rnd = new Random(20)
    for (i <- 1 to 2000) {
      ps.setString(1, f"P$i%05d"); ps.setString(2, s"Customer $i"); ps.setString(3, Sources.products(rnd.nextInt(4)))
      ps.setBigDecimal(4, new java.math.BigDecimal(f"${10 + rnd.nextInt(20000) / 100.0}%.2f")); ps.setString(5, "ACTIVE"); ps.addBatch()
    }
    ps.executeBatch(); c.close()
    Sources.payments("2026-11-01", rnd, 2000); Sources.events("2026-11-01", rnd, 2000)
    println("source database: POLICIES 2,000 rows; landing: payments_2026-11-01.csv (3,000 rows), events_2026-11-01.json (816 lines)")
  }
}

/** The next day at the source: some policies change, new ones are sold, and new files arrive. */
object NextDay {
  def main(args: Array[String]): Unit = {
    val day = args(0); val rnd = new Random(day.hashCode)
    val c = Sources.conn(); val st = c.createStatement()
    val n = { val r = st.executeQuery("SELECT COUNT(*) FROM POLICIES"); r.next(); r.getInt(1) }
    val upd = st.executeUpdate(s"UPDATE POLICIES SET MONTHLY_PREMIUM = MONTHLY_PREMIUM * 1.05, UPDATED_AT = TIMESTAMP '$day 09:00:00' " +
      s"WHERE MOD(CAST(SUBSTRING(POLICY_ID, 2) AS INT), 20) = ${day.takeRight(1).toInt}")
    val ps = c.prepareStatement(s"INSERT INTO POLICIES VALUES (?, ?, ?, ?, 'ACTIVE', TIMESTAMP '$day 10:00:00')")
    for (i <- n + 1 to n + 50) {
      ps.setString(1, f"P$i%05d"); ps.setString(2, s"Customer $i"); ps.setString(3, Sources.products(rnd.nextInt(4)))
      ps.setBigDecimal(4, new java.math.BigDecimal("25.00")); ps.addBatch()
    }
    ps.executeBatch(); c.close()
    Sources.payments(day, rnd, n + 50); Sources.events(day, rnd, n + 50)
    println(s"$day at the source: $upd policies changed (premium +5%), 50 new policies (${n + 50} total); new files payments_$day.csv, events_$day.json")
  }
}

/** Which databases and tables exist, with row counts: shows that environments are isolated by database prefix. */
object ShowTables {
  def main(args: Array[String]): Unit = {
    val spark = fw.Common.session("show-tables")
    for (db <- spark.catalog.listDatabases().collect().map(_.name).sorted if db != "default"; t <- spark.catalog.listTables(db).collect().map(_.name).sorted)
      println(f"$db%-18s $t%-16s ${spark.table(s"$db.$t").count()}%,8d rows")
    spark.stop()
  }
}
