package ingest

import java.io._
import java.nio.file.{Files, Paths}
import java.sql.DriverManager
import java.util.zip.{GZIPOutputStream, ZipEntry, ZipOutputStream}
import org.apache.hadoop.io.compress.BZip2Codec
import scala.util.Random

/** Synthetic sources for an online shop (no real people): order files in several formats, JSON events, and an H2 database.
  *   data/landing/orders/   2026-11-01 .csv · 11-02 .csv.gz · 11-03 .csv.bz2 · 11-04 .zip (2 CSVs) · 11-05 .csv with schema drift and bad lines
  *   data/landing/events/   app events as JSON lines (nested)
  *   data/db/shop           H2 database: customers, payments (with updated_at), user and password from the environment */
object MakeSources {
  val header = "order_id,order_ts,customer_id,product_id,qty,unit_price"
  def rows(day: Int, n: Int): Seq[String] = { val r = new Random(day)
    (1 to n).map { i => f"O$day%02d${i}%05d,2026-11-$day%02d ${8 + r.nextInt(12)}%02d:${r.nextInt(60)}%02d:00,C${1 + r.nextInt(2000)}%04d,P${1 + r.nextInt(200)}%03d,${1 + r.nextInt(4)},${(r.nextInt(9900) + 100) / 100.0}%.2f" } }
  def write(path: String, lines: Seq[String], wrap: OutputStream => OutputStream = identity): Unit = {
    Files.createDirectories(Paths.get(path).getParent)
    val w = new PrintWriter(new OutputStreamWriter(wrap(new FileOutputStream(path)), "UTF-8")); lines.foreach(w.println); w.close()
  }
  def main(args: Array[String]): Unit = {
    val L = "data/landing"
    write(s"$L/orders/orders_2026-11-01.csv", header +: rows(1, 4000))
    write(s"$L/orders/orders_2026-11-02.csv.gz", header +: rows(2, 4000), o => new GZIPOutputStream(o))
    val bz = new BZip2Codec(); bz.setConf(new org.apache.hadoop.conf.Configuration())
    write(s"$L/orders/orders_2026-11-03.csv.bz2", header +: rows(3, 4000), o => bz.createOutputStream(o))
    val zip = new ZipOutputStream(new FileOutputStream(s"$L/orders/orders_2026-11-04.zip"))
    for ((name, part) <- Seq("store_a.csv" -> rows(4, 4000).take(2500), "store_b.csv" -> rows(4, 4000).drop(2500))) {
      zip.putNextEntry(new ZipEntry(name)); zip.write((header +: part).mkString("\n").getBytes("UTF-8")); zip.write('\n'); zip.closeEntry() }
    zip.close()
    // day 5: the source added a column (promo_code) and renamed qty -> quantity; two lines are broken
    val d5 = rows(5, 4000).zipWithIndex.map { case (l, i) => l + "," + (if (i % 10 == 0) "AUTUMN10" else "") }
    write(s"$L/orders/orders_2026-11-05.csv", ("order_id,order_ts,customer_id,product_id,quantity,unit_price,promo_code" +: d5.take(1000)) ++
      Seq("O0500999,2026-11-05 25:61:00,C0001,P001,two,1.00,", "this line is not an order at all") ++ d5.drop(1000))
    // app events: JSON lines, nested
    val r = new Random(42)
    write(s"$L/events/events_2026-11-05.json", (1 to 3000).map(i => s"""{"event_id":"E$i","ts":"2026-11-05T${10 + r.nextInt(10)}:${10 + r.nextInt(50)}:00Z","type":"${Seq("view", "add_to_cart", "checkout")(r.nextInt(3))}","customer":{"id":"C${f"${1 + r.nextInt(2000)}%04d"}","device":"${Seq("ios", "android", "web")(r.nextInt(3))}"},"items":[${(1 to 1 + r.nextInt(3)).map(_ => s""""P${f"${1 + r.nextInt(200)}%03d"}"""").mkString(",")}]}"""))
    // the database: created with credentials from the environment
    new File("data/db").mkdirs(); Seq("data/db/shop.mv.db", "data/db/shop.trace.db").foreach(f => new File(f).delete())
    val c = DriverManager.getConnection(Secrets.jdbcUrl, Secrets.get("DB_USER"), Secrets.get("DB_PASSWORD"))
    val s = c.createStatement()
    s.execute("CREATE TABLE customers (customer_id VARCHAR(10) PRIMARY KEY, name VARCHAR(50), email VARCHAR(80), country VARCHAR(20), updated_at TIMESTAMP NOT NULL)")
    s.execute("CREATE TABLE payments (payment_id INT PRIMARY KEY, order_id VARCHAR(12), amount DECIMAL(10,2), status VARCHAR(12), updated_at TIMESTAMP NOT NULL)")
    val countries = Seq("UK", "Germany", "France", "Spain", "Italy")
    val pc = c.prepareStatement("INSERT INTO customers VALUES (?, ?, ?, ?, ?)")
    for (i <- 1 to 2000) { pc.setString(1, f"C$i%04d"); pc.setString(2, s"Customer $i"); pc.setString(3, s"customer$i@example.com"); pc.setString(4, countries(i % 5))
      pc.setTimestamp(5, java.sql.Timestamp.valueOf(f"2026-10-${1 + i % 28}%02d 09:00:00")); pc.addBatch() }
    pc.executeBatch()
    val pp = c.prepareStatement("INSERT INTO payments VALUES (?, ?, ?, ?, ?)")
    for (i <- 1 to 20000) { pp.setInt(1, i); pp.setString(2, f"O${1 + (i - 1) / 4000}%02d${1 + (i - 1) % 4000}%05d"); pp.setBigDecimal(3, new java.math.BigDecimal(f"${5 + (i * 37) % 300}%.2f"))
      pp.setString(4, "CAPTURED"); pp.setTimestamp(5, java.sql.Timestamp.valueOf(f"2026-11-${1 + (i - 1) / 4000}%02d ${10 + i % 12}%02d:00:00")); pp.addBatch() }
    pp.executeBatch(); c.close()
    println("landing: " + new File(s"$L/orders").list().sorted.mkString(", ") + "; events_2026-11-05.json")
    println(s"database: customers 2,000, payments 20,000 (user ${Secrets.get("DB_USER")}, password ${Secrets.redact(Secrets.get("DB_PASSWORD"))})")
  }
}
