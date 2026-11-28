package solutions

import org.apache.spark.sql.functions._

/** Independent B: the same filter as a lambda and as a column expression. Only one reaches the file scan. */
object Pushdown {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("pushdown"); import spark.implicits._
    val sales = spark.read.parquet(s"${Common.Data}/sales_parquet").as[Sale]
    def scanOf(ds: org.apache.spark.sql.Dataset[_]) =
      ds.queryExecution.executedPlan.toString.split("\n").find(_.contains("FileScan")).get
        .replaceAll(".*(PushedFilters: \\[[^\\]]*\\]).*(ReadSchema: [^ ]*).*", "$1, $2")
    def time(b: => Any) = { val t = System.nanoTime(); b; (System.nanoTime() - t) / 1e9 }
    val lambda = sales.filter(s => s.store == "ST07").map(_.price)
    val column = sales.filter($"store" === "ST07").select($"price".as[Double])
    println(s"lambda: ${scanOf(lambda)}"); println(s"column: ${scanOf(column)}")
    lambda.count(); column.count()                                      // warm up
    println(f"lambda: ${lambda.count()}%,d rows in ${time(lambda.count())}%.2f s")
    println(f"column: ${column.count()}%,d rows in ${time(column.count())}%.2f s")
    spark.stop()
  }
}
