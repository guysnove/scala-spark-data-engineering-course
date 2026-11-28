package retail

import java.io.{BufferedWriter, File, FileWriter}
import java.time.LocalDate
import scala.util.Random

// Chapter 1: makes a week of SYNTHETIC sales for a made-up retail chain, "Northwind Corner Shops".
// Nothing here is real data. Each day's sales arrive as one CSV file, the way a store system might
// export them every night. A few records are deliberately broken, the way real exports sometimes are.
object GenerateData {
  val Stores = Seq(
    ("S01", "Leeds Central", "North"), ("S02", "York Station", "North"), ("S03", "Bristol Harbour", "South West"),
    ("S04", "Bath Abbey", "South West"), ("S05", "Camden Lock", "London"), ("S06", "Greenwich", "London"),
    ("S07", "Cardiff Bay", "Wales"), ("S08", "Glasgow Merchant", "Scotland"))
  val Categories = Seq("Bakery", "Dairy", "Produce", "Drinks", "Household", "Snacks")

  def main(args: Array[String]): Unit = {
    val out = new File(args.headOption.getOrElse("data"))
    val landing = new File(out, "landing"); landing.mkdirs()
    val rnd = new Random(42)                                     // fixed seed: the same "random" data every run

    val products = (1 to 60).map { i =>
      val cat = Categories(i % Categories.size)
      (f"P$i%03d", s"$cat item $i", cat, BigDecimal(0.5 + rnd.nextInt(1500) / 100.0).setScale(2, BigDecimal.RoundingMode.HALF_UP))
    }
    write(new File(out, "stores.csv"), "store_id,store_name,region", Stores.map { case (id, n, r) => s"$id,$n,$r" })
    write(new File(out, "products.csv"), "product_id,product_name,category,unit_price", products.map { case (id, n, c, p) => s"$id,$n,$c,$p" })

    var txId = 1000000L; var rows = 0; var broken = 0
    for (day <- 0 until 7) {
      val date = LocalDate.of(2026, 11, 9).plusDays(day)
      val lines = Vector.newBuilder[String]
      val n = 140000 + rnd.nextInt(20000)                        // about 150,000 sales a day
      for (_ <- 0 until n) {
        txId += 1
        val (store, _, _) = Stores(rnd.nextInt(Stores.size))
        val (pid, _, _, price) = products(rnd.nextInt(products.size))
        val qty = 1 + rnd.nextInt(4)
        val time = f"$date%sT${8 + rnd.nextInt(13)}%02d:${rnd.nextInt(60)}%02d:${rnd.nextInt(60)}%02d"
        val customer = if (rnd.nextDouble() < 0.6) f"C${rnd.nextInt(40000)}%05d" else ""   // 40% pay without a loyalty card
        var line = s"T$txId,$time,$store,$pid,$customer,$qty,$price"
        val r = rnd.nextDouble()                                  // about 1 record in 100 has a problem
        if (r < 0.003) { line = s"T$txId,$time,$store,$pid,$customer,-$qty,$price"; broken += 1 }       // negative quantity
        else if (r < 0.005) { line = s"T$txId,$time,,$pid,$customer,$qty,$price"; broken += 1 }         // missing store
        else if (r < 0.006) { line = s"T$txId,$date 25:61,$store,$pid,$customer,$qty,$price"; broken += 1 } // impossible time
        lines += line
        if (rnd.nextDouble() < 0.002) lines += line               // the same sale sent twice
        rows += 1
      }
      write(new File(landing, s"sales_$date.csv"), "transaction_id,sold_at,store_id,product_id,customer_id,quantity,unit_price", lines.result())
    }
    println(s"Wrote ${Stores.size} stores, ${products.size} products and $rows sales over 7 days ($broken broken on purpose) to ${out.getPath}")
  }

  private def write(f: File, header: String, lines: Seq[String]): Unit = {
    val w = new BufferedWriter(new FileWriter(f))
    try { w.write(header); w.newLine(); lines.foreach { l => w.write(l); w.newLine() } } finally w.close()
  }
}
