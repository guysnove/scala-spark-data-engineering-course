package io

/** What happens when the output folder already exists. */
object SaveModes {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("save-modes")
    import spark.implicits._
    val day1 = Seq(("O1", 10), ("O2", 20)).toDF("order_id", "amount")
    val day2 = Seq(("O3", 30)).toDF("order_id", "amount")
    val out = "out/savemodes"
    def rows() = spark.read.parquet(out).orderBy("order_id").as[(String, Int)].collect().map(_._1).mkString(",")

    day1.write.mode("overwrite").parquet(out); println(s"start:          ${rows()}")
    try day2.write.parquet(out)                                         // default mode: errorifexists
    catch { case e: Exception => println(s"errorifexists:  ${e.getClass.getSimpleName}: ${e.getMessage.split("\n").head.take(90)}") }
    day2.write.mode("append").parquet(out);    println(s"append:         ${rows()}")
    day2.write.mode("append").parquet(out);    println(s"append again:   ${rows()}   <- appended twice: duplicates!")
    day2.write.mode("ignore").parquet(out);    println(s"ignore:         ${rows()}   (folder exists: nothing written)")
    day2.write.mode("overwrite").parquet(out); println(s"overwrite:      ${rows()}   (everything replaced)")
    spark.stop()
  }
}
