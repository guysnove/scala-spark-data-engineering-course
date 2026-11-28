package apis

/** Pair RDDs: RDDs of (key, value) and the operations that work by key. */
object PairRdds {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("pair-rdds"); val sc = spark.sparkContext
    val sales = sc.textFile("data/sales").filter(!_.startsWith("id")).map(_.split(","))
      .map(a => (a(2), (a(4).toInt, a(5).toDouble)))                    // (store, (quantity, price))
      .filter { case (_, (q, _)) => q > 0 }
    val stores = sc.textFile("data/stores").filter(!_.startsWith("store")).map(_.split(","))
      .map(a => (a(0), a(1)))                                            // (store, region)

    val revenue = sales.mapValues { case (q, p) => q * p }               // keeps the key, changes the value
    val byStore = revenue.reduceByKey(_ + _)                             // one total per store
    println(s"byStore: ${byStore.count()} stores, e.g. ${byStore.sortByKey().take(2).map { case (s, r) => f"$s -> $r%,.2f" }.mkString(", ")}")

    val stats = revenue.aggregateByKey((0.0, 0L))(                       // (sum, count) per store
      (acc, r) => (acc._1 + r, acc._2 + 1), (a, b) => (a._1 + b._1, a._2 + b._2))
    println(s"average sale in ST01: ${stats.lookup("ST01").map { case (s, c) => f"${s / c}%.2f over $c%,d lines" }.head}")

    val joined   = byStore.join(stores)                                  // (store, (revenue, region))
    val byRegion = joined.map { case (_, (r, region)) => (region, r) }.reduceByKey(_ + _)
    byRegion.sortByKey().collect().foreach { case (g, r) => println(f"  $g%-6s $r%,18.2f") }

    println(s"countByKey (first 3): ${stores.map { case (s, g) => (g, s) }.countByKey().toSeq.sorted.take(3).mkString(", ")}")
    println(s"cogroup ST01: ${byStore.cogroup(stores).lookup("ST01").head match { case (r, g) => s"revenue ${r.map(x => f"$x%,.0f")}, region $g" }}")
    spark.stop()
  }
}
