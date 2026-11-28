package internals

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Transformations only describe the work. Actions run it. */
object Lazy {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("lazy").getOrCreate()
    var jobs = 0
    spark.sparkContext.addSparkListener(new org.apache.spark.scheduler.SparkListener {
      override def onJobStart(e: org.apache.spark.scheduler.SparkListenerJobStart): Unit = jobs += 1
    })
    def step[A](what: String)(body: => A): A = {
      val (j0, t0) = (jobs, System.nanoTime()); val r = body
      Thread.sleep(300)                                                  // let the listener catch up
      println(f"$what%-44s ${(System.nanoTime() - t0) / 1e9 - 0.3}%6.2f s  jobs run: ${jobs - j0}")
      r
    }

    val sales = step("read (schema given)") {
      spark.read.option("header", "true")
        .schema("id STRING, date DATE, store STRING, product STRING, quantity INT, price DOUBLE").csv("data/sales")
    }
    val sold    = step("filter: quantity > 0")            { sales.filter(col("quantity") > 0) }
    val revenue = step("withColumn: revenue = qty * price") { sold.withColumn("revenue", col("quantity") * col("price")) }
    val byStore = step("groupBy store, sum revenue")       { revenue.groupBy("store").agg(sum("revenue").as("revenue")) }

    val n   = step("ACTION count()")                       { byStore.count() }
    val top = step("ACTION orderBy + take(3)")             { byStore.orderBy(desc("revenue")).take(3) }
    step("ACTION count() again (computed again)")          { byStore.count() }
    println(s"$n stores; top 3: ${top.map(r => f"${r.getString(0)} ${r.getDouble(1)}%,.0f").mkString(", ")}")

    step("read with inferSchema (a hidden action!)") {
      spark.read.option("header", "true").option("inferSchema", "true").csv("data/sales")
    }
    println("\nThe plan Spark built for byStore:")
    byStore.explain()
    spark.stop()
  }
}
